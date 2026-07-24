package com.grocerygo.server;

import com.grocerygo.model.*;
import com.grocerygo.repo.*;
import com.grocerygo.service.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

// Routes incoming HTTP requests. Tiny dispatcher; no framework.
public class Router implements HttpHandler {

    private final AuthService auth;
    private final CatalogService catalog;
    private final CartService cartService;
    private final OrderService orderService;
    private final FulfillmentService fulfillment;
    private final UserRepository userRepo;
    private final StoreRepository storeRepo;
    private final OrderRepository orderRepo;

    public Router(AuthService auth, CatalogService catalog, CartService cartService,
                  OrderService orderService, FulfillmentService fulfillment,
                  UserRepository userRepo, StoreRepository storeRepo, OrderRepository orderRepo) {
        this.auth = auth; this.catalog = catalog; this.cartService = cartService;
        this.orderService = orderService; this.fulfillment = fulfillment;
        this.userRepo = userRepo; this.storeRepo = storeRepo; this.orderRepo = orderRepo;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        // Light access log
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        long t0 = System.nanoTime();
        try {
            route(ex, method, path);
        } catch (ServiceException se) {
            HttpUtil.sendErr(ex, statusFor(se.code()), se.code(), se.getMessage());
        } catch (IllegalArgumentException iae) {
            HttpUtil.sendErr(ex, 400, "bad_request", iae.getMessage());
        } catch (RuntimeException re) {
            re.printStackTrace();
            HttpUtil.sendErr(ex, 500, "internal_error", "something went wrong");
        } finally {
            long ms = (System.nanoTime() - t0) / 1_000_000L;
            System.out.printf("%-6s %-40s %dms%n", method, path, ms);
        }
    }

    private static int statusFor(String code) {
        return switch (code) {
            case "unauthorized" -> 401;
            case "forbidden"    -> 403;
            case "not_found", "store_not_found", "item_not_found",
                 "order_not_found"             -> 404;
            case "email_taken", "already_rated", "already_assigned" -> 409;
            default              -> 400;
        };
    }

    private void route(HttpExchange ex, String method, String path) throws IOException {
        // Static assets first
        if (method.equals("GET") && (path.equals("/") || path.equals("/index.html"))) {
            serveStatic(ex, "/index.html", "text/html; charset=utf-8"); return;
        }
        if (method.equals("GET") && path.startsWith("/static/")) {
            String name = path.substring("/static/".length());
            String ctype = guessContentType(name);
            serveStatic(ex, "/" + name, ctype); return;
        }
        if (method.equals("GET") && path.equals("/favicon.ico")) {
            HttpUtil.sendBytes(ex, 204, new byte[0], "image/x-icon"); return;
        }

        // ----- Public endpoints -----
        if (method.equals("POST") && path.equals("/api/auth/register")) { register(ex); return; }
        if (method.equals("POST") && path.equals("/api/auth/login"))    { login(ex); return; }
        if (method.equals("POST") && path.equals("/api/auth/login-as")) { loginAs(ex); return; }
        if (method.equals("GET")  && path.equals("/api/stores"))        { listStores(ex); return; }
        if (method.equals("GET")  && path.startsWith("/api/stores/") && path.endsWith("/items")) {
            String storeId = path.substring("/api/stores/".length(), path.length() - "/items".length());
            listItems(ex, storeId); return;
        }

        // ----- Authenticated endpoints -----
        User me = currentUser(ex);
        if (me == null) { HttpUtil.sendErr(ex, 401, "unauthorized", "login required"); return; }

        if (method.equals("POST") && path.equals("/api/auth/logout")) { logout(ex); return; }
        if (method.equals("GET")  && path.equals("/api/me"))           { HttpUtil.sendJson(ex, 200, DtoMapper.user(me)); return; }

        // Customer endpoints
        if (me instanceof Customer customer) {
            if (method.equals("GET")  && path.equals("/api/cart"))                  { getCart(ex, customer); return; }
            if (method.equals("POST") && path.equals("/api/cart/items"))            { addToCart(ex, customer); return; }
            if (method.equals("PUT")  && path.startsWith("/api/cart/items/"))       { updateCart(ex, customer, path.substring("/api/cart/items/".length()), "PUT"); return; }
            if (method.equals("DELETE") && path.startsWith("/api/cart/items/"))     { updateCart(ex, customer, path.substring("/api/cart/items/".length()), "DELETE"); return; }
            if (method.equals("POST") && path.equals("/api/orders"))                { placeOrder(ex, customer); return; }
            if (method.equals("GET")  && path.equals("/api/orders"))                { listOrders(ex, customer); return; }
            if (method.equals("GET")  && path.matches("/api/orders/[^/]+"))         { getOrder(ex, customer, path.substring("/api/orders/".length())); return; }
            if (method.equals("POST") && path.matches("/api/orders/[^/]+/cancel"))  {
                String id = path.substring("/api/orders/".length(), path.length() - "/cancel".length());
                cancel(ex, customer, id); return;
            }
            if (method.equals("POST") && path.matches("/api/orders/[^/]+/rating"))  {
                String id = path.substring("/api/orders/".length(), path.length() - "/rating".length());
                rate(ex, customer, id); return;
            }
        }

        // Associate endpoints
        if (me instanceof StoreAssociate associate) {
            if (method.equals("GET")  && path.equals("/api/fulfillment/queue"))     { associateQueue(ex, associate); return; }
            if (method.equals("GET")  && path.equals("/api/fulfillment/next"))      { associateNext(ex, associate); return; }
            if (method.equals("POST") && path.matches("/api/fulfillment/orders/[^/]+/pick")) {
                String id = path.substring("/api/fulfillment/orders/".length(),
                                           path.length() - "/pick".length());
                associatePick(ex, associate, id); return;
            }
            if (method.equals("POST") && path.matches("/api/fulfillment/orders/[^/]+/substitution")) {
                String id = path.substring("/api/fulfillment/orders/".length(),
                                           path.length() - "/substitution".length());
                associateSubstitute(ex, associate, id); return;
            }
            if (method.equals("POST") && path.matches("/api/fulfillment/orders/[^/]+/ready")) {
                String id = path.substring("/api/fulfillment/orders/".length(),
                                           path.length() - "/ready".length());
                associateReady(ex, associate, id); return;
            }
        }

        // Driver endpoints
        if (me instanceof DeliveryDriver driver) {
            if (method.equals("GET")  && path.equals("/api/delivery/active"))       { driverActive(ex, driver); return; }
            if (method.equals("POST") && path.equals("/api/delivery/accept"))       { driverAccept(ex, driver); return; }
            if (method.equals("POST") && path.matches("/api/delivery/orders/[^/]+/picked-up")) {
                String id = path.substring("/api/delivery/orders/".length(),
                                           path.length() - "/picked-up".length());
                driverPickedUp(ex, driver, id); return;
            }
            if (method.equals("POST") && path.matches("/api/delivery/orders/[^/]+/delivered")) {
                String id = path.substring("/api/delivery/orders/".length(),
                                           path.length() - "/delivered".length());
                driverDelivered(ex, driver, id); return;
            }
        }

        HttpUtil.sendErr(ex, 404, "not_found", "no route for " + method + " " + path);
    }

    // ---- Auth ----
    private User currentUser(HttpExchange ex) {
        String h = HttpUtil.header(ex, "Authorization");
        if (h == null || !h.startsWith("Bearer ")) return null;
        try { return auth.authenticate(h.substring(7)); }
        catch (ServiceException e) { return null; }
    }

    private void register(HttpExchange ex) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        String name = (String) b.get("name");
        String email = (String) b.get("email");
        String password = (String) b.get("password");
        Customer c = auth.register(name, email, password);
        SessionRepository.Session s = auth.login(email, password);
        Map<String,Object> resp = new LinkedHashMap<>();
        resp.put("user", DtoMapper.user(c));
        resp.put("token", s.token());
        HttpUtil.sendJson(ex, 201, resp);
    }
    private void login(HttpExchange ex) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        SessionRepository.Session s = auth.login((String) b.get("email"), (String) b.get("password"));
        User u = auth.authenticate(s.token());
        Map<String,Object> resp = new LinkedHashMap<>();
        resp.put("user", DtoMapper.user(u));
        resp.put("token", s.token());
        HttpUtil.sendJson(ex, 200, resp);
    }
    // Demo-only: log in as a known userId (so we can pop into the Associate/Driver consoles
    // from the same browser without forcing the user to remember a password).
    private void loginAs(HttpExchange ex) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        SessionRepository.Session s = auth.loginAs((String) b.get("userId"));
        User u = auth.authenticate(s.token());
        Map<String,Object> resp = new LinkedHashMap<>();
        resp.put("user", DtoMapper.user(u));
        resp.put("token", s.token());
        HttpUtil.sendJson(ex, 200, resp);
    }
    private void logout(HttpExchange ex) throws IOException {
        String h = HttpUtil.header(ex, "Authorization");
        if (h != null && h.startsWith("Bearer ")) auth.logout(h.substring(7));
        HttpUtil.sendJson(ex, 200, Map.of("ok", true));
    }

    // ---- Catalog ----
    private void listStores(HttpExchange ex) throws IOException {
        Map<String,String> q = HttpUtil.query(ex);
        double lat = parseD(q.get("lat"), 41.9214);   // default near Lincoln Park, Chicago
        double lng = parseD(q.get("lng"), -87.6539);
        double radius = parseD(q.get("radius"), 5.0);
        List<Map<String,Object>> out = new ArrayList<>();
        for (Store s : catalog.findNearbyStores(lat, lng, radius))
            out.add(DtoMapper.store(s, new GeoPoint(lat, lng)));
        HttpUtil.sendJson(ex, 200, out);
    }
    private void listItems(HttpExchange ex, String storeId) throws IOException {
        Map<String,String> q = HttpUtil.query(ex);
        String cat = q.get("category");
        String search = q.get("q");
        List<Map<String,Object>> out = new ArrayList<>();
        for (Item it : catalog.browseItems(storeId, cat, search)) out.add(DtoMapper.item(it));
        Map<String,Object> resp = new LinkedHashMap<>();
        Store s = storeRepo.findById(storeId).orElse(null);
        resp.put("store", s == null ? null : DtoMapper.store(s, null));
        resp.put("items", out);
        HttpUtil.sendJson(ex, 200, resp);
    }

    // ---- Cart ----
    private void getCart(HttpExchange ex, Customer me) throws IOException {
        Cart c = cartService.findByCustomer(me.getId()).orElse(null);
        if (c == null) { HttpUtil.sendJson(ex, 200, Map.of("lineItems", List.of(), "itemCount", 0)); return; }
        HttpUtil.sendJson(ex, 200, DtoMapper.cart(c));
    }
    private void addToCart(HttpExchange ex, Customer me) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        Cart c = cartService.addItem(me, (String) b.get("storeId"), (String) b.get("itemId"), ((Number) b.get("quantity")).intValue());
        HttpUtil.sendJson(ex, 200, DtoMapper.cart(c));
    }
    private void updateCart(HttpExchange ex, Customer me, String itemId, String method) throws IOException {
        Cart c;
        if (method.equals("DELETE")) c = cartService.removeItem(me, itemId);
        else {
            Map<String,Object> b = HttpUtil.jsonBody(ex);
            c = cartService.updateQuantity(me, itemId, ((Number) b.get("quantity")).intValue());
        }
        HttpUtil.sendJson(ex, 200, DtoMapper.cart(c));
    }

    // ---- Orders ----
    private void placeOrder(HttpExchange ex, Customer me) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        FulfillmentMode mode = FulfillmentMode.valueOf(((String) b.get("mode")).toUpperCase());
        String paymentToken = (String) b.getOrDefault("paymentToken", "tok_visa_4242");
        Address addr = null;
        if (mode == FulfillmentMode.DELIVERY) {
            if (b.get("deliveryAddress") instanceof Map<?,?> addrMap) {
                addr = new Address(
                    s(addrMap, "street"), s(addrMap, "city"), s(addrMap, "state"),
                    s(addrMap, "zip"), s(addrMap, "country"));
            } else {
                addr = me.primaryAddress();
            }
        }
        LocalDateTime start = LocalDateTime.now().plusMinutes(25);
        LocalDateTime end = start.plusMinutes(30);
        if (b.get("windowStart") != null) {
            try { start = LocalDateTime.parse((String) b.get("windowStart")); end = start.plusMinutes(30); }
            catch (Exception ignore) {}
        }
        TimeWindow tw = new TimeWindow(start, end);
        Order o = orderService.placeOrder(me, mode, tw, addr, paymentToken);
        HttpUtil.sendJson(ex, 201, DtoMapper.order(o));
    }
    private static String s(Map<?,?> m, String k) {
        Object v = m.get(k);
        return v == null ? null : String.valueOf(v);
    }
    private void listOrders(HttpExchange ex, Customer me) throws IOException {
        List<Map<String,Object>> out = new ArrayList<>();
        for (Order o : orderService.findByCustomer(me.getId())) out.add(DtoMapper.order(o));
        HttpUtil.sendJson(ex, 200, out);
    }
    private void getOrder(HttpExchange ex, Customer me, String id) throws IOException {
        HttpUtil.sendJson(ex, 200, DtoMapper.order(orderService.findOrThrow(id, me)));
    }
    private void cancel(HttpExchange ex, Customer me, String id) throws IOException {
        HttpUtil.sendJson(ex, 200, DtoMapper.order(orderService.cancel(me, id)));
    }
    private void rate(HttpExchange ex, Customer me, String id) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        int stars = ((Number) b.get("stars")).intValue();
        String comment = (String) b.getOrDefault("comment", "");
        orderService.rate(me, id, stars, comment);
        HttpUtil.sendJson(ex, 200, DtoMapper.order(orderService.findOrThrow(id, me)));
    }

    // ---- Associate (UC-11) ----
    private void associateQueue(HttpExchange ex, StoreAssociate me) throws IOException {
        String storeId = me.getAssignedStore().getId();
        List<Map<String,Object>> out = new ArrayList<>();
        for (Order o : orderRepo.findByStore(storeId)) out.add(DtoMapper.order(o));
        HttpUtil.sendJson(ex, 200, out);
    }
    private void associateNext(HttpExchange ex, StoreAssociate me) throws IOException {
        Order o = fulfillment.fetchNextOrder(me);
        HttpUtil.sendJson(ex, 200, o == null ? Map.of() : DtoMapper.order(o));
    }
    private void associatePick(HttpExchange ex, StoreAssociate me, String orderId) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        Order o = fulfillment.markPicked(me, orderId, (String) b.get("itemId"));
        HttpUtil.sendJson(ex, 200, DtoMapper.order(o));
    }
    private void associateSubstitute(HttpExchange ex, StoreAssociate me, String orderId) throws IOException {
        Map<String,Object> b = HttpUtil.jsonBody(ex);
        Substitution s = fulfillment.proposeSubstitution(me, orderId, (String) b.get("itemId"));
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("original", s.getOriginalItem().getName());
        m.put("substitute", DtoMapper.item(s.getSubstituteItem()));
        m.put("status", s.getStatus().name());
        HttpUtil.sendJson(ex, 200, m);
    }
    private void associateReady(HttpExchange ex, StoreAssociate me, String orderId) throws IOException {
        Order o = fulfillment.completePick(me, orderId);
        HttpUtil.sendJson(ex, 200, DtoMapper.order(o));
    }

    // ---- Driver (UC-12) ----
    private void driverActive(HttpExchange ex, DeliveryDriver me) throws IOException {
        Order o = me.getCurrentOrder();
        HttpUtil.sendJson(ex, 200, o == null ? Map.of() : DtoMapper.order(o));
    }
    private void driverAccept(HttpExchange ex, DeliveryDriver me) throws IOException {
        Order o = fulfillment.acceptDelivery(me);
        if (o == null) { HttpUtil.sendJson(ex, 200, Map.of()); return; }
        HttpUtil.sendJson(ex, 200, DtoMapper.order(o));
    }
    private void driverPickedUp(HttpExchange ex, DeliveryDriver me, String id) throws IOException {
        Order o = fulfillment.markPickedUp(me, id);
        HttpUtil.sendJson(ex, 200, DtoMapper.order(o));
    }
    private void driverDelivered(HttpExchange ex, DeliveryDriver me, String id) throws IOException {
        Order o = fulfillment.markDelivered(me, id, "proof-" + LocalDate.now());
        HttpUtil.sendJson(ex, 200, DtoMapper.order(o));
    }

    // ---- Helpers ----
    private static double parseD(String s, double dflt) {
        if (s == null || s.isBlank()) return dflt;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return dflt; }
    }
    private void serveStatic(HttpExchange ex, String resource, String ctype) throws IOException {
        try (InputStream in = Router.class.getResourceAsStream("/static" + resource)) {
            if (in == null) { HttpUtil.sendErr(ex, 404, "not_found", "no such static resource"); return; }
            byte[] bytes = in.readAllBytes();
            HttpUtil.sendBytes(ex, 200, bytes, ctype);
        }
    }
    private String guessContentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (name.endsWith(".css"))  return "text/css; charset=utf-8";
        if (name.endsWith(".svg"))  return "image/svg+xml";
        if (name.endsWith(".png"))  return "image/png";
        return "application/octet-stream";
    }
}
