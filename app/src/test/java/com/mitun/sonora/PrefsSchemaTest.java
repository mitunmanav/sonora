package com.mitun.sonora;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

/**
 * Contract tests for {@link PrefsSchema}: every integer default must satisfy
 * {@link PrefsSchema#isValidInt} and boundary rejections must hold.
 */
public class PrefsSchemaTest {

    @Test
    public void everyIntegerDefaultIsValidUnderSchemaBounds() {
        for (Map.Entry<String, Object> entry : PrefsSchema.defaults().entrySet()) {
            if (entry.getValue() instanceof Integer) {
                int value = (Integer) entry.getValue();
                assertTrue("Default out of bounds for " + entry.getKey() + "=" + value,
                        PrefsSchema.isValidInt(entry.getKey(), value));
            }
        }
    }

    @Test
    public void enforcesExactIntegerBoundsForEveryNumericPreference() {
        assertTrue(PrefsSchema.isValidInt(PrefsSchema.COLUMNS, 0));
        assertTrue(PrefsSchema.isValidInt(PrefsSchema.COLUMNS, Grid.MIN_COLUMNS));
        assertTrue(PrefsSchema.isValidInt(PrefsSchema.COLUMNS, Grid.MAX_COLUMNS));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.COLUMNS, -1));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.COLUMNS, 2));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.COLUMNS, Grid.MAX_COLUMNS + 1));

        assertTrue(PrefsSchema.isValidInt(PrefsSchema.WALLPAPER, -1));
        assertTrue(PrefsSchema.isValidInt(PrefsSchema.WALLPAPER, Scenes.ALL.size() - 1));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.WALLPAPER, -2));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.WALLPAPER, Scenes.ALL.size()));

        assertTrue(PrefsSchema.isValidInt(PrefsSchema.SS_SCENE, 15));
        assertTrue(PrefsSchema.isValidInt(PrefsSchema.SS_SCENE, 86400));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.SS_SCENE, 14));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.SS_SCENE, 86401));

        assertFalse(PrefsSchema.isValidInt(null, 0));
        assertFalse(PrefsSchema.isValidInt("unknown_key", 0));
        assertFalse(PrefsSchema.isValidInt(PrefsSchema.LIGHT, 0));
    }
}
