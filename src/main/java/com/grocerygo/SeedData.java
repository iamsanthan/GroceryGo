package com.grocerygo;

import com.grocerygo.model.*;
import com.grocerygo.repo.StoreRepository;
import com.grocerygo.repo.UserRepository;
import com.grocerygo.util.Ids;
import com.grocerygo.util.Passwords;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.EnumSet;

// Pre-populates stores, items, and demo accounts so the app is usable on first start.
final class SeedData {
    private SeedData() {}

    static void load(UserRepository users, StoreRepository stores) {
        // Stores around Lincoln Park, Chicago (close to the lat/lng used by the default list endpoint)
        Store jewel = new Store(
            "store-jewel", "Jewel-Osco — Lincoln Park",
            new Address("2940 N Ashland Ave", "Chicago", "IL", "60657", "USA"),
            new GeoPoint(41.9355, -87.6688),
            4.7f,
            EnumSet.of(FulfillmentMode.PICKUP, FulfillmentMode.DELIVERY),
            LocalTime.of(6, 0), LocalTime.of(23, 0));
        Store whole = new Store(
            "store-wholefoods", "Whole Foods Market",
            new Address("1550 N Kingsbury St", "Chicago", "IL", "60642", "USA"),
            new GeoPoint(41.9094, -87.6498),
            4.6f,
            EnumSet.of(FulfillmentMode.DELIVERY),
            LocalTime.of(7, 0), LocalTime.of(22, 0));
        Store mariano = new Store(
            "store-marianos", "Mariano's Halsted",
            new Address("1800 N Halsted St", "Chicago", "IL", "60614", "USA"),
            new GeoPoint(41.9145, -87.6478),
            4.5f,
            EnumSet.of(FulfillmentMode.PICKUP, FulfillmentMode.DELIVERY),
            LocalTime.of(6, 0), LocalTime.of(0, 0).minusMinutes(1).plusHours(0)); // 23:59
        stockJewel(jewel);
        stockWhole(whole);
        stockMariano(mariano);
        stores.save(jewel); stores.save(whole); stores.save(mariano);

        // Demo customer
        Customer santhan = new Customer(Ids.nextId("u"), "Santhan",
            "santhan@example.com", Passwords.hash("GroceryGo!"));
        santhan.getAddresses().add(new Address("2350 N Clifton Ave, Apt 4B", "Chicago", "IL", "60614", "USA"));
        santhan.getPaymentMethods().add(new PaymentMethod("tok_visa_4242", "4242",
            YearMonth.of(2027, 8), "Visa"));
        users.save(santhan);

        // Demo associate + driver
        StoreAssociate alex = new StoreAssociate(Ids.nextId("u"), "Alex",
            "alex@grocerygo.com", Passwords.hash("GroceryGo!"), jewel);
        users.save(alex);

        DeliveryDriver maria = new DeliveryDriver(Ids.nextId("u"), "Maria",
            "maria@grocerygo.com", Passwords.hash("GroceryGo!"), "Toyota Camry · ABC-2814");
        users.save(maria);
    }

    private static void stockJewel(Store s) {
        add(s, "Bananas",         "Produce", 0.59, "lb",  150);
        add(s, "Avocados",        "Produce", 1.29, "ea",   80);
        add(s, "Roma Tomatoes",   "Produce", 1.99, "lb",   60);
        add(s, "Whole Milk",      "Dairy",   3.49, "gal",  40);
        add(s, "Greek Yogurt",    "Dairy",   5.99, "32oz", 30);
        add(s, "Eggs (12 ct)",    "Dairy",   3.79, "doz",  50);
        add(s, "Sourdough Loaf",  "Bakery",  4.99, "ea",   24);
        add(s, "Croissants (4)",  "Bakery",  5.49, "pack", 20);
        add(s, "Boneless Chicken","Meat",    6.49, "lb",   30);
        add(s, "Ground Beef 80/20","Meat",   7.99, "lb",   25);
        add(s, "Rice 5lb",        "Pantry",  9.99, "bag",  40);
        add(s, "Olive Oil",       "Pantry", 12.99, "btl",  20);
    }
    private static void stockWhole(Store s) {
        add(s, "Organic Bananas",  "Produce", 0.79, "lb",  100);
        add(s, "Hass Avocados",    "Produce", 1.99, "ea",   50);
        add(s, "Heirloom Tomatoes","Produce", 3.49, "lb",   30);
        add(s, "Almond Milk",      "Dairy",   4.49, "qt",   40);
        add(s, "Free-Range Eggs",  "Dairy",   5.49, "doz",  30);
        add(s, "Whole Wheat Bread","Bakery",  4.49, "loaf", 25);
        add(s, "Wild-Caught Salmon","Meat",  14.99, "lb",   18);
        add(s, "Quinoa 2lb",       "Pantry",  7.99, "bag",  30);
        add(s, "Frozen Blueberries","Frozen", 5.99, "bag",  35);
    }
    private static void stockMariano(Store s) {
        add(s, "Bananas",          "Produce", 0.49, "lb",  120);
        add(s, "Strawberries",     "Produce", 3.99, "16oz", 30);
        add(s, "2% Milk",          "Dairy",   3.29, "gal",  35);
        add(s, "Cheddar Cheese",   "Dairy",   4.99, "8oz",  25);
        add(s, "Bagels (6)",       "Bakery",  3.99, "pack", 20);
        add(s, "Pork Tenderloin",  "Meat",    9.99, "lb",   20);
        add(s, "Pasta",            "Pantry",  1.99, "16oz", 60);
        add(s, "Tomato Sauce",     "Pantry",  2.49, "jar",  50);
        add(s, "Frozen Pizza",     "Frozen",  6.99, "ea",   40);
        add(s, "Ice Cream",        "Frozen",  5.99, "qt",   25);
    }
    private static void add(Store s, String name, String cat, double price, String unit, int stock) {
        s.getCatalog().add(new Item(Ids.nextId("it"), name, cat, Money.usd(price), unit, stock));
    }
}
