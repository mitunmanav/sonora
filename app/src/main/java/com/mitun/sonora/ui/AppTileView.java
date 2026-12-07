package com.mitun.sonora.ui;

import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mitun.sonora.AppEntry;
import com.mitun.sonora.Prefs;

/** A focusable app tile: the wide icon plus an optional name. */
public final class AppTileView extends LinearLayout {
    public interface FocusListener {
        void onTileFocused(AppTileView tile, AppEntry entry);
    }

    public static final float FOCUS_SCALE = 1.22f;
    private static final float PRESS_SCALE = 0.95f;

    private final AppIconView icon;
    private final TextView label;
    private final boolean labelSpace;
    private AppEntry entry;
    private FocusListener focusListener;
    private boolean focused;
    private final int labelMode;
    private int gridIndex = -1;

    public AppTileView(Context context, int iconHeight, int labelSpace, Prefs prefs) {
        super(context);
        this.labelSpace = labelSpace > 0;
        this.labelMode = prefs.labels();
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setFocusable(true);
        setFocusableInTouchMode(false);
        setClickable(true);
        setLongClickable(true);
        setClipChildren(false);
        setClipToPadding(false);

        icon = new AppIconView(context);
        LayoutParams iconParams = new LayoutParams(LayoutParams.MATCH_PARENT, iconHeight);
        addView(icon, iconParams);

        if (labelSpace <= 0) {
            label = null;
            setOnFocusChangeListener((v, hasFocus) -> {
                focused = hasFocus;
                updateFocus();
            });
            return;
        }
        label = new TextView(context);
        label.setTextColor(Color.WHITE);
        Type.apply(label, Type.CAPTION);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setAlpha(0.82f);
        label.setMinHeight(labelSpace);
        LayoutParams labelParams = new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = Ui.dp(context, 5);
        addView(label, labelParams);
        if (labelMode == Prefs.LABELS_FOCUSED) {
            label.setVisibility(INVISIBLE);
            label.setAlpha(0f);
        } else {
            label.setVisibility(VISIBLE);
        }

        setOnFocusChangeListener((v, hasFocus) -> {
            focused = hasFocus;
            updateFocus();
        });
    }

    public int gridIndex() {
        return gridIndex;
    }

    public void setGridIndex(int gridIndex) {
        this.gridIndex = gridIndex;
    }

    public AppEntry entry() {
        return entry;
    }

    public boolean labelSpace() {
        return labelSpace;
    }

    public void setEntry(AppEntry entry) {
        this.entry = entry;
        icon.setEntry(entry);
        if (label != null) {
            label.setText(entry.label);
        }
        setContentDescription(entry.label);
    }

    public void setFavourite(boolean favourite) {
        icon.setFavourite(favourite);
    }

    public void setFocusListener(FocusListener listener) {
        focusListener = listener;
    }

    private void updateFocus() {
        if (focused) {
            setZ(Ui.dpf(getContext(), 8f));
            Motion.scale(icon, FOCUS_SCALE, Motion.DAMPING_CRITICAL, Motion.RESPONSE_FOCUS);
            if (label != null) {
                label.setVisibility(VISIBLE);
                Motion.spring(label, Motion.ALPHA, 1f, Motion.DAMPING_CRITICAL,
                        Motion.RESPONSE_FOCUS);
            }
            if (focusListener != null) {
                focusListener.onTileFocused(this, entry);
            }
        } else {
            Motion.scale(icon, 1f, Motion.DAMPING_CRITICAL, Motion.RESPONSE_FOCUS);
            setZ(0f);
            if (label != null) {
                if (labelMode == Prefs.LABELS_FOCUSED) {
                    Motion.spring(label, Motion.ALPHA, 0f, Motion.DAMPING_CRITICAL,
                            Motion.RESPONSE_FOCUS,
                            () -> { if (!isFocused()) label.setVisibility(INVISIBLE); });
                } else if (labelMode == Prefs.LABELS_ALL) {
                    Motion.spring(label, Motion.ALPHA, 0.82f, Motion.DAMPING_CRITICAL,
                            Motion.RESPONSE_FOCUS);
                }
            }
        }
    }

    @Override
    public void setPressed(boolean pressed) {
        super.setPressed(pressed);
        float base = focused ? FOCUS_SCALE : 1f;
        Motion.scale(icon, pressed ? base * PRESS_SCALE : base,
                Motion.DAMPING_CRITICAL, Motion.RESPONSE_PRESS);
    }

    @Override
    protected void onDetachedFromWindow() {
        Motion.cancel(this);
        Motion.cancel(icon);
        if (label != null) {
            Motion.cancel(label);
        }
        super.onDetachedFromWindow();
    }
}
