package com.mitun.sonora.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java navigation stack state tracking screen owners, titles, and a
 * monotonic generation counter for rejecting stale asynchronous callbacks.
 *
 * Kept free of Android View types so stack transitions, owner identity, and
 * stale-delivery guards can be unit-tested directly on the JVM.
 */
public final class ScreenStackState {
    /** Immutable descriptor of one frame on the navigation stack. */
    public static final class Frame {
        public final Object owner;
        public final String title;

        Frame(Object owner, String title) {
            this.owner = owner;
            this.title = title == null ? "" : title;
        }
    }

    private final List<Frame> frames = new ArrayList<>();
    private int generation;

    /** Pushes a new screen frame and advances the generation counter. */
    public int push(Object owner, String title) {
        frames.add(new Frame(owner, title));
        return ++generation;
    }

    /** Replaces the top screen frame (or pushes if empty) and advances generation. */
    public int replaceTop(Object owner, String title) {
        if (!frames.isEmpty()) {
            frames.remove(frames.size() - 1);
        }
        frames.add(new Frame(owner, title));
        return ++generation;
    }

    /** Pops the top screen frame, returning it, or null when already empty. */
    public Frame pop() {
        if (frames.isEmpty()) {
            return null;
        }
        generation++;
        return frames.remove(frames.size() - 1);
    }

    /** Clears all frames and advances generation if non-empty. */
    public void clear() {
        if (!frames.isEmpty()) {
            frames.clear();
            generation++;
        }
    }

    /** True when the top screen is owned by {@code owner} (by identity). */
    public boolean isTop(Object owner) {
        return owner != null && !frames.isEmpty() && frames.get(frames.size() - 1).owner == owner;
    }

    /** True when {@code owner} is still top and {@code expectedGeneration} matches. */
    public boolean canDeliver(Object owner, int expectedGeneration) {
        return expectedGeneration == generation && isTop(owner);
    }

    public int depth() {
        return frames.size();
    }

    public boolean isEmpty() {
        return frames.isEmpty();
    }

    public String topTitle() {
        return frames.isEmpty() ? "" : frames.get(frames.size() - 1).title;
    }

    public int generation() {
        return generation;
    }
}
