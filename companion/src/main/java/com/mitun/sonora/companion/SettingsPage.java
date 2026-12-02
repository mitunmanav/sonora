package com.mitun.sonora.companion;

import android.content.Intent;
import android.text.InputType;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The editor holds a preview and revision. Only Save mutates the TV. */
final class SettingsPage {
    private static final String[][] FIELDS={
            {"light","Light appearance"},{"reduce_motion","Reduced motion"},{"files","Files enabled"},
            {"search_key","Remote Search key"},{"clock24","24-hour clock"},{"show_date","Show date"},{"show_seconds","Show seconds"},
            {"columns","Grid columns"},{"labels","App names"},
            {"performance","Performance tier"},{"mode","Mode"},
            {"wallpaper","Wallpaper"},{"wallpaper_uri","Custom wallpaper URI on TV"},
            {"ss_delay","Screen saver delay · seconds, 0 off"},{"ss_scene","Scene duration · seconds, 15–86400"},
            {"ss_clock","Saver clock"},{"ss_photo_source","Saver photos"},
            {"ss_photo_folder","TV photo folder"},{"ss_hidden","Excluded saver scenes · one name per line"}};

    static void show(MainActivity host) {
        LinearLayout page=host.screen("Sonora","Allow phone control in Sonora Quick settings to edit your TV.");
        for(String[] route:new String[][]{{"Open settings on TV","settings"},{"Open Inputs on TV","inputs"},{"Open Sound on TV","sound"},{"Open Files on TV","files"},{"Open screen saver settings","saver"}})
            PhoneUi.button(page,route[0],() -> host.work("Opening TV screen…",() -> new SonoraClient(host.requireAdb()).call("open",new JSONObject().put("screen",route[1])),r -> host.message("TV screen opened")));
        PhoneUi.button(page,"Edit app order, favourites and hidden tiles",() -> LayoutPage.show(host));
        PhoneUi.button(page,"Load preferences",() -> host.work("Reading Sonora preferences…",() -> new SonoraClient(host.requireAdb()).snapshot(),snapshot -> editor(host,snapshot)));
        PhoneUi.button(page,"Export configuration",() -> host.work("Reading configuration…",() -> new SonoraClient(host.requireAdb()).snapshot(),snapshot ->
                host.document(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE)
                        .putExtra(Intent.EXTRA_TITLE,"sonora-configuration.json"),uri -> host.work("Writing backup…",() -> {
                    JSONObject backup=new JSONObject().put("version",snapshot.getInt("version")).put("values",snapshot.getJSONObject("values"));
                    try(OutputStream out=host.getContentResolver().openOutputStream(uri,"w")) {
                        if(out==null) throw new IOException("Cannot write the backup"); out.write(backup.toString(2).getBytes(StandardCharsets.UTF_8));
                    } return true;
                },r -> host.message("Configuration exported. Pairing secrets are excluded")))));
        PhoneUi.button(page,"Restore configuration",() -> host.document(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),uri ->
                host.work("Reading backup…",() -> {
                    try(InputStream in=host.getContentResolver().openInputStream(uri)) {
                        if(in==null) throw new IOException("Cannot read this backup");
                        ByteArrayOutputStream bytes=new ByteArrayOutputStream(); byte[] buffer=new byte[4096]; int count;
                        while((count=in.read(buffer))!=-1) { if(bytes.size()+count>65536) throw new IOException("Backup is too large"); bytes.write(buffer,0,count); }
                        JSONObject backup=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
                        if(backup.getInt("version")!=1 || !backup.has("values")) throw new IOException("Unsupported backup version"); return backup;
                    }
                },backup -> host.withConnection(() -> host.confirm("Restore Sonora configuration?","Replaces the included Sonora preferences. Other apps' data and pairing secrets are not restored.",() ->
                        host.work("Restoring configuration…",() -> {
                            SonoraClient client=new SonoraClient(host.requireAdb()); return client.save(client.snapshot(),backup.getJSONObject("values"));
                        },r -> host.message("Configuration restored")))))));
    }
    private static void editor(MainActivity host,JSONObject snapshot) throws JSONException {
        LinearLayout page=host.screen("Preferences","Edit freely, then Save once. Cancel leaves TV preferences unchanged. TV changes since loading cause a conflict rather than being overwritten.");
        JSONObject values=snapshot.getJSONObject("values"); Map<String,android.view.View> controls=new LinkedHashMap<>();
        for(String[] item:FIELDS) {
            String key=item[0]; Object value=values.get(key);
            if(value instanceof Boolean) {
                Switch toggle=new Switch(host); toggle.setText(item[1]); toggle.setTextColor(PhoneUi.INK); toggle.setTextSize(16);
                toggle.setChecked((Boolean)value); toggle.setMinHeight(PhoneUi.dp(host,48)); page.addView(toggle); controls.put(key,toggle);
            } else if(choices(key)!=null) {
                PhoneUi.text(page,item[1],14,PhoneUi.MUTED);
                Spinner choice=new Spinner(host); String[] options=choices(key);
                choice.setAdapter(new ArrayAdapter<>(host,android.R.layout.simple_spinner_dropdown_item,options));
                int index=((Number)value).intValue()+(key.equals("wallpaper")||key.equals("performance")?1:0);
                if(key.equals("columns")) index=((Number)value).intValue()==0?0:((Number)value).intValue()-1;
                choice.setSelection(Math.max(0,Math.min(options.length-1,index))); page.addView(choice); controls.put(key,choice);
            } else controls.put(key,PhoneUi.field(page,item[1],value.toString(),value instanceof Number
                    ?InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_SIGNED:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE));
        }
        PhoneUi.button(page,"Save preferences",() -> {
            JSONObject patch=new JSONObject();
            try {
                for(Map.Entry<String,android.view.View> entry:controls.entrySet()) {
                    String key=entry.getKey(); android.view.View control=entry.getValue();
                    if(control instanceof Switch) patch.put(key,((Switch)control).isChecked());
                    else if(control instanceof Spinner) {
                        int selected=((Spinner)control).getSelectedItemPosition();
                        if(key.equals("wallpaper")||key.equals("performance")) selected--;
                        if(key.equals("columns")) selected=selected==0?0:selected+1;
                        patch.put(key,selected);
                    } else patch.put(key,values.get(key) instanceof Number?Integer.valueOf(PhoneUi.value((EditText)control)):PhoneUi.value((EditText)control));
                }
            } catch(Exception invalid) { host.message("Enter valid numbers before saving"); return; }
            host.work("Saving preferences…",() -> new SonoraClient(host.requireAdb()).save(snapshot,patch),r -> { show(host); host.message("Preferences saved"); });
        });
        PhoneUi.button(page,"Cancel",() -> show(host));
    }
    private static String[] choices(String key) {
        switch(key) {
            case "columns": return new String[]{"Automatic","2","3","4","5","6","7","8"};
            case "labels": return new String[]{"Off","Focused app","All apps"};
            case "performance": return new String[]{"Automatic","LOW · simple effects","MID","HIGH"};
            case "mode": return new String[]{"Default","Technical"};
            case "wallpaper": return new String[]{"Custom photo","Ngorongoro, Tanzania","Vigo di Fassa, Italy","Zhuravlyne Lake, Ukraine","Punjab, India","Dülmen, Germany"};
            case "ss_clock": return new String[]{"On input","Always","Never"};
            case "ss_photo_source": return new String[]{"Bundled scenes","Device photos","Both"};
            default: return null;
        }
    }
}
