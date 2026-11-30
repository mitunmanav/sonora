package com.mitun.sonora;

import org.junit.Test;
import static org.junit.Assert.assertFalse;

public class AppEntryTest {
    @Test public void settingsTileNeverLaunches() {
        AppEntry settings = new AppEntry("Settings", null, null, null, null, 0, true);
        assertFalse(settings.launch(null));
    }
}
