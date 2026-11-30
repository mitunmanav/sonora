package com.mitun.sonora.tools;

import android.app.Instrumentation;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

/** Real volume writes stay at or below the owner's starting level and are restored. */
public final class SoundChecks {
    public static void run(Instrumentation instrumentation) {
        new SoundChecks().check(instrumentation);
    }

    private void check(Instrumentation instrumentation) {
        Bundle report = new Bundle();
        final Throwable[] failure = {null};
        Activity activity = instrumentation.startActivitySync(
                new Intent(instrumentation.getTargetContext(), ToolActivity.class)
                        .putExtra(ToolActivity.EXTRA_SCREEN, "sound")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(() -> {
            AudioManager audio = (AudioManager) instrumentation.getTargetContext().getSystemService(Context.AUDIO_SERVICE);
            int original = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            boolean muted = audio.isStreamMute(AudioManager.STREAM_MUSIC);
            try {
                if (audio.isVolumeFixed() || muted || original < 1) {
                    throw new AssertionError("Need adjustable, unmuted media volume above zero");
                }
                View view = activity.getWindow().getDecorView().findFocus();
                if (view == null || !String.valueOf(view.getContentDescription()).startsWith("Media volume")) {
                    throw new AssertionError("Media volume row did not receive focus");
                }
                assertLabel(view, original, audio);
                key(activity, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT);
                assertVolume(audio, original);
                activity.dispatchKeyEvent(KeyEvent.changeFlags(
                        new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT),
                        KeyEvent.FLAG_CANCELED));
                assertVolume(audio, original);
                key(activity, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT);
                assertVolume(audio, original - 1);
                assertLabel(view, original - 1, audio);
                key(activity, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT);
                assertVolume(audio, original - 1);
                if (!view.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null)) {
                    throw new AssertionError("No accessible increase action");
                }
                assertVolume(audio, original);
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
                key(activity, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT);
                assertVolume(audio, 0);
                key(activity, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT);
                assertVolume(audio, 1);
                assertLabel(view, 1, audio);
                key(activity, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN);
                View settings = activity.getWindow().getDecorView().findFocus();
                if (settings == view) throw new AssertionError("Down did not leave the volume row");
                key(activity, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT);
                key(activity, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT);
                if (activity.getWindow().getDecorView().findFocus() != settings) {
                    throw new AssertionError("Horizontal navigation escaped the settings row");
                }
                assertVolume(audio, 1);
            } catch (Throwable error) {
                failure[0] = error;
            } finally {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, original, 0);
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        muted ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0);
                activity.finish();
            }
        });
        report.putString("stream", failure[0] == null
                ? "\nPASS: media readback, Left/Right, release, accessibility, minimum, restored volume\n"
                : "\nFAIL: " + failure[0] + "\n");
        instrumentation.finish(failure[0] == null ? -1 : 0, report);
    }

    private void key(Activity activity, int action, int code) {
        activity.dispatchKeyEvent(new KeyEvent(action, code));
    }

    private void assertVolume(AudioManager audio, int expected) {
        int actual = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
        if (actual != expected) throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    private void assertLabel(View view, int expected, AudioManager audio) {
        String text = "" + view.getContentDescription();
        if (!text.contains(expected + " / " + audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC))) {
            throw new AssertionError("Wrong spoken volume: " + text);
        }
        if (!containsText(view, expected + " / " + audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC))) {
            throw new AssertionError("Wrong visible volume");
        }
    }

    private boolean containsText(View view, String text) {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(text)) return true;
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsText(group.getChildAt(i), text)) return true;
            }
        }
        return false;
    }
}
