package com.mitun.sonora;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GridRowSpacingTest {
    @Test
    public void scrollingAnAlreadyOpenGridDoesNotRewriteIndividualRows() {
        GridRowSpacing spacing = new GridRowSpacing();
        assertTrue(spacing.needsUpdate(Grid.openProgress(-700f, 700f)));
        assertFalse(spacing.needsUpdate(Grid.openProgress(-960f, 700f)));
        assertFalse(spacing.needsUpdate(Grid.openProgress(-1250f, 700f)));
    }

    @Test
    public void transitionAndReverseStillApplyEachChangedOpenFraction() {
        GridRowSpacing spacing = new GridRowSpacing();
        assertTrue(spacing.needsUpdate(0f));
        assertTrue(spacing.needsUpdate(0.5f));
        assertFalse(spacing.needsUpdate(0.5f));
        assertTrue(spacing.needsUpdate(1f));
        assertTrue(spacing.needsUpdate(0.5f));
        assertTrue(spacing.needsUpdate(0f));
    }

    @Test
    public void recreatedRowsGetTheirOffsetsEvenAtTheSameOpenFraction() {
        GridRowSpacing spacing = new GridRowSpacing();
        assertTrue(spacing.needsUpdate(1f));
        spacing.invalidate();
        assertTrue(spacing.needsUpdate(1f));
        assertFalse(spacing.needsUpdate(1f));
    }
}
