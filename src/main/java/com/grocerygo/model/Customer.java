package com.grocerygo.model;

import java.util.ArrayList;
import java.util.List;

public class Customer extends User {
    private final List<Address> addresses = new ArrayList<>();
    private final List<PaymentMethod> paymentMethods = new ArrayList<>();
    private Cart activeCart;

    public Customer(String id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }
    public List<Address> getAddresses()       { return addresses; }
    public List<PaymentMethod> getPaymentMethods() { return paymentMethods; }
    public Cart getActiveCart()               { return activeCart; }
    public void setActiveCart(Cart c)         { this.activeCart = c; }
    public Address primaryAddress() {
        return addresses.isEmpty() ? null : addresses.get(0);
    }
    public PaymentMethod primaryPayment() {
        return paymentMethods.isEmpty() ? null : paymentMethods.get(0);
    }
}
