package com.mitun.sonora;

import static android.view.KeyEvent.ACTION_DOWN;
import static android.view.KeyEvent.ACTION_MULTIPLE;
import static android.view.KeyEvent.ACTION_UP;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BackPressTest {
    @Test
    public void aPressActsWhenLetGo() {
        BackPress back = new BackPress();
        assertFalse(back.released(ACTION_DOWN, 0, false, 1));
        assertTrue(back.released(ACTION_UP, 0, false, 1));
    }

    @Test
    public void anUpWithoutItsDownIsIgnored() {
        BackPress back = new BackPress();
        assertFalse(back.released(ACTION_UP, 0, false, 1));
    }

    @Test
    public void aCancelledUpIsIgnored() {
        BackPress back = new BackPress();
        back.released(ACTION_DOWN, 0, false, 1);
        assertFalse(back.released(ACTION_UP, 0, true, 1));
        // And it does not count for the next up either.
        assertFalse(back.released(ACTION_UP, 0, false, 1));
    }

    @Test
    public void aHeldKeyIsOnePress() {
        BackPress back = new BackPress();
        back.released(ACTION_DOWN, 0, false, 1);
        back.released(ACTION_DOWN, 1, false, 1);
        back.released(ACTION_DOWN, 2, false, 1);
        assertTrue(back.released(ACTION_UP, 0, false, 1));
        assertFalse(back.released(ACTION_UP, 0, false, 1));
    }

    @Test
    public void releaseAfterWindowLostFocusDoesNotNavigate() {
        BackPress back = new BackPress();
        back.released(ACTION_DOWN, 0, false, 1);
        back.cancel();
        back.released(ACTION_DOWN, 1, false, 1);
        assertFalse(back.released(ACTION_UP, 0, false, 1));

        back.released(ACTION_DOWN, 0, false, 1);
        assertTrue(back.released(ACTION_UP, 0, false, 1));
    }

    @Test
    @SuppressWarnings("deprecation") // Pre-29 input can still deliver this action.
    public void multipleActionDoesNotArmBack() {
        BackPress back = new BackPress();
        assertFalse(back.released(ACTION_MULTIPLE, 0, false, 1));
        assertFalse(back.released(ACTION_UP, 0, false, 1));
    }

    @Test
    public void anotherDevicesReleaseDoesNotConsumeThePress() {
        BackPress back = new BackPress();
        back.released(ACTION_DOWN, 0, false, 1);
        assertFalse(back.released(ACTION_UP, 0, false, 2));
        assertTrue(back.released(ACTION_UP, 0, false, 1));
    }
}
