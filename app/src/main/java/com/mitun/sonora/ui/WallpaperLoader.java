package com.mitun.sonora.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Trace;
import android.util.Log;

import com.mitun.sonora.DeviceTier;
import com.mitun.sonora.Scenes;

import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Owns Home's wallpaper decoding and large images. Call load/release/close on main. */
public final class WallpaperLoader {
    static final class Request {
        final int index, width, height, tier;
        final String uri, blurKey, key;

        Request(int index, String uri, int width, int height, int tier) {
            this.index = index; this.uri = uri; this.width = width; this.height = height; this.tier = tier;
            blurKey = BackdropView.key(index, uri);
            key = blurKey + "@" + width + "x" + height + "/" + tier;
        }

        boolean custom() { return index < 0 && uri != null; }
    }

    public static final class Result {
        public final Bitmap picture, lens, blur;
        boolean saveBlur;

        Result(Bitmap picture, Bitmap lens, Bitmap blur) {
            this.picture = picture; this.lens = lens; this.blur = blur;
        }
    }

    public interface Listener {
        void onBlur(Bitmap blur);
        void onLoaded(Result result);
    }

    interface Preview { void accept(Bitmap blur); }
    interface Failure { void accept(Throwable error); }

    interface Decoder {
        Result decode(Request request, Preview preview) throws Exception;
        default void persist(Request request, Result result) { }
    }

    private final ThreadPoolExecutor worker;
    private final Executor main;
    private final Decoder decoder;
    private final Failure failure;
    private Future<?> pending;
    private String requested, loadedKey;
    private Result loaded;
    private long generation;
    private boolean closed;

    public WallpaperLoader(Context context, Executor main) {
        this(new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), task -> {
            Thread thread = new Thread(task, "sonora-wallpaper");
            thread.setDaemon(true);
            return thread;
        }), main, platformDecoder(context.getApplicationContext()),
                error -> Log.w("Sonora", "Wallpaper load failed (" + error.getClass().getSimpleName() + ")"));
    }

    WallpaperLoader(ThreadPoolExecutor worker, Executor main, Decoder decoder, Failure failure) {
        this.worker = worker; this.main = main; this.decoder = decoder; this.failure = failure;
    }

    public void load(int index, String uri, int width, int height, int tier, Listener listener) {
        if (closed) return;
        Request request = new Request(index, uri, width, height, tier);
        if (request.key.equals(loadedKey) && loaded != null
                && loaded.picture != null && !loaded.picture.isRecycled()) {
            if (requested != null) {
                generation++;
                cancelPending();
                requested = null;
            }
            listener.onLoaded(loaded);
            return;
        }
        if (request.key.equals(requested)) return;
        cancelPending();
        long ticket = ++generation;
        requested = request.key;
        try {
            pending = worker.submit(() -> {
                Result result;
                try {
                    result = decoder.decode(request, blur -> main.execute(() -> {
                        if (ticket == generation && !closed) listener.onBlur(blur);
                    }));
                } catch (Exception | OutOfMemoryError error) {
                    main.execute(() -> { if (ticket == generation && !closed) failure.accept(error); });
                    result = new Result(null, null, null);
                }
                Result decoded = result;
                main.execute(() -> {
                    if (ticket != generation || closed) return;
                    requested = null;
                    loadedKey = request.key;
                    loaded = decoded;
                    listener.onLoaded(decoded);
                });
                // Queue full-image publication before any cache fsync on slow storage.
                decoder.persist(request, decoded);
            });
        } catch (RuntimeException | OutOfMemoryError error) {
            requested = null;
            failure.accept(error);
        }
    }

    private void cancelPending() {
        if (pending != null) pending.cancel(true);
        pending = null;
        worker.purge();
    }

    /** Shared/published bitmaps may still be drawn; dropping references lets Android free them. */
    public void release() {
        generation++;
        cancelPending();
        requested = null;
        loadedKey = null;
        loaded = null;
    }

    public void close() {
        closed = true;
        release();
        worker.shutdownNow();
    }

    private static Decoder platformDecoder(Context context) {
        return new Decoder() {
            @Override public Result decode(Request request, Preview preview) {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                Bitmap picture = null, lens = null;
                Bitmap blur = BackdropView.remembered(request.blurKey);
                boolean saveBlur = false;
                Trace.beginSection("Sonora.wallpaper.load");
                try {
                    if (blur == null && !request.custom()) {
                        blur = WallpaperCache.read(context, request.blurKey);
                        if (blur != null) {
                            BackdropView.remember(request.blurKey, blur);
                            preview.accept(blur);
                        }
                    }
                    int divisor = DeviceTier.wallpaperDivisor(request.tier);
                    if (request.custom()) {
                        picture = Ui.decodeUri(context.getResources(), context.getContentResolver(),
                                Uri.parse(request.uri), request.width / divisor);
                    }
                    if (picture == null) {
                        picture = Ui.decodeScene(context.getResources(), Scenes.ALL.get(
                                Scenes.safeIndex(request.index)).res, request.width / divisor,
                                request.height / divisor, request.tier == DeviceTier.LOW
                                        ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888);
                    }
                    if (picture != null && blur == null) {
                        blur = BackdropView.soften(picture);
                        BackdropView.remember(request.blurKey, blur);
                        saveBlur = !request.custom();
                    }
                    if (picture != null && DeviceTier.bentGlass(request.tier)) {
                        lens = halfSize(picture);
                        picture = moveToGpu(picture);
                    }
                    if (picture == null) Log.w("Sonora", "Wallpaper decode returned no image");
                } catch (RuntimeException | OutOfMemoryError error) {
                    // Keep the partial image/blur available when an optional step fails.
                    Log.w("Sonora", "Wallpaper decode failed (" + error.getClass().getSimpleName() + ")");
                } finally {
                    Trace.endSection();
                }
                Result result = new Result(picture, lens, blur);
                result.saveBlur = saveBlur;
                return result;
            }

            @Override public void persist(Request request, Result result) {
                if (result.saveBlur) WallpaperCache.write(context, request.blurKey, result.blur);
            }
        };
    }

    private static Bitmap halfSize(Bitmap picture) {
        Bitmap half = Bitmap.createBitmap(Math.max(1, picture.getWidth() / 2),
                Math.max(1, picture.getHeight() / 2), Bitmap.Config.RGB_565);
        new Canvas(half).drawBitmap(picture, null, new Rect(0, 0, half.getWidth(), half.getHeight()),
                new Paint(Paint.FILTER_BITMAP_FLAG));
        return half;
    }

    private static Bitmap moveToGpu(Bitmap picture) {
        if (Build.VERSION.SDK_INT < 26) return picture;
        Bitmap gpu = picture.copy(Bitmap.Config.HARDWARE, false);
        if (gpu == null) return picture;
        picture.recycle();
        return gpu;
    }
}
