package com.grocerygo.model;

public class DeliveryDriver extends User {
    private String vehicle;
    private float rating;
    private Order currentOrder;
    public DeliveryDriver(String id, String name, String email, String passwordHash, String vehicle) {
        super(id, name, email, passwordHash);
        this.vehicle = vehicle;
        this.rating = 5.0f;
    }
    public String getVehicle()    { return vehicle; }
    public float getRating()      { return rating; }
    public void setRating(float r){ this.rating = r; }
    public Order getCurrentOrder(){ return currentOrder; }
    public void setCurrentOrder(Order o) { this.currentOrder = o; }
}
