package com.mitun.sonora;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HomeFocusTest {
    @Test
    public void shelfUpOpensControlCenterAndDownReturnsToFirstTile() {
        assertEquals(HomeFocus.CONTROL_CENTER,
                HomeFocus.target(HomeFocus.SEARCH_PILL, 6, 8, Grid.UP, false));
        assertEquals(0, HomeFocus.target(HomeFocus.SEARCH_PILL, 6, 8, Grid.DOWN, false));
    }

    @Test
    public void emptyShelfAndHorizontalShelfKeysKeepFocus() {
        assertEquals(HomeFocus.STAY,
                HomeFocus.target(HomeFocus.SEARCH_PILL, 6, 0, Grid.DOWN, false));
        assertEquals(HomeFocus.STAY,
                HomeFocus.target(HomeFocus.SEARCH_PILL, 6, 8, Grid.LEFT, true));
    }

    @Test
    public void upFromFirstRowGoesToShelfButUpFromLaterRowsStaysInGrid() {
        assertEquals(HomeFocus.SEARCH_PILL, HomeFocus.target(5, 6, 8, Grid.UP, false));
        assertEquals(1, HomeFocus.target(7, 6, 8, Grid.UP, false));
    }

    @Test
    public void rightToLeftMirrorsHorizontalMovesButNotVerticalMoves() {
        assertEquals(5, HomeFocus.target(6, 6, 8, Grid.RIGHT, true));
        assertEquals(6, HomeFocus.target(5, 6, 8, Grid.LEFT, true));
        assertEquals(7, HomeFocus.target(5, 6, 8, Grid.DOWN, true));
    }

    @Test
    public void gridEdgeConsumesKeyButUnownedFocusDoesNot() {
        assertEquals(HomeFocus.STAY, HomeFocus.target(0, 6, 8, Grid.LEFT, false));
        assertEquals(HomeFocus.PASS, HomeFocus.target(HomeFocus.PASS, 6, 8, Grid.LEFT, false));
        assertEquals(HomeFocus.PASS, HomeFocus.target(8, 6, 8, Grid.LEFT, false));
    }
}
