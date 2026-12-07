package com.mitun.sonora;

import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.util.Base64;
import com.mitun.sonora.tools.ToolActivity;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** ADB shell-only, foreground-only bridge. No sockets and no background execution. */
public final class CompanionProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (Binder.getCallingUid() != 2000) throw new SecurityException("Only the authorised Android shell may call this bridge");
        Bundle result = new Bundle();
        try {
            if (arg != null && arg.length() > 90000) throw new IllegalArgumentException("Request is too large");
            JSONObject request = arg == null || arg.isEmpty() ? new JSONObject()
                    : new JSONObject(new String(Base64.decode(arg, Base64.NO_WRAP), StandardCharsets.UTF_8));
            Activity owner = CompanionAccess.owner(); long generation = CompanionAccess.generation();
            if (owner == null) throw new IllegalStateException("Open Quick settings and enable Phone companion on the TV");
            JSONObject apps=method.equals("apps")?apps(owner):null;
            // Cancelled FutureTask never runs a queued mutation after a caller's timeout.
            FutureTask<JSONObject> task = new FutureTask<>(() -> {
                if (CompanionAccess.owner() != owner || CompanionAccess.generation() != generation)
                    throw new IllegalStateException("Sonora session ended");
                return apps!=null?apps:execute(owner, method, request);
            });
            if (Looper.myLooper() == Looper.getMainLooper()) task.run(); else owner.runOnUiThread(task);
            JSONObject response;
            try { response = task.get(3, TimeUnit.SECONDS); }
            finally { if (!task.isDone()) task.cancel(false); }
            response.put("ok", true);
            result.putString("data", Base64.encodeToString(response.toString().getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP));
        } catch (Exception error) {
            Throwable reason = error instanceof ExecutionException ? error.getCause() : error;
            String message=reason instanceof IllegalArgumentException || reason instanceof IllegalStateException
                    ? reason.getMessage() : "Request failed or timed out. Refresh before retrying";
            try { result.putString("data",Base64.encodeToString(new JSONObject().put("ok",false).put("error",message)
                    .toString().getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP)); }
            catch(JSONException impossible) { throw new IllegalStateException("Could not encode result"); }
        }
        return result;
    }

    private JSONObject apps(Activity owner) throws Exception {
        android.content.pm.PackageManager pm=owner.getPackageManager(); JSONArray apps=new JSONArray();
        String self=owner.getPackageName();
        java.util.List<android.content.pm.ResolveInfo> entries=new ArrayList<>(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),0));
        entries.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
        Set<String> seen=new HashSet<>(); int bytes=0;
        for(android.content.pm.ResolveInfo info:entries) {
            if(info==null || info.activityInfo==null) continue;
            String pkg=info.activityInfo.packageName;
            if(pkg==null || pkg.equals(self) || !seen.add(pkg)) continue;
            String label=pkg;
            try { CharSequence cs=info.loadLabel(pm); if(cs!=null && cs.length()>0) label=cs.toString(); }
            catch(Exception ignored) {}
            if(label.length()>128) label=label.substring(0,128);
            bytes+=pkg.length()+label.length();
            if(apps.length()>=1000 || bytes>48000) throw new IllegalStateException("Too many apps to edit in one request");
            apps.put(new JSONObject().put("package",pkg).put("label",label));
        }
        return new JSONObject().put("apps",apps);
    }

    private static Map<String,Object> currentSnapshot(Activity activity, SharedPreferences prefs) {
        Map<String,Object> current = CompanionConfiguration.snapshot(prefs.getAll());
        if (!prefs.contains("clock24")) current.put("clock24", new Prefs(activity).clock24());
        return current;
    }

    private JSONObject execute(Activity activity, String method, JSONObject request) throws Exception {
        SharedPreferences prefs = activity.getSharedPreferences("sonora", Context.MODE_PRIVATE);
        Map<String,Object> current = currentSnapshot(activity, prefs);
        String revision = CompanionConfiguration.revision(current);
        if (method.equals("snapshot")) return snapshot(current, revision);
        if (method.equals("apply")) {
            if (request.getInt("version") != CompanionConfiguration.VERSION) throw new IllegalArgumentException("Unsupported backup version");
            if (!revision.equals(request.getString("revision"))) throw new IllegalStateException("Settings changed on the TV. Refresh before saving");
            JSONObject values = request.getJSONObject("values"); Map<String,Object> patch = new LinkedHashMap<>();
            Iterator<String> keys = values.keys();
            while (keys.hasNext()) {
                String key = keys.next(); Object value = values.get(key);
                if (key.equals("hidden") && value instanceof JSONArray) {
                    Set<String> set = new HashSet<>(); JSONArray array = (JSONArray) value;
                    if (array.length() > 1000) throw new IllegalArgumentException("Too many hidden apps");
                    for (int i = 0; i < array.length(); i++) set.add(array.getString(i)); value = set;
                }
                patch.put(key, value);
            }
            patch = CompanionConfiguration.validate(patch);
            SharedPreferences.Editor editor = prefs.edit();
            for (Map.Entry<String,Object> item : patch.entrySet()) {
                Object value = item.getValue(); String key = item.getKey();
                if (value instanceof Boolean) editor.putBoolean(key, (Boolean)value);
                else if (value instanceof Integer) editor.putInt(key, (Integer)value);
                else if (value instanceof Set) {
                    Set<String> strings = new HashSet<>();
                    for (Object s : (Set<?>) value) strings.add(String.valueOf(s));
                    editor.putStringSet(key, strings);
                }
                else if (value.equals("") && (key.equals("wallpaper_uri") || key.equals("ss_photo_folder"))) editor.remove(key);
                else editor.putString(key, (String)value);
            }
            editor.apply();
            DeviceTier.refresh();
            current = currentSnapshot(activity, prefs);
            JSONObject response = snapshot(current, CompanionConfiguration.revision(current));
            activity.recreate();
            return response;
        }
        if (method.equals("search")) {
            String text = request.getString("text");
            if (text.length() > 256) throw new IllegalArgumentException("Search text is too long");
            if (!(activity instanceof HomeActivity)) throw new IllegalStateException("Return to Sonora Home before searching");
            ((HomeActivity)activity).companionSearch(text); return new JSONObject();
        }
        if (method.equals("open")) {
            String screen = request.getString("screen");
            if (!Arrays.asList("settings", "quick", "sound", "inputs", "apps", "files", "saver", "wizard").contains(screen))
                throw new IllegalArgumentException("Unknown screen");
            if(activity instanceof ToolActivity) ((ToolActivity)activity).openCompanionScreen(screen);
            else ToolActivity.open(activity, screen);
            return new JSONObject();
        }
        if (method.equals("volume")) {
            AudioManager audio = (AudioManager)activity.getSystemService(Context.AUDIO_SERVICE);
            if (audio == null || audio.isVolumeFixed()) throw new IllegalStateException("Use the TV or receiver's volume control");
            int delta = request.optInt("delta", 0);
            if (delta < -1 || delta > 1) throw new IllegalArgumentException("Invalid volume change");
            if (delta != 0) audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    delta > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
            return new JSONObject().put("volume", audio.getStreamVolume(AudioManager.STREAM_MUSIC))
                    .put("max", audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        }
        throw new IllegalArgumentException("Unknown companion operation");
    }

    private JSONObject snapshot(Map<String,Object> current, String revision) throws JSONException {
        JSONObject values = new JSONObject();
        for (Map.Entry<String,Object> item : current.entrySet())
            values.put(item.getKey(), item.getValue() instanceof Set ? new JSONArray((Set<?>)item.getValue()) : item.getValue());
        return new JSONObject().put("version", CompanionConfiguration.VERSION).put("revision", revision).put("values", values);
    }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { throw new SecurityException("Unsupported operation"); }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { throw new SecurityException("Unsupported operation"); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new SecurityException("Unsupported operation"); }
    @Override public int delete(Uri u, String s, String[] a) { throw new SecurityException("Unsupported operation"); }
}
