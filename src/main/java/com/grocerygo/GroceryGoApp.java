package com.grocerygo;

import com.grocerygo.gateway.*;
import com.grocerygo.model.*;
import com.grocerygo.repo.*;
import com.grocerygo.server.*;
import com.grocerygo.service.*;
import com.grocerygo.util.Ids;
import com.grocerygo.util.Passwords;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.EnumSet;

public class GroceryGoApp {

    public static void main(String[] args) throws Exception {
        int port = 8080;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--port") && i + 1 < args.length) port = Integer.parseInt(args[++i]);
        }

        // ---- Wire up repositories ----
        var users       = new UserRepository();
        var stores      = new StoreRepository();
        var carts       = new CartRepository();
        var orders      = new OrderRepository();
        var sessions    = new SessionRepository();

        // ---- Gateways ----
        PaymentGateway       paymentGateway = new MockPaymentGateway();
        NotificationService  notifications  = new ConsoleNotificationService();

        // ---- Services ----
        var auth          = new AuthService(users, sessions);
        var catalog       = new CatalogService(stores);
        var cartService   = new CartService(carts, stores);
        var orderService  = new OrderService(cartService, carts, orders, paymentGateway, notifications);
        var fulfillment   = new FulfillmentService(orders, users, catalog, notifications);

        // ---- Seed data ----
        SeedData.load(users, stores);

        // ---- HTTP server ----
        Router router = new Router(auth, catalog, cartService, orderService, fulfillment,
                                   users, stores, orders);
        AppServer.start(port, router);
        printDemoHints(users, stores);
    }

    private static void printDemoHints(UserRepository users, StoreRepository stores) {
        System.out.println("Demo accounts (all passwords: GroceryGo!):");
        users.findByEmail("santhan@example.com").ifPresent(c -> log(c.getId(), c.getName(), c.getEmail(), "Customer"));
        users.findByEmail("alex@grocerygo.com").ifPresent(c   -> log(c.getId(), c.getName(), c.getEmail(), "Store Associate"));
        users.findByEmail("maria@grocerygo.com").ifPresent(c  -> log(c.getId(), c.getName(), c.getEmail(), "Delivery Driver"));
        System.out.println("\nSeeded stores:");
        for (Store s : stores.findAll())
            System.out.printf("  %s  %s (%d items)%n", s.getId(), s.getName(), s.getCatalog().size());
        System.out.println();
    }
    private static void log(String id, String name, String email, String role) {
        System.out.printf("  %-12s  %-10s  %-26s  %s%n", role, name, email, id);
    }
}
