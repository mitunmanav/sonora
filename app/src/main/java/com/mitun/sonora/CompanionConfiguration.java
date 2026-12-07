package com.mitun.sonora;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Versioned, bounded preference data. Pairing credentials and setup flags are not configuration. */
public final class CompanionConfiguration {
    public static final int VERSION = 1;

    public static Map<String, Object> snapshot(Map<String, ?> stored) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> item : PrefsSchema.defaults().entrySet()) {
            Object value = stored.containsKey(item.getKey()) ? stored.get(item.getKey()) : item.getValue();
            out.put(item.getKey(), value instanceof Set ? new TreeSet<>((Set<?>) value) : value);
        }
        return out;
    }

    public static Map<String, Object> validate(Map<String, ?> patch) {
        Map<String, Object> defaults = PrefsSchema.defaults();
        if (patch == null || patch.size() > defaults.size()) throw new IllegalArgumentException("Invalid configuration");
        Map<String, Object> out = new LinkedHashMap<>();
        int size = 0;
        for (Map.Entry<String, ?> item : patch.entrySet()) {
            String key = item.getKey(); Object value = item.getValue(); Object expected = defaults.get(key);
            if (expected == null) throw new IllegalArgumentException("Unsupported setting: " + key);
            if (expected instanceof Boolean && !(value instanceof Boolean)
                    || expected instanceof Integer && !(value instanceof Integer)
                    || expected instanceof String && !(value instanceof String)
                    || expected instanceof Set && !(value instanceof Set)) throw new IllegalArgumentException("Wrong setting type: " + key);
            if (value instanceof Integer && !PrefsSchema.isValidInt(key, (Integer) value)) {
                throw new IllegalArgumentException("Setting is outside its supported range: " + key);
            }
            if (value instanceof String) {
                String text = (String) value;
                if (text.length() > 16384 || text.indexOf('\0') >= 0) throw new IllegalArgumentException("Setting is too long");
                if (PrefsSchema.ORDER.equals(key) || PrefsSchema.FAVOURITES.equals(key)) validatePackages(Arrays.asList(text.split("\\n")));
                if (PrefsSchema.WALLPAPER_URI.equals(key) && !text.isEmpty() && !(text.startsWith("content://") || text.startsWith("file://")))
                    throw new IllegalArgumentException("Wallpaper must be a readable local TV URI");
                size += text.length();
            }
            if (value instanceof Set) {
                Set<?> set = (Set<?>) value;
                if (set.size() > 1000) throw new IllegalArgumentException("Too many hidden apps");
                validatePackages(set);
                value = new TreeSet<>((Set<?>) value);
                size += value.toString().length();
            }
            if (size > 49152) throw new IllegalArgumentException("Configuration is too large");
            out.put(key, value);
        }
        return out;
    }

    private static void validatePackages(Collection<?> names) {
        if (names.size() > 1000) throw new IllegalArgumentException("Too many apps");
        for (Object item : names) {
            if (!(item instanceof String)) throw new IllegalArgumentException("Invalid app name");
            String name = (String) item;
            if (!name.isEmpty() && (name.length() > 255 || !name.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")))
                throw new IllegalArgumentException("Invalid app name");
        }
    }

    public static String revision(Map<String, ?> values) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Map.Entry<String, ?> item : new TreeMap<>(values).entrySet()) {
                Object value = item.getValue(); if (value instanceof Set) value = new TreeSet<>((Set<?>) value);
                String part = item.getKey() + ":" + value.getClass().getSimpleName() + ":" + value.toString().length() + ":" + value + "\n";
                digest.update(part.getBytes(StandardCharsets.UTF_8));
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format(Locale.US, "%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    private CompanionConfiguration() {}
}
