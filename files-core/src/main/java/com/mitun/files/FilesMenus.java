package com.mitun.files;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/** Item menu, sort, view/appearance toggle, quick look, info, share, open elsewhere. */
final class FilesMenus {
    private final FilesActivity host;
    QuickLook quickLook;
    private AtomicBoolean sizing;
    private Sheets.Sheet readSheet;

    FilesMenus(FilesActivity host) {
        this.host = host;
    }

    void showQuickLook(int position) {
        // Only reachable through a race, but only one may live: a second would
        // bury the first still attached, with its decoder thread.
        if (quickLook != null) {
            quickLook.close();
        }
        host.browser.rememberSelection();
        quickLook = new QuickLook(host, host.theme, host.browser.entries, position, host.low, () -> {
            host.window.root.removeView(quickLook);
            quickLook = null;
            host.backToItems();
        });
        host.window.root.addView(quickLook, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // The sheets' 120 ms entrance, kept off low memory like the thumbnails.
        if (!host.low) {
            quickLook.setAlpha(0f);
            quickLook.animate().alpha(1f).setDuration(120).start();
        }
        quickLook.requestFocus();
    }

    void openElsewhere(FileLogic.Entry entry) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(FilesProvider.uriFor(host, entry.file), FileLogic.mimeOf(entry.name));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            host.sheet = Sheets.alert(host.window.root, host.theme, "No App Can Open This",
                    "Nothing on this TV opens " + FileLogic.kindName(entry.kind)
                            .toLowerCase(Locale.ROOT) + " files like “" + entry.name + "”.",
                    new String[]{"OK"}, 0, -1, host::backToItems, index -> host.backToItems());
        } catch (RuntimeException e) {
            host.toast("Could not open " + entry.name);
        }
    }

    void showSelectedMenu() {
        Object selected = host.window.itemsView.getSelectedItem();
        if (selected instanceof FileLogic.Entry) {
            showItemMenu((FileLogic.Entry) selected);
        } else {
            host.toast("Nothing is selected");
        }
    }

    void showItemMenu(final FileLogic.Entry entry) {
        final String shareClass = host.getIntent().getStringExtra(FilesActivity.EXTRA_SHARE_CLASS);
        List<String> rows = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        rows.add("Open");
        actions.add(() -> host.openEntry(host.positionOf(entry)));
        rows.add("Copy");
        actions.add(() -> host.edits.setClipboard(entry.file, false));
        rows.add("Move");
        actions.add(() -> host.edits.setClipboard(entry.file, true));
        rows.add("Rename");
        actions.add(() -> host.edits.askRename(entry));
        if (!entry.folder && "zip".equals(FileLogic.extensionOf(entry.name))) {
            rows.add("Extract Here");
            actions.add(() -> host.edits.extractZip(entry.file));
        }
        rows.add("Compress to ZIP");
        actions.add(() -> host.edits.compressZip(entry.file));
        if (entry.folder) {
            final List<File> pinned = FileBookmarks.parse(host.prefs.getString("bookmarks", ""));
            final boolean isPinned = FileBookmarks.contains(pinned, entry.file);
            rows.add(isPinned ? "Unpin Folder" : "Pin Folder");
            actions.add(() -> {
                List<File> saved = FileBookmarks.parse(host.prefs.getString("bookmarks", ""));
                List<File> next = FileBookmarks.toggle(saved, entry.file);
                host.prefs.edit().putString("bookmarks", FileBookmarks.serialize(next)).apply();
                host.sidebar.readPlaces();
                host.toast(isPinned ? "Unpinned " + entry.name : "Pinned " + entry.name);
            });
        }
        rows.add("Get Info");
        actions.add(() -> showInfo(entry));
        if (!entry.folder) {
            rows.add("Calculate SHA-256");
            actions.add(() -> showDigest(entry));
        }
        if (shareClass != null) {
            rows.add(host.getIntent().getStringExtra(FilesActivity.EXTRA_SHARE_LABEL));
            actions.add(() -> share(shareClass, entry.file));
        }
        rows.add("Delete");
        actions.add(() -> host.edits.askDelete(entry));
        host.sheet = Sheets.menu(host.window.root, host.theme, entry.name, rows.toArray(new String[0]), -1,
                rows.size() - 1, host::backToItems, index -> {
                    host.backToItems();
                    actions.get(index).run();
                });
    }

    private void share(String shareClass, File file) {
        try {
            host.startActivity(new Intent().setClassName(host, shareClass)
                    .putExtra(host.getIntent().getStringExtra(FilesActivity.EXTRA_SHARE_PATH),
                            file.getAbsolutePath())
                    .putExtra(host.getIntent().getStringExtra(FilesActivity.EXTRA_SHARE_NAME),
                            file.getName()));
        } catch (RuntimeException e) {
            host.toast("Could not share " + file.getName());
        }
    }

    void showSortMenu() {
        String[] rows = {"Name", "Date Modified", "Size", "Kind",
                host.showHidden ? "Hide Hidden Files" : "Show Hidden Files",
                "Search in Folder", "Large Files (50 MiB and up)"};
        final View back = host.getCurrentFocus();
        host.sheet = Sheets.menu(host.window.root, host.theme, "Sort & Tools", rows, host.sortMode, -1,
                () -> refocus(back), index -> {
            if (index < 4) {
                host.sortMode = index;
                host.prefs.edit().putInt("sort", index).apply();
                host.load(null);
                refocus(back);
            } else if (index == 4) {
                host.showHidden = !host.showHidden;
                host.prefs.edit().putBoolean("hidden", host.showHidden).apply();
                host.load(null);
                refocus(back);
            } else if (index == 5) {
                askSearch(back);
            } else {
                showLargeFiles(back);
            }
        });
    }

    private void askSearch(final View back) {
        final File dir = host.browser.folder;
        if (dir == null) {
            return;
        }
        host.sheet = Sheets.input(host.window.root, host.theme, "Search in " + dir.getName(), "",
                "Search", () -> refocus(back), query -> {
            final String q = query == null ? "" : query.trim();
            if (q.isEmpty()) {
                refocus(back);
                return;
            }
            runFind(dir, "Searching “" + q + "”…", back,
                    stop -> FileSearch.search(dir, q, host.showHidden, 50, stop),
                    "No files matched “" + q + "”.");
        });
    }

    private void showLargeFiles(final View back) {
        final File dir = host.browser.folder;
        if (dir == null) {
            return;
        }
        runFind(dir, "Scanning for large files…", back,
                stop -> FileSearch.findLargeFiles(dir, 50L * 1024L * 1024L, host.showHidden, 30, stop),
                "No files of 50 MiB or more found here.");
    }

    private interface Finder {
        List<FileLogic.Entry> run(AtomicBoolean stop);
    }

    void stopReading() {
        if (sizing != null) sizing.set(true);
        sizing = null;
        if (readSheet != null) readSheet.close();
        readSheet = null;
    }

    private AtomicBoolean beginRead() {
        stopReading();
        sizing = new AtomicBoolean();
        return sizing;
    }

    private void runFind(File folder, String title, View back, Finder finder, String emptyMsg) {
        AtomicBoolean stop = beginRead();
        final Sheets.Sheet busy = host.sheet = Sheets.alert(host.window.root, host.theme, title,
                "Scanning folder…", new String[]{"Cancel"}, 0, -1,
                () -> { stop.set(true); refocus(back); },
                i -> { stop.set(true); refocus(back); });
        readSheet = busy;
        Thread t = new Thread(() -> {
            List<FileLogic.Entry> scanned;
            try {
                scanned = finder.run(stop);
            } catch (SecurityException ignored) {
                scanned = null;
            }
            final List<FileLogic.Entry> found = scanned;
            host.runOnUiThread(() -> {
                if (host.isDestroyed() || host.sheet != busy || busy.closed() || stop.get()) return;
                stopReading();
                if (!folder.equals(host.browser.folder)) return;
                if (found == null) {
                    host.toast("Could not scan this folder.");
                    refocus(back);
                    return;
                }
                if (found.isEmpty()) {
                    host.toast(emptyMsg);
                    refocus(back);
                    return;
                }
                String[] labels = new String[found.size()];
                for (int i = 0; i < found.size(); i++) {
                    FileLogic.Entry e = found.get(i);
                    labels[i] = e.name + (e.folder ? " (Folder)" : " · " + FileLogic.formatSize(e.size));
                }
                host.sheet = Sheets.menu(host.window.root, host.theme,
                        found.size() + (found.size() == 1 ? " match" : " matches"),
                        labels, -1, -1, () -> refocus(back), pick -> {
                    FileLogic.Entry chosen = found.get(pick);
                    File targetDir = chosen.folder ? chosen.file : chosen.file.getParentFile();
                    if (targetDir != null) {
                        host.browser.open(host.browser.place, targetDir,
                                chosen.folder ? null : chosen.name);
                    }
                    host.focusContent();
                });
            });
        }, "files-find");
        t.setDaemon(true);
        t.start();
    }

    void refocus(View view) {
        if (view != null) {
            view.requestFocus();
        }
    }

    void toggleView() {
        host.browser.rememberSelection();
        host.gridMode = !host.gridMode;
        host.prefs.edit().putBoolean("grid", host.gridMode).apply();
        // The button offers the other view, so it gets the other mark: the list is
        // the only thing that actually needs rebuilding, and the window stays.
        host.window.viewGlyph.setKind(host.gridMode ? Marks.LIST : Marks.GRID);
        host.window.viewButton.setContentDescription(host.gridMode ? "View as list" : "View as icons");
        boolean hadFocus = host.window.itemsView.hasFocus();
        int position = host.window.itemsView.getSelectedItemPosition();
        host.window.buildItemsView();
        if (position > 0) {
            host.window.itemsView.setSelection(position);
        }
        if (hadFocus) {
            host.window.itemsView.requestFocus();
        }
    }

    void toggleAppearance() {
        host.prefs.edit().putBoolean("light", !host.theme.light).apply();
        host.recreate();
    }

    void showInfo(final FileLogic.Entry entry) {
        final String kind = FileLogic.kindName(entry.kind);
        // A file that will not say when it changed gets a dash, not the epoch.
        final String when = entry.modified <= 0 ? "--"
                : host.dateFormat.format(new Date(entry.modified));
        final String where = entry.file.getParent() == null
                ? entry.file.getPath() : entry.file.getParent();
        final View back = host.getCurrentFocus();
        // Counting a whole tree runs on its own thread so the listings behind it
        // are never held up; answering the sheet stops the count.
        final AtomicBoolean stop = beginRead();
        final Sheets.Sheet info = host.sheet = Sheets.alert(host.window.root, host.theme, entry.name,
                kind + "\n…\nModified " + when + "\n" + where,
                new String[]{"OK"}, 0, -1,
                () -> { stop.set(true); refocus(back); },
                i -> { stop.set(true); refocus(back); });
        readSheet = info;
        Thread counting = new Thread(() -> {
            long size;
            try {
                size = FileOps.sizeOf(Collections.singletonList(entry.file), stop);
            } catch (Throwable failure) {
                size = -1L;
            }
            final long counted = size;
            host.runOnUiThread(() -> {
                if (!host.isDestroyed() && host.sheet == info && !info.closed() && !stop.get()) {
                    readSheet = null;
                    sizing = null;
                    info.message(kind + "\n" + (counted < 0L ? "Cannot be counted"
                            : FileLogic.formatSize(counted))
                            + "\nModified " + when + "\n" + where);
                }
            });
        }, "files-info");
        counting.setDaemon(true);
        counting.start();
    }
    private void showDigest(FileLogic.Entry entry) {
        View back = host.getCurrentFocus();
        AtomicBoolean stop = beginRead();
        Runnable cancel = () -> { stop.set(true); refocus(back); };
        Sheets.Sheet busy = host.sheet = Sheets.alert(host.window.root, host.theme, "SHA-256",
                "Reading " + entry.name + "…", new String[]{"Cancel"}, 0, -1, cancel, i -> cancel.run());
        readSheet = busy;
        Thread worker = new Thread(() -> {
            String digest = FileDigest.sha256(entry.file, stop);
            host.runOnUiThread(() -> {
                if (host.isDestroyed() || host.sheet != busy || busy.closed() || stop.get()) return;
                stopReading();
                host.sheet = Sheets.alert(host.window.root, host.theme, "SHA-256",
                        digest == null ? "Could not read this file." : digest,
                        new String[]{"OK"}, 0, -1, () -> refocus(back), i -> refocus(back));
            });
        }, "files-digest");
        worker.setDaemon(true);
        worker.start();
    }

}
