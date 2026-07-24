package com.grocerygo.gateway;

import com.grocerygo.model.Money;

// Boundary interface — mirrors UC-07 Make Payment in the sequence diagrams.
public interface PaymentGateway {

    record AuthResult(boolean ok, String txnId, String declineReason) {
        public static AuthResult approved(String txnId)     { return new AuthResult(true, txnId, null); }
        public static AuthResult declined(String reason)    { return new AuthResult(false, null, reason); }
    }

    AuthResult authorizeAndCapture(Money amount, String paymentToken);

    boolean voidAuthorization(String txnId);
}
