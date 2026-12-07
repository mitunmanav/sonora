package com.mitun.sonora.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.view.View;

import com.mitun.sonora.Prefs;
import com.mitun.sonora.Scenes;

/**
 * The wallpaper behind the tools, blurred and darkened the way tvOS Settings
 * sits on the desktop. It is decoded at thumbnail size and stretched, which is
 * the cheapest blur there is: a few kilobytes instead of another screen-sized
 * bitmap.
 */
public final class BackdropView extends View {
    private static final int WIDTH = 96;
    private static final int HEIGHT = 54;

    /**
     * The last blur made, shared across screens. Opening Settings must not decode
     * a JPEG on the main thread when the home screen has already done the work.
     */
    private static String softKey;
    private static Bitmap softBitmap;

    private Bitmap bitmap;
    private final Paint drawPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final RectF drawRect = new RectF();
    private final int fallbackColor;

    /**
     * Cheap: it only looks in the shared blur. A miss draws the scrim over
     * black until the caller hands a bitmap to {@link #setSoftened}; decoding
     * here would run on whatever thread constructed the view.
     */
    public BackdropView(Context context) {
        super(context);
        Prefs prefs = new Prefs(context);
        bitmap = remembered(key(prefs.wallpaper(), prefs.wallpaperUri()));
        int scrimColor = Theme.backdropScrim();
        drawPaint.setColorFilter(new PorterDuffColorFilter(scrimColor, PorterDuff.Mode.SRC_OVER));
        fallbackColor = premixOverBlack(scrimColor);
    }

    /** What identifies a wallpaper in the shared blur. */
    public static String key(int wallpaper, String uri) {
        return wallpaper < 0 && uri != null ? "u:" + uri : "s:" + Scenes.safeIndex(wallpaper);
    }

    public static synchronized Bitmap remembered(String key) {
        return key.equals(softKey) && softBitmap != null && !softBitmap.isRecycled()
                ? softBitmap : null;
    }

    public static synchronized void remember(String key, Bitmap blurred) {
        softKey = key;
        softBitmap = blurred;
    }

    /** A backdrop that is handed its blur, so the home screen makes it only once. */
    public BackdropView(Context context, Bitmap blurred) {
        super(context);
        int scrimColor = Theme.backdropScrim();
        drawPaint.setColorFilter(new PorterDuffColorFilter(scrimColor, PorterDuff.Mode.SRC_OVER));
        fallbackColor = premixOverBlack(scrimColor);
        bitmap = blurred;
    }

    private static int premixOverBlack(int color) {
        int a = Color.alpha(color);
        int r = (Color.red(color) * a + 127) / 255;
        int g = (Color.green(color) * a + 127) / 255;
        int b = (Color.blue(color) * a + 127) / 255;
        return Color.rgb(r, g, b);
    }

    /** The small blurred picture, for glass that frosts what is behind it. */
    public Bitmap softened() {
        return bitmap;
    }

    public void setSoftened(Bitmap blurred) {
        if (bitmap == blurred) {
            return;
        }
        bitmap = blurred;
        invalidate();
    }

    /**
     * Its two draws never overlap in a way alpha could show, and without this a
     * fade costs an offscreen buffer the size of the screen on every frame.
     */
    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    /**
     * Blurs the thumbnail before it is stretched. Stretching a sharp thumbnail
     * shows its pixels as a mosaic; a smooth one stretches into a smooth blur.
     */
    public static Bitmap soften(Bitmap decoded) {
        if (decoded == null) {
            return null;
        }
        // The decoder only samples by powers of two and hands back an immutable
        // bitmap, so the thumbnail is drawn at its real size first.
        int w = WIDTH;
        int h = HEIGHT;
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Ui.drawCenterCrop(new Canvas(bitmap), decoded, new RectF(0f, 0f, w, h), 1f, 0f, 0f);
        int[] pixels = new int[w * h];
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h);
        bitmap.setPixels(BackdropBlur.soften(pixels, w, h), 0, w, 0, 0, w, h);
        return bitmap;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (bitmap != null && !bitmap.isRecycled()) {
            destination.set(0f, 0f, width, height);
            Ui.drawCenterCrop(canvas, bitmap, destination, 1f, 0f, 0f, drawPaint, drawRect);
        } else {
            canvas.drawColor(fallbackColor);
        }
    }
}
