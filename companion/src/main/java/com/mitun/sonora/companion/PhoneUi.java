package com.mitun.sonora.companion;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.widget.*;

/** Small native controls shared by the phone pages. No artwork or rendered backdrop cache. */
final class PhoneUi {
    static int BG = Color.rgb(17,23,21), SURFACE = Color.rgb(29,38,34), INK = Color.rgb(242,246,243), MUTED = Color.rgb(172,187,179);
    static void load(android.content.Context context) {
        android.content.SharedPreferences settings=context.getSharedPreferences("phone_ui",0);
        String theme=settings.getString("theme","system");
        boolean dark="dark".equals(theme) || ("system".equals(theme) && (context.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES);
        int shade=Math.max(0,Math.min(100,settings.getInt("shade",0)))*32/100;
        BG=dark?Color.rgb(shade,shade,shade):Color.rgb(243,242,237);
        SURFACE=dark?Color.rgb(shade+14,shade+14,shade+14):Color.rgb(255,254,250);
        INK=dark?Color.rgb(241,241,241):Color.rgb(37,39,34);
        MUTED=dark?Color.rgb(180,180,180):Color.rgb(100,103,94);
    }
    static int dp(android.content.Context context, int value) { return Math.round(context.getResources().getDisplayMetrics().density * value); }
    static LinearLayout column(android.content.Context context) { LinearLayout v = new LinearLayout(context); v.setOrientation(LinearLayout.VERTICAL); return v; }
    static TextView text(LinearLayout parent, String text, int size, int color) {
        TextView view = new TextView(parent.getContext()); view.setText(text); view.setTextSize(size); view.setTextColor(color);
        view.setPadding(0, dp(parent.getContext(),8),0,dp(parent.getContext(),8));
        parent.addView(view, new LinearLayout.LayoutParams(-1,-2)); return view;
    }
    static TextView title(LinearLayout parent, String text) { TextView t = text(parent,text,34,INK); t.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL)); if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true); return t; }
    static Button button(LinearLayout parent, String label, Runnable action) {
        Button button = new Button(parent.getContext()); button.setText(label); button.setAllCaps(false);
        button.setTextColor(INK); button.setTextSize(16); button.setMinHeight(dp(parent.getContext(),48));
        GradientDrawable background = new GradientDrawable(); background.setColor(SURFACE); background.setCornerRadius(dp(parent.getContext(),12));
        android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
        GradientDrawable focus = new GradientDrawable(); focus.setColor(Color.WHITE); focus.setCornerRadius(dp(parent.getContext(),12));
        states.addState(new int[]{android.R.attr.state_pressed},focus); states.addState(new int[]{android.R.attr.state_focused},focus); states.addState(new int[]{},background);
        button.setBackground(states);
        button.setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_pressed},{android.R.attr.state_focused},{}},new int[]{Color.rgb(17,23,21),Color.rgb(17,23,21),INK}));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(parent.getContext(),8); parent.addView(button,p);
        button.setOnClickListener(v -> action.run()); return button;
    }
    static Button row(LinearLayout parent, String label, String detail, Runnable action) {
        Button button = button(parent, label + (detail.isEmpty() ? "" : "\n" + detail), action);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        button.setPadding(dp(parent.getContext(), 16), dp(parent.getContext(), 10),
                dp(parent.getContext(), 16), dp(parent.getContext(), 10));
        button.setMinHeight(dp(parent.getContext(), 64));
        button.setContentDescription(detail.isEmpty() ? label : label + ", " + detail);
        return button;
    }
    static EditText field(LinearLayout parent, String label, String initial, int type) {
        text(parent,label,14,MUTED);
        EditText view = new EditText(parent.getContext()); view.setTextColor(INK); view.setTextSize(17);
        view.setInputType(type); view.setSingleLine((type & InputType.TYPE_TEXT_FLAG_MULTI_LINE)==0);
        view.setText(initial); view.setContentDescription(label); view.setSelectAllOnFocus(true);
        parent.addView(view,new LinearLayout.LayoutParams(-1,-2)); return view;
    }
    static String value(EditText input) { return input.getText().toString().trim(); }
    private PhoneUi() {}
}
