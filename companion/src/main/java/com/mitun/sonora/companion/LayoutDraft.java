package com.mitun.sonora.companion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Phone-only preview. Nothing is persisted until explicit Save. */
final class LayoutDraft {
    private final Set<String> installed = new LinkedHashSet<>();
    private final List<String> order = new ArrayList<>();
    private final List<String> favourites = new ArrayList<>();
    private final Set<String> hidden = new LinkedHashSet<>();

    LayoutDraft(Collection<String> installedApps, String orderText, String favouritesText,
                Collection<String> hiddenApps) {
        for (String name : installedApps) {
            installed.add(Commands.packageName(name));
        }
        addUnique(order, Arrays.asList(orderText.split("\n")));
        addUnique(order, installed);
        addUnique(favourites, Arrays.asList(favouritesText.split("\n")));
        hidden.addAll(hiddenApps);
    }

    /** Inactive preferences remain in the save payload, not on the editing screen. */
    List<String> rows() {
        Set<String> rows = new LinkedHashSet<>();
        addInstalled(rows, favourites);
        addInstalled(rows, order);
        return new ArrayList<>(rows);
    }

    private void addInstalled(Collection<String> visible, List<String> source) {
        for (String name : source) {
            if (installed.contains(name)) {
                visible.add(name);
            }
        }
    }

    void move(String pkg, int direction) {
        if (direction != -1 && direction != 1) {
            throw new IllegalArgumentException("Invalid move");
        }
        if (!installed.contains(pkg)) {
            return;
        }
        boolean pinned = isFavourite(pkg);
        List<String> group = new ArrayList<>();
        for (String name : rows()) {
            if (isFavourite(name) == pinned) {
                group.add(name);
            }
        }
        int from = group.indexOf(pkg);
        int to = from + direction;
        if (from < 0 || to < 0 || to >= group.size()) {
            return;
        }
        List<String> target = pinned ? favourites : order;
        Collections.swap(target, target.indexOf(pkg), target.indexOf(group.get(to)));
    }

    boolean isFavourite(String pkg) {
        return favourites.contains(pkg);
    }

    boolean isHidden(String pkg) {
        return hidden.contains(pkg);
    }

    void favourite(String pkg) {
        if (installed.contains(pkg) && !favourites.remove(pkg)) {
            favourites.add(pkg);
        }
    }

    void hide(String pkg) {
        if (installed.contains(pkg) && !hidden.remove(pkg)) {
            hidden.add(pkg);
        }
    }

    String savedOrder() {
        return lines(order);
    }

    String savedFavourites() {
        return lines(favourites);
    }

    Set<String> savedHidden() {
        return new LinkedHashSet<>(hidden);
    }

    private static String lines(Collection<String> values) {
        StringBuilder out = new StringBuilder();
        for (String value : values) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(value);
        }
        return out.toString();
    }

    private static void addUnique(List<String> target, Collection<String> source) {
        Set<String> seen = new LinkedHashSet<>(target);
        for (String name : source) {
            String trimmed = name.trim();
            if (!trimmed.isEmpty() && seen.add(trimmed)) {
                target.add(Commands.packageName(trimmed));
            }
        }
    }
}
