package com.mitun.sonora;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Versioned, bounded preference data. Pairing credentials and setup flags are not configuration. */
public final class CompanionConfiguration {
    public static final int VERSION = 1;
    private static final Map<String, Object> DEFAULTS = new LinkedHashMap<>();
    static {
        DEFAULTS.put("columns", 0); DEFAULTS.put("labels", 0); DEFAULTS.put("clock24", false);
        DEFAULTS.put("show_date", false); DEFAULTS.put("show_seconds", false); DEFAULTS.put("reduce_motion", false);
        DEFAULTS.put("light", false); DEFAULTS.put("performance", -1); DEFAULTS.put("search_key", true);
        DEFAULTS.put("files", false); DEFAULTS.put("ss_delay", 300); DEFAULTS.put("ss_scene", 60);
        DEFAULTS.put("ss_clock", 0); DEFAULTS.put("ss_photo_source", 0); DEFAULTS.put("mode", 0);
        DEFAULTS.put("wallpaper", 0); DEFAULTS.put("wallpaper_uri", ""); DEFAULTS.put("ss_photo_folder", "");
        DEFAULTS.put("ss_hidden", ""); DEFAULTS.put("favourites", ""); DEFAULTS.put("order", "");
        DEFAULTS.put("hidden", Collections.emptySet());
    }

    public static Map<String, Object> snapshot(Map<String, ?> stored) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> item : DEFAULTS.entrySet()) {
            Object value = stored.containsKey(item.getKey()) ? stored.get(item.getKey()) : item.getValue();
            out.put(item.getKey(), value instanceof Set ? new TreeSet<>((Set<?>) value) : value);
        }
        return out;
    }

    public static Map<String, Object> validate(Map<String, ?> patch) {
        if (patch == null || patch.size() > DEFAULTS.size()) throw new IllegalArgumentException("Invalid configuration");
        Map<String, Object> out = new LinkedHashMap<>();
        int size = 0;
        for (Map.Entry<String, ?> item : patch.entrySet()) {
            String key = item.getKey(); Object value = item.getValue(); Object expected = DEFAULTS.get(key);
            if (expected == null) throw new IllegalArgumentException("Unsupported setting: " + key);
            if (expected instanceof Boolean && !(value instanceof Boolean)
                    || expected instanceof Integer && !(value instanceof Integer)
                    || expected instanceof String && !(value instanceof String)
                    || expected instanceof Set && !(value instanceof Set)) throw new IllegalArgumentException("Wrong setting type: " + key);
            if (value instanceof Integer) {
                int n = (Integer) value;
                int min = key.equals("performance") || key.equals("wallpaper") ? -1 : key.equals("ss_scene") ? 15 : 0;
                int max = key.equals("columns") ? Grid.MAX_COLUMNS : key.equals("performance") ? 2
                        : key.equals("wallpaper") ? Scenes.ALL.size() - 1 : key.equals("ss_delay") || key.equals("ss_scene") ? 86400
                        : key.equals("mode") ? 1 : 2;
                if (n < min || n > max || key.equals("columns") && n != 0 && n < Grid.MIN_COLUMNS)
                    throw new IllegalArgumentException("Setting is outside its supported range: " + key);
            }
            if (value instanceof String) {
                String text = (String) value;
                if (text.length() > 16384 || text.indexOf('\0') >= 0) throw new IllegalArgumentException("Setting is too long");
                if (key.equals("order") || key.equals("favourites")) validatePackages(Arrays.asList(text.split("\\n")));
                if(key.equals("wallpaper_uri") && !text.isEmpty() && !(text.startsWith("content://") || text.startsWith("file://")))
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
