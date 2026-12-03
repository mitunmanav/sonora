package com.mitun.sonora;

import android.view.KeyEvent;

/**
 * Tells a real BACK press from a stray key-up.
 *
 * BACK acts when it is let go. An up whose down this window never saw or no longer tracks, or one
 * the system cancelled because the focus moved while it was held, is not a
 * press, and acting on it would pop a screen the user never asked to leave.
 */
public final class BackPress {
    private boolean down;
    private int deviceId;

    /** Call when the owning window loses focus. */
    public void cancel() {
        down = false;
    }

    /** Feeds a Back key event from the owning Android window. */
    public boolean released(KeyEvent event) {
        return released(event.getAction(), event.getRepeatCount(), event.isCanceled(),
                event.getDeviceId());
    }

    /** Only a real down/up pair from the same input device counts. */
    boolean released(int action, int repeat, boolean cancelled, int eventDeviceId) {
        if (action == KeyEvent.ACTION_DOWN && repeat == 0) {
            deviceId = eventDeviceId;
            down = true;
        }
        if (action != KeyEvent.ACTION_UP || !down || eventDeviceId != deviceId) {
            return false;
        }
        cancel();
        return !cancelled;
    }
}
