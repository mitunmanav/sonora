package com.mitun.files;

import static com.mitun.sonora.DeviceChecks.onMain;

import android.app.Instrumentation;
import android.graphics.Bitmap;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.text.DateFormat;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;

/** Real Bitmap cache and row behaviour, which the JVM suite cannot exercise. */
public final class ThumbnailChecks {
    private ThumbnailChecks() { }

    private static final class Held implements Executor {
        private final ConcurrentLinkedQueue<Runnable> tasks = new ConcurrentLinkedQueue<>();

        @Override
        public void execute(Runnable task) {
            tasks.add(task);
        }

        int size() {
            return tasks.size();
        }

        void drain() {
            Runnable task;
            while ((task = tasks.poll()) != null) {
                task.run();
            }
        }
    }

    public static void verify(Instrumentation instrumentation) throws Exception {
        File fixture = File.createTempFile("sonora-thumb-check-", ".png",
                instrumentation.getTargetContext().getCacheDir());
        try {
            make(fixture);
            FileLogic.Entry entry = FileLogic.Entry.of(fixture);
            cacheReuse(instrumentation, entry);
            clearRejectsLateFill(instrumentation, entry);
            recycledRowRejected(instrumentation, entry, fixture);
            rebindCancelsDecode(instrumentation, entry, fixture);
            closeStopsWork(instrumentation, entry);
            lowSkips(instrumentation, entry);
        } finally {
            // Only the fixture this check made; never the rest of the cache.
            if (fixture.exists()) {
                require(fixture.delete(), "Thumbnail fixture was not removed");
            }
        }
    }

    private static void cacheReuse(Instrumentation instrumentation, FileLogic.Entry entry)
            throws Exception {
        Held worker = new Held(), publication = new Held();
        Thumbnails thumbs = new Thumbnails(publication, worker, 62, false);
        try {
            ItemCell first = newCell(instrumentation), second = newCell(instrumentation);
            bind(instrumentation, thumbs, first, entry);
            require(worker.size() == 1, "Thumbnail decode was not queued");
            decode(worker);
            require(publication.size() == 1, "Decoded thumbnail was not queued for the row");
            deliver(instrumentation, publication);
            require(thumbs.cachedCount() == 1, "Decoded thumbnail was not cached");
            Bitmap shown = thumb(instrumentation, first);
            require(shown != null && !shown.isRecycled(), "Decoded thumbnail never reached the row");

            bind(instrumentation, thumbs, second, entry);
            require(worker.size() == 0, "A cached thumbnail started another decode");
            require(thumb(instrumentation, second) == shown, "Cache hit did not reuse the decoded bitmap");
            require(thumbs.cachedCount() == 1, "Cache hit changed the cache");
        } finally {
            onMain(instrumentation, thumbs::close);
        }
    }

    private static void clearRejectsLateFill(Instrumentation instrumentation, FileLogic.Entry entry)
            throws Exception {
        Held worker = new Held(), publication = new Held();
        Thumbnails thumbs = new Thumbnails(publication, worker, 62, false);
        try {
            ItemCell cell = newCell(instrumentation);
            bind(instrumentation, thumbs, cell, entry);
            decode(worker);
            require(publication.size() == 1, "Decode did not reach the publication gate");
            require(thumbs.cachedCount() == 0, "Thumbnail was cached before publication");
            onMain(instrumentation, thumbs::clear);
            deliver(instrumentation, publication);
            require(thumbs.cachedCount() == 0, "Clear let a late decode refill the cache");
            require(thumb(instrumentation, cell) == null, "Cleared decode wrote into a row");
        } finally {
            onMain(instrumentation, thumbs::close);
        }
    }

    private static void recycledRowRejected(Instrumentation instrumentation, FileLogic.Entry entry,
            File fixture) throws Exception {
        Held worker = new Held(), publication = new Held();
        Thumbnails thumbs = new Thumbnails(publication, worker, 62, false);
        try {
            ItemCell cell = newCell(instrumentation);
            bind(instrumentation, thumbs, cell, entry);
            decode(worker);
            require(publication.size() == 1, "Decode did not reach the publication gate");
            // A row recycled by the adapter, without another thumbnail request.
            FileLogic.Entry other = FileLogic.Entry.of(new File(fixture.getParent(), "gone.txt"));
            onMain(instrumentation, () -> cell.bind(other, false));
            deliver(instrumentation, publication);
            require(thumb(instrumentation, cell) == null, "Recycled row received a stale thumbnail");
            require(thumbs.cachedCount() == 1, "Decoded picture was not kept for the new row");
        } finally {
            onMain(instrumentation, thumbs::close);
        }
    }

    private static void rebindCancelsDecode(Instrumentation instrumentation, FileLogic.Entry entry,
            File fixture) throws Exception {
        Held worker = new Held(), publication = new Held();
        Thumbnails thumbs = new Thumbnails(publication, worker, 62, false);
        try {
            ItemCell cell = newCell(instrumentation);
            bind(instrumentation, thumbs, cell, entry);
            require(worker.size() == 1, "First decode was not queued");
            FileLogic.Entry other = FileLogic.Entry.of(new File(fixture.getParent(), "gone.txt"));
            bind(instrumentation, thumbs, cell, other);
            decode(worker);
            require(publication.size() == 0, "Rebinding let an obsolete decode publish");
            require(thumbs.cachedCount() == 0, "Rebinding let an obsolete decode fill the cache");
        } finally {
            onMain(instrumentation, thumbs::close);
        }
    }

    private static void closeStopsWork(Instrumentation instrumentation, FileLogic.Entry entry)
            throws Exception {
        Held worker = new Held(), publication = new Held();
        Thumbnails thumbs = new Thumbnails(publication, worker, 62, false);
        try {
            ItemCell cell = newCell(instrumentation);
            bind(instrumentation, thumbs, cell, entry);
            require(worker.size() == 1, "Decode was not queued");
            onMain(instrumentation, thumbs::close);
            decode(worker);
            require(publication.size() == 0, "Close let a decode publish");
            require(thumbs.cachedCount() == 0, "Close left a cached picture");
            bind(instrumentation, thumbs, cell, entry);
            require(worker.size() == 0, "Closed owner accepted new work");
            require(thumb(instrumentation, cell) == null, "Closed owner wrote into a row");
        } finally {
            onMain(instrumentation, thumbs::close);
        }
    }

    private static void lowSkips(Instrumentation instrumentation, FileLogic.Entry entry) {
        Held worker = new Held(), publication = new Held();
        Thumbnails thumbs = new Thumbnails(publication, worker, 62, true);
        try {
            ItemCell cell = newCell(instrumentation);
            bind(instrumentation, thumbs, cell, entry);
            require(worker.size() == 0, "LOW memory queued a thumbnail decode");
            require(publication.size() == 0, "LOW memory published a thumbnail");
            require(thumbs.cachedCount() == 0, "LOW memory cached a thumbnail");
            require(thumb(instrumentation, cell) == null, "LOW memory drew a thumbnail");
        } finally {
            onMain(instrumentation, thumbs::close);
        }
    }

    private static void make(File fixture) throws Exception {
        Bitmap picture = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
        try {
            try (FileOutputStream out = new FileOutputStream(fixture)) {
                require(picture.compress(Bitmap.CompressFormat.PNG, 100, out),
                        "Fixture PNG was not written");
            }
        } finally {
            picture.recycle();
        }
    }

    private static ItemCell newCell(Instrumentation instrumentation) {
        ItemCell[] cell = new ItemCell[1];
        onMain(instrumentation, () -> cell[0] = new ItemCell(instrumentation.getTargetContext(),
                new FilesTheme(false), true, DateFormat.getDateInstance(DateFormat.MEDIUM)));
        return cell[0];
    }

    private static void bind(Instrumentation instrumentation, Thumbnails thumbs, ItemCell cell,
            FileLogic.Entry entry) {
        onMain(instrumentation, () -> {
            cell.bind(entry, false);
            thumbs.bind(cell, entry, true);
        });
    }

    private static void decode(Held worker) throws Exception {
        Thread thread = new Thread(worker::drain, "thumb-check-decoder");
        thread.start();
        thread.join(5000);
        require(!thread.isAlive(), "Thumbnail decoder did not finish");
    }

    private static void deliver(Instrumentation instrumentation, Held publication) {
        onMain(instrumentation, publication::drain);
    }

    private static Bitmap thumb(Instrumentation instrumentation, ItemCell cell) {
        Bitmap[] result = new Bitmap[1];
        onMain(instrumentation, () -> {
            try {
                Field field = ItemCell.class.getDeclaredField("thumb");
                field.setAccessible(true);
                result[0] = (Bitmap) field.get(cell);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("Cannot inspect the thumbnail", e);
            }
        });
        return result[0];
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
