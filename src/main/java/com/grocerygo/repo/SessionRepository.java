package com.grocerygo.repo;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SessionRepository {
    public record Session(String token, String userId, Instant expiresAt) {
        public boolean isExpired() { return Instant.now().isAfter(expiresAt); }
    }
    private final Map<String, Session> byToken = new ConcurrentHashMap<>();

    public Session save(Session s) { byToken.put(s.token(), s); return s; }
    public Optional<Session> findByToken(String token) {
        Session s = byToken.get(token);
        if (s == null || s.isExpired()) { byToken.remove(token); return Optional.empty(); }
        return Optional.of(s);
    }
    public void delete(String token) { byToken.remove(token); }
}
