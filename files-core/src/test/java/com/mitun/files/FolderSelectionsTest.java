package com.mitun.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class FolderSelectionsTest {
    private final File downloads = new File("Downloads");
    private final List<FileLogic.Entry> entries = Arrays.asList(entry("first.txt"), entry("last.txt"));

    private FileLogic.Entry entry(String name) {
        return new FileLogic.Entry(new File(downloads, name), name, false, 0, 0);
    }

    @Test
    public void explicitSelectionWinsOverTheRememberedItem() {
        FolderSelections selection = new FolderSelections();
        selection.remember(downloads, "last.txt");

        assertEquals(0, selection.position(downloads, "first.txt", entries));
        assertEquals(1, selection.position(downloads, null, entries));
    }

    @Test
    public void aRemovedOrHiddenItemFallsBackToTheFirstVisibleItem() {
        FolderSelections selection = new FolderSelections();
        selection.remember(downloads, "gone.txt");

        assertEquals(0, selection.position(downloads, null, entries));
        assertEquals(-1, selection.position(downloads, null, java.util.Collections.emptyList()));
    }

    @Test
    public void visitingManyFoldersKeepsRecentlyUsedSelectionsOnly() {
        FolderSelections selection = new FolderSelections();
        selection.remember(downloads, "last.txt");
        for (int i = 0; i < 63; i++) {
            selection.remember(new File("dir" + i), "first.txt");
        }
        assertEquals(1, selection.position(downloads, null, entries));
        selection.remember(new File("new"), "first.txt");

        Map<String, String> saved = selection.snapshot();
        assertEquals(64, saved.size());
        assertFalse(saved.containsKey("dir0"));
        assertEquals("last.txt", saved.get(downloads.getPath()));
    }

    @Test
    public void savedStateIsIndependentAndIgnoresInvalidEntries() {
        Map<Object, Object> state = new LinkedHashMap<>();
        state.put(downloads.getPath(), "last.txt");
        state.put("bad", 42);
        state.put(7, "invalid");
        state.put("empty", null);
        FolderSelections selection = new FolderSelections();
        selection.restore(state);
        Map<String, String> old = selection.snapshot();
        selection.remember(downloads, "first.txt");

        assertEquals(1, old.size());
        assertEquals("last.txt", old.get(downloads.getPath()));
        assertNull(selection.snapshot().get("bad"));
        assertEquals(0, selection.position(downloads, null, entries));
    }
}
