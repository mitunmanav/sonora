package com.mitun.files;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Computes streamed SHA-256 digests off the UI thread with cancellation support. */
public final class FileDigest {
    private static final int BUFFER_SIZE = 64 * 1024;
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private FileDigest() {
    }

    /** Returns the lowercase 64-char SHA-256 hex digest, or null if invalid, unreadable, or cancelled. */
    public static String sha256(File file, AtomicBoolean cancel) {
        if (file == null || (cancel != null && cancel.get()) || !file.isFile()) {
            return null;
        }
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
        byte[] buffer = new byte[BUFFER_SIZE];
        try (FileInputStream in = new FileInputStream(file)) {
            int read;
            while ((read = in.read(buffer)) > 0) {
                if (cancel != null && cancel.get()) {
                    return null;
                }
                digest.update(buffer, 0, read);
            }
            if (cancel != null && cancel.get()) {
                return null;
            }
            byte[] hash = digest.digest();
            char[] out = new char[hash.length * 2];
            for (int i = 0; i < hash.length; i++) {
                int v = hash[i] & 0xFF;
                out[i * 2] = HEX[v >>> 4];
                out[i * 2 + 1] = HEX[v & 0x0F];
            }
            return new String(out);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }
}
