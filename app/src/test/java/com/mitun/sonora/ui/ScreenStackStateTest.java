package com.mitun.sonora.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Contract tests for {@link ScreenStackState}: owner identity across duplicate
 * titles, replacement, back-stack unwinding, and stale-generation delivery guards.
 */
public class ScreenStackStateTest {

    @Test
    public void ownerIdentityDistinguishesTwoScreensWithTheSameTitle() {
        ScreenStackState state = new ScreenStackState();
        Object first = new Object();
        Object second = new Object();

        int gen1 = state.push(first, "Apps");
        assertTrue(state.isTop(first));
        assertTrue(state.canDeliver(first, gen1));

        int gen2 = state.push(second, "Apps");
        assertFalse(state.isTop(first));
        assertFalse(state.canDeliver(first, gen1));
        assertTrue(state.isTop(second));
        assertTrue(state.canDeliver(second, gen2));
        assertEquals(2, state.depth());
    }

    @Test
    public void replaceTopInvalidatesPreviousGenerationWhileKeepingDepth() {
        ScreenStackState state = new ScreenStackState();
        Object owner = new Object();

        int gen1 = state.push(owner, "Settings");
        int gen2 = state.replaceTop(owner, "Settings");

        assertEquals(1, state.depth());
        assertTrue(state.isTop(owner));
        assertFalse(state.canDeliver(owner, gen1));
        assertTrue(state.canDeliver(owner, gen2));
    }

    @Test
    public void popRestoresPreviousOwnerAndReturnsNullWhenEmpty() {
        ScreenStackState state = new ScreenStackState();
        Object home = new Object();
        Object detail = new Object();

        state.push(home, "Home");
        state.push(detail, "Detail");

        ScreenStackState.Frame popped = state.pop();
        assertSame(detail, popped.owner);
        assertEquals("Detail", popped.title);
        assertTrue(state.isTop(home));
        assertEquals("Home", state.topTitle());

        assertSame(home, state.pop().owner);
        assertTrue(state.isEmpty());
        assertEquals("", state.topTitle());
        assertNull(state.pop());
    }
}
