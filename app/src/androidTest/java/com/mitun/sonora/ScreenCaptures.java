package com.mitun.sonora;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.provider.MediaStore;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Opt-in visual inventory. Uses platform views/intents so the same APK checks perf builds. */
public final class ScreenCaptures {
    private final Instrumentation test;
    private final File output;
    private Activity activity;
    private final StringBuilder report = new StringBuilder();
    private int count;
    private int clipped;
    private int badFocus;

    private ScreenCaptures(Instrumentation test) {
        this.test = test;
        output = new File(test.getTargetContext().getExternalFilesDir(null), "screen-captures");
        if (!output.isDirectory() && !output.mkdirs()) throw new AssertionError("Cannot create capture folder");
    }

    public static void run(Instrumentation test, String action) {
        Bundle result = new Bundle();
        SharedPreferences prefs = test.getTargetContext().getSharedPreferences("sonora", 0);
        boolean hadLight = prefs.contains("light"), hadMode = prefs.contains("mode");
        boolean hadReduced = prefs.contains("reduce_motion");
        boolean reduced = prefs.getBoolean("reduce_motion", false);
        boolean light = prefs.getBoolean("light", false);
        int mode = prefs.getInt("mode", 0);
        ScreenCaptures captures = new ScreenCaptures(test);
        int status = 0;
        try {
            if (!java.util.Arrays.asList("audit", "tools", "home", "files", "wallpaper", "cache", "transition", "export", "cleanup").contains(action)) {
                throw new AssertionError("Unknown capture group: " + action);
            }
            if ("cleanup".equals(action)) {
                if (android.os.Build.VERSION.SDK_INT < 29) throw new AssertionError("Remove legacy exports manually");
                int removed = test.getTargetContext().getContentResolver().delete(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        "relative_path = ? AND owner_package_name = ?",
                        new String[]{"Pictures/SonoraScreens/", test.getTargetContext().getPackageName()});
                captures.report.append("Removed ").append(removed).append(" generated image exports\n");
            } else if ("transition".equals(action)) {
                for (boolean appearance : new boolean[]{false, true}) {
                    for (boolean still : new boolean[]{false, true}) {
                        prefs.edit().putBoolean("light", appearance).putBoolean("reduce_motion", still).commit();
                        captures.transition((appearance ? "light" : "dark") + (still ? "-reduced" : "-motion"));
                    }
                }
            } else if ("cache".equals(action)) {
                captures.wallpaperCache();
            } else if ("export".equals(action)) {
                File[] files = captures.output.listFiles((folder, name) -> name.endsWith(".png"));
                if (files != null) for (File file : files) captures.export(file);
            } else {
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 1).commit();
                    String theme = appearance ? "light" : "dark";
                    if ("audit".equals(action) || "tools".equals(action)) captures.tools(theme);
                    if ("audit".equals(action) || "files".equals(action)) captures.files(theme, appearance);
                    if ("audit".equals(action) || "home".equals(action)) captures.home(theme);
                    if ("audit".equals(action) || "wallpaper".equals(action)) captures.wallpaper(theme);
                }
            }
            result.putString("stream", "\nCaptured " + captures.count + " screens; clipped help: "
                    + captures.clipped + "; incorrect focus: " + captures.badFocus
                    + ". " + captures.output + "\n" + captures.report);
            status = captures.clipped == 0 && captures.badFocus == 0 ? -1 : 0;
        } catch (Throwable failure) {
            result.putString("stream", "\nFAIL: " + failure + "\n" + captures.report);
        } finally {
            SharedPreferences.Editor restore = prefs.edit();
            if (hadLight) restore.putBoolean("light", light); else restore.remove("light");
            if (hadMode) restore.putInt("mode", mode); else restore.remove("mode");
            if (hadReduced) restore.putBoolean("reduce_motion", reduced); else restore.remove("reduce_motion");
            restore.commit();
            if (captures.activity != null) DeviceChecks.onMain(test, captures.activity::finish);
        }
        test.finish(status, result);
    }

    private void tools(String theme) throws Exception {
        open("settings", null);
        capture(theme + "-settings");
        for (String page : new String[]{"Home Screen", "Clock", "Screen Saver", "Apps", "Tools", "System"}) {
            open("settings", page);
            capture(theme + "-" + slug(page));
        }
        open("quick", null); capture(theme + "-quick");
        open("sound", null); capture(theme + "-sound");
        open("inputs", null);
        await("TV address");
        capture(theme + "-inputs");
        click("TV address"); capture(theme + "-input-address"); back();
        // Read only: open a switch confirmation, then cancel it with BACK.
        if (find("HDMI 1") != null) {
            click("HDMI 1"); capture(theme + "-input-confirm"); back();
        }
        open("settings", "Tools"); click("Device"); capture(theme + "-device");
        for (String child : new String[]{"Running processes", "Battery", "Network", "Sonora's log", "Self check"}) {
            click(child); capture(theme + "-" + slug(child)); back();
        }
        open("settings", "Tools"); click("Setup guide"); capture(theme + "-setup-guide");
        open("settings", "Apps"); click("Favourites");
        Thread.sleep(700); capture(theme + "-favourites");
        open("settings", "Apps"); click("Debloat");
        Thread.sleep(700); capture(theme + "-debloat");
        open("apps", null); Thread.sleep(1200); capture(theme + "-app-manager");
        DeviceChecks.onMain(test, () -> {
            android.widget.ListView list = list(activity.getWindow().getDecorView());
            if (list == null || list.getChildCount() == 0) throw new AssertionError("App list empty");
            list.performItemClick(list.getChildAt(0), list.getFirstVisiblePosition(), 0);
        });
        settle(); capture(theme + "-app-detail"); back();
        for (String filter : new String[]{"User", "System", "Disabled"}) {
            click(filter); Thread.sleep(300); capture(theme + "-apps-" + slug(filter));
        }
        open("settings", "System"); click("About Sonora"); capture(theme + "-about");
        open("settings", "System"); click("Reset all settings"); capture(theme + "-reset-confirm"); back();
        open("settings", "Home Screen");
        for (String picker : new String[]{"Appearance", "Wallpaper", "App names", "Apps per row", "Performance"}) {
            click(picker); capture(theme + "-picker-" + slug(picker)); back();
        }
        open("settings", "Screen Saver");
        for (String picker : new String[]{"Photo source", "Start after", "Each scene", "Clock"}) {
            click(picker); capture(theme + "-picker-" + slug(picker)); back();
        }
        click("Aerials"); capture(theme + "-aerials");
        open("wizard", null);
        for (int step = 0; step < 7; step++) {
            capture(theme + "-setup-" + (step + 1));
            if (step == 0) { click("Mode"); capture(theme + "-picker-mode"); back(); }
            if (step < 6) click(step == 0 ? "Start setup" : "Next");
        }
        SharedPreferences prefs = test.getTargetContext().getSharedPreferences("sonora", 0);
        prefs.edit().putInt("mode", 0).commit();
        open("settings", "Clock"); capture(theme + "-default-clock");
        click("Clock"); capture(theme + "-picker-default-clock"); back();
        open("wizard", null);
        for (int step = 0; step < 6; step++) {
            capture(theme + "-default-setup-" + (step + 1));
            if (step < 5) click(step == 0 ? "Start setup" : "Next");
        }
        prefs.edit().putInt("mode", 1).commit();
    }

    private void home(String theme) throws Exception {
        launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.HomeActivity"));
        Thread.sleep(1000); capture(theme + "-home");
        DeviceChecks.onMain(test, () -> {
            View tile = activity.getCurrentFocus();
            if (tile == null || !tile.performLongClick()) throw new AssertionError("No app options on focused tile");
        });
        settle(); capture(theme + "-app-options"); back();
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN);
        capture(theme + "-home-grid");
        for (int i = 0; i < 15; i++) key(KeyEvent.KEYCODE_DPAD_UP);
        capture(theme + "-control-center");
        click("Screen Saver"); capture(theme + "-screensaver");
        key(KeyEvent.KEYCODE_DPAD_UP); capture(theme + "-saver-info");
        back();
        for (int i = 0; i < 15; i++) key(KeyEvent.KEYCODE_DPAD_UP);
        click("Search"); capture(theme + "-search");
        // An impossible local query covers the empty-results state without launching an app.
        for (int i = 0; i < 12; i++) key(KeyEvent.KEYCODE_Z);
        capture(theme + "-search-empty"); back();
        homeIntent(); Thread.sleep(230); homeIntent();
        settle(); capture(theme + "-app-switcher"); back();
    }

    private void wallpaper(String theme) throws Exception {
        SharedPreferences prefs = test.getTargetContext().getSharedPreferences("sonora", 0);
        Object before = prefs.getAll().get("wallpaper");
        Object uri = prefs.getAll().get("wallpaper_uri");
        open("settings", "Home Screen");
        click("Wallpaper");
        for (String scene : new String[]{"Ngorongoro, Tanzania", "Vigo di Fassa, Italy",
                "Zhuravlyne Lake, Ukraine", "Punjab, India", "Dülmen, Germany"}) {
            await(scene);
            DeviceChecks.onMain(test, () -> {
                View row = find(activity.getWindow().getDecorView(), scene);
                while (row != null && !row.isFocusable()) {
                    row = row.getParent() instanceof View ? (View) row.getParent() : null;
                }
                if (row == null || !row.requestFocus()) throw new AssertionError("No wallpaper row");
            });
            await("Preview: " + scene);
            capture(theme + "-wallpaper-" + slug(scene));
        }
        back();
        if (!java.util.Objects.equals(before, prefs.getAll().get("wallpaper"))
                || !java.util.Objects.equals(uri, prefs.getAll().get("wallpaper_uri"))) {
            throw new AssertionError("Preview changed the saved wallpaper");
        }
    }

    private void wallpaperCache() throws Exception {
        SharedPreferences prefs = test.getTargetContext().getSharedPreferences("sonora", 0);
        if (prefs.getInt("wallpaper", 0) < 0) throw new AssertionError("Cache check requires a bundled scene");
        File cache = new File(test.getTargetContext().getCacheDir(), "wallpaper-preview");
        // Only a disposable app cache is damaged; the selected photo and preferences stay intact.
        try (FileOutputStream stream = new FileOutputStream(cache)) { stream.write(1); }
        launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.HomeActivity"));
        for (int attempt = 0; attempt < 100; attempt++) {
            try (java.io.DataInputStream stream = new java.io.DataInputStream(new java.io.FileInputStream(cache))) {
                String key = stream.readUTF();
                Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(stream);
                if (bitmap != null) {
                    try {
                        int index = Math.max(0, Math.min(4, prefs.getInt("wallpaper", 0)));
                        if (!key.equals("s:" + index) || bitmap.getWidth() != 96 || bitmap.getHeight() != 54) {
                            throw new AssertionError("Invalid regenerated wallpaper cache");
                        }
                        report.append("PASS: corrupt wallpaper cache is replaced by a bounded scene blur\n");
                        return;
                    } finally { bitmap.recycle(); }
                }
            } catch (java.io.IOException ignored) { }
            Thread.sleep(100);
        }
        throw new AssertionError("Wallpaper cache was not regenerated");
    }

    private void transition(String label) throws Exception {
        launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.HomeActivity"));
        Thread.sleep(1500);
        capture(label + "-transition-closed");
        key(KeyEvent.KEYCODE_DPAD_DOWN); settle();
        capture(label + "-transition-open");
        float[] error = {0f};
        DeviceChecks.onMain(test, () -> {
            ViewGroup content = activity.findViewById(android.R.id.content);
            ViewGroup home = (ViewGroup) content.getChildAt(0);
            if (home.getChildCount() < 5) throw new AssertionError("Unexpected Home hierarchy");
            // Home's first two full-screen layers are the sharp Hero and grid backdrop.
            View backdrop = home.getChildAt(1);
            if (backdrop.getVisibility() != View.VISIBLE || backdrop.getAlpha() < .99f) {
                throw new AssertionError("Down did not open the full grid");
            }
            float width = home.getWidth(), height = home.getHeight();
            float[] cloud = {width * .1f, height * .25f, width * .9f, height * .25f};
            backdrop.getMatrix().mapPoints(cloud);
            for (int i = 0; i < 4; i++) {
                float size = i % 2 == 0 ? width : height;
                float position = i % 2 == 0 ? (i == 0 ? .1f : .9f) : .25f;
                // The Hero's specified 1.015 centre crop must survive changing background layers.
                float wanted = size * (.5f + (position - .5f) * 1.015f);
                error[0] = Math.max(error[0], Math.abs(wanted - cloud[i]));
            }
        });
        key(KeyEvent.KEYCODE_DPAD_UP); settle();
        for (int i = 0; i < 3; i++) {
            key(KeyEvent.KEYCODE_DPAD_DOWN); Thread.sleep(50);
            key(KeyEvent.KEYCODE_DPAD_UP); Thread.sleep(50);
        }
        settle(); capture(label + "-transition-returned");
        report.append("Background landmark mapping error: ").append(error[0]).append(" px\n");
        if (error[0] > 1f) throw new AssertionError("Cloud layers move the same landmark by " + error[0] + " px");
        report.append("PASS: row transition keeps wallpaper landmarks aligned\n");
    }

    private void homeIntent() {
        DeviceChecks.onMain(test, () -> test.getTargetContext().startActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        .setClassName(test.getTargetContext(), "com.mitun.sonora.HomeActivity")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
    }

    private void files(String theme, boolean light) throws Exception {
        SharedPreferences settings = test.getTargetContext().getSharedPreferences("files", 0);
        boolean hadGrid = settings.contains("grid");
        boolean grid = settings.getBoolean("grid", true);
        File folder = new File(test.getTargetContext().getCacheDir(), "screen-capture-fixtures");
        if (!folder.isDirectory() && !folder.mkdirs()) throw new AssertionError("No fixture folder");
        File text = new File(folder, "Read me.txt");
        try (FileOutputStream stream = new FileOutputStream(text)) {
            stream.write("Sonora screen audit\nOnly this temporary folder is used.\n".getBytes(StandardCharsets.UTF_8));
        }
        File empty = new File(folder, "Empty folder");
        if (!empty.isDirectory() && !empty.mkdir()) throw new AssertionError("No empty fixture");
        File picture = new File(folder, "Sample.png");
        Bitmap sample = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
        sample.eraseColor(0xFF78AACF);
        try (FileOutputStream stream = new FileOutputStream(picture)) {
            sample.compress(Bitmap.CompressFormat.PNG, 100, stream);
        } finally { sample.recycle(); }
        File broken = new File(folder, "Broken.jpg");
        try (FileOutputStream stream = new FileOutputStream(broken)) { stream.write(1); }
        try {
            launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.files.FilesActivity")
                    .putExtra("own_folder", folder.getAbsolutePath()).putExtra("own_label", "Audit fixtures")
                    .putExtra("light", light));
            capture(theme + "-files");
            click("Sort"); capture(theme + "-files-sort"); back();
            click(grid ? "View as list" : "View as icons"); capture(theme + "-files-other-view");
            click("New folder"); capture(theme + "-files-new-folder"); click("Cancel");
            // Native item menus and previews use only the test's text file.
            clickItem("Read me.txt", true); capture(theme + "-files-actions");
            click("Get Info"); capture(theme + "-files-info"); click("OK");
            clickItem("Read me.txt", true); click("Rename"); capture(theme + "-files-rename"); click("Cancel");
            clickItem("Read me.txt", true); click("Delete"); capture(theme + "-files-delete-confirm"); back();
            clickItem("Read me.txt", false); capture(theme + "-files-text-preview"); back();
            clickItem("Sample.png", false); capture(theme + "-files-image-preview"); back();
            clickItem("Broken.jpg", false); capture(theme + "-files-image-error"); back();
            clickItem("Read me.txt", true); click("Copy"); capture(theme + "-files-clipboard");
            click("Paste: Read me.txt"); capture(theme + "-files-paste-menu"); click("Forget It");
            clickItem("Empty folder", false); capture(theme + "-files-empty");
            launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.tools.ShareActivity")
                    .putExtra("path", folder.getAbsolutePath()));
            capture(theme + "-share");
        } finally {
            if (activity != null) { DeviceChecks.onMain(test, activity::finish); settle(); }
            SharedPreferences.Editor restore = settings.edit();
            if (hadGrid) restore.putBoolean("grid", grid); else restore.remove("grid");
            restore.commit();
            // Explicit files only; never recurse into a device/user directory.
            text.delete(); picture.delete(); broken.delete(); empty.delete(); folder.delete();
        }
    }

    private void clickItem(String name, boolean hold) throws Exception {
        await(name);
        DeviceChecks.onMain(test, () -> {
            View item = find(activity.getWindow().getDecorView(), name);
            while (item != null && !(item.getParent() instanceof android.widget.AdapterView)) {
                item = item.getParent() instanceof View ? (View) item.getParent() : null;
            }
            if (item == null) throw new AssertionError("No file cell for " + name);
            android.widget.AdapterView<?> list = (android.widget.AdapterView<?>) item.getParent();
            int position = list.getPositionForView(item);
            list.requestFocus(); list.setSelection(position);
            if (hold) list.getOnItemLongClickListener().onItemLongClick(list, item, position, position);
            else list.performItemClick(item, position, position);
        });
        settle();
    }

    private static android.widget.ListView list(View view) {
        if (view instanceof android.widget.ListView) return (android.widget.ListView) view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            android.widget.ListView found = list(((ViewGroup) view).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    private void key(int code) {
        DeviceChecks.onMain(test, () -> {
            activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
            activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        });
    }

    private static String slug(String value) {
        return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }

    private void open(String screen, String page) throws Exception {
        Intent intent = new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.tools.ToolActivity")
                .putExtra("screen", screen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (page != null) intent.putExtra("page", page);
        launch(intent);
    }

    private void launch(Intent intent) throws Exception {
        if (activity != null) { DeviceChecks.onMain(test, activity::finish); settle(); }
        activity = test.startActivitySync(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        settle();
    }

    private void settle() throws Exception { test.waitForIdleSync(); Thread.sleep(700); }

    private View find(String text) {
        View[] found = {null};
        DeviceChecks.onMain(test, () -> found[0] = find(activity.getWindow().getDecorView(), text));
        return found[0];
    }

    private static View find(View view, String text) {
        if (!view.isShown()) return null;
        String description = String.valueOf(view.getContentDescription());
        if (text.equals(description) || description.startsWith(text + ", ")) return view;
        if (view instanceof TextView && ((TextView) view).getText().toString().equals(text)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View found = find(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void await(String text) throws Exception {
        for (int i = 0; i < 80; i++) { if (find(text) != null) return; Thread.sleep(100); }
        throw new AssertionError("Missing " + text);
    }

    private void click(String text) throws Exception {
        await(text);
        DeviceChecks.onMain(test, () -> {
            View row = find(activity.getWindow().getDecorView(), text);
            while (row != null && !row.isClickable()) row = row.getParent() instanceof View ? (View) row.getParent() : null;
            if (row == null) throw new AssertionError("No action for " + text);
            row.requestFocus(); row.performClick();
        });
        settle();
    }

    private void back() throws Exception {
        test.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK); settle();
    }

    private void capture(String name) throws Exception {
        Bundle progress = new Bundle(); progress.putString("stream", "Capturing " + name + "\n");
        test.sendStatus(1, progress);
        settle();
        DeviceChecks.onMain(test, () -> checkHelp(activity.getWindow().getDecorView(), name));
        Bitmap bitmap = test.getUiAutomation().takeScreenshot();
        if (bitmap == null) throw new AssertionError("No screenshot for " + name);
        if (name.endsWith("-files") || name.endsWith("-files-delete-confirm")) {
            android.graphics.Rect bounds = new android.graphics.Rect();
            DeviceChecks.onMain(test, () -> {
                View focused = activity.getCurrentFocus();
                if (focused == null || !focused.getGlobalVisibleRect(bounds)) throw new AssertionError("No visible focus");
            });
            int colour = bitmap.getPixel(bounds.right - 16, bounds.centerY());
            if (colour != android.graphics.Color.WHITE) {
                badFocus++;
                report.append("FOCUS: ").append(name).append(" expected white, got ")
                        .append(Integer.toHexString(colour)).append("\n");
            }
        }
        try (FileOutputStream stream = new FileOutputStream(new File(output, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        } finally { bitmap.recycle(); }
        export(new File(output, name + ".png"));
        count++;
        report.append(name).append("\n");
        try (FileOutputStream stream = new FileOutputStream(new File(output, "inventory.txt"))) {
            stream.write(report.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    private void export(File file) throws Exception {
        // Scoped storage hides Android/data from adb on some TVs. Publish audit images
        // through MediaStore so the owner can pull them without a debuggable app.
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, file.getName());
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SonoraScreens");
        }
        android.net.Uri uri = test.getTargetContext().getContentResolver().insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new AssertionError("Cannot export " + file.getName());
        try (java.io.InputStream input = new java.io.FileInputStream(file);
             java.io.OutputStream stream = test.getTargetContext().getContentResolver().openOutputStream(uri)) {
            byte[] buffer = new byte[16384];
            int size;
            while ((size = input.read(buffer)) != -1) stream.write(buffer, 0, size);
        }
    }

    private void checkHelp(View view, String name) {
        if (!view.isShown()) return;
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            int[] point = new int[2]; text.getLocationOnScreen(point);
            View root = activity.getWindow().getDecorView();
            // Split-page help is the prose below the left illustration, outside the list.
            if (point[0] < root.getWidth() / 2 && point[1] > root.getHeight() * .65f
                    && text.getLayout() != null && text.getLineCount() > 1
                    && point[1] + text.getLayout().getHeight() > root.getHeight()) {
                clipped++;
                report.append("CLIPPED: ").append(name).append(": ").append(text.getText()).append("\n");
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) checkHelp(group.getChildAt(i), name);
        }
    }
}
