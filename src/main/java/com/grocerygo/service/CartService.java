package com.grocerygo.service;

import com.grocerygo.model.*;
import com.grocerygo.repo.CartRepository;
import com.grocerygo.repo.StoreRepository;
import com.grocerygo.util.Ids;
import java.util.Optional;

public class CartService {
    private final CartRepository carts;
    private final StoreRepository stores;

    public CartService(CartRepository carts, StoreRepository stores) {
        this.carts = carts;
        this.stores = stores;
    }

    public Cart getOrCreate(Customer customer, Store store) {
        Optional<Cart> existing = carts.findByCustomer(customer.getId());
        if (existing.isPresent()) {
            Cart c = existing.get();
            if (c.getStore() == null || c.getStore().getId().equals(store.getId())) {
                if (c.getStore() == null) c.setStore(store);
                return c;
            }
            // Different store: start fresh (Phase 1 NFR: cart is scoped to one store).
            c.clear();
            c.setStore(store);
            return c;
        }
        Cart c = new Cart(Ids.nextId("cart"), customer, store);
        customer.setActiveCart(c);
        return carts.save(c);
    }

    public Cart addItem(Customer customer, String storeId, String itemId, int qty) {
        Store store = stores.findById(storeId)
            .orElseThrow(() -> new ServiceException("store_not_found", "no such store"));
        Item item = store.findItem(itemId);
        if (item == null) throw new ServiceException("item_not_found", "no such item in this store");
        if (!item.isAvailable()) throw new ServiceException("out_of_stock", item.getName() + " is out of stock");
        Cart cart = getOrCreate(customer, store);
        cart.addItem(item, qty);
        return carts.save(cart);
    }

    public Cart updateQuantity(Customer customer, String itemId, int qty) {
        Cart cart = currentOrThrow(customer);
        cart.updateQuantity(itemId, qty);
        return carts.save(cart);
    }
    public Cart removeItem(Customer customer, String itemId) {
        Cart cart = currentOrThrow(customer);
        cart.removeItem(itemId);
        return carts.save(cart);
    }
    public Cart currentOrThrow(Customer customer) {
        return carts.findByCustomer(customer.getId())
            .orElseThrow(() -> new ServiceException("cart_empty", "no active cart"));
    }
    public Optional<Cart> findByCustomer(String customerId) {
        return carts.findByCustomer(customerId);
    }
    public void validate(Cart cart) {
        if (cart == null || cart.isEmpty())
            throw new ServiceException("cart_empty", "cart is empty");
        for (LineItem li : cart.getLineItems()) {
            if (li.getItem().getStockCount() < li.getQuantity())
                throw new ServiceException("out_of_stock",
                    li.getItem().getName() + " only has " + li.getItem().getStockCount() + " left");
        }
    }
    public void clear(Customer customer) {
        Cart c = carts.findByCustomer(customer.getId()).orElse(null);
        if (c != null) { c.clear(); carts.save(c); }
    }
}
