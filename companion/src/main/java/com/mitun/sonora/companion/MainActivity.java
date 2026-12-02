package com.mitun.sonora.companion;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

/** Lifecycle, page routes and result publication. Feature work belongs to its owner. */
public final class MainActivity extends Activity {
    AdbClient adb;
    History history;
    private ThreadPoolExecutor worker;
    private TextView status;
    private boolean visible, busy;
    private long generation, page;
    private String currentPage = "Connect";
    private DocumentResult documentResult;
    private Runnable connectedAction;
    private Runnable documentDelivery;
    interface Work<T> { T run() throws Exception; }
    interface Result<T> { void accept(T value) throws Exception; }
    interface DocumentResult { void accept(Uri uri) throws Exception; }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); history = new History(this);
        PhoneUi.load(this);
        getWindow().setStatusBarColor(PhoneUi.BG); getWindow().setNavigationBarColor(PhoneUi.BG);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        showPage("Connect");
    }
    @Override protected void onStart() {
        super.onStart(); visible = true;
        worker = new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(1), r -> new Thread(r,"companion-work"));
        showPage("Connect");
        Runnable delivery=documentDelivery; documentDelivery=null;
        if(delivery!=null) getWindow().getDecorView().post(delivery);
    }
    @Override protected void onStop() {
        visible = false; generation++; busy = false;
        if (adb != null) { adb.close(); adb = null; }
        if (worker != null) worker.shutdownNow();
        super.onStop();
    }
    boolean connected() { return adb != null && adb.connected(); }
    boolean canStart() { if(busy) { message("Wait for this operation, or disconnect to stop it"); return false; } return visible; }
    AdbClient requireAdb() {
        if (!connected()) throw new IllegalStateException("Connect to the TV first"); return adb;
    }
    void message(String text) { if (status != null) status.setText(text); }
    LinearLayout screen(String title, String note) {
        page++; currentPage = title;
        LinearLayout root = PhoneUi.column(this); root.setBackgroundColor(PhoneUi.BG);
        int pad = PhoneUi.dp(this,20); root.setPadding(pad,0,pad,0);
        // System bars and IME resize the native window; no fixed screen-height canvas.
        root.setFitsSystemWindows(true);
        LinearLayout top = PhoneUi.column(this);
        PhoneUi.text(top,"sonora",22,PhoneUi.INK);
        status = PhoneUi.text(top, connected() ? "TV connected · foreground session" : "Not connected",14,PhoneUi.MUTED);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setFocusable(true);
        status.setOnClickListener(v -> showPage("Connect")); root.addView(top);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(false);
        LinearLayout content = PhoneUi.column(this); PhoneUi.title(content,title);
        if (!note.isEmpty()) PhoneUi.text(content,note,16,PhoneUi.MUTED);
        scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout nav = new LinearLayout(this);
        for (String label : new String[]{"Remote","Apps","Files","Sonora","Settings"}) {
            Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(11);
            b.setBackgroundColor(PhoneUi.BG); b.setTextColor(label.equals(title) ? PhoneUi.INK : PhoneUi.MUTED);
            b.setContentDescription(label + (label.equals(title) ? ", current page" : ""));
            b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(0,0,0,0);
            b.setOnClickListener(v -> showPage(label)); nav.addView(b,new LinearLayout.LayoutParams(0,PhoneUi.dp(this,56),1));
        }
        root.addView(nav); setContentView(root);
        content.setAlpha(0f);
        content.animate().alpha(1f).setDuration(180).start();
        return content;
    }
    void showPage(String route) {
        switch (route) {
            case "Remote" -> RemotePage.show(this);
            case "Apps" -> AppsPage.show(this);
            case "Sonora" -> SettingsPage.show(this);
            case "Files" -> FilesPage.show(this,"/sdcard");
            case "More" -> MorePage.show(this);
            case "Settings" -> PhoneSettingsPage.show(this);
            default -> ConnectionPage.show(this);
        }
    }
    <T> void work(String progress, Work<T> job, Result<T> done) {
        if (!visible || worker == null || worker.isShutdown()) return;
        if (busy) { message("Wait for this operation, or disconnect to stop it"); return; }
        busy = true; message(progress); long requestGeneration = generation, requestPage = page;
        try { worker.execute(() -> {
            T value = null; Exception failure = null;
            try { value = job.run(); } catch (Exception error) { failure = error; }
            final T output = value; final Exception error = failure;
            runOnUiThread(() -> {
                if (!visible || generation != requestGeneration) return;
                busy = false;
                if (requestPage != page) { message(error == null ? "Operation finished; refresh this page" : "Previous operation failed. Refresh before retrying"); return; }
                if (error != null) {
                    android.util.Log.w("SonoraCompanion", "operation_failed:" + error.getClass().getSimpleName());
                    message(error instanceof IllegalArgumentException || error instanceof IllegalStateException || error instanceof java.io.IOException
                            ? error.getMessage() : "Operation failed. Check the TV connection and refresh");
                    return;
                }
                try { done.accept(output); }
                catch (Exception unexpected) { message("Could not show the result. Refresh this page"); }
            });
        }); } catch (RejectedExecutionException stopped) { busy=false; message("Session stopped"); }
    }
    void disconnect() {
        generation++; busy=false;
        if (adb != null) adb.close(); adb = null;
        if (worker != null) worker.shutdownNow();
        worker = new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(1));
        connectedAction=null; showPage("Connect");
    }
    void confirm(String title, String consequence, Runnable action) {
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title).setMessage(consequence)
                .setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w) -> action.run()).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus()); dialog.show();
    }
    void document(Intent intent, DocumentResult result) {
        documentResult = result;
        try { startActivityForResult(intent,41); }
        catch (ActivityNotFoundException missing) { documentResult=null; message("No document picker is available on this phone"); }
    }
    void withConnection(Runnable action) {
        if (connected()) action.run();
        else { connectedAction = action; showPage("Connect"); message("Document selected. Reconnect explicitly to continue; nothing has been sent"); }
    }
    void connectionReady() {
        Runnable next = connectedAction; connectedAction=null;
        if (next == null) showPage("Remote");
        else confirm("Continue with selected document?","Use the selected document with this TV?",next);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        DocumentResult callback = documentResult; documentResult=null;
        if (request==41 && result==RESULT_OK && data!=null && data.getData()!=null && callback!=null) {
            Runnable delivery=() -> { try { callback.accept(data.getData()); } catch (Exception e) { message("Cannot use the selected document"); } };
            if(visible) delivery.run(); else documentDelivery=delivery;
        }
    }
    @Override public void onBackPressed() {
        if(currentPage.equals("Connect")) super.onBackPressed();
        else if(currentPage.equals("Preferences") || currentPage.equals("App layout")) showPage("Sonora");
        else if(currentPage.equals("About") || currentPage.equals("Licence")) showPage("More");
        else if(currentPage.equals("More")) showPage("Settings");
        else showPage("Connect");
    }
}
