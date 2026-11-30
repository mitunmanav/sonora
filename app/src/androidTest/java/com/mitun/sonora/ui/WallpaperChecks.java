package com.mitun.sonora.ui;

import android.app.Instrumentation;
import android.graphics.Bitmap;

import com.mitun.sonora.DeviceChecks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The Bitmap cache-hit path needs Android; request lifetime is also covered on the JVM. */
public final class WallpaperChecks {
    private WallpaperChecks() { }

    public static void cachedWallpaperCancelsNewerDecode(Instrumentation instrumentation) throws Exception {
        Bitmap picture = Bitmap.createBitmap(2, 2, Bitmap.Config.RGB_565);
        ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0,
                TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
        CountDownLatch entered = new CountDownLatch(1), release = new CountDownLatch(1);
        List<WallpaperLoader.Result> shown = new ArrayList<>();
        WallpaperLoader.Result cached = new WallpaperLoader.Result(picture, null, null);
        WallpaperLoader loader = new WallpaperLoader(worker, instrumentation::runOnMainSync,
                (request, preview) -> {
                    if (request.index == 0) return cached;
                    entered.countDown();
                    for (;;) {
                        try {
                            if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("decode not released");
                            break;
                        } catch (InterruptedException ignored) { /* Native decode can finish after cancellation. */ }
                    }
                    return new WallpaperLoader.Result(null, null, null);
                }, error -> { throw new AssertionError("Unexpected load failure", error); });
        WallpaperLoader.Listener listener = new WallpaperLoader.Listener() {
            @Override public void onBlur(Bitmap blur) { }
            @Override public void onLoaded(WallpaperLoader.Result result) { shown.add(result); }
        };
        try {
            DeviceChecks.onMain(instrumentation, () -> loader.load(0, null, 2, 2, 0, listener));
            worker.submit(() -> { }).get(5, TimeUnit.SECONDS);
            DeviceChecks.onMain(instrumentation, () -> loader.load(1, null, 2, 2, 0, listener));
            if (!entered.await(5, TimeUnit.SECONDS)) throw new AssertionError("Second decode never started");
            DeviceChecks.onMain(instrumentation, () -> loader.load(0, null, 2, 2, 0, listener));
            release.countDown();
            worker.submit(() -> { }).get(5, TimeUnit.SECONDS);
            DeviceChecks.onMain(instrumentation, () -> {
                if (shown.size() != 2 || shown.get(0) != cached || shown.get(1) != cached) {
                    throw new AssertionError("Late decode replaced cached wallpaper");
                }
            });
        } finally {
            release.countDown();
            DeviceChecks.onMain(instrumentation, loader::close);
            worker.awaitTermination(5, TimeUnit.SECONDS);
            picture.recycle();
        }
    }
}
