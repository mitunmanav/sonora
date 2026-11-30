package com.mitun.sonora.ui;

import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class WallpaperLoaderTest {
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0,
            TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    private final ConcurrentLinkedQueue<Runnable> deliveries = new ConcurrentLinkedQueue<>();
    private final List<WallpaperLoader.Result> results = new ArrayList<>();
    private final List<Throwable> errors = new ArrayList<>();
    private WallpaperLoader loader;

    @After public void close() throws Exception {
        if (loader != null) loader.close();
        worker.shutdownNow();
        assertTrue("worker stopped", worker.awaitTermination(5, TimeUnit.SECONDS));
    }

    private WallpaperLoader.Listener listener() {
        return new WallpaperLoader.Listener() {
            @Override public void onBlur(android.graphics.Bitmap blur) { }
            @Override public void onLoaded(WallpaperLoader.Result result) { results.add(result); }
        };
    }

    private void load(int index) { loader.load(index, null, 1920 + index, 1080, 0, listener()); }
    private void drain() { Runnable next; while ((next = deliveries.poll()) != null) next.run(); }
    private void settled() throws Exception { worker.submit(() -> { }).get(5, TimeUnit.SECONDS); }

    @Test public void newerRequestRejectsAlreadyQueuedDelivery() throws Exception {
        WallpaperLoader.Result first = new WallpaperLoader.Result(null, null, null);
        WallpaperLoader.Result second = new WallpaperLoader.Result(null, null, null);
        loader = new WallpaperLoader(worker, deliveries::add,
                (request, preview) -> request.index == 0 ? first : second, errors::add);
        load(0); settled();
        load(1); settled(); drain();
        assertEquals(1, results.size());
        assertSame(second, results.get(0));
    }

    @Test public void releaseRejectsQueuedDeliveryAndAllowsSameRequestAgain() throws Exception {
        AtomicInteger decodes = new AtomicInteger();
        loader = new WallpaperLoader(worker, deliveries::add, (request, preview) -> {
            decodes.incrementAndGet(); return new WallpaperLoader.Result(null, null, null);
        }, errors::add);
        load(0); settled(); loader.release(); drain();
        assertTrue(results.isEmpty());
        load(0); settled(); drain();
        assertEquals(2, decodes.get());
        assertEquals(1, results.size());
    }

    @Test public void failedDecodeCanRetrySameKey() throws Exception {
        AtomicInteger decodes = new AtomicInteger();
        loader = new WallpaperLoader(worker, deliveries::add, (request, preview) -> {
            if (decodes.incrementAndGet() == 1) throw new IllegalStateException("private URI");
            return new WallpaperLoader.Result(null, null, null);
        }, errors::add);
        load(0); settled(); drain();
        assertEquals(1, errors.size());
        load(0); settled(); drain();
        assertEquals(2, decodes.get());
        assertEquals(2, results.size());
    }

    @Test public void duplicateInFlightRequestIsNotDecodedTwice() throws Exception {
        CountDownLatch entered = new CountDownLatch(1), release = new CountDownLatch(1);
        AtomicInteger decodes = new AtomicInteger();
        loader = new WallpaperLoader(worker, deliveries::add, (request, preview) -> {
            decodes.incrementAndGet(); entered.countDown();
            if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("decode not released");
            return new WallpaperLoader.Result(null, null, null);
        }, errors::add);
        try {
            load(0); assertTrue(entered.await(5, TimeUnit.SECONDS)); load(0);
            assertTrue(worker.getQueue().isEmpty());
        } finally { release.countDown(); }
        settled(); drain();
        assertEquals(1, decodes.get());
        assertEquals(1, results.size());
    }

    @Test public void rapidChangesKeepOnlyLatestPendingDecode() throws Exception {
        CountDownLatch entered = new CountDownLatch(1), release = new CountDownLatch(1);
        List<Integer> decoded = java.util.Collections.synchronizedList(new ArrayList<>());
        loader = new WallpaperLoader(worker, deliveries::add, (request, preview) -> {
            decoded.add(request.index);
            if (request.index == 0) {
                entered.countDown();
                for (;;) {
                    try {
                        if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("decode not released");
                        break;
                    } catch (InterruptedException ignored) { /* Simulate a native decoder finishing late. */ }
                }
            }
            return new WallpaperLoader.Result(null, null, null);
        }, errors::add);
        try {
            load(0); assertTrue(entered.await(5, TimeUnit.SECONDS));
            for (int i = 1; i <= 100; i++) load(i);
            assertEquals(1, worker.getQueue().size());
        } finally { release.countDown(); }
        settled(); drain();
        assertEquals(java.util.Arrays.asList(0, 100), decoded);
        assertEquals(1, results.size());
        assertTrue(errors.isEmpty());
    }

    @Test public void closeRejectsQueuedAndNewRequests() throws Exception {
        loader = new WallpaperLoader(worker, deliveries::add,
                (request, preview) -> new WallpaperLoader.Result(null, null, null), errors::add);
        load(0); settled(); loader.close(); load(1); drain();
        assertTrue(results.isEmpty());
        assertTrue(worker.isShutdown());
    }

    @Test public void obsoletePreviewIsRejectedAtPublication() throws Exception {
        AtomicInteger previews = new AtomicInteger();
        loader = new WallpaperLoader(worker, deliveries::add, (request, preview) -> {
            preview.accept(null);
            return new WallpaperLoader.Result(null, null, null);
        }, errors::add);
        loader.load(0, null, 1920, 1080, 0, new WallpaperLoader.Listener() {
            @Override public void onBlur(android.graphics.Bitmap blur) { previews.incrementAndGet(); }
            @Override public void onLoaded(WallpaperLoader.Result result) { results.add(result); }
        });
        settled(); loader.release(); drain();
        assertEquals(0, previews.get());
        assertTrue(results.isEmpty());
    }

    @Test public void rejectedSubmissionDoesNotLeaveRequestStuck() {
        loader = new WallpaperLoader(worker, deliveries::add,
                (request, preview) -> new WallpaperLoader.Result(null, null, null), errors::add);
        worker.shutdown();
        load(0); load(0);
        assertEquals(2, errors.size());
        assertTrue(results.isEmpty());
    }
}
