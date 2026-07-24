package com.grocerygo.model;

public class Substitution {
    private final Order order;
    private final Item originalItem;
    private final Item substituteItem;
    private SubStatus status;

    public Substitution(Order order, Item original, Item substitute) {
        this.order = order; this.originalItem = original; this.substituteItem = substitute;
        this.status = SubStatus.PROPOSED;
    }
    public Order getOrder()           { return order; }
    public Item getOriginalItem()     { return originalItem; }
    public Item getSubstituteItem()   { return substituteItem; }
    public SubStatus getStatus()      { return status; }
    public void accept()  { this.status = SubStatus.ACCEPTED; }
    public void decline() { this.status = SubStatus.DECLINED; }
}
