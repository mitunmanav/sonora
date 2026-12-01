package com.mitun.files;

import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

/** The window's view tree: sidebar, toolbar, column header, content, path bar. */
final class FilesWindow {
    private final FilesActivity host;
    FrameLayout root;
    LinearLayout sidebarList;
    LinearLayout toolbar;
    View backButton;
    View viewButton;
    Marks viewGlyph;
    TextView titleView;
    TextView countView;
    TextView pasteButton;
    FrameLayout content;
    LinearLayout columnHeader;
    TextView message;
    TextView actionButton;
    TextView pathBar;
    AbsListView itemsView;

    FilesWindow(FilesActivity host) {
        this.host = host;
    }

    void buildWindow() {
        root = new FrameLayout(host);
        root.setBackgroundColor(host.theme.window);
        host.getWindow().setBackgroundDrawable(null);

        LinearLayout window = new LinearLayout(host);
        window.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(window, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout side = new LinearLayout(host);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setBackground(Sheets.rounded(host.theme.sidebar, host.dp(16)));
        side.setPadding(host.dp(10), host.dp(16), host.dp(10), host.dp(10));
        LinearLayout.LayoutParams sideParams = new LinearLayout.LayoutParams(host.dp(196),
                ViewGroup.LayoutParams.MATCH_PARENT);
        sideParams.setMargins(host.dp(12), host.dp(12), 0, host.dp(12));
        window.addView(side, sideParams);

        TextView appName = new TextView(host);
        appName.setText("Files");
        appName.setTextColor(host.theme.ink);
        appName.setTextSize(22f);
        appName.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        appName.setPadding(host.dp(8), 0, 0, host.dp(8));
        side.addView(appName);

        ScrollView sideScroll = new ScrollView(host);
        sideScroll.setVerticalScrollBarEnabled(false);
        sideScroll.setFocusable(false);
        sidebarList = new LinearLayout(host);
        sidebarList.setOrientation(LinearLayout.VERTICAL);
        sideScroll.addView(sidebarList);
        side.addView(sideScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout main = new LinearLayout(host);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(host.dp(16), host.dp(12), host.dp(16), host.dp(8));
        window.addView(main, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        toolbar = new LinearLayout(host);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        main.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, host.dp(44)));

        backButton = toolButton(Marks.BACK, "Back", host.browser::goUp);
        toolbar.addView(backButton);
        LinearLayout titles = new LinearLayout(host);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(host.dp(10), 0, host.dp(8), 0);
        titleView = new TextView(host);
        titleView.setTextColor(host.theme.ink);
        titleView.setTextSize(18f);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        titles.addView(titleView);
        countView = new TextView(host);
        countView.setTextColor(host.theme.inkSecondary);
        countView.setTextSize(11.5f);
        titles.addView(countView);
        toolbar.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        pasteButton = new TextView(host);
        pasteButton.setTextSize(13f);
        pasteButton.setGravity(Gravity.CENTER);
        pasteButton.setTextColor(0xFFFFFFFF);
        pasteButton.setFocusable(true);
        pasteButton.setClickable(true);
        pasteButton.setSingleLine(true);
        pasteButton.setPadding(host.dp(14), 0, host.dp(14), 0);
        pasteButton.setVisibility(View.GONE);
        final GradientDrawable pasteRest = Sheets.rounded(host.theme.accent, host.dp(15));
        final GradientDrawable pasteLit = Sheets.rounded(FilesTheme.FOCUS, host.dp(15));
        pasteButton.setBackground(pasteRest);
        pasteButton.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(focused ? pasteLit : pasteRest);
            pasteButton.setTextColor(focused ? FilesTheme.INK_ON_FOCUS : 0xFFFFFFFF);
        });
        pasteButton.setOnClickListener(v -> host.edits.askPaste());
        pasteButton.setOnKeyListener(host.keys::onToolbarKey);
        LinearLayout.LayoutParams pasteParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, host.dp(30));
        pasteParams.setMarginEnd(host.dp(8));
        toolbar.addView(pasteButton, pasteParams);

        viewGlyph = new Marks(host.gridMode ? Marks.LIST : Marks.GRID);
        viewButton = toolButton(viewGlyph, host.gridMode ? "View as list" : "View as icons",
                host.menus::toggleView);
        toolbar.addView(viewButton);
        toolbar.addView(toolButton(Marks.SORT, "Sort", host.menus::showSortMenu));
        toolbar.addView(toolButton(Marks.NEW_FOLDER, "New folder", host.edits::askNewFolder));
        toolbar.addView(toolButton(Marks.MORE, "Actions", host::showSelectedMenu));
        if (!host.bundled) {
            toolbar.addView(toolButton(Marks.APPEARANCE, "Appearance", host.menus::toggleAppearance));
        }

        columnHeader = new LinearLayout(host);
        columnHeader.setOrientation(LinearLayout.HORIZONTAL);
        columnHeader.setPadding(host.dp(8), host.dp(6), host.dp(8), host.dp(4));
        columnHeader.addView(columnLabel("Name"), weighted(0.52f));
        columnHeader.addView(columnLabel("Date Modified"), weighted(0.20f));
        columnHeader.addView(columnLabel("Size"), weighted(0.12f));
        columnHeader.addView(columnLabel("Kind"), weighted(0.16f));
        main.addView(columnHeader);

        content = new FrameLayout(host);
        main.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout messageBox = new LinearLayout(host);
        messageBox.setOrientation(LinearLayout.VERTICAL);
        messageBox.setGravity(Gravity.CENTER);
        message = new TextView(host);
        message.setTextColor(host.theme.inkSecondary);
        message.setTextSize(15f);
        message.setGravity(Gravity.CENTER);
        message.setPadding(host.dp(40), 0, host.dp(40), host.dp(12));
        messageBox.addView(message);
        actionButton = new TextView(host);
        actionButton.setTextSize(14f);
        actionButton.setTextColor(0xFFFFFFFF);
        actionButton.setGravity(Gravity.CENTER);
        actionButton.setFocusable(true);
        actionButton.setClickable(true);
        actionButton.setPadding(host.dp(18), 0, host.dp(18), 0);
        final GradientDrawable actionRest = Sheets.rounded(host.theme.accent, host.dp(8));
        final GradientDrawable actionLit = Sheets.rounded(FilesTheme.FOCUS, host.dp(8));
        actionButton.setBackground(actionRest);
        actionButton.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(focused ? actionLit : actionRest);
            actionButton.setTextColor(focused ? FilesTheme.INK_ON_FOCUS : 0xFFFFFFFF);
        });
        actionButton.setOnKeyListener((v, code, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                    && code == (host.rtl() ? KeyEvent.KEYCODE_DPAD_RIGHT
                            : KeyEvent.KEYCODE_DPAD_LEFT)) {
                host.keys.focusSidebar();
                return true;
            }
            return false;
        });
        messageBox.addView(actionButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, host.dp(34)));
        content.addView(messageBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        message.setVisibility(View.GONE);
        actionButton.setVisibility(View.GONE);

        pathBar = new TextView(host);
        pathBar.setTextColor(host.theme.inkSecondary);
        pathBar.setTextSize(12f);
        pathBar.setSingleLine(true);
        pathBar.setEllipsize(TextUtils.TruncateAt.START);
        pathBar.setPadding(host.dp(8), host.dp(6), host.dp(8), 0);
        main.addView(pathBar);

        buildItemsView();
    }

    private TextView columnLabel(String text) {
        TextView label = new TextView(host);
        label.setText(text);
        label.setTextColor(host.theme.inkSecondary);
        label.setTextSize(11.5f);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        return label;
    }

    private static LinearLayout.LayoutParams weighted(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }

    private View toolButton(int mark, String description, Runnable action) {
        return toolButton(new Marks(mark), description, action);
    }

    private View toolButton(Marks glyph, String description, Runnable action) {
        FrameLayout button = new FrameLayout(host);
        button.setFocusable(true);
        button.setClickable(true);
        button.setContentDescription(description);
        glyph.setInk(host.theme.ink);
        ImageView image = new ImageView(host);
        image.setImageDrawable(glyph);
        button.addView(image, new FrameLayout.LayoutParams(host.dp(20), host.dp(20), Gravity.CENTER));
        final GradientDrawable rest = Sheets.rounded(host.theme.hover, host.dp(17));
        final GradientDrawable lit = Sheets.rounded(FilesTheme.FOCUS, host.dp(17));
        button.setBackground(rest);
        button.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(focused ? lit : rest);
            glyph.setInk(focused ? FilesTheme.INK_ON_FOCUS : host.theme.ink);
        });
        button.setOnClickListener(v -> action.run());
        button.setOnKeyListener(host.keys::onToolbarKey);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(host.dp(34), host.dp(34));
        params.setMarginStart(host.dp(6));
        button.setLayoutParams(params);
        return button;
    }

    void buildItemsView() {
        if (itemsView != null) {
            content.removeView(itemsView);
        }
        AbsListView view;
        if (host.gridMode) {
            GridView grid = new GridView(host);
            grid.setNumColumns(columnCount());
            grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
            grid.setVerticalSpacing(host.dp(6));
            view = grid;
        } else {
            ListView list = new ListView(host);
            list.setDivider(null);
            view = list;
        }
        view.setSelector(new ColorDrawable(0));
        view.setVerticalScrollBarEnabled(false);
        view.setClipToPadding(false);
        view.setOnItemClickListener((parent, v, position, id) -> host.openEntry(position));
        view.setOnItemLongClickListener((parent, v, position, id) -> {
            // Between a list shrinking and the layout that knows it, the press
            // can land on a row that no longer exists.
            FileLogic.Entry entry = host.adapter.getItem(position);
            if (entry != null) {
                host.menus.showItemMenu(entry);
            }
            return true;
        });
        view.setOnKeyListener(host.keys::onItemsKey);
        // The selection is only drawn while this list holds the focus.
        view.setOnFocusChangeListener((v, focused) -> ((AbsListView) v).invalidateViews());
        content.addView(view, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        view.setAdapter(host.adapter);
        itemsView = view;
        columnHeader.setVisibility(host.gridMode || host.browser.entries.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private int columnCount() {
        float density = host.getResources().getDisplayMetrics().density;
        int widthDp = Math.round(host.getResources().getDisplayMetrics().widthPixels / density);
        return Math.max(3, (widthDp - 256) / 112);
    }
}
