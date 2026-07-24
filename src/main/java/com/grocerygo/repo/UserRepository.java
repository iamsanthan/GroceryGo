package com.grocerygo.repo;

import com.grocerygo.model.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// In-memory user store. Email is the natural login key.
public class UserRepository {
    private final Map<String, User> byId = new ConcurrentHashMap<>();
    private final Map<String, String> idByEmail = new ConcurrentHashMap<>();

    public User save(User u) {
        byId.put(u.getId(), u);
        idByEmail.put(u.getEmail().toLowerCase(Locale.ROOT), u.getId());
        return u;
    }
    public Optional<User> findById(String id) {
        return Optional.ofNullable(byId.get(id));
    }
    public Optional<User> findByEmail(String email) {
        String id = idByEmail.get(email.toLowerCase(Locale.ROOT));
        if (id == null) return Optional.empty();
        return Optional.ofNullable(byId.get(id));
    }
    public Optional<Customer> findCustomerById(String id) {
        User u = byId.get(id);
        return u instanceof Customer c ? Optional.of(c) : Optional.empty();
    }
    public Optional<StoreAssociate> findAssociateById(String id) {
        User u = byId.get(id);
        return u instanceof StoreAssociate a ? Optional.of(a) : Optional.empty();
    }
    public Optional<DeliveryDriver> findDriverById(String id) {
        User u = byId.get(id);
        return u instanceof DeliveryDriver d ? Optional.of(d) : Optional.empty();
    }
    public List<DeliveryDriver> findAvailableDrivers() {
        List<DeliveryDriver> out = new ArrayList<>();
        for (User u : byId.values())
            if (u instanceof DeliveryDriver d && d.getCurrentOrder() == null) out.add(d);
        return out;
    }
    public List<StoreAssociate> findAssociatesByStore(String storeId) {
        List<StoreAssociate> out = new ArrayList<>();
        for (User u : byId.values())
            if (u instanceof StoreAssociate a && a.getAssignedStore() != null
                && a.getAssignedStore().getId().equals(storeId)) out.add(a);
        return out;
    }
}
