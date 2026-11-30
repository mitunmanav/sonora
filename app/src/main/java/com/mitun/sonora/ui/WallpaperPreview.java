package com.mitun.sonora.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mitun.sonora.Scenes;
import com.mitun.sonora.DeviceTier;

import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.LinkedBlockingQueue;

/** One small preview. Focus never changes the saved wallpaper. */
public final class WallpaperPreview extends LinearLayout {
    private final ImageView image;
    private final TextView caption;
    private final ThreadPoolExecutor decoder = new ThreadPoolExecutor(1, 1, 0L,
            TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), task -> {
                Thread thread = new Thread(task, "sonora-wallpaper-preview");
                thread.setPriority(Thread.MIN_PRIORITY);
                return thread;
            });
    private Future<?> pending;
    private int generation;
    private int sceneIndex;

    public WallpaperPreview(Context context) {
        super(context);
        setOrientation(VERTICAL);
        image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int width = Math.round(getResources().getDisplayMetrics().widthPixels * .40f);
        addView(image, new LayoutParams(LayoutParams.MATCH_PARENT, width * 9 / 16));
        caption = new TextView(context);
        caption.setTextColor(Theme.inkSoft());
        caption.setGravity(Gravity.CENTER);
        Type.apply(caption, Type.BODY);
        caption.setPadding(0, Ui.dp(context, 12), 0, 0);
        addView(caption, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    public void showScene(int index) {
        sceneIndex = index;
        final int ticket = ++generation;
        if (pending != null) pending.cancel(true);
        decoder.purge();
        image.setImageDrawable(null);
        image.setContentDescription(null);
        if (index < 0 || index >= Scenes.ALL.size()) {
            caption.setText("Choose a photo from this device.\nThe system file picker opens on OK.");
            return;
        }
        Scenes.Scene scene = Scenes.ALL.get(index);
        caption.setText(scene.name + "\n" + scene.credit + "\nOK to use this wallpaper");
        if (getWindowVisibility() != VISIBLE || decoder.isShutdown()) return;
        final Bitmap.Config config = DeviceTier.get(getContext()) == DeviceTier.LOW
                ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888;
        pending = decoder.submit(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            Bitmap picture;
            try {
                picture = Ui.decodeScene(getResources(), scene.res, 480, 270, config);
            } catch (RuntimeException | OutOfMemoryError failure) {
                picture = null;
            }
            final Bitmap result = picture;
            post(() -> {
                if (ticket != generation || !isAttachedToWindow() || getWindowVisibility() != VISIBLE) {
                    if (result != null) result.recycle();
                    return;
                }
                image.setImageBitmap(result);
                image.setContentDescription(result == null ? "Preview unavailable" : "Preview: " + scene.name);
                if (result == null) caption.append("\nPreview unavailable");
            });
        });
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (image == null) return;
        if (visibility == View.VISIBLE) showScene(sceneIndex);
        else {
            generation++;
            if (pending != null) pending.cancel(true);
            image.setImageDrawable(null);
        }
    }

    @Override protected void onDetachedFromWindow() {
        generation++;
        decoder.shutdownNow();
        image.setImageDrawable(null);
        super.onDetachedFromWindow();
    }
}
