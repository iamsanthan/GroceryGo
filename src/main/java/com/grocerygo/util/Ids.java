package com.grocerygo.util;

import java.security.SecureRandom;

public final class Ids {
    private static final SecureRandom RNG = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();
    private Ids() {}

    public static String nextId(String prefix) {
        StringBuilder sb = new StringBuilder(prefix).append('-');
        for (int i = 0; i < 10; i++) sb.append(HEX[RNG.nextInt(16)]);
        return sb.toString();
    }
    public static String session() {
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; i++) sb.append(HEX[RNG.nextInt(16)]);
        return sb.toString();
    }
}
