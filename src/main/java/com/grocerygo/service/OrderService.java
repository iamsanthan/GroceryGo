package com.grocerygo.service;

import com.grocerygo.gateway.NotificationService;
import com.grocerygo.gateway.PaymentGateway;
import com.grocerygo.model.*;
import com.grocerygo.repo.CartRepository;
import com.grocerygo.repo.OrderRepository;
import com.grocerygo.util.Ids;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Implements UC-06 Place Order, UC-08 Track, UC-09 Cancel, UC-10 Rate.
public class OrderService {
    // Tax 8.625% (Chicago effective rate), delivery fee $2.99 (matches Phase 1 mockup).
    private static final double TAX_RATE = 0.08625;
    private static final Money DELIVERY_FEE = Money.usd(2.99);

    private final CartService cartService;
    private final CartRepository cartRepo;
    private final OrderRepository orderRepo;
    private final PaymentGateway paymentGateway;
    private final NotificationService notify;

    public OrderService(CartService cartService, CartRepository cartRepo,
                        OrderRepository orderRepo, PaymentGateway paymentGateway,
                        NotificationService notify) {
        this.cartService = cartService;
        this.cartRepo = cartRepo;
        this.orderRepo = orderRepo;
        this.paymentGateway = paymentGateway;
        this.notify = notify;
    }

    // UC-06 — main flow + alt/exc as in the Phase 2 sequence diagram.
    public Order placeOrder(Customer customer, FulfillmentMode mode, TimeWindow slot,
                            Address deliveryAddress, String paymentToken) {
        Cart cart = cartService.currentOrThrow(customer);
        cartService.validate(cart);   // throws cart_empty or out_of_stock

        if (mode == FulfillmentMode.DELIVERY && deliveryAddress == null)
            throw new ServiceException("address_required", "delivery address is required for delivery orders");

        Money subtotal = cart.getSubtotal();
        Money delivery = mode == FulfillmentMode.DELIVERY ? DELIVERY_FEE : Money.zero();
        Money tax = subtotal.multiply(TAX_RATE);
        Money total = subtotal.add(delivery).add(tax);

        // UC-07: authorize + capture
        PaymentGateway.AuthResult auth = paymentGateway.authorizeAndCapture(total, paymentToken);
        if (!auth.ok())
            throw new ServiceException("payment_declined", auth.declineReason());

        // Snapshot the cart's line items into the order (so post-placement cart changes don't affect it).
        List<LineItem> snapshot = new ArrayList<>();
        for (LineItem li : cart.getLineItems()) {
            snapshot.add(new LineItem(li.getItem(), li.getQuantity()));
            // Decrement stock so two customers can't double-spend the last unit (FR-05 NFR optimization).
            li.getItem().setStockCount(li.getItem().getStockCount() - li.getQuantity());
        }

        Order order = new Order(
            Ids.nextId("GG"), customer, cart.getStore(), snapshot,
            mode, slot,
            mode == FulfillmentMode.DELIVERY ? deliveryAddress : null,
            subtotal, delivery, tax, total);
        Transaction txn = new Transaction(Ids.nextId("txn"), order, total, auth.txnId(), TxnStatus.CAPTURED);
        order.setTransaction(txn);
        orderRepo.save(order);

        // Clear cart after a successful order
        cart.clear(); cartRepo.save(cart);

        notify.notify(customer, "ORDER_CONFIRMED", "Order " + order.getId() + " is confirmed.");
        return order;
    }

    public Order findOrThrow(String orderId, Customer requester) {
        Order o = orderRepo.findById(orderId)
            .orElseThrow(() -> new ServiceException("order_not_found", "no such order"));
        if (requester != null && !o.getCustomer().getId().equals(requester.getId()))
            throw new ServiceException("forbidden", "not your order");
        return o;
    }
    public Order findRaw(String orderId) {
        return orderRepo.findById(orderId)
            .orElseThrow(() -> new ServiceException("order_not_found", "no such order"));
    }
    public List<Order> findByCustomer(String customerId) { return orderRepo.findByCustomer(customerId); }

    // UC-09 — cancel + payment void with success/failure branches.
    public Order cancel(Customer customer, String orderId) {
        Order order = findOrThrow(orderId, customer);
        if (!order.isCancellable())
            throw new ServiceException("not_cancellable",
                "order is already " + order.getStatus() + " and can no longer be cancelled");
        boolean voided = paymentGateway.voidAuthorization(order.getTransaction().getGatewayTxnId());
        if (!voided)
            throw new ServiceException("void_failed",
                "we couldn't reverse the payment automatically — please contact support");
        order.getTransaction().setStatus(TxnStatus.VOIDED);
        order.setStatus(OrderStatus.CANCELLED);
        // restore stock
        for (LineItem li : order.getLineItems()) {
            li.getItem().setStockCount(li.getItem().getStockCount() + li.getQuantity());
        }
        orderRepo.save(order);
        notify.broadcast(order.getId(), "ORDER_CANCELLED",
            "Order " + order.getId() + " has been cancelled.");
        return order;
    }

    // UC-10 — rate (extends UC-08).
    public Rating rate(Customer customer, String orderId, int stars, String comment) {
        Order order = findOrThrow(orderId, customer);
        if (order.getStatus() != OrderStatus.DELIVERED)
            throw new ServiceException("not_rateable", "you can only rate delivered orders");
        if (order.getRating() != null)
            throw new ServiceException("already_rated", "this order is already rated");
        Rating r = new Rating(order, stars, comment);
        order.setRating(r);
        orderRepo.save(order);
        // Update store's rolling rating (simple recompute).
        Store s = order.getStore();
        float current = s.getRating();
        s.setRating((current * 0.9f) + (stars * 0.1f));
        return r;
    }

    // ETA helper used by the UI.
    public String etaText(Order o) {
        if (o.getStatus().isTerminal()) return o.getStatus().name();
        if (o.getTimeWindow() == null) return "";
        return o.getTimeWindow().display();
    }
    public LocalDateTime now() { return LocalDateTime.now(); }
}
