package com.mitun.sonora;

import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mitun.sonora.ui.AppTileView;
import com.mitun.sonora.ui.FocusGlassView;
import com.mitun.sonora.ui.GlassDrawable;
import com.mitun.sonora.ui.Motion;
import com.mitun.sonora.ui.Ui;

/**
 * The grid's ride between the dock and the open grid: one scroll value drives
 * rows, dock, wallpaper and glass, plus the focus glass and the row label.
 */
final class HomeScroll {
    private final HomeActivity host;
    private final GridRowSpacing rowSpacing = new GridRowSpacing();
    TextView gridLabel;
    int gridLabelBase;
    int gridLabelRow;
    float gridScroll;
    private float lastDockLens = -1f;
    final Motion.FloatProperty gridScrollValue = new Motion.FloatProperty() {
        @Override
        public float get() {
            return gridScroll;
        }

        @Override
        public void set(float value) {
            applyGridScroll(value);
        }
    };
    FocusGlassView focusGlass;
    LinearLayout grid;
    FrameLayout dockPort;
    View dockBar;
    GlassDrawable dockMaterial;
    View chevron;

    HomeScroll(HomeActivity host) {
        this.host = host;
    }

    /**
     * Brings a row of icons into view: the first row in the dock at the bottom
     * of the screen, any other in the open grid.
     */
    void scrollToRow(int row, boolean animate) {
        if (grid == null) {
            return;
        }
        float target = Grid.scrollFor(row, host.layout.dockTravelPx,
                host.layout.rowStridePx() + host.layout.openExtraPx);
        if (!animate || Motion.isReduced(host)) {
            Motion.cancel(grid);
            applyGridScroll(target);
        } else {
            Motion.springCustom(grid, 0, target, Motion.DAMPING_CRITICAL, Motion.RESPONSE_MOVE,
                    gridScrollValue);
        }
    }

    /**
     * One position drives the whole move, so the dock, the rows, the wallpaper
     * and the clock can never fall out of step, even when it is interrupted.
     */
    void applyGridScroll(float value) {
        gridScroll = value;
        float open = Grid.openProgress(value, host.layout.dockTravelPx);
        grid.setTranslationY(value);
        dockBar.setTranslationY(value);
        if (rowSpacing.needsUpdate(open)) {
            for (int i = 1, count = grid.getChildCount(); i < count; i++) {
                grid.getChildAt(i).setTranslationY(i * host.layout.openExtraPx * open);
            }
        }
        gridLabel.setTranslationY(gridLabelBase + value + gridLabelRow * host.layout.openExtraPx * open);
        // The top row is gone by the time the dock has come halfway up to it.
        host.shelf.setAlpha(Math.max(0f, 1f - open * 2f));
        chevron.setTranslationY(value);
        host.gridBackdrop.setAlpha(open);
        if (host.saver.screensaver == null) {
            // Keep gridBackdrop INVISIBLE (not GONE) at rest so Down/Up never triggers
            // a mid-animation requestLayout or pivot jump on the scaled wallpaper layer.
            int wantBackdrop = open > 0f ? View.VISIBLE : View.INVISIBLE;
            if (host.gridBackdrop.getVisibility() != wantBackdrop) {
                host.gridBackdrop.setVisibility(wantBackdrop);
            }
            // Once the blur covers it, drawing the wallpaper is a screen of wasted pixels.
            int wantHero = open >= 1f ? View.INVISIBLE : View.VISIBLE;
            if (host.hero.getVisibility() != wantHero) {
                host.hero.setVisibility(wantHero);
            }
        }
        // Quantised lens fade: 6 steps read smoothly over the ~250 ms transition while
        // cutting mid-scroll dock display-list re-recordings by >60%.
        float lens = Math.round((1f - open) * 6f) / 6f;
        if (lens != lastDockLens) {
            lastDockLens = lens;
            dockMaterial.setLens(lens);
        }
        placeFocusGlass(false);
    }

    /** Row views can be replaced even when focus and openness have not changed. */
    void rowsRebuilt() {
        rowSpacing.invalidate();
    }

    /**
     * Puts the focus glass over the focused card. Position comes from layout
     * offsets plus the translations the scroll applies, so it tracks the card
     * through the whole move without a single invalidate.
     */
    void placeFocusGlass(boolean animate) {
        if (focusGlass == null) {
            return;
        }
        View focused = host.getCurrentFocus();
        if (!(focused instanceof AppTileView)) {
            focusGlass.setShown(false);
            return;
        }
        AppTileView tile = (AppTileView) focused;
        if (tile.getChildCount() == 0) {
            focusGlass.setShown(false);
            return;
        }
        View icon = tile.getChildAt(0);
        float x = 0f;
        float y = 0f;
        for (View v = icon; v != null && v != host.root;
             v = v.getParent() instanceof View ? (View) v.getParent() : null) {
            x += v.getLeft() + v.getTranslationX();
            y += v.getTop() + v.getTranslationY();
        }
        focusGlass.showAt(x + icon.getWidth() / 2f, y + icon.getHeight() / 2f,
                icon.getWidth() * AppTileView.FOCUS_SCALE,
                icon.getHeight() * AppTileView.FOCUS_SCALE, animate);
    }

    /** Puts the app's name under its card, once the grid is open. */
    void placeGridLabel(AppTileView tile, AppEntry entry, int row) {
        if (row == 0 || host.labelSpacePx() > 0) {
            gridLabelRow = 0;
            Motion.spring(gridLabel, Motion.ALPHA, 0f, Motion.DAMPING_CRITICAL,
                    Motion.RESPONSE_FOCUS);
            return;
        }
        // The name fades in under the new card rather than jumping there from the
        // old one, while the card it belongs to is still growing.
        if (!TextUtils.equals(entry.label, gridLabel.getText())) {
            gridLabel.setAlpha(0f);
            gridLabel.setText(entry.label);
        }
        View rowView = (View) tile.getParent();
        gridLabel.setTranslationX(host.layout.marginPx + rowView.getLeft() - grid.getPaddingLeft()
                + tile.getLeft() + (tile.getWidth() - gridLabel.getLayoutParams().width) / 2f);
        // Below the card as it stands under the focus.
        float grown = host.layout.rowHeightPx * (AppTileView.FOCUS_SCALE - 1f) / 2f;
        gridLabelRow = row;
        gridLabelBase = Math.round(((FrameLayout.LayoutParams) grid.getLayoutParams()).topMargin
                + host.layout.barPadPx + row * host.layout.rowStridePx()
                + host.layout.rowHeightPx + grown + Ui.dp(host, 5));
        float open = Grid.openProgress(gridScroll, host.layout.dockTravelPx);
        gridLabel.setTranslationY(gridLabelBase + gridScroll
                + gridLabelRow * host.layout.openExtraPx * open);
        Motion.spring(gridLabel, Motion.ALPHA, 1f, Motion.DAMPING_CRITICAL,
                Motion.RESPONSE_FOCUS);
    }

    /**
     * BACK on the app grid returns to the first row and the first tile. It
     * never exits the launcher.
     */
    void scrollGridToTop() {
        scrollToRow(0, true);
        if (!host.grid.tiles.isEmpty()) {
            host.grid.tiles.get(0).requestFocus();
        }
    }
}
