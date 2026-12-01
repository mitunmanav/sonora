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
    final Instrumentation test;
    private final File output;
    Activity activity;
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
        SharedPreferences filesPrefs = test.getTargetContext().getSharedPreferences("files", 0);
        // Snapshot every preference this harness can touch, including the saver
        // clock mode, the wizard's welcome flag and Files settings, so the
        // owner's settings and the presence of each key are restored exactly.
        java.util.Map<String, Object> savedPrefs = new java.util.HashMap<>(prefs.getAll());
        java.util.Map<String, Object> savedFilesPrefs = new java.util.HashMap<>(filesPrefs.getAll());
        ScreenCaptures captures = new ScreenCaptures(test);
        int status = 0;
        try {
            if (!java.util.Arrays.asList("audit", "tools", "home", "files", "wallpaper", "cache", "transition", "export", "cleanup",
                    "settings-ext", "home-ext", "files-ext", "unbundled", "fixtures", "aerials-ext").contains(action)) {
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
            } else if ("settings-ext".equals(action)) {
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 0).commit();
                    captures.settingsExtended(appearance ? "light" : "dark");
                }
            } else if ("aerials-ext".equals(action)) {
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 1).commit();
                    captures.aerialsExtended(appearance ? "light" : "dark");
                }
            } else if ("home-ext".equals(action)) {
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 1).commit();
                    captures.homeExtended(appearance ? "light" : "dark");
                }
            } else if ("files-ext".equals(action)) {
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 1).commit();
                    captures.filesExtended(appearance ? "light" : "dark", appearance);
                }
            } else if ("unbundled".equals(action)) {
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 1).commit();
                    captures.unbundledFiles(appearance ? "light" : "dark", appearance);
                }
            } else if ("fixtures".equals(action)) {
                captures.requireDebuggable();
                for (boolean appearance : new boolean[]{false, true}) {
                    prefs.edit().putBoolean("light", appearance).putInt("mode", 1).commit();
                    captures.debugFixtures(appearance ? "light" : "dark");
                }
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
            restorePreferences(prefs, savedPrefs);
            restorePreferences(filesPrefs, savedFilesPrefs);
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

    /** Default-mode settings, every index focus, scrolled rows and safe dialogs. */
    private void settingsExtended(String theme) throws Exception {
        open("settings", null);
        String[] categories = {"Quick settings", "Home Screen", "Clock", "Screen Saver",
                "Apps", "Tools", "System", "Mode"};
        for (String category : categories) {
            focusCategory(category);
            settle();
            capture(theme + "-index-" + slug(category));
        }
        for (String page : new String[]{"Home Screen", "Clock", "Screen Saver", "Apps", "Tools", "System"}) {
            open("settings", page);
            String label = theme + "-default-" + slug(page);
            capture(label);
            scrollBottom(label + "-bottom");
            back();
        }
        open("settings", "Apps");
        click("Hidden apps"); capture(theme + "-picker-hidden-apps"); back();
        // Reset order is immediate: capture the row without executing it.
        SharedPreferences prefs = test.getTargetContext().getSharedPreferences("sonora", 0);
        prefs.edit().putInt("mode", 1).commit();
        open("settings", "Apps"); focusCategory("Reset app order"); settle();
        capture(theme + "-apps-reset-order-row");
        prefs.edit().putInt("mode", 0).commit();
        prefs.edit().putBoolean("files", false).commit();
        open("settings", "Tools"); click("Files");
        capture(theme + "-files-off-gate"); back();
        open("settings", "System"); click("About Sonora");
        scrollBottom(theme + "-about-credits");
        back();
        prefs.edit().putBoolean("files", true).commit();
    }

    private void aerialsExtended(String theme) throws Exception {
        open("settings", "Screen Saver");
        click("Aerials");
        for (String region : new String[]{"Africa", "Asia", "Europe"}) {
            click(region);
            capture(theme + "-aerials-" + slug(region));
        }
        click("All");
        if (find("Hide All") != null) click("Hide All");
        await("Show All");
        capture(theme + "-aerials-all-hidden");
        click("Show All");
        await("Hide All");
        capture(theme + "-aerials-all-shown");
    }

    private void home(String theme) throws Exception {
        // TV tiles reject touch focus; captures use D-pad mode.
        test.setInTouchMode(false);
        launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.HomeActivity"));
        Thread.sleep(1000); capture(theme + "-home");
        awaitHomeTileFocus();
        DeviceChecks.onMain(test, () -> {
            View decor = activity.getWindow().getDecorView();
            View focused = activity.getCurrentFocus();
            report.append("HOMEFOCUS touchMode=").append(decor.isInTouchMode())
                    .append(" focus=").append(focused == null ? "none"
                    : focused.getClass().getSimpleName()).append("\n");
            if (focused == null || !focused.performLongClick()) {
                throw new AssertionError("No app options on focused app tile");
            }
        });
        settle(); capture(theme + "-app-options"); back();
        key(KeyEvent.KEYCODE_DPAD_DOWN); key(KeyEvent.KEYCODE_DPAD_DOWN);
        capture(theme + "-home-grid");
        for (int i = 0; i < 15; i++) key(KeyEvent.KEYCODE_DPAD_UP);
        capture(theme + "-control-center");
        // The clock overlay is platform-drawn; no app-private state is read.
        // run() restores this and every other preference it changes.
        test.getTargetContext().getSharedPreferences("sonora", 0)
                .edit().putInt("ss_clock", 0).commit();
        click("Screen Saver"); capture(theme + "-screensaver");
        key(KeyEvent.KEYCODE_DPAD_CENTER);
        assertSaverClock();
        capture(theme + "-saver-clock");
        // A key that maps to WAKE in SaverKeys, so the saver leaves the screen.
        key(KeyEvent.KEYCODE_DPAD_UP);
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

    /** Additional optimized Home states: focus, user menu, arrange, search, saver modes. */
    private void homeExtended(String theme) throws Exception {
        test.setInTouchMode(false);
        launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.HomeActivity"));
        settle();
        awaitHomeTileFocus();
        DeviceChecks.onMain(test, () -> {
            View search = find(activity.getWindow().getDecorView(), "Search");
            if (search == null || !search.requestFocus()) throw new AssertionError("No Home search focus");
        });
        settle(); capture(theme + "-home-search-focus");

        java.util.List<View> tiles = new java.util.ArrayList<>();
        DeviceChecks.onMain(test, () -> collectAppTiles(activity.getWindow().getDecorView(), tiles));
        boolean userMenu = false;
        for (int i = 0; i < tiles.size() && !userMenu; i++) {
            final int index = i;
            DeviceChecks.onMain(test, () -> {
                if (!tiles.get(index).isShown() || !tiles.get(index).performLongClick()) {
                    throw new AssertionError("Cannot open a tile menu");
                }
            });
            settle();
            if (find("Uninstall") != null) {
                capture(theme + "-app-options-user");
                click("Move"); settle(); capture(theme + "-home-arrange"); back();
                userMenu = true;
            } else {
                back();
            }
        }
        if (!userMenu) throw new AssertionError("No installed user-app menu available");

        for (int i = 0; i < 15; i++) key(KeyEvent.KEYCODE_DPAD_UP);
        click("Search"); settle(); capture(theme + "-search-keyboard-alpha");
        for (int i = 0; i < 30; i++) key(KeyEvent.KEYCODE_DPAD_LEFT);
        key(KeyEvent.KEYCODE_DPAD_CENTER); settle(); capture(theme + "-search-keyboard-digits");
        String[] prefix = {""};
        DeviceChecks.onMain(test, () -> {
            java.util.List<View> views = new java.util.ArrayList<>();
            collectViews(activity.getWindow().getDecorView(), views);
            for (View view : views) {
                if (appTile(view)) {
                    String label = String.valueOf(view.getContentDescription());
                    prefix[0] = label.substring(0, Math.min(2, label.length()));
                    break;
                }
            }
        });
        if (prefix[0].isEmpty()) throw new AssertionError("No tile label for search prefix");
        typeLetters(prefix[0]); settle(); capture(theme + "-search-results-live"); back();

        SharedPreferences prefs = test.getTargetContext().getSharedPreferences("sonora", 0);
        for (int mode : new int[]{1, 2}) {
            prefs.edit().putInt("ss_clock", mode).commit();
            for (int i = 0; i < 15; i++) key(KeyEvent.KEYCODE_DPAD_UP);
            click("Screen Saver"); settle();
            String kind = mode == 1 ? "always" : "never";
            capture(theme + "-saver-" + kind);
            assertSaverClock();
            key(KeyEvent.KEYCODE_DPAD_RIGHT); settle(); capture(theme + "-saver-scene-" + kind);
            key(KeyEvent.KEYCODE_DPAD_UP); settle(); capture(theme + "-saver-return-" + kind);
        }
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

    /** Bundled Files route with real Share extras and synthetic nested fixtures. */
    private void filesExtended(String theme, boolean light) throws Exception {
        File folder = new File(test.getTargetContext().getCacheDir(), "screen-extension-fixtures");
        File nested = new File(folder, "Nested");
        File text = new File(folder, "Read me.txt");
        File inner = new File(nested, "Inside.txt");
        File picture = new File(folder, "Sample.png");
        File broken = new File(folder, "Broken.jpg");
        File hidden = new File(folder, ".Hidden.txt");
        test.getTargetContext().getSharedPreferences("files", 0).edit()
                .putBoolean("hidden", false).putBoolean("grid", true).putInt("sort", 0).commit();
        try {
            if (!folder.isDirectory() && !folder.mkdirs()) throw new AssertionError("No fixture folder");
            if (!nested.isDirectory() && !nested.mkdir()) throw new AssertionError("No nested fixture");
            try (FileOutputStream stream = new FileOutputStream(text)) {
                stream.write("Sonora screen extension\n".getBytes(StandardCharsets.UTF_8));
            }
            try (FileOutputStream stream = new FileOutputStream(inner)) {
                stream.write("Nested fixture\n".getBytes(StandardCharsets.UTF_8));
            }
            Bitmap sample = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
            sample.eraseColor(0xFF78AACF);
            try (FileOutputStream stream = new FileOutputStream(picture)) {
                sample.compress(Bitmap.CompressFormat.PNG, 100, stream);
            } finally { sample.recycle(); }
            try (FileOutputStream stream = new FileOutputStream(broken)) { stream.write(1); }
            try (FileOutputStream stream = new FileOutputStream(hidden)) { stream.write(1); }
            launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.files.FilesActivity")
                    .putExtra("own_folder", folder.getAbsolutePath())
                    .putExtra("own_label", "Audit files extended")
                    .putExtra("light", light)
                    .putExtra("share_class", "com.mitun.sonora.tools.ShareActivity")
                    .putExtra("share_label", "Share over the Network")
                    .putExtra("share_path", "path")
                    .putExtra("share_name", "name"));
            capture(theme + "-files-bundled-route");
            focusCategory("Audit files extended");
            settle(); capture(theme + "-files-sidebar-focus");
            click("Sort"); click("Show Hidden Files"); await(".Hidden.txt");
            capture(theme + "-files-hidden-on");
            click("Sort"); capture(theme + "-files-sort-hidden-enabled"); click("Hide Hidden Files");
            for (int i = 0; i < 30 && find(".Hidden.txt") != null; i++) Thread.sleep(100);
            if (find(".Hidden.txt") != null) throw new AssertionError("Hidden item still visible");
            capture(theme + "-files-hidden-off");
            clickItem("Nested", false); capture(theme + "-files-nested");
            clickItem("Inside.txt", false); capture(theme + "-files-nested-text");
            back(); click("Back"); settle(); capture(theme + "-files-up");
            clickItem("Nested", true); capture(theme + "-files-folder-menu");
            click("Get Info"); capture(theme + "-files-folder-info"); click("OK");
            clickItem("Read me.txt", true); capture(theme + "-files-item-share");
            click("Share over the Network"); settle(); capture(theme + "-files-share-route"); back();
            click("New folder"); setField("../bad"); click("Create");
            capture(theme + "-files-invalid-name"); click("OK");
            click("New folder"); setField("Read me.txt"); click("Create");
            capture(theme + "-files-duplicate-name"); click("OK");
            clickItem("Read me.txt", true); click("Move"); capture(theme + "-files-move-clipboard");
            click("Move Here: Read me.txt"); settle(); capture(theme + "-files-paste-menu");
            click("Forget It");
            clickItem("Broken.jpg", false); capture(theme + "-files-broken-preview"); back();
        } finally {
            if (activity != null) { DeviceChecks.onMain(test, activity::finish); settle(); }
            inner.delete(); text.delete(); picture.delete(); broken.delete(); hidden.delete(); nested.delete(); folder.delete();
        }
    }

    /** FilesActivity without bundled extras exposes its own appearance control. */
    private void unbundledFiles(String theme, boolean light) throws Exception {
        test.getTargetContext().getSharedPreferences("files", 0).edit().putBoolean("light", light).commit();
        File folder = new File(test.getTargetContext().getCacheDir(), "screen-unbundled-fixtures");
        if (!folder.isDirectory() && !folder.mkdirs()) throw new AssertionError("No unbundled fixture");
        File text = new File(folder, "Unbundled.txt");
        try (FileOutputStream stream = new FileOutputStream(text)) {
            stream.write("Unbundled Files UI\n".getBytes(StandardCharsets.UTF_8));
        }
        try {
            launch(new Intent().setClassName(test.getTargetContext(), "com.mitun.files.FilesActivity")
                    .putExtra("own_folder", folder.getAbsolutePath())
                    .putExtra("own_label", "Unbundled files"));
            capture(theme + "-files-unbundled");
            focusCategory("Appearance");
            capture(theme + "-files-unbundled-appearance-control");
        } finally {
            if (activity != null) { DeviceChecks.onMain(test, activity::finish); settle(); }
            text.delete(); folder.delete();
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

    /** Restores changed keys and removes keys added during a capture group. */
    private static void restorePreferences(SharedPreferences prefs, java.util.Map<String, Object> saved) {
        SharedPreferences.Editor editor = prefs.edit();
        java.util.Map<String, ?> now = prefs.getAll();
        for (String key : saved.keySet()) {
            if (!now.containsKey(key) || !java.util.Objects.equals(saved.get(key), now.get(key))) {
                putPreference(editor, key, saved.get(key));
            }
        }
        for (String key : now.keySet()) {
            if (!saved.containsKey(key)) editor.remove(key);
        }
        editor.commit();
    }

    /** Restores one saved preference with its original type and presence. */
    private static void putPreference(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof Long) {
            editor.putLong(key, (Long) value);
        } else if (value instanceof Float) {
            editor.putFloat(key, (Float) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        } else if (value instanceof java.util.Set) {
            java.util.Set<String> strings = new java.util.HashSet<>();
            for (Object item : (java.util.Set<?>) value) strings.add(String.valueOf(item));
            editor.putStringSet(key, strings);
        } else {
            editor.remove(key);
        }
    }

    private void open(String screen, String page) throws Exception {
        Intent intent = new Intent().setClassName(test.getTargetContext(), "com.mitun.sonora.tools.ToolActivity")
                .putExtra("screen", screen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (page != null) intent.putExtra("page", page);
        launch(intent);
    }

    void launch(Intent intent) throws Exception {
        if (activity != null) { DeviceChecks.onMain(test, activity::finish); settle(); }
        activity = test.startActivitySync(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        settle();
    }

    void settle() throws Exception { test.waitForIdleSync(); Thread.sleep(700); }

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

    /** Representative Home tile from platform views; no app name is baked in. */
    private static boolean appTile(View view) {
        if (view == null || !view.isShown() || !view.isFocusable() || !view.isLongClickable()) {
            return false;
        }
        String description = String.valueOf(view.getContentDescription());
        return !description.isEmpty() && !"Settings".equals(description)
                && !"Search".equals(description);
    }

    private static View firstAppTile(View view) {
        if (appTile(view)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = firstAppTile(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    /** Bounded selection of a real, non-Settings Home tile for D-pad capture. */
    private void awaitHomeTileFocus() throws Exception {
        boolean[] ready = {false};
        for (int attempt = 0; attempt < 30 && !ready[0]; attempt++) {
            DeviceChecks.onMain(test, () -> {
                if (activity == null) return;
                if (appTile(activity.getCurrentFocus())) {
                    ready[0] = true;
                    return;
                }
                View tile = firstAppTile(activity.getWindow().getDecorView());
                if (tile != null) tile.requestFocus();
            });
            if (!ready[0]) Thread.sleep(100);
        }
        if (!ready[0]) throw new AssertionError("No focused app tile after bounded wait");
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

    void back() throws Exception {
        test.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK); settle();
    }

    private void requireDebuggable() {
        if ((test.getTargetContext().getApplicationInfo().flags
                & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0) {
            throw new AssertionError("Fixture group needs a debuggable target");
        }
    }

    private static android.widget.ScrollView scrollView(View view) {
        if (view == null || !view.isShown()) return null;
        if (view instanceof android.widget.ScrollView) return (android.widget.ScrollView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                android.widget.ScrollView found = scrollView(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void scrollBottom(String name) throws Exception {
        final int[] before = {0}, after = {0};
        DeviceChecks.onMain(test, () -> {
            android.widget.ScrollView view = scrollView(activity.getWindow().getDecorView());
            if (view == null || !view.isShown()) throw new AssertionError("No visible scroll view for " + name);
            before[0] = view.getScrollY();
            view.fullScroll(View.FOCUS_DOWN);
        });
        settle();
        DeviceChecks.onMain(test, () -> {
            android.widget.ScrollView view = scrollView(activity.getWindow().getDecorView());
            if (view != null) after[0] = view.getScrollY();
        });
        if (after[0] <= before[0]) {
            report.append("NO_SCROLL ").append(name).append("\n");
            return;
        }
        capture(name);
    }

    private static void collectAppTiles(View view, java.util.List<View> tiles) {
        if (appTile(view)) { tiles.add(view); return; }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collectAppTiles(group.getChildAt(i), tiles);
        }
    }

    private void setField(String value) throws Exception {
        DeviceChecks.onMain(test, () -> {
            android.widget.EditText field = null;
            java.util.List<View> views = new java.util.ArrayList<>();
            collectViews(activity.getWindow().getDecorView(), views);
            for (View view : views) if (view instanceof android.widget.EditText && view.isShown()) {
                field = (android.widget.EditText) view; break;
            }
            if (field == null) throw new AssertionError("No visible text field");
            field.setText(value);
        });
        settle();
    }

    private static void collectViews(View view, java.util.List<View> views) {
        if (view == null || !view.isShown()) return;
        views.add(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collectViews(group.getChildAt(i), views);
        }
    }

    /** Bounded platform-view focus for a named Settings index category. */
    private void focusCategory(String title) throws Exception {
        boolean[] done = {false};
        for (int attempt = 0; attempt < 30 && !done[0]; attempt++) {
            DeviceChecks.onMain(test, () -> {
                java.util.List<View> views = new java.util.ArrayList<>();
                collectViews(activity.getWindow().getDecorView(), views);
                for (View view : views) {
                    if (!view.isShown()) continue;
                    boolean matches = title.equals(String.valueOf(view.getContentDescription()))
                            || view instanceof TextView && title.equals(((TextView) view).getText().toString());
                    if (!matches) continue;
                    View row = view;
                    while (row != null && !row.isFocusable()) {
                        row = row.getParent() instanceof View ? (View) row.getParent() : null;
                    }
                    if (row != null && row.requestFocus()) { done[0] = true; return; }
                }
            });
            if (!done[0]) Thread.sleep(100);
        }
        if (!done[0]) throw new AssertionError("No index row for " + title);
    }

    void typeLetters(String text) throws Exception {
        for (int i = 0; i < text.length(); i++) {
            char c = Character.toLowerCase(text.charAt(i));
            if (c < 'a' || c > 'z') continue;
            int code = KeyEvent.KEYCODE_A + (c - 'a');
            key(code);
        }
    }

    /** Platform-view proof that the saver, not a woken Home grid, owns focus. */
    private void assertSaverClock() throws Exception {
        DeviceChecks.onMain(test, () -> {
            View focused = activity == null ? null : activity.getCurrentFocus();
            if (focused == null) throw new AssertionError("No focused saver view");
            String description = String.valueOf(focused.getContentDescription());
            if (!"Screen Saver".equals(description)) {
                throw new AssertionError("Focus is not the saver: " + description);
            }
            android.graphics.Rect bounds = new android.graphics.Rect();
            if (!focused.isShown() || !focused.getGlobalVisibleRect(bounds)) {
                throw new AssertionError("Saver view not visible");
            }
            View decor = activity.getWindow().getDecorView();
            if (bounds.width() < decor.getWidth() * 0.9f
                    || bounds.height() < decor.getHeight() * 0.9f) {
                throw new AssertionError("Saver view is not full screen");
            }
        });
    }

    private void debugFixtures(String theme) throws Exception {
        DebugScreenCaptures.run(this, theme);
    }

    /** Host alive and attached; focus may belong to one of its own dialog windows. */
    private boolean windowReady() throws Exception {
        boolean[] ready = {false};
        DeviceChecks.onMain(test, () -> {
            if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
            android.view.Window window = activity.getWindow();
            if (window == null) return;
            View decor = window.getDecorView();
            if (decor == null || !decor.isAttachedToWindow() || !decor.isShown()) return;
            if (decor.hasWindowFocus()) {
                ready[0] = true;
                return;
            }
            // Inputs AlertDialogs are second windows of this activity. The host
            // decor loses focus while the dialog owns it. Confirm the active
            // platform window still belongs to the target package.
            android.view.accessibility.AccessibilityNodeInfo active =
                    test.getUiAutomation().getRootInActiveWindow();
            if (active == null) return;
            try {
                ready[0] = test.getTargetContext().getPackageName().equals(
                        String.valueOf(active.getPackageName())) && active.isVisibleToUser();
            } finally {
                active.recycle();
            }
        });
        return ready[0];
    }

    void capture(String name) throws Exception {
        Bundle progress = new Bundle(); progress.putString("stream", "Capturing " + name + "\n");
        test.sendStatus(1, progress);
        settle();
        Bitmap bitmap = null;
        String category = null;
        int attempts = 0;
        try {
            for (int attempt = 1; attempt <= 5 && bitmap == null; attempt++) {
                attempts = attempt;
                if (!windowReady()) {
                    category = "WINDOW_NOT_READY";
                    if (attempt < 5) {
                        report.append("RETRY WINDOW_NOT_READY ").append(name)
                                .append(" attempt ").append(attempt).append("\n");
                        settle();
                    }
                    continue;
                }
                bitmap = test.getUiAutomation().takeScreenshot();
                if (bitmap == null) {
                    // A null on the final attempt is still a screenshot failure.
                    category = "SCREENSHOT_NULL";
                    if (attempt < 5) {
                        report.append("RETRY SCREENSHOT_NULL ").append(name)
                                .append(" attempt ").append(attempt).append("\n");
                        settle();
                    }
                }
            }
            if (bitmap == null) {
                throw new AssertionError(category + ": " + name + " after " + attempts + " attempts");
            }
            DeviceChecks.onMain(test, () -> checkHelp(activity.getWindow().getDecorView(), name));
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
            }
            export(new File(output, name + ".png"));
            count++;
            report.append(name).append("\n");
            try (FileOutputStream stream = new FileOutputStream(new File(output, "inventory.txt"))) {
                stream.write(report.toString().getBytes(StandardCharsets.UTF_8));
            }
        } finally {
            if (bitmap != null) bitmap.recycle();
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
