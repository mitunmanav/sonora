package com.mitun.sonora.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import com.mitun.sonora.AppEntry;

/**
 * The app "icon": a tvOS-shaped 5:3 card, showing the app's Android TV banner when
 * one exists and otherwise a generated card.
 *
 * Shaders and generated-card paints are prepared lazily on first draw so offscreen
 * tiles cost zero shader/gradient allocations during cold startup.
 */
public final class AppIconView extends View {
    private static final float RADIUS = 0.19f;
    private static final float EDGE_REST = 0.16f;
    private static final float EDGE_LIT = 0.58f;

    private static final Paint STAR_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint STAR_SHADOW_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    static {
        STAR_PAINT.setColor(Color.WHITE);
        STAR_SHADOW_PAINT.setColor(0x66000000);
    }

    private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF edgeRect = new RectF();
    private final float starDrop;

    private Paint fillPaint;
    private Paint glowPaint;
    private Paint iconPaint;
    private TextPaint labelPaint;
    private RectF iconRect;
    private Path starPath;

    private AppEntry entry;
    private Glyph gear;
    private CharSequence cardLabel;
    private boolean favourite;
    private boolean prepared;

    public AppIconView(Context context) {
        super(context);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(Math.max(1f, Ui.dpf(context, 0.8f)));
        edgePaint.setColor(Ui.alpha(Color.WHITE, EDGE_REST));
        starDrop = Ui.dpf(context, 1.5f);
    }

    public void setEntry(AppEntry entry) {
        this.entry = entry;
        prepared = false;
        invalidate();
    }

    public void setFavourite(boolean favourite) {
        if (this.favourite != favourite) {
            this.favourite = favourite;
            invalidate();
        }
    }

    public void setFocused(boolean focused) {
        edgePaint.setColor(Ui.alpha(Color.WHITE,
                focused ? EDGE_LIT : EDGE_REST));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rect.set(0, 0, w, h);
        float inset = edgePaint.getStrokeWidth() / 2f;
        edgeRect.set(inset, inset, w - inset, h - inset);
        starPath = null;
        prepared = false;
    }

    /** Sets up everything the card draws lazily on first draw. */
    private void prepare() {
        int w = getWidth();
        int h = getHeight();
        if (entry == null || w == 0 || h == 0) {
            return;
        }
        prepared = true;
        Bitmap banner = entry.banner;
        if (banner != null && !banner.isRecycled()) {
            BitmapShader shader = new BitmapShader(banner, Shader.TileMode.CLAMP,
                    Shader.TileMode.CLAMP);
            float scale = Math.max(w / (float) banner.getWidth(), h / (float) banner.getHeight());
            Matrix matrix = new Matrix();
            matrix.setScale(scale, scale);
            matrix.postTranslate((w - banner.getWidth() * scale) / 2f,
                    (h - banner.getHeight() * scale) / 2f);
            shader.setLocalMatrix(matrix);
            artPaint.setShader(shader);
            return;
        }
        artPaint.setShader(null);
        if (fillPaint == null) {
            fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        }
        if (entry.settings) {
            fillPaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0xFFC9CCD2, 0xFF9EA2AA, 0xFF7E828A},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            float size = h * 0.68f;
            gear = new Glyph(Glyph.GEAR);
            gear.setInk(0xFF34363B);
            gear.setBounds(Math.round((w - size) / 2f), Math.round((h - size) / 2f),
                    Math.round((w + size) / 2f), Math.round((h + size) / 2f));
            return;
        }
        if (glowPaint == null) {
            glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            labelPaint.setTypeface(Ui.medium());
            labelPaint.setColor(0xFFF5F6F8);
            labelPaint.setTextAlign(Paint.Align.CENTER);
            iconRect = new RectF();
        }
        int base = Ui.tileColor(entry.accent);
        fillPaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Ui.lerpColor(base, Color.WHITE, 0.16f), base,
                        Ui.lerpColor(base, Color.BLACK, 0.32f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        glowPaint.setShader(new RadialGradient(w * 0.76f, h * 0.08f, h * 0.46f,
                new int[]{Ui.alpha(entry.accent, 0.26f), 0x00FFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        float artSize = h * 0.46f;
        iconRect.set(w / 2f - artSize / 2f, h * 0.35f - artSize / 2f,
                w / 2f + artSize / 2f, h * 0.35f + artSize / 2f);
        labelPaint.setTextSize(h * 0.145f);
        cardLabel = TextUtils.ellipsize(entry.label == null ? entry.packageName : entry.label,
                labelPaint, w * 0.84f, TextUtils.TruncateAt.END);
        int n = cardLabel.length();
        if (n >= 2 && cardLabel.charAt(n - 1) == '…'
                && Character.isHighSurrogate(cardLabel.charAt(n - 2))) {
            cardLabel = cardLabel.subSequence(0, n - 2) + "…";
        } else if (n >= 1 && Character.isHighSurrogate(cardLabel.charAt(n - 1))) {
            cardLabel = cardLabel.subSequence(0, n - 1);
        }
    }

    /** A five-pointed star, drawn from the outside in. */
    private void ensureStar(int w, int h) {
        if (starPath != null) {
            return;
        }
        starPath = new Path();
        float radius = h * 0.085f;
        float cx = w - radius - h * 0.10f;
        float cy = radius + h * 0.10f;
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 5 * i - Math.PI / 2;
            float r = (i % 2 == 0) ? radius : radius * 0.44f;
            float x = cx + (float) (Math.cos(angle) * r);
            float y = cy + (float) (Math.sin(angle) * r);
            if (i == 0) {
                starPath.moveTo(x, y);
            } else {
                starPath.lineTo(x, y);
            }
        }
        starPath.close();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (entry == null || w == 0 || h == 0) {
            return;
        }
        if (!prepared) {
            prepare();
        }
        float radius = h * RADIUS;
        if (artPaint.getShader() != null) {
            canvas.drawRoundRect(rect, radius, radius, artPaint);
        } else {
            drawGeneratedCard(canvas, w, h, radius);
        }
        float edgeRadius = Math.max(1f, radius - edgePaint.getStrokeWidth() / 2f);
        canvas.drawRoundRect(edgeRect, edgeRadius, edgeRadius, edgePaint);
        if (favourite) {
            ensureStar(w, h);
            canvas.save();
            canvas.translate(0, starDrop);
            canvas.drawPath(starPath, STAR_SHADOW_PAINT);
            canvas.restore();
            canvas.drawPath(starPath, STAR_PAINT);
        }
    }

    private void drawGeneratedCard(Canvas canvas, int w, int h, float radius) {
        if (fillPaint != null) {
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
        }
        if (entry.settings) {
            if (gear != null) {
                gear.draw(canvas);
            }
            return;
        }
        if (glowPaint != null) {
            canvas.drawRoundRect(rect, radius, radius, glowPaint);
        }
        Bitmap art = entry.icon;
        if (art != null && !art.isRecycled() && iconRect != null && iconPaint != null) {
            canvas.drawBitmap(art, null, iconRect, iconPaint);
        }
        if (cardLabel != null && labelPaint != null) {
            canvas.drawText(cardLabel, 0, cardLabel.length(), w / 2f, h * 0.80f, labelPaint);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        Motion.cancel(this);
        super.onDetachedFromWindow();
    }
}
