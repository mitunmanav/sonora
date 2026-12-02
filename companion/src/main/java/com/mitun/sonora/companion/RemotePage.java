package com.mitun.sonora.companion;

import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import org.json.JSONObject;

final class RemotePage {
    static void show(MainActivity host) {
        LinearLayout page = host.screen("Remote",host.connected() ? "TV connected" : "Connect to use the remote.");
        String layout=host.getSharedPreferences("phone_ui",0).getString("layout","Ring");
        PhoneUi.button(page,"Remote layout · " + layout,() -> host.showPage("Settings"));
        if (layout.equals("Touchpad")) {
            TextView touch = PhoneUi.text(page,"Swipe to move",16,PhoneUi.MUTED);
            touch.setGravity(Gravity.CENTER);
            touch.setMinimumHeight(PhoneUi.dp(host,140));
            touch.setContentDescription("Touchpad. Swipe to move. Use the direction buttons below with TalkBack.");
            touch.setOnTouchListener(new View.OnTouchListener() {
                float x, y;
                public boolean onTouch(View view, MotionEvent event) {
                    if (event.getAction()==MotionEvent.ACTION_DOWN) { x=event.getX(); y=event.getY(); return true; }
                    if (event.getAction()==MotionEvent.ACTION_UP) {
                        float dx=event.getX()-x, dy=event.getY()-y;
                        if (Math.max(Math.abs(dx),Math.abs(dy)) < PhoneUi.dp(host,24)) { view.performClick(); return true; }
                        if (Math.abs(dx)>Math.abs(dy)) send(host,dx>0?"Right":"Left",dx>0?"22":"21");
                        else send(host,dy>0?"Down":"Up",dy>0?"20":"19");
                        return true;
                    }
                    return true;
                }
            });
            touch.setOnClickListener(view -> send(host,"OK","23"));
        }
        LinearLayout pad = PhoneUi.column(host);
        pad.setPadding(PhoneUi.dp(host, 16), PhoneUi.dp(host, 12), PhoneUi.dp(host, 16), PhoneUi.dp(host, 12));
        GradientDrawable padBackground = new GradientDrawable();
        padBackground.setColor(PhoneUi.SURFACE);
        padBackground.setCornerRadius(PhoneUi.dp(host, layout.equals("Ring") ? 140 : 20));
        pad.setBackground(padBackground);
        LinearLayout.LayoutParams padParams = new LinearLayout.LayoutParams(-1, -2);
        padParams.topMargin = PhoneUi.dp(host, 20);
        page.addView(pad, padParams);
        LinearLayout up = row(pad);
        spacer(up); key(up,host,"Up","19"); spacer(up);
        LinearLayout middle = row(pad);
        key(middle,host,"Left","21"); key(middle,host,"OK","23"); key(middle,host,"Right","22");
        Button select = (Button) middle.getChildAt(1);
        if (layout.equals("Ring")) {
            GradientDrawable center = new GradientDrawable();
            center.setColor(PhoneUi.INK);
            center.setCornerRadius(PhoneUi.dp(host, 80));
            select.setBackground(center);
            select.setTextColor(PhoneUi.BG);
            select.setMinHeight(PhoneUi.dp(host, 80));
        }
        LinearLayout down = row(pad);
        spacer(down); key(down,host,"Down","20"); spacer(down);
        LinearLayout actions = row(page);
        key(actions,host,"Back","4"); key(actions,host,"Home","3"); key(actions,host,"Play / pause","85");
        LinearLayout volume = row(page);
        key(volume,host,"Volume down","25"); key(volume,host,"Volume up","24");
        EditText query = PhoneUi.field(page,"Search apps in Sonora","",InputType.TYPE_CLASS_TEXT);
        PhoneUi.button(page,"Search",() -> {
            String value=PhoneUi.value(query);
            host.work("Searching…",() -> new SonoraClient(host.requireAdb()).call("search",new JSONObject().put("text",value)),r -> host.message("Search shown on Sonora Home"));
        });
        PhoneUi.text(page,"For Sonora Search/settings: enable Quick settings → Phone companion → Allow on the TV. Other controls use Android debugging directly.",14,PhoneUi.MUTED);
        EditText text = PhoneUi.field(page,"Type into the focused TV field","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        PhoneUi.button(page,"Send text",() -> {
            String value=text.getText().toString();
            if (value.length()>256 || !value.matches("[A-Za-z0-9 ._@:/-]*")) { host.message("This Android input route supports basic Latin letters, digits and common address punctuation"); return; }
            host.work("Sending text…",() -> host.requireAdb().shell("input text " + Commands.quote(value.replace(" ","%s"))),r -> { text.setText(""); host.message("Text sent"); });
        });
    }
    private static LinearLayout row(LinearLayout parent) {
        LinearLayout row=new LinearLayout(parent.getContext());
        row.setGravity(Gravity.CENTER);
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
        return row;
    }
    private static void key(LinearLayout row, MainActivity host, String label, String code) {
        Button button=PhoneUi.button(row,label,() -> send(host,label,code));
        LinearLayout.LayoutParams params=(LinearLayout.LayoutParams)button.getLayoutParams();
        params.width=0; params.weight=1; params.setMargins(PhoneUi.dp(host,4),PhoneUi.dp(host,4),PhoneUi.dp(host,4),PhoneUi.dp(host,4));
        button.setLayoutParams(params);
        button.setContentDescription(label);
        if (label.equals("Up")) button.setText("↑");
        else if (label.equals("Down")) button.setText("↓");
        else if (label.equals("Left")) button.setText("←");
        else if (label.equals("Right")) button.setText("→");
    }
    private static void spacer(LinearLayout row) {
        row.addView(new View(row.getContext()),new LinearLayout.LayoutParams(0,1,1));
    }
    private static void send(MainActivity host, String label, String code) {
        host.work("Sending " + label + "…",() -> host.requireAdb().shell("input keyevent " + code),value -> host.message(label + " sent"));
    }
}
