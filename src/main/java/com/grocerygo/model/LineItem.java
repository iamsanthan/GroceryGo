package com.grocerygo.model;

public class LineItem {
    private final Item item;
    private int quantity;
    private boolean picked;

    public LineItem(Item item, int quantity) {
        if (item == null) throw new IllegalArgumentException("item required");
        if (quantity < 1) throw new IllegalArgumentException("quantity must be >= 1");
        this.item = item; this.quantity = quantity;
    }
    public Item getItem()        { return item; }
    public int getQuantity()     { return quantity; }
    public void setQuantity(int q) {
        if (q < 1) throw new IllegalArgumentException("quantity must be >= 1");
        this.quantity = q;
    }
    public boolean isPicked()    { return picked; }
    public void setPicked(boolean p) { this.picked = p; }
    public Money getSubtotal()   { return item.getPrice().multiply(quantity); }
}
