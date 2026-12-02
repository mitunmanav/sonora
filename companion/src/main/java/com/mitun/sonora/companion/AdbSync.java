package com.mitun.sonora.companion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** ADB sync v1: binary names, bounded directory results and streaming file contents. */
final class AdbSync {
    static final class Entry {
        final String name; final int mode; final long size;
        Entry(String name, int mode, long size) { this.name = name; this.mode = mode; this.size = size; }
        boolean directory() { return (mode & 0170000) == 0040000; }
        boolean regular() { return (mode & 0170000) == 0100000; }
    }
    static List<Entry> list(InputStream in, OutputStream out, String path) throws IOException {
        request(out, "LIST", path.getBytes(StandardCharsets.UTF_8));
        List<Entry> entries = new ArrayList<>();
        while (true) {
            String id = id(in);
            if (id.equals("FAIL")) throw failure(in);
            int mode = integer(in); long size = integer(in) & 0xffffffffL; integer(in); int length = integer(in);
            if (id.equals("DONE")) break;
            if (!id.equals("DENT") || length < 1 || length > 4096) throw new IOException("Invalid folder response");
            byte[] name = read(in, length); String text = new String(name, StandardCharsets.UTF_8);
            if (text.equals(".") || text.equals("..")) continue;
            if (text.indexOf('/') >= 0 || text.indexOf('\0') >= 0) throw new IOException("Invalid filename");
            if (entries.size() >= 1000) throw new IOException("Folder has over 1000 entries. Choose a smaller folder");
            entries.add(new Entry(text, mode, size));
        }
        Collections.sort(entries, (a,b) -> a.directory() != b.directory() ? a.directory() ? -1 : 1 : a.name.compareToIgnoreCase(b.name));
        return entries;
    }
    static long[] stat(InputStream in,OutputStream out,String path) throws IOException {
        request(out,"STAT",path.getBytes(StandardCharsets.UTF_8)); String id=id(in);
        if(id.equals("FAIL")) throw failure(in);
        if(!id.equals("STAT")) throw new IOException("Invalid file metadata");
        return new long[]{integer(in)&0xffffffffL,integer(in)&0xffffffffL,integer(in)&0xffffffffL};
    }
    static long pull(InputStream in, OutputStream out, String path, OutputStream file) throws IOException {
        request(out, "RECV", path.getBytes(StandardCharsets.UTF_8)); long total = 0;
        while (true) {
            String id = id(in); int length = integer(in);
            if (id.equals("DONE")) return total;
            if (id.equals("FAIL")) throw failure(in, length);
            if (!id.equals("DATA") || length < 0 || length > 65536 || (total += length) > 2147483647L)
                throw new IOException("File exceeds supported transfer limits");
            file.write(read(in, length));
        }
    }
    static long push(InputStream in, OutputStream out, String path, InputStream file) throws IOException {
        request(out, "SEND", (path + ",33188").getBytes(StandardCharsets.UTF_8));
        byte[] buffer = new byte[65536]; int count; long total = 0;
        while ((count = file.read(buffer)) != -1) {
            if ((total += count) > 2147483647L) throw new IOException("File exceeds supported transfer limits");
            header(out, "DATA", count); out.write(buffer, 0, count);
        }
        header(out, "DONE", (int)(System.currentTimeMillis() / 1000)); out.flush();
        String id = id(in); int length = integer(in);
        if (id.equals("FAIL")) throw failure(in, length);
        if (!id.equals("OKAY") || length != 0) throw new IOException("TV did not confirm upload");
        return total;
    }
    static void request(OutputStream out, String id, byte[] bytes) throws IOException {
        if (bytes.length > 4096) throw new IOException("Path is too long");
        header(out, id, bytes.length); out.write(bytes); out.flush();
    }
    static void header(OutputStream out, String id, int value) throws IOException {
        out.write(id.getBytes(StandardCharsets.US_ASCII));
        out.write(value); out.write(value >>> 8); out.write(value >>> 16); out.write(value >>> 24);
    }
    private static int integer(InputStream in) throws IOException {
        byte[] b = read(in, 4); return (b[0]&255) | (b[1]&255)<<8 | (b[2]&255)<<16 | (b[3]&255)<<24;
    }
    private static String id(InputStream in) throws IOException { return new String(read(in, 4), StandardCharsets.US_ASCII); }
    private static IOException failure(InputStream in) throws IOException { return failure(in, integer(in)); }
    private static IOException failure(InputStream in, int length) throws IOException {
        if (length < 0 || length > 4096) return new IOException("Invalid TV failure response");
        read(in, length); return new IOException("TV denied file access or the file is unavailable");
    }
    private static byte[] read(InputStream in, int count) throws IOException {
        byte[] result = new byte[count]; new DataInputStream(in).readFully(result); return result;
    }
    private AdbSync() {}
}
