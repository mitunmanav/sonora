package com.mitun.sonora.tools;

import com.mitun.sonora.ui.Glyph;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Single source of truth for {@link ToolActivity} screen routes, Companion-allowed
 * destinations, and split-page sidebar glyphs.
 *
 * Adding a new tool feature requires registering one {@link Route} here; deleting
 * a feature removes one entry without hunting through multiple switches.
 */
public final class ToolRoutes {
    public static final String SETTINGS = "settings";
    public static final String QUICK = "quick";
    public static final String SOUND = "sound";
    public static final String INPUTS = "inputs";
    public static final String APPS = "apps";
    public static final String FILES = "files";
    public static final String SAVER = "saver";
    public static final String WIZARD = "wizard";

    /** Opens a tool screen inside the hosting {@link ToolActivity}. */
    @FunctionalInterface
    interface Opener {
        void open(ToolActivity host, String page);
    }

    /** Immutable descriptor for one tool screen route. */
    public static final class Route {
        public final String id;
        public final boolean companionAllowed;
        final Opener opener;

        Route(String id, boolean companionAllowed, Opener opener) {
            this.id = Objects.requireNonNull(id, "id");
            this.companionAllowed = companionAllowed;
            this.opener = Objects.requireNonNull(opener, "opener");
        }
    }

    private static final Map<String, Route> ROUTES;
    private static final Map<String, Integer> PAGE_GLYPHS;

    static {
        Map<String, Route> routes = new LinkedHashMap<>();
        register(routes, SETTINGS, true, (host, page) -> {
            SettingsPanel.show(host);
            if (page != null) {
                SettingsPanel.openPage(host, page);
            }
        });
        register(routes, QUICK, true, (host, page) -> QuickPanel.show(host));
        register(routes, SOUND, true, (host, page) -> SoundPanel.show(host));
        register(routes, INPUTS, true, (host, page) -> host.openInputs());
        register(routes, APPS, true, (host, page) -> AppPanel.show(host));
        register(routes, FILES, true, (host, page) -> ToolsPanel.openFiles(host));
        register(routes, SAVER, true, (host, page) -> SettingsPanel.openScreenSaver(host));
        register(routes, WIZARD, true, (host, page) -> host.openWizard());
        ROUTES = Collections.unmodifiableMap(routes);

        Map<String, Integer> glyphs = new LinkedHashMap<>();
        glyphs.put("Quick settings", Glyph.SLIDERS);
        glyphs.put("Home Screen", Glyph.HOME);
        glyphs.put("Clock", Glyph.CLOCK);
        glyphs.put("Screen Saver", Glyph.SAVER);
        glyphs.put("Apps", Glyph.APPS);
        glyphs.put("Tools", Glyph.TOOLS);
        glyphs.put("System", Glyph.INFO);
        glyphs.put("Device", Glyph.INFO);
        glyphs.put("Sound", Glyph.SOUND);
        glyphs.put("Inputs", Glyph.DISPLAY);
        glyphs.put("Debloat", Glyph.APPS);
        glyphs.put("Setup guide", Glyph.TOOLS);
        glyphs.put("Set up Sonora", Glyph.TOOLS);
        glyphs.put("Favourites", Glyph.STAR);
        PAGE_GLYPHS = Collections.unmodifiableMap(glyphs);
    }

    private static void register(Map<String, Route> map, String id, boolean companionAllowed, Opener opener) {
        if (map.put(id, new Route(id, companionAllowed, opener)) != null) {
            throw new IllegalStateException("Duplicate tool route: " + id);
        }
    }

    /** Resolves a route id, falling back to {@link #SETTINGS} for unknown or null values. */
    public static Route resolve(String screen) {
        if (screen == null) {
            return ROUTES.get(SETTINGS);
        }
        Route route = ROUTES.get(screen);
        return route != null ? route : ROUTES.get(SETTINGS);
    }

    /** True when the phone companion is allowed to open this screen id. */
    public static boolean isCompanionAllowed(String screen) {
        if (screen == null) {
            return false;
        }
        Route route = ROUTES.get(screen);
        return route != null && route.companionAllowed;
    }

    /** Unmodifiable set of all registered route ids. */
    public static Set<String> ids() {
        return ROUTES.keySet();
    }

    /** The sidebar glyph for a screen title, defaulting to {@link Glyph#GEAR}. */
    public static int glyphForTitle(String title) {
        if (title == null) {
            return Glyph.GEAR;
        }
        Integer glyph = PAGE_GLYPHS.get(title);
        return glyph != null ? glyph : Glyph.GEAR;
    }

    /** Opens the resolved route on the given {@link ToolActivity}. */
    static void open(ToolActivity host, String screen, String page) {
        Route route = resolve(screen);
        route.opener.open(host, page);
    }

    private ToolRoutes() {
    }
}
