package com.mitun.sonora.tools;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import com.mitun.sonora.SonyInputs;
import com.mitun.sonora.ui.SettingRow;
import com.mitun.sonora.ui.Theme;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The physical TV's HDMI ports. All network work starts with a visible user action. */
final class InputsPanel {
    private final ToolActivity host;
    private final SonyPairing pairing;
    private final String clientId = "Sonora:" + UUID.randomUUID();
    private String address = "", cookie = "", current = "", home = "";
    private String status = "Sony BRAVIA on your home network";
    private List<SonyTv.Input> inputs = new ArrayList<>();
    private SonyTv active;
    private Thread worker;
    private AlertDialog dialog;
    private boolean loaded;

    InputsPanel(ToolActivity host) { this.host = host; pairing = new SonyPairing(host); }

    void show() {
        host.stack().pushSettings("Inputs", rows());
        if (!loaded) {
            start("Reading saved TV…", tv -> {
                JSONObject saved;
                try { saved = pairing.load(); }
                catch (Exception invalid) {
                    return () -> { loaded = true; status = "Saved pairing is unavailable. Pair again."; render(); };
                }
                final JSONObject data = saved;
                return () -> {
                    loaded = true;
                    address = data.optString("address"); cookie = data.optString("cookie");
                    home = data.optString("home");
                    status = "Sony BRAVIA on your home network";
                    if (!address.isEmpty()) refresh(); else render();
                };
            });
        } else if (!address.isEmpty()) refresh();
    }

    private List<SettingRow> rows() {
        List<SettingRow> rows = new ArrayList<>();
        rows.add(SettingRow.header(status));
        String returnInput = "the stick's HDMI input";
        for (SonyTv.Input input : inputs) if (input.uri.equals(home)) returnInput = input.title;
        rows.add(SettingRow.note("Switching hides Sonora. Return: stick Home with BRAVIA Sync, "
                + "or TV remote → Input → " + returnInput + ". Local network only. No Remote Start."));
        if (active == null) {
            for (SonyTv.Input input : inputs) {
                rows.add(SettingRow.push(input.title, input.uri.equals(current) ? "Current input"
                        : input.connected ? "Connected" : "No signal reported", () -> select(input)));
            }
            rows.add(SettingRow.action("Find Sony TV", this::discover));
            rows.add(SettingRow.push("TV address", address.isEmpty() ? "Not set" : address, this::enterAddress));
            if (!address.isEmpty()) {
                if (cookie.isEmpty()) rows.add(SettingRow.action("Pair with TV", this::beginPair));
                rows.add(SettingRow.action("Refresh inputs", this::refresh));
                rows.add(SettingRow.action("Forget TV", this::forget));
            }
        }
        return rows;
    }

    private void render() {
        if ("Inputs".equals(host.stack().topTitle())) host.stack().refreshSettings("Inputs", rows());
    }

    private interface Work { Runnable run(SonyTv tv) throws Exception; }

    private void start(String message, Work work) {
        if (active != null) return;
        SonyTv tv = new SonyTv(cookie);
        active = tv;
        status = message;
        render();
        worker = new Thread(() -> {
            Runnable result;
            try { result = work.run(tv); }
            catch (SonyTv.PairingRequired required) {
                result = () -> { cookie = ""; status = "Pair with the TV to control its inputs"; render(); };
            } catch (Exception error) {
                // Never show response bodies, cookies, PINs or arbitrary server text.
                final String reason = error instanceof java.net.SocketTimeoutException ? "TV timed out. Try again."
                        : error instanceof java.net.ConnectException ? "Cannot reach TV. Check its address and network."
                        : error instanceof java.io.IOException ? error.getMessage() : "TV response or saved pairing is unavailable.";
                result = () -> { status = reason == null ? "TV request failed. Try again." : reason; render(); };
            }
            Runnable done = result;
            host.runOnUiThread(() -> {
                if (active != tv) return;
                active = null; worker = null;
                if (!host.isFinishing() && !host.isDestroyed() && "Inputs".equals(host.stack().topTitle())) done.run();
            });
        }, "sonora-inputs");
        worker.start();
    }

    private void refresh() {
        final String target = address;
        start("Reading TV inputs…", tv -> {
            List<SonyTv.Input> found = tv.inputs(target);
            String playing = "";
            boolean needsPairing = false;
            try { playing = tv.current(target); } catch (SonyTv.PairingRequired required) { needsPairing = true; }
            final String actual = playing;
            final boolean pair = needsPairing;
            return () -> {
                inputs = found; current = actual;
                if (pair) cookie = "";
                status = found.isEmpty() ? "This TV reports no HDMI inputs."
                        : pair ? "Inputs found. Pair with the TV to switch them." : "TV inputs refreshed";
                render();
            };
        });
    }

    private void discover() {
        start("Looking for Sony TVs…", tv -> {
            List<String> found = tv.discover();
            return () -> {
                status = found.isEmpty() ? "No Sony TV found. Enter its address from TV network settings."
                        : "Choose your Sony TV";
                render();
                if (found.size() == 1) useAddress(found.get(0));
                else if (!found.isEmpty()) host.stack().post(() -> {
                    // Let refreshSettings' posted focus request settle before opening a picker.
                    if ("Inputs".equals(host.stack().topTitle())) {
                        host.choose("Sony TV", found.toArray(new String[0]), 0,
                                index -> useAddress(found.get(index)));
                    }
                });
            };
        });
    }

    private void enterAddress() {
        prompt("TV address", "Private IPv4 address from TV network settings", address, false, value -> {
            try { useAddress(SonyInputs.address(value)); }
            catch (IllegalArgumentException invalid) { status = invalid.getMessage(); render(); }
        });
    }

    private void useAddress(String value) {
        if (!address.equals(value)) {
            cookie = ""; current = ""; home = ""; inputs.clear();
        }
        address = value;
        refresh();
    }

    private void beginPair() {
        final String target = address;
        // Discard an expired cookie before asking for a fresh challenge.
        cookie = "";
        start("Asking TV for a pairing PIN…", tv -> {
            try {
                String credential = tv.pair(target, clientId, "");
                return finishPair(tv, target, credential);
            } catch (SonyTv.PairingRequired expected) {
                return this::enterPin;
            }
        });
    }

    private void enterPin() {
        status = "Enter the PIN shown on your TV";
        render();
        prompt("Pair with Sony TV", "Enter the new PIN shown on your TV. No Remote Start needed.", "", true, pin -> {
            if (!pin.matches("[0-9]{4,8}")) { status = "PIN must contain 4 to 8 digits. Pair again to retry."; render(); return; }
            final String target = address;
            start("Pairing with TV…", tv -> finishPair(tv, target, tv.pair(target, clientId, pin)));
        });
    }

    private Runnable finishPair(SonyTv tv, String target, String credential) throws Exception {
        List<SonyTv.Input> found = tv.inputs(target);
        String playing = tv.current(target);
        String returnUri = SonyInputs.isHdmi(playing) ? playing : "";
        tv.check();
        pairing.save(new JSONObject().put("address", target).put("cookie", credential).put("home", returnUri));
        return () -> {
            cookie = credential; inputs = found; current = playing; home = returnUri;
            status = "Paired with Sony TV"; render();
        };
    }

    private void select(SonyTv.Input input) {
        if (cookie.isEmpty()) { beginPair(); return; }
        // Confirmation keeps the return instructions visible before Sonora disappears.
        dialog = new AlertDialog.Builder(host).setTitle("Switch to " + input.title + "?")
                .setMessage("Sonora will disappear. Try the stick's Home button to return. "
                        + "If BRAVIA Sync does not respond, use the TV remote's Input button to choose the stick's HDMI input.")
                .setNegativeButton("Cancel", null).setPositiveButton("Switch", (d, which) -> {
                    final String target = address;
                    start("Switching to " + input.title + "…", tv -> {
                        boolean confirmed = tv.switchTo(target, input.uri);
                        return () -> {
                            current = confirmed ? input.uri : "";
                            status = confirmed ? "TV confirmed " + input.title
                                    : "Command sent. TV has not confirmed the input. Check with the TV remote.";
                            render();
                        };
                    });
                }).create();
        showDialog();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
    }

    private interface TextResult { void accept(String value); }

    private void prompt(String title, String message, String initial, boolean pin, TextResult result) {
        EditText input = new EditText(host);
        input.setSingleLine(true);
        input.setInputType(pin ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(initial);
        input.setContentDescription(title);
        dialog = new AlertDialog.Builder(host).setTitle(title).setMessage(message).setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(pin ? "Pair" : "Connect", (d, which) -> result.accept(input.getText().toString().trim()))
                .create();
        showDialog();
    }

    private void showDialog() {
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Theme.modal()));
        themeDialog(dialog.getWindow().getDecorView());
    }

    private void themeDialog(View view) {
        if (view instanceof TextView) ((TextView) view).setTextColor(Theme.ink());
        if (view instanceof EditText) view.setBackgroundTintList(ColorStateList.valueOf(Theme.inkSecondary()));
        if (view instanceof Button) {
            int[][] states = {new int[]{android.R.attr.state_focused},
                    new int[]{android.R.attr.state_pressed}, new int[]{}};
            ((Button) view).setTextColor(new ColorStateList(states,
                    new int[]{Theme.INK_ON_FOCUS, Theme.INK_ON_FOCUS, Theme.ink()}));
            StateListDrawable background = new StateListDrawable();
            background.addState(states[0], new ColorDrawable(Color.WHITE));
            background.addState(states[1], new ColorDrawable(Color.WHITE));
            background.addState(states[2], new ColorDrawable(Color.TRANSPARENT));
            view.setBackground(background);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) themeDialog(group.getChildAt(i));
        }
    }

    private void forget() {
        start("Forgetting TV…", tv -> {
            pairing.forget();
            return () -> {
                address = ""; cookie = ""; current = ""; home = ""; inputs.clear();
                status = "TV forgotten on this device. Remove Sonora in the TV's registered devices to revoke access.";
                render();
            };
        });
    }

    void stop() {
        SonyTv tv = active;
        active = null;
        if (tv != null) tv.cancel();
        if (worker != null) { worker.interrupt(); worker = null; status = "Request stopped. Refresh to check TV."; }
        if (dialog != null) { dialog.dismiss(); dialog = null; }
    }

    void resumed() { if ("Inputs".equals(host.stack().topTitle())) render(); }
}
