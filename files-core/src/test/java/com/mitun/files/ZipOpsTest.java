package com.mitun.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipOpsTest {
    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void compressAndExtractRoundTripPreservesFilesAndFolders() throws IOException {
        File root = temp.newFolder("src");
        File sub = new File(root, "nested");
        assertTrue(sub.mkdir());
        File emptyDir = new File(root, "empty");
        assertTrue(emptyDir.mkdir());
        File file = new File(sub, "hello.txt");
        Files.write(file.toPath(), "sonora-tv".getBytes(StandardCharsets.UTF_8));

        File zip = new File(temp.getRoot(), "bundle.zip");
        FileOps.Result compressed = ZipOps.compress(Collections.singletonList(root), zip,
                new AtomicBoolean(false), null);
        assertEquals(0, compressed.failed);
        assertFalse(compressed.cancelled);
        assertTrue(zip.isFile());

        File out = new File(temp.getRoot(), "out");
        FileOps.Result extracted = ZipOps.extract(zip, out, new AtomicBoolean(false), null);
        assertEquals(0, extracted.failed);
        assertFalse(extracted.cancelled);

        File extractedFile = new File(out, "src/nested/hello.txt");
        assertTrue(extractedFile.isFile());
        assertEquals("sonora-tv", new String(Files.readAllBytes(extractedFile.toPath()),
                StandardCharsets.UTF_8));
        assertTrue(new File(out, "src/empty").isDirectory());
    }

    @Test
    public void extractBlocksZipSlipTraversal() throws IOException {
        File evilZip = temp.newFile("evil.zip");
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(evilZip))) {
            zos.putNextEntry(new ZipEntry("first.txt"));
            zos.write(1);
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("../../outside.txt"));
            zos.write("pwned".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        File target = new File(temp.getRoot(), "safe");
        FileOps.Result result = ZipOps.extract(evilZip, target, new AtomicBoolean(false), null);
        assertTrue(result.failed > 0);
        assertFalse(target.exists());
        assertFalse(new File(temp.getRoot(), "outside.txt").exists());
    }

    @Test
    public void cancelledCompressDeletesIncompleteArchive() throws IOException {
        File src = temp.newFolder("data");
        Files.write(new File(src, "a.bin").toPath(), new byte[1024]);
        File dest = new File(temp.getRoot(), "cancelled.zip");
        AtomicBoolean cancel = new AtomicBoolean(true);

        FileOps.Result result = ZipOps.compress(Collections.singletonList(src), dest, cancel, null);
        assertTrue(result.cancelled);
        assertFalse(dest.exists());
    }

    @Test
    public void compressSkipsSelfWhenDestinationInsideSource() throws IOException {
        File src = temp.newFolder("self");
        Files.write(new File(src, "note.txt").toPath(), "ok".getBytes(StandardCharsets.UTF_8));
        File dest = new File(src, "inside.zip");

        FileOps.Result result = ZipOps.compress(Collections.singletonList(src), dest,
                new AtomicBoolean(false), null);
        assertEquals(0, result.failed);
        assertEquals(1, result.done);
        assertTrue(dest.isFile());
    }

    @Test
    public void preservesExistingArchivesAndExtractionFolders() throws IOException {
        File source = temp.newFile("input.txt");
        File existing = temp.newFile("existing.zip");
        Files.write(existing.toPath(), new byte[]{42});
        FileOps.Result collided = ZipOps.compress(Collections.singletonList(source), existing, null, null);
        assertTrue(collided.failed > 0);
        assertEquals(42, Files.readAllBytes(existing.toPath())[0]);

        File archive = new File(temp.getRoot(), "new.zip");
        assertEquals(0, ZipOps.compress(Collections.singletonList(source), archive, null, null).failed);
        File folder = temp.newFolder("existing-folder");
        File keep = new File(folder, "input.txt");
        Files.write(keep.toPath(), new byte[]{26});
        assertTrue(ZipOps.extract(archive, folder, null, null).failed > 0);
        assertEquals(26, Files.readAllBytes(keep.toPath())[0]);
    }

    @Test
    public void extractionCancellationRemovesPartialOutput() throws IOException {
        File source = temp.newFile("payload.bin");
        Files.write(source.toPath(), new byte[100_000]);
        File archive = new File(temp.getRoot(), "new.zip");
        assertEquals(0, ZipOps.compress(Collections.singletonList(source), archive, null, null).failed);
        File output = new File(temp.getRoot(), "output");
        AtomicBoolean stop = new AtomicBoolean();

        FileOps.Result result = ZipOps.extract(archive, output, stop, (done, total, name) -> stop.set(true));

        assertTrue(result.cancelled);
        assertEquals(0, result.failed);
        assertEquals(0, result.done);
        assertFalse(output.exists());
    }

    @Test
    public void invalidZipDoesNotCreateOutput() throws IOException {
        File archive = temp.newFile("not-a-zip.zip");
        Files.write(archive.toPath(), new byte[]{1, 2, 3});
        File output = new File(temp.getRoot(), "output");
        assertTrue(ZipOps.extract(archive, output, null, null).failed > 0);
        assertFalse(output.exists());
    }

    @Test
    public void invalidInputsFailCleanly() {
        FileOps.Result r1 = ZipOps.compress(Collections.emptyList(), null, null, null);
        assertTrue(r1.failed > 0);
        FileOps.Result r2 = ZipOps.extract(new File("/nonexistent/file.zip"), temp.getRoot(), null, null);
        assertTrue(r2.failed > 0);
    }
}
