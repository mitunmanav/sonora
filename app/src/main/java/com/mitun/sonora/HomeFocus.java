package com.mitun.sonora;

/** Chooses the D-pad destination for Home's app grid and search shelf. */
final class HomeFocus {
    /** These negative results are distinct from every valid tile index. */
    static final int PASS = -1; // A different view owns focus; dispatch to it.
    static final int STAY = -2; // Home owns focus but there is no next target.
    static final int SEARCH_PILL = -3;
    static final int CONTROL_CENTER = -4;

    private HomeFocus() {
    }

    /** Accepts a tile index, SEARCH_PILL, or PASS as the current focus. */
    static int target(int focused, int columns, int count, int key, boolean mirrored) {
        if (focused == SEARCH_PILL) {
            if (key == Grid.UP) {
                return CONTROL_CENTER;
            }
            return key == Grid.DOWN && count > 0 ? 0 : STAY;
        }
        if (focused < 0 || focused >= count || columns < 1) {
            return PASS;
        }
        int tile = Grid.moveTarget(focused, columns, count, horizontalKey(key, mirrored));
        if (tile >= 0) {
            return tile;
        }
        return key == Grid.UP && focused < columns ? SEARCH_PILL : STAY;
    }

    static int horizontalKey(int key, boolean mirrored) {
        if (mirrored && key == Grid.LEFT) {
            return Grid.RIGHT;
        }
        if (mirrored && key == Grid.RIGHT) {
            return Grid.LEFT;
        }
        return key;
    }
}
