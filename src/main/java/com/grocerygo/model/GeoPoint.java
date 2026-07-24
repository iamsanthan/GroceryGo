package com.grocerygo.model;

public final class GeoPoint {
    private final double lat, lng;
    public GeoPoint(double lat, double lng) { this.lat = lat; this.lng = lng; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }

    public double distanceMilesTo(GeoPoint other) {
        double R = 3958.8;
        double dLat = Math.toRadians(other.lat - lat);
        double dLng = Math.toRadians(other.lng - lng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(other.lat))
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * R * Math.asin(Math.sqrt(a));
    }
}
