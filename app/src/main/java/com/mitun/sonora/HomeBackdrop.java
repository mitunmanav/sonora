package com.mitun.sonora;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;

import com.mitun.sonora.ui.BackdropView;
import com.mitun.sonora.ui.GlassLens;
import com.mitun.sonora.ui.HeroBackgroundView;
import com.mitun.sonora.ui.Ui;
import com.mitun.sonora.ui.WallpaperLoader;

/**
 * The wallpaper and the glass panes baked from it: request lifetime, the
 * half-size lens source, the small blur, and the bend worker.
 */
final class HomeBackdrop {
    /** The dock is baked at half size: the bend hides it, and it costs a quarter. */
    private static final int DOCK_LENS_SCALE = 2;

    private final HomeActivity host;
    /** Wallpaper decoding and request lifetime belong to the loader. */
    private WallpaperLoader wallpapers;
    /**
     * A half-size copy the glass is bent from. The wallpaper itself lives on the
     * GPU where the platform allows it, and cannot be read back.
     */
    private Bitmap lensSource;
    private String lensWallpaperKey;
    private int lensTier = -1;
    /** The small blurred wallpaper: the open grid, frosted glass, the first frame. */
    Bitmap softened;
    /** Bumped for each bake, so a slow one that was overtaken is dropped. */
    private volatile int glassGeneration;
    /** What the glass was last baked from, so a resume does not bake it again. */
    private String glassKey = "";
    /** One thread for the bakes, so rapid layout churn cannot flood the CPU. */
    private final java.util.concurrent.ExecutorService glassBaker =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "sonora-glass");
                thread.setDaemon(true);
                return thread;
            });

    HomeBackdrop(HomeActivity host) {
        this.host = host;
        wallpapers = new WallpaperLoader(host, host::runOnUiThread);
    }

    /**
     * Gives every pane of glass on the home screen its share of the wallpaper. It
     * runs only when the wallpaper or the layout changes; after that each pane is
     * one textured quad. Bending takes a mesh per pane, so it runs off the main
     * thread. The lightest tier frosts from the blur instead, which makes no bitmap.
     */
    void bakeGlass() {
        final int width = host.root.getWidth();
        final int height = host.root.getHeight();
        if (width == 0 || height == 0) {
            return;
        }
        final Rect dock = screenRect(host.scroll.dockBar);
        final Rect clock = screenRect(host.clockPill);
        final Rect search = screenRect(host.searchPill);
        final Bitmap source = lensSource;
        boolean bend = source != null && !source.isRecycled()
                && DeviceTier.bentGlass(DeviceTier.get(host));
        Bitmap frost = softened;
        String key = (bend ? System.identityHashCode(source) : frost == null ? 0
                : System.identityHashCode(frost)) + "@" + width + "x" + height + dock + clock
                + search;
        if (key.equals(glassKey)) {
            return;
        }
        glassKey = key;
        final int generation = ++glassGeneration;
        if (!bend) {
            host.scroll.dockMaterial.setFrost(frost, width, height, HeroBackgroundView.ZOOM, dock, 0x1F000000);
            host.clockPill.setFrost(frost, width, height, HeroBackgroundView.ZOOM, clock);
            host.searchPill.setFrost(frost, width, height, HeroBackgroundView.ZOOM, search);
            return;
        }
        if (host.isDestroyed()) {
            // The executor is down with the activity.
            return;
        }
        final float dockRadius = Ui.dpf(host, HomeActivity.DOCK_RADIUS_DP);
        glassBaker.execute(() -> {
            if (generation != glassGeneration || host.isDestroyed()) {
                return;
            }
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            Bitmap dockLens = null;
            Bitmap clockLens = null;
            Bitmap searchLens = null;
            try {
                dockLens = GlassLens.bake(source, width, height, HeroBackgroundView.ZOOM, dock,
                        dockRadius, DOCK_LENS_SCALE);
                if (generation != glassGeneration || host.isDestroyed()) {
                    recycleQuietly(dockLens);
                    return;
                }
                clockLens = GlassLens.bake(source, width, height, HeroBackgroundView.ZOOM, clock,
                        clock.height() / 2f, 1);
                if (generation != glassGeneration || host.isDestroyed()) {
                    recycleQuietly(dockLens);
                    recycleQuietly(clockLens);
                    return;
                }
                searchLens = GlassLens.bake(source, width, height, HeroBackgroundView.ZOOM, search,
                        search.height() / 2f, 1);
            } catch (RuntimeException | OutOfMemoryError ignored) {
                // The glass stays dark, which still reads as glass.
            }
            final Bitmap bakedDock = dockLens;
            final Bitmap bakedClock = clockLens;
            final Bitmap bakedSearch = searchLens;
            host.runOnUiThread(() -> {
                if (generation == glassGeneration && !host.isDestroyed()) {
                    host.scroll.dockMaterial.setBackdrop(bakedDock, 0x1F000000);
                    host.clockPill.setBackdrop(bakedClock);
                    host.searchPill.setBackdrop(bakedSearch);
                } else {
                    recycleQuietly(bakedDock);
                    recycleQuietly(bakedClock);
                    recycleQuietly(bakedSearch);
                }
            });
        });
    }

    /** Where a view is laid out on the screen, ignoring its focus scale. */
    private Rect screenRect(View view) {
        int left = 0;
        int top = 0;
        View walk = view;
        while (walk != null && walk != host.root) {
            left += walk.getLeft();
            top += walk.getTop();
            walk = walk.getParent() instanceof View ? (View) walk.getParent() : null;
        }
        return new Rect(left, top, left + view.getWidth(), top + view.getHeight());
    }

    void applyWallpaper() {
        int index = host.prefs.wallpaper();
        String uri = host.prefs.wallpaperUri();
        String key = BackdropView.key(index, uri);
        int tier = DeviceTier.get(host);
        if (!key.equals(lensWallpaperKey) || lensTier != tier) {
            // The old bake can finish before the replacement decode posts its first result.
            lensWallpaperKey = key;
            lensTier = tier;
            lensSource = null;
            glassKey = "";
            glassGeneration++;
        }
        Bitmap blur = BackdropView.remembered(key);
        if (blur != null) useSoftened(blur);
        wallpapers.load(index, uri, host.getResources().getDisplayMetrics().widthPixels,
                host.getResources().getDisplayMetrics().heightPixels, tier,
                new WallpaperLoader.Listener() {
                    @Override public void onBlur(Bitmap preview) {
                        if (host.isFinishing() || host.isDestroyed()) return;
                        useSoftened(preview);
                        bakeGlass();
                    }

                    @Override public void onLoaded(WallpaperLoader.Result result) {
                        if (host.isFinishing() || host.isDestroyed()) return;
                        lensSource = result.lens;
                        useSoftened(result.blur);
                        host.hero.setWallpaper(result.picture);
                        bakeGlass();
                    }
                });
    }

    private void useSoftened(Bitmap blur) {
        softened = blur;
        host.hero.setPlaceholder(blur);
        host.gridBackdrop.setSoftened(blur);
    }

    /** Lets the screen-sized pictures go. The blur stays: it is a few kilobytes. */
    void releaseWallpaper() {
        wallpapers.release();
        lensSource = null;
        glassKey = "";
        glassGeneration++;
        host.hero.release();
        if (host.scroll.dockMaterial != null) {
            host.scroll.dockMaterial.setBackdrop(null, 0x1F000000);
            host.clockPill.setBackdrop(null);
            host.searchPill.setBackdrop(null);
        }
    }

    private static void recycleQuietly(Bitmap bitmap) {
        if (bitmap != null && !bitmap.isRecycled()) {
            bitmap.recycle();
        }
    }

    void close() {
        glassGeneration++;
        wallpapers.close();
        glassBaker.shutdownNow();
    }
}
