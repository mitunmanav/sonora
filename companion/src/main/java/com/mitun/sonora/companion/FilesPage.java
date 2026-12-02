package com.mitun.sonora.companion;

import android.app.AlertDialog;
import android.content.Intent;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.widget.*;
import java.io.*;

final class FilesPage {
    static void show(MainActivity host,String path) {
        LinearLayout page=host.screen("Files","Browse accessible shared storage on your TV.");
        EditText folder=PhoneUi.field(page,"TV folder",path,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        PhoneUi.button(page,"Open folder",() -> show(host,PhoneUi.value(folder)));
        PhoneUi.button(page,"Parent folder",() -> {
            String here=PhoneUi.value(folder); int slash=here.lastIndexOf('/');
            show(host,slash>0?here.substring(0,slash):"/sdcard");
        });
        PhoneUi.button(page,"Upload a file",() -> host.document(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),uri ->
                host.withConnection(() -> askPath(host,"Upload to TV","Full destination path",path+"/uploaded-file",target ->
                        host.work("Uploading…",() -> {
                            try(InputStream in=host.getContentResolver().openInputStream(uri)) {
                                if(in==null) throw new IOException("Cannot read the selected document"); new TvFiles(host.requireAdb()).upload(target,in);
                            } return true;
                        },r -> { show(host,path); host.message("Upload confirmed"); })))));
        PhoneUi.button(page,"New folder",() -> askPath(host,"New folder","Full folder path",path+"/New folder",target ->
                host.work("Creating folder…",() -> { new TvFiles(host.requireAdb()).mkdir(target); return true; },r -> show(host,path))));
        LinearLayout list=PhoneUi.column(host); page.addView(list);
        if(host.connected()) host.work("Reading folder…",() -> new TvFiles(host.requireAdb()).list(path),entries -> {
            for(AdbSync.Entry entry:entries) {
                String full=(path.endsWith("/")?path:path+"/")+entry.name;
                PhoneUi.row(list,entry.name,entry.directory()?"Folder":entry.size+" bytes",() -> {
                    if(entry.directory()) show(host,full);
                    else if(entry.regular()) actions(host,path,full,entry.name);
                    else host.message("Special files and symbolic links are not supported");
                });
            }
            host.message(entries.isEmpty()?"Folder is empty":entries.size()+" entries");
        });
    }
    private static void actions(MainActivity host,String folder,String path,String name) {
        String[] labels={"Download","Rename / move","Copy","Delete","Use as Sonora wallpaper"};
        new AlertDialog.Builder(host).setTitle(name).setItems(labels,(dialog,which) -> {
            if(which==0) host.document(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream")
                    .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name),uri -> host.withConnection(() ->
                    host.work("Downloading…",() -> {
                        try(OutputStream out=host.getContentResolver().openOutputStream(uri,"w")) {
                            if(out==null) throw new IOException("Cannot write the selected document");
                            return new TvFiles(host.requireAdb()).download(path,out);
                        } catch(Exception error) { try { DocumentsContract.deleteDocument(host.getContentResolver(),uri); } catch(Exception ignored) {} throw error; }
                    },size -> host.message("Downloaded "+size+" bytes"))));
            else if(which==1 || which==2) askPath(host,labels[which],"Full destination path",path,target ->
                    host.work("Changing file…",() -> { new TvFiles(host.requireAdb()).change(which==1?"move":"copy",path,target); return true; },r -> show(host,folder)));
            else if(which==3) host.confirm("Delete file?","This permanently removes "+name+" from the TV. It cannot be undone.",() ->
                    host.work("Deleting…",() -> { new TvFiles(host.requireAdb()).change("delete",path,""); return true; },r -> show(host,folder)));
            else host.confirm("Use this wallpaper?","Sonora must have permission to read this TV file. Image decoding remains tier-aware.",() ->
                    host.work("Setting wallpaper…",() -> {
                        SonoraClient client=new SonoraClient(host.requireAdb()); org.json.JSONObject snapshot=client.snapshot();
                        return client.save(snapshot,new org.json.JSONObject().put("wallpaper",-1).put("wallpaper_uri",android.net.Uri.fromFile(new File(path)).toString()));
                    },r -> host.message("Wallpaper preference saved; check the TV")));
        }).setNegativeButton("Cancel",null).show();
    }
    interface PathResult { void accept(String path); }
    static void askPath(MainActivity host,String title,String label,String initial,PathResult result) {
        LinearLayout content=PhoneUi.column(host); int pad=PhoneUi.dp(host,24); content.setPadding(pad,0,pad,pad);
        EditText value=PhoneUi.field(content,label,initial,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        AlertDialog dialog=new AlertDialog.Builder(host).setTitle(title).setView(content).setNegativeButton("Cancel",null).setPositiveButton("Continue",null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try { String path=Commands.writablePath(PhoneUi.value(value)); dialog.dismiss(); result.accept(path); }
            catch(IllegalArgumentException error) { value.setError(error.getMessage()); }
        })); dialog.show();
    }
}
