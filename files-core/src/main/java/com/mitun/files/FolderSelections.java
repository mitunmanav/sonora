package com.mitun.files;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Remembers recently selected items, without letting saved Activity state grow indefinitely. */
final class FolderSelections {
    private static final int LIMIT = 64;
    private final LinkedHashMap<String, String> names = new LinkedHashMap<>(16, 0.75f, true);

    void remember(File folder, String name) {
        if (folder != null && name != null) {
            put(folder.getPath(), name);
        }
    }

    int position(File folder, String explicit, List<FileLogic.Entry> entries) {
        if (entries.isEmpty()) {
            return -1;
        }
        String wanted = explicit != null ? explicit : names.get(folder.getPath());
        for (int i = 0; wanted != null && i < entries.size(); i++) {
            if (wanted.equals(entries.get(i).name)) {
                return i;
            }
        }
        return 0;
    }

    LinkedHashMap<String, String> snapshot() {
        return new LinkedHashMap<>(names);
    }

    /** Accepts existing saved maps as well as the bounded, oldest-first snapshot. */
    void restore(Map<?, ?> saved) {
        for (Map.Entry<?, ?> entry : saved.entrySet()) {
            if (entry.getKey() instanceof String && entry.getValue() instanceof String) {
                put((String) entry.getKey(), (String) entry.getValue());
            }
        }
    }

    private void put(String folder, String name) {
        names.put(folder, name);
        if (names.size() > LIMIT) {
            names.remove(names.keySet().iterator().next());
        }
    }
}
