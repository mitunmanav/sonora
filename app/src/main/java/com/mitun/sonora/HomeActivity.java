package com.mitun.sonora;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.mitun.sonora.ui.BackdropView;
import com.mitun.sonora.ui.GlassPillView;
import com.mitun.sonora.ui.GlyphPillView;
import com.mitun.sonora.ui.HeroBackgroundView;
import com.mitun.sonora.ui.Motion;
import com.mitun.sonora.ui.Theme;
import com.mitun.sonora.ui.Ui;

import java.io.FileDescriptor;
import java.io.PrintWriter;

/**
 * Sonora: a tvOS-style home screen for Android TV.
 *
 * The whole thing is plain platform views on purpose - no AndroidX, no Compose,
 * no networking - so it stays a few hundred KB and draws with the GPU only.
 */
public class HomeActivity extends Activity {
    /** The corner of the glass dock. */
    static final float DOCK_RADIUS_DP = 29f;

    final Handler handler = new Handler(Looper.getMainLooper());
    Prefs prefs;
    /** Set when the artwork was dropped to free memory, so it is read again. */
    private boolean artworkDropped;

    FrameLayout root;
    HeroBackgroundView hero;
    GlassPillView clockPill;
    GlyphPillView searchPill;
    LinearLayout shelf;
    BackdropView gridBackdrop;
    /** Which panel or picker is open over the grid. */
    final HomeOverlays overlays = new HomeOverlays(this);
    /** The view tree and the screen metrics it is built from. */
    final HomeLayout layout = new HomeLayout(this);
    /** The ride between the dock and the open grid, the focus glass and row label. */
    final HomeScroll scroll = new HomeScroll(this);
    /** The app list: loading, order, tiles, rows, focus and the shelf text. */
    final HomeGrid grid = new HomeGrid(this);
    /** Launching apps and the tile menu: favourites, hide and uninstall. */
    final HomeAppActions actions = new HomeAppActions(this);

    /** Arrange mode: moving the focused app around the grid with the D-pad. */
    final HomeArrange arrange = new HomeArrange(this);

    /** The in-app screen saver and its idle watch. */
    final HomeScreensaver saver = new HomeScreensaver(this);
    /** Key dispatch: the D-pad grid walk, BACK routing and the search key. */
    final HomeInput input = new HomeInput(this);
    /** Notices apps installed, removed or updated outside Sonora. */
    AppChanges appChanges;

    /** The wallpaper and the glass baked from it. */
    HomeBackdrop backdrop;
    /** The instance on screen. HOME and a launcher tile each make one, in their own task. */
    private static java.lang.ref.WeakReference<HomeActivity> latest;
    boolean resumed;
    private boolean builtLight;
    private int builtTier;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DebugTools.installStrictMode(this);
        prefs = new Prefs(this);
        backdrop = new HomeBackdrop(this);
        Theme.load(this);
        // A launcher tile and the HOME key start separate tasks, and each would keep
        // a full home screen alive. Only the newest one is worth its memory.
        HomeActivity older = latest == null ? null : latest.get();
        // A recreate brings the same screen back, and the old one is already destroyed
        // by now. Finishing that would close this new one, which shares its record.
        if (older != null && older != this && !older.isFinishing() && !older.isDestroyed()) {
            older.finish();
        }
        latest = new java.lang.ref.WeakReference<>(this);
        builtLight = Theme.isLight();
        builtTier = DeviceTier.get(this);
        DebugTools.record("home", "create", "tier=" + builtTier + " light=" + builtLight);
        Ui.immersive(this);
        try (DebugTools.TraceScope ignored = DebugTools.trace("Sonora.home.layout")) {
            layout.buildLayout();
        }
        // The hero below paints every pixel, so the window has no need to first.
        getWindow().setBackgroundDrawable(null);
        // Seeded here so the first resume does not read the grid as changed
        // and rebuild it a second time.
        grid.gridKey = prefs.gridKey();
        appChanges = new AppChanges(this);
        grid.loadApps();
        // Defer non-critical watchers until the main thread finishes its first draw pass.
        Looper.myQueue().addIdleHandler(() -> {
            if (!isFinishing() && !isDestroyed()) {
                appChanges.start();
                if (resumed && saver.screensaver == null) {
                    handler.removeCallbacks(saver.idleWatcher);
                    handler.post(saver.idleWatcher);
                }
            }
            return false;
        });
        if (!prefs.welcomeSeen()) {
            // The setup runs once, on the first launch. It is marked as seen
            // before it opens, so a restart in the middle of it does not bring
            // it back, and BACK walks out of it at any point.
            prefs.setWelcomeSeen(true);
            overlays.openSetup();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasCategory(Intent.CATEGORY_HOME)) {
            saver.onHomeSignal();
        } else if (intent != null && Intent.ACTION_ALL_APPS.equals(intent.getAction())) {
            // The grid is the all-apps screen; an app asking for it gets the
            // launcher back at the top, not a second copy of the same list.
            if (!overlayOpen() && saver.screensaver == null) {
                scroll.scrollGridToTop();
            }
        }
    }

    boolean overlayOpen() {
        return overlays.overlayOpen();
    }

    void restoreFocus() {
        grid.restoreFocus();
    }

    void showChevron(boolean show) {
        grid.showChevron(show);
    }

    void endEditing() {
        arrange.endEditing();
    }

    void updateSuppressIdle() {
        saver.updateSuppressIdle();
    }

    void closeAppSwitcher(Runnable after) {
        overlays.closeAppSwitcher(after);
    }

    void dismissChoice() {
        overlays.dismissChoice();
    }

    void openSearch() {
        overlays.openSearch();
    }

    void companionSearch(String text) {
        overlays.openSearch();
        if (overlays.searchOverlay != null) overlays.searchOverlay.setQuery(text);
    }

    Grid.Metrics gridMetrics() {
        return layout.gridMetrics();
    }

    int labelSpacePx() {
        return layout.labelSpacePx();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return input.dispatchKeyEvent(event);
    }

    boolean dispatchToSuper(KeyEvent event) {
        return super.dispatchKeyEvent(event);
    }

    /**
     * Leaves for the TV's own home screen.
     *
     * Finishing would drop the user back into whatever they were using before
     * they opened Sonora, which on a TV is the last app they watched. The
     * documented rule is that BACK always ends at the home screen.
     */
    void goHome() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        try {
            startActivity(home);
        } catch (RuntimeException ignored) {
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        CompanionAccess.visible(this);
        resumed = true;
        Theme.load(this);
        if (Theme.isLight() != builtLight || DeviceTier.get(this) != builtTier) {
            // The search and Control Center build from the theme, and the tier set
            // the window and the cards, so a change in Settings needs a fresh screen.
            DebugTools.record("home", "recreate", "theme_or_tier_changed");
            recreate();
            return;
        }
        Ui.immersive(this);
        saver.lastInteraction = SystemClock.elapsedRealtime();
        // The settings live in another activity, so a change made there is
        // only seen when the launcher comes back. The grid is rebuilt when
        // something that changes it has changed; the wallpaper has its own
        // key, so it is checked every time.
        if (appChanges.changed()) {
            // An app was installed, removed or updated while Sonora was out
            // of sight: the cached list is stale, artwork and all.
            AppRepository.invalidate();
            AppManager.invalidate();
            artworkDropped = true;
        }
        if (grid.gridChanged() || artworkDropped) {
            // The artwork was dropped to free memory, so the list has to be
            // read again even when nothing about the grid has changed.
            artworkDropped = false;
            grid.loadApps();
        }
        backdrop.applyWallpaper();
        clockPill.refresh();
        SystemInfo.invalidate();
        Motion.refresh(this);
        if (saver.screensaver != null) {
            saver.hideScreensaver();
        } else {
            handler.removeCallbacks(saver.idleWatcher);
            handler.post(saver.idleWatcher);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // The tiles, the dock, the shelf and the wallpaper are all sized from
        // the screen at build time, so a resize or a density change starts
        // the screen over rather than patching each metric.
        SystemInfo.invalidate();
        recreate();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        DebugTools.record("home", "trim_memory", "level=" + level + " resumed=" + resumed);
        if (resumed) {
            // On screen, the picture is what the user is looking at, so it stays.
            // Only a real emergency changes it, for the lightest one there is.
            if (DeviceTier.shouldDegradeForeground(level)
                    && DeviceTier.get(this) != DeviceTier.LOW) {
                DeviceTier.degrade();
                backdrop.applyWallpaper();
            }
            return;
        }
        // Hidden, this memory belongs to the app the user is watching.
        boolean low = DeviceTier.get(this) == DeviceTier.LOW;
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
                || low && level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            backdrop.releaseWallpaper();
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
            // The tiles and the entries hold the artwork too, so they go with
            // the cache. The system is close to killing the process and a
            // rebuild costs less than a restart.
            grid.tiles.clear();
            scroll.grid.removeAllViews();
            grid.appEntries = new AppEntry[0];
            AppRepository.invalidate();
            artworkDropped = true;
        }
    }

    @Override
    protected void onStop() {
        CompanionAccess.stopped(this);
        super.onStop();
        // Settings opens over this screen on a TV that has nothing to spare.
        if (DeviceTier.get(this) == DeviceTier.LOW) {
            backdrop.releaseWallpaper();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        if (saver.screensaver != null) {
            saver.hideScreensaver(false);
        }
        // Nothing runs while the launcher is in the background.
        handler.removeCallbacks(saver.idleWatcher);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        backdrop.close();
        appChanges.stop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            Ui.immersive(this);
            grid.focusFirstTile();
        } else {
            input.cancelBackPress();
        }
    }

    @Override
    public void dump(String prefix, FileDescriptor fd, PrintWriter writer, String[] args) {
        super.dump(prefix, fd, writer, args);
        writer.println(prefix + "Sonora HomeActivity:");
        writer.println(prefix + "  tier=" + builtTier + " light=" + builtLight
                + " resumed=" + resumed + " artworkDropped=" + artworkDropped);
        writer.println(prefix + "  apps=" + grid.appEntries.length
                + " tiles=" + grid.tiles.size()
                + " favourites=" + grid.favourites.size()
                + " loadGen=" + grid.appsLoadGeneration);
        writer.println(prefix + "  overlayOpen=" + overlayOpen()
                + " screensaverActive=" + (saver.screensaver != null)
                + " companionOwner=" + (CompanionAccess.owner() == this));
        DebugTools.dump(prefix + "  ", writer);
    }
}
