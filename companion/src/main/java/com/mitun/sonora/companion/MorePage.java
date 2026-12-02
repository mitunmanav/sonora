package com.mitun.sonora.companion;

import android.widget.LinearLayout;
import org.json.*;
import java.text.DateFormat;
import java.util.Date;

final class MorePage {
    static void show(MainActivity host) {
        LinearLayout page=host.screen("More","Local history helps you find apps to restore. It is not a TV backup. No analytics or cloud synchronisation.");
        PhoneUi.button(page,"Connection / disconnect",() -> host.showPage("Connect"));
        PhoneUi.button(page,"Clear phone history",() -> host.confirm("Clear local history?","TV apps and settings are unchanged.",() -> { host.history.clear(); show(host); }));
        PhoneUi.button(page,"Licences and connection limits",() -> {
            LinearLayout about=host.screen("About","Sonora Companion · native Android · foreground connections only");
            PhoneUi.text(about,"ADB: LibADB Android 3.1.1, Apache-2.0 option. Cryptography: Bouncy Castle, SPAKE2-Java and Conscrypt. These libraries are phone-only. The ADB library has not undergone a security audit. Physical TV compatibility and memory use remain unverified.",16,PhoneUi.MUTED);
            try(java.io.InputStream in=host.getAssets().open("THIRD_PARTY_NOTICES.txt")) {
                java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream(); byte[] buffer=new byte[4096]; int count;
                while((count=in.read(buffer))!=-1) bytes.write(buffer,0,count);
                PhoneUi.text(about,new String(bytes.toByteArray(),java.nio.charset.StandardCharsets.UTF_8),13,PhoneUi.MUTED);
            } catch(Exception e) { PhoneUi.text(about,"Notices unavailable",14,PhoneUi.MUTED); }
            for(String file:new String[]{"Apache-2.0.txt","SPAKE2-LGPL-3.0.txt","GPL-3.0.txt","Bouncy-Castle.txt","Conscrypt.txt"})
                PhoneUi.button(about,file,() -> {
                    LinearLayout licence=host.screen("Licence",file);
                    try(java.io.InputStream in=host.getAssets().open(file)) {
                        java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream(); byte[] buffer=new byte[4096]; int count;
                        while((count=in.read(buffer))!=-1) bytes.write(buffer,0,count);
                        PhoneUi.text(licence,new String(bytes.toByteArray(),java.nio.charset.StandardCharsets.UTF_8),13,PhoneUi.MUTED);
                    } catch(Exception e) { host.message("Licence text is unavailable"); }
                });
        });
        try {
            JSONArray entries=host.history.entries();
            for(int i=0;i<entries.length();i++) {
                JSONObject item=entries.getJSONObject(i);
                String pkg=item.getString("package"),operation=item.getString("operation"); boolean success=item.getBoolean("success");
                PhoneUi.text(page,DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(item.getLong("time")))
                        +" · "+operation+" · "+(success?"confirmed":"failed or unknown")+"\n"+pkg,14,PhoneUi.MUTED);
                if(success && operation.equals("disable")) PhoneUi.button(page,"Restore "+pkg,() -> host.confirm("Restore app?",pkg,() ->
                        host.work("Restoring app…",() -> { new TvApps(host.requireAdb()).change("restore",pkg); host.history.record("restore",pkg,true); return true; },r -> { show(host); host.message("TV confirmed restoration"); })));
            }
            if(entries.length()==0) PhoneUi.text(page,"No administration history yet",16,PhoneUi.MUTED);
        } catch(JSONException invalid) { host.message("Local history is unavailable; clear it to start again"); }
    }
}
