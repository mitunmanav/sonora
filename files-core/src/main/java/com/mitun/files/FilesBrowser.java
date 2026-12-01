package com.mitun.files;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Which folder is open, loading and showing it, and getting storage access. */
final class FilesBrowser {
    private final FilesActivity host;
    /** The item that was selected in each folder, so going back lands where you left. */
    final Map<String, String> lastSelected = new HashMap<>();
    Places.Place place;
    File folder;
    List<FileLogic.Entry> entries = new ArrayList<>();
    FolderLoader loader;

    FilesBrowser(FilesActivity host) {
        this.host = host;
    }

    private boolean hasStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return host.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    void open(Places.Place target, File dir, String select) {
        if (folder != null && host.window.itemsView != null) {
            rememberSelection();
        }
        place = target;
        folder = dir;
        // The old folder's entries leave now: while the new listing is read the
        // grid must not keep acting on them under the new path.
        entries = new ArrayList<>();
        host.adapter.notifyDataSetChanged();
        host.sidebar.markOpenPlace();
        boolean atTop = dir.equals(target.folder);
        host.window.titleView.setText(atTop ? target.label : dir.getName());
        host.window.backButton.setAlpha(atTop ? 0.4f : 1f);
        host.window.backButton.setEnabled(!atTop);
        host.window.backButton.setFocusable(!atTop);
        updatePathBar();
        if (target.needsAccess && !hasStorageAccess()) {
            showAccessNeeded();
            return;
        }
        load(select);
    }

    void rememberSelection() {
        Object selected = host.window.itemsView.getSelectedItem();
        if (selected instanceof FileLogic.Entry) {
            lastSelected.put(folder.getPath(), ((FileLogic.Entry) selected).name);
        }
    }

    private void updatePathBar() {
        StringBuilder path = new StringBuilder();
        for (File crumb : FileLogic.crumbs(place.folder, folder)) {
            if (path.length() > 0) {
                path.append("  ›  ");
            }
            path.append(crumb.equals(place.folder) ? place.label : crumb.getName());
        }
        host.window.pathBar.setText(path);
    }

    void load(final String select) {
        if (folder == null) {
            return;
        }
        loader.load(folder, host.sortMode, host.showHidden, select, this::show);
    }

    private void show(FolderLoader.Result result) {
        List<FileLogic.Entry> list = result.entries;
        boolean hadFocus = host.window.itemsView.hasFocus();
        entries = list;
        host.adapter.notifyDataSetChanged();
        host.window.countView.setText(FileLogic.itemCount(list.size()));
        host.window.actionButton.setVisibility(View.GONE);
        // No rows means no header row either.
        host.window.columnHeader.setVisibility(host.gridMode || result.failed || list.isEmpty()
                ? View.GONE : View.VISIBLE);
        if (result.failed) {
            android.util.Log.w("SonoraFiles", result.gone
                    ? "Folder listing failed (location removed)" : "Folder listing failed (unreadable)");
            showMessage(result.gone ? "This location is no longer available."
                    : "This folder cannot be opened.");
        } else if (list.isEmpty()) {
            showMessage("This folder is empty.");
        } else {
            host.window.message.setVisibility(View.GONE);
            host.window.itemsView.setVisibility(View.VISIBLE);
            String wanted = result.select != null ? result.select
                    : lastSelected.get(result.folder.getPath());
            int position = 0;
            for (int i = 0; wanted != null && i < list.size(); i++) {
                if (wanted.equals(list.get(i).name)) {
                    position = i;
                    break;
                }
            }
            host.window.itemsView.setSelection(position);
        }
        if (hadFocus && list.isEmpty()) {
            host.focusToolbar();
        }
    }

    private void showMessage(String text) {
        host.window.itemsView.setVisibility(View.GONE);
        host.window.message.setText(text);
        host.window.message.setVisibility(View.VISIBLE);
    }

    /** Says what is missing and offers the one way there is to give it. */
    private void showAccessNeeded() {
        loader.cancel();
        entries = new ArrayList<>();
        host.adapter.notifyDataSetChanged();
        host.window.countView.setText("");
        host.window.itemsView.setVisibility(View.GONE);
        host.window.columnHeader.setVisibility(View.GONE);
        host.window.message.setVisibility(View.VISIBLE);
        boolean settingsExist = Build.VERSION.SDK_INT < 30 || accessScreen() != null;
        if (settingsExist) {
            host.window.message.setText("Files needs permission to show what is on this TV. "
                    + "It reads nothing until you open a folder, and sends nothing anywhere.");
            host.window.actionButton.setText("Allow Access");
            host.window.actionButton.setVisibility(View.VISIBLE);
            host.window.actionButton.setOnClickListener(v -> requestAccess());
        } else {
            host.window.actionButton.setVisibility(View.GONE);
            host.window.message.setText("This TV has no screen for allowing access to all files. "
                    + "From a computer, run:\n\nadb shell appops set " + host.getPackageName()
                    + " MANAGE_EXTERNAL_STORAGE allow");
        }
        // The list is gone, so the one thing left to press gets the focus —
        // unless a sheet is up: a resume can reach here underneath one, and
        // keys must stay with what the user can see.
        if (host.sheet == null || host.sheet.closed()) {
            host.focusContent();
        }
    }

    private Intent accessScreen() {
        if (Build.VERSION.SDK_INT < 30) {
            return null;
        }
        Intent own = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + host.getPackageName()));
        if (own.resolveActivity(host.getPackageManager()) != null) {
            return own;
        }
        Intent all = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
        return all.resolveActivity(host.getPackageManager()) != null ? all : null;
    }

    private void requestAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            Intent screen = accessScreen();
            if (screen != null) {
                try {
                    host.startActivity(screen);
                } catch (RuntimeException e) {
                    host.toast("The TV would not open that screen.");
                }
            }
            return;
        }
        host.requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE}, FilesActivity.REQUEST_STORAGE);
    }

    void goUp() {
        if (folder == null || place == null || folder.equals(place.folder)) {
            return;
        }
        File parent = folder.getParentFile();
        String came = folder.getName();
        if (parent != null) {
            open(place, parent, came);
        }
    }

    void openEntry(int position) {
        if (position < 0 || position >= entries.size()) {
            // The row this was asked on has been listed away since.
            host.toast("That item is no longer there.");
            return;
        }
        FileLogic.Entry entry = entries.get(position);
        if (entry.folder) {
            open(place, entry.file, null);
            host.window.itemsView.requestFocus();
        } else if (entry.kind == FileLogic.IMAGE || entry.kind == FileLogic.TEXT) {
            host.menus.showQuickLook(position);
        } else {
            host.menus.openElsewhere(entry);
        }
    }

    void backToItems() {
        if (host.window.itemsView.getVisibility() == View.VISIBLE && !entries.isEmpty()) {
            host.window.itemsView.requestFocus();
        } else {
            host.focusToolbar();
        }
    }

    /** Where this entry sits now; a copy kept since a reload is found by its path. */
    int positionOf(FileLogic.Entry entry) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).file.getPath().equals(entry.file.getPath())) {
                return i;
            }
        }
        return -1;
    }
}
