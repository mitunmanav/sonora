package com.mitun.sonora.tools;

import static com.mitun.sonora.DeviceChecks.onMain;

import android.app.Instrumentation;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Platform JSON and real Android Keystore checks. No real TV commands or credentials. */
public final class InputsChecks {
    public static void run(Instrumentation instrumentation, String address) {
        Bundle report = new Bundle();
        try {
            List<SonyTv.Input> inputs = SonyTv.parseInputs(new JSONArray("["
                    + "{\"uri\":\"extInput:hdmi?port=1\",\"title\":\"HDMI 1\",\"connection\":true},"
                    + "{\"uri\":\"extInput:cec?type=player&port=1\",\"title\":\"Player 1\"},"
                    + "{\"uri\":\"extInput:hdmi?port=1\",\"title\":\"Duplicate\"},"
                    + "{\"uri\":\"extInput:hdmi?port=2\",\"title\":\"HDMI 2\",\"label\":\"Console\"}]"));
            require(inputs.size() == 2, "CEC player/duplicate leaked into inputs");
            require(inputs.get(0).connected && !inputs.get(1).connected, "Connection state is wrong");
            require("HDMI 2 · Console".equals(inputs.get(1).title), "TV label lost");

            Context context = new ContextWrapper(instrumentation.getTargetContext()) {
                @Override public File getNoBackupFilesDir() {
                    File folder = new File(getCacheDir(), "sony-pairing-checks");
                    folder.mkdirs();
                    return folder;
                }
            };
            SonyPairing store = new SonyPairing(context);
            store.forget();
            require(store.load().length() == 0, "New pairing should be empty");
            JSONObject data = new JSONObject().put("cookie", "synthetic-test-secret").put("address", "192.168.1.2");
            store.save(data);
            require("synthetic-test-secret".equals(store.load().getString("cookie")), "Keystore round trip failed");
            File file = new File(context.getNoBackupFilesDir(), "sony-inputs");
            byte[] bytes;
            try (java.io.FileInputStream input = new java.io.FileInputStream(file);
                 java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
                byte[] buffer = new byte[1024];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                bytes = output.toByteArray();
            }
            require(!new String(bytes, StandardCharsets.ISO_8859_1).contains("synthetic-test-secret"), "Secret stored as text");
            bytes[bytes.length - 1] ^= 1;
            try (java.io.FileOutputStream output = new java.io.FileOutputStream(file)) { output.write(bytes); }
            boolean rejected = false;
            try { store.load(); } catch (Exception tampered) { rejected = true; }
            require(rejected, "Tampered secret accepted");
            store.forget();
            require(store.load().length() == 0, "Forget left credentials");
            SonyTv cancelled = new SonyTv("");
            cancelled.cancel();
            rejected = false;
            try { cancelled.inputs("192.168.1.2"); } catch (java.io.IOException expected) { rejected = true; }
            require(rejected, "Cancelled request reached network");
            String live = "";
            if (address != null) {
                SonyTv tv = new SonyTv("");
                List<String> found = tv.discover();
                require(found.contains(address), "Sony discovery did not find the TV");
                require(tv.inputs(address).size() >= 2, "Real TV HDMI inputs missing");
                checkUi(instrumentation);
                live = "PASS: live SSDP discovery, public HDMI status, saved app pairing, activity key routing and return-help layout\n";
            }
            report.putString("stream", "\nPASS: HDMI filtering, labels, connection state, Keystore encryption, tamper rejection, forget and cancellation\n" + live);
            instrumentation.finish(-1, report);
        } catch (Throwable failure) {
            report.putString("stream", "\nFAIL: " + failure + "\n");
            instrumentation.finish(0, report);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkUi(Instrumentation instrumentation) throws Exception {
        Activity activity = instrumentation.startActivitySync(new Intent(instrumentation.getTargetContext(), ToolActivity.class)
                .putExtra(ToolActivity.EXTRA_SCREEN, "inputs").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            waitFor(instrumentation, activity, "TV INPUTS REFRESHED");
            onMain(instrumentation, () -> {
                View root = activity.getWindow().getDecorView();
                require(findText(root, "Current input") != null, "Saved pairing did not read current input");
                TextView help = findText(root, "Switching hides Sonora.");
                require(help != null && help.getLayout() != null, "Return help missing");
                int[] location = new int[2];
                help.getLocationOnScreen(location);
                require(location[1] + help.getLayout().getHeight() <= root.getHeight(), "Return help is clipped");
                View focused = root.findFocus();
                require(focused != null && String.valueOf(focused.getContentDescription()).startsWith("HDMI 1"),
                        "Input row did not receive focus after loading");
                key(activity, KeyEvent.KEYCODE_DPAD_DOWN);
                focused = root.findFocus();
                require(focused != null && String.valueOf(focused.getContentDescription()).startsWith("HDMI 2"),
                        "Activity Down did not reach HDMI2");
                key(activity, KeyEvent.KEYCODE_DPAD_CENTER);
            });
            instrumentation.waitForIdleSync();
            // BACK cancels the real window's confirmation. Never issue a switch in this check.
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            instrumentation.waitForIdleSync();
        } finally {
            onMain(instrumentation, activity::finish);
        }
    }

    private static void waitFor(Instrumentation instrumentation, Activity activity, String text) throws Exception {
        boolean[] ready = {false};
        for (int i = 0; i < 100; i++) {
            onMain(instrumentation, () -> ready[0] = findText(activity.getWindow().getDecorView(), text) != null);
            if (ready[0]) return;
            Thread.sleep(100);
        }
        throw new AssertionError("Timed out waiting for " + text);
    }

    private static TextView findText(View view, String prefix) {
        if (view instanceof TextView && ((TextView) view).getText().toString().startsWith(prefix)) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findText(group.getChildAt(i), prefix);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void key(Activity activity, int code) {
        activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }
}
