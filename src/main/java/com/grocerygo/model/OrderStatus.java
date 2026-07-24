package com.grocerygo.model;

public enum OrderStatus {
    CONFIRMED, PREPARING, READY, AWAITING_DRIVER, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    public boolean isCancellable() { return this == CONFIRMED; }
    public boolean isTerminal()    { return this == DELIVERED || this == CANCELLED; }
}
