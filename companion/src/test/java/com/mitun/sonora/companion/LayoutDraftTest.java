package com.mitun.sonora.companion;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class LayoutDraftTest {
    @Test public void editsAreAPreviewAndFavouritesKeepTheirOwnOrder() {
        List<String> installed=Arrays.asList("app.one","app.two","app.three");
        LayoutDraft draft=new LayoutDraft(installed,"app.one\napp.two\napp.three","app.two",Collections.emptyList());
        assertEquals(Arrays.asList("app.two","app.one","app.three"),draft.rows());
        draft.move("app.three",-1); assertEquals(Arrays.asList("app.two","app.three","app.one"),draft.rows());
        draft.favourite("app.one"); draft.move("app.one",-1);
        assertEquals(Arrays.asList("app.one","app.two","app.three"),draft.rows());
        draft.hide("app.two"); assertTrue(draft.isHidden("app.two"));
        assertEquals(Arrays.asList("app.one","app.two","app.three"),installed);
    }

    @Test
    public void unavailableAppsStayInSavedPreferencesButNotInEditableRows() {
        LayoutDraft draft = new LayoutDraft(Arrays.asList("app.one", "app.two"),
                "app.gone\napp.one\napp.two", "app.gone", Collections.singleton("app.gone"));

        assertEquals(Arrays.asList("app.one", "app.two"), draft.rows());
        draft.move("app.two", -1);
        draft.favourite("app.gone");
        draft.hide("app.gone");
        assertEquals(Arrays.asList("app.two", "app.one"), draft.rows());
        assertEquals("app.gone\napp.two\napp.one", draft.savedOrder());
        assertEquals("app.gone", draft.savedFavourites());
        assertEquals(Collections.singleton("app.gone"), draft.savedHidden());
    }

    @Test
    public void duplicateInventoryEntriesDoNotCreateDuplicateRows() {
        LayoutDraft draft = new LayoutDraft(Arrays.asList("app.one", "app.one", "app.two"),
                "app.one\napp.one", "app.one\napp.one", Collections.emptyList());
        assertEquals(Arrays.asList("app.one", "app.two"), draft.rows());
        assertEquals("app.one", draft.savedFavourites());
    }
}
