package com.mitun.sonora.companion;

import android.util.Base64;
import org.json.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Explicit shell calls only: no exported broadcasts, preference-file access or TV daemon. */
final class SonoraClient {
    private final AdbClient adb;
    SonoraClient(AdbClient adb) { this.adb = adb; }
    JSONObject call(String method, JSONObject data) throws Exception {
        if (!method.matches("snapshot|apply|search|open|volume|apps")) throw new IllegalArgumentException("Unsupported Sonora operation");
        String payload = Base64.encodeToString(data.toString().getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        if (payload.length() > 90000) throw new IOException("Configuration is too large");
        String result = adb.shell("content call --uri content://com.mitun.sonora.companion --method " + method
                + " --arg " + Commands.quote(payload));
        int start = result.indexOf("data=");
        if (start < 0) throw new IOException("Open Quick settings → Phone companion → Allow on the TV. Keep Sonora visible");
        String encoded = result.substring(start + 5).split("[^A-Za-z0-9+/=]", 2)[0];
        JSONObject response = new JSONObject(new String(Base64.decode(encoded, Base64.NO_WRAP), StandardCharsets.UTF_8));
        if (!response.optBoolean("ok")) throw new IOException(response.optString("error","Sonora could not complete the request"));
        return response;
    }
    JSONObject snapshot() throws Exception { return call("snapshot", new JSONObject()); }
    JSONObject save(JSONObject previous, JSONObject values) throws Exception {
        return call("apply", new JSONObject().put("version", 1).put("revision", previous.getString("revision")).put("values", values));
    }
}
