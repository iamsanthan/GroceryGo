package com.grocerygo.repo;

import com.grocerygo.model.Order;
import com.grocerygo.model.OrderStatus;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class OrderRepository {
    private final Map<String, Order> byId = new ConcurrentHashMap<>();

    public Order save(Order o)                 { byId.put(o.getId(), o); return o; }
    public Optional<Order> findById(String id) { return Optional.ofNullable(byId.get(id)); }
    public List<Order> findByCustomer(String customerId) {
        List<Order> out = new ArrayList<>();
        for (Order o : byId.values())
            if (o.getCustomer().getId().equals(customerId)) out.add(o);
        out.sort(Comparator.comparing(Order::getPlacedAt).reversed());
        return out;
    }
    public Optional<Order> findOldestByStatusAndStore(OrderStatus status, String storeId) {
        Order best = null;
        for (Order o : byId.values()) {
            if (o.getStatus() == status && o.getStore().getId().equals(storeId)) {
                if (best == null || o.getPlacedAt().isBefore(best.getPlacedAt())) best = o;
            }
        }
        return Optional.ofNullable(best);
    }
    public Optional<Order> findOldestReadyForDriver() {
        Order best = null;
        for (Order o : byId.values()) {
            if (o.getStatus() == OrderStatus.AWAITING_DRIVER) {
                if (best == null || o.getPlacedAt().isBefore(best.getPlacedAt())) best = o;
            }
        }
        return Optional.ofNullable(best);
    }

    public java.util.List<com.grocerygo.model.Order> findByStore(String storeId) {
        java.util.List<com.grocerygo.model.Order> out = new java.util.ArrayList<>();
        for (com.grocerygo.model.Order o : byId.values())
            if (o.getStore().getId().equals(storeId)) out.add(o);
        out.sort(java.util.Comparator.comparing(com.grocerygo.model.Order::getPlacedAt).reversed());
        return out;
    }
    public List<Order> findByDriver(String driverId) {
        List<Order> out = new ArrayList<>();
        for (Order o : byId.values())
            if (o.getDriver() != null && o.getDriver().getId().equals(driverId)) out.add(o);
        out.sort(Comparator.comparing(Order::getPlacedAt).reversed());
        return out;
    }
}
