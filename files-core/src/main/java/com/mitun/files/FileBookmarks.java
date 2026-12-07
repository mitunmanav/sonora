package com.mitun.files;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Pure-Java pinned folder list serialization and manipulation. */
public final class FileBookmarks {
    private static final String SEP = "\n";

    private FileBookmarks() {
    }

    public static List<File> parse(String raw) {
        List<File> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String line : raw.split(SEP)) {
            File f = new File(line.replace("%0A", "\n").replace("%25", "%"));
            if (f.isAbsolute() && !contains(out, f)) {
                out.add(f);
            }
        }
        return out;
    }

    public static String serialize(List<File> folders) {
        if (folders == null || folders.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (File f : folders) {
            if (f == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(SEP);
            }
            sb.append(f.getAbsolutePath().replace("%", "%25").replace("\n", "%0A"));
        }
        return sb.toString();
    }

    public static boolean contains(List<File> folders, File target) {
        if (folders == null || target == null) {
            return false;
        }
        String path = target.getAbsolutePath();
        for (File f : folders) {
            if (f != null && path.equals(f.getAbsolutePath())) {
                return true;
            }
        }
        return false;
    }

    public static List<File> toggle(List<File> folders, File target) {
        List<File> next = new ArrayList<>(folders == null ? 0 : folders.size() + 1);
        if (folders != null) {
            next.addAll(folders);
        }
        if (target == null) {
            return next;
        }
        String path = target.getAbsolutePath();
        for (int i = 0; i < next.size(); i++) {
            if (next.get(i) != null && path.equals(next.get(i).getAbsolutePath())) {
                next.remove(i);
                return next;
            }
        }
        next.add(target);
        return next;
    }
}
