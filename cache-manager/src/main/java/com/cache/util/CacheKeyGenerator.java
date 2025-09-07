package com.cache.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class CacheKeyGenerator {

    public static String generateKey(String prefix, Object... params) {
        StringBuilder keyBuilder = new StringBuilder();

        if (prefix != null && !prefix.isEmpty()) {
            keyBuilder.append(prefix).append(":");
        }

        for (int i = 0; i < params.length; i++) {
            keyBuilder.append(params[i]);
            if (i < params.length - 1) {
                keyBuilder.append(":");
            }
        }

        return keyBuilder.toString();
    }

    public static String generateHashKey(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hashBytes = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error generating hash key", e);
        }
    }
}
