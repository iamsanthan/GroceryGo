package com.grocerygo.model;

import java.util.ArrayList;
import java.util.List;

public class Cart {
    private final String id;
    private final Customer customer;
    private Store store;
    private final List<LineItem> lineItems = new ArrayList<>();

    public Cart(String id, Customer customer, Store store) {
        this.id = id; this.customer = customer; this.store = store;
    }

    public String getId()                  { return id; }
    public Customer getCustomer()          { return customer; }
    public Store getStore()                { return store; }
    public void setStore(Store s)          { this.store = s; }
    public List<LineItem> getLineItems()   { return lineItems; }

    public void addItem(Item item, int qty) {
        if (qty < 1) throw new IllegalArgumentException("qty must be >= 1");
        if (store != null && !store.getCatalog().contains(item))
            throw new IllegalArgumentException("item not in cart's store");
        for (LineItem li : lineItems) {
            if (li.getItem().getId().equals(item.getId())) {
                li.setQuantity(li.getQuantity() + qty);
                return;
            }
        }
        lineItems.add(new LineItem(item, qty));
    }
    public void updateQuantity(String itemId, int qty) {
        for (LineItem li : lineItems) {
            if (li.getItem().getId().equals(itemId)) {
                if (qty <= 0) lineItems.remove(li);
                else li.setQuantity(qty);
                return;
            }
        }
        throw new IllegalArgumentException("item not in cart");
    }
    public void removeItem(String itemId) {
        lineItems.removeIf(li -> li.getItem().getId().equals(itemId));
    }
    public Money getSubtotal() {
        Money m = Money.zero();
        for (LineItem li : lineItems) m = m.add(li.getSubtotal());
        return m;
    }
    public int getItemCount() {
        int n = 0;
        for (LineItem li : lineItems) n += li.getQuantity();
        return n;
    }
    public boolean isEmpty() { return lineItems.isEmpty(); }
    public void clear()      { lineItems.clear(); }
}
