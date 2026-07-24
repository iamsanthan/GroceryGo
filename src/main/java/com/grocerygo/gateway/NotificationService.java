package com.grocerygo.gateway;

import com.grocerygo.model.User;

public interface NotificationService {
    void notify(User user, String event, String message);
    void broadcast(String orderId, String event, String message);
}
