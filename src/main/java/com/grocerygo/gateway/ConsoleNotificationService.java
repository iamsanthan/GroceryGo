package com.grocerygo.gateway;

import com.grocerygo.model.User;

// Prints to stdout — visible in the server console during the demo.
// In production this would integrate with FCM/APNs/SMTP per FR-08/Phase 1.
public class ConsoleNotificationService implements NotificationService {

    @Override
    public void notify(User user, String event, String message) {
        System.out.printf("[Notify] -> %-32s | %-22s | %s%n", user.getEmail(), event, message);
    }
    @Override
    public void broadcast(String orderId, String event, String message) {
        System.out.printf("[Notify] BROADCAST order=%s | %-22s | %s%n", orderId, event, message);
    }
}
