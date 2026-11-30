package com.mitun.files;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * Reads folders on the caller's worker and publishes only the newest result.
 * State and lifetime live here; both executors are supplied and owned by the
 * caller, so this class never starts or stops a thread of its own.
 */
public final class FolderLoader {
    /** Called on the publication executor, once for a result still wanted. */
    public interface Listener {
        void onLoaded(Result result);
    }

    /** One finished read, including the selection the caller asked to restore. */
    public static final class Result {
        public final File folder;
        public final List<FileLogic.Entry> entries;
        public final boolean failed;
        public final boolean gone;
        public final String select;

        Result(File folder, List<FileLogic.Entry> entries, boolean failed, boolean gone,
                String select) {
            this.folder = folder;
            this.entries = entries;
            this.failed = failed;
            this.gone = gone;
            this.select = select;
        }
    }

    private final Executor worker;
    private final Executor publication;
    private volatile int generation;
    private volatile File requested;
    private volatile File listed;
    private volatile boolean closed;

    public FolderLoader(Executor worker, Executor publication) {
        this.worker = Objects.requireNonNull(worker);
        this.publication = Objects.requireNonNull(publication);
    }

    /** Replaces earlier work; checks generation before disk access and again at publication. */
    public void load(File dir, int mode, boolean hidden, String select, Listener listener) {
        if (closed || dir == null) {
            return;
        }
        final int ticket = ++generation;
        requested = dir;
        listed = null;
        try {
            worker.execute(() -> {
                // An obsolete queued read must not touch the drive at all.
                if (ticket != generation || closed) {
                    return;
                }
                final Result result = read(dir, mode, hidden, select);
                try {
                    publication.execute(() -> {
                        if (ticket != generation || closed) {
                            return;
                        }
                        requested = null;
                        if (!result.failed) {
                            listed = dir;
                        }
                        listener.onLoaded(result);
                    });
                } catch (RejectedExecutionException ignored) {
                    if (ticket == generation) {
                        requested = null;
                    }
                }
            });
        } catch (RejectedExecutionException ignored) {
            if (ticket == generation) {
                requested = null;
            }
        }
    }

    /** Invalidates work in flight, for example when storage permission is lost. */
    public void cancel() {
        generation++;
        requested = null;
        listed = null;
    }

    /** Invalidates work in flight and stops this loader accepting more. */
    public void close() {
        closed = true;
        generation++;
        requested = null;
        listed = null;
    }

    public boolean isRequested(File dir) {
        return dir != null && dir.equals(requested);
    }

    public boolean isListed(File dir) {
        return dir != null && dir.equals(listed);
    }

    private static Result read(File dir, int mode, boolean hidden, String select) {
        List<FileLogic.Entry> read = new ArrayList<>();
        boolean failed = false;
        try {
            File[] children = dir.listFiles();
            if (children == null) {
                failed = true;
            } else {
                // Metadata waits on the drive too, and can be denied on its own.
                for (File child : children) {
                    read.add(FileLogic.Entry.of(child));
                }
            }
        } catch (SecurityException ignored) {
            failed = true;
        }
        boolean gone = false;
        if (failed) {
            read = Collections.emptyList();
            try {
                gone = !dir.exists();
            } catch (SecurityException ignored) {
                // Denied metadata is "cannot open", not "no longer there".
            }
        }
        return new Result(dir, FileLogic.sorted(read, mode, hidden), failed, gone, select);
    }
}
