package com.mitun.files;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Recursive file search and large-file storage analyzer with symlink-loop protection. */
public final class FileSearch {
    private FileSearch() {
    }

    public static List<FileLogic.Entry> search(File root, String query, boolean includeHidden,
                                               int maxResults, AtomicBoolean cancel) {
        List<FileLogic.Entry> results = new ArrayList<>();
        if (root == null || !root.isDirectory() || query == null) {
            return results;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty() || maxResults <= 0) {
            return results;
        }
        walk(root, includeHidden, cancel, file -> {
            if (file.getName().toLowerCase(Locale.ROOT).contains(needle)) {
                results.add(FileLogic.Entry.of(file));
            }
            return results.size() < maxResults;
        });
        return results;
    }

    public static List<FileLogic.Entry> findLargeFiles(File root, long minBytes,
                                                       boolean includeHidden, int maxResults,
                                                       AtomicBoolean cancel) {
        List<FileLogic.Entry> results = new ArrayList<>();
        if (root == null || !root.isDirectory() || maxResults <= 0) {
            return results;
        }
        long threshold = Math.max(1L, minBytes);
        Comparator<FileLogic.Entry> largestFirst = (a, b) -> {
            int size = Long.compare(b.size, a.size);
            return size == 0 ? a.file.getPath().compareTo(b.file.getPath()) : size;
        };
        PriorityQueue<FileLogic.Entry> largest =
                new PriorityQueue<>(Math.min(maxResults, 32), Collections.reverseOrder(largestFirst));
        walk(root, includeHidden, cancel, file -> {
            if (file.isFile() && file.length() >= threshold) {
                FileLogic.Entry entry = FileLogic.Entry.of(file);
                if (largest.size() < maxResults) {
                    largest.add(entry);
                } else if (largestFirst.compare(entry, largest.peek()) < 0) {
                    largest.poll();
                    largest.add(entry);
                }
            }
            return true;
        });
        results.addAll(largest);
        Collections.sort(results, largestFirst);
        return results;
    }

    private interface Visitor {
        boolean accept(File file);
    }

    private static void walk(File root, boolean includeHidden, AtomicBoolean cancel, Visitor visitor) {
        ArrayDeque<File> queue = new ArrayDeque<>();
        Set<String> seenDirs = new HashSet<>();
        queue.add(root);
        try {
            seenDirs.add(root.getCanonicalPath());
        } catch (IOException e) {
            seenDirs.add(root.getAbsolutePath());
        }
        while (!queue.isEmpty()) {
            if (cancel != null && cancel.get()) {
                return;
            }
            File dir = queue.poll();
            File[] children = dir.listFiles();
            if (children == null) {
                continue;
            }
            for (File child : children) {
                if (cancel != null && cancel.get()) {
                    return;
                }
                String name = child.getName();
                if ((!includeHidden && name.startsWith(".")) || FileLogic.isLink(child)) {
                    continue;
                }
                if (!visitor.accept(child)) {
                    return;
                }
                if (child.isDirectory()) {
                    String canonical;
                    try {
                        canonical = child.getCanonicalPath();
                    } catch (IOException e) {
                        continue;
                    }
                    if (seenDirs.add(canonical)) {
                        queue.add(child);
                    }
                }
            }
        }
    }
}
