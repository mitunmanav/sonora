package com.mitun.sonora;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.mitun.sonora.tools.QuickPanel;
import com.mitun.sonora.ui.AppSwitcherView;
import com.mitun.sonora.ui.ChoiceOverlay;
import com.mitun.sonora.ui.ControlCenter;
import com.mitun.sonora.ui.Motion;
import com.mitun.sonora.ui.SearchOverlay;
import com.mitun.sonora.ui.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Which overlay is open over the grid, and how each one opens and closes. */
final class HomeOverlays {
    private final HomeActivity host;
    ControlCenter controlCenter;
    AppSwitcherView appSwitcher;
    /** Bumped for each switcher request, so a stale list is never shown. */
    int switcherGeneration;
    FrameLayout overlayHost;
    View choiceOverlay;
    SearchOverlay searchOverlay;

    HomeOverlays(HomeActivity host) {
        this.host = host;
    }

    /** True while a panel or a picker sits over the grid. */
    boolean overlayOpen() {
        return controlCenter != null || appSwitcher != null
                || searchOverlay != null || choiceOverlay != null;
    }

    /** Two panels never sit on top of each other: a new one dismisses the old. */
    void dismissOverlays() {
        if (controlCenter != null) {
            closeControlCenter(null);
        }
        if (appSwitcher != null) {
            host.closeAppSwitcher(null);
        }
        if (searchOverlay != null) {
            closeSearch();
        }
        if (choiceOverlay != null) {
            dismissChoice();
        }
    }

    // --- Control Center -----------------------------------------------------

    void openControlCenter() {
        if (controlCenter != null) {
            return;
        }
        dismissOverlays();
        host.showChevron(false);
        host.clockPill.refresh();
        controlCenter = new ControlCenter(host, host.clockPill.clockText(), QuickPanel.wifiName(host),
                host.gridBackdrop.softened(), new ControlCenter.Listener() {
                    @Override
                    public void onPick(int action) {
                        closeControlCenter(() -> runControl(action));
                    }

                    @Override
                    public void onDismiss() {
                        closeControlCenter(null);
                    }
                });
        overlayHost.addView(controlCenter, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // Set after the panel exists: dismissOverlays recomputes this flag,
        // and a panel that never got built must not leave it set.
        host.saver.suppressIdle = true;
        // Control Center repeats the clock in its own top row.
        Motion.spring(host.clockPill, Motion.ALPHA, 0f, Motion.DAMPING_CRITICAL,
                Motion.RESPONSE_FOCUS);
        controlCenter.open();
    }

    void closeControlCenter(Runnable after) {
        if (controlCenter == null) {
            return;
        }
        final ControlCenter closing = controlCenter;
        controlCenter = null;
        host.updateSuppressIdle();
        Motion.spring(host.clockPill, Motion.ALPHA, 1f, Motion.DAMPING_CRITICAL,
                Motion.RESPONSE_FOCUS);
        host.showChevron(true);
        closing.close(() -> {
            overlayHost.removeView(closing);
            host.restoreFocus();
            if (after != null) {
                after.run();
            }
        });
    }

    void runControl(int action) {
        switch (action) {
            case ControlCenter.SAVER:
                host.saver.showScreensaver();
                break;
            case ControlCenter.WIFI:
                QuickPanel.openWifi(host);
                break;
            case ControlCenter.BLUETOOTH:
                QuickPanel.openBluetooth(host);
                break;
            case ControlCenter.SOUND:
                QuickPanel.openSound(host);
                break;
            case ControlCenter.DISPLAY:
                QuickPanel.openDisplay(host);
                break;
            case ControlCenter.INPUTS:
                openTool("inputs");
                break;
            case ControlCenter.SEARCH:
                openSearch();
                break;
            case ControlCenter.APPS:
                openTool("apps");
                break;
            case ControlCenter.QUICK:
                openQuickSettings();
                break;
            case ControlCenter.SETTINGS:
            default:
                openSettings();
                break;
        }
    }

    // --- App switcher ---------------------------------------------------------

    void openAppSwitcher() {
        if (appSwitcher != null || host.saver.screensaver != null) {
            return;
        }
        if (host.arrange.editing) {
            host.endEditing();
        }
        dismissOverlays();
        host.saver.suppressIdle = true;
        host.showChevron(false);
        // The usage query and the icon decodes are too slow for a key press.
        final int generation = ++switcherGeneration;
        Thread recentsLoader = new Thread(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            List<AppEntry> recents;
            try {
                recents = RecentApps.recent(host);
            } catch (Throwable t) {
                // An Error up here must not kill the thread before the callback
                // runs: suppressIdle would stay set and the saver never fire.
                recents = new ArrayList<>();
            }
            final List<AppEntry> apps = recents;
            host.runOnUiThread(() -> {
                if (generation != switcherGeneration) {
                    // A newer request owns the state now.
                    return;
                }
                if (host.isFinishing() || host.isDestroyed() || !host.resumed
                        || host.saver.screensaver != null || overlayOpen()) {
                    host.updateSuppressIdle();
                    return;
                }
                appSwitcher = new AppSwitcherView(host, apps, host.gridBackdrop.softened(),
                        new AppSwitcherView.Listener() {
                            @Override
                            public void onPick(AppEntry entry) {
                                closeAppSwitcher(() -> {
                                    if (!entry.launch(host)) {
                                        Ui.toast(host, "Could not open " + entry.label);
                                    }
                                });
                            }

                            @Override
                            public void onCloseApp(String packageName) {
                                // Android does not let a launcher close the app the
                                // user just left, so the card is taken off the list.
                                RecentApps.dismiss(packageName);
                                Ui.toast(host, "Removed from the list");
                            }

                            @Override
                            public void onDismiss() {
                                closeAppSwitcher(null);
                            }
                        });
                overlayHost.addView(appSwitcher, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                appSwitcher.open();
            });
        }, "sonora-recents");
        try {
            recentsLoader.start();
        } catch (RuntimeException | OutOfMemoryError e) {
            // The callback that clears suppressIdle lives on the thread: if it
            // never starts, the saver must be re-armed from here.
            host.updateSuppressIdle();
        }
    }

    void closeAppSwitcher(Runnable after) {
        if (appSwitcher == null) {
            return;
        }
        final AppSwitcherView closing = appSwitcher;
        appSwitcher = null;
        host.updateSuppressIdle();
        host.showChevron(host.grid.focusedRow() <= 0);
        closing.close(() -> {
            overlayHost.removeView(closing);
            host.restoreFocus();
            if (after != null) {
                after.run();
            }
        });
    }

    void openTool(String screen) {
        try {
            host.startActivity(new Intent(host, com.mitun.sonora.tools.ToolActivity.class)
                    .putExtra(com.mitun.sonora.tools.ToolActivity.EXTRA_SCREEN, screen));
        } catch (RuntimeException e) {
            Ui.toast(host, "Could not open that screen");
        }
    }

    // --- Searching ----------------------------------------------------------

    /** Opens the local search: the names of the apps on this TV, nothing else. */
    void openSearch() {
        if (searchOverlay != null) {
            return;
        }
        dismissOverlays();
        Grid.Metrics metrics = host.gridMetrics();
        List<AppEntry> apps = new ArrayList<>(Arrays.asList(host.grid.appEntries));
        searchOverlay = new SearchOverlay(host, apps, Ui.dp(host, metrics.tileWidthDp),
                Ui.dp(host, metrics.tileHeightDp), Ui.dp(host, metrics.gapDp), metrics.columns,
                Ui.dp(host, metrics.marginDp), host.backdrop.softened,
                new SearchOverlay.Listener() {
            @Override
            public void onPicked(AppEntry entry) {
                // The app opens once the search has gone, so the two do not
                // fight over the screen.
                closeSearch(() -> {
                    if (entry != null && !entry.launch(host)) {
                        Ui.toast(host, "Could not open " + entry.label);
                    }
                });
            }

            @Override
            public void onClosed() {
                closeSearch();
            }
        });
        overlayHost.addView(searchOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // Set after the overlay exists: a constructor that throws must not
        // leave the idle watch armed off.
        host.saver.suppressIdle = true;
        searchOverlay.start();
    }

    void closeSearch() {
        closeSearch(null);
    }

    /** Takes the search away, and runs the work once it has gone. */
    void closeSearch(Runnable after) {
        if (searchOverlay == null) {
            return;
        }
        final SearchOverlay overlay = searchOverlay;
        searchOverlay = null;
        host.updateSuppressIdle();
        overlay.dismiss(() -> {
            overlayHost.removeView(overlay);
            host.restoreFocus();
            if (after != null) {
                after.run();
            }
        });
    }

    void openSettings() {
        // The settings and the tools live in their own screen stack, so they
        // navigate the same way as everything else.
        try {
            host.startActivity(new Intent(host, com.mitun.sonora.tools.ToolActivity.class)
                    .putExtra(com.mitun.sonora.tools.ToolActivity.EXTRA_SCREEN, "settings"));
        } catch (RuntimeException e) {
            Ui.toast(host, "Could not open the settings");
        }
    }

    /** The control centre: the TV's own settings, one tap away. */
    void openQuickSettings() {
        try {
            host.startActivity(new Intent(host, com.mitun.sonora.tools.ToolActivity.class)
                    .putExtra(com.mitun.sonora.tools.ToolActivity.EXTRA_SCREEN, "quick"));
        } catch (RuntimeException e) {
            Ui.toast(host, "Could not open the quick settings");
        }
    }

    void showOverlay(View overlay) {
        dismissOverlays();
        choiceOverlay = overlay;
        overlayHost.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void dismissChoice() {
        dismissChoice(null);
    }

    /** Removes the picker; {@code after} runs once the fade has finished. */
    void dismissChoice(final Runnable after) {
        final View overlay = choiceOverlay;
        choiceOverlay = null;
        host.updateSuppressIdle();
        if (overlay == null) {
            if (after != null) {
                after.run();
            }
            return;
        }
        if (overlay instanceof ChoiceOverlay) {
            // The picker leaves the way it came, and the tile the user came
            // from gets the focus back when it is gone.
            ((ChoiceOverlay) overlay).dismiss(() -> {
                overlayHost.removeView(overlay);
                host.restoreFocus();
                if (after != null) {
                    after.run();
                }
            });
        } else {
            overlayHost.removeView(overlay);
            host.restoreFocus();
            if (after != null) {
                after.run();
            }
        }
    }

    void openSetup() {
        try {
            host.startActivity(new Intent(host, com.mitun.sonora.tools.ToolActivity.class)
                    .putExtra(com.mitun.sonora.tools.ToolActivity.EXTRA_SCREEN, "wizard"));
        } catch (RuntimeException e) {
            Ui.toast(host, "Could not open the setup");
        }
    }
}
