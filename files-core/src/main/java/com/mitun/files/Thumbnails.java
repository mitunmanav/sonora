package com.mitun.files;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.util.LruCache;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Decodes grid thumbnails off the screen and owns their cache and worker.
 * Rows are touched only on the caller's main thread: a binding holds a weak
 * reference to its cell, and rebinding cancels the older request. A clear or
 * close changes the generation, so a decode already running cannot refill the
 * cache or write into a recycled row after it returns.
 */
final class Thumbnails {
    private static final int CACHE_BYTES = 6 * 1024 * 1024;
    private static final String DECODE = "thumbnail.decode";

    /** One row's outstanding decode. Only the cancelled flag crosses threads. */
    private static final class Binding {
        final WeakReference<ItemCell> cell;
        final FileLogic.Entry entry;
        final String key;
        volatile boolean cancelled;

        Binding(ItemCell cell, FileLogic.Entry entry, String key) {
            this.cell = new WeakReference<>(cell);
            this.entry = entry;
            this.key = key;
        }

        void cancel() {
            cancelled = true;
        }
    }

    private final Executor publication;
    private final Executor worker;
    private final ExecutorService ownedWorker;
    private final int side;
    private final boolean low;
    /** Main-thread only: the one outstanding binding per row. */
    private final WeakHashMap<ItemCell, Binding> bindings = new WeakHashMap<>();
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(CACHE_BYTES) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private volatile long generation;
    private volatile boolean closed;

    /** sidePx is the host's 62 dp, measured where the resources live. */
    Thumbnails(Executor publication, int sidePx, boolean low) {
        this.publication = publication;
        this.ownedWorker = newWorker();
        this.worker = ownedWorker;
        this.side = sidePx;
        this.low = low;
    }

    /** A caller-supplied worker, for checks that must hold a decode. Not owned here. */
    Thumbnails(Executor publication, Executor worker, int sidePx, boolean low) {
        this.publication = publication;
        this.ownedWorker = null;
        this.worker = worker;
        this.side = sidePx;
        this.low = low;
    }

    private static ExecutorService newWorker() {
        return Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "files-thumbs");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        });
    }

    /** Called on the main thread. Shows a cached picture or asks for one. */
    void bind(ItemCell cell, FileLogic.Entry entry, boolean grid) {
        cancel(cell);
        if (closed || !grid || low || entry == null || entry.kind != FileLogic.IMAGE) {
            return;
        }
        final String key = entry.file.getPath() + "@" + entry.modified;
        Bitmap cached = cache.get(key);
        if (cached != null) {
            cell.setThumb(cached);
            return;
        }
        final Binding binding = new Binding(cell, entry, key);
        bindings.put(cell, binding);
        final long ticket = generation;
        try {
            worker.execute(() -> {
                if (binding.cancelled || closed || ticket != generation) {
                    // Recycled, released, or the cache was cleared while decoding.
                    return;
                }
                final Bitmap bitmap = decode(entry.file, side);
                if (bitmap == null) {
                    // An undecodable picture is an expected miss, not a failure.
                    return;
                }
                try {
                    publication.execute(() -> publish(ticket, binding, bitmap));
                } catch (RejectedExecutionException ignored) {
                    // The window is closing.
                }
            });
        } catch (RejectedExecutionException ignored) {
            cancel(cell);
        }
    }

    /** Main thread only: the weak cell may be gone, or bound to a different row. */
    private void publish(long ticket, Binding binding, Bitmap bitmap) {
        if (closed || ticket != generation || binding.cancelled) {
            return;
        }
        cache.put(binding.key, bitmap);
        ItemCell cell = binding.cell.get();
        if (cell != null && cell.entry() == binding.entry) {
            cell.setThumb(bitmap);
        }
    }

    private void cancel(ItemCell cell) {
        Binding old = bindings.remove(cell);
        if (old != null) {
            old.cancel();
        }
    }

    /** Hidden means released: drop the bitmaps and any answers still in flight. */
    void clear() {
        generation++;
        bindings.clear();
        cache.evictAll();
    }

    /** Stops the worker and rejects work already decoded but not yet published. */
    void close() {
        closed = true;
        generation++;
        bindings.clear();
        cache.evictAll();
        if (ownedWorker != null) {
            ownedWorker.shutdownNow();
        }
    }

    /** Package seam for the device checks: decoded pictures held right now. */
    int cachedCount() {
        return cache.snapshot().size();
    }

    private static Bitmap decode(File file, int side) {
        try {
            // A pipe or socket wearing a picture's name would hold the one
            // thumbnailer thread forever.
            if (!file.isFile()) {
                return null;
            }
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            while (Math.min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= side) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(file.getPath(), options);
        } catch (RuntimeException | OutOfMemoryError e) {
            // No path, URI, name or message: only what failed and why it was refused.
            Log.w("SonoraFiles", DECODE + " failed: " + e.getClass().getSimpleName());
            return null;
        }
    }
}
