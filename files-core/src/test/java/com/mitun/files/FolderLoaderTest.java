package com.mitun.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;

/** Folder reads are held and released here: no sleeps, no guessed timing. */
public class FolderLoaderTest {
    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    private static final Executor DIRECT = Runnable::run;

    /** An executor that runs only when the test says so. */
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

        void runAt(int index) {
            Runnable[] queued = tasks.toArray(new Runnable[0]);
            if (index >= queued.length) {
                throw new AssertionError("No queued task at " + index);
            }
            if (!tasks.remove(queued[index])) {
                throw new AssertionError("Task already claimed at " + index);
            }
            queued[index].run();
        }
    }

    private static final class Sink implements FolderLoader.Listener {
        final List<FolderLoader.Result> results = new ArrayList<>();

        @Override
        public void onLoaded(FolderLoader.Result result) {
            results.add(result);
        }
    }

    private static File write(File dir, String name) throws IOException {
        File file = new File(dir, name);
        Files.write(file.toPath(), "x".getBytes());
        return file;
    }

    private static List<String> names(FolderLoader.Result result) {
        List<String> out = new ArrayList<>();
        for (FileLogic.Entry entry : result.entries) {
            out.add(entry.name);
        }
        return out;
    }

    @Test
    public void aRealFolderIsSortedAndHiddenFilesAreFiltered() throws IOException {
        File dir = temp.newFolder();
        write(dir, "b.jpg");
        write(dir, "a.txt");
        write(dir, ".secret");
        assertTrue(new File(dir, "z").mkdir());
        FolderLoader loader = new FolderLoader(DIRECT, DIRECT);
        Sink sink = new Sink();

        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);

        assertEquals(1, sink.results.size());
        FolderLoader.Result result = sink.results.get(0);
        assertSame(dir, result.folder);
        assertFalse(result.failed);
        assertFalse(result.gone);
        assertEquals(Arrays.asList("a.txt", "b.jpg", "z"), names(result));
        assertEquals(FileLogic.FOLDER, result.entries.get(2).kind);
        assertTrue(loader.isListed(dir));
        assertFalse(loader.isRequested(dir));

        loader.load(dir, FileLogic.SORT_NAME, true, null, sink);
        assertEquals(Arrays.asList(".secret", "a.txt", "b.jpg", "z"),
                names(sink.results.get(1)));
    }

    @Test
    public void emptyMissingAndUnreadableFoldersAreToldApart() throws IOException {
        File empty = temp.newFolder("empty");
        File missing = new File(temp.getRoot(), "missing");
        File notAFolder = write(temp.getRoot(), "plain.txt");
        File denied = new File(temp.getRoot(), "denied") {
            @Override
            public File[] listFiles() {
                throw new SecurityException("no listing");
            }

            @Override
            public boolean exists() {
                return true;
            }
        };
        FolderLoader loader = new FolderLoader(DIRECT, DIRECT);
        Sink sink = new Sink();

        loader.load(empty, FileLogic.SORT_NAME, false, null, sink);
        FolderLoader.Result result = sink.results.get(0);
        assertFalse(result.failed);
        assertFalse(result.gone);
        assertTrue(result.entries.isEmpty());
        assertTrue(loader.isListed(empty));

        loader.load(missing, FileLogic.SORT_NAME, false, null, sink);
        result = sink.results.get(1);
        assertTrue(result.failed);
        assertTrue(result.gone);

        loader.load(notAFolder, FileLogic.SORT_NAME, false, null, sink);
        result = sink.results.get(2);
        assertTrue(result.failed);
        assertFalse(result.gone);

        loader.load(denied, FileLogic.SORT_NAME, false, null, sink);
        result = sink.results.get(3);
        assertTrue(result.failed);
        assertFalse(result.gone);
        assertTrue(result.entries.isEmpty());
        assertFalse(loader.isListed(denied));
    }

    @Test
    public void deniedChildMetadataFailsTheListingInsteadOfThrowing() throws IOException {
        File dir = temp.newFolder();
        File child = new File(dir, "photo.jpg") {
            @Override
            public boolean isDirectory() {
                throw new SecurityException("no metadata");
            }

            @Override
            public long length() {
                throw new SecurityException("no metadata");
            }

            @Override
            public long lastModified() {
                throw new SecurityException("no metadata");
            }
        };
        File listing = new File(dir.getPath()) {
            @Override
            public File[] listFiles() {
                return new File[]{child};
            }

            @Override
            public boolean exists() {
                return true;
            }
        };
        Sink sink = new Sink();

        new FolderLoader(DIRECT, DIRECT).load(listing, FileLogic.SORT_NAME, false, null, sink);

        assertEquals(1, sink.results.size());
        assertTrue(sink.results.get(0).failed);
        assertFalse(sink.results.get(0).gone);
        assertTrue(sink.results.get(0).entries.isEmpty());
    }

    @Test
    public void aLateOldFolderCannotReplaceANewerOne() throws IOException {
        Held worker = new Held();
        FolderLoader loader = new FolderLoader(worker, DIRECT);
        Sink sink = new Sink();
        File old = temp.newFolder("old");
        File newer = temp.newFolder("newer");
        write(old, "old.txt");
        write(newer, "new.txt");

        loader.load(old, FileLogic.SORT_NAME, false, null, sink);
        loader.load(newer, FileLogic.SORT_NAME, false, null, sink);
        assertTrue(loader.isRequested(newer));
        assertEquals(2, worker.size());
        worker.runAt(1);
        worker.runAt(0);

        assertEquals(1, sink.results.size());
        assertSame(newer, sink.results.get(0).folder);
        assertEquals(Arrays.asList("new.txt"), names(sink.results.get(0)));
        assertTrue(loader.isListed(newer));
        assertFalse(loader.isRequested(newer));
    }

    @Test
    public void replacementBeforePublicationDropsTheOldResult() throws IOException {
        Held publication = new Held();
        FolderLoader loader = new FolderLoader(DIRECT, publication);
        Sink sink = new Sink();
        File old = temp.newFolder("old");
        File newer = temp.newFolder("newer");

        loader.load(old, FileLogic.SORT_NAME, false, null, sink);
        loader.load(newer, FileLogic.SORT_NAME, false, null, sink);
        assertEquals(2, publication.size());
        publication.drain();

        assertEquals(1, sink.results.size());
        assertSame(newer, sink.results.get(0).folder);
    }

    @Test
    public void cancellationAfterTheWorkerFinishesDropsTheResult() throws IOException {
        Held publication = new Held();
        FolderLoader loader = new FolderLoader(DIRECT, publication);
        Sink sink = new Sink();
        File dir = temp.newFolder();
        write(dir, "a.txt");

        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);
        assertEquals(1, publication.size());
        assertTrue(loader.isRequested(dir));
        loader.cancel();
        publication.drain();

        assertTrue(sink.results.isEmpty());
        assertFalse(loader.isRequested(dir));
        assertFalse(loader.isListed(dir));
    }

    @Test
    public void aFailedFolderCanBeLoadedAgain() throws IOException {
        FolderLoader loader = new FolderLoader(DIRECT, DIRECT);
        Sink sink = new Sink();
        File dir = new File(temp.getRoot(), "later");

        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);
        assertTrue(sink.results.get(0).failed);
        assertFalse(loader.isListed(dir));

        assertTrue(dir.mkdir());
        write(dir, "a.txt");
        sink.results.clear();
        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);

        assertEquals(1, sink.results.size());
        assertFalse(sink.results.get(0).failed);
        assertTrue(loader.isListed(dir));
    }

    @Test
    public void aFailedReloadAndPermissionInvalidationDoNotKeepTheSuccessMarker() throws IOException {
        File actual = temp.newFolder();
        final boolean[] denied = {false};
        File dir = new File(actual.getPath()) {
            @Override public File[] listFiles() {
                return denied[0] ? null : super.listFiles();
            }
        };
        FolderLoader loader = new FolderLoader(DIRECT, DIRECT);
        Sink sink = new Sink();
        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);
        assertTrue(loader.isListed(dir));
        denied[0] = true;
        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);
        assertTrue(sink.results.get(1).failed);
        assertFalse("Resume must retry a failed reload", loader.isListed(dir));
        denied[0] = false;
        loader.load(dir, FileLogic.SORT_NAME, false, null, sink);
        assertTrue(loader.isListed(dir));
        loader.cancel();
        assertFalse("Permission changes invalidate a previous success", loader.isListed(dir));
    }

    @Test
    public void closeStopsNewWorkAndDropsWorkAlreadyDone() throws IOException {
        File dir = temp.newFolder();
        write(dir, "a.txt");

        Held worker = new Held();
        FolderLoader withPendingWorker = new FolderLoader(worker, DIRECT);
        Sink first = new Sink();
        withPendingWorker.load(dir, FileLogic.SORT_NAME, false, null, first);
        assertEquals(1, worker.size());
        withPendingWorker.close();
        worker.drain();
        withPendingWorker.load(dir, FileLogic.SORT_NAME, false, null, first);
        assertTrue(first.results.isEmpty());
        assertEquals(0, worker.size());
        assertFalse(withPendingWorker.isRequested(dir));

        Held publication = new Held();
        FolderLoader withPendingDelivery = new FolderLoader(DIRECT, publication);
        Sink second = new Sink();
        withPendingDelivery.load(dir, FileLogic.SORT_NAME, false, null, second);
        assertEquals(1, publication.size());
        withPendingDelivery.close();
        publication.drain();
        assertTrue(second.results.isEmpty());
    }

    @Test
    public void obsoleteQueuedReadsNeverTouchTheDisk() throws IOException {
        File dir = temp.newFolder();
        write(dir, "a.txt");
        final int[] reads = {0};
        File counted = new File(dir.getPath()) {
            @Override
            public File[] listFiles() {
                reads[0]++;
                return super.listFiles();
            }
        };
        Held worker = new Held();
        FolderLoader loader = new FolderLoader(worker, DIRECT);
        Sink sink = new Sink();

        loader.load(counted, FileLogic.SORT_NAME, false, null, sink);
        loader.load(counted, FileLogic.SORT_NAME, false, null, sink);
        loader.load(counted, FileLogic.SORT_NAME, false, null, sink);
        assertEquals(3, worker.size());
        worker.drain();
        assertEquals(1, reads[0]);
        assertEquals(1, sink.results.size());
        assertSame(counted, sink.results.get(0).folder);

        loader.load(counted, FileLogic.SORT_NAME, false, null, sink);
        loader.cancel();
        assertEquals(1, worker.size());
        worker.drain();
        assertEquals(1, reads[0]);
        assertEquals(1, sink.results.size());
    }
}
