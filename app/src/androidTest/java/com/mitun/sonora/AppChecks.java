package com.mitun.sonora;

import static com.mitun.sonora.DeviceChecks.onMain;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.mitun.sonora.tools.ToolActivity;
import com.mitun.sonora.tools.ToolRoutes;
import com.mitun.sonora.ui.ScreenStack;
import com.mitun.sonora.ui.SettingRow;
import com.mitun.sonora.ui.Theme;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Real PackageManager and Activity regressions, without changing any user package. */
public final class AppChecks {
    private interface Check { void run() throws Exception; }

    public static void run(Instrumentation instrumentation) {
        StringBuilder result = new StringBuilder("\n");
        int failures = 0;
        Check[] checks = {() -> packageObservationBeforeRead(instrumentation),
                () -> invalidation(instrumentation), () -> hiddenLauncher(instrumentation),
                () -> filterInk(instrumentation), () -> screenIdentity(instrumentation),
                () -> companionScreenRoute(instrumentation),
                () -> backAfterWindowBlur(instrumentation),
                () -> com.mitun.sonora.ui.WallpaperChecks.cachedWallpaperCancelsNewerDecode(instrumentation),
                () -> com.mitun.files.ThumbnailChecks.verify(instrumentation)};
        String[] names = {"package observation starts before reading apps",
                "cache invalidation never waits for app loading", "disabled launchers remain restorable",
                "focused app filters keep dark ink", "screen identity survives title changes",
                "companion tool route opens the screen on the existing stack",
                "Home ignores Back released after window blur",
                "cached wallpaper rejects an intervening decode", "thumbnail cache and rows respect lifetime"};
        for (int i = 0; i < checks.length; i++) {
            try { checks[i].run(); result.append("PASS: ").append(names[i]).append('\n'); }
            catch (Throwable failure) { failures++; result.append("FAIL: ").append(names[i]).append(": ").append(failure).append('\n'); }
        }
        Bundle report = new Bundle();
        report.putString("stream", result.toString());
        instrumentation.finish(failures == 0 ? -1 : 0, report);
    }

    private static void backAfterWindowBlur(Instrumentation instrumentation) {
        HomeActivity home = (HomeActivity) instrumentation.startActivitySync(
                new Intent(instrumentation.getTargetContext(), HomeActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        try {
            onMain(instrumentation, () -> {
                home.openSearch();
                require(home.overlays.searchOverlay != null, "Search did not open");
                long press = SystemClock.uptimeMillis();
                home.dispatchKeyEvent(backEvent(press, KeyEvent.ACTION_DOWN));
                // Deliver the window callbacks explicitly. No permission dialog,
                // user app or extra window is needed to exercise this boundary.
                home.onWindowFocusChanged(false);
                home.onWindowFocusChanged(true);
                home.dispatchKeyEvent(backEvent(press, KeyEvent.ACTION_UP));
                require(home.overlays.searchOverlay != null, "Late Back closed Search");

                home.dispatchKeyEvent(backEvent(press + 1, KeyEvent.ACTION_DOWN));
                // Android may report another key's down time on a chord.
                home.dispatchKeyEvent(backEvent(press + 2, KeyEvent.ACTION_UP));
                require(home.overlays.searchOverlay == null, "Fresh Back did not close Search");
            });
        } finally {
            onMain(instrumentation, home::finish);
        }
    }

    private static KeyEvent backEvent(long downTime, int action) {
        return new KeyEvent(downTime, downTime, action, KeyEvent.KEYCODE_BACK, 0);
    }

    private static void screenIdentity(Instrumentation instrumentation) {
        onMain(instrumentation, () -> {
            ScreenStack stack = new ScreenStack(
                    instrumentation.getTargetContext(), null);
            Object inputs = new Object(), other = new Object();
            List<SettingRow> rows = Collections.emptyList();
            if (stack.isTop(inputs) || stack.isTop(null)) throw new AssertionError("Empty stack has an owner");
            stack.pushSettings(inputs, "Inputs", rows);
            stack.refreshSettings("Renamed inputs", rows);
            if (!stack.isTop(inputs)) throw new AssertionError("Rename lost screen identity");
            stack.pushSettings(other, "Renamed inputs", rows);
            if (stack.isTop(inputs) || !stack.isTop(other)) throw new AssertionError("Same title matched wrong owner");
            stack.pop();
            if (!stack.isTop(inputs)) throw new AssertionError("Back lost screen identity");
            stack.refreshContent("Custom inputs", null, new View(instrumentation.getTargetContext()));
            if (!stack.isTop(inputs)) throw new AssertionError("Custom refresh lost screen identity");
            stack.pushSettings("Unowned page", rows);
            if (stack.isTop(inputs) || stack.isTop(null)) throw new AssertionError("Unowned page matched an owner");
            stack.refreshContentBelow("Renamed below", null, new View(instrumentation.getTargetContext()));
            stack.pop();
            if (!stack.isTop(inputs)) throw new AssertionError("Refresh below lost screen identity");
            stack.showContent("Inputs", null, new View(instrumentation.getTargetContext()));
            if (stack.isTop(inputs)) throw new AssertionError("Replacement kept old screen identity");
        });
    }

    private static void companionScreenRoute(Instrumentation instrumentation) {
        ToolActivity tools = (ToolActivity) instrumentation.startActivitySync(
                new Intent(instrumentation.getTargetContext(), ToolActivity.class)
                        .putExtra(ToolActivity.EXTRA_SCREEN, ToolRoutes.SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            onMain(instrumentation, () -> {
                ScreenStack stack = tools.stack();
                View settings = stack.topContent();
                int depth = stack.depth();

                tools.openCompanionScreen(ToolRoutes.SAVER);
                require(stack.depth() == depth + 1, "Screen Saver did not open over Settings");
                require(text(stack.getChildAt(stack.getChildCount() - 1), "Screen Saver") != null,
                        "Companion route did not open Screen Saver");
                stack.pop();
                require(stack.topContent() == settings, "Back did not restore the Settings screen");
            });
        } finally {
            onMain(instrumentation, tools::finish);
        }
    }

    private static void packageObservationBeforeRead(Instrumentation instrumentation) {
        onMain(instrumentation, () -> {
            int[] legacyServiceLookups = {0};
            Context context = new ContextWrapper(instrumentation.getTargetContext()) {
                @Override public Context getApplicationContext() { return this; }

                @Override public Object getSystemService(String name) {
                    if (Context.LAUNCHER_APPS_SERVICE.equals(name)) {
                        legacyServiceLookups[0]++;
                        return null;
                    }
                    return super.getSystemService(name);
                }
            };
            AppChanges changes = new AppChanges(context);
            changes.markRead();
            int expected = Build.VERSION.SDK_INT < 26 ? 1 : 0;
            require(legacyServiceLookups[0] == expected,
                    "App-list read started without selecting the expected package observation");
        });
    }

    private static void invalidation(Instrumentation instrumentation) throws Exception {
        AppRepository.invalidate();
        CountDownLatch entered = new CountDownLatch(1), release = new CountDownLatch(1), invalidated = new CountDownLatch(1);
        ContextWrapper context = new ContextWrapper(instrumentation.getTargetContext()) {
            @Override public PackageManager getPackageManager() {
                entered.countDown();
                try { release.await(5, TimeUnit.SECONDS); }
                catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                return super.getPackageManager();
            }
        };
        Thread loader = new Thread(() -> AppRepository.load(context, 0), "app-cache-check");
        loader.start();
        boolean prompt;
        try {
            require(entered.await(3, TimeUnit.SECONDS), "Loader did not enter PackageManager");
            new Handler(Looper.getMainLooper()).post(() -> { AppRepository.invalidate(); invalidated.countDown(); });
            prompt = invalidated.await(200, TimeUnit.MILLISECONDS);
        } finally {
            release.countDown();
            loader.join(5000);
        }
        require(prompt, "UI invalidation blocked behind PackageManager/artwork loading");
        require(!loader.isAlive(), "Loader did not finish");
        int[] reads = {0};
        AppRepository.get(new ContextWrapper(instrumentation.getTargetContext()) {
            @Override public PackageManager getPackageManager() { reads[0]++; return super.getPackageManager(); }
        }, 0);
        require(reads[0] > 0, "Invalidated load republished stale cache");
        AppRepository.invalidate();
    }

    private static void hiddenLauncher(Instrumentation instrumentation) {
        try {
            String fixture = instrumentation.getContext().getPackageName();
            for (AppManager.Item item : AppManager.load(instrumentation.getTargetContext())) {
                if (fixture.equals(item.packageName)) {
                    require(item.hasLauncherEntry && item.hidden, "Disabled test launcher disappeared from restore controls");
                    return;
                }
            }
            throw new AssertionError("Fixture package missing");
        } finally { AppManager.invalidate(); }
    }

    private static void filterInk(Instrumentation instrumentation) throws Exception {
        Activity activity = instrumentation.startActivitySync(new Intent(instrumentation.getTargetContext(), ToolActivity.class)
                .putExtra(ToolActivity.EXTRA_SCREEN, "apps").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            onMain(instrumentation, () -> {
                TextView filter = text(activity.getWindow().getDecorView(), "All");
                require(filter != null, "All filter missing");
                filter.requestFocus();
            });
            Thread.sleep(600);
            onMain(instrumentation, () -> {
                TextView filter = text(activity.getWindow().getDecorView(), "All");
                require(filter.isFocused() && filter.getCurrentTextColor() == Theme.INK_ON_FOCUS,
                        "Focused white filter has unreadable ink");
                activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
                activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
                require(filter.getCurrentTextColor() == Theme.INK_ON_FOCUS, "Selection overwrote focused ink");
            });
        } finally { onMain(instrumentation, activity::finish); }
    }

    private static TextView text(View view, String label) {
        if (view instanceof TextView && label.equals(((TextView) view).getText().toString())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) view;
            for (int i = 0; i < parent.getChildCount(); i++) {
                TextView found = text(parent.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

}
