package com.grocerygo.model;

import java.time.LocalDateTime;

public class Transaction {
    private final String id;
    private final Order order;
    private final Money amount;
    private final String gatewayTxnId;
    private TxnStatus status;
    private final LocalDateTime timestamp;

    public Transaction(String id, Order order, Money amount, String gatewayTxnId, TxnStatus status) {
        this.id = id; this.order = order; this.amount = amount;
        this.gatewayTxnId = gatewayTxnId; this.status = status;
        this.timestamp = LocalDateTime.now();
    }
    public String getId()              { return id; }
    public Order getOrder()            { return order; }
    public Money getAmount()           { return amount; }
    public String getGatewayTxnId()    { return gatewayTxnId; }
    public TxnStatus getStatus()       { return status; }
    public void setStatus(TxnStatus s) { this.status = s; }
    public LocalDateTime getTimestamp(){ return timestamp; }
}
