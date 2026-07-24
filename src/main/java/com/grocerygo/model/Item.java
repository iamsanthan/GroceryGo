package com.grocerygo.model;

public class Item {
    private final String id, name, category, unit;
    private Money price;
    private int stockCount;

    public Item(String id, String name, String category, Money price, String unit, int stockCount) {
        this.id = id; this.name = name; this.category = category;
        this.price = price; this.unit = unit; this.stockCount = stockCount;
    }
    public String getId()       { return id; }
    public String getName()     { return name; }
    public String getCategory() { return category; }
    public Money getPrice()     { return price; }
    public String getUnit()     { return unit; }
    public int getStockCount()  { return stockCount; }
    public void setStockCount(int n) { this.stockCount = n; }
    public boolean isAvailable() { return stockCount > 0; }
}
