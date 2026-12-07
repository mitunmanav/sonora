package com.mitun.sonora;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single source of truth for user-configurable Sonora preference keys,
 * default values, and integer range bounds.
 *
 * Pure Java so both {@link CompanionConfiguration} and JVM unit tests share
 * the exact same contract without duplicating key names or limits.
 */
public final class PrefsSchema {
    public static final String COLUMNS = "columns";
    public static final String LABELS = "labels";
    public static final String CLOCK24 = "clock24";
    public static final String SHOW_DATE = "show_date";
    public static final String SHOW_SECONDS = "show_seconds";
    public static final String REDUCE_MOTION = "reduce_motion";
    public static final String LIGHT = "light";
    public static final String PERFORMANCE = "performance";
    public static final String SEARCH_KEY = "search_key";
    public static final String FILES = "files";
    public static final String SS_DELAY = "ss_delay";
    public static final String SS_SCENE = "ss_scene";
    public static final String SS_CLOCK = "ss_clock";
    public static final String SS_PHOTO_SOURCE = "ss_photo_source";
    public static final String MODE = "mode";
    public static final String WALLPAPER = "wallpaper";
    public static final String WALLPAPER_URI = "wallpaper_uri";
    public static final String SS_PHOTO_FOLDER = "ss_photo_folder";
    public static final String SS_HIDDEN = "ss_hidden";
    public static final String FAVOURITES = "favourites";
    public static final String ORDER = "order";
    public static final String HIDDEN = "hidden";

    private static final Map<String, Object> DEFAULTS;

    static {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put(COLUMNS, 0);
        map.put(LABELS, 0);
        map.put(CLOCK24, false);
        map.put(SHOW_DATE, false);
        map.put(SHOW_SECONDS, false);
        map.put(REDUCE_MOTION, false);
        map.put(LIGHT, false);
        map.put(PERFORMANCE, -1);
        map.put(SEARCH_KEY, true);
        map.put(FILES, false);
        map.put(SS_DELAY, 300);
        map.put(SS_SCENE, 60);
        map.put(SS_CLOCK, 0);
        map.put(SS_PHOTO_SOURCE, 0);
        map.put(MODE, 0);
        map.put(WALLPAPER, 0);
        map.put(WALLPAPER_URI, "");
        map.put(SS_PHOTO_FOLDER, "");
        map.put(SS_HIDDEN, "");
        map.put(FAVOURITES, "");
        map.put(ORDER, "");
        map.put(HIDDEN, Collections.emptySet());
        DEFAULTS = Collections.unmodifiableMap(map);
    }

    /** Unmodifiable map of all configurable preference keys and their defaults. */
    public static Map<String, Object> defaults() {
        return DEFAULTS;
    }

    /** True when {@code value} is within the supported integer bounds for {@code key}. */
    public static boolean isValidInt(String key, int value) {
        if (key == null) {
            return false;
        }
        switch (key) {
            case COLUMNS:
                return value == 0 || (value >= Grid.MIN_COLUMNS && value <= Grid.MAX_COLUMNS);
            case PERFORMANCE:
                return value >= -1 && value <= 2;
            case WALLPAPER:
                return value >= -1 && value <= Scenes.ALL.size() - 1;
            case SS_DELAY:
                return value >= 0 && value <= 86400;
            case SS_SCENE:
                return value >= 15 && value <= 86400;
            case MODE:
                return value >= 0 && value <= 1;
            case LABELS:
            case SS_CLOCK:
            case SS_PHOTO_SOURCE:
                return value >= 0 && value <= 2;
            default:
                return false;
        }
    }

    private PrefsSchema() {
    }
}
