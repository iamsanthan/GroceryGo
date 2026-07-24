package com.grocerygo.server;

import com.grocerygo.util.Json;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HttpUtil {
    private HttpUtil() {}

    public static String body(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    @SuppressWarnings("unchecked")
    public static Map<String,Object> jsonBody(HttpExchange ex) throws IOException {
        String s = body(ex);
        if (s == null || s.isBlank()) return new LinkedHashMap<>();
        Object o = Json.parse(s);
        if (o instanceof Map<?,?> m) return (Map<String,Object>) m;
        throw new IllegalArgumentException("expected JSON object");
    }

    public static Map<String,String> query(HttpExchange ex) {
        Map<String,String> q = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null || raw.isEmpty()) return q;
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            if (i < 0) q.put(decode(pair), "");
            else q.put(decode(pair.substring(0, i)), decode(pair.substring(i + 1)));
        }
        return q;
    }
    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    public static String pathTail(HttpExchange ex, String prefix) {
        String p = ex.getRequestURI().getPath();
        if (!p.startsWith(prefix)) return "";
        return p.substring(prefix.length());
    }

    public static void sendJson(HttpExchange ex, int status, Object body) throws IOException {
        byte[] bytes = Json.encode(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(bytes); }
    }
    public static void sendErr(HttpExchange ex, int status, String code, String message) throws IOException {
        Map<String,Object> err = new LinkedHashMap<>();
        err.put("error", code);
        err.put("message", message);
        sendJson(ex, status, err);
    }
    public static void sendText(HttpExchange ex, int status, String text, String contentType) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(bytes); }
    }
    public static void sendBytes(HttpExchange ex, int status, byte[] bytes, String contentType) throws IOException {
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) { out.write(bytes); }
    }
    public static String header(HttpExchange ex, String name) {
        return ex.getRequestHeaders().getFirst(name);
    }
}
