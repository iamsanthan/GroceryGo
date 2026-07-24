package com.grocerygo.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

// Salted SHA-256. Production should use bcrypt/argon2 (NFR-Security), but for the
// in-memory demo a salted hash is enough to keep raw passwords out of the heap.
public final class Passwords {
    private static final SecureRandom RNG = new SecureRandom();
    private Passwords() {}

    public static String hash(String plain) {
        byte[] salt = new byte[16];
        RNG.nextBytes(salt);
        byte[] digest = sha256(salt, plain);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(digest);
    }
    public static boolean verify(String plain, String stored) {
        if (stored == null) return false;
        int i = stored.indexOf(':');
        if (i < 0) return false;
        byte[] salt = Base64.getDecoder().decode(stored.substring(0, i));
        byte[] expected = Base64.getDecoder().decode(stored.substring(i + 1));
        byte[] actual = sha256(salt, plain);
        return MessageDigest.isEqual(expected, actual);
    }
    private static byte[] sha256(byte[] salt, String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            return md.digest(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
