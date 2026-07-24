package com.grocerygo.model;

import java.time.YearMonth;

public final class PaymentMethod {
    private final String token, last4, brand;
    private final YearMonth expiry;
    public PaymentMethod(String token, String last4, YearMonth expiry, String brand) {
        this.token = token; this.last4 = last4; this.expiry = expiry; this.brand = brand;
    }
    public String getToken()    { return token; }
    public String getLast4()    { return last4; }
    public YearMonth getExpiry(){ return expiry; }
    public String getBrand()    { return brand; }
}
