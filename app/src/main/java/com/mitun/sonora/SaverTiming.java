package com.mitun.sonora;

/** The next actual change of a screensaver still, using monotonic scene times. */
public final class SaverTiming {
    private SaverTiming() { }

    public static long delay(boolean reduced, boolean fading, long frameMs,
                             long now, long wallTime, long sceneDue, long retryAt,
                             boolean showClock, boolean loading) {
        if (!reduced || fading) {
            return frameMs;
        }
        // Decode completion wakes the ticker; do not spin on an overdue scene.
        long delay = loading ? 60000L : Math.max(1L,
                (retryAt > 0 ? retryAt : sceneDue) - now);
        return showClock ? Math.min(delay, 60000L - wallTime % 60000L) : delay;
    }
}
