package com.mitun.sonora.tools;

import android.content.Context;
import android.media.AudioManager;
import android.os.Build;

import com.mitun.sonora.ui.SettingRow;
import com.mitun.sonora.ui.Ui;

import java.util.ArrayList;
import java.util.List;

/** Media volume is independent of a TV or receiver's own volume on some HDMI devices. */
public final class SoundPanel {
    private SoundPanel() {}

    public static void show(ToolActivity host) {
        host.stack().pushSettings(SoundPanel.class, "Sound", rows(host));
    }

    static void refresh(ToolActivity host) {
        if (host.stack().isTop(SoundPanel.class)) {
            host.stack().refreshSettings("Sound", rows(host));
        }
    }

    private static List<SettingRow> rows(Context context) {
        List<SettingRow> rows = new ArrayList<>();
        rows.add(volumeRow(context));
        rows.add(SettingRow.note("Use Left and Right to change media volume. "
                + "Your TV or receiver may have a separate volume control."));
        rows.add(SettingRow.push("TV sound settings", "",
                () -> QuickPanel.openSystemSound(context)));
        return rows;
    }

    static SettingRow volumeRow(Context context) {
        AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        try {
            if (audio == null) {
                return SettingRow.value("Media volume", "Unavailable");
            }
            if (audio.isVolumeFixed()) {
                return SettingRow.value("Media volume", "Use TV or receiver remote");
            }
            return SettingRow.adjustable("Media volume", level(audio), direction -> {
                try {
                    if (audio.isVolumeFixed()) {
                        return "Use TV or receiver remote";
                    }
                    int current = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                    int min = Build.VERSION.SDK_INT >= 28
                            ? audio.getStreamMinVolume(AudioManager.STREAM_MUSIC) : 0;
                    int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                    int target = Math.max(min, Math.min(max, current + direction));
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
                    int actual = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                    if (actual != target) {
                        Ui.toast(context, "Volume is controlled by the TV or receiver");
                    }
                    return level(audio);
                } catch (RuntimeException error) {
                    Ui.toast(context, "Cannot change media volume. Use TV sound settings.");
                    try {
                        return level(audio);
                    } catch (RuntimeException unavailable) {
                        return "Unavailable";
                    }
                }
            });
        } catch (RuntimeException error) {
            return SettingRow.value("Media volume", "Unavailable");
        }
    }

    private static String level(AudioManager audio) {
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC) + " / "
                + audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                + (audio.isStreamMute(AudioManager.STREAM_MUSIC) ? " · Muted" : "");
    }
}
