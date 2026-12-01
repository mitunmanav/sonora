package com.mitun.files;

import android.view.KeyEvent;
import android.view.View;
import android.widget.GridView;

/** Key routing and the focus moves between sidebar, toolbar and content. */
final class FilesKeys {
    private final FilesActivity host;

    FilesKeys(FilesActivity host) {
        this.host = host;
    }

    boolean onToolbarKey(View view, int code, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }
        if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
            focusContent();
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP) {
            return true;
        }
        if (code == (rtl() ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT)
                && view == host.window.backButton) {
            focusSidebar();
            return true;
        }
        return false;
    }

    boolean onItemsKey(View view, int code, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN || host.browser.entries.isEmpty()) {
            return false;
        }
        int position = host.window.itemsView.getSelectedItemPosition();
        // Between a list shrinking and the layout that clamps it, the selected
        // position can point past the end.
        if (position < 0 || position >= host.browser.entries.size()) {
            return false;
        }
        int columns = host.gridMode ? ((GridView) host.window.itemsView).getNumColumns() : 1;
        columns = Math.max(1, columns);
        // Under RTL the sidebar sits on the right: the edges the two keys guard swap.
        boolean rtl = rtl();
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (!rtl && position % columns == 0) {
                    focusSidebar();
                    return true;
                }
                return rtl && ((position + 1) % columns == 0
                        || position == host.browser.entries.size() - 1);
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (rtl && position % columns == 0) {
                    focusSidebar();
                    return true;
                }
                return !rtl && ((position + 1) % columns == 0
                        || position == host.browser.entries.size() - 1);
            case KeyEvent.KEYCODE_DPAD_UP:
                if (position < columns) {
                    focusToolbar();
                    return true;
                }
                return false;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                // No cell below this one: stay, rather than fall out of the grid.
                return position + columns >= host.browser.entries.size();
            case KeyEvent.KEYCODE_MENU:
            case KeyEvent.KEYCODE_INFO:
                host.showSelectedMenu();
                return true;
            default:
                return false;
        }
    }

    void focusToolbar() {
        (host.window.backButton.getVisibility() == View.VISIBLE && host.window.backButton.isEnabled()
                ? host.window.backButton
                : host.window.toolbar.getChildAt(host.window.toolbar.getChildCount() - 1))
                .requestFocus();
    }

    void focusContent() {
        if (host.window.itemsView.getVisibility() == View.VISIBLE
                && !host.browser.entries.isEmpty()) {
            host.window.itemsView.requestFocus();
        } else if (host.window.actionButton.getVisibility() == View.VISIBLE) {
            host.window.actionButton.requestFocus();
        }
    }

    void focusSidebar() {
        for (FilesSidebar.SideRow row : host.sidebar.sideRows) {
            if (row.place == host.browser.place) {
                row.requestFocus();
                return;
            }
        }
        if (!host.sidebar.sideRows.isEmpty()) {
            host.sidebar.sideRows.get(0).requestFocus();
        }
    }

    /** Mirrored layouts put the sidebar on the right; key directions follow the pixels. */
    boolean rtl() {
        return host.getResources().getConfiguration().getLayoutDirection()
                == View.LAYOUT_DIRECTION_RTL;
    }
}
