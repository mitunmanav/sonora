package com.mitun.sonora;

import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.mitun.sonora.ui.ScreensaverView;

/** The in-app screen saver: the idle watch, show/hide and the double-HOME signal. */
final class HomeScreensaver {
    private final HomeActivity host;
    ScreensaverView screensaver;
    long lastInteraction;
    boolean suppressIdle;
    /** When the TV last sent a HOME signal here; two in a row open the switcher. */
    private long lastHomeSignalAt;
    private long lastHomePressAt;

    final Runnable idleWatcher = new Runnable() {
        @Override
        public void run() {
            int delay = host.prefs.screensaverDelaySec();
            if (delay <= 0) {
                // The screen saver is off, so there is nothing to watch for.
                return;
            }
            if (!suppressIdle && screensaver == null
                    && SystemClock.elapsedRealtime() - lastInteraction > delay * 1000L) {
                showScreensaver();
                return;
            }
            if (suppressIdle || screensaver != null) {
                // Nothing to wake for: the due time is past, so reposting would
                // spin every second. updateSuppressIdle() and hideScreensaver()
                // post the watcher again once it can fire.
                return;
            }
            // Sleep until it is actually due. Waking up every second to find
            // out that it is not is exactly the kind of thing a launcher on a
            // TV must not do.
            long due = lastInteraction + delay * 1000L;
            host.handler.postDelayed(this, Math.max(1000L, due - SystemClock.elapsedRealtime()));
        }
    };

    HomeScreensaver(HomeActivity host) {
        this.host = host;
    }

    /**
     * One HOME press can arrive twice, once as a key event and once as the
     * HOME intent for this singleTask activity. Signals closer than 150 ms are
     * the same press; two presses within 450 ms open the switcher, like the
     * double-press of the TV button on tvOS.
     */
    void onHomeSignal() {
        // The monotonic clock: a wall-clock jump must not fake a double-HOME.
        long now = SystemClock.elapsedRealtime();
        if (now - lastHomeSignalAt < 150) {
            return;
        }
        lastHomeSignalAt = now;
        // A HOME press is still a press: it defers the screen saver like any
        // other key does.
        lastInteraction = now;
        if (screensaver != null) {
            hideScreensaver();
            return;
        }
        if (host.overlays.appSwitcher != null) {
            host.closeAppSwitcher(null);
            // Closing still counts as a press: without it a fast fourth press
            // would read as the second half of a double-press and reopen.
            lastHomePressAt = now;
            return;
        }
        if (now - lastHomePressAt < 450) {
            host.overlays.openAppSwitcher();
        }
        lastHomePressAt = now;
    }

    void showScreensaver() {
        if (screensaver != null) {
            return;
        }
        if (host.arrange.editing) {
            host.endEditing();
        }
        // The wallpaper is invisible under the screen saver, which holds two
        // screen-sized scenes of its own. Letting it go keeps the peak at two
        // full-screen bitmaps instead of three.
        host.backdrop.releaseWallpaper();
        // Everything under the saver is fully covered, so it stops drawing:
        // hero, shelf, dock, rows and the glass all go GONE until it returns.
        host.hero.setVisibility(View.GONE);
        host.shelf.setVisibility(View.GONE);
        host.scroll.dockPort.setVisibility(View.GONE);
        host.scroll.dockBar.setVisibility(View.GONE);
        host.scroll.chevron.setVisibility(View.GONE);
        host.gridBackdrop.setVisibility(View.GONE);
        host.scroll.focusGlass.setVisibility(View.GONE);
        screensaver = new ScreensaverView(host);
        screensaver.setSceneDurationSec(host.prefs.screensaverSceneSec());
        screensaver.setShowOverlay(host.prefs.screensaverClock() == 1);
        host.root.addView(screensaver, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        screensaver.setFocusable(true);
        screensaver.requestFocus();
        screensaver.start();
        screensaver.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) {
                return false;
            }
            // The same table as the dream: the arrows change the scene, OK
            // shows the clock once in "On tap" mode, any other key wakes.
            switch (SaverKeys.action(keyCode, host.prefs.screensaverClock(),
                    screensaver.infoOverlayShown())) {
                case SaverKeys.PREVIOUS:
                    screensaver.previousScene();
                    return true;
                case SaverKeys.NEXT:
                    screensaver.nextScene();
                    return true;
                case SaverKeys.SHOW_CLOCK:
                    screensaver.showInfoOverlay();
                    return true;
                case SaverKeys.PASS:
                    return false;
                case SaverKeys.WAKE:
                default:
                    hideScreensaver();
                    return true;
            }
        });
    }

    void hideScreensaver() {
        hideScreensaver(true);
    }

    /**
     * @param restore false when the window is going away, so no decode thread
     *                starts for a screen nobody will see.
     */
    void hideScreensaver(boolean restore) {
        if (screensaver == null) {
            return;
        }
        screensaver.stop();
        host.root.removeView(screensaver);
        screensaver = null;
        host.hero.setVisibility(View.VISIBLE);
        host.shelf.setVisibility(View.VISIBLE);
        host.scroll.dockPort.setVisibility(View.VISIBLE);
        host.scroll.dockBar.setVisibility(View.VISIBLE);
        host.scroll.chevron.setVisibility(View.VISIBLE);
        host.scroll.focusGlass.setVisibility(View.VISIBLE);
        host.scroll.applyGridScroll(host.scroll.gridScroll);
        lastInteraction = SystemClock.elapsedRealtime();
        if (!restore) {
            return;
        }
        // It was released when the screen saver came up.
        host.backdrop.applyWallpaper();
        host.restoreFocus();
        // The watcher stops when the screen saver comes up, so it has to
        // start again now that it is gone.
        host.handler.removeCallbacks(idleWatcher);
        host.handler.post(idleWatcher);
    }

    /** The idle watch stays off while anything is open over the grid. */
    void updateSuppressIdle() {
        boolean was = suppressIdle;
        suppressIdle = host.overlayOpen();
        if (was && !suppressIdle && screensaver == null && host.resumed) {
            // The watcher stopped itself while the overlay was up.
            host.handler.removeCallbacks(idleWatcher);
            host.handler.post(idleWatcher);
        }
    }
}
