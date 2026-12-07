package com.mitun.sonora;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class CompanionConfigurationTest {
    @Test public void rejectsUnknownSecretAndWrongTypesBeforeReturningAnyPatch() {
        Map<String,Object> patch = new HashMap<>(); patch.put("light", true); patch.put("cookie", "secret");
        assertThrows(IllegalArgumentException.class, () -> CompanionConfiguration.validate(patch));
        patch.clear(); patch.put("columns", "4");
        assertThrows(IllegalArgumentException.class, () -> CompanionConfiguration.validate(patch));
        patch.put("columns", 9);
        assertThrows(IllegalArgumentException.class, () -> CompanionConfiguration.validate(patch));
    }
    @Test public void snapshotExcludesSetupAndSecretsAndDoesNotBorrowMutableSets() {
        Map<String,Object> raw = new HashMap<>(); raw.put("cookie", "secret"); raw.put("welcome", true);
        Set<String> hidden = new HashSet<>(Arrays.asList("com.example.app")); raw.put("hidden", hidden);
        Map<String,Object> snapshot = CompanionConfiguration.snapshot(raw); hidden.clear();
        assertFalse(snapshot.containsKey("cookie")); assertFalse(snapshot.containsKey("welcome"));
        assertEquals(1, ((Set<?>) snapshot.get("hidden")).size());
    }
    @Test public void revisionDetectsEditsButIgnoresMapAndSetIterationOrder() {
        Map<String,Object> a = new HashMap<>(); a.put("hidden", new HashSet<>(Arrays.asList("a.b", "a.c"))); a.put("light", false);
        Map<String,Object> b = new LinkedHashMap<>(); b.put("light", false); b.put("hidden", new TreeSet<>(Arrays.asList("a.c", "a.b")));
        assertEquals(CompanionConfiguration.revision(a), CompanionConfiguration.revision(b));
        b.put("light", true); assertNotEquals(CompanionConfiguration.revision(a), CompanionConfiguration.revision(b));
    }
    @Test public void preservesLeadingZeroTextAndBoundsConfiguration() {
        Map<String,Object> patch = new HashMap<>(); patch.put("ss_delay", 0); patch.put("ss_scene", 15);
        patch.put("order", "com.example.one\ncom.example.two");
        assertEquals(patch, CompanionConfiguration.validate(patch));
        patch.put("hidden", new HashSet<>(Arrays.asList("com.example.app;reboot")));
        assertThrows(IllegalArgumentException.class, () -> CompanionConfiguration.validate(patch));
    }
    @Test public void validatesColumnAndWallpaperBounds() {
        Map<String,Object> valid = new HashMap<>();
        valid.put("columns", 0); valid.put("wallpaper", -1);
        assertEquals(valid, CompanionConfiguration.validate(valid));
        valid.put("columns", Grid.MIN_COLUMNS); valid.put("wallpaper", Scenes.ALL.size() - 1);
        assertEquals(valid, CompanionConfiguration.validate(valid));

        Map<String,Object> lowCols = Collections.singletonMap("columns", Grid.MIN_COLUMNS - 1);
        assertThrows(IllegalArgumentException.class, () -> CompanionConfiguration.validate(lowCols));
        Map<String,Object> highWallpaper = Collections.singletonMap("wallpaper", Scenes.ALL.size());
        assertThrows(IllegalArgumentException.class, () -> CompanionConfiguration.validate(highWallpaper));
    }
    @Test public void fullDefaultsRoundTripThroughSnapshotValidateAndRevision() {
        Map<String,Object> snap = CompanionConfiguration.snapshot(Collections.emptyMap());
        Map<String,Object> validated = CompanionConfiguration.validate(snap);
        assertEquals(CompanionConfiguration.revision(snap), CompanionConfiguration.revision(validated));
        assertThrows(IllegalArgumentException.class,
                () -> CompanionConfiguration.validate(Collections.singletonMap("wallpaper_uri", "http://evil.example/a.jpg")));
        assertThrows(IllegalArgumentException.class,
                () -> CompanionConfiguration.validate(Collections.singletonMap("ss_hidden", "ok\0bad")));
    }
}
