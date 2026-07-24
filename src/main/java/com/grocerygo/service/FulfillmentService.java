package com.grocerygo.service;

import com.grocerygo.gateway.NotificationService;
import com.grocerygo.model.*;
import com.grocerygo.repo.OrderRepository;
import com.grocerygo.repo.UserRepository;
import java.util.List;
import java.util.Optional;

// Implements UC-11 Fulfill Order (Store Associate) and UC-12 Update Delivery Status (Driver).
public class FulfillmentService {
    private final OrderRepository orders;
    private final UserRepository users;
    private final CatalogService catalog;
    private final NotificationService notify;

    public FulfillmentService(OrderRepository orders, UserRepository users,
                              CatalogService catalog, NotificationService notify) {
        this.orders = orders; this.users = users; this.catalog = catalog; this.notify = notify;
    }

    // ---- UC-11: associate side ----
    public Order fetchNextOrder(StoreAssociate associate) {
        Optional<Order> o = orders.findOldestByStatusAndStore(
            OrderStatus.CONFIRMED, associate.getAssignedStore().getId());
        return o.orElse(null);
    }
    public Order markPicked(StoreAssociate associate, String orderId, String itemId) {
        Order o = orderForAssociate(associate, orderId);
        if (o.getStatus() != OrderStatus.CONFIRMED && o.getStatus() != OrderStatus.PREPARING)
            throw new ServiceException("bad_state", "order is not in a pickable state");
        if (o.getStatus() == OrderStatus.CONFIRMED) {
            o.setStatus(OrderStatus.PREPARING);
            notify.notify(o.getCustomer(), "PREPARING",
                "We've started preparing your order.");
        }
        for (LineItem li : o.getLineItems()) {
            if (li.getItem().getId().equals(itemId)) { li.setPicked(true); break; }
        }
        orders.save(o);
        return o;
    }
    public Substitution proposeSubstitution(StoreAssociate associate, String orderId, String itemId) {
        Order o = orderForAssociate(associate, orderId);
        Item original = null;
        for (LineItem li : o.getLineItems())
            if (li.getItem().getId().equals(itemId)) { original = li.getItem(); break; }
        if (original == null) throw new ServiceException("item_not_in_order", "item not in this order");
        Item sub = catalog.findSubstitute(o.getStore(), original);
        if (sub == null) throw new ServiceException("no_substitute", "no in-stock substitute available");
        Substitution s = new Substitution(o, original, sub);
        o.getSubstitutions().add(s);
        orders.save(o);
        notify.notify(o.getCustomer(), "SUBSTITUTION_PROPOSED",
            "We don't have " + original.getName() + " — would " + sub.getName() + " work?");
        return s;
    }
    public Order completePick(StoreAssociate associate, String orderId) {
        Order o = orderForAssociate(associate, orderId);
        if (o.getStatus() != OrderStatus.PREPARING && o.getStatus() != OrderStatus.CONFIRMED)
            throw new ServiceException("bad_state", "order can't be marked ready from " + o.getStatus());
        if (o.getMode() == FulfillmentMode.PICKUP) {
            o.setStatus(OrderStatus.READY);
            notify.notify(o.getCustomer(), "READY_FOR_PICKUP",
                "Your order is ready for pickup at " + o.getStore().getName() + ".");
        } else {
            o.setStatus(OrderStatus.AWAITING_DRIVER);
            notify.notify(o.getCustomer(), "AWAITING_DRIVER",
                "Your order is staged for a driver.");
        }
        orders.save(o);
        return o;
    }
    private Order orderForAssociate(StoreAssociate a, String orderId) {
        Order o = orders.findById(orderId)
            .orElseThrow(() -> new ServiceException("order_not_found", "no such order"));
        if (!o.getStore().getId().equals(a.getAssignedStore().getId()))
            throw new ServiceException("forbidden", "not your store's order");
        return o;
    }

    // ---- UC-12: driver side ----
    public Order acceptDelivery(DeliveryDriver driver) {
        if (driver.getCurrentOrder() != null)
            throw new ServiceException("already_assigned", "you already have an active delivery");
        Order o = orders.findOldestReadyForDriver().orElse(null);
        if (o == null) return null;
        o.setDriver(driver);
        driver.setCurrentOrder(o);
        // Status remains AWAITING_DRIVER until driver taps "Picked up".
        orders.save(o);
        return o;
    }
    public Order markPickedUp(DeliveryDriver driver, String orderId) {
        Order o = orderForDriver(driver, orderId);
        if (o.getStatus() != OrderStatus.AWAITING_DRIVER)
            throw new ServiceException("bad_state", "can't pick up from " + o.getStatus());
        o.setStatus(OrderStatus.OUT_FOR_DELIVERY);
        notify.notify(o.getCustomer(), "OUT_FOR_DELIVERY",
            "Your order is on the way with " + driver.getName() + ".");
        orders.save(o);
        return o;
    }
    public Order markDelivered(DeliveryDriver driver, String orderId, String proofPhotoRef) {
        Order o = orderForDriver(driver, orderId);
        if (o.getStatus() != OrderStatus.OUT_FOR_DELIVERY)
            throw new ServiceException("bad_state", "can't deliver from " + o.getStatus());
        o.setStatus(OrderStatus.DELIVERED);
        o.setProofPhotoRef(proofPhotoRef == null ? "demo-photo" : proofPhotoRef);
        driver.setCurrentOrder(null);
        notify.notify(o.getCustomer(), "DELIVERED",
            "Your order has been delivered. Enjoy!");
        orders.save(o);
        return o;
    }
    private Order orderForDriver(DeliveryDriver driver, String orderId) {
        Order o = orders.findById(orderId)
            .orElseThrow(() -> new ServiceException("order_not_found", "no such order"));
        if (o.getDriver() == null || !o.getDriver().getId().equals(driver.getId()))
            throw new ServiceException("forbidden", "not your delivery");
        return o;
    }

}
