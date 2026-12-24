package com.lclsound.player;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Isolated V144 Renderer for BREACH AT FIELD (third slot: 2 = 撕裂突破).
 *
 * V144 refinement pass on top of the user-accepted V143 -15° diagonal dual-lobe shear split:
 *   1. Cross-seam Tension Filaments (p=0.18..0.46): razor-thin amber/ivory membrane strands
 *      stretch between opposing kink nodes and snap one by one as the breach widens.
 *   2. Snap & Recoil opening curve (easeBreachOpen): brisk ~4.2% resistance overshoot before
 *      settling and releasing fully through the breach pulse.
 *   3. Layered Shear Lag: outer octagon bands separate ahead of inner bands (up to ~14% lag)
 *      for multi-layered spatial depth instead of moving as a single rigid plane.
 *   4. Seam Apex Pinch Flares: razor-narrow ivory/amber needle glints at both crack tips during
 *      charging and early manifest (p<0.30).
 *
 * Constraints:
 *   - Implements AtFieldRenderer (single source of truth for AT_* constants; zero duplicate IDs).
 *   - Protected V138 ABSOLUTE BARRIER and accepted V142 CLASSIC remain unaffected.
 *   - Single Canvas, Java 8, API 22 safe: zero BlurMaskFilter, zero particles, zero OpenGL,
 *     zero screenshot resampling, zero per-frame heap allocations.
 */
final class BreachAtFieldRenderer implements AtFieldRenderer {

    // Mild diagonal breach angle (~15 deg) for dynamic hand-torn momentum
    private static final float BREACH_ANGLE_DEG = -15.0f;
    private static final int BAND_COUNT = 5;
    private static final float[] BAND_RADIUS_RATIO = {1.00f, 0.72f, 0.51f, 0.37f, 0.27f};
    private static final float[] BAND_WEIGHT       = {1.00f, 0.86f, 0.74f, 0.64f, 0.56f};
    private static final float[] MANIFEST_DELAY    = {0.10f, 0.07f, 0.05f, 0.02f, 0.00f};
    private static final float[] COLLAPSE_START    = {0.82f, 0.84f, 0.87f, 0.90f, 0.92f};
    // Per-band shear lag factor (outer pulls ahead = 0.00; inner trails toward seam up to 0.14)
    private static final float[] BAND_LAG_RATIO    = {0.00f, 0.03f, 0.07f, 0.11f, 0.14f};
    private static final int[]   GAP_TINT_ALPHA    = {14, 11, 8, 6, 4};

    // Normalized seam kink profile (along local X in [-1, 1], lateral offset scaled to ±kinkAmp)
    private static final int SEAM_PTS = 9;
    private static final float[] SEAM_T = {-1.00f, -0.72f, -0.46f, -0.22f, 0.00f, 0.24f, 0.48f, 0.74f, 1.00f};
    private static final float[] SEAM_K = { 0.000f, 0.012f, -0.016f, 0.020f, 0.000f, -0.018f, 0.015f, -0.010f, 0.000f};

    // Cross-seam filament anchor indices & progressive snap thresholds (outer snap first, center last)
    private static final int[]   FILAMENT_IDX  = {2, 3, 4, 5, 6};
    private static final float[] FILAMENT_SNAP = {0.30f, 0.36f, 0.44f, 0.38f, 0.32f};
    private static final float[] FILAMENT_W    = {0.85f, 1.05f, 1.30f, 1.00f, 0.85f};

    // Normal EVA breach spectrum
    private static final int[] CORE_RGB_NORMAL = {
            Color.rgb(255, 204, 88),
            Color.rgb(255, 168, 42),
            Color.rgb(255, 136, 18),
            Color.rgb(242, 108, 12),
            Color.rgb(220, 88, 10)
    };
    private static final int[] GLOW_RGB_NORMAL = {
            Color.rgb(255, 122, 0),
            Color.rgb(250, 102, 0),
            Color.rgb(238, 86, 0),
            Color.rgb(218, 70, 0),
            Color.rgb(196, 56, 0)
    };
    private static final int[] EDGE_RGB_NORMAL = {
            Color.rgb(255, 86, 18),
            Color.rgb(244, 68, 14)
    };

    // Emergency crimson spectrum
    private static final int[] CORE_RGB_EMERGENCY = {
            Color.rgb(255, 132, 112),
            Color.rgb(255, 92, 72),
            Color.rgb(244, 64, 52),
            Color.rgb(224, 48, 40),
            Color.rgb(196, 34, 30)
    };
    private static final int[] GLOW_RGB_EMERGENCY = {
            Color.rgb(255, 52, 36),
            Color.rgb(238, 38, 30),
            Color.rgb(216, 28, 24),
            Color.rgb(194, 22, 20),
            Color.rgb(170, 18, 16)
    };
    private static final int[] EDGE_RGB_EMERGENCY = {
            Color.rgb(255, 32, 32),
            Color.rgb(226, 22, 24)
    };

    private final Path unitOctPath = new Path();
    private final Path seamPath = new Path();
    private final Path clipTopPath = new Path();
    private final Path clipBottomPath = new Path();
    private final float[] seamPxX = new float[SEAM_PTS];
    private final float[] seamPxY = new float[SEAM_PTS];

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint seamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint filamentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    BreachAtFieldRenderer() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeJoin(Paint.Join.MITER);
        strokePaint.setStrokeMiter(4.0f);

        seamPaint.setStyle(Paint.Style.STROKE);
        seamPaint.setStrokeCap(Paint.Cap.ROUND);
        seamPaint.setStrokeJoin(Paint.Join.MITER);

        filamentPaint.setStyle(Paint.Style.STROKE);
        filamentPaint.setStrokeCap(Paint.Cap.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        hintPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setAntiAlias(true);

        // Razor-sharp flat-top regular octagon (EVA TV standard 22.5 deg orientation)
        for (int i = 0; i < 8; i++) {
            double rad = Math.toRadians(22.5 + i * 45.0);
            float x = (float) Math.cos(rad);
            float y = (float) Math.sin(rad);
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
            String armedHintText) {

        if (atState == AT_IDLE) {
            return;
        }

        int[] corePalette = emergencyMode ? CORE_RGB_EMERGENCY : CORE_RGB_NORMAL;
        int[] glowPalette = emergencyMode ? GLOW_RGB_EMERGENCY : GLOW_RGB_NORMAL;
        int[] edgePalette = emergencyMode ? EDGE_RGB_EMERGENCY : EDGE_RGB_NORMAL;

        if (atState == AT_RIPPLE) {
            drawRipple(canvas, cx, cy, outerR, atFieldProgress, dp, corePalette, glowPalette);
            return;
        }

        if (atState == AT_ARMED) {
            drawArmed(canvas, cx, cy, outerR, bottomLimit, dp, corePalette, glowPalette, armedHintText);
            return;
        }

        if (atState == AT_CHARGING) {
            drawCharging(canvas, cx, cy, outerR, atChargeProgress, dp, corePalette, glowPalette, edgePalette);
            return;
        }

        if (atState == AT_CONTRACTING) {
            drawContracting(canvas, cx, cy, outerR, atFieldProgress, dp, corePalette, glowPalette, edgePalette);
            return;
        }

        if (atState == AT_DEPLOYING || atState == AT_AUTO_DEPLOY) {
            drawDeployingBreach(canvas, cx, cy, outerR, maxExpand, atFieldProgress, dp,
                    corePalette, glowPalette, edgePalette);
            return;
        }

        if (atState == AT_HANDOFF) {
            float fade = 1f - clamp01(atFieldProgress);
            if (fade > 0.01f) {
                drawCorridorLips(canvas, cx, cy, maxExpand * 1.15f, maxExpand * 0.42f, maxExpand * 0.05f,
                        maxExpand * 0.012f, fade * 0.55f, dp, corePalette[0], edgePalette[0], 0.35f * fade);
            }
        }
    }

    private void drawRipple(Canvas canvas, float cx, float cy, float outerR, float p, float dp,
                            int[] coreRgb, int[] glowRgb) {
        float t = clamp01(p);
        float ease = easeOutCubic(t);
        float fade = (1f - t) * (1f - 0.15f * t);
        float r = outerR * (0.94f + 0.18f * ease);
        drawOpticalOctagonBand(canvas, cx, cy, r, dp, 0.85f, fade * 0.80f, coreRgb[0], glowRgb[0], 0f, 0);

        float halfLen = outerR * (0.18f + 0.36f * ease);
        float flash = (float) Math.sin(t * Math.PI);
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);
        buildSeamGeometry(halfLen, 2.5f * dp * flash);
        seamPaint.setStrokeWidth(4.5f * dp);
        seamPaint.setColor(withAlpha(glowRgb[0], (int) (110 * flash)));
        canvas.drawPath(seamPath, seamPaint);
        seamPaint.setStrokeWidth(1.4f * dp);
        seamPaint.setColor(withAlpha(Color.rgb(255, 246, 224), (int) (220 * flash)));
        canvas.drawPath(seamPath, seamPaint);
        drawApexPinchFlares(canvas, halfLen, dp, flash * 0.7f, coreRgb[0]);
        canvas.restore();
    }

    private void drawArmed(Canvas canvas, float cx, float cy, float outerR, float bottomLimit, float dp,
                           int[] coreRgb, int[] glowRgb, String armedHintText) {
        drawOpticalOctagonBand(canvas, cx, cy, outerR * 1.04f, dp, 0.90f, 0.72f, coreRgb[0], glowRgb[0], 0f, 8);
        drawOpticalOctagonBand(canvas, cx, cy, outerR * 0.82f, dp, 0.68f, 0.45f, coreRgb[1], glowRgb[1], 0f, 5);

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);
        float startX = outerR * 0.56f;
        float endX = outerR * 1.12f;
        seamPaint.setStrokeWidth(2.6f * dp);
        seamPaint.setColor(withAlpha(glowRgb[0], 85));
        canvas.drawLine(-endX, 0f, -startX, 0f, seamPaint);
        canvas.drawLine(startX, 0f, endX, 0f, seamPaint);
        seamPaint.setStrokeWidth(1.0f * dp);
        seamPaint.setColor(withAlpha(Color.rgb(255, 238, 198), 165));
        canvas.drawLine(-endX * 0.96f, 0f, -startX * 1.04f, 0f, seamPaint);
        canvas.drawLine(startX * 1.04f, 0f, endX * 0.96f, 0f, seamPaint);
        canvas.restore();

        if (armedHintText != null && armedHintText.length() > 0) {
            hintPaint.setTextSize(10.5f * dp);
            float hintY = Math.min(cy + outerR + 24f * dp, bottomLimit - 12f * dp);
            hintPaint.setColor(Color.argb(170, 0, 0, 0));
            canvas.drawText(armedHintText, cx, hintY + 1f * dp, hintPaint);
            hintPaint.setColor(withAlpha(coreRgb[0], 220));
            canvas.drawText(armedHintText, cx, hintY, hintPaint);
        }
    }

    private void drawCharging(Canvas canvas, float cx, float cy, float outerR, float chargeP, float dp,
                              int[] coreRgb, int[] glowRgb, int[] edgeRgb) {
        float t = clamp01(chargeP);
        float ease = easeInOutQuad(t);
        float tension = 1f - 0.08f * ease;

        for (int i = 0; i < 3; i++) {
            float ratio = BAND_RADIUS_RATIO[i] * (0.98f + 0.14f * (1f - i * 0.25f) * ease) * tension;
            float alpha = 0.48f + 0.44f * ease * (1f - i * 0.18f);
            drawOpticalOctagonBand(canvas, cx, cy, outerR * ratio, dp, BAND_WEIGHT[i],
                    alpha, coreRgb[i], glowRgb[i], t > 0.65f ? (t - 0.65f) * 2.8f : 0f, GAP_TINT_ALPHA[i]);
        }

        float halfLen = outerR * (0.28f + 1.05f * ease);
        float kinkAmp = (1.5f + 5.0f * ease) * dp;
        float preSplit = t > 0.72f ? ((t - 0.72f) / 0.28f) * 3.5f * dp : 0f;

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);
        buildSeamGeometry(halfLen, kinkAmp);

        seamPaint.setStrokeWidth((5.0f + 5.0f * ease) * dp);
        seamPaint.setColor(withAlpha(edgeRgb[0], (int) (75 + 95 * ease)));
        canvas.drawPath(seamPath, seamPaint);

        if (preSplit > 0.2f) {
            canvas.save();
            canvas.translate(0f, -preSplit);
            seamPaint.setStrokeWidth(1.6f * dp);
            seamPaint.setColor(withAlpha(coreRgb[0], (int) (190 * ease)));
            canvas.drawPath(seamPath, seamPaint);
            canvas.restore();

            canvas.save();
            canvas.translate(0f, preSplit);
            seamPaint.setStrokeWidth(1.6f * dp);
            seamPaint.setColor(withAlpha(coreRgb[0], (int) (190 * ease)));
            canvas.drawPath(seamPath, seamPaint);
            canvas.restore();
        }

        seamPaint.setStrokeWidth((1.4f + 1.2f * ease) * dp);
        seamPaint.setColor(withAlpha(Color.rgb(255, 248, 228), (int) (170 + 80 * ease)));
        canvas.drawPath(seamPath, seamPaint);

        // #4 Apex pinch flares highlighting the outward-tearing stress tips during charge
        drawApexPinchFlares(canvas, halfLen, dp, 0.35f + 0.65f * ease, coreRgb[0]);
        canvas.restore();
    }

    private void drawContracting(Canvas canvas, float cx, float cy, float outerR, float p, float dp,
                                 int[] coreRgb, int[] glowRgb, int[] edgeRgb) {
        float t = clamp01(p);
        float recoil = 1f - 0.14f * (float) Math.sin(t * Math.PI);
        for (int i = 0; i < 3; i++) {
            drawOpticalOctagonBand(canvas, cx, cy, outerR * BAND_RADIUS_RATIO[i] * recoil * 1.06f,
                    dp, BAND_WEIGHT[i], 0.88f - i * 0.14f, coreRgb[i], glowRgb[i], 0.65f, GAP_TINT_ALPHA[i]);
        }
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);
        float halfLen = outerR * 1.18f * recoil;
        buildSeamGeometry(halfLen, 4.0f * dp);
        seamPaint.setStrokeWidth(7.5f * dp);
        seamPaint.setColor(withAlpha(edgeRgb[0], 145));
        canvas.drawPath(seamPath, seamPaint);
        seamPaint.setStrokeWidth(2.1f * dp);
        seamPaint.setColor(Color.argb(245, 255, 250, 236));
        canvas.drawPath(seamPath, seamPaint);
        drawApexPinchFlares(canvas, halfLen, dp, 1.0f, coreRgb[0]);
        canvas.restore();
    }

    private void drawDeployingBreach(Canvas canvas, float cx, float cy, float outerR, float maxExpand,
                                     float progress, float dp, int[] coreRgb, int[] glowRgb, int[] edgeRgb) {
        float p = clamp01(progress);

        float expandEase = easeOutCubic(clamp01(p / 0.36f));
        float splitT = clamp01((p - 0.18f) / 0.64f);
        // #2 Snap & Recoil opening curve (~4.2% resistance overshoot before settling)
        float splitEase = easeBreachOpen(splitT);

        float pulse = 0f;
        if (p >= 0.52f && p <= 0.84f) {
            float pt = (p - 0.52f) / 0.32f;
            pulse = (float) Math.sin(pt * Math.PI);
        }

        float baseOuter = outerR + (maxExpand - outerR) * expandEase;
        float halfSeamLen = baseOuter * 1.32f;
        float kinkAmp = Math.min(11f * dp, baseOuter * 0.022f);

        float splitHalfGap = maxExpand * 0.44f * splitEase;
        float shearOffset = maxExpand * 0.055f * splitEase;
        float globalLipsFade = p < 0.78f ? clamp01(p / 0.18f) : 1f - clamp01((p - 0.78f) / 0.22f);

        if (splitHalfGap > 1f * dp && globalLipsFade > 0.02f) {
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(BREACH_ANGLE_DEG);
            fillPaint.setColor(withAlpha(edgeRgb[1], (int) (18 * globalLipsFade * (0.4f + 0.6f * pulse))));
            canvas.drawRect(-halfSeamLen, -splitHalfGap, halfSeamLen, splitHalfGap, fillPaint);
            canvas.restore();
        }

        buildSeamGeometry(halfSeamLen, kinkAmp);
        float clipExtent = halfSeamLen * 1.35f;
        buildHalfClipPaths(clipExtent);

        // TOP half-lobe with #3 layered shear lag per octagon band
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);
        canvas.translate(-shearOffset, -splitHalfGap);
        canvas.clipPath(clipTopPath);
        canvas.rotate(-BREACH_ANGLE_DEG);
        drawLayeredBands(canvas, baseOuter, p, pulse, dp, coreRgb, glowRgb, splitHalfGap, shearOffset, 1f);
        canvas.restore();

        // BOTTOM half-lobe with #3 layered shear lag per octagon band
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);
        canvas.translate(shearOffset, splitHalfGap);
        canvas.clipPath(clipBottomPath);
        canvas.rotate(-BREACH_ANGLE_DEG);
        drawLayeredBands(canvas, baseOuter, p, pulse, dp, coreRgb, glowRgb, splitHalfGap, shearOffset, -1f);
        canvas.restore();

        // #1 Cross-seam tension filaments (stretch & snap during early split p=0.18..0.46)
        if (p >= 0.18f && p <= 0.46f && splitHalfGap > 1.0f * dp) {
            drawTensionFilaments(canvas, cx, cy, splitHalfGap, shearOffset, p, dp, coreRgb[0]);
        }

        // Torn tension lips strictly along both sheared edges
        drawCorridorLips(canvas, cx, cy, halfSeamLen, splitHalfGap, shearOffset, kinkAmp,
                globalLipsFade, dp, coreRgb[0], edgeRgb[0], pulse);

        // #4 Brief apex pinch flares at the start of manifest/tearing (p < 0.30)
        if (p < 0.30f) {
            float tipAlpha = 1f - clamp01((p - 0.10f) / 0.20f);
            if (tipAlpha > 0.02f) {
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate(BREACH_ANGLE_DEG);
                drawApexPinchFlares(canvas, halfSeamLen * 0.94f, dp, tipAlpha, coreRgb[0]);
                canvas.restore();
            }
        }
    }

    /** #3 Renders each band with subtle inward lag so inner layers trail behind the outer breach. */
    private void drawLayeredBands(Canvas canvas, float baseOuter, float p, float pulse, float dp,
                                  int[] coreRgb, int[] glowRgb, float splitHalfGap, float shearOffset,
                                  float topSign) {
        double rad = Math.toRadians(BREACH_ANGLE_DEG);
        float cosA = (float) Math.cos(rad);
        float sinA = (float) Math.sin(rad);

        for (int i = 0; i < BAND_COUNT; i++) {
            float mStart = MANIFEST_DELAY[i];
            float mT = clamp01((p - mStart) / 0.24f);
            if (mT <= 0.005f) continue;

            float cStart = COLLAPSE_START[i];
            float cFade = p <= cStart ? 1f : 1f - clamp01((p - cStart) / (1f - cStart));
            float alpha = easeOutCubic(mT) * cFade * (0.94f - i * 0.09f);
            if (alpha <= 0.01f) continue;

            float lag = BAND_LAG_RATIO[i];
            float lagXLocal = shearOffset * lag * topSign;
            float lagYLocal = splitHalfGap * lag * topSign;
            float dx = lagXLocal * cosA - lagYLocal * sinA;
            float dy = lagXLocal * sinA + lagYLocal * cosA;

            float r = baseOuter * BAND_RADIUS_RATIO[i];
            drawOpticalOctagonBand(canvas, dx, dy, r, dp, BAND_WEIGHT[i],
                    alpha, coreRgb[i], glowRgb[i], pulse, GAP_TINT_ALPHA[i]);
        }
    }

    /** #1 Razor-thin cross-seam tension filaments that stretch and snap progressively as gap widens. */
    private void drawTensionFilaments(Canvas canvas, float cx, float cy, float splitHalfGap,
                                      float shearOffset, float p, float dp, int coreRgb) {
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);

        for (int k = 0; k < FILAMENT_IDX.length; k++) {
            int idx = FILAMENT_IDX[k];
            float snapAt = FILAMENT_SNAP[k];
            if (p >= snapAt) continue;

            float life = 1f - clamp01((p - 0.18f) / (snapAt - 0.18f));
            float wFactor = FILAMENT_W[k] * (0.42f + 0.58f * life);
            float xTop = seamPxX[idx] - shearOffset;
            float yTop = seamPxY[idx] - splitHalfGap;
            float xBot = seamPxX[idx] + shearOffset;
            float yBot = seamPxY[idx] + splitHalfGap;

            filamentPaint.setStrokeWidth((1.8f * wFactor) * dp);
            filamentPaint.setColor(withAlpha(coreRgb, (int) (135 * life)));
            canvas.drawLine(xTop, yTop, xBot, yBot, filamentPaint);

            filamentPaint.setStrokeWidth((0.8f * wFactor) * dp);
            filamentPaint.setColor(withAlpha(Color.rgb(255, 248, 232), (int) (215 * life)));
            canvas.drawLine(xTop, yTop, xBot, yBot, filamentPaint);
        }

        canvas.restore();
    }

    /** #4 Needle-thin razor glints along the fracture axis at both crack tips (zero round blobs). */
    private void drawApexPinchFlares(Canvas canvas, float halfLen, float dp, float intensity, int coreRgb) {
        float a = clamp01(intensity);
        if (a <= 0.02f) return;

        float needleX = (18f + 22f * a) * dp;
        float needleY = (4.5f + 4.0f * a) * dp;

        for (int dir = -1; dir <= 1; dir += 2) {
            float tx = dir * halfLen;
            // Outer amber needle along fracture axis
            seamPaint.setStrokeWidth(2.4f * dp);
            seamPaint.setColor(withAlpha(coreRgb, (int) (155 * a)));
            canvas.drawLine(tx - needleX, 0f, tx + needleX, 0f, seamPaint);
            // Inner ivory pinch core + tiny crisp perpendicular glint
            seamPaint.setStrokeWidth(1.05f * dp);
            seamPaint.setColor(withAlpha(Color.rgb(255, 250, 238), (int) (235 * a)));
            canvas.drawLine(tx - needleX * 0.72f, 0f, tx + needleX * 0.72f, 0f, seamPaint);
            canvas.drawLine(tx, -needleY, tx, needleY, seamPaint);
        }
    }

    private void drawCorridorLips(Canvas canvas, float cx, float cy, float halfSeamLen,
                                  float splitHalfGap, float shearOffset, float kinkAmp,
                                  float fade, float dp, int coreRgb, int edgeRgb, float pulse) {
        if (fade <= 0.01f) return;
        buildSeamGeometry(halfSeamLen, kinkAmp);

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(BREACH_ANGLE_DEG);

        canvas.save();
        canvas.translate(-shearOffset, -splitHalfGap);
        drawSingleTornLip(canvas, dp, coreRgb, edgeRgb, fade, pulse, -1f);
        canvas.restore();

        canvas.save();
        canvas.translate(shearOffset, splitHalfGap);
        drawSingleTornLip(canvas, dp, coreRgb, edgeRgb, fade, pulse, 1f);
        canvas.restore();

        canvas.restore();
    }

    private void drawSingleTornLip(Canvas canvas, float dp, int coreRgb, int edgeRgb,
                                   float fade, float pulse, float outDir) {
        seamPaint.setStrokeWidth((9.0f + 5.0f * pulse) * dp);
        seamPaint.setColor(withAlpha(edgeRgb, (int) (78 * fade)));
        canvas.drawPath(seamPath, seamPaint);

        seamPaint.setStrokeWidth((3.8f + 1.6f * pulse) * dp);
        seamPaint.setColor(withAlpha(coreRgb, (int) (180 * fade)));
        canvas.drawPath(seamPath, seamPaint);

        if (pulse > 0.12f) {
            float shift = 1.5f * dp * pulse * outDir;
            canvas.save();
            canvas.translate(0f, shift);
            seamPaint.setStrokeWidth(1.8f * dp);
            seamPaint.setColor(withAlpha(edgeRgb, (int) (135 * pulse * fade)));
            canvas.drawPath(seamPath, seamPaint);
            canvas.restore();
        }

        seamPaint.setStrokeWidth((1.5f + 0.6f * pulse) * dp);
        seamPaint.setColor(withAlpha(Color.rgb(255, 248, 232), (int) (242 * fade)));
        canvas.drawPath(seamPath, seamPaint);
    }

    private void drawOpticalOctagonBand(Canvas canvas, float cx, float cy, float radius, float dp,
                                        float weight, float alpha, int coreRgb, int glowRgb,
                                        float pulse, int gapTintAlpha) {
        if (radius <= 1f || alpha <= 0.01f) return;

        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(radius, radius);

        float inv = 1f / radius;

        if (gapTintAlpha > 0) {
            fillPaint.setColor(withAlpha(glowRgb, (int) (gapTintAlpha * alpha)));
            canvas.drawPath(unitOctPath, fillPaint);
        }

        if (pulse > 0.12f) {
            float bloomScale = 1f + (1.25f * dp * pulse) * inv;
            canvas.save();
            canvas.scale(bloomScale, bloomScale);
            strokePaint.setStrokeWidth((10.0f * weight + 3.0f * pulse) * dp * inv);
            strokePaint.setColor(withAlpha(glowRgb, (int) (54 * alpha)));
            canvas.drawPath(unitOctPath, strokePaint);
            canvas.restore();
        } else {
            strokePaint.setStrokeWidth(10.0f * weight * dp * inv);
            strokePaint.setColor(withAlpha(glowRgb, (int) (46 * alpha)));
            canvas.drawPath(unitOctPath, strokePaint);
        }

        strokePaint.setStrokeWidth((4.4f * weight + 1.0f * pulse) * dp * inv);
        strokePaint.setColor(withAlpha(coreRgb, (int) (132 * alpha)));
        canvas.drawPath(unitOctPath, strokePaint);

        strokePaint.setStrokeWidth(2.0f * weight * dp * inv);
        strokePaint.setColor(withAlpha(coreRgb, (int) (216 * alpha)));
        canvas.drawPath(unitOctPath, strokePaint);

        if (pulse > 0.12f) {
            float coreScale = Math.max(0.5f, 1f - (0.90f * dp * pulse) * inv);
            canvas.save();
            canvas.scale(coreScale, coreScale);
            strokePaint.setStrokeWidth(1.05f * weight * dp * inv);
            strokePaint.setColor(withAlpha(Color.rgb(255, 246, 224), (int) (238 * alpha)));
            canvas.drawPath(unitOctPath, strokePaint);
            canvas.restore();
        } else {
            strokePaint.setStrokeWidth(0.95f * weight * dp * inv);
            strokePaint.setColor(withAlpha(Color.rgb(255, 244, 218), (int) (210 * alpha)));
            canvas.drawPath(unitOctPath, strokePaint);
        }

        canvas.restore();
    }

    private void buildSeamGeometry(float halfLen, float kinkAmp) {
        seamPath.reset();
        for (int i = 0; i < SEAM_PTS; i++) {
            float x = SEAM_T[i] * halfLen;
            float y = SEAM_K[i] * 50.0f * kinkAmp;
            seamPxX[i] = x;
            seamPxY[i] = y;
            if (i == 0) seamPath.moveTo(x, y);
            else seamPath.lineTo(x, y);
        }
    }

    private void buildHalfClipPaths(float extent) {
        clipTopPath.reset();
        clipTopPath.moveTo(-extent, -extent);
        clipTopPath.lineTo(extent, -extent);
        clipTopPath.lineTo(extent, seamPxY[SEAM_PTS - 1]);
        for (int i = SEAM_PTS - 1; i >= 0; i--) {
            clipTopPath.lineTo(seamPxX[i], seamPxY[i]);
        }
        clipTopPath.lineTo(-extent, seamPxY[0]);
        clipTopPath.close();

        clipBottomPath.reset();
        clipBottomPath.moveTo(-extent, extent);
        clipBottomPath.lineTo(-extent, seamPxY[0]);
        for (int i = 0; i < SEAM_PTS; i++) {
            clipBottomPath.lineTo(seamPxX[i], seamPxY[i]);
        }
        clipBottomPath.lineTo(extent, seamPxY[SEAM_PTS - 1]);
        clipBottomPath.lineTo(extent, extent);
        clipBottomPath.close();
    }

    /** #2 Brisk tear opening with ~4.2% resistance overshoot before settling cleanly. */
    private static float easeBreachOpen(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        float base = easeOutCubic(t);
        float overshoot = (float) (0.042 * Math.sin(t * Math.PI * 1.35) * (1.0 - t));
        return base + overshoot;
    }

    private static int withAlpha(int rgb, int a) {
        int ca = a < 0 ? 0 : (a > 255 ? 255 : a);
        return Color.argb(ca, Color.red(rgb), Color.green(rgb), Color.blue(rgb));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float easeInOutQuad(float t) {
        return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2.0) * 0.5f;
    }
}
