package com.grocerygo.server;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class AppServer {
    public static HttpServer start(int port, Router router) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", router);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("\nGroceryGo server listening on http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop.\n");
        return server;
    }
}
