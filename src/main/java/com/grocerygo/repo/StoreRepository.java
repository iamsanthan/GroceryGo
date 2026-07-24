package com.grocerygo.repo;

import com.grocerygo.model.GeoPoint;
import com.grocerygo.model.Store;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class StoreRepository {
    private final Map<String, Store> byId = new ConcurrentHashMap<>();

    public Store save(Store s) { byId.put(s.getId(), s); return s; }
    public Optional<Store> findById(String id) { return Optional.ofNullable(byId.get(id)); }
    public List<Store> findAll() { return new ArrayList<>(byId.values()); }
    public List<Store> findNearby(GeoPoint from, double radiusMiles) {
        List<Store> out = new ArrayList<>();
        for (Store s : byId.values()) {
            if (s.distanceMilesTo(from) <= radiusMiles) out.add(s);
        }
        out.sort(Comparator.comparingDouble(s -> s.distanceMilesTo(from)));
        return out;
    }
}
