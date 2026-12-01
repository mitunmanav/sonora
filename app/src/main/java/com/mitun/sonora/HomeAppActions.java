package com.mitun.sonora;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import com.mitun.sonora.ui.AppTileView;
import com.mitun.sonora.ui.ChoiceOverlay;
import com.mitun.sonora.ui.Ui;

import java.util.Set;

/** Launching apps and the tile menu: favourites, hide and uninstall. */
final class HomeAppActions {
    private final HomeActivity host;

    HomeAppActions(HomeActivity host) {
        this.host = host;
    }

    void launch(AppTileView tile) {
        AppEntry entry = tile.entry();
        if (entry == null) {
            return;
        }
        if (entry.settings) {
            host.overlays.openSettings();
            return;
        }
        if (!entry.launch(host)) {
            Ui.toast(host, "Could not open " + entry.label);
        }
    }

    void showAppMenu(AppTileView tile) {
        AppEntry entry = tile.entry();
        if (entry == null || entry.settings) {
            return;
        }
        boolean favourite = isFavourite(entry);
        // Deleting a preinstalled app only hides it for this user, which a
        // launcher cannot promise, so hiding is what it gets offered instead.
        boolean system = PackageActions.isSystemApp(host, entry.packageName);
        // Google TV's verified order: Open · Move · Favourites · Info · Uninstall.
        // "Edit Home Screen" is merged into Move, which starts arrange mode on
        // this app; "Search apps" is redundant now that the search pill opens it.
        // The isolate keeps a right-to-left name from bending "Open" around it.
        String[] options = {"Open \u2066" + entry.label + "\u2069",
                "Move",
                favourite ? "Remove from Favourites" : "Add to Favourites",
                "App info",
                system ? "Hide" : "Uninstall"};
        ChoiceOverlay overlay = new ChoiceOverlay(host, entry.label, options, -1, index -> {
            if (index == 1) {
                // Arrange mode waits until the picker is gone: during its fade
                // the arrows would move a tile the user cannot see. Something
                // can still open over the grid in that gap, and arranging
                // under it would be invisible too.
                host.grid.focusedPackage = entry.packageName;
                host.overlays.dismissChoice(() -> {
                    if (!host.overlayOpen() && host.saver.screensaver == null) {
                        host.arrange.startEditing();
                    }
                });
                host.updateSuppressIdle();
                return;
            }
            host.dismissChoice();
            switch (index) {
                case 0:
                    if (!entry.launch(host)) {
                        Ui.toast(host, "Could not open " + entry.label);
                    }
                    break;
                case 2:
                    toggleFavourite(entry);
                    break;
                case 3:
                    try {
                        Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + entry.packageName));
                        info.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        host.startActivity(info);
                        // The user can uninstall or disable the app on that
                        // screen; the tile may be a ghost when we come back.
                        // The package check in onResume sees an uninstall, but
                        // a disable may not move its count, so the list goes.
                        AppRepository.invalidate();
                        host.prefs.bumpAppsEpoch();
                    } catch (ActivityNotFoundException e) {
                        Ui.toast(host, "No app info screen");
                    }
                    break;
                case 4:
                    if (system) {
                        hide(entry);
                    } else {
                        uninstall(entry);
                    }
                    break;
                default:
                    break;
            }
            host.updateSuppressIdle();
        });
        host.overlays.showOverlay(overlay);
        // Set after the picker exists: showOverlay's own dismisses recompute
        // this flag, so setting it earlier loses the race against them.
        host.saver.suppressIdle = true;
        overlay.focusSelected();
    }

    /** Asks the system to uninstall the app, with the user's confirmation. */
    void uninstall(AppEntry entry) {
        PackageActions.Result result = PackageActions.requestUninstall(host,
                entry.packageName, entry.label);
        Ui.toast(host, result.message);
        if (result.ok) {
            // The app may be gone when we come back; drop the cache so the
            // grid is rebuilt from the real list.
            AppRepository.invalidate();
            host.prefs.bumpAppsEpoch();
        }
    }

    /** True when the user pinned this app to the top of the home screen. */
    boolean isFavourite(AppEntry entry) {
        return entry != null && entry.packageName != null
                && host.grid.favourites.contains(entry.packageName);
    }

    /** Pins an app to the top of the home screen, or unpins it. */
    void toggleFavourite(AppEntry entry) {
        boolean was = isFavourite(entry);
        host.prefs.setFavourites(AppOrdering.toggleFavourite(host.prefs.favourites(), entry.packageName));
        host.grid.applyOrder();
        Ui.toast(host, was ? entry.label + " unpinned" : entry.label + " pinned to the top");
    }

    void hide(AppEntry entry) {
        Set<String> hidden = host.prefs.hidden();
        hidden.add(entry.packageName);
        host.prefs.setHidden(hidden);
        host.grid.loadApps();
        Ui.toast(host, entry.label + " hidden");
    }
}
