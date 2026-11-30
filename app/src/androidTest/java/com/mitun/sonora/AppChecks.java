package com.mitun.sonora;

import static com.mitun.sonora.DeviceChecks.onMain;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.mitun.sonora.tools.ToolActivity;
import com.mitun.sonora.ui.Theme;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Real PackageManager and Activity regressions, without changing any user package. */
public final class AppChecks {
    private interface Check { void run() throws Exception; }

    public static void run(Instrumentation instrumentation) {
        StringBuilder result = new StringBuilder("\n");
        int failures = 0;
        Check[] checks = {() -> invalidation(instrumentation), () -> hiddenLauncher(instrumentation),
                () -> filterInk(instrumentation)};
        String[] names = {"cache invalidation never waits for app loading", "disabled launchers remain restorable",
                "focused app filters keep dark ink"};
        for (int i = 0; i < checks.length; i++) {
            try { checks[i].run(); result.append("PASS: ").append(names[i]).append('\n'); }
            catch (Throwable failure) { failures++; result.append("FAIL: ").append(names[i]).append(": ").append(failure).append('\n'); }
        }
        Bundle report = new Bundle();
        report.putString("stream", result.toString());
        instrumentation.finish(failures == 0 ? -1 : 0, report);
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
