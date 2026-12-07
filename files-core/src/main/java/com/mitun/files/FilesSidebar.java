package com.mitun.files;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** The places list in the sidebar and the open-place mark on it. */
final class FilesSidebar {
    private final FilesActivity host;
    final List<SideRow> sideRows = new ArrayList<>();
    final List<Places.Place> places = new ArrayList<>();

    FilesSidebar(FilesActivity host) {
        this.host = host;
    }

    void readPlaces() {
        Places.Place current = host.browser.place;
        places.clear();
        sideRows.clear();
        host.window.sidebarList.removeAllViews();
        addSection("Favorites", Places.favourites(host,
                host.getIntent().getStringExtra(FilesActivity.EXTRA_OWN_LABEL),
                host.getIntent().getStringExtra(FilesActivity.EXTRA_OWN_FOLDER)));
        String ownPath = host.getIntent().getStringExtra(FilesActivity.EXTRA_OWN_FOLDER);
        List<File> pinned = FileBookmarks.parse(host.prefs.getString("bookmarks", ""));
        List<Places.Place> pinnedPlaces = new ArrayList<>();
        for (File dir : pinned) {
            if (dir.isDirectory()) {
                boolean needsAccess = ownPath == null || !FileLogic.isInside(ownPath, dir.getPath());
                pinnedPlaces.add(new Places.Place(dir.getName(), Marks.FOLDER, dir, needsAccess));
            }
        }
        addSection("Pinned", pinnedPlaces);
        addSection("Locations", Places.locations(host));
        // The rebuilt row of the place that is open stays the open one.
        if (current != null) {
            for (Places.Place candidate : places) {
                if (candidate.folder.equals(current.folder)) {
                    host.browser.place = candidate;
                }
            }
        }
        markOpenPlace();
    }

    private void addSection(String title, List<Places.Place> section) {
        if (section.isEmpty()) {
            return;
        }
        TextView heading = new TextView(host);
        heading.setText(title);
        heading.setTextColor(host.theme.inkSecondary);
        heading.setTextSize(11.5f);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heading.setPadding(host.dp(8), host.dp(12), 0, host.dp(4));
        host.window.sidebarList.addView(heading);
        for (Places.Place item : section) {
            places.add(item);
            SideRow row = new SideRow(item);
            sideRows.add(row);
            host.window.sidebarList.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, host.dp(30)));
        }
    }

    void markOpenPlace() {
        for (SideRow row : sideRows) {
            row.showState();
        }
    }

    /** One place in the sidebar. */
    final class SideRow extends LinearLayout {
        final Places.Place place;
        private final Marks glyph;
        private final TextView label;
        private final GradientDrawable lit = Sheets.rounded(FilesTheme.FOCUS, host.dp(7));
        private final GradientDrawable open = Sheets.rounded(host.theme.hover, host.dp(7));

        SideRow(Places.Place place) {
            super(host);
            this.place = place;
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setFocusable(true);
            setClickable(true);
            setPadding(host.dp(8), 0, host.dp(8), 0);
            setContentDescription(place.label);
            glyph = new Marks(place.mark);
            ImageView image = new ImageView(getContext());
            image.setImageDrawable(glyph);
            addView(image, new LayoutParams(host.dp(17), host.dp(17)));
            label = new TextView(getContext());
            label.setText(place.label);
            label.setTextSize(13.5f);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            LayoutParams labelParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            labelParams.setMarginStart(host.dp(9));
            addView(label, labelParams);
            setOnFocusChangeListener((v, focused) -> showState());
            setOnClickListener(v -> {
                host.browser.open(place, place.folder, null);
                host.focusContent();
            });
            setOnKeyListener((v, code, event) -> {
                int toward = host.rtl() ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
                int away = host.rtl() ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
                if (event.getAction() == KeyEvent.ACTION_DOWN && code == toward) {
                    if (!host.browser.entries.isEmpty() || host.window.actionButton.getVisibility() == VISIBLE) {
                        host.focusContent();
                    } else {
                        host.focusToolbar();
                    }
                    return true;
                }
                return event.getAction() == KeyEvent.ACTION_DOWN && code == away;
            });
            showState();
        }

        void showState() {
            boolean focused = isFocused();
            setBackground(focused ? lit : place == host.browser.place ? open : null);
            glyph.setInk(focused ? FilesTheme.INK_ON_FOCUS : host.theme.accent);
            label.setTextColor(focused ? FilesTheme.INK_ON_FOCUS : host.theme.ink);
        }
    }
}
