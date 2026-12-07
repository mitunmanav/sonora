package com.mitun.sonora;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mitun.sonora.ui.AppTileView;
import com.mitun.sonora.ui.BackdropView;
import com.mitun.sonora.ui.FocusGlassView;
import com.mitun.sonora.ui.GlassDrawable;
import com.mitun.sonora.ui.GlassPillView;
import com.mitun.sonora.ui.Glyph;
import com.mitun.sonora.ui.GlyphPillView;
import com.mitun.sonora.ui.HeroBackgroundView;
import com.mitun.sonora.ui.Type;
import com.mitun.sonora.ui.Ui;

/** The home view tree and the screen metrics it is built from. */
final class HomeLayout {
    /** Padding inside the glass dock, around the row of icons. */
    private static final int BAR_PAD_DP = 20;
    /** The gap between two rows of icons. */
    private static final int ROW_GAP_DP = 41;
    /** How much of the next row shows under the dock, cut by the screen edge. */
    private static final int PEEK_DP = 13;
    /** The gap between two rows once the grid is open, which is wider. */
    private static final int OPEN_ROW_GAP_DP = 55;
    /** Where the dock's top edge rides to when the grid opens. */
    private static final float OPEN_DOCK_TOP = 0.056f;

    private final HomeActivity host;
    FrameLayout.LayoutParams chevronParams;
    FrameLayout.LayoutParams dockBarParams;
    int marginPx;
    int barPadPx;
    int rowGapPx;
    int peekPx;
    int rowHeightPx;
    int dockTravelPx;
    int openExtraPx;
    private Grid.Metrics cachedMetrics;

    HomeLayout(HomeActivity host) {
        this.host = host;
    }

    void buildLayout() {
        host.root = new FrameLayout(host);
        host.root.setClipChildren(false);
        host.root.setClipToPadding(false);

        Grid.Metrics metrics = gridMetrics();
        int margin = Ui.dp(host, metrics.marginDp);

        host.hero = new HeroBackgroundView(host);
        host.root.addView(host.hero, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Top shelf: the focused app's title, plus the clock pill on the right.
        host.shelf = new LinearLayout(host) {
            // Fading this row as the grid opens would otherwise take an offscreen
            // buffer as wide as the screen. Nothing in it overlaps enough to show.
            @Override
            public boolean hasOverlappingRendering() {
                return false;
            }
        };
        host.shelf.setOrientation(LinearLayout.HORIZONTAL);
        host.shelf.setGravity(Gravity.TOP);
        host.shelf.setClipChildren(false);
        // Measured from tvOS 26: the title starts 3.6% in, the pill ends 2.8%
        // from the edge and 4.7% from the top.
        host.shelf.setPadding(Ui.dp(host, 34), Ui.dp(host, 25), Ui.dp(host, 27), 0);

        LinearLayout titles = new LinearLayout(host);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(0, Ui.dp(host, 7), 0, 0);
        host.grid.shelfTitle = new TextView(host);
        host.grid.shelfTitle.setTextColor(Color.WHITE);
        Type.apply(host.grid.shelfTitle, Type.TITLE);
        // It stands where tvOS puts the show's wordmark, so it has to carry.
        host.grid.shelfTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f);
        host.grid.shelfTitle.setSingleLine(true);
        host.grid.shelfTitle.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(host.grid.shelfTitle);
        host.grid.shelfSubtitle = new TextView(host);
        host.grid.shelfSubtitle.setTextColor(0xB3FFFFFF);
        Type.apply(host.grid.shelfSubtitle, Type.CAPTION);
        host.grid.shelfSubtitle.setSingleLine(true);
        host.grid.shelfSubtitle.setEllipsize(TextUtils.TruncateAt.END);
        host.grid.shelfSubtitle.setPadding(0, Ui.dp(host, 6), 0, 0);
        titles.addView(host.grid.shelfSubtitle);
        host.shelf.addView(titles, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // A round search button beside the clock: this remote has no search
        // key, so the pill is the way in. UP from the first row lands here;
        // UP again opens Control Center.
        host.searchPill = new GlyphPillView(host, Glyph.SEARCH, "Search");
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.setMarginEnd(Ui.dp(host, 10));
        host.searchPill.setOnClickListener(v -> host.openSearch());
        host.shelf.addView(host.searchPill, searchParams);

        host.clockPill = new GlassPillView(host, host.prefs);
        host.clockPill.setId(View.generateViewId());
        // The clock is a readout, as on tvOS. The controls live in Control
        // Center, one press up from the first row.
        host.clockPill.setFocusable(false);
        host.clockPill.setClickable(false);
        host.shelf.addView(host.clockPill, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // The apps are one list, and the dock is a pane of glass around its
        // first row. At rest they sit at the bottom of the screen with the next
        // row peeking out. Moving the focus down carries them up together into
        // a full-screen grid over the blurred wallpaper, as tvOS 26 does.
        marginPx = margin;
        barPadPx = Ui.dp(host, BAR_PAD_DP);
        rowGapPx = Ui.dp(host, ROW_GAP_DP);
        peekPx = Ui.dp(host, PEEK_DP);

        host.gridBackdrop = new BackdropView(host);
        host.gridBackdrop.setSoftened(host.backdrop.softened);
        // The fade must not move cloud landmarks between the sharp and blurred layers.
        host.gridBackdrop.setScaleX(HeroBackgroundView.ZOOM);
        host.gridBackdrop.setScaleY(HeroBackgroundView.ZOOM);
        host.gridBackdrop.setAlpha(0f);
        host.gridBackdrop.setVisibility(View.INVISIBLE);
        host.root.addView(host.gridBackdrop, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        host.scroll.dockBar = new View(host);
        host.scroll.dockMaterial = new GlassDrawable(host, HomeActivity.DOCK_RADIUS_DP, 1f);
        host.scroll.dockBar.setBackground(host.scroll.dockMaterial);
        // The glass sits behind the icons. Elevation would paint it over them.
        host.scroll.dockBar.setElevation(0f);
        final float barRadius = Ui.dpf(host, HomeActivity.DOCK_RADIUS_DP);
        host.scroll.dockBar.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), barRadius);
            }
        });
        dockBarParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM);
        int dockMargin = Math.round(host.getResources().getDisplayMetrics().widthPixels
                * Grid.DOCK_MARGIN_RATIO);
        dockBarParams.leftMargin = dockMargin;
        dockBarParams.rightMargin = dockMargin;
        host.root.addView(host.scroll.dockBar, dockBarParams);

        // The mark above the dock that says there is more up there.
        host.scroll.chevron = new ChevronView(host);
        host.scroll.chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        chevronParams = new FrameLayout.LayoutParams(Ui.dp(host, 27), Ui.dp(host, 8),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        host.root.addView(host.scroll.chevron, chevronParams);

        // The strip the rows live in: the whole screen, so the list can ride up
        // it. The next row at rest is cut off by the screen edge.
        host.scroll.dockPort = new FrameLayout(host);
        host.scroll.dockPort.setClipChildren(true);
        host.root.addView(host.scroll.dockPort, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        host.scroll.grid = new LinearLayout(host);
        host.scroll.rowsRebuilt();
        host.scroll.grid.setOrientation(LinearLayout.VERTICAL);
        host.scroll.grid.setClipChildren(false);
        host.scroll.grid.setClipToPadding(false);
        host.scroll.dockPort.addView(host.scroll.grid, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // The focus glass floats over the tiles and carries the rim and shadow,
        // so a focus change never repaints a card.
        host.scroll.focusGlass = new FocusGlassView(host);
        host.root.addView(host.scroll.focusGlass, new FrameLayout.LayoutParams(0, 0));
        host.root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (!(newFocus instanceof AppTileView)) {
                host.scroll.focusGlass.setShown(false);
            }
        });

        host.scroll.gridLabel = new TextView(host);
        host.scroll.gridLabel.setTextColor(Color.WHITE);
        Type.apply(host.scroll.gridLabel, Type.BODY);
        host.scroll.gridLabel.setGravity(Gravity.CENTER_HORIZONTAL);
        host.scroll.gridLabel.setSingleLine(true);
        host.scroll.gridLabel.setEllipsize(TextUtils.TruncateAt.END);
        host.scroll.gridLabel.setAlpha(0f);
        host.scroll.gridLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // The label is slid with an absolute translationX, so the anchor is the
        // physical left edge in a right-to-left language too.
        host.scroll.dockPort.addView(host.scroll.gridLabel, new FrameLayout.LayoutParams(
                Ui.dp(host, metrics.tileWidthDp + 40), ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.LEFT));
        openExtraPx = Ui.dp(host, OPEN_ROW_GAP_DP - ROW_GAP_DP);
        applyDockMetrics(labelSpacePx(), tileHeightPx());

        View.OnLayoutChangeListener rebake = (v, l, t, r, b, ol, ot, orr, ob) -> {
            if (l != ol || t != ot || r != orr || b != ob) {
                host.backdrop.bakeGlass();
            }
        };
        host.scroll.dockBar.addOnLayoutChangeListener(rebake);
        host.clockPill.addOnLayoutChangeListener(rebake);
        host.searchPill.addOnLayoutChangeListener(rebake);

        host.root.addView(host.shelf, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP));

        host.overlays.overlayHost = new FrameLayout(host);
        host.root.addView(host.overlays.overlayHost, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        host.setContentView(host.root);
    }

    /** Grid metrics for the real screen, so a 720p stick and a 4K panel match. */
    Grid.Metrics gridMetrics() {
        Grid.Metrics metrics = cachedMetrics;
        if (metrics == null) {
            int widthDp = Math.round(host.getResources().getDisplayMetrics().widthPixels
                    / host.getResources().getDisplayMetrics().density);
            metrics = Grid.resolve(widthDp, host.prefs.columns());
            cachedMetrics = metrics;
        }
        return metrics;
    }

    void invalidateMetrics() {
        cachedMetrics = null;
    }

    /** The room the app names take under an icon, if the names are shown. */
    int labelSpacePx() {
        return host.prefs.labels() == Prefs.LABELS_OFF ? 0 : Ui.dp(host, 22);
    }

    /** The height of one card, without the name under it. */
    int tileHeightPx() {
        return Ui.dp(host, gridMetrics().tileHeightDp);
    }

    /**
     * Sizes the dock and the strip the rows live in.
     *
     * The dock is as tall as a row of icons plus the padding around them,
     * and the strip is the dock plus the peek of the row below it. The two
     * share a top edge, so the focused row always sits inside the glass.
     */
    void applyDockMetrics(int labelHeight, int tileHeight) {
        rowHeightPx = tileHeight + labelHeight;
        int barHeight = rowHeightPx + barPadPx * 2;
        dockBarParams.height = barHeight;
        // The dock sits above the peek, so the next row shows under it.
        dockBarParams.bottomMargin = peekPx + rowGapPx - barPadPx;
        host.scroll.dockBar.setLayoutParams(dockBarParams);
        chevronParams.bottomMargin = dockBarParams.bottomMargin + barHeight + Ui.dp(host, 11);
        host.scroll.chevron.setLayoutParams(chevronParams);
        int height = host.getResources().getDisplayMetrics().heightPixels;
        int dockTop = height - dockBarParams.bottomMargin - barHeight;
        dockTravelPx = dockTop - Math.round(height * OPEN_DOCK_TOP);
        FrameLayout.LayoutParams gridParams = (FrameLayout.LayoutParams) host.scroll.grid.getLayoutParams();
        gridParams.topMargin = dockTop;
        host.scroll.grid.setLayoutParams(gridParams);
    }

    /** The distance from one row of icons to the next. */
    int rowStridePx() {
        return rowHeightPx + rowGapPx;
    }

    /** The chevron tvOS draws above the dock, as a shallow caret. */
    private static final class ChevronView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        ChevronView(android.content.Context context) {
            super(context);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(Ui.dpf(context, 1.75f));
            paint.setColor(0xB3FFFFFF);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            float inset = paint.getStrokeWidth();
            path.reset();
            path.moveTo(inset, h - inset);
            path.lineTo(w / 2f, inset);
            path.lineTo(w - inset, h - inset);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawPath(path, paint);
        }
    }
}
