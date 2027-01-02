package com.lclsound.player;

import com.lclsound.player.theme.LclPalette;
import com.lclsound.player.theme.RingMaterialDrawableFactory;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.Layout;
import android.text.TextPaint;
import android.view.View;
import android.widget.TextView;

import java.util.Random;


public final class EvaEmergencyAlertBackdropView extends View {
    private final float dp;
    private final boolean animationsEnabled;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private ValueAnimator waveAnimator;
    private ValueAnimator stripeAnimator;
    private long lastStripeDrawMs = 0L;
    private float waveProgress = 0f;
    private float stripePhase = 0f;
    private RadialGradient cachedRadialWash;
    private float cachedWashW = -1f;
    private float cachedWashH = -1f;
    private int insetTop = 0;
    private int insetBottom = 0;
    private int insetLeft = 0;
    private int insetRight = 0;

    public void setSafeInsets(int top, int bottom, int left, int right) {
        int nt = Math.max(0, top), nb = Math.max(0, bottom);
        int nl = Math.max(0, left), nr = Math.max(0, right);
        if (nt != insetTop || nb != insetBottom || nl != insetLeft || nr != insetRight) {
            insetTop = nt;
            insetBottom = nb;
            insetLeft = nl;
            insetRight = nr;
            invalidate();
        }
    }

    public float getSafeCenterX(int w) {
        float safeL = insetLeft;
        float safeR = w - insetRight;
        return (safeL + safeR) * 0.5f;
    }

    public float getHeaderBottomPx(int w, int h) {
        boolean portrait = h > w;
        float safeH = Math.max(1f, h - insetTop - insetBottom);
        boolean compactLand = !portrait && safeH < 430f * dp;
        float bandH = (portrait ? 11f : (compactLand ? 8f : 12f)) * dp;
        float banH = (portrait ? 54f : (compactLand ? 40f : 58f)) * dp;
        float banCy = insetTop + bandH + (portrait ? 48f : (compactLand ? 26f : 44f)) * dp;
        float mh = (portrait ? 31f : (compactLand ? 25f : 33f)) * dp;
        float my = banCy + banH * 0.5f + (portrait ? 16f : (compactLand ? 6f : 12f)) * dp;
        return my + mh;
    }

    public float getFooterTopPx(int w, int h) {
        boolean portrait = h > w;
        float safeH = Math.max(1f, h - insetTop - insetBottom);
        boolean compactLand = !portrait && safeH < 430f * dp;
        float bandH = (portrait ? 11f : (compactLand ? 8f : 12f)) * dp;
        float hexR = (portrait ? 20f : (compactLand ? 18f : 23f)) * dp;
        float hexDy = hexR * 1.54f;
        int rows = portrait ? 3 : (compactLand ? 1 : 2);
        float gridStartY = (h - insetBottom) - bandH - hexR - (portrait ? 12f : (compactLand ? 6f : 10f)) * dp;
        return gridStartY - (rows - 1) * hexDy - hexR;
    }

    public EvaEmergencyAlertBackdropView(Context context, boolean animationsEnabled) {
        super(context);
        this.dp = getResources().getDisplayMetrics().density;
        this.animationsEnabled = animationsEnabled;
        this.waveProgress = animationsEnabled ? 0f : 1f;
        strokePaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animationsEnabled) {
            waveAnimator = ValueAnimator.ofFloat(0f, 1f);
            waveAnimator.setDuration(420L);
            waveAnimator.setInterpolator(new DecelerateInterpolator());
            waveAnimator.addUpdateListener(a -> {
                waveProgress = (float) a.getAnimatedValue();
                invalidate();
            });
            waveAnimator.start();

            stripeAnimator = ValueAnimator.ofFloat(0f, 1f);
            stripeAnimator.setDuration(1400L);
            stripeAnimator.setRepeatCount(ValueAnimator.INFINITE);
            stripeAnimator.setInterpolator(new LinearInterpolator());
            stripeAnimator.addUpdateListener(a -> {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastStripeDrawMs < 42L) return;
                lastStripeDrawMs = now;
                stripePhase = (float) a.getAnimatedValue();
                invalidate();
            });
            stripeAnimator.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (waveAnimator != null) {
            waveAnimator.cancel();
            waveAnimator = null;
        }
        if (stripeAnimator != null) {
            stripeAnimator.cancel();
            stripeAnimator = null;
        }
        super.onDetachedFromWindow();
    }

    private void drawHexPath(float cx, float cy, float r) {
        path.reset();
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(60 * i - 30);
            float px = cx + (float) Math.cos(a) * r;
            float py = cy + (float) Math.sin(a) * r;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
    }

    private void drawStripeBand(Canvas canvas, float x0, float y0, float x1, float y1, int color, float step, float sw, float shift) {
        fillPaint.setColor(Color.argb(235, 6, 4, 8));
        canvas.drawRect(x0, y0, x1, y1, fillPaint);
        canvas.save();
        canvas.clipRect(x0, y0, x1, y1);
        fillPaint.setColor(color);
        float h = y1 - y0;
        float sl = h * 0.72f;
        float offset = shift * step;
        for (float rx = x0 - step - sl + offset; rx <= x1 + sl + step; rx += step) {
            path.reset();
            path.moveTo(rx + sl, y0);
            path.lineTo(rx + sl + sw, y0);
            path.lineTo(rx + sw, y1);
            path.lineTo(rx, y1);
            path.close();
            canvas.drawPath(path, fillPaint);
        }
        canvas.restore();
    }

    private void drawCornerWarningBlock(Canvas canvas, float cx, float topY, float bw, float bh) {
        drawWarningBandSpan(canvas, cx - bw * 0.5f, cx + bw * 0.5f, cx - bw * 0.5f, cx + bw * 0.5f, topY, bh, 1f);
    }

    private void drawWarningBandSpan(Canvas canvas, float bandX0, float bandX1, float textSafeX0, float textSafeX1, float topY, float bh, float phaseSign) {
        if (bandX1 <= bandX0 + 4f) return;
        float barH = bh * 0.24f;
        drawStripeBand(canvas, bandX0, topY, bandX1, topY + barH, EvaThemeViews.COLOR_AMBER, 10f * dp, 4.8f * dp, stripePhase * 0.35f * phaseSign);
        drawStripeBand(canvas, bandX0, topY + bh - barH, bandX1, topY + bh, EvaThemeViews.COLOR_AMBER, 10f * dp, 4.8f * dp, -stripePhase * 0.35f * phaseSign);
        float safeW = textSafeX1 - textSafeX0;
        if (safeW < 28f * dp) return;
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setColor(EvaThemeViews.COLOR_AMBER);
        textPaint.setTextSize(bh * 0.34f);
        String label = ZhConverter.tr("警報");
        int count = 1;
        float slotW = safeW / count;
        for (int i = 0; i < count; i++) {
            float tx = textSafeX0 + slotW * (i + 0.5f);
            canvas.drawText(label, tx, topY + bh * 0.62f, textPaint);
        }
    }

    private void drawSideMiniBadge(Canvas canvas, float cx, float cy, float bw, float bh) {
        strokePaint.setColor(EvaThemeViews.COLOR_EMERGENCY_RED);
        strokePaint.setStrokeWidth(1.4f * dp);
        fillPaint.setColor(Color.argb(220, 24, 4, 6));
        float sl = 5f * dp;
        path.reset();
        path.moveTo(cx - bw * 0.5f + sl, cy - bh * 0.5f);
        path.lineTo(cx + bw * 0.5f - sl, cy - bh * 0.5f);
        path.lineTo(cx + bw * 0.5f, cy);
        path.lineTo(cx + bw * 0.5f - sl, cy + bh * 0.5f);
        path.lineTo(cx - bw * 0.5f + sl, cy + bh * 0.5f);
        path.lineTo(cx - bw * 0.5f, cy);
        path.close();
        canvas.drawPath(path, fillPaint);
        canvas.drawPath(path, strokePaint);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setColor(EvaThemeViews.COLOR_EMERGENCY_RED);
        textPaint.setTextSize(bh * 0.36f);
        canvas.drawText(ZhConverter.tr("警報"), cx, cy + bh * 0.13f, textPaint);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        boolean portrait = h > w;

        // 1. Deep crimson-obsidian backdrop
        fillPaint.setColor(Color.argb(246, 10, 2, 5));
        canvas.drawRect(0, 0, w, h, fillPaint);

        // Subtle radial emergency wash (cached per viewport size)
        if (cachedRadialWash == null || Math.abs(cachedWashW - w) > 0.5f || Math.abs(cachedWashH - h) > 0.5f) {
            cachedWashW = w;
            cachedWashH = h;
            cachedRadialWash = new RadialGradient(w * 0.5f, h * 0.45f, Math.max(w, h) * 0.65f,
                    Color.argb(85, 220, 24, 30), Color.argb(10, 20, 2, 6), Shader.TileMode.CLAMP);
        }
        fillPaint.setShader(cachedRadialWash);
        canvas.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setShader(null);

        // Respect system bar safe insets for foreground elements while keeping wash edge-to-edge
        float safeL = insetLeft;
        float safeR = w - insetRight;
        float safeW = Math.max(1f, safeR - safeL);
        float safeCx = safeL + safeW * 0.5f;
        float safeT = insetTop;
        float safeB = h - insetBottom;
        float safeH = Math.max(1f, safeB - safeT);
        boolean compactLand = !portrait && safeH < 430f * dp;

        // 2. Top & Bottom scrolling red caution ribbons
        float bandH = (portrait ? 11f : (compactLand ? 8f : 12f)) * dp;
        drawStripeBand(canvas, 0f, safeT, w, safeT + bandH, EvaThemeViews.COLOR_EMERGENCY_RED, 22f * dp, 11f * dp, stripePhase);
        drawStripeBand(canvas, 0f, safeB - bandH, w, safeB, EvaThemeViews.COLOR_EMERGENCY_RED, 22f * dp, 11f * dp, 1f - stripePhase);

        // 3. Top-center hexagonal 非常事態 banner metrics (shared centerline with corner 警報 blocks)
        float banW = Math.min(safeW * (portrait ? 0.54f : 0.34f), 260f * dp);
        float banH = (portrait ? 54f : (compactLand ? 40f : 58f)) * dp;
        float banCy = safeT + bandH + (portrait ? 48f : (compactLand ? 28f : 44f)) * dp;

        // Corner amber 警報 blocks (symmetric relative to 非常事態 banner in landscape)
        float cw = (portrait ? 54f : (compactLand ? 60f : 72f)) * dp;
        float ch = (portrait ? 48f : (compactLand ? 40f : 54f)) * dp;
        float cMargin = (portrait ? 14f : 16f) * dp;
        float cornerTopY = portrait
                ? (safeT + bandH + 10f * dp)
                : Math.max(safeT + bandH + 4f * dp, banCy - ch * 0.5f);
        float leftCx = safeL + cMargin + cw * 0.5f;
        float rightCx = safeR - cMargin - cw * 0.5f;
        drawCornerWarningBlock(canvas, leftCx, cornerTopY, cw, ch);
        drawCornerWarningBlock(canvas, rightCx, cornerTopY, cw, ch);
        safeCx = (leftCx + rightCx) * 0.5f;
        float sl = banH * 0.28f;
        path.reset();
        path.moveTo(safeCx - banW * 0.5f + sl, banCy - banH * 0.5f);
        path.lineTo(safeCx + banW * 0.5f - sl, banCy - banH * 0.5f);
        path.lineTo(safeCx + banW * 0.5f, banCy);
        path.lineTo(safeCx + banW * 0.5f - sl, banCy + banH * 0.5f);
        path.lineTo(safeCx - banW * 0.5f + sl, banCy + banH * 0.5f);
        path.lineTo(safeCx - banW * 0.5f, banCy);
        path.close();
        fillPaint.setColor(Color.rgb(220, 28, 34));
        canvas.drawPath(path, fillPaint);
        strokePaint.setColor(Color.rgb(255, 110, 96));
        strokePaint.setStrokeWidth(1.5f * dp);
        canvas.drawPath(path, strokePaint);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setColor(Color.rgb(12, 4, 6));
        textPaint.setTextSize(banH * 0.40f);
        canvas.drawText(ZhConverter.tr("非常事態"), safeCx, banCy + banH * 0.04f, textPaint);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setTextSize(banH * 0.16f);
        canvas.drawText("EMERGENCY // CONDITION:RED", safeCx, banCy + banH * 0.30f, textPaint);

        if (!portrait) {
            float mbW = 46f * dp;
            float mbH = 38f * dp;
            drawSideMiniBadge(canvas, safeCx - banW * 0.5f - mbW * 0.65f, banCy, mbW, mbH);
            drawSideMiniBadge(canvas, safeCx + banW * 0.5f + mbW * 0.65f, banCy, mbW, mbH);
        }

        // 5. MAGI 3-unit verification strip (ChatGPT · 白龍娘 / Gemini · 哈基米 / DeepSeek · 鯨魚娘)
        String[] magiNames = {ZhConverter.tr("ChatGPT · 白龍娘"), ZhConverter.tr("Gemini · 哈基米"), ZhConverter.tr("DeepSeek · 鯨魚娘")};
        String magiStatus = ZhConverter.tr(waveProgress < 0.85f ? "検証中" : "承認待機");
        float mw = Math.min(safeW * 0.30f, 126f * dp);
        float mh = (portrait ? 31f : (compactLand ? 25f : 33f)) * dp;
        float mgap = (portrait ? 6f : 12f) * dp;
        float totalMw = mw * 3f + mgap * 2f;
        float mx0 = safeCx - totalMw * 0.5f;
        float my = banCy + banH * 0.5f + (portrait ? 16f : (compactLand ? 6f : 12f)) * dp;
        for (int i = 0; i < 3; i++) {
            float lx = mx0 + i * (mw + mgap);
            float alpha = Math.min(1f, Math.max(0f, (waveProgress - i * 0.12f) * 2.5f));
            int stColor = waveProgress < 0.85f ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_AMBER;
            fillPaint.setColor(Color.argb(Math.round(180 * alpha), 28, 6, 10));
            canvas.drawRect(lx, my, lx + mw, my + mh, fillPaint);
            strokePaint.setColor(Color.argb(Math.round(230 * alpha), Color.red(stColor), Color.green(stColor), Color.blue(stColor)));
            strokePaint.setStrokeWidth(1.2f * dp);
            canvas.drawRect(lx, my, lx + mw, my + mh, strokePaint);
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setColor(Color.argb(Math.round(255 * alpha), Color.red(stColor), Color.green(stColor), Color.blue(stColor)));
            textPaint.setTextSize(10.5f * dp);
            canvas.drawText(magiStatus, lx + mw * 0.5f, my + mh * 0.44f, textPaint);
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setColor(Color.argb(Math.round(225 * alpha), 240, 224, 228));
            float nameSize = 8.4f * dp;
            textPaint.setTextSize(nameSize);
            float maxLabelW = mw - 8f * dp;
            float measured = textPaint.measureText(magiNames[i]);
            if (measured > maxLabelW && measured > 0f) {
                nameSize = Math.max(6.2f * dp, nameSize * (maxLabelW / measured));
                textPaint.setTextSize(nameSize);
            }
            canvas.drawText(magiNames[i], lx + mw * 0.5f, my + mh * 0.82f, textPaint);
        }

        // 6. Bottom cascading red honeycomb hex grid
        float hexR = (portrait ? 20f : (compactLand ? 18f : 23f)) * dp;
        float hexDx = hexR * 1.76f;
        float hexDy = hexR * 1.54f;
        int rows = portrait ? 3 : (compactLand ? 1 : 2);
        int cols = Math.max(4, (int) Math.ceil((w + hexDx) / hexDx));
        float gridStartY = safeB - bandH - hexR - (portrait ? 12f : (compactLand ? 6f : 10f)) * dp;
        canvas.save();
        canvas.clipRect(0f, 0f, w, h);
        for (int r = 0; r < rows; r++) {
            float cy = gridStartY - r * hexDy;
            int rowCols = (r % 2 == 1) ? cols + 1 : cols;
            float startX = w * 0.5f - ((rowCols - 1) * hexDx) * 0.5f;
            for (int c = 0; c < rowCols; c++) {
                float cx = startX + c * hexDx;
                float threshold = ((float) c / Math.max(1, rowCols)) * 0.65f + ((float) r / Math.max(1, rows)) * 0.35f;
                boolean lit = waveProgress >= threshold;
                drawHexPath(cx, cy, hexR * 0.94f);
                if (lit) {
                    fillPaint.setColor(Color.argb(215, 218, 30, 34));
                    canvas.drawPath(path, fillPaint);
                    strokePaint.setColor(Color.rgb(255, 96, 86));
                    strokePaint.setStrokeWidth(1.1f * dp);
                    canvas.drawPath(path, strokePaint);
                    textPaint.setTypeface(Typeface.MONOSPACE);
                    textPaint.setColor(Color.rgb(16, 4, 6));
                    textPaint.setTextSize(6.2f * dp);
                    canvas.drawText((r + c) % 2 == 0 ? "▲" : "▼", cx, cy - hexR * 0.16f, textPaint);
                    textPaint.setTextSize(5.4f * dp);
                    canvas.drawText("CAUTION", cx, cy + hexR * 0.30f, textPaint);
                } else {
                    strokePaint.setColor(Color.argb(120, 224, 34, 38));
                    strokePaint.setStrokeWidth(1.0f * dp);
                    canvas.drawPath(path, strokePaint);
                }
            }
        }
        canvas.restore();
    }
}
