package com.mitun.sonora;

/** Tracks only the spacing applied to the current row views, not their parent scroll. */
final class GridRowSpacing {
    private float appliedOpen = Float.NaN;

    boolean needsUpdate(float open) {
        if (open == appliedOpen) {
            return false;
        }
        appliedOpen = open;
        return true;
    }

    void invalidate() {
        appliedOpen = Float.NaN;
    }
}
