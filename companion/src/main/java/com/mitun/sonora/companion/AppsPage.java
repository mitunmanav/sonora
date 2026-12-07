package com.mitun.sonora.companion;

import android.content.Intent;
import android.text.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

final class AppsPage {
    static void show(MainActivity host) {
        LinearLayout page = host.screen("Apps","Manage apps for the current TV user.");
        PhoneUi.button(page,"Install / update an APK",() -> host.document(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/vnd.android.package-archive").addCategory(Intent.CATEGORY_OPENABLE),uri ->
                host.withConnection(() -> host.confirm("Install selected APK?","Android checks the package and signing key. Existing app data is kept for a compatible update.",() -> host.work("Uploading and installing…",() -> {
                    try (java.io.InputStream in=host.getContentResolver().openInputStream(uri)) {
                        if (in==null) throw new java.io.IOException("Cannot read the selected APK"); new TvApps(host.requireAdb()).install(in);
                    } return true;
                },r -> { host.history.record("install","selected APK",true); host.message("Android confirmed installation"); })))));
        EditText filter=PhoneUi.field(page,"Find a package","",InputType.TYPE_CLASS_TEXT);
        LinearLayout list=PhoneUi.column(host); page.addView(list);
        AtomicReference<List<TvApps.App>> current=new AtomicReference<>(Collections.emptyList());
        filter.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {
                List<TvApps.App> apps=current.get();
                if (!apps.isEmpty()) render(host,list,apps,s.toString());
            }
            public void afterTextChanged(Editable e) {}
        });
        PhoneUi.button(page,"Refresh apps",() -> load(host,list,filter,current));
        if (host.connected()) load(host,list,filter,current);
    }
    private static void load(MainActivity host,LinearLayout list,EditText filter,AtomicReference<List<TvApps.App>> current) {
        host.work("Reading TV apps…",() -> new TvApps(host.requireAdb()).list(),apps -> {
            current.set(apps);
            render(host,list,apps,PhoneUi.value(filter));
            host.message(apps.size()+" packages · tap one for actions");
        });
    }
    private static void render(MainActivity host,LinearLayout list,List<TvApps.App> apps,String filter) {
        list.removeAllViews(); int count=0;
        String needle=filter.toLowerCase(Locale.ROOT);
        for (TvApps.App app:apps) if (app.pkg.toLowerCase(Locale.ROOT).contains(needle)) {
            if (++count>150) { PhoneUi.text(list,"Narrow the filter to see more packages",14,PhoneUi.MUTED); break; }
            PhoneUi.row(list,app.pkg,app.enabled?"Enabled":"Disabled",() -> actions(host,app));
        }
    }
    private static void actions(MainActivity host,TvApps.App app) {
        String[] labels={"Launch",app.enabled?"Disable on TV":"Restore on TV","Uninstall for current user","Clear app data"};
        new android.app.AlertDialog.Builder(host).setTitle(app.pkg).setItems(labels,(d,index) -> {
            if (index==0) {
                host.work("Opening app…",() -> host.requireAdb().shell("monkey -p "+Commands.quote(app.pkg)+" -c android.intent.category.LEANBACK_LAUNCHER 1"),r -> host.message("Launch requested; check the TV")); return;
            }
            String action=index==1?(app.enabled?"disable":"restore"):index==2?"uninstall":"clear";
            host.confirm(labels[index]+"?",index==3?"This permanently removes this app's data for the current TV user. It cannot be undone.":
                    index==2?"This removes the app for the current TV user. Its app data may be removed. A built-in system copy can remain.":
                    app.enabled?"The app stays installed but cannot be opened. Restore turns it back on.":"Restore the app's Android enabled state.",() ->
                    host.work("Applying change…",() -> {
                        try { new TvApps(host.requireAdb()).change(action,app.pkg); host.history.record(action,app.pkg,true); }
                        catch(Exception error) { host.history.record(action,app.pkg,false); throw error; } return true;
                    },r -> { show(host); host.message("TV confirmed the change"); }));
        }).setNegativeButton("Cancel",null).show();
    }
}
