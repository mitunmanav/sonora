package com.mitun.sonora.companion;

import android.text.InputType;
import android.widget.*;

final class ConnectionPage {
    static void show(MainActivity host) {
        LinearLayout page = host.screen("Connect","Control your TV over its authorised Android debugging connection. Same local network; no cloud account.");
        android.content.SharedPreferences prefs = host.getSharedPreferences("connection",0);
        EditText address = PhoneUi.field(page,"TV address",prefs.getString("host",""),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        EditText port = PhoneUi.field(page,"Connection port",prefs.getString("port",""),InputType.TYPE_CLASS_NUMBER);
        CheckBox legacy=new CheckBox(host); legacy.setText("Allow unencrypted legacy debugging on this trusted LAN");
        legacy.setTextColor(PhoneUi.MUTED); page.addView(legacy);
        PhoneUi.button(page,"Connect",() -> {
            if(!host.canStart()) return;
            final Endpoint endpoint;
            try { endpoint = new Endpoint(PhoneUi.value(address),PhoneUi.value(port)); }
            catch (IllegalArgumentException e) { host.message(e.getMessage()); return; }
            if (host.connected()) { host.message("Disconnect before changing the TV"); return; }
            AdbClient client = new AdbClient(host); host.adb=client;
            boolean allowLegacy=legacy.isChecked();
            host.work("Connecting… approve this phone on the TV if asked",() -> {
                try { client.connect(endpoint,allowLegacy); return true; }
                catch (Exception e) { client.close(); throw e; }
            }, value -> {
                prefs.edit().putString("host",endpoint.host).putString("port",Integer.toString(endpoint.port)).apply();
                host.connectionReady();
            });
        });
        PhoneUi.button(page,"Disconnect / cancel connection",host::disconnect);
        PhoneUi.text(page,"First-time wireless debugging pairing",20,PhoneUi.INK);
        PhoneUi.text(page,"On the TV: Developer options → Wireless debugging → Pair with pairing code. The pairing port and connection port are different. Older TVs may only support manufacturer network debugging.",15,PhoneUi.MUTED);
        EditText pairPort = PhoneUi.field(page,"Pairing port","",InputType.TYPE_CLASS_NUMBER);
        EditText code = PhoneUi.field(page,"Android debugging pairing code","",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        PhoneUi.button(page,"Pair phone",() -> {
            if(!host.canStart()) return;
            final Endpoint endpoint; final String pin=PhoneUi.value(code);
            try { endpoint = new Endpoint(PhoneUi.value(address),PhoneUi.value(pairPort)); }
            catch (IllegalArgumentException e) { host.message(e.getMessage()); return; }
            if (host.connected()) { host.message("Disconnect before pairing"); return; }
            AdbClient client = new AdbClient(host); host.adb=client;
            host.work("Pairing… keep the pairing screen open on the TV",() -> {
                try { client.pair(endpoint,pin); return true; } finally { client.close(); }
            }, value -> { host.adb=null; code.setText(""); host.message("Paired. Enter the connection port above, then Connect"); });
        });
        PhoneUi.text(page,"Connections stop when this app leaves the foreground. A document picker also disconnects; reconnect explicitly to send the selected file. Disable TV debugging when finished. Legacy network debugging is not encrypted by ADB; use only a trusted network.",14,PhoneUi.MUTED);
    }
}
