package com.mitun.sonora.tools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.mitun.sonora.ui.Glyph;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Contract tests for {@link ToolRoutes}: single-source route resolution,
 * companion allowlist parity, and sidebar glyph mapping.
 */
public class ToolRoutesTest {

    @Test
    public void registersExpectedCoreRoutesWithoutDuplicates() {
        Set<String> expected = new HashSet<>(Arrays.asList(
                ToolRoutes.SETTINGS,
                ToolRoutes.QUICK,
                ToolRoutes.SOUND,
                ToolRoutes.INPUTS,
                ToolRoutes.APPS,
                ToolRoutes.FILES,
                ToolRoutes.SAVER,
                ToolRoutes.WIZARD
        ));
        assertEquals(expected, ToolRoutes.ids());
    }

    @Test
    public void resolvesKnownRoutesAndFallsBackToSettingsForUnknownOrNull() {
        for (String id : ToolRoutes.ids()) {
            assertEquals(id, ToolRoutes.resolve(id).id);
        }
        assertEquals(ToolRoutes.SETTINGS, ToolRoutes.resolve(null).id);
        assertEquals(ToolRoutes.SETTINGS, ToolRoutes.resolve("").id);
        assertEquals(ToolRoutes.SETTINGS, ToolRoutes.resolve("nonexistent").id);
    }

    @Test
    public void companionAllowlistAcceptsRegisteredRoutesAndRejectsUnknown() {
        for (String id : ToolRoutes.ids()) {
            assertTrue("Expected companion route allowed: " + id,
                    ToolRoutes.isCompanionAllowed(id));
        }
        assertFalse(ToolRoutes.isCompanionAllowed(null));
        assertFalse(ToolRoutes.isCompanionAllowed(""));
        assertFalse(ToolRoutes.isCompanionAllowed("shell"));
        assertFalse(ToolRoutes.isCompanionAllowed("SETTINGS"));
    }

    @Test
    public void mapsKnownTitlesToExpectedSidebarGlyphsAndDefaultsToGear() {
        assertEquals(Glyph.SLIDERS, ToolRoutes.glyphForTitle("Quick settings"));
        assertEquals(Glyph.HOME, ToolRoutes.glyphForTitle("Home Screen"));
        assertEquals(Glyph.CLOCK, ToolRoutes.glyphForTitle("Clock"));
        assertEquals(Glyph.SAVER, ToolRoutes.glyphForTitle("Screen Saver"));
        assertEquals(Glyph.APPS, ToolRoutes.glyphForTitle("Apps"));
        assertEquals(Glyph.APPS, ToolRoutes.glyphForTitle("Debloat"));
        assertEquals(Glyph.TOOLS, ToolRoutes.glyphForTitle("Tools"));
        assertEquals(Glyph.INFO, ToolRoutes.glyphForTitle("System"));
        assertEquals(Glyph.INFO, ToolRoutes.glyphForTitle("Device"));
        assertEquals(Glyph.SOUND, ToolRoutes.glyphForTitle("Sound"));
        assertEquals(Glyph.DISPLAY, ToolRoutes.glyphForTitle("Inputs"));
        assertEquals(Glyph.STAR, ToolRoutes.glyphForTitle("Favourites"));
        assertEquals(Glyph.GEAR, ToolRoutes.glyphForTitle(null));
        assertEquals(Glyph.GEAR, ToolRoutes.glyphForTitle("Unknown Page"));
    }
}
