package com.grocerygo.repo;

import com.grocerygo.model.Cart;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class CartRepository {
    private final Map<String, Cart> byCustomer = new ConcurrentHashMap<>();
    public Cart save(Cart c)                       { byCustomer.put(c.getCustomer().getId(), c); return c; }
    public Optional<Cart> findByCustomer(String customerId) { return Optional.ofNullable(byCustomer.get(customerId)); }
    public void delete(String customerId)          { byCustomer.remove(customerId); }
}
