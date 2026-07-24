package com.grocerygo.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private final String id;
    private final Customer customer;
    private final Store store;
    private final List<LineItem> lineItems;
    private OrderStatus status;
    private final FulfillmentMode mode;
    private final TimeWindow timeWindow;
    private final Address deliveryAddress;   // null for pickup
    private DeliveryDriver driver;
    private final LocalDateTime placedAt;
    private LocalDateTime statusUpdatedAt;
    private final Money subtotal;
    private final Money deliveryFee;
    private final Money tax;
    private final Money total;
    private final List<Substitution> substitutions = new ArrayList<>();
    private Transaction transaction;
    private Rating rating;
    private String proofPhotoRef;

    public Order(String id, Customer customer, Store store, List<LineItem> lineItems,
                 FulfillmentMode mode, TimeWindow timeWindow, Address deliveryAddress,
                 Money subtotal, Money deliveryFee, Money tax, Money total) {
        this.id = id; this.customer = customer; this.store = store;
        this.lineItems = new ArrayList<>(lineItems);
        this.mode = mode; this.timeWindow = timeWindow; this.deliveryAddress = deliveryAddress;
        this.subtotal = subtotal; this.deliveryFee = deliveryFee; this.tax = tax; this.total = total;
        this.status = OrderStatus.CONFIRMED;
        this.placedAt = LocalDateTime.now();
        this.statusUpdatedAt = this.placedAt;
    }

    public String getId()                  { return id; }
    public Customer getCustomer()          { return customer; }
    public Store getStore()                { return store; }
    public List<LineItem> getLineItems()   { return lineItems; }
    public OrderStatus getStatus()         { return status; }
    public FulfillmentMode getMode()       { return mode; }
    public TimeWindow getTimeWindow()      { return timeWindow; }
    public Address getDeliveryAddress()    { return deliveryAddress; }
    public DeliveryDriver getDriver()      { return driver; }
    public void setDriver(DeliveryDriver d){ this.driver = d; }
    public LocalDateTime getPlacedAt()     { return placedAt; }
    public LocalDateTime getStatusUpdatedAt(){ return statusUpdatedAt; }
    public Money getSubtotal()             { return subtotal; }
    public Money getDeliveryFee()          { return deliveryFee; }
    public Money getTax()                  { return tax; }
    public Money getTotal()                { return total; }
    public List<Substitution> getSubstitutions() { return substitutions; }
    public Transaction getTransaction()    { return transaction; }
    public void setTransaction(Transaction t){ this.transaction = t; }
    public Rating getRating()              { return rating; }
    public void setRating(Rating r)        { this.rating = r; }
    public String getProofPhotoRef()       { return proofPhotoRef; }
    public void setProofPhotoRef(String r) { this.proofPhotoRef = r; }

    public void setStatus(OrderStatus s) {
        this.status = s;
        this.statusUpdatedAt = LocalDateTime.now();
    }
    public boolean isCancellable() {
        return status == OrderStatus.CONFIRMED;
    }
}
