package com.mitun.sonora;

import android.view.KeyEvent;
import android.view.View;

import com.mitun.sonora.ui.AppTileView;
import com.mitun.sonora.ui.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Arrange mode: moving the focused app around the grid with the D-pad. */
final class HomeArrange {
    private final HomeActivity host;
    /** True while the user is arranging the apps with the D-pad. */
    boolean editing;

    HomeArrange(HomeActivity host) {
        this.host = host;
    }

    /** Starts arranging the apps with the D-pad. */
    void startEditing() {
        editing = true;
        host.grid.updateShelf(focusedEntry());
        // The hint on the shelf is out of sight once the grid is open.
        Ui.toast(host, "Move with the arrows, BACK to finish");
    }

    void endEditing() {
        editing = false;
        host.grid.updateShelf(focusedEntry());
    }

    AppEntry focusedEntry() {
        View focused = host.getCurrentFocus();
        if (focused instanceof AppTileView) {
            return ((AppTileView) focused).entry();
        }
        return host.grid.appEntries.length > 0 ? host.grid.appEntries[0] : null;
    }

    /**
     * Moves the focused app one step, while the user is arranging the apps.
     *
     * @return true when the key was used for arranging.
     */
    boolean editMove(int key) {
        View focused = host.getCurrentFocus();
        int index = host.grid.tiles.indexOf(focused);
        // The Settings tile is not an app, so it stays where it is.
        if (index < 0 || index >= host.grid.appEntries.length) {
            return false;
        }
        int columns = host.gridMetrics().columns;
        int row = index / columns;
        int column = index % columns;
        int target;
        switch (host.input.dpadKey(key)) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                target = column > 0 ? index - 1 : -1;
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                target = (column + 1 < columns && index + 1 < host.grid.appEntries.length) ? index + 1 : -1;
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
                target = row > 0 ? index - columns : -1;
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                // A shorter row below takes the app at its end, as focus does.
                target = index + columns < host.grid.appEntries.length ? index + columns
                        : (row + 1) * columns < host.grid.appEntries.length ? host.grid.appEntries.length - 1 : -1;
                break;
            default:
                return false;
        }
        if (target >= 0 && !AppOrdering.canMove(index, target,
                AppOrdering.pinnedCount(Arrays.asList(host.grid.appEntries), host.grid.favourites))) {
            // The pins lead the grid in their own order; crossing that edge
            // would snap back at the next rebuild.
            target = -1;
        }
        if (target < 0) {
            // At the edge of the grid: the key is used, nothing moves.
            return true;
        }
        moveTile(index, target);
        return true;
    }

    /** Moves one app to another place in the grid and remembers it. */
    void moveTile(int from, int to) {
        if (from < 0 || from >= host.grid.appEntries.length || to < 0 || to >= host.grid.appEntries.length || from == to) {
            return;
        }
        if (from >= host.grid.tiles.size() || to >= host.grid.tiles.size()) {
            return;
        }
        List<AppEntry> list = new ArrayList<>(Arrays.asList(host.grid.appEntries));
        AppEntry moved = list.remove(from);
        list.add(to, moved);
        host.grid.appEntries = list.toArray(new AppEntry[0]);

        AppTileView tile = host.grid.tiles.remove(from);
        host.grid.tiles.add(to, tile);

        int pinned = AppOrdering.pinnedCount(list, host.grid.favourites);
        if (to < pinned) {
            // A move among the pins is a new pin order.
            List<String> pins = AppOrdering.pinOrder(list, pinned);
            host.prefs.setFavourites(pins);
            host.grid.favourites.clear();
            host.grid.favourites.addAll(pins);
        }
        host.prefs.setOrder(AppOrdering.saveOrder(list));
        // The order is part of the grid fingerprint; without the refresh the
        // next resume would rebuild the grid the move just built.
        host.grid.gridKey = host.prefs.gridKey();
        host.grid.layoutRows();
        // The tile that moved keeps the focus, so the user can keep moving it.
        host.grid.focusedPackage = moved.packageName;
        host.restoreFocus();
    }
}
