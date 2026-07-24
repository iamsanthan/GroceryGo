package com.grocerygo.model;

import java.time.LocalDateTime;

public class Rating {
    private final Order order;
    private final int stars;
    private final String comment;
    private final LocalDateTime createdAt;

    public Rating(Order order, int stars, String comment) {
        if (stars < 1 || stars > 5) throw new IllegalArgumentException("stars must be 1..5");
        this.order = order; this.stars = stars; this.comment = comment;
        this.createdAt = LocalDateTime.now();
    }
    public Order getOrder()            { return order; }
    public int getStars()              { return stars; }
    public String getComment()         { return comment; }
    public LocalDateTime getCreatedAt(){ return createdAt; }
    public boolean validate()          { return stars >= 1 && stars <= 5; }
}
