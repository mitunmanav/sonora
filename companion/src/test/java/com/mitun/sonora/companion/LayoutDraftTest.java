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
        draft.hide("app.two"); assertTrue(draft.hidden.contains("app.two"));
        assertEquals(Arrays.asList("app.one","app.two","app.three"),installed);
    }
}
