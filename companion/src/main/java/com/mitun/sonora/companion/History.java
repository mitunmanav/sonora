package com.mitun.sonora.companion;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.util.*;

/** Local bounded results, never commands, PINs, paths, cookies or private app data. */
final class History {
    private final android.content.SharedPreferences prefs;
    History(Context context) { prefs = context.getSharedPreferences("admin-history", Context.MODE_PRIVATE); }
    synchronized void record(String operation, String pkg, boolean success) {
        try {
            JSONArray previous = new JSONArray(prefs.getString("entries", "[]")); JSONArray next = new JSONArray();
            next.put(new JSONObject().put("time", System.currentTimeMillis()).put("operation", operation)
                    .put("package", pkg).put("success", success));
            for (int i = 0; i < Math.min(previous.length(), 99); i++) next.put(previous.get(i));
            prefs.edit().putString("entries", next.toString()).apply();
        } catch (JSONException ignored) { prefs.edit().remove("entries").apply(); }
    }
    JSONArray entries() throws JSONException { return new JSONArray(prefs.getString("entries", "[]")); }
    void clear() { prefs.edit().clear().apply(); }
}
