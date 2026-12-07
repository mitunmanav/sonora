package com.mitun.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileDigestTest {
    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void knownSha256VectorsMatch() throws IOException {
        File empty = temp.newFile("empty.bin");
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                FileDigest.sha256(empty, new AtomicBoolean(false)));

        File abc = temp.newFile("abc.txt");
        Files.write(abc.toPath(), "abc".getBytes(StandardCharsets.US_ASCII));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                FileDigest.sha256(abc, new AtomicBoolean(false)));
    }

    @Test
    public void cancelledOrInvalidReturnsNull() throws IOException {
        File f = temp.newFile("data.txt");
        Files.write(f.toPath(), "hello".getBytes(StandardCharsets.UTF_8));
        assertNull(FileDigest.sha256(f, new AtomicBoolean(true)));
        assertNull(FileDigest.sha256(temp.newFolder("dir"), new AtomicBoolean(false)));
        assertNull(FileDigest.sha256(null, null));
    }
}
