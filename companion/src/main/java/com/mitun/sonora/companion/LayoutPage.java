package com.mitun.sonora.companion;

import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
import java.util.*;

final class LayoutPage {
    static void show(MainActivity host) {
        host.screen("App layout","Loading a preview…");
        host.work("Reading layout…",() -> {
            SonoraClient client=new SonoraClient(host.requireAdb());
            return new JSONObject[]{client.snapshot(),client.call("apps",new JSONObject())};
        },data -> editor(host,data[0],data[1].getJSONArray("apps")));
    }
    private static void editor(MainActivity host,JSONObject snapshot,JSONArray apps) throws Exception {
        LinearLayout page=host.screen("App layout","Tap an app to move, favourite or hide it. Favourites lead the grid. Save applies the preview; Cancel leaves the TV unchanged.");
        JSONObject values=snapshot.getJSONObject("values"); Map<String,String> labels=new HashMap<>(); List<String> installed=new ArrayList<>();
        for(int i=0;i<apps.length();i++) { JSONObject app=apps.getJSONObject(i); String pkg=app.getString("package"); installed.add(pkg); labels.put(pkg,app.getString("label")); }
        Collections.sort(installed,(a,b) -> labels.get(a).compareToIgnoreCase(labels.get(b)));
        List<String> hidden=new ArrayList<>(); JSONArray array=values.getJSONArray("hidden");
        for(int i=0;i<array.length();i++) hidden.add(array.getString(i));
        LayoutDraft draft=new LayoutDraft(installed,values.getString("order"),values.getString("favourites"),hidden);
        ListView list=new ListView(host); page.addView(list,new LinearLayout.LayoutParams(-1,host.getResources().getDisplayMetrics().heightPixels/2));
        refresh(host,list,draft,labels);
        PhoneUi.button(page,"Save layout",() -> {
            JSONObject patch=new JSONObject();
            try { patch.put("order",LayoutDraft.lines(draft.order)).put("favourites",LayoutDraft.lines(draft.favourites)).put("hidden",new JSONArray(draft.hidden)); }
            catch(JSONException e) { host.message("Could not prepare layout"); return; }
            host.work("Saving layout…",() -> new SonoraClient(host.requireAdb()).save(snapshot,patch),r -> { SettingsPage.show(host); host.message("Layout saved"); });
        });
        PhoneUi.button(page,"Cancel",() -> SettingsPage.show(host));
    }
    private static void refresh(MainActivity host,ListView list,LayoutDraft draft,Map<String,String> labels) {
        List<String> rows=draft.rows(); List<String> text=new ArrayList<>();
        for(String pkg:rows) text.add((labels.containsKey(pkg)?labels.get(pkg):pkg)+(draft.favourites.contains(pkg)?" · Favourite":"")+(draft.hidden.contains(pkg)?" · Hidden":""));
        list.setAdapter(new ArrayAdapter<>(host,android.R.layout.simple_list_item_1,text));
        list.setOnItemClickListener((parent,view,position,id) -> {
            String pkg=rows.get(position);
            new AlertDialog.Builder(host).setTitle(labels.containsKey(pkg)?labels.get(pkg):pkg).setItems(new String[]{"Move up","Move down",draft.favourites.contains(pkg)?"Remove favourite":"Make favourite",draft.hidden.contains(pkg)?"Show in Sonora":"Hide from Sonora"},(dialog,choice) -> {
                if(choice<2) draft.move(pkg,choice==0?-1:1); else if(choice==2) draft.favourite(pkg); else draft.hide(pkg);
                refresh(host,list,draft,labels);
            }).setNegativeButton("Cancel",null).show();
        });
    }
}
