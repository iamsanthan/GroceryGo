package com.grocerygo.model;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

public class Store {
    private final String id, name;
    private final Address address;
    private final GeoPoint location;
    private float rating;
    private final Set<FulfillmentMode> modes;
    private final List<Item> catalog = new ArrayList<>();
    private final LocalTime openAt, closeAt;

    public Store(String id, String name, Address address, GeoPoint location, float rating,
                 Set<FulfillmentMode> modes, LocalTime openAt, LocalTime closeAt) {
        this.id = id; this.name = name; this.address = address; this.location = location;
        this.rating = rating; this.modes = modes;
        this.openAt = openAt; this.closeAt = closeAt;
    }

    public String getId()                  { return id; }
    public String getName()                { return name; }
    public Address getAddress()            { return address; }
    public GeoPoint getLocation()          { return location; }
    public float getRating()               { return rating; }
    public void setRating(float r)         { this.rating = r; }
    public Set<FulfillmentMode> getModes() { return modes; }
    public List<Item> getCatalog()         { return catalog; }
    public LocalTime getOpenAt()           { return openAt; }
    public LocalTime getCloseAt()          { return closeAt; }

    public boolean isOpenAt(LocalDateTime t) {
        LocalTime lt = t.toLocalTime();
        return !lt.isBefore(openAt) && lt.isBefore(closeAt);
    }
    public double distanceMilesTo(GeoPoint p) {
        return location.distanceMilesTo(p);
    }
    public Item findItem(String itemId) {
        for (Item i : catalog) if (i.getId().equals(itemId)) return i;
        return null;
    }
}
