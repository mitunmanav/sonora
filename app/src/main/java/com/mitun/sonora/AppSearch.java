package com.mitun.sonora;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Finds the apps that match what the user typed.
 *
 * Pure, so it can be tested without a device. The search is local: it never
 * asks the network what an app is called.
 */
public final class AppSearch {
    // Decomposed accents, not all Unicode marks: Tamil and Devanagari vowel signs
    // are meaningful parts of a name, not just alternate ways to type an accent.
    private static final Pattern ACCENTS =
            Pattern.compile("[\u0300-\u036F\u1AB0-\u1AFF\u1DC0-\u1DFF]+");

    private AppSearch() {
    }

    public static List<AppEntry> filter(List<AppEntry> apps, String query) {
        return index(apps).filter(query);
    }

    /** The overlay keeps one snapshot for its lifetime, never a global cache. */
    public static Index index(List<AppEntry> apps) {
        return new Index(apps);
    }

    public static final class Index {
        private final List<AppEntry> apps = new ArrayList<>();
        private List<IndexedApp> indexed;

        private Index(List<AppEntry> source) {
            if (source != null) {
                for (AppEntry app : source) {
                    if (app != null) {
                        apps.add(app);
                    }
                }
            }
        }

        /** Prefix, initials, word prefix, then substring. Preserve order within each tier. */
        public List<AppEntry> filter(String query) {
            String needle = fold(query == null ? "" : query.trim());
            if (needle.isEmpty()) {
                return new ArrayList<>(apps);
            }

            List<AppEntry> out = new ArrayList<>();
            List<AppEntry> initials = new ArrayList<>();
            List<AppEntry> words = new ArrayList<>();
            List<AppEntry> contains = new ArrayList<>();
            for (IndexedApp candidate : indexedApps()) {
                if (candidate.label.startsWith(needle)) {
                    out.add(candidate.app);
                } else if (candidate.initials.startsWith(needle)) {
                    initials.add(candidate.app);
                } else if (wordStartsWith(candidate.label, needle)) {
                    words.add(candidate.app);
                } else if (candidate.label.contains(needle)) {
                    contains.add(candidate.app);
                }
            }
            out.addAll(initials);
            out.addAll(words);
            out.addAll(contains);
            return out;
        }

        private List<IndexedApp> indexedApps() {
            if (indexed == null) {
                // A blank search never has to normalize every app on open.
                indexed = new ArrayList<>();
                for (AppEntry app : apps) {
                    if (app.label != null) {
                        indexed.add(new IndexedApp(app));
                    }
                }
            }
            return indexed;
        }
    }

    private static final class IndexedApp {
        final AppEntry app;
        final String label;
        final String initials;

        IndexedApp(AppEntry app) {
            this.app = app;
            label = fold(app.label);
            initials = fold(initials(app.label));
        }
    }

    /**
     * Where an app sits in the results.
     *
     * The card that had the focus keeps it when the app it is showing is
     * still in the list, so a change of results does not throw the focus
     * away and leave the user with a remote that goes nowhere.
     *
     * @return the index of the app, or -1 when it is not in the list
     */
    public static int focusedIndex(String packageName, List<AppEntry> matches) {
        if (packageName == null || matches == null) {
            return -1;
        }
        for (int i = 0; i < matches.size(); i++) {
            AppEntry entry = matches.get(i);
            if (entry != null && packageName.equals(entry.packageName)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Lower case with common decomposed accents removed, so "cafe" finds "Café".
     * Preserve script-specific spelling marks. Apply the same rule to name and query.
     */
    static String fold(String text) {
        if (isAscii(text)) {
            return text.toLowerCase(Locale.ROOT);
        }
        String decomposed = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD);
        String plain = ACCENTS.matcher(decomposed).replaceAll("");
        return plain.toLowerCase(Locale.ROOT);
    }

    private static boolean isAscii(String text) {
        for (int i = 0, len = text.length(); i < len; i++) {
            if (text.charAt(i) >= 0x80) {
                return false;
            }
        }
        return true;
    }

    /** True when the needle starts a word inside the label. */
    private static boolean wordStartsWith(String label, String needle) {
        int index = label.indexOf(needle);
        while (index > 0) {
            int before = label.codePointBefore(index);
            if (!Character.isLetterOrDigit(before) && !isMark(before)) {
                return true;
            }
            index = label.indexOf(needle, index + 1);
        }
        return false;
    }

    /**
     * The initials of a name: "YouTube" gives "yt", "Google Play" gives "gp".
     *
     * A capital letter in the middle of a word starts a new one, which is how
     * people write the names of apps.
     */
    private static String initials(String label) {
        StringBuilder sb = new StringBuilder();
        int previous = -1;
        for (int i = 0; i < label.length();) {
            int codePoint = label.codePointAt(i);
            i += Character.charCount(codePoint);
            if (isMark(codePoint)) {
                continue;
            }
            if (!Character.isLetterOrDigit(codePoint)) {
                previous = -1;
                continue;
            }
            if (previous == -1
                    || (Character.isUpperCase(codePoint) && Character.isLetter(previous))) {
                sb.appendCodePoint(codePoint);
            }
            previous = codePoint;
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean isMark(int codePoint) {
        int type = Character.getType(codePoint);
        return type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
    }
}
