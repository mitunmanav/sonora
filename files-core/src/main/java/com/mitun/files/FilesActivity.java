package com.mitun.files;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.text.DateFormat;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Files, in the manner of Finder: a sidebar of places, a window of icons or a
 * striped list with columns, a path bar, and a menu on a long press of OK.
 *
 * It is the whole file manager, used by the standalone app and bundled into the
 * launcher. Listing, sorting, copying and thumbnails all run off the main thread,
 * and a folder of ten thousand files only ever has one screenful of views.
 */
public class FilesActivity extends Activity {
    /** Bundled use: a folder of the host's own, shown first, needing no permission. */
    public static final String EXTRA_OWN_FOLDER = "own_folder";
    public static final String EXTRA_OWN_LABEL = "own_label";
    /** Bundled use: follow the host's appearance rather than offer a choice. */
    public static final String EXTRA_LIGHT = "light";
    /** Bundled use: an activity of the host that shares a file, given by class name. */
    public static final String EXTRA_SHARE_CLASS = "share_class";
    public static final String EXTRA_SHARE_LABEL = "share_label";
    public static final String EXTRA_SHARE_PATH = "share_path";
    public static final String EXTRA_SHARE_NAME = "share_name";

    static final int REQUEST_STORAGE = 11;

    /** Serial: folder reads share this executor with file mutations. */
    final ExecutorService lister = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "files-list");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    FilesTheme theme;
    SharedPreferences prefs;
    boolean low;
    boolean bundled;
    final FilesSidebar sidebar = new FilesSidebar(this);
    final FilesWindow window = new FilesWindow(this);
    final FilesBrowser browser = new FilesBrowser(this);
    final FilesMenus menus = new FilesMenus(this);
    final FilesEdits edits = new FilesEdits(this);
    final FilesKeys keys = new FilesKeys(this);
    final FilesItemAdapter adapter = new FilesItemAdapter(this);
    DateFormat dateFormat;

    Thumbnails thumbnails;
    boolean gridMode;
    int sortMode;
    boolean showHidden;
    Sheets.Sheet sheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("files", MODE_PRIVATE);
        bundled = getIntent().hasExtra(EXTRA_LIGHT);
        boolean light = bundled ? getIntent().getBooleanExtra(EXTRA_LIGHT, false)
                : getBoolean("light", false);
        theme = new FilesTheme(light);
        low = FilesTheme.lowMemory(this);
        browser.loader = new FolderLoader(lister, this::runOnUiThread);
        thumbnails = new Thumbnails(this::runOnUiThread, dp(62), low);
        gridMode = getBoolean("grid", true);
        sortMode = getInt("sort", FileLogic.SORT_NAME);
        showHidden = getBoolean("hidden", false);
        dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM);
        immersive();
        window.buildWindow();
        setContentView(window.root);
        sidebar.readPlaces();
        if (savedInstanceState != null) {
            restore(savedInstanceState);
        }
        if (browser.place == null && !sidebar.places.isEmpty()) {
            browser.open(sidebar.places.get(0), sidebar.places.get(0).folder, null);
        }
        if (!sidebar.sideRows.isEmpty()) {
            sidebar.sideRows.get(0).post(() -> keys.focusSidebar());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // singleTask: a second launch reaches the one live screen. The share
        // and own-folder extras are read lazily from the intent, so keeping
        // the newest one is all that is needed.
        setIntent(intent);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        // A rebuild for a new look must not lose where the user was.
        if (browser.place != null) {
            state.putString("place", browser.place.folder.getAbsolutePath());
        }
        if (browser.folder != null) {
            state.putString("folder", browser.folder.getAbsolutePath());
        }
        if (edits.clipboard != null) {
            state.putString("clipboard", edits.clipboard.getAbsolutePath());
            state.putBoolean("move", edits.clipboardMove);
        }
        state.putSerializable("last", browser.selections.snapshot());
    }

    private void restore(Bundle state) {
        Object last = state.getSerializable("last");
        if (last instanceof Map) {
            browser.selections.restore((Map<?, ?>) last);
        }
        String at = state.getString("place");
        if (at != null) {
            for (Places.Place candidate : sidebar.places) {
                if (candidate.folder.getAbsolutePath().equals(at)) {
                    browser.place = candidate;
                }
            }
        }
        String dir = state.getString("folder");
        if (browser.place != null && dir != null) {
            browser.open(browser.place, new File(dir), null);
        }
        String held = state.getString("clipboard");
        if (held != null) {
            edits.setClipboard(new File(held), state.getBoolean("move"));
        }
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    int dp(float value) {
        return FilesTheme.dp(this, value);
    }

    void showSelectedMenu() {
        menus.showSelectedMenu();
    }

    void refocus(View view) {
        menus.refocus(view);
    }

    void load(String select) {
        browser.load(select);
    }

    void openEntry(int position) {
        browser.openEntry(position);
    }

    void backToItems() {
        browser.backToItems();
    }

    int positionOf(FileLogic.Entry entry) {
        return browser.positionOf(entry);
    }

    void focusContent() {
        keys.focusContent();
    }

    void focusToolbar() {
        keys.focusToolbar();
    }

    boolean rtl() {
        return keys.rtl();
    }

    // A value stored under the wrong type reads as the default, not a crash.
    private boolean getBoolean(String key, boolean fallback) {
        try {
            return prefs.getBoolean(key, fallback);
        } catch (ClassCastException e) {
            return fallback;
        }
    }

    private int getInt(String key, int fallback) {
        try {
            return prefs.getInt(key, fallback);
        } catch (ClassCastException e) {
            return fallback;
        }
    }

    void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        if (requestCode == REQUEST_STORAGE && browser.place != null) {
            browser.open(browser.place, browser.folder, null);
            focusContent();
        }
    }

    // --- The window's life --------------------------------------------------

    @Override
    public void onBackPressed() {
        if (menus.quickLook != null) {
            menus.quickLook.close();
        } else if (sheet != null && !sheet.closed()) {
            sheet.cancel();
        } else if (browser.folder != null && browser.place != null
                && !browser.folder.equals(browser.place.folder)) {
            browser.goUp();
            window.itemsView.requestFocus();
        } else {
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        immersive();
        // Permission may have been given, and a drive plugged in or pulled out.
        // An open sheet answers for itself, but it is no reason to skip the
        // refresh: a drive change during a dialog is exactly the case.
        View focused = getCurrentFocus();
        sidebar.readPlaces();
        // A resume over the folder already shown lists nothing again; a place
        // that dropped out of the sidebar, or a folder never listed, does.
        if (menus.quickLook == null && browser.place != null && browser.folder != null
                && !browser.loader.isRequested(browser.folder)
                && (!browser.loader.isListed(browser.folder)
                        || !sidebar.places.contains(browser.place))) {
            browser.open(browser.place, browser.folder, null);
        }
        if ((sheet == null || sheet.closed())
                && (focused == null || !focused.isAttachedToWindow())) {
            keys.focusSidebar();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            immersive();
        }
    }

    @Override
    protected void onStop() {
        menus.stopReading();
        super.onStop();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // Hidden means released; while the grid still shows, the cache is why
        // it can scroll at all.
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            thumbnails.clear();
        }
    }

    @Override
    protected void onDestroy() {
        // A Quick Look open at recreate would leak its decoder thread.
        if (menus.quickLook != null) {
            menus.quickLook.close();
        }
        if (edits.running != null) {
            edits.running.set(true);
        }
        menus.stopReading();
        browser.loader.close();
        thumbnails.close();
        lister.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void dump(String prefix, FileDescriptor fd, PrintWriter writer, String[] args) {
        super.dump(prefix, fd, writer, args);
        writer.println(prefix + "Sonora FilesActivity:");
        writer.println(prefix + "  low=" + low + " bundled=" + bundled
                + " gridMode=" + gridMode + " sortMode=" + sortMode
                + " showHidden=" + showHidden);
        writer.println(prefix + "  places=" + sidebar.places.size()
                + " items=" + adapter.getCount()
                + " hasClipboard=" + (edits.clipboard != null)
                + " sheetOpen=" + (sheet != null && !sheet.closed())
                + " quickLookOpen=" + (menus.quickLook != null));
    }
}
