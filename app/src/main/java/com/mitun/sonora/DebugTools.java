package com.mitun.sonora;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.StrictMode;
import android.os.SystemClock;
import android.os.Trace;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Lightweight, zero-dependency runtime diagnostics for Sonora.
 *
 * Keeps a bounded in-memory ring buffer of sanitized lifecycle/routing events
 * (never paths, URIs, cookies, or PINs) exposed via {@code adb shell dumpsys activity},
 * installs {@link StrictMode} strictly on debuggable builds, and provides an
 * {@link AutoCloseable} {@link Trace} section wrapper.
 */
public final class DebugTools {
    public static final int DEFAULT_CAPACITY = 64;

    private static final AtomicBoolean strictInstalled = new AtomicBoolean(false);
    private static final EventLog GLOBAL = new EventLog(DEFAULT_CAPACITY);

    /** A single sanitized diagnostic event. */
    public static final class Entry {
        public final long uptimeMs;
        public final String category;
        public final String event;
        public final String detail;

        Entry(long uptimeMs, String category, String event, String detail) {
            this.uptimeMs = uptimeMs;
            this.category = category;
            this.event = event;
            this.detail = detail;
        }

        public String format() {
            if (detail.isEmpty()) {
                return String.format(Locale.US, "[+%dms] %s/%s", uptimeMs, category, event);
            }
            return String.format(Locale.US, "[+%dms] %s/%s: %s", uptimeMs, category, event, detail);
        }
    }

    /**
     * Thread-safe, fixed-capacity FIFO ring buffer for structured debugging events.
     * Pure Java so it can be unit-tested directly on the JVM.
     */
    public static final class EventLog {
        private final Entry[] ring;
        private int head;
        private int size;

        public EventLog(int capacity) {
            if (capacity <= 0) {
                throw new IllegalArgumentException("capacity must be positive");
            }
            this.ring = new Entry[capacity];
        }

        public synchronized void record(long uptimeMs, String category, String event, String detail) {
            String safeCat = sanitize(category, "app");
            String safeEvent = sanitize(event, "event");
            String safeDetail = detail == null ? "" : truncate(detail.replace('\n', ' ').replace('\r', ' '), 96);
            int slot = (head + size) % ring.length;
            if (size == ring.length) {
                head = (head + 1) % ring.length;
            } else {
                size++;
            }
            ring[slot] = new Entry(Math.max(0L, uptimeMs), safeCat, safeEvent, safeDetail);
        }

        public synchronized List<Entry> snapshot() {
            List<Entry> out = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                out.add(ring[(head + i) % ring.length]);
            }
            return out;
        }

        public synchronized int size() {
            return size;
        }

        public int capacity() {
            return ring.length;
        }

        public synchronized void clear() {
            for (int i = 0; i < ring.length; i++) {
                ring[i] = null;
            }
            head = 0;
            size = 0;
        }

        public void dump(String prefix, PrintWriter writer) {
            if (writer == null) {
                return;
            }
            String p = prefix == null ? "" : prefix;
            List<Entry> items = snapshot();
            writer.println(p + "Recent events (" + items.size() + "/" + ring.length + "):");
            for (Entry entry : items) {
                writer.println(p + "  " + entry.format());
            }
        }
    }

    /** AutoCloseable Trace section for try-with-resources profiling. */
    public static final class TraceScope implements AutoCloseable {
        TraceScope(String section) {
            Trace.beginSection(section);
        }

        @Override
        public void close() {
            Trace.endSection();
        }
    }

    /** Enables StrictMode logging once per process, strictly on debuggable builds. */
    public static void installStrictMode(Context context) {
        if (context == null || !strictInstalled.compareAndSet(false, true)) {
            return;
        }
        ApplicationInfo info = context.getApplicationInfo();
        if (info == null || (info.flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0) {
            return;
        }
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                .detectNetwork()
                .detectCustomSlowCalls()
                .penaltyLog()
                .build());
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build());
        record("debug", "strict_mode", "enabled");
    }

    /** Records a sanitized event into the process-wide diagnostic ring buffer. */
    public static void record(String category, String event, String detail) {
        long now;
        try {
            now = SystemClock.uptimeMillis();
        } catch (RuntimeException ignored) {
            // Pure JVM unit tests without Android stubs.
            now = 0L;
        }
        GLOBAL.record(now, category, event, detail);
    }

    /** Begins an Android system trace section closed automatically by try-with-resources. */
    public static TraceScope trace(String section) {
        return new TraceScope(section);
    }

    /** Writes the process-wide event ring buffer to a dumpsys PrintWriter. */
    public static void dump(String prefix, PrintWriter writer) {
        GLOBAL.dump(prefix, writer);
    }

    static EventLog globalLog() {
        return GLOBAL;
    }

    private static String sanitize(String value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String trimmed = value.trim().replace('\n', ' ').replace('\r', ' ');
        return trimmed.isEmpty() ? fallback : truncate(trimmed, 32);
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    private DebugTools() {
    }
}
