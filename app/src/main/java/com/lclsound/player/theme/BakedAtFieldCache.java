package com.lclsound.player.theme;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Lightweight pre-baked octagonal AT Field texture cache for low-RAM / API 22 car head units.
 *
 * Renders the concentric octagonal barrier once per (style, emergencyMode) into a reusable
 * 512x512 ARGB_8888 bitmap (~1 MB) and animates it via GPU-friendly Matrix scale + rotation +
 * Paint alpha, eliminating per-frame multi-pass full-screen vector path overdraw.
 */
public final class BakedAtFieldCache {

    private static final int TEX_SIZE = 512;
    private static final float HALF = TEX_SIZE * 0.5f;

    private Bitmap cachedBitmap;
    private int cachedStyle = -1;
    private boolean cachedEmergency = false;
    private final Matrix drawMatrix = new Matrix();
    private final Paint drawPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    public boolean draw(Canvas canvas, int style, boolean emergencyMode,
                        float cx, float cy, float startR, float maxExpand, float progress) {
        if (canvas == null || progress <= 0f) return false;
        Bitmap bmp = getOrBake(style, emergencyMode);
        if (bmp == null || bmp.isRecycled()) return false;

        float p = Math.max(0f, Math.min(1f, progress));
        float eased = 1f - (1f - p) * (1f - p);
        float radius = startR + (maxExpand - startR) * eased;
        float scale = Math.max(0.05f, radius / (HALF * 0.92f));
        float rotDeg = (style == 2) ? (p * 18f) : ((style == 1) ? (-p * 8f) : (p * 4f));

        // Smooth fade-in and fade-out envelope with zero harsh snap at start/end.
        float alphaF;
        if (p < 0.14f) {
            alphaF = p / 0.14f;
        } else if (p > 0.62f) {
            alphaF = Math.max(0f, (1f - p) / 0.38f);
        } else {
            alphaF = 1f;
        }
        int alpha = Math.max(0, Math.min(255, Math.round(alphaF * 238f)));
        if (alpha <= 1) return true;

        drawMatrix.reset();
        drawMatrix.postTranslate(-HALF, -HALF);
        drawMatrix.postScale(scale, scale);
        drawMatrix.postRotate(rotDeg);
        drawMatrix.postTranslate(cx, cy);
        drawPaint.setAlpha(alpha);
        canvas.drawBitmap(bmp, drawMatrix, drawPaint);
        return true;
    }

    public void release() {
        if (cachedBitmap != null) {
            if (!cachedBitmap.isRecycled()) {
                cachedBitmap.recycle();
            }
            cachedBitmap = null;
        }
        cachedStyle = -1;
    }

    private Bitmap getOrBake(int style, boolean emergencyMode) {
        if (cachedBitmap != null && !cachedBitmap.isRecycled()
                && cachedStyle == style && cachedEmergency == emergencyMode) {
            return cachedBitmap;
        }
        if (cachedBitmap != null && !cachedBitmap.isRecycled()) {
            cachedBitmap.recycle();
        }
        Bitmap bmp;
        try {
            bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError oom) {
            cachedBitmap = null;
            cachedStyle = -1;
            return null;
        }

        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.MITER);

        int coreRgb = emergencyMode ? Color.rgb(255, 68, 56) : Color.rgb(255, 168, 38);
        int innerRgb = emergencyMode ? Color.rgb(255, 148, 72) : Color.rgb(255, 224, 118);
        int rimRgb = emergencyMode ? Color.rgb(255, 210, 140) : Color.rgb(255, 245, 200);

        Path oct = new Path();
        float[] radii = {0.90f, 0.72f, 0.54f, 0.36f};
        int[] alphas = {210, 175, 130, 95};
        float[] widths = {6.5f, 4.5f, 3.0f, 2.2f};
        int[] colors = {coreRgb, innerRgb, coreRgb, rimRgb};

        for (int i = 0; i < radii.length; i++) {
            float r = HALF * radii[i];
            buildOctagon(oct, r, 22.5f);
            // Soft outer halo band
            p.setColor(Color.argb(Math.round(alphas[i] * 0.35f), Color.red(colors[i]), Color.green(colors[i]), Color.blue(colors[i])));
            p.setStrokeWidth(widths[i] * 2.8f);
            c.drawPath(oct, p);
            // Crisp core line
            p.setColor(Color.argb(alphas[i], Color.red(colors[i]), Color.green(colors[i]), Color.blue(colors[i])));
            p.setStrokeWidth(widths[i]);
            c.drawPath(oct, p);
        }

        // Subtle tinted fill on outer chamber
        buildOctagon(oct, HALF * 0.90f, 22.5f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(emergencyMode ? 32 : 26, Color.red(coreRgb), Color.green(coreRgb), Color.blue(coreRgb)));
        c.drawPath(oct, p);

        // Style-specific accent lines
        p.setStyle(Paint.Style.STROKE);
        if (style == 2) {
            // Breach diagonal fracture rays
            p.setColor(Color.argb(200, Color.red(rimRgb), Color.green(rimRgb), Color.blue(rimRgb)));
            p.setStrokeWidth(2.6f);
            for (int k = 0; k < 8; k++) {
                double ang = Math.toRadians(k * 45.0 + 12.0);
                float r0 = HALF * 0.44f;
                float r1 = HALF * 0.94f;
                c.drawLine(
                        HALF + (float) Math.cos(ang) * r0, HALF + (float) Math.sin(ang) * r0,
                        HALF + (float) Math.cos(ang) * r1, HALF + (float) Math.sin(ang) * r1, p);
            }
        } else if (style == 1) {
            // Classic rotated inner double octagon
            buildOctagon(oct, HALF * 0.63f, 0f);
            p.setColor(Color.argb(145, Color.red(rimRgb), Color.green(rimRgb), Color.blue(rimRgb)));
            p.setStrokeWidth(2.2f);
            c.drawPath(oct, p);
        }

        cachedBitmap = bmp;
        cachedStyle = style;
        cachedEmergency = emergencyMode;
        return bmp;
    }

    private static void buildOctagon(Path out, float radius, float startDeg) {
        out.reset();
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(startDeg + i * 45.0);
            float x = HALF + (float) Math.cos(ang) * radius;
            float y = HALF + (float) Math.sin(ang) * radius;
            if (i == 0) out.moveTo(x, y);
            else out.lineTo(x, y);
        }
        out.close();
    }
}
