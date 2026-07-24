package com.grocerygo.gateway;

import com.grocerygo.model.Money;
import com.grocerygo.util.Ids;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

// Always approves except when paymentToken == "tok_decline_test" or amount > $500
// (lets us demo the decline path in the recorded video without real money).
public class MockPaymentGateway implements PaymentGateway {

    private final Map<String, Money> authorized = new ConcurrentHashMap<>();

    @Override
    public AuthResult authorizeAndCapture(Money amount, String paymentToken) {
        if (paymentToken == null || paymentToken.isBlank())
            return AuthResult.declined("invalid payment token");
        if ("tok_decline_test".equals(paymentToken))
            return AuthResult.declined("card declined by issuer");
        if (amount.doubleValue() > 500.0)
            return AuthResult.declined("amount exceeds daily limit");
        String txn = Ids.nextId("gw");
        authorized.put(txn, amount);
        System.out.println("[PaymentGateway] authorized " + amount + " => " + txn);
        return AuthResult.approved(txn);
    }

    @Override
    public boolean voidAuthorization(String txnId) {
        if (txnId == null || !authorized.containsKey(txnId)) return false;
        authorized.remove(txnId);
        System.out.println("[PaymentGateway] voided " + txnId);
        return true;
    }
}
