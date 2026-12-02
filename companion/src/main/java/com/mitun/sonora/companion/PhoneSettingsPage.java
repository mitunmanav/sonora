package com.mitun.sonora.companion;

import android.content.SharedPreferences;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Phone-only appearance and remote preferences. */
final class PhoneSettingsPage {
    static void show(MainActivity host) {
        SharedPreferences prefs = host.getSharedPreferences("phone_ui", 0);
        LinearLayout page = host.screen("Settings", "Preferences for this phone.");
        PhoneUi.text(page, "Remote layout", 18, PhoneUi.INK);
        LinearLayout layouts = new LinearLayout(host);
        page.addView(layouts);
        for (String layout : new String[]{"Ring", "Touchpad", "Buttons"}) {
            String selected = prefs.getString("layout", "Ring");
            android.widget.Button button = PhoneUi.button(layouts, layout + (layout.equals(selected) ? " · selected" : ""), () -> {
                prefs.edit().putString("layout", layout).apply();
                show(host);
            });
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) button.getLayoutParams();
            params.width = 0;
            params.weight = 1;
            params.setMargins(PhoneUi.dp(host, 3), PhoneUi.dp(host, 8), PhoneUi.dp(host, 3), 0);
            button.setLayoutParams(params);
            button.setTextSize(12);
            button.setMinWidth(0);
            button.setPadding(PhoneUi.dp(host, 4), 0, PhoneUi.dp(host, 4), 0);
        }
        PhoneUi.text(page, "Appearance", 18, PhoneUi.INK);
        LinearLayout appearances = new LinearLayout(host);
        page.addView(appearances);
        for (String theme : new String[]{"System", "Light", "Dark"}) {
            String value = theme.toLowerCase(java.util.Locale.ROOT);
            String selected = prefs.getString("theme", "system");
            android.widget.Button button = PhoneUi.button(appearances, theme + (value.equals(selected) ? " · selected" : ""), () -> {
                prefs.edit().putString("theme", value).apply();
                PhoneUi.load(host);
                host.getWindow().setStatusBarColor(PhoneUi.BG);
                host.getWindow().setNavigationBarColor(PhoneUi.BG);
                show(host);
            });
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) button.getLayoutParams();
            params.width = 0;
            params.weight = 1;
            params.setMargins(PhoneUi.dp(host, 3), PhoneUi.dp(host, 8), PhoneUi.dp(host, 3), 0);
            button.setLayoutParams(params);
            button.setTextSize(12);
            button.setMinWidth(0);
            button.setPadding(PhoneUi.dp(host, 4), 0, PhoneUi.dp(host, 4), 0);
        }
        TextView shadeLabel = PhoneUi.text(page, "Dark surface · " + prefs.getInt("shade", 0) + "%", 16, PhoneUi.INK);
        SeekBar shade = new SeekBar(host);
        shade.setContentDescription("Dark surface, black to charcoal");
        shade.setMax(100);
        shade.setProgress(prefs.getInt("shade", 0));
        page.addView(shade);
        shade.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                shadeLabel.setText("Dark surface · " + value + "%");
                if (fromUser) {
                    prefs.edit().putInt("shade", value).apply();
                    PhoneUi.load(host);
                    View root = (View) page.getParent().getParent();
                    root.setBackgroundColor(PhoneUi.BG);
                    host.getWindow().setStatusBarColor(PhoneUi.BG);
                    host.getWindow().setNavigationBarColor(PhoneUi.BG);
                }
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {
                PhoneUi.load(host);
                show(host);
            }
        });
        PhoneUi.button(page, "Connection", () -> host.showPage("Connect"));
        PhoneUi.button(page, "History and licences", () -> host.showPage("More"));
    }
    private PhoneSettingsPage() {}
}
