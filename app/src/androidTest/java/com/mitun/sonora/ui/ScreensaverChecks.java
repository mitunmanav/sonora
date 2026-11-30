package com.mitun.sonora.ui;

import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.view.View;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Device checks using real Canvas and Handler APIs, without test dependencies. */
public final class ScreensaverChecks {
    private final Instrumentation instrumentation;
    private final StringBuilder results = new StringBuilder();
    private int failures;
    private ScreensaverChecks(Instrumentation instrumentation) { this.instrumentation = instrumentation; }

    public static void run(Instrumentation instrumentation) { new ScreensaverChecks(instrumentation).run(); }

    private void run() {
        instrumentation.runOnMainSync(() -> {
            check("sampled landscape covers view", () -> covers(16, 9));
            check("portrait covers view", () -> covers(9, 16));
            check("landscape crop covers view", () -> covers(16, 12));
            check("reduced still sleeps", () -> cadence(true, false, false));
            check("drift keeps frame cadence", () -> cadence(false, false, false));
            check("crossfade keeps frame cadence", () -> cadence(true, true, false));
            check("failed decode retry is timely", () -> cadence(true, false, true));
            check("overlay toggle wakes ticker", this::overlayWake);
            check("stop removes ticker", this::stopCancelsTicker);
        });
        Bundle report = new Bundle();
        report.putString("stream", "\n" + results + "Failures: " + failures + "\n");
        instrumentation.finish(failures == 0 ? -1 : 0, report);
    }

    private interface Check { void run() throws Exception; }

    private void check(String name, Check test) {
        try {
            test.run();
            results.append("PASS: ").append(name).append('\n');
        } catch (Throwable error) {
            failures++;
            results.append("FAIL: ").append(name).append(": ").append(error).append('\n');
        }
    }

    private void covers(int width, int height) throws Exception {
        Class<?> type = Class.forName("com.mitun.sonora.ui.ScreensaverView$SceneView");
        Constructor<?> constructor = type.getDeclaredConstructor(android.content.Context.class);
        constructor.setAccessible(true);
        View scene = (View) constructor.newInstance(instrumentation.getTargetContext());
        Bitmap photo = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        photo.setDensity(Bitmap.DENSITY_NONE);
        photo.eraseColor(Color.RED);
        Method setBitmap = type.getDeclaredMethod("setSceneBitmap", Bitmap.class);
        setBitmap.setAccessible(true);
        setBitmap.invoke(scene, photo);
        scene.layout(0, 0, 64, 36);
        assertCovered(scene, 64, 36);
        scene.layout(0, 0, 36, 64);
        assertCovered(scene, 36, 64);
        photo.recycle();
    }

    private void assertCovered(View scene, int width, int height) {
        Bitmap frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        frame.setDensity(Bitmap.DENSITY_NONE);
        scene.draw(new Canvas(frame));
        try {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (frame.getPixel(x, y) != Color.RED) {
                        throw new AssertionError("uncovered pixel at " + x + "," + y);
                    }
                }
            }
        } finally {
            frame.recycle();
        }
    }

    private static Field field(String name) throws Exception {
        Field field = ScreensaverView.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static final class RecordingHandler extends Handler {
        long delay;
        RecordingHandler() { super(Looper.getMainLooper()); }
        @Override public boolean sendMessageAtTime(Message message, long uptime) {
            delay = uptime - SystemClock.uptimeMillis();
            return true;
        }
    }

    private void cadence(boolean reduced, boolean fading, boolean retry) throws Exception {
        ScreensaverView saver = new ScreensaverView(instrumentation.getTargetContext());
        RecordingHandler handler = new RecordingHandler();
        try {
            field("handler").set(saver, handler);
            field("reduced").setBoolean(saver, reduced);
            field("running").setBoolean(saver, true);
            long now = SystemClock.elapsedRealtime();
            field("sceneStartedAt").setLong(saver, now);
            if (retry) field("retryAt").setLong(saver, now + 2500);
            if (fading) {
                field("incoming").set(saver, field("sceneB").get(saver));
                field("fadeStart").setLong(saver, now);
            }
            ((Runnable) field("tick").get(saver)).run();
            results.append("  next tick: ").append(handler.delay).append(" ms\n");
            if (reduced && !fading) {
                if (handler.delay < 500 || retry && handler.delay > 2500) {
                    throw new AssertionError("unexpected delay " + handler.delay + " ms");
                }
            } else if (handler.delay > 50) {
                throw new AssertionError("animation delayed " + handler.delay + " ms");
            }
        } finally {
            detach(saver);
        }
    }

    private void overlayWake() throws Exception {
        ScreensaverView saver = new ScreensaverView(instrumentation.getTargetContext());
        RecordingHandler handler = new RecordingHandler();
        try {
            field("handler").set(saver, handler);
            field("reduced").setBoolean(saver, true);
            field("running").setBoolean(saver, true);
            handler.delay = 60000;
            saver.setShowOverlay(false);
            if (handler.delay > 0) throw new AssertionError("overlay did not wake ticker");
        } finally {
            detach(saver);
        }
    }

    private void stopCancelsTicker() throws Exception {
        ScreensaverView saver = new ScreensaverView(instrumentation.getTargetContext());
        try {
            Handler handler = (Handler) field("handler").get(saver);
            Runnable tick = (Runnable) field("tick").get(saver);
            handler.postDelayed(tick, 60000);
            saver.stop();
            if (handler.hasMessages(0)) throw new AssertionError("hidden ticker remains");
        } finally {
            detach(saver);
        }
    }

    private void detach(ScreensaverView saver) throws Exception {
        Method detach = ScreensaverView.class.getDeclaredMethod("onDetachedFromWindow");
        detach.setAccessible(true);
        detach.invoke(saver);
    }
}
