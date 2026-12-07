package com.mitun.files;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** ZIP jobs own their output and remove it when the job does not finish. */
public final class ZipOps {
    private static final int BUFFER_SIZE = 64 * 1024;
    private static final int MAX_ENTRIES = 20_000;
    private static final int MAX_DEPTH = 64;
    private static final long MAX_BYTES = 8L * 1024 * 1024 * 1024;

    private ZipOps() {
    }

    private static final class SourceEntry {
        final File file;
        final String name;
        final boolean directory;

        SourceEntry(File file, String name, boolean directory) {
            this.file = file;
            this.name = name;
            this.directory = directory;
        }
    }

    public static FileOps.Result compress(List<File> sources, File destZip,
                                          AtomicBoolean cancel, FileOps.Progress progress) {
        FileOps.Result result = new FileOps.Result();
        if (sources == null || sources.isEmpty() || destZip == null) {
            result.fail("Nothing to compress.");
            return result;
        }
        boolean owned = false;
        boolean completed = false;
        try {
            checkCancelled(cancel);
            List<SourceEntry> entries = new ArrayList<>();
            long total = 0;
            for (File source : sources) {
                if (source == null) throw new IOException("An archive source is missing.");
                total += collect(source, source.getName(), entries, 1, cancel);
                checkSize(total);
            }
            if (!(owned = destZip.createNewFile())) {
                throw new IOException("The archive name is already in use.");
            }
            byte[] buffer = new byte[BUFFER_SIZE];
            long done = 0;
            try (ZipOutputStream out = new ZipOutputStream(
                    new BufferedOutputStream(new FileOutputStream(destZip), BUFFER_SIZE))) {
                for (SourceEntry entry : entries) {
                    checkCancelled(cancel);
                    out.putNextEntry(new ZipEntry(entry.name));
                    if (!entry.directory) {
                        if (FileLogic.isLink(entry.file) || !entry.file.isFile()) {
                            throw new IOException("An archive source changed.");
                        }
                        try (InputStream in = new FileInputStream(entry.file)) {
                            int read;
                            while ((read = in.read(buffer)) != -1) {
                                checkCancelled(cancel);
                                checkSize(done + read);
                                out.write(buffer, 0, read);
                                done += read;
                                if (progress != null) progress.onProgress(done, total, entry.file.getName());
                            }
                        }
                        result.done++;
                    }
                    out.closeEntry();
                }
            }
            checkCancelled(cancel);
            completed = true;
        } catch (Cancelled ignored) {
            result.cancelled = true;
        } catch (IOException | SecurityException error) {
            result.fail(error instanceof SecurityException ? "Compression was denied." : error.getMessage());
        } finally {
            if (owned && !completed) cleanUp(destZip, result);
        }
        return result;
    }

    private static long collect(File file, String name, List<SourceEntry> entries, int depth,
                                AtomicBoolean cancel) throws IOException {
        checkCancelled(cancel);
        if (depth > MAX_DEPTH || entries.size() >= MAX_ENTRIES) {
            throw new IOException("The archive has too many entries or nested folders.");
        }
        if (FileLogic.isLink(file) || name.isEmpty() || name.indexOf('\\') >= 0) {
            throw new IOException("The archive contains an unsupported source.");
        }
        if (!file.isDirectory()) {
            if (!file.isFile()) throw new IOException("An archive source could not be read.");
            entries.add(new SourceEntry(file, name, false));
            return file.length();
        }
        entries.add(new SourceEntry(file, name + "/", true));
        File[] children = file.listFiles();
        if (children == null) throw new IOException("An archive folder could not be read.");
        long total = 0;
        for (File child : children) {
            total += collect(child, name + "/" + child.getName(), entries, depth + 1, cancel);
            checkSize(total);
        }
        return total;
    }

    public static FileOps.Result extract(File zipFile, File targetDir,
                                         AtomicBoolean cancel, FileOps.Progress progress) {
        FileOps.Result result = new FileOps.Result();
        if (zipFile == null || !zipFile.isFile() || targetDir == null) {
            result.fail("Archive cannot be opened.");
            return result;
        }
        boolean owned = false;
        boolean completed = false;
        try {
            checkCancelled(cancel);
            try (ZipFile archive = new ZipFile(zipFile)) {
                long total = expandedSize(archive, cancel);
                checkCancelled(cancel);
                if (!(owned = targetDir.mkdir())) {
                    throw new IOException("Could not create a new extraction folder.");
                }
                String root = targetDir.getCanonicalPath() + File.separator;
                byte[] buffer = new byte[BUFFER_SIZE];
                long done = 0;
                Enumeration<? extends ZipEntry> entries = archive.entries();
                while (entries.hasMoreElements()) {
                    checkCancelled(cancel);
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();
                    int depth = 1;
                    for (int i = 0; i < name.length() - 1; i++) {
                        if (name.charAt(i) == '/') depth++;
                    }
                    File output = new File(targetDir, name);
                    if (name.isEmpty() || name.startsWith("/") || name.indexOf('\\') >= 0
                            || depth > MAX_DEPTH || !output.getCanonicalPath().startsWith(root)) {
                        throw new IOException("The archive contains an unsafe or deeply nested path.");
                    }
                    if (entry.isDirectory()) {
                        ensureDirectory(output);
                    } else {
                        ensureDirectory(output.getParentFile());
                        if (!output.createNewFile()) {
                            throw new IOException("The archive contains conflicting entries.");
                        }
                        CRC32 crc = new CRC32();
                        long size = 0;
                        try (InputStream in = new BufferedInputStream(archive.getInputStream(entry));
                             BufferedOutputStream out = new BufferedOutputStream(
                                     new FileOutputStream(output), BUFFER_SIZE)) {
                            int read;
                            while ((read = in.read(buffer)) != -1) {
                                checkCancelled(cancel);
                                size += read;
                                if (size > entry.getSize()) {
                                    throw new IOException("An archive entry exceeds its declared size.");
                                }
                                out.write(buffer, 0, read);
                                crc.update(buffer, 0, read);
                                done += read;
                                if (progress != null) progress.onProgress(done, total, output.getName());
                            }
                        }
                        if (size != entry.getSize() || crc.getValue() != entry.getCrc()) {
                            throw new IOException("An archive entry is damaged.");
                        }
                        result.done++;
                    }
                }
            }
            checkCancelled(cancel);
            completed = true;
        } catch (Cancelled ignored) {
            result.cancelled = true;
        } catch (IOException | SecurityException error) {
            result.fail(error instanceof SecurityException ? "Extraction was denied." : error.getMessage());
        } finally {
            if (owned && !completed) cleanUp(targetDir, result);
        }
        return result;
    }

    private static long expandedSize(ZipFile archive, AtomicBoolean cancel) throws IOException {
        if (archive.size() > MAX_ENTRIES) throw new IOException("The archive has too many entries.");
        long total = 0;
        Enumeration<? extends ZipEntry> entries = archive.entries();
        while (entries.hasMoreElements()) {
            checkCancelled(cancel);
            long size = entries.nextElement().getSize();
            if (size < 0 || size > MAX_BYTES - total) {
                throw new IOException("The archive is too large to extract.");
            }
            total += size;
        }
        return total;
    }

    private static void ensureDirectory(File dir) throws IOException {
        if (FileLogic.isLink(dir) || (!dir.isDirectory() && !dir.mkdirs())) {
            throw new IOException("Could not create an archive folder.");
        }
    }

    private static void checkSize(long total) throws IOException {
        if (total < 0 || total > MAX_BYTES) throw new IOException("The archive is too large.");
    }

    private static final class Cancelled extends IOException {
    }

    private static void checkCancelled(AtomicBoolean cancel) throws Cancelled {
        if (cancel != null && cancel.get()) throw new Cancelled();
    }

    private static void cleanUp(File output, FileOps.Result result) {
        result.done = 0;
        try {
            FileOps.Result deletion = FileOps.delete(
                    Collections.singletonList(output), new AtomicBoolean(), null);
            if (deletion.failed == 0) return;
        } catch (SecurityException ignored) {
        }
        result.fail("An incomplete archive output could not be removed.");
        result.problem = "An incomplete archive output could not be removed.";
    }
}
