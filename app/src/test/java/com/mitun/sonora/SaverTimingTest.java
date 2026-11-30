package com.mitun.sonora;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SaverTimingTest {
    @Test public void stillWaitsForSceneOrVisibleClock() {
        assertEquals(50000, delay(true, false, 10000, 20000, 60000, 0, false, false));
        assertEquals(40000, delay(true, false, 10000, 20000, 60000, 0, true, false));
        assertEquals(60000, delay(true, false, 10000, 60000, 600000, 0, true, false));
    }

    @Test public void fadesAndDriftKeepTheirCadence() {
        assertEquals(33, delay(false, false, 10000, 0, 60000, 0, true, false));
        assertEquals(33, delay(true, true, 10000, 0, 60000, 0, true, false));
    }

    @Test public void retryAndLoadingCannotSpinOnAnExpiredScene() {
        assertEquals(2500, delay(true, false, 10000, 0, 60000, 12500, false, false));
        assertEquals(1, delay(true, false, 13000, 0, 60000, 12500, false, false));
        assertEquals(60000, delay(true, false, 70000, 0, 60000, 0, false, true));
    }

    private long delay(boolean reduced, boolean fading, long now, long wall,
                       long due, long retry, boolean clock, boolean loading) {
        return SaverTiming.delay(reduced, fading, 33, now, wall, due, retry, clock, loading);
    }
}
