package com.mitun.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileSearchTest {
    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void searchMatchesCaseInsensitivelyAndRespectsHiddenFlag() throws IOException {
        File root = temp.newFolder("drive");
        File sub = new File(root, "Movies");
        assertTrue(sub.mkdir());
        assertTrue(new File(sub, "Inception_1080p.mkv").createNewFile());
        assertTrue(new File(sub, ".hidden_movie.mkv").createNewFile());

        List<FileLogic.Entry> visible = FileSearch.search(root, "MOVIE", false, 20,
                new AtomicBoolean(false));
        assertEquals(1, visible.size());
        assertEquals("Movies", visible.get(0).name);

        List<FileLogic.Entry> withHidden = FileSearch.search(root, "movie", true, 20,
                new AtomicBoolean(false));
        assertEquals(2, withHidden.size());
    }

    @Test
    public void findLargeFilesSortsDescendingAndRespectsThreshold() throws IOException {
        File root = temp.newFolder("storage");
        Files.write(new File(root, "small.bin").toPath(), new byte[10]);
        Files.write(new File(root, "medium.bin").toPath(), new byte[100]);
        Files.write(new File(root, "huge.bin").toPath(), new byte[300]);

        List<FileLogic.Entry> large = FileSearch.findLargeFiles(root, 100L, false, 10,
                new AtomicBoolean(false));
        assertEquals(2, large.size());
        assertEquals("huge.bin", large.get(0).name);
        assertEquals("medium.bin", large.get(1).name);
    }

    @Test
    public void scansLaterFoldersBeforeSelectingTheLargestFile() throws IOException {
        File root = temp.newFolder("scan");
        for (int i = 0; i < 5; i++) {
            Files.write(new File(root, "small-" + i).toPath(), new byte[2]);
        }
        File nested = new File(root, "nested");
        assertTrue(nested.mkdir());
        Files.write(new File(nested, "largest").toPath(), new byte[100]);

        List<FileLogic.Entry> results = FileSearch.findLargeFiles(root, 1, false, 1, null);
        assertEquals(1, results.size());
        assertEquals("largest", results.get(0).name);
    }

    @Test
    public void directoryLinksDoNotPullOtherFoldersIntoTheSearch() throws IOException {
        File root = temp.newFolder("root");
        File outside = temp.newFolder("external");
        assertTrue(new File(outside, "private-match.txt").createNewFile());
        File link = new File(root, "linked");
        try {
            Files.createSymbolicLink(link.toPath(), outside.toPath());
            assertTrue(FileSearch.search(root, "match", true, 10, null).isEmpty());
        } finally {
            Files.deleteIfExists(link.toPath());
        }
    }

    @Test
    public void cancellationAndBlankQueryReturnEmpty() throws IOException {
        File root = temp.newFolder("emptysearch");
        assertTrue(new File(root, "match.txt").createNewFile());
        assertTrue(FileSearch.search(root, "   ", false, 10, null).isEmpty());
        assertTrue(FileSearch.search(root, "match", false, 10, new AtomicBoolean(true)).isEmpty());
    }
}
