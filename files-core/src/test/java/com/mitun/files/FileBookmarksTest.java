package com.mitun.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.util.Collections;
import java.util.List;

public class FileBookmarksTest {
    @Test
    public void parseDeduplicatesAndIgnoresBlankLines() {
        List<File> parsed = FileBookmarks.parse("\n/storage/usb1\n /storage/usb1 \n/sdcard/Movies\n");
        assertEquals(2, parsed.size());
        assertEquals("/storage/usb1", parsed.get(0).getAbsolutePath());
        assertEquals("/sdcard/Movies", parsed.get(1).getAbsolutePath());
    }

    @Test
    public void toggleAndSerializeRoundTrip() {
        File a = new File("/sdcard/Download");
        File b = new File("/sdcard/Movies");
        List<File> list = FileBookmarks.toggle(null, a);
        list = FileBookmarks.toggle(list, b);
        assertTrue(FileBookmarks.contains(list, a));
        assertEquals(2, list.size());

        String serialized = FileBookmarks.serialize(list);
        assertEquals(2, FileBookmarks.parse(serialized).size());

        list = FileBookmarks.toggle(list, a);
        assertFalse(FileBookmarks.contains(list, a));
        assertEquals(1, list.size());
    }
    @Test
    public void roundTripsNewlinesPercentSignsAndTrailingSpaces() {
        File folder = new File("/sdcard/50%0A\nMovies ");
        assertEquals(Collections.singletonList(folder),
                FileBookmarks.parse(FileBookmarks.serialize(Collections.singletonList(folder))));
    }

}
