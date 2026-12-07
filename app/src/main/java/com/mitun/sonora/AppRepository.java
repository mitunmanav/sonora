package com.mitun.sonora;

import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mitun.sonora.ui.Ui;

/**
 * Loads launchable apps and small, pre-scaled artwork off the main thread.
 *
 * The result is cached: TVs kill background processes and the transition to the
 * launcher is slow if every resume re-queries PackageManager and re-decodes
 * every icon. Call {@link #invalidate()} when the set of apps may have changed.
 */
public final class AppRepository {
    private static final int ICON_MAX = 192;
    /** Artwork wider than this is upscaled rather than stored, to bound memory. */
    private static final int BANNER_MAX_W = 480;

    private static final class Cache {
        final List<AppEntry> entries;
        final int width;
        Cache(List<AppEntry> entries, int width) { this.entries = entries; this.width = width; }
    }
    private static volatile Cache cached;
    private static final Object CACHE_LOCK = new Object();
    private static int generation;

    private AppRepository() {
    }

    private static final Object LOAD_LOCK = new Object();

    /**
     * The cached list, loading it on a background thread if it is missing.
     *
     * @param tileWidthPx the width the artwork should be stored at, or 0 when
     *                    the caller only wants the names and does not care
     *                    what size the artwork is
     */
    public static List<AppEntry> get(Context context, int tileWidthPx) {
        Cache local = cached;
        if (local == null) {
            return load(context, tileWidthPx);
        }
        if (tileWidthPx > 0 && local.width != tileWidthPx) {
            // The artwork was stored for a different tile, so it is the wrong
            // size now. Reload rather than draw it stretched.
            return load(context, tileWidthPx);
        }
        return local.entries;
    }

    /** Rebuilds the list and the artwork. Call off the main thread. */
    public static List<AppEntry> load(Context context, int tileWidthPx) {
        synchronized (LOAD_LOCK) {
            final int ticket;
            synchronized (CACHE_LOCK) {
                Cache local = cached;
                if (local != null && (tileWidthPx <= 0 || local.width == tileWidthPx)) return local.entries;
                ticket = generation;
            }
            PackageManager pm = context.getPackageManager();
            Map<String, AppEntry> byPackage = new LinkedHashMap<>();
            collect(context, pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), byPackage, tileWidthPx);
            collect(context, pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), byPackage, tileWidthPx);
            List<AppEntry> out = new ArrayList<>(byPackage.values());
            synchronized (CACHE_LOCK) {
                if (ticket == generation) cached = new Cache(out, tileWidthPx);
            }
            return out;
        }
    }

    public static void invalidate() {
        // Never wait for PackageManager or icon decoding from a lifecycle/key callback.
        synchronized (CACHE_LOCK) {
            generation++;
            cached = null;
        }
    }

    private static void collect(Context context, PackageManager pm, Intent intent,
                                Map<String, AppEntry> out, int tileWidthPx) {
        List<ResolveInfo> resolved;
        try {
            resolved = pm.queryIntentActivities(intent, 0);
        } catch (RuntimeException e) {
            android.util.Log.w("Sonora", "App discovery query failed (" + e.getClass().getSimpleName() + ")");
            return;
        }
        // Callers that only want names (the settings lists) ask with a
        // zero tile width. Decoding artwork for them would be pure waste.
        boolean wantArtwork = tileWidthPx > 0;
        boolean low = wantArtwork && DeviceTier.get(context) == DeviceTier.LOW;
        int bannerW = wantArtwork ? Math.max(120, Math.min(BANNER_MAX_W, tileWidthPx)) : 0;
        int bannerH = wantArtwork ? Math.max(1, Math.round(bannerW * 0.6f)) : 0;
        int iconMax = low ? ICON_MAX / 2 : ICON_MAX;
        String selfPkg = context.getPackageName();

        for (ResolveInfo ri : resolved) {
            ActivityInfo ai = ri.activityInfo;
            if (ai == null || ai.applicationInfo == null) {
                continue;
            }
            String pkg = ai.packageName;
            if (selfPkg.equals(pkg) || out.containsKey(pkg)) {
                continue;
            }
            ApplicationInfo app = ai.applicationInfo;
            // The launcher query above only answers with enabled, launchable
            // activities, so asking the package manager again per app would
            // be two more calls each for an answer already in hand.
            CharSequence loadedLabel = null;
            try {
                loadedLabel = ai.loadLabel(pm);
            } catch (RuntimeException ignored) {
            }
            if (loadedLabel == null || loadedLabel.length() == 0) {
                loadedLabel = pkg;
            }

            Bitmap icon = null;
            Bitmap banner = null;
            if (wantArtwork) {
                Drawable bannerDrawable = null;
                try {
                    bannerDrawable = ai.loadBanner(pm);
                    if (bannerDrawable == null) {
                        bannerDrawable = app.loadBanner(pm);
                    }
                } catch (RuntimeException ignored) {
                }

                // Artwork is stored at the size the tile actually draws at, so
                // a 1080p stick does not carry 4K pictures around in memory.
                if (validBannerRatio(bannerDrawable)) {
                    banner = drawWide(bannerDrawable, bannerW, bannerH, low);
                }
                if (banner == null) {
                    Drawable iconDrawable = null;
                    try {
                        iconDrawable = ai.loadIcon(pm);
                        if (iconDrawable == null) {
                            iconDrawable = app.loadIcon(pm);
                        }
                    } catch (RuntimeException ignored) {
                    }
                    int iconW = iconDrawable == null ? 0 : iconDrawable.getIntrinsicWidth();
                    int iconH = iconDrawable == null ? 0 : iconDrawable.getIntrinsicHeight();
                    float iconRatio = iconH > 0 ? iconW / (float) iconH : 1f;
                    if (iconDrawable != null && iconRatio > 1.25f && iconRatio < 2.4f) {
                        // Wide icon: decode once directly as banner without a wasted square copy.
                        banner = Ui.drawableToBitmap(iconDrawable, bannerW, bannerH, true);
                    } else {
                        icon = Ui.drawableToBitmap(iconDrawable, iconMax, iconMax, true);
                    }
                }
            }

            int accent = banner != null ? Ui.averageColor(banner)
                    : icon != null ? Ui.averageColor(icon) : 0;
            if (accent == 0) {
                accent = 0xFF3A3F4A;
            }
            out.put(pkg, new AppEntry(loadedLabel.toString(), pkg,
                    new ComponentName(ai.packageName, ai.name),
                    icon, banner, accent, false));
        }
    }

    private static boolean validBannerRatio(Drawable drawable) {
        if (drawable == null) {
            return false;
        }
        int w = drawable.getIntrinsicWidth();
        int h = drawable.getIntrinsicHeight();
        if (w <= 0 || h <= 0) {
            return false;
        }
        float ratio = w / (float) h;
        return ratio >= 1.25f && ratio <= 2.6f;
    }

    private static Bitmap drawWide(Drawable drawable, int maxW, int maxH, boolean low) {
        int w = drawable.getIntrinsicWidth();
        int h = drawable.getIntrinsicHeight();
        if (w <= 0 || h <= 0) {
            return Ui.drawableToBitmap(drawable, maxW, maxH, true);
        }
        float scale = Math.min(maxW / (float) w, maxH / (float) h);
        int tw = Math.max(1, Math.round(w * scale));
        int th = Math.max(1, Math.round(h * scale));
        try {
            // TV banners are opaque photographs, so 16 bits a pixel is enough
            // and halves the biggest cache in the app. A banner with real
            // transparency keeps its alpha.
            boolean opaque = drawable.getOpacity() == android.graphics.PixelFormat.OPAQUE;
            if (!opaque && drawable instanceof android.graphics.drawable.BitmapDrawable) {
                Bitmap src = ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
                opaque = src != null && !src.hasAlpha();
            }
            Bitmap.Config config = opaque ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888;
            Bitmap bitmap = Bitmap.createBitmap(tw, th, config);
            Canvas canvas = new Canvas(bitmap);
            drawable.setBounds(0, 0, tw, th);
            drawable.draw(canvas);
            // Most banners say they may be transparent and then are not. On the
            // lightest tier that is worth checking, for half the memory.
            if (low && config == Bitmap.Config.ARGB_8888 && fullyOpaque(bitmap)) {
                Bitmap small = bitmap.copy(Bitmap.Config.RGB_565, false);
                if (small != null) {
                    bitmap.recycle();
                    return small;
                }
            }
            return bitmap;
        } catch (RuntimeException | OutOfMemoryError ignored) {
            return null;
        }
    }

    private static boolean fullyOpaque(Bitmap bitmap) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if (row[x] >>> 24 != 0xFF) {
                    return false;
                }
            }
        }
        return true;
    }
}
