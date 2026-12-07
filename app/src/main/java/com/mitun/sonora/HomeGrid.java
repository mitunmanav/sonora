package com.mitun.sonora;

import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mitun.sonora.ui.AppTileView;
import com.mitun.sonora.ui.Motion;
import com.mitun.sonora.ui.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The app list: loading, order, tiles, rows, focus and the shelf text. */
final class HomeGrid {
    private final HomeActivity host;
    AppEntry[] appEntries = new AppEntry[0];
    final List<AppTileView> tiles = new ArrayList<>();
    /** The apps the user pinned, in the order they pinned them. */
    final List<String> favourites = new ArrayList<>();
    TextView shelfTitle;
    TextView shelfSubtitle;
    /** The app that had the focus, so a rebuild can put the focus back on it. */
    String focusedPackage;
    /** A fingerprint of the settings the grid was built from. */
    String gridKey = "";
    long appsLoadGeneration;
    boolean initialFocusDone;

    HomeGrid(HomeActivity host) {
        this.host = host;
    }

    void loadApps() {
        final long gen = ++appsLoadGeneration;
        // Before the read: a change that lands while it runs still counts.
        host.appChanges.markRead();
        // Stored at the size the focused card draws at, so it stays sharp.
        final int tileWidthPx = DeviceTier.artworkWidth(DeviceTier.get(host),
                Ui.dp(host, host.gridMetrics().tileWidthDp), AppTileView.FOCUS_SCALE);
        Thread loader = new Thread(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            List<AppEntry> result;
            android.os.Trace.beginSection("Sonora.apps.load");
            try {
                result = AppRepository.get(host, tileWidthPx);
            } catch (RuntimeException | OutOfMemoryError e) {
                result = new ArrayList<>();
            } finally {
                android.os.Trace.endSection();
            }
            final List<AppEntry> loaded = result;
            List<AppEntry> reordered;
            try {
                reordered = AppOrdering.order(loaded, host.prefs.order(),
                        host.prefs.hidden(), host.prefs.favourites());
            } catch (RuntimeException | OutOfMemoryError e) {
                // The saved order is a nicety; the apps as they came beat an empty grid.
                reordered = loaded;
            }
            final List<AppEntry> ordered = reordered;
            host.runOnUiThread(() -> {
                if (host.isFinishing() || host.isDestroyed() || gen != appsLoadGeneration) {
                    return;
                }
                favourites.clear();
                favourites.addAll(host.prefs.favourites());
                appEntries = ordered.toArray(new AppEntry[0]);
                android.os.Trace.beginSection("Sonora.apps.grid");
                try {
                    buildGrid();
                } finally {
                    android.os.Trace.endSection();
                }
            });
        }, "sonora-apps-" + gen);
        try {
            loader.start();
        } catch (RuntimeException | OutOfMemoryError e) {
            // A thread that cannot start never posts its result: an honest
            // empty grid beats a spinner that never ends.
            appEntries = new AppEntry[0];
            buildGrid();
        }
    }

    /** Puts the apps back in order after the user changed the order or a pin. */
    void applyOrder() {
        try {
            favourites.clear();
            favourites.addAll(host.prefs.favourites());
            appEntries = AppOrdering.order(Arrays.asList(appEntries), host.prefs.order(),
                    host.prefs.hidden(), favourites).toArray(new AppEntry[0]);
            if (!reorderTiles()) {
                buildGrid();
            }
        } catch (RuntimeException | OutOfMemoryError e) {
            // A pin is a nicety: on a full heap the grid keeps what it had
            // rather than the whole launcher dying for it. The stored
            // favourite is still written, so the next load honours it.
        }
    }

    /**
     * Puts the existing tiles in the order of {@link #appEntries}, so a pin
     * does not throw every card's artwork away and build it again.
     *
     * @return false when a tile is missing and the grid has to be built
     */
    boolean reorderTiles() {
        if (tiles.size() != appEntries.length + 1) {
            return false;
        }
        java.util.Map<String, AppTileView> byPackage = new java.util.HashMap<>();
        AppTileView settingsTile = null;
        for (AppTileView tile : tiles) {
            AppEntry entry = tile.entry();
            if (entry == null) {
                return false;
            }
            if (entry.settings) {
                settingsTile = tile;
            } else {
                byPackage.put(entry.packageName, tile);
            }
        }
        List<AppTileView> ordered = new ArrayList<>();
        for (AppEntry entry : appEntries) {
            AppTileView tile = byPackage.get(entry.packageName);
            if (tile == null) {
                return false;
            }
            tile.setFavourite(host.actions.isFavourite(entry));
            ordered.add(tile);
        }
        if (settingsTile == null) {
            return false;
        }
        ordered.add(settingsTile);
        tiles.clear();
        tiles.addAll(ordered);
        layoutRows();
        host.restoreFocus();
        gridKey = host.prefs.gridKey();
        updateShelf(host.arrange.focusedEntry());
        return true;
    }

    void buildGrid() {
        tiles.clear();

        int labelHeight = host.labelSpacePx();
        int tileHeight = host.layout.tileHeightPx();
        host.layout.applyDockMetrics(labelHeight, tileHeight);

        AppEntry[] all = new AppEntry[appEntries.length + 1];
        System.arraycopy(appEntries, 0, all, 0, appEntries.length);
        all[appEntries.length] = new AppEntry("Settings", host.getPackageName(), null,
                null, null, 0xFF4A505C, true);

        for (int i = 0; i < all.length; i++) {
            AppEntry entry = all[i];
            AppTileView tile = new AppTileView(host, tileHeight, labelHeight, host.prefs);
            tile.setGridIndex(i);
            tile.setEntry(entry);
            tile.setFavourite(host.actions.isFavourite(entry));
            tile.setFocusListener(this::onTileFocused);
            tile.setOnClickListener(v -> host.actions.launch((AppTileView) v));
            tile.setOnLongClickListener(v -> {
                host.actions.showAppMenu((AppTileView) v);
                return true;
            });
            tiles.add(tile);
        }

        layoutRows();

        if (!tiles.isEmpty()) {
            // The grid is not laid out yet, so the focus has to wait for it.
            // Asking now leaves the focus on whichever tile the framework
            // picks instead of the first one.
            host.restoreFocus();
        }
        // The grid now matches these settings, so a later resume that finds
        // the same key knows there is nothing to rebuild.
        gridKey = host.prefs.gridKey();
        updateShelf(appEntries.length > 0 ? appEntries[0] : null);
    }

    /**
     * Puts the tiles into their rows.
     *
     * The tiles are reused rather than rebuilt, so arranging the apps does
     * not throw the artwork away or restart the animation that is running.
     *
     * The rows are bare. The glass dock is a fixed pane behind them, so the
     * focused row always sits in the dock and the row below it peeks out at
     * the bottom of the screen, the way tvOS shows it.
     */
    void layoutRows() {
        // Reparenting clears the focus, so it is read first: asking for the
        // row afterwards always says "none" and snaps the open grid shut.
        int keepRow = focusedRow();
        // removeAllViews drops the rows but a tile stays parented to its old
        // row, so each one has to leave it before the new rows can adopt it.
        for (int i = 0, n = tiles.size(); i < n; i++) {
            AppTileView tile = tiles.get(i);
            tile.setGridIndex(i);
            if (tile.getParent() != null) {
                ((ViewGroup) tile.getParent()).removeView(tile);
            }
        }
        host.scroll.grid.removeAllViews();
        Grid.Metrics metrics = host.gridMetrics();
        int columns = metrics.columns;
        int tileWidth = Ui.dp(host, metrics.tileWidthDp);
        int gap = Ui.dp(host, metrics.gapDp);

        for (int start = 0; start < tiles.size(); start += columns) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            int end = Math.min(tiles.size(), start + columns);
            for (int i = start; i < end; i++) {
                AppTileView tile = tiles.get(i);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(tileWidth,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                // The gap goes on the end side, so the row is the same in a
                // right-to-left language.
                params.setMarginEnd(gap);
                row.addView(tile, params);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = host.layout.rowGapPx;
            host.scroll.grid.addView(row, rowParams);
        }
        // The focused row has to start inside the dock, so the list is
        // padded by the glass padding and slid by whole rows. The side margin
        // is padding on the list too: the strip clips the list to the list's
        // own bounds, so a narrower list would cut a focused card's outer edge.
        host.scroll.grid.setPadding(host.layout.marginPx, host.layout.barPadPx,
                host.layout.marginPx, 0);
        // The strip is shorter than the list so the next row peeks out. The
        // list itself must keep its full height, or the rows below the fold
        // measure to zero and can never take focus.
        int rows = (tiles.size() + columns - 1) / columns;
        FrameLayout.LayoutParams gridParams =
                (FrameLayout.LayoutParams) host.scroll.grid.getLayoutParams();
        // Room for the wider gaps of the open grid: the list is clipped to it.
        gridParams.height = host.layout.barPadPx
                + rows * (host.layout.rowHeightPx + host.layout.rowGapPx + host.layout.openExtraPx);
        host.scroll.grid.setLayoutParams(gridParams);
        host.scroll.rowsRebuilt();
        host.scroll.scrollToRow(keepRow, false);
        host.scroll.placeFocusGlass(false);
    }

    /**
     * Puts the focus back where it was.
     *
     * A rebuilt grid is a new set of views, so the old focus is gone. The app
     * that had it gets it again; if it is no longer there, the first tile does.
     */
    void restoreFocus() {
        if (tiles.isEmpty() || host.overlayOpen() || host.saver.screensaver != null) {
            return;
        }
        AppTileView target = null;
        if (focusedPackage != null) {
            for (AppTileView tile : tiles) {
                AppEntry entry = tile.entry();
                if (entry != null && focusedPackage.equals(entry.packageName)) {
                    target = tile;
                    break;
                }
            }
        }
        if (target == null) {
            target = tiles.get(0);
        }
        final AppTileView focus = target;
        focus.post(() -> {
            // isFocused, not hasWindowFocus: the window having focus says
            // nothing about which tile in it is focused.
            if (!host.isFinishing() && !host.isDestroyed() && !focus.isFocused()
                    && !host.overlayOpen() && host.saver.screensaver == null) {
                focus.requestFocus();
            }
        });
    }

    /** Puts the focus on the first app, once, when the screen is ready for it. */
    void focusFirstTile() {
        if (initialFocusDone || tiles.isEmpty()) {
            return;
        }
        initialFocusDone = true;
        if (host.overlayOpen() || host.saver.screensaver != null || host.getCurrentFocus() != null) {
            // Anything already on screen, inside an overlay or not, keeps what
            // it has: pulling focus to a tile would drive a grid the user
            // cannot see.
            return;
        }
        tiles.get(0).requestFocus();
    }

    void updateShelf(AppEntry entry) {
        if (entry == null) {
            shelfTitle.setText("Sonora");
            setSubtitle("No apps yet. Open Settings to add some");
            return;
        }
        shelfTitle.setText(entry.label);
        if (host.arrange.editing) {
            setSubtitle("Arranging. Move with the arrows, BACK to finish");
        } else if (entry.settings && appEntries.length == 0) {
            // With only the Settings tile the empty-shelf hint still applies.
            setSubtitle("No apps yet. Open Settings to add some");
        } else if (entry.settings) {
            setSubtitle("Press OK to open Sonora settings");
        } else if (host.actions.isFavourite(entry)) {
            setSubtitle("Pinned to the top");
        } else {
            setSubtitle(null);
        }
    }

    /** The hint under the title. Hidden when there is nothing worth saying. */
    void setSubtitle(String text) {
        shelfSubtitle.setText(text == null ? "" : text);
        shelfSubtitle.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    void showChevron(boolean show) {
        Motion.spring(host.scroll.chevron, Motion.ALPHA, show ? 1f : 0f,
                Motion.DAMPING_CRITICAL, Motion.RESPONSE_FOCUS);
    }

    /** The row of icons the focus is in. */
    int focusedRow() {
        View focused = host.getCurrentFocus();
        int index = focused instanceof AppTileView ? tiles.indexOf(focused) : -1;
        if (index < 0) {
            return -1;
        }
        return index / Math.max(1, host.gridMetrics().columns);
    }

    void onTileFocused(AppTileView tile, AppEntry entry) {
        if (entry == null) {
            return;
        }
        updateShelf(entry);
        focusedPackage = entry.packageName;
        host.scroll.placeFocusGlass(true);
        int index = tile.gridIndex();
        if (index >= 0) {
            int row = index / Math.max(1, host.gridMetrics().columns);
            host.scroll.scrollToRow(row, true);
            showChevron(row == 0);
            host.scroll.placeGridLabel(tile, entry, row);
        }
    }

    /**
     * True when a setting that changes the app grid has changed.
     *
     * The columns, the labels, the order and the hidden apps are all read
     * when the grid is built, so a change to any of them means the grid has
     * to be built again.
     */
    boolean gridChanged() {
        String key = host.prefs.gridKey();
        if (key.equals(gridKey)) {
            return false;
        }
        gridKey = key;
        host.layout.invalidateMetrics();
        return true;
    }
}
