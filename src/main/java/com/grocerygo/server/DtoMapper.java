package com.grocerygo.server;

import com.grocerygo.model.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Hand-rolled JSON DTOs — keeps the network shape independent from the domain model.
public final class DtoMapper {
    private DtoMapper() {}

    public static Map<String,Object> store(Store s, GeoPoint from) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getName());
        m.put("address", s.getAddress().oneLine());
        m.put("rating", round(s.getRating(), 2));
        m.put("distanceMiles", from == null ? null : round(s.distanceMilesTo(from), 1));
        m.put("modes", modes(s.getModes()));
        m.put("openAt", s.getOpenAt().toString());
        m.put("closeAt", s.getCloseAt().toString());
        m.put("itemCount", s.getCatalog().size());
        return m;
    }
    private static List<String> modes(Set<FulfillmentMode> ms) {
        List<String> out = new ArrayList<>();
        for (FulfillmentMode m : ms) out.add(m.name());
        return out;
    }
    public static Map<String,Object> item(Item it) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("id", it.getId());
        m.put("name", it.getName());
        m.put("category", it.getCategory());
        m.put("price", it.getPrice().doubleValue());
        m.put("unit", it.getUnit());
        m.put("stock", it.getStockCount());
        m.put("available", it.isAvailable());
        return m;
    }
    public static Map<String,Object> cart(Cart c) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("storeId", c.getStore() == null ? null : c.getStore().getId());
        m.put("storeName", c.getStore() == null ? null : c.getStore().getName());
        m.put("itemCount", c.getItemCount());
        m.put("subtotal", c.getSubtotal().doubleValue());
        List<Map<String,Object>> lis = new ArrayList<>();
        for (LineItem li : c.getLineItems()) lis.add(lineItem(li));
        m.put("lineItems", lis);
        return m;
    }
    public static Map<String,Object> lineItem(LineItem li) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("itemId", li.getItem().getId());
        m.put("name", li.getItem().getName());
        m.put("unit", li.getItem().getUnit());
        m.put("price", li.getItem().getPrice().doubleValue());
        m.put("quantity", li.getQuantity());
        m.put("subtotal", li.getSubtotal().doubleValue());
        m.put("picked", li.isPicked());
        return m;
    }
    public static Map<String,Object> order(Order o) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("status", o.getStatus().name());
        m.put("mode", o.getMode().name());
        m.put("storeId", o.getStore().getId());
        m.put("storeName", o.getStore().getName());
        m.put("customerName", o.getCustomer().getName());
        if (o.getDeliveryAddress() != null) m.put("deliveryAddress", o.getDeliveryAddress().oneLine());
        m.put("placedAt", o.getPlacedAt().toString());
        m.put("statusUpdatedAt", o.getStatusUpdatedAt().toString());
        m.put("timeWindow", o.getTimeWindow() == null ? null : o.getTimeWindow().display());
        m.put("subtotal", o.getSubtotal().doubleValue());
        m.put("deliveryFee", o.getDeliveryFee().doubleValue());
        m.put("tax", o.getTax().doubleValue());
        m.put("total", o.getTotal().doubleValue());
        m.put("isCancellable", o.isCancellable());
        m.put("driver", o.getDriver() == null ? null : driver(o.getDriver()));
        m.put("rating", o.getRating() == null ? null : rating(o.getRating()));
        List<Map<String,Object>> lis = new ArrayList<>();
        for (LineItem li : o.getLineItems()) lis.add(lineItem(li));
        m.put("lineItems", lis);
        return m;
    }
    public static Map<String,Object> driver(DeliveryDriver d) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("name", d.getName());
        m.put("rating", round(d.getRating(), 2));
        m.put("vehicle", d.getVehicle());
        return m;
    }
    public static Map<String,Object> rating(Rating r) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("stars", r.getStars());
        m.put("comment", r.getComment());
        m.put("createdAt", r.getCreatedAt().toString());
        return m;
    }
    public static Map<String,Object> user(User u) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        if (u instanceof Customer)        m.put("role", "CUSTOMER");
        else if (u instanceof StoreAssociate) m.put("role", "ASSOCIATE");
        else if (u instanceof DeliveryDriver) m.put("role", "DRIVER");
        return m;
    }
    private static double round(double v, int digits) {
        double scale = Math.pow(10, digits);
        return Math.round(v * scale) / scale;
    }
    public static String iso(LocalDateTime t) {
        return t.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}
