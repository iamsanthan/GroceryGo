package com.grocerygo.service;

import com.grocerygo.model.*;
import com.grocerygo.repo.StoreRepository;
import java.util.*;

public class CatalogService {
    private final StoreRepository stores;

    public CatalogService(StoreRepository stores) { this.stores = stores; }

    public List<Store> findNearbyStores(double lat, double lng, double radiusMiles) {
        return stores.findNearby(new GeoPoint(lat, lng), radiusMiles);
    }

    public List<Item> browseItems(String storeId, String category, String query) {
        Store store = stores.findById(storeId)
            .orElseThrow(() -> new ServiceException("store_not_found", "no such store"));
        String q = query == null ? null : query.trim().toLowerCase(Locale.ROOT);
        List<Item> out = new ArrayList<>();
        for (Item it : store.getCatalog()) {
            if (category != null && !category.isBlank() && !"All".equalsIgnoreCase(category)
                    && !it.getCategory().equalsIgnoreCase(category)) continue;
            if (q != null && !q.isEmpty()
                    && !it.getName().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(it);
        }
        return out;
    }

    public Item findSubstitute(Store store, Item outOfStock) {
        // Same category, in stock, closest price — first match wins.
        Item best = null;
        double bestDelta = Double.MAX_VALUE;
        for (Item it : store.getCatalog()) {
            if (it == outOfStock) continue;
            if (!it.isAvailable()) continue;
            if (!it.getCategory().equalsIgnoreCase(outOfStock.getCategory())) continue;
            double delta = Math.abs(it.getPrice().doubleValue() - outOfStock.getPrice().doubleValue());
            if (delta < bestDelta) { best = it; bestDelta = delta; }
        }
        return best;
    }
}
