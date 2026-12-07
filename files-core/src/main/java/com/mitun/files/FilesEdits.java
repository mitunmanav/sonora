package com.mitun.files;

import android.view.View;

import java.io.File;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

/** New folder, rename, delete, clipboard/paste, and the jobs that run them. */
final class FilesEdits {
    private final FilesActivity host;
    File clipboard;
    boolean clipboardMove;
    AtomicBoolean running;
    private Sheets.Progress progress;
    /** Read on the job's own thread, which changes from job to job. */
    private volatile long lastProgressAt;

    FilesEdits(FilesActivity host) {
        this.host = host;
    }

    void askNewFolder() {
        final View back = host.getCurrentFocus();
        if (host.browser.folder == null) {
            return;
        }
        final File dir = host.browser.folder;
        // Even the first free name is found off the screen: a dead drive can hold
        // these calls for seconds.
        host.lister.execute(() -> {
            final String free = FileLogic.freeName("untitled folder", dir, false);
            host.runOnUiThread(() -> {
                // A job that started during the wait owns the sheet space now;
                // cancelling it would stop work the user asked for.
                if (host.isDestroyed() || !dir.equals(host.browser.folder)
                        || host.menus.quickLook != null
                        || running != null) {
                    return;
                }
                // A sheet that appeared during the wait answers first rather
                // than stacking under a second one.
                if (host.sheet != null && !host.sheet.closed()) {
                    host.sheet.cancel();
                }
                host.sheet = Sheets.input(host.window.root, host.theme, "New Folder", free,
                        "Create", () -> host.refocus(back), name -> {
                    host.refocus(back);
                    String problem = FileLogic.nameProblem(name);
                    if (problem != null) {
                        complain("That Name Cannot Be Used", problem);
                        return;
                    }
                    final File made = new File(dir, name);
                    host.lister.execute(() -> {
                        final boolean taken = FileLogic.taken(made);
                        final boolean created = !taken && made.mkdir();
                        host.runOnUiThread(() -> {
                            if (host.isDestroyed()) {
                                return;
                            }
                            if (taken) {
                                complain("That Name Is Taken",
                                        "Something in this folder is already called “"
                                                + name + "”.");
                            } else if (created) {
                                host.load(name);
                            } else {
                                complain("The Folder Was Not Created",
                                        "This location does not allow new folders.");
                            }
                        });
                    });
                });
            });
        });
    }

    void askRename(final FileLogic.Entry entry) {
        host.sheet = Sheets.input(host.window.root, host.theme, "Rename", entry.name, "Rename",
                host::backToItems, name -> {
            host.backToItems();
            if (name.equals(entry.name)) {
                return;
            }
            String problem = FileLogic.nameProblem(name);
            if (problem != null) {
                complain("That Name Cannot Be Used", problem);
                return;
            }
            final File target = new File(entry.file.getParentFile(), name);
            host.lister.execute(() -> {
                // A filesystem that cannot tell letter cases apart reports the very
                // file being renamed as taken; that rename is allowed.
                final boolean taken = FileLogic.taken(target) && !FileLogic.sameFile(entry.file, target);
                final boolean renamed = !taken && entry.file.renameTo(target);
                host.runOnUiThread(() -> {
                    if (host.isDestroyed()) {
                        return;
                    }
                    if (taken) {
                        complain("That Name Is Taken",
                                "Something in this folder is already called “" + name + "”.");
                    } else if (renamed) {
                        host.load(name);
                    } else {
                        complain("It Was Not Renamed", "This location does not allow changes.");
                    }
                });
            });
        });
    }

    private void complain(String title, String why) {
        // A late answer can land over a sheet opened since the question was
        // asked; one modal at a time. A running job keeps its sheet: stopping
        // it to show a message would cost the user real work.
        if (running == null && host.sheet != null && !host.sheet.closed()) {
            host.sheet.cancel();
        }
        // Read after the cancel: the view holding focus may have died with it.
        final View back = host.getCurrentFocus();
        host.sheet = Sheets.alert(host.window.root, host.theme, title, why, new String[]{"OK"}, 0, -1,
                () -> host.refocus(back), i -> host.refocus(back));
    }

    void askDelete(final FileLogic.Entry entry) {
        host.sheet = Sheets.alert(host.window.root, host.theme, "Delete “" + entry.name + "”?",
                "This cannot be undone.", new String[]{"Cancel", "Delete"}, 0, 1,
                host::backToItems, index -> {
                    host.backToItems();
                    if (index != 1) {
                        return;
                    }
                    runJob("Deleting", cancel -> {
                        return FileOps.delete(Collections.singletonList(entry.file), cancel,
                                (done, total, name) -> reportProgress(done, total, name));
                    }, after(entry));
                });
    }

    /** The row to land on once this one is gone: the next, or the one above it. */
    private String after(FileLogic.Entry entry) {
        int at = host.positionOf(entry);
        if (at < 0) {
            return null;
        }
        if (at + 1 < host.browser.entries.size()) {
            return host.browser.entries.get(at + 1).name;
        }
        return at > 0 ? host.browser.entries.get(at - 1).name : null;
    }

    void setClipboard(File file, boolean move) {
        clipboard = file;
        clipboardMove = move;
        host.window.pasteButton.setText((move ? "Move Here: " : "Paste: ")
                + FileLogic.ellipsized(file.getName()));
        host.window.pasteButton.setVisibility(View.VISIBLE);
    }

    void askPaste() {
        if (clipboard == null || host.browser.folder == null) {
            return;
        }
        final View back = host.getCurrentFocus();
        final String action = clipboardMove ? "Move Here" : "Paste Here";
        host.sheet = Sheets.menu(host.window.root, host.theme, clipboard.getName(),
                new String[]{action, "Forget It"}, -1,
                -1, () -> host.refocus(back), index -> {
                    final File source = clipboard;
                    final boolean move = clipboardMove;
                    // "Forget It" lets go; a job that refuses the paste does
                    // not — what was held is kept for a second try.
                    if (index == 0 && running == null || index != 0) {
                        clipboard = null;
                        host.window.pasteButton.setVisibility(View.GONE);
                    }
                    host.backToItems();
                    if (index != 0) {
                        return;
                    }
                    final File into = host.browser.folder;
                    // The name it lands under is what gets selected after, so a
                    // copy arriving as "a copy" is the row that lights. It is
                    // found inside the job, where the disk calls belong.
                    final String[] pasted = {source.getName()};
                    runJob(move ? "Moving" : "Copying", cancel -> {
                        pasted[0] = FileLogic.pastedName(source, into, move);
                        return FileOps.transfer(Collections.singletonList(source), into, move,
                                cancel,
                                (done, total, name) -> reportProgress(done, total, name));
                    }, pasted);
                });
    }

    void compressZip(final File source) {
        if (source == null || source.getParentFile() == null) {
            return;
        }
        final File parent = source.getParentFile();
        final String base = source.getName() + ".zip";
        final String[] outName = {base};
        runJob("Compressing", cancel -> {
            String free = FileLogic.freeName(base, parent, false);
            outName[0] = free;
            return ZipOps.compress(Collections.singletonList(source), new File(parent, free),
                    cancel, (done, total, name) -> reportProgress(done, total, name));
        }, outName);
    }

    void extractZip(final File zipFile) {
        if (zipFile == null || zipFile.getParentFile() == null) {
            return;
        }
        final File parent = zipFile.getParentFile();
        String rawName = zipFile.getName();
        int dot = rawName.lastIndexOf('.');
        final String base = dot > 0 ? rawName.substring(0, dot) : rawName + "_extracted";
        final String[] outName = {base};
        runJob("Extracting", cancel -> {
            String free = FileLogic.freeName(base, parent, true);
            outName[0] = free;
            return ZipOps.extract(zipFile, new File(parent, free),
                    cancel, (done, total, name) -> reportProgress(done, total, name));
        }, outName);
    }

    private interface Job {
        FileOps.Result run(AtomicBoolean cancel);
    }

    private void reportProgress(final long done, final long total, final String name) {
        long now = android.os.SystemClock.elapsedRealtime();
        // A busy copy reports thousands of times a second; the screen needs a few.
        if (now - lastProgressAt < 100L) {
            return;
        }
        lastProgressAt = now;
        host.runOnUiThread(() -> {
            if (progress != null) {
                progress.update(done, total, name);
            }
        });
    }

    private void runJob(String title, final Job job, final String select) {
        runJob(title, job, new String[]{select});
    }

    /** The select is a box so the job can put in the name it actually used. */
    private void runJob(String title, final Job job, final String[] select) {
        // One job at a time: a second would take over the progress and running
        // fields while the first still reports into them.
        if (running != null) {
            host.toast("Another job is still running.");
            return;
        }
        final AtomicBoolean cancel = new AtomicBoolean(false);
        running = cancel;
        progress = new Sheets.Progress(host.window.root, host.theme, title, () -> {
            cancel.set(true);
            host.backToItems();
        });
        host.sheet = progress.sheet;
        Thread worker = new Thread(() -> {
            FileOps.Result computed = null;
            try {
                computed = job.run(cancel);
            } catch (RuntimeException e) {
                computed = new FileOps.Result();
                computed.failed = 1;
                computed.problem = "Something went wrong and the job stopped.";
            } finally {
                if (computed == null) {
                    // Even an Error answers the sheet rather than leaving it stuck.
                    computed = new FileOps.Result();
                    computed.failed = 1;
                    computed.problem = "Something went wrong and the job stopped.";
                }
                final FileOps.Result result = computed;
                host.runOnUiThread(() -> {
                    if (host.isDestroyed()) {
                        return;
                    }
                    running = null;
                    if (progress != null) {
                        progress.sheet.close();
                        progress = null;
                    }
                    host.load(select[0]);
                    // The refresh always lands; the focus and the sheet only
                    // move when nothing newer claimed the screen. A job cancelled
                    // into a Quick Look or a dialog leaves both alone.
                    boolean free = host.menus.quickLook == null
                            && (host.sheet == null || host.sheet.closed());
                    if (free) {
                        host.backToItems();
                    }
                    if (result.failed > 0) {
                        String why = result.problem == null
                                ? "This location does not allow it." : result.problem;
                        if (free) {
                            complain(result.done > 0 ? "Some Items Were Not Finished"
                                    : "That Did Not Work", why);
                        } else {
                            host.toast(why);
                        }
                    } else if (result.cancelled) {
                        host.toast("Stopped. Anything not finished was left out.");
                    }
                });
            }
        }, "files-job");
        worker.setDaemon(true);
        worker.start();
    }
}
