package com.lclsound.player;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Isolated V142 Renderer for CLASSIC AT FIELD (second slot, default remains V138 ABSOLUTE BARRIER).
 *
 * V142 refinement pass on top of the user-accepted V141 Ep. 19 optical octagon bands:
 *   1. Exponential perspective corridor depth (1.00 / 0.72 / 0.51 / 0.37 / 0.27) for instant
 *      spatial tunnel depth without extra draw calls.
 *   2. Razor-straight glass-facet sheen sweep gliding strictly along the 8 crisp edges during
 *      the calm defense hold & interference pulse (zero edge wobble, zero particles).
 *   3. Transient optical chromatic dispersion during peak radial interference (outer amber-red
 *      bloom shifts subtly outward +1.2dp while pale ivory core shifts inward -0.9dp).
 *
 * Constraints:
 *   - Completely isolated from EvaThemeViews V138 ABSOLUTE BARRIER (zero shared Paint/Path/state).
 *   - Single Canvas, Java 8, API 22 safe: zero BlurMaskFilter, zero particles, zero OpenGL,
 *     zero screenshot resampling, zero per-frame heap allocations.
 *   - Special mechanisms (breach/tearing, erosion, inversion, Anti-AT FIELD) remain separate studies.
 */
final class ClassicAtFieldRenderer implements AtFieldRenderer {

    // 1. Exponential perspective corridor spacing (outer wide -> inner dense optical tunnel)
    private static final int BAND_COUNT = 5;
    private static final float[] BAND_RADIUS_RATIO = {1.00f, 0.72f, 0.51f, 0.37f, 0.27f};
    private static final float[] MANIFEST_DELAY    = {0.20f, 0.14f, 0.09f, 0.04f, 0.00f};
    private static final float[] INTERF_LAG        = {0.00f, 0.04f, 0.08f, 0.12f, 0.16f};
    private static final float[] COLLAPSE_START    = {0.80f, 0.83f, 0.86f, 0.89f, 0.91f};
    private static final float[] BAND_WEIGHT       = {1.00f, 0.86f, 0.74f, 0.64f, 0.56f};
    private static final int[]   GAP_TINT_ALPHA    = {14, 11, 8, 6, 4};

    // Classic EVA amber-orange spectrum
    private static final int[] CORE_RGB_NORMAL = {
            Color.rgb(255, 198, 72),
            Color.rgb(255, 166, 36),
            Color.rgb(255, 142, 16),
            Color.rgb(242, 120, 12),
            Color.rgb(224, 102, 10)
    };
    private static final int[] GLOW_RGB_NORMAL = {
            Color.rgb(255, 136, 0),
            Color.rgb(255, 122, 0),
            Color.rgb(245, 104, 0),
            Color.rgb(228, 88, 0),
            Color.rgb(210, 74, 0)
    };
    private static final int[] DISPERSION_RGB_NORMAL = {
            Color.rgb(255, 92, 16),
            Color.rgb(246, 78, 12),
            Color.rgb(232, 66, 10),
            Color.rgb(214, 56, 10),
            Color.rgb(196, 48, 10)
    };
    private static final int[] CORE_RGB_EMERGENCY = {
            Color.rgb(255, 118, 96),
            Color.rgb(255, 86, 68),
            Color.rgb(242, 62, 50),
            Color.rgb(222, 48, 40),
            Color.rgb(196, 36, 32)
    };
    private static final int[] GLOW_RGB_EMERGENCY = {
            Color.rgb(255, 58, 42),
            Color.rgb(240, 44, 34),
            Color.rgb(220, 34, 28),
            Color.rgb(196, 28, 24),
            Color.rgb(172, 22, 20)
    };
    private static final int[] DISPERSION_RGB_EMERGENCY = {
            Color.rgb(255, 36, 36),
            Color.rgb(232, 28, 28),
            Color.rgb(210, 22, 24),
            Color.rgb(188, 18, 20),
            Color.rgb(164, 16, 18)
    };

    private final Path unitOctPath = new Path();
    private final float[] octX = new float[8];
    private final float[] octY = new float[8];
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    ClassicAtFieldRenderer() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeJoin(Paint.Join.MITER);
        strokePaint.setStrokeMiter(4.0f);
        sheenPaint.setStyle(Paint.Style.STROKE);
        sheenPaint.setStrokeCap(Paint.Cap.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        hintPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setAntiAlias(true);

        // Razor-sharp flat-top regular octagon (EVA TV standard 22.5 deg orientation)
        for (int i = 0; i < 8; i++) {
            double rad = Math.toRadians(22.5 + i * 45.0);
            float x = (float) Math.cos(rad);
            float y = (float) Math.sin(rad);
            octX[i] = x;
            octY[i] = y;
            if (i == 0) unitOctPath.moveTo(x, y);
            else unitOctPath.lineTo(x, y);
        }
        unitOctPath.close();
    }

    @Override
    public void drawState(
            Canvas canvas,
            int atState,
            float atFieldProgress,
            float atChargeProgress,
            float cx,
            float cy,
            float coverR,
            float outerR,
            float maxExpand,
            float bottomLimit,
            float dp,
            boolean emergencyMode,
            String holdHintText) {
        final int[] corePalette = emergencyMode ? CORE_RGB_EMERGENCY : CORE_RGB_NORMAL;
        final int[] glowPalette = emergencyMode ? GLOW_RGB_EMERGENCY : GLOW_RGB_NORMAL;
        final int[] dispPalette = emergencyMode ? DISPERSION_RGB_EMERGENCY : DISPERSION_RGB_NORMAL;

        if (atState == EvaThemeViews.LclSyncTurntableView.AT_RIPPLE) {
            drawRipple(canvas, atFieldProgress, cx, cy, coverR, dp, corePalette, glowPalette, dispPalette);
        } else if (atState == EvaThemeViews.LclSyncTurntableView.AT_ARMED) {
            drawArmed(canvas, cx, cy, coverR, outerR, bottomLimit, dp, corePalette, glowPalette, dispPalette, holdHintText);
        } else if (atState == EvaThemeViews.LclSyncTurntableView.AT_CHARGING
                || atState == EvaThemeViews.LclSyncTurntableView.AT_CONTRACTING) {
            drawCharge(canvas, atChargeProgress, cx, cy, coverR, dp, corePalette, glowPalette, dispPalette);
        } else if (atState == EvaThemeViews.LclSyncTurntableView.AT_DEPLOYING) {
            drawBarrier(canvas, atFieldProgress, cx, cy, coverR, maxExpand, dp, corePalette, glowPalette, dispPalette, true);
        } else if (atState == EvaThemeViews.LclSyncTurntableView.AT_AUTO_DEPLOY) {
            drawBarrier(canvas, atFieldProgress, cx, cy, coverR, maxExpand, dp, corePalette, glowPalette, dispPalette, false);
        }
    }

    private void drawRipple(Canvas canvas, float p, float cx, float cy, float coverR,
                            float dp, int[] corePalette, int[] glowPalette, int[] dispPalette) {
        for (int k = 0; k < 2; k++) {
            float delay = k * 0.14f;
            float local = clamp01((p - delay) / (1f - delay));
            if (local <= 0f || local >= 1f) continue;
            float ease = easeOutCubic(local);
            float r = coverR * (1.02f + ease * (0.28f + k * 0.14f));
            float fade = 1f - local;
            drawOpticalOctagonBand(canvas, cx, cy, r, dp, 0.80f - k * 0.16f,
                    fade * fade * (k == 0 ? 0.92f : 0.62f), 0f,
                    corePalette[k], glowPalette[k], dispPalette[k]);
        }
    }

    private void drawArmed(Canvas canvas, float cx, float cy, float coverR, float outerR,
                           float bottomLimit, float dp, int[] corePalette, int[] glowPalette,
                           int[] dispPalette, String holdHintText) {
        drawOpticalOctagonBand(canvas, cx, cy, coverR * 1.12f, dp, 0.72f, 0.44f, 0f,
                corePalette[0], glowPalette[0], dispPalette[0]);
        drawOpticalOctagonBand(canvas, cx, cy, coverR * 1.26f, dp, 0.56f, 0.24f, 0f,
                corePalette[1], glowPalette[1], dispPalette[1]);
        if (holdHintText != null && !holdHintText.isEmpty()) {
            float hintY = cy + outerR + 24f * dp;
            if (hintY > bottomLimit - 2f * dp) {
                hintY = cy - outerR - 14f * dp;
            }
            hintPaint.setTextSize(10.0f * dp);
            int rgb = corePalette[0];
            hintPaint.setColor(Color.argb(152, Color.red(rgb), Color.green(rgb), Color.blue(rgb)));
            canvas.drawText(holdHintText, cx, hintY, hintPaint);
        }
    }

    private void drawCharge(Canvas canvas, float cp, float cx, float cy, float coverR,
                            float dp, int[] corePalette, int[] glowPalette, int[] dispPalette) {
        float c = clamp01(cp);
        for (int k = 2; k >= 0; k--) {
            float r = coverR * (1.06f + k * 0.16f + c * (0.28f + k * 0.08f));
            float alphaFactor = clamp01((0.35f + c * 0.65f) * (1.0f - k * 0.16f));
            drawOpticalOctagonBand(canvas, cx, cy, r, dp, 0.72f + c * 0.28f - k * 0.10f,
                    alphaFactor, c * 0.25f, corePalette[k], glowPalette[k], dispPalette[k]);
        }
    }

    private void drawBarrier(
            Canvas canvas,
            float rawP,
            float cx,
            float cy,
            float coverR,
            float maxExpand,
            float dp,
            int[] corePalette,
            int[] glowPalette,
            int[] dispPalette,
            boolean isFullDeploy) {
        final float p = clamp01(rawP);
        if (p <= 0.001f || p >= 0.999f) return;

        final float manifestEnd = 0.36f;
        final float defenseEnd = isFullDeploy ? 0.62f : 0.56f;
        final float interfereEnd = isFullDeploy ? 0.80f : 0.76f;

        // Normalized progress for crisp edge sheen sweep across defense + interference (0.30..0.82)
        float sheenPhase = clamp01((p - 0.30f) / 0.52f);

        for (int k = 0; k < BAND_COUNT; k++) {
            float mDelay = MANIFEST_DELAY[k];
            float localManifest = clamp01((p - mDelay) / Math.max(0.08f, manifestEnd - mDelay));
            if (localManifest <= 0f) continue;
            float expandEase = easeOutExpo(localManifest);

            float pulse = 0f;
            if (p > defenseEnd && p < interfereEnd + INTERF_LAG[k]) {
                float span = interfereEnd - defenseEnd;
                float it = (p - defenseEnd - INTERF_LAG[k]) / span;
                if (it > 0f && it < 1f) {
                    pulse = (float) Math.sin(it * Math.PI);
                }
            }

            float collapseStart = COLLAPSE_START[k];
            float collapseT = p > collapseStart ? clamp01((p - collapseStart) / Math.max(0.06f, 1f - collapseStart)) : 0f;
            if (collapseT >= 1f) continue;
            float alphaFactor = expandEase * (1f - collapseT * collapseT);

            float targetR = maxExpand * BAND_RADIUS_RATIO[k];
            float startR = coverR * (0.72f + (BAND_COUNT - 1 - k) * 0.05f);
            float r = startR + (targetR - startR) * expandEase;
            r *= (1f + pulse * 0.022f);
            r *= (1f + collapseT * 0.015f);
            if (r <= 2f) continue;

            // Near-transparent spatial film pane
            int filmA = Math.round((GAP_TINT_ALPHA[k] + pulse * 8f) * alphaFactor);
            if (filmA > 0) {
                int glowRgb = glowPalette[k];
                canvas.save();
                canvas.translate(cx, cy);
                canvas.scale(r, r);
                fillPaint.setColor(Color.argb(Math.min(26, filmA), Color.red(glowRgb), Color.green(glowRgb), Color.blue(glowRgb)));
                canvas.drawPath(unitOctPath, fillPaint);
                canvas.restore();
            }

            // 4-pass optical glow ribbon + Feature 3 transient optical chromatic dispersion
            drawOpticalOctagonBand(canvas, cx, cy, r, dp, BAND_WEIGHT[k], alphaFactor, pulse,
                    corePalette[k], glowPalette[k], dispPalette[k]);

            // Feature 2: Razor-straight glass-facet sheen sweep on outer 2 bands during hold/interference
            if (k < 2 && p >= 0.30f && p <= 0.84f && alphaFactor > 0.25f) {
                drawFacetSheen(canvas, cx, cy, r, dp, k, sheenPhase, alphaFactor, pulse);
            }
        }
    }

    /**
     * 4-pass cel-style optical glow band + Feature 3 transient chromatic dispersion on shock pulse.
     */
    private void drawOpticalOctagonBand(
            Canvas canvas,
            float cx,
            float cy,
            float r,
            float dp,
            float weight,
            float alphaFactor,
            float pulse,
            int coreRgb,
            int glowRgb,
            int dispRgb) {
        if (alphaFactor <= 0.01f || r <= 2f) return;

        final int gr = Color.red(glowRgb), gg = Color.green(glowRgb), gb = Color.blue(glowRgb);
        final int cr = Color.red(coreRgb), cg = Color.green(coreRgb), cb = Color.blue(coreRgb);
        final float boost = 1f + pulse * 0.35f;

        // Transient dispersion offsets only activate visibly near peak pulse (> 0.12)
        final float dispStrength = pulse > 0.12f ? (pulse - 0.12f) / 0.88f : 0f;
        final float outerDispR = r + (1.25f * dp * dispStrength);
        final float innerCoreR = Math.max(2f, r - (0.90f * dp * dispStrength));

        // Pass 1: Wide soft optical bloom ribbon (slightly outward during transient dispersion)
        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(outerDispR, outerDispR);
        strokePaint.setStrokeWidth(((13.0f * weight) * dp) / outerDispR);
        strokePaint.setColor(Color.argb(clamp255(Math.round(28f * alphaFactor * boost)), gr, gg, gb));
        canvas.drawPath(unitOctPath, strokePaint);
        canvas.restore();

        // Optional thin amber-red outer dispersion fringe during shock pulse peak only
        if (dispStrength > 0.05f) {
            float fringeR = r + (1.65f * dp * dispStrength);
            canvas.save();
            canvas.translate(cx, cy);
            canvas.scale(fringeR, fringeR);
            strokePaint.setStrokeWidth(((1.4f * weight) * dp) / fringeR);
            strokePaint.setColor(Color.argb(clamp255(Math.round(92f * alphaFactor * dispStrength)),
                    Color.red(dispRgb), Color.green(dispRgb), Color.blue(dispRgb)));
            canvas.drawPath(unitOctPath, strokePaint);
            canvas.restore();
        }

        // Pass 2 & 3: Mid luminous amber band + crisp hot orange structural edge (strictly aligned at r)
        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(r, r);
        strokePaint.setStrokeWidth(((5.6f * weight) * dp) / r);
        strokePaint.setColor(Color.argb(clamp255(Math.round(86f * alphaFactor * boost)), gr, gg, gb));
        canvas.drawPath(unitOctPath, strokePaint);

        strokePaint.setStrokeWidth(((2.1f * weight) * dp) / r);
        strokePaint.setColor(Color.argb(clamp255(Math.round(220f * alphaFactor * boost)), cr, cg, cb));
        canvas.drawPath(unitOctPath, strokePaint);
        canvas.restore();

        // Pass 4: Razor-thin pale ivory core highlight (shifts slightly inward during dispersion)
        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(innerCoreR, innerCoreR);
        strokePaint.setStrokeWidth(((0.95f * weight) * dp) / innerCoreR);
        strokePaint.setColor(Color.argb(clamp255(Math.round((178f + pulse * 62f) * alphaFactor)), 255, 248, 224));
        canvas.drawPath(unitOctPath, strokePaint);
        canvas.restore();
    }

    /**
     * Razor-straight specular highlight gliding along octagon edges (cut optical glass reflection).
     * Never bends the straight edge and allocates zero objects.
     */
    private void drawFacetSheen(
            Canvas canvas,
            float cx,
            float cy,
            float r,
            float dp,
            int bandIdx,
            float sheenPhase,
            float alphaFactor,
            float pulse) {
        final float glintHalfLen = 0.22f;
        final int edgeStep = bandIdx == 0 ? 1 : 2;
        final float baseAlpha = (bandIdx == 0 ? 175f : 120f) * alphaFactor * (1f + pulse * 0.25f);
        sheenPaint.setStrokeWidth((bandIdx == 0 ? 2.2f : 1.5f) * dp);

        for (int e = 0; e < 8; e += edgeStep) {
            // Stagger sweep along opposite/adjacent edges symmetrically
            float offset = (e % 4) * 0.14f + bandIdx * 0.10f;
            float u = (sheenPhase * 1.45f - offset);
            if (u <= -glintHalfLen || u >= 1f + glintHalfLen) continue;
            float t0 = clamp01(u - glintHalfLen);
            float t1 = clamp01(u + glintHalfLen);
            if (t1 - t0 < 0.04f) continue;

            float env = (float) Math.sin(clamp01(u) * Math.PI);
            int a = clamp255(Math.round(baseAlpha * env));
            if (a <= 4) continue;

            int next = (e + 1) % 8;
            float x0 = cx + r * (octX[e] + (octX[next] - octX[e]) * t0);
            float y0 = cy + r * (octY[e] + (octY[next] - octY[e]) * t0);
            float x1 = cx + r * (octX[e] + (octX[next] - octX[e]) * t1);
            float y1 = cy + r * (octY[e] + (octY[next] - octY[e]) * t1);

            sheenPaint.setColor(Color.argb(a, 255, 252, 236));
            canvas.drawLine(x0, y0, x1, y1, sheenPaint);
        }
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float easeOutExpo(float t) {
        return t >= 1f ? 1f : (float) (1.0 - Math.pow(2.0, -7.5 * t));
    }
}
