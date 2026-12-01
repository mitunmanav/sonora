package com.mitun.sonora;

import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;

import com.mitun.sonora.tools.ToolActivity;
import com.mitun.sonora.ui.AppSwitcherView;
import com.mitun.sonora.ui.SearchOverlay;
import com.mitun.sonora.ui.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Real app renderers with synthetic data, loaded only after the debug guard. */
final class DebugScreenCaptures {
    private interface UiWork { void run() throws Exception; }

    private static void ui(ScreenCaptures captures, UiWork work) {
        DeviceChecks.onMain(captures.test, () -> {
            try { work.run(); }
            catch (Exception failure) { throw new AssertionError("Fixture UI failed", failure); }
        });
    }

    private static Object call(Object target, String name) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(target);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static AlertDialog dialog(Object panel) throws Exception {
        Field field = panel.getClass().getDeclaredField("dialog");
        field.setAccessible(true);
        AlertDialog result = (AlertDialog) field.get(panel);
        if (result == null || !result.isShowing()) throw new AssertionError("Fixture dialog is not showing");
        return result;
    }

    private static EditText textField(View view) {
        if (view instanceof EditText) return (EditText) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText found = textField(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static SearchOverlay search(HomeActivity host, List<AppEntry> apps) {
        Grid.Metrics metrics = host.gridMetrics();
        return new SearchOverlay(host, apps, Ui.dp(host, metrics.tileWidthDp),
                Ui.dp(host, metrics.tileHeightDp), Ui.dp(host, metrics.gapDp), metrics.columns,
                Ui.dp(host, metrics.marginDp), host.backdrop.softened, new SearchOverlay.Listener() {
                    @Override public void onPicked(AppEntry entry) { }
                    @Override public void onClosed() { }
                });
    }

    @SuppressWarnings("unchecked")
    static void run(ScreenCaptures captures, String theme) throws Exception {
        if ((captures.test.getTargetContext().getApplicationInfo().flags
                & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0) {
            throw new AssertionError("Synthetic renderer captures require a debug target");
        }
        Object[] panel = {null};
        try {
            captures.test.setInTouchMode(false);
            captures.launch(new Intent().setClassName(captures.test.getTargetContext(),
                    "com.mitun.sonora.HomeActivity"));
            HomeActivity home = (HomeActivity) captures.activity;
            List<AppEntry> apps = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                apps.add(new AppEntry("Fixture " + (i + 1), "fixture." + i,
                        null, null, null, 0xFF336699 + i * 0x001133, false));
            }
            FrameLayout[] overlay = {null};
            ui(captures, () -> {
                overlay[0] = new FrameLayout(home);
                home.addContentView(overlay[0], new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                AppSwitcherView switcher = new AppSwitcherView(home, apps, home.backdrop.softened,
                        new AppSwitcherView.Listener() {
                            @Override public void onPick(AppEntry entry) { }
                            @Override public void onCloseApp(String packageName) { }
                            @Override public void onDismiss() { }
                        });
                overlay[0].addView(switcher);
                switcher.open();
            });
            captures.capture(theme + "-home-switcher-populated-fixture");
            ui(captures, () -> overlay[0].removeAllViews());
            ui(captures, () -> {
                SearchOverlay view = search(home, apps);
                overlay[0].addView(view);
                view.start();
            });
            captures.capture(theme + "-search-results-fixture");
            captures.typeLetters("fi");
            captures.capture(theme + "-search-query-fixture");
            ui(captures, () -> overlay[0].removeAllViews());
            ui(captures, () -> {
                SearchOverlay view = search(home, new ArrayList<>());
                overlay[0].addView(view);
                view.start();
            });
            captures.capture(theme + "-search-no-apps-fixture");
            ui(captures, () -> ((ViewGroup) overlay[0].getParent()).removeView(overlay[0]));

            captures.launch(new Intent().setClassName(captures.test.getTargetContext(),
                    "com.mitun.sonora.tools.ToolActivity").putExtra("screen", "settings"));
            ToolActivity host = (ToolActivity) captures.activity;
            ui(captures, () -> {
                Constructor<?> constructor = Class.forName("com.mitun.sonora.tools.InputsPanel")
                        .getDeclaredConstructor(ToolActivity.class);
                constructor.setAccessible(true);
                panel[0] = constructor.newInstance(host);
                set(panel[0], "loaded", true);
                host.stack().pushSettings(panel[0], "Inputs",
                        (List<com.mitun.sonora.ui.SettingRow>) call(panel[0], "rows"));
            });
            captures.capture(theme + "-input-unpaired-fixture");
            ui(captures, () -> {
                set(panel[0], "status", "No Sony TV found. Enter its address from TV network settings.");
                call(panel[0], "render");
            });
            captures.capture(theme + "-input-error-fixture");
            ui(captures, () -> { call(panel[0], "enterPin"); dialog(panel[0]); });
            captures.capture(theme + "-input-pin-fixture");
            captures.back();
            ui(captures, () -> {
                call(panel[0], "enterAddress");
                AlertDialog address = dialog(panel[0]);
                EditText input = textField(address.getWindow().getDecorView());
                if (input == null) throw new AssertionError("No address field in dialog");
                input.setText("not-an-ip");
                address.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            captures.capture(theme + "-input-invalid-address-fixture");
            ui(captures, () -> call(panel[0], "stop"));
            panel[0] = null;

            ui(captures, () -> {
                Context noAudio = new ContextWrapper(host) {
                    @Override public Object getSystemService(String name) {
                        return Context.AUDIO_SERVICE.equals(name) ? null : super.getSystemService(name);
                    }
                };
                Method rows = Class.forName("com.mitun.sonora.tools.SoundPanel")
                        .getDeclaredMethod("rows", Context.class);
                rows.setAccessible(true);
                host.stack().pushSettings("Sound", (List<com.mitun.sonora.ui.SettingRow>) rows.invoke(null, noAudio));
            });
            captures.capture(theme + "-sound-unavailable-fixture");

            File folder = new File(captures.test.getTargetContext().getCacheDir(), "screen-share-fixture");
            if (!folder.isDirectory() && !folder.mkdirs()) throw new AssertionError("No Share fixture folder");
            File sample = new File(folder, "Share me.txt");
            try {
                try (FileOutputStream stream = new FileOutputStream(sample)) {
                    stream.write("Share fixture\n".getBytes(StandardCharsets.UTF_8));
                }
                captures.launch(new Intent().setClassName(captures.test.getTargetContext(),
                        "com.mitun.sonora.tools.ShareActivity").putExtra("path", folder.getAbsolutePath()));
                ui(captures, () -> {
                    call(captures.activity, "stopServer");
                    Method build = captures.activity.getClass().getDeclaredMethod("build", int.class);
                    build.setAccessible(true);
                    captures.activity.setContentView((View) build.invoke(captures.activity, -1));
                });
                captures.capture(theme + "-share-start-failure-fixture");
            } finally {
                ui(captures, () -> captures.activity.finish());
                captures.settle();
                sample.delete();
                folder.delete();
            }
        } finally {
            if (panel[0] != null) ui(captures, () -> call(panel[0], "stop"));
            if (captures.activity != null) ui(captures, () -> captures.activity.finish());
        }
    }
}
