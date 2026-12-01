package com.mitun.sonora;

import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;

import com.mitun.sonora.ui.AppTileView;
import com.mitun.sonora.ui.Ui;

/** Key dispatch: the D-pad grid walk, BACK routing and the search key. */
final class HomeInput {
    private final HomeActivity host;
    /** Only a BACK this window saw go down counts when it comes up. */
    private final BackPress backPress = new BackPress();

    HomeInput(HomeActivity host) {
        this.host = host;
    }

    boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            host.saver.lastInteraction = SystemClock.elapsedRealtime();
            // The remote's search key opens Sonora's own search: the names of
            // the apps on this TV, with nothing sent anywhere.
            if (host.prefs.searchKey() && isSearchKey(event.getKeyCode())) {
                if (host.saver.screensaver != null) {
                    // Any key wakes the saver, this one too.
                    host.saver.hideScreensaver();
                } else if (host.overlays.searchOverlay == null) {
                    if (host.arrange.editing) {
                        host.endEditing();
                    }
                    host.openSearch();
                }
                return true;
            }
            // While the apps are being arranged, OK means "done". Anything over
            // the grid, an overlay or the saver, gets the key first instead.
            if (host.arrange.editing && !host.overlayOpen() && host.saver.screensaver == null
                    && (event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER
                    || event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                host.endEditing();
                return true;
            }
        }
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            // BACK is a breadcrumb, never a toggle and never a dialog. It acts
            // on the release of a press this window saw start.
            if (backPress.released(event.getAction() == KeyEvent.ACTION_UP,
                    event.getRepeatCount(), event.isCanceled())) {
                handleBack();
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            // The D-pad is driven here rather than by the framework's spatial
            // search: on a grid that search jumps to whatever happens to be
            // nearest on screen, which is not what a row of apps means.
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    if (host.arrange.editing && !host.overlayOpen() && host.saver.screensaver == null) {
                        // While arranging, the arrows move the app itself, and
                        // they must not also walk the framework's focus.
                        host.arrange.editMove(event.getKeyCode());
                        return true;
                    }
                    // Only the grid is driven from here. An overlay or the
                    // screen saver moves its own focus, and it can only do
                    // that if the key reaches it.
                    if (moveFocus(event.getKeyCode())) {
                        return true;
                    }
                    break;
                default:
                    break;
            }
        }
        // Everything else must reach the focused view: swallowing it here is
        // what kills the D-pad inside the overlays.
        return host.dispatchToSuper(event);
    }

    /** The keys a remote sends when the user asks for a search. */
    static boolean isSearchKey(int code) {
        return code == KeyEvent.KEYCODE_SEARCH
                || code == KeyEvent.KEYCODE_ASSIST
                || code == KeyEvent.KEYCODE_VOICE_ASSIST;
    }

    /**
     * The rows mirror in a right-to-left language, so LEFT and RIGHT swap
     * before they are turned into a grid position.
     */
    int dpadKey(int key) {
        if (host.getResources().getConfiguration().getLayoutDirection()
                != View.LAYOUT_DIRECTION_RTL) {
            return key;
        }
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return KeyEvent.KEYCODE_DPAD_RIGHT;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return KeyEvent.KEYCODE_DPAD_LEFT;
            default:
                return key;
        }
    }

    /**
     * Moves the focus the way tvOS does: along the row, then between the
     * rows, with the clock above the first one.
     *
     * @return true when the grid handled the key. False means something else
     *         has the focus and the key belongs to it.
     */
    boolean moveFocus(int key) {
        // The grid belongs to whatever covers it: while an overlay or the
        // saver holds the screen (even mid-fade), the arrows are theirs.
        if (host.overlayOpen() || host.saver.screensaver != null) {
            return false;
        }
        View focused = host.getCurrentFocus();
        if (focused == host.searchPill) {
            // The search pill is the one stop on the shelf: DOWN goes back to
            // the grid, UP opens Control Center. OK is the pill's own click.
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (!host.grid.tiles.isEmpty()) {
                    host.grid.tiles.get(0).requestFocus();
                }
            } else if (key == KeyEvent.KEYCODE_DPAD_UP) {
                host.overlays.openControlCenter();
            }
            return true;
        }
        if (focused instanceof AppTileView) {
            int index = host.grid.tiles.indexOf(focused);
            if (index < 0) {
                return false;
            }
            int columns = host.gridMetrics().columns;
            int row = index / columns;
            int target = Grid.moveTarget(index, columns, host.grid.tiles.size(), dpadKey(key));
            if (target >= 0) {
                host.grid.tiles.get(target).requestFocus();
            } else if (key == KeyEvent.KEYCODE_DPAD_UP && row == 0) {
                // UP from the first row lands on the search pill; UP again
                // opens Control Center.
                host.searchPill.requestFocus();
            }
            return true;
        }
        return false;
    }

    /** Handles BACK. Returns true when something consumed it. */
    boolean handleBack() {
        if (host.saver.screensaver != null) {
            host.saver.hideScreensaver();
            return true;
        }
        if (host.overlays.controlCenter != null) {
            host.overlays.closeControlCenter(null);
            return true;
        }
        if (host.overlays.appSwitcher != null) {
            host.closeAppSwitcher(null);
            return true;
        }
        if (host.overlays.searchOverlay != null) {
            host.overlays.closeSearch();
            return true;
        }
        if (host.overlays.choiceOverlay != null) {
            host.dismissChoice();
            return true;
        }
        if (host.arrange.editing) {
            host.endEditing();
            return true;
        }
        // A double-HOME may still be loading its recents. BACK here means the
        // switcher was asked for and then thought better of, so the answer
        // that is still on its way gets dropped.
        host.overlays.switcherGeneration++;
        int focusedIndex = -1;
        View focused = host.getCurrentFocus();
        if (focused instanceof AppTileView) {
            focusedIndex = host.grid.tiles.indexOf(focused);
        }
        // How far the rows have been slid up out of the dock. It stands in
        // for the scroll position the grid used to keep.
        int slid = host.scroll.grid == null ? 0 : Math.abs((int) host.scroll.grid.getTranslationY());
        if (BackPolicy.atTopLevel(slid, focusedIndex,
                Ui.isDefaultLauncher(host)) == BackPolicy.SCROLL_TO_TOP) {
            host.scroll.scrollGridToTop();
            return true;
        }
        // Nothing left to go back to, and Sonora is not the home screen, so
        // hand the user back to the home screen the TV really uses.
        host.goHome();
        return true;
    }
}
