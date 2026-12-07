package com.mitun.sonora;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AppSearchTest {
    private static AppEntry app(String pkg, String label) {
        return new AppEntry(label, pkg, null, null, null, 0, false);
    }

    private static final List<AppEntry> APPS = Arrays.asList(
            app("com.netflix", "Netflix"),
            app("com.yt", "YouTube"),
            app("com.gp", "Google Play"),
            app("com.settings", "Settings"),
            app("com.spotify", "Spotify")
    );

    @Test
    public void findsAnAppByTheStartOfItsName() {
        List<AppEntry> found = AppSearch.filter(APPS, "net");
        assertEquals(1, found.size());
        assertEquals("com.netflix", found.get(0).packageName);
    }

    @Test
    public void ignoresTheCase() {
        List<AppEntry> found = AppSearch.filter(APPS, "SPOTIFY");
        assertEquals(1, found.size());
        assertEquals("com.spotify", found.get(0).packageName);
    }

    @Test
    public void findsAnAppByItsInitials() {
        List<AppEntry> found = AppSearch.filter(APPS, "yt");
        assertEquals(1, found.size());
        assertEquals("com.yt", found.get(0).packageName);
    }

    @Test
    public void findsAnAppByTheInitialsOfTwoWords() {
        List<AppEntry> found = AppSearch.filter(APPS, "gp");
        assertEquals(1, found.size());
        assertEquals("com.gp", found.get(0).packageName);
    }

    @Test
    public void putsTheBestMatchFirst() {
        List<AppEntry> found = AppSearch.filter(APPS, "s");
        assertTrue(found.size() > 1);
        assertEquals("com.settings", found.get(0).packageName);
    }

    @Test
    public void anEmptyQueryReturnsEverything() {
        assertEquals(APPS.size(), AppSearch.filter(APPS, "").size());
        assertEquals(APPS.size(), AppSearch.filter(APPS, "   ").size());
        assertEquals(APPS.size(), AppSearch.filter(APPS, null).size());
    }

    @Test
    public void aQueryThatMatchesNothingFindsNothing() {
        assertTrue(AppSearch.filter(APPS, "zzzz").isEmpty());
    }

    @Test
    public void aNullListIsNotAFailure() {
        assertTrue(AppSearch.filter(null, "net").isEmpty());
        assertTrue(AppSearch.filter(Collections.emptyList(), "net").isEmpty());
    }

    @Test
    public void punctuationStartsAWordWithoutPromotingAnInteriorMatch() {
        AppEntry interior = app("com.interior", "MySupernet");
        AppEntry word = app("com.word", "Movies/Netflix");
        AppEntry prefix = app("com.prefix", "Netflix");
        assertEquals(Arrays.asList(prefix, word, interior),
                AppSearch.filter(Arrays.asList(interior, word, prefix), "net"));
    }

    @Test
    public void indexKeepsOneSnapshotAndBlankQueriesNeverReturnNullRows() {
        List<AppEntry> source = new ArrayList<>(Arrays.asList(APPS.get(0), null, APPS.get(1)));
        AppSearch.Index index = AppSearch.index(source);
        source.clear();
        assertEquals(Arrays.asList(APPS.get(0), APPS.get(1)), index.filter(""));
        assertEquals(Collections.singletonList(APPS.get(1)), index.filter("yt"));
        assertEquals(Collections.singletonList(APPS.get(0)), index.filter("net"));
    }

    @Test
    public void findsWhereTheFocusedAppSitsInTheResults() {
        List<AppEntry> found = AppSearch.filter(APPS, "s");
        int index = AppSearch.focusedIndex("com.spotify", found);
        assertTrue(index >= 0);
        assertEquals("com.spotify", found.get(index).packageName);
    }

    @Test
    public void anAppThatIsNotInTheResultsHasNoIndex() {
        assertEquals(-1, AppSearch.focusedIndex("com.gone", APPS));
        assertEquals(-1, AppSearch.focusedIndex(null, APPS));
        assertEquals(-1, AppSearch.focusedIndex("com.netflix", null));
    }

    @Test
    public void matchesUnderTheTurkishLocale() {
        // Turkish folds "I" to dotless "ı", which must not hide "IMDb" from "i".
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            List<AppEntry> apps = Collections.singletonList(app("com.imdb", "IMDb"));
            List<AppEntry> found = AppSearch.filter(apps, "i");
            assertEquals(1, found.size());
            assertEquals("com.imdb", found.get(0).packageName);
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    public void accentsDoNotGetInTheWay() {
        List<AppEntry> apps = Arrays.asList(app("com.cafe", "Café"), app("com.tele", "Télé Plus"));
        assertEquals("com.cafe", AppSearch.filter(apps, "cafe").get(0).packageName);
        assertEquals("com.tele", AppSearch.filter(apps, "tele").get(0).packageName);
        assertEquals("com.cafe", AppSearch.filter(apps, "CAFÉ").get(0).packageName);
    }

    @Test
    public void tamilAndDevanagariVowelSignsDistinguishNames() {
        AppEntry shortTamil = app("com.tamil.short", "கல்");
        AppEntry longTamil = app("com.tamil.long", "கால்");
        AppEntry shortHindi = app("com.hindi.short", "कल");
        AppEntry longHindi = app("com.hindi.long", "काल");
        AppSearch.Index index = AppSearch.index(
                Arrays.asList(shortTamil, longTamil, shortHindi, longHindi));

        assertEquals(Collections.singletonList(longTamil), index.filter("கால்"));
        assertEquals(Collections.singletonList(shortTamil), index.filter("கல்"));
        assertEquals(Collections.singletonList(longHindi), index.filter("काल"));
        assertEquals(Collections.singletonList(shortHindi), index.filter("कल"));
    }

    @Test
    public void canonicalTamilSpellingsStillMatch() {
        String name = "கௌ";
        String decomposed = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD);
        AppEntry entry = app("com.canonical", name);
        assertEquals(Collections.singletonList(entry),
                AppSearch.filter(Collections.singletonList(entry), decomposed));
    }

    @Test
    public void asciiFastPathMatchesMixedAsciiAndAccentedLabels() {
        AppEntry dulmen = app("com.dulmen", "Dülmen TV");
        AppEntry hbo = app("com.hbo", "HBO-Max");
        AppEntry prime = app("com.prime", "Prime Video");
        AppSearch.Index index = AppSearch.index(Arrays.asList(dulmen, hbo, prime));

        assertEquals(Collections.singletonList(dulmen), index.filter("dulmen"));
        assertEquals(Collections.singletonList(dulmen), index.filter("DÜLMEN"));
        assertEquals(Collections.singletonList(hbo), index.filter("max"));
        assertEquals(Collections.singletonList(prime), index.filter("pv"));
    }
}
