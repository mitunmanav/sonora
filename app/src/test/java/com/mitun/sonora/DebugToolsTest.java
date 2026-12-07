package com.mitun.sonora;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Contract tests for {@link DebugTools.EventLog}: bounded FIFO eviction,
 * sanitization, dumpsys formatting, and thread safety.
 */
public class DebugToolsTest {

    @Test
    public void rejectsNonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new DebugTools.EventLog(0));
        assertThrows(IllegalArgumentException.class, () -> new DebugTools.EventLog(-4));
    }

    @Test
    public void evictsOldestEntriesFifoWhenCapacityIsExceeded() {
        // Arrange
        DebugTools.EventLog log = new DebugTools.EventLog(3);

        // Act
        log.record(10L, "home", "create", "first");
        log.record(20L, "home", "resume", "second");
        log.record(30L, "tools", "open", "third");
        log.record(40L, "home", "trim", "fourth");

        // Assert
        List<DebugTools.Entry> entries = log.snapshot();
        assertEquals(3, entries.size());
        assertEquals("second", entries.get(0).detail);
        assertEquals("third", entries.get(1).detail);
        assertEquals("fourth", entries.get(2).detail);
        assertEquals(20L, entries.get(0).uptimeMs);
        assertEquals(40L, entries.get(2).uptimeMs);
    }

    @Test
    public void sanitizesNullsNewlinesAndOverlongDetails() {
        DebugTools.EventLog log = new DebugTools.EventLog(4);
        StringBuilder longDetail = new StringBuilder();
        for (int i = 0; i < 140; i++) {
            longDetail.append('a');
        }

        log.record(-5L, null, "  ", "line1\nline2\rline3");
        log.record(5L, "tools", "open", longDetail.toString());

        List<DebugTools.Entry> entries = log.snapshot();
        assertEquals(2, entries.size());
        assertEquals(0L, entries.get(0).uptimeMs);
        assertEquals("app", entries.get(0).category);
        assertEquals("event", entries.get(0).event);
        assertEquals("line1 line2 line3", entries.get(0).detail);
        assertEquals(96, entries.get(1).detail.length());
    }

    @Test
    public void dumpFormatsPrefixAndEventsAndClearResetsState() {
        DebugTools.EventLog log = new DebugTools.EventLog(4);
        log.record(123L, "home", "create", "tier=0");
        log.record(456L, "tools", "open", "");

        StringWriter raw = new StringWriter();
        log.dump("  ", new PrintWriter(raw));
        String output = raw.toString();

        assertTrue(output.contains("  Recent events (2/4):"));
        assertTrue(output.contains("    [+123ms] home/create: tier=0"));
        assertTrue(output.contains("    [+456ms] tools/open"));
        assertFalse(output.contains("tools/open:"));

        log.clear();
        assertEquals(0, log.size());
        assertTrue(log.snapshot().isEmpty());
    }

    @Test
    public void concurrentWritersMaintainBoundedRingIntegrity() throws Exception {
        DebugTools.EventLog log = new DebugTools.EventLog(32);
        int threads = 4;
        int perThread = 50;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        for (int t = 0; t < threads; t++) {
            final int workerId = t;
            new Thread(() -> {
                try {
                    start.await(2, TimeUnit.SECONDS);
                    for (int i = 0; i < perThread; i++) {
                        log.record(i, "w" + workerId, "tick", "n=" + i);
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }

        start.countDown();
        assertTrue("workers did not finish in time", done.await(5, TimeUnit.SECONDS));
        assertEquals(32, log.size());
        assertEquals(32, log.snapshot().size());
    }
}
