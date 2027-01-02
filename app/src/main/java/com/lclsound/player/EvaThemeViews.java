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

/**
 * EVA MAGI Cockpit HUD custom views supporting switchable themes:
 * - THEME_UNIT_02 (0): Tactical instrument bezel, zero hex bitmap overdraw, mirror waveform, 45-deg chamfer switches.
 * - THEME_UNIT_00 (1): Classic MAGI 2.0 localized hex radar glow + bottom-aligned spectrum + hex pill buttons.
 */
public final class EvaThemeViews {

    public static final int THEME_UNIT_02 = LclPalette.THEME_UNIT_02;
    public static final int THEME_UNIT_00 = LclPalette.THEME_UNIT_00;
    public static final int THEME_UNIT_01 = LclPalette.THEME_UNIT_01;

    public static final int COLOR_BG_OLED = LclPalette.COLOR_BG_OLED;
    public static final int COLOR_PANEL = LclPalette.COLOR_PANEL;
    public static final int COLOR_PURPLE = LclPalette.COLOR_PURPLE;
    public static final int COLOR_PURPLE_DIM = LclPalette.COLOR_PURPLE_DIM;
    public static final int COLOR_GREEN = LclPalette.COLOR_GREEN;
    public static final int COLOR_AMBER = LclPalette.COLOR_AMBER;
    public static final int COLOR_EMERGENCY_RED = LclPalette.COLOR_EMERGENCY_RED;
    public static final int COLOR_TEXT_MUTED = LclPalette.COLOR_TEXT_MUTED;
    // EVA-02 紅蓮 (THEME_UNIT_02 = 0)
    public static final int COLOR_UNIT02_BG = LclPalette.COLOR_UNIT02_BG;
    public static final int COLOR_UNIT02_PRIMARY = LclPalette.COLOR_UNIT02_PRIMARY;
    public static final int COLOR_UNIT02_SECONDARY = LclPalette.COLOR_UNIT02_SECONDARY;
    public static final int COLOR_UNIT02_DOCK = LclPalette.COLOR_UNIT02_DOCK;
    // EVA-00 蒼藍 (THEME_UNIT_00 = 1)
    public static final int COLOR_UNIT00_BG = LclPalette.COLOR_UNIT00_BG;
    public static final int COLOR_UNIT00_PRIMARY = LclPalette.COLOR_UNIT00_PRIMARY;
    public static final int COLOR_UNIT00_SECONDARY = LclPalette.COLOR_UNIT00_SECONDARY;
    public static final int COLOR_UNIT00_DOCK = LclPalette.COLOR_UNIT00_DOCK;

    private EvaThemeViews() {}

    public static final class RulerTickView extends View {
        private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public RulerTickView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float dp = getResources().getDisplayMetrics().density;
            tickPaint.setStrokeWidth(1f * dp);
            int count = 48;
            for (int i = 0; i <= count; i++) {
                float x = (w - 2 * dp) * i / count + dp;
                boolean major = (i % 6 == 0);
                tickPaint.setColor(major ? Color.argb(190, 57, 255, 20) : Color.argb(115, 148, 74, 255));
                float th = major ? h * 0.85f : h * 0.45f;
                canvas.drawLine(x, 0, x, th, tickPaint);
            }
        }
    }

    /**
     * MAGI 3.0: 45-degree chamfered tactical rectangle button drawable.
     */
    public static final class ChamferButtonDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float chamferPx;
        private final int baseFill;
        private final int baseStroke;
        private final boolean stateful;
        private boolean pressed = false;

        public ChamferButtonDrawable(int fillColor, int strokeColor, float chamferPx, float strokeWidthPx) {
            this(fillColor, strokeColor, chamferPx, strokeWidthPx, true);
        }

        public ChamferButtonDrawable(int fillColor, int strokeColor, float chamferPx, float strokeWidthPx, boolean stateful) {
            this.baseFill = fillColor;
            this.baseStroke = strokeColor;
            this.chamferPx = chamferPx;
            this.stateful = stateful;
            fillPaint.setStyle(Paint.Style.FILL);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(strokeWidthPx);
        }

        @Override public boolean isStateful() { return stateful; }

        @Override protected boolean onStateChange(int[] state) {
            if (!stateful) return false;
            boolean isPressed = false;
            for (int s : state) {
                if (s == android.R.attr.state_pressed) { isPressed = true; break; }
            }
            if (isPressed != pressed) {
                pressed = isPressed;
                invalidateSelf();
                return true;
            }
            return super.onStateChange(state);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float pad = strokePaint.getStrokeWidth() * 0.85f + 1.0f;
            float l = b.left + pad;
            float t = b.top + pad;
            float r = b.right - pad;
            float bt = b.bottom - pad;
            float c = Math.min(chamferPx, Math.min(b.width(), b.height()) * 0.32f);

            path.reset();
            path.moveTo(l + c, t);
            path.lineTo(r - c, t);
            path.lineTo(r, t + c);
            path.lineTo(r, bt - c);
            path.lineTo(r - c, bt);
            path.lineTo(l + c, bt);
            path.lineTo(l, bt - c);
            path.lineTo(l, t + c);
            path.close();

            if (pressed) {
                int fa = Math.min(255, Color.alpha(baseFill) + 45);
                int fr = Math.min(255, Color.red(baseFill) + Math.round(Color.red(baseStroke) * 0.22f) + 14);
                int fg = Math.min(255, Color.green(baseFill) + Math.round(Color.green(baseStroke) * 0.22f) + 14);
                int fb = Math.min(255, Color.blue(baseFill) + Math.round(Color.blue(baseStroke) * 0.22f) + 14);
                fillPaint.setColor(Color.argb(fa, fr, fg, fb));
                strokePaint.setColor(Color.argb(255,
                        Math.min(255, Color.red(baseStroke) + 32),
                        Math.min(255, Color.green(baseStroke) + 32),
                        Math.min(255, Color.blue(baseStroke) + 32)));
            } else {
                fillPaint.setColor(baseFill);
                strokePaint.setColor(baseStroke);
            }
            canvas.drawPath(path, fillPaint);
            canvas.drawPath(path, strokePaint);
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); strokePaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); strokePaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * MAGI 3.0: Central Octagonal tactical Play/Pause button drawable.
     */
    public static Drawable makeOctagonButtonDrawable(int fillColor, int ringColor, float strokePx) {
        return new Drawable() {
            final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path path = new Path();
            boolean pressed = false;
            {
                fill.setStyle(Paint.Style.FILL);
                ring.setStyle(Paint.Style.STROKE);
                ring.setStrokeWidth(strokePx);
            }
            @Override public boolean isStateful() { return true; }
            @Override protected boolean onStateChange(int[] state) {
                boolean p = false;
                for (int s : state) if (s == android.R.attr.state_pressed) p = true;
                if (p != pressed) { pressed = p; invalidateSelf(); return true; }
                return super.onStateChange(state);
            }
            @Override public void draw(Canvas canvas) {
                Rect b = getBounds();
                float w = b.width(), h = b.height();
                if (w <= 0 || h <= 0) return;
                float pad = strokePx * 0.7f;
                float l = b.left + pad, t = b.top + pad, r = b.right - pad, bt = b.bottom - pad;
                float c = Math.min(r - l, bt - t) * 0.28f;
                path.reset();
                path.moveTo(l + c, t);
                path.lineTo(r - c, t);
                path.lineTo(r, t + c);
                path.lineTo(r, bt - c);
                path.lineTo(r - c, bt);
                path.lineTo(l + c, bt);
                path.lineTo(l, bt - c);
                path.lineTo(l, t + c);
                path.close();
                fill.setColor(pressed ? Color.rgb(65, 34, 118) : fillColor);
                int rCol = pressed ? COLOR_GREEN : ringColor;
                canvas.drawPath(path, fill);
                // Soft outer glow halo (zero BlurMaskFilter overhead, API 22 safe)
                ring.setStrokeWidth(strokePx * 2.8f);
                ring.setColor(Color.argb(pressed ? 95 : 58, Color.red(rCol), Color.green(rCol), Color.blue(rCol)));
                canvas.drawPath(path, ring);
                ring.setStrokeWidth(strokePx);
                ring.setColor(rCol);
                canvas.drawPath(path, ring);
            }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    public static final class HexButtonDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float chamferPx;
        private final int baseFill;
        private final int baseStroke;
        private boolean pressed = false;

        public HexButtonDrawable(int fillColor, int strokeColor, float chamferPx, float strokeWidthPx) {
            this.baseFill = fillColor;
            this.baseStroke = strokeColor;
            this.chamferPx = chamferPx;
            fillPaint.setStyle(Paint.Style.FILL);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(strokeWidthPx);
        }

        @Override public boolean isStateful() { return true; }

        @Override protected boolean onStateChange(int[] state) {
            boolean isPressed = false;
            for (int s : state) {
                if (s == android.R.attr.state_pressed) { isPressed = true; break; }
            }
            if (isPressed != pressed) {
                pressed = isPressed;
                invalidateSelf();
                return true;
            }
            return super.onStateChange(state);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;

            float pad = strokePaint.getStrokeWidth() * 0.85f + 1.0f;
            float l = b.left + pad;
            float t = b.top + pad;
            float r = b.right - pad;
            float bt = b.bottom - pad;
            float c = Math.min(chamferPx, Math.min(b.width(), b.height()) * 0.42f);

            path.reset();
            path.moveTo(l + c, t);
            path.lineTo(r - c, t);
            path.lineTo(r, (t + bt) * 0.5f);
            path.lineTo(r - c, bt);
            path.lineTo(l + c, bt);
            path.lineTo(l, (t + bt) * 0.5f);
            path.close();

            fillPaint.setColor(pressed ? Color.argb(235, 58, 30, 104) : baseFill);
            strokePaint.setColor(pressed ? COLOR_GREEN : baseStroke);

            canvas.drawPath(path, fillPaint);
            canvas.drawPath(path, strokePaint);
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); strokePaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter colorFilter) { fillPaint.setColorFilter(colorFilter); strokePaint.setColorFilter(colorFilter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    public static Drawable makeCircularGlowButton(int fillColor, int ringColor, float strokePx) {
        return new Drawable() {
            final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            boolean pressed = false;
            {
                fill.setStyle(Paint.Style.FILL);
                ring.setStyle(Paint.Style.STROKE);
                ring.setStrokeWidth(strokePx);
            }
            @Override public boolean isStateful() { return true; }
            @Override protected boolean onStateChange(int[] state) {
                boolean p = false;
                for (int s : state) if (s == android.R.attr.state_pressed) p = true;
                if (p != pressed) { pressed = p; invalidateSelf(); return true; }
                return super.onStateChange(state);
            }
            @Override public void draw(Canvas canvas) {
                Rect b = getBounds();
                float cx = b.exactCenterX();
                float cy = b.exactCenterY();
                float r = Math.min(b.width(), b.height()) * 0.5f - strokePx;
                if (r <= 0) return;
                fill.setColor(pressed ? Color.rgb(65, 34, 118) : fillColor);
                ring.setColor(pressed ? COLOR_GREEN : ringColor);
                canvas.drawCircle(cx, cy, r, fill);
                canvas.drawCircle(cx, cy, r, ring);
            }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    /**
     * Lightweight lyric TextView with optional EVA terminal decode reveal
     * (left-to-right clipRect scanline + brief leading cursor flash).
     * Zero extra bitmap allocations; safe for 768 MiB RAM / Mali-450 MP4.
     */
    public static final class EvaLyricTextView extends TextView {
        private final Paint scanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private ValueAnimator revealAnimator;
        private ValueAnimator sweepAnimator;
        private long lastSweepDrawMs = 0L;
        private float revealProgress = 1f;
        private boolean revealing = false;
        private int accentColor = COLOR_AMBER;
        private boolean sweepEnabled = false;
        private float sweepProgress = 0f;
        private int sweepColor = COLOR_GREEN;
        private LyricLine wordLine = null;
        private long wordAnchorPosMs = 0L;
        private long wordAnchorUptimeMs = 0L;

        public EvaLyricTextView(Context context) {
            super(context);
            dp = context.getResources().getDisplayMetrics().density;
            scanPaint.setStyle(Paint.Style.FILL);
        }

        public void startDecodeReveal(int accentColor) {
            this.accentColor = accentColor;
            if (revealAnimator != null) revealAnimator.cancel();
            revealProgress = 0.04f;
            revealing = true;
            revealAnimator = ValueAnimator.ofFloat(0.04f, 1f);
            revealAnimator.setDuration(180);
            revealAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
            revealAnimator.addUpdateListener(anim -> {
                float v = (Float) anim.getAnimatedValue();
                revealProgress = v;
                if (v >= 0.995f) {
                    revealing = false;
                    revealProgress = 1f;
                }
                invalidate();
            });
            revealAnimator.start();
        }

        public void cancelDecodeReveal() {
            if (revealAnimator != null) {
                revealAnimator.cancel();
                revealAnimator = null;
            }
            if (revealing || revealProgress < 1f) {
                revealing = false;
                revealProgress = 1f;
                invalidate();
            }
        }

        public void startSweep(float startFrac, long remainingMs, int color, boolean animate) {
            if (sweepAnimator != null) {
                sweepAnimator.cancel();
                sweepAnimator = null;
            }
            this.wordLine = null;
            float clamped = Math.max(0f, Math.min(1f, startFrac));
            this.sweepEnabled = true;
            this.sweepColor = color;
            this.sweepProgress = clamped;
            final long minIntervalMs = Build.VERSION.SDK_INT <= 22 ? 28L : 15L;
            if (animate && remainingMs > 80L && clamped < 0.995f) {
                sweepAnimator = ValueAnimator.ofFloat(clamped, 1f);
                sweepAnimator.setDuration(remainingMs);
                sweepAnimator.setInterpolator(new LinearInterpolator());
                sweepAnimator.addUpdateListener(anim -> {
                    long now = android.os.SystemClock.uptimeMillis();
                    float val = (Float) anim.getAnimatedValue();
                    sweepProgress = val;
                    if (val < 0.999f && now - lastSweepDrawMs < minIntervalMs) return;
                    lastSweepDrawMs = now;
                    invalidate();
                });
                sweepAnimator.start();
            } else {
                invalidate();
            }
        }

        /** Drives smooth 60 FPS word-by-word karaoke sweep synced directly to LyricLine timestamps. */
        public void startWordSweep(LyricLine line, long lyricPosMs, long remainingMs, int color, boolean animate) {
            if (line == null || !line.hasWordTimings()) {
                startSweep(0f, remainingMs, color, animate);
                return;
            }
            if (sweepAnimator != null) {
                sweepAnimator.cancel();
                sweepAnimator = null;
            }
            this.wordLine = line;
            this.wordAnchorPosMs = lyricPosMs;
            this.wordAnchorUptimeMs = android.os.SystemClock.uptimeMillis();
            this.sweepEnabled = true;
            this.sweepColor = color;
            this.sweepProgress = line.wordFractionAt(lyricPosMs);
            final long minIntervalMs = Build.VERSION.SDK_INT <= 22 ? 28L : 15L;
            long dur = Math.max(120L, remainingMs + 450L);
            if (animate && sweepProgress < 0.999f) {
                sweepAnimator = ValueAnimator.ofFloat(0f, 1f);
                sweepAnimator.setDuration(dur);
                sweepAnimator.setInterpolator(new LinearInterpolator());
                sweepAnimator.addUpdateListener(anim -> {
                    LyricLine wl = wordLine;
                    if (wl == null) return;
                    long now = android.os.SystemClock.uptimeMillis();
                    long livePos = wordAnchorPosMs + Math.max(0L, now - wordAnchorUptimeMs);
                    float val = wl.wordFractionAt(livePos);
                    if (Math.abs(val - sweepProgress) < 0.0012f && val < 0.999f) return;
                    sweepProgress = val;
                    if (val < 0.999f && now - lastSweepDrawMs < minIntervalMs) return;
                    lastSweepDrawMs = now;
                    invalidate();
                });
                sweepAnimator.start();
            } else {
                invalidate();
            }
        }

        /** Re-anchors live word sweep clock on periodic playback ticks without teleporting frames. */
        public void resyncWordSweep(LyricLine line, long lyricPosMs, long remainingMs, int color, boolean playing, boolean animate) {
            if (!playing || !animate || line == null || !line.hasWordTimings()) {
                setSweepProgress(line != null ? line.wordFractionAt(lyricPosMs) : 0f);
                return;
            }
            if (wordLine != line || sweepAnimator == null || !sweepAnimator.isRunning()) {
                startWordSweep(line, lyricPosMs, remainingMs, color, true);
                return;
            }
            long now = android.os.SystemClock.uptimeMillis();
            long predicted = wordAnchorPosMs + Math.max(0L, now - wordAnchorUptimeMs);
            long drift = lyricPosMs - predicted;
            // Smoothly re-anchor without restarting animator unless drift is noticeable (>80ms)
            if (Math.abs(drift) > 80L) {
                wordAnchorPosMs = lyricPosMs;
                wordAnchorUptimeMs = now;
                if (Math.abs(drift) > 300L) {
                    float val = line.wordFractionAt(lyricPosMs);
                    if (Math.abs(val - sweepProgress) > 0.002f) {
                        sweepProgress = val;
                        invalidate();
                    }
                }
            }
        }

        public boolean isSweepAnimating() {
            return sweepAnimator != null && sweepAnimator.isRunning();
        }

        public void setSweepProgress(float frac) {
            float clamped = Math.max(0f, Math.min(1f, frac));
            if (sweepAnimator != null) {
                sweepAnimator.cancel();
                sweepAnimator = null;
            }
            this.wordLine = null;
            if (sweepEnabled && Math.abs(sweepProgress - clamped) > 0.002f) {
                sweepProgress = clamped;
                invalidate();
            }
        }

        public void clearSweep() {
            if (sweepAnimator != null) {
                sweepAnimator.cancel();
                sweepAnimator = null;
            }
            this.wordLine = null;
            if (sweepEnabled || sweepProgress > 0f) {
                sweepEnabled = false;
                sweepProgress = 0f;
                invalidate();
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            cancelDecodeReveal();
            if (sweepAnimator != null) {
                sweepAnimator.cancel();
                sweepAnimator = null;
            }
            this.wordLine = null;
            super.onDetachedFromWindow();
        }

        private void drawTextWithSweep(Canvas canvas, int w, int h) {
            if (!sweepEnabled || sweepProgress <= 0.002f) return;

            Layout layout = getLayout();
            float lineLeft = getPaddingLeft();
            float lineRight = w - getPaddingRight();
            if (layout != null && layout.getLineCount() > 0) {
                if (layout.getLineCount() == 1) {
                    lineLeft = getPaddingLeft() + layout.getLineLeft(0);
                    lineRight = getPaddingLeft() + layout.getLineRight(0);
                } else {
                    float minL = Float.MAX_VALUE;
                    float maxR = 0f;
                    for (int li = 0; li < layout.getLineCount(); li++) {
                        minL = Math.min(minL, layout.getLineLeft(li));
                        maxR = Math.max(maxR, layout.getLineRight(li));
                    }
                    lineLeft = getPaddingLeft() + minL;
                    lineRight = getPaddingLeft() + maxR;
                }
            }
            if (lineRight <= lineLeft) return;
            float splitX = lineLeft + (lineRight - lineLeft) * sweepProgress;

            if (layout != null) {
                TextPaint tp = getPaint();
                int savedColor = tp.getColor();
                canvas.save();
                canvas.clipRect(0f, 0f, splitX, h);
                int padTop = getExtendedPaddingTop();
                int vSpace = h - padTop - getExtendedPaddingBottom();
                int lH = layout.getHeight();
                float dy = padTop + Math.max(0f, (vSpace - lH) * 0.5f);
                canvas.translate(getCompoundPaddingLeft(), dy);
                tp.setColor(sweepColor);
                layout.draw(canvas);
                tp.setColor(savedColor);
                canvas.restore();
            }


        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (!revealing || revealProgress >= 0.995f) {
                drawTextWithSweep(canvas, w, h);
                return;
            }
            float cutX = Math.max(2f * dp, w * revealProgress);

            canvas.save();
            canvas.clipRect(0f, 0f, cutX, h);
            drawTextWithSweep(canvas, w, h);
            canvas.restore();

            float fade = 1f - revealProgress;
            int barAlpha = Math.max(0, Math.min(230, (int) (230 * fade)));
            int glowAlpha = Math.max(0, Math.min(54, (int) (54 * fade)));
            if (glowAlpha > 0) {
                scanPaint.setColor(Color.argb(glowAlpha,
                        Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
                canvas.drawRect(Math.max(0f, cutX - 18f * dp), 2f * dp, cutX, h - 2f * dp, scanPaint);
            }
            if (barAlpha > 0) {
                scanPaint.setColor(Color.argb(barAlpha,
                        Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
                canvas.drawRect(Math.max(0f, cutX - 2.6f * dp), 2f * dp, cutX, h - 2f * dp, scanPaint);
            }
        }
    }

    public static final int SEEK_CELL_SYNC = 0;
    public static final int SEEK_SYNC_CELL_GRID = 1;
    public static final int SEEK_HAZARD_STRIPE = 2;
    public static final int SEEK_DUAL_FIBER = 3;

    /** Pure-Canvas EVA SeekBar track drawable (unified Floating Rail, V312 Less is More). */
    public static final class EvaSeekBarDrawable extends Drawable {
        private final boolean emergency;
        private final float dp;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public EvaSeekBarDrawable(int style, boolean emergency, float dp) {
            this.emergency = emergency;
            this.dp = dp;
            fillPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected boolean onLevelChange(int level) {
            invalidateSelf();
            return true;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;

            float frac = Math.max(0f, Math.min(1f, getLevel() / 10000f));
            float splitX = b.left + w * frac;
            float cy = b.top + h * 0.5f;
            int activeCol = emergency ? COLOR_EMERGENCY_RED : COLOR_GREEN;

            float cellH = Math.min(h * 0.64f, 11f * dp);
            float top = cy - cellH * 0.5f;
            float bot = cy + cellH * 0.5f;
            float slant = 4.2f * dp;
            float cellW = 7.5f * dp;
            float gap = 3.2f * dp;
            float step = cellW + gap;
            int count = Math.max(1, (int) ((w - slant) / step));
            int dimCol = Color.rgb(40, 31, 68);
            for (int i = 0; i < count; i++) {
                float x0 = b.left + i * step;
                float cxMid = x0 + cellW * 0.5f + slant * 0.5f;
                fillPaint.setColor(cxMid <= splitX ? activeCol : dimCol);
                path.reset();
                path.moveTo(x0 + slant, top);
                path.lineTo(x0 + slant + cellW, top);
                path.lineTo(x0 + cellW, bot);
                path.lineTo(x0, bot);
                path.close();
                canvas.drawPath(path, fillPaint);
            }
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Matching pure-Canvas playhead thumb (unified Floating Rail, V312 Less is More). */
    public static final class EvaSeekThumbDrawable extends Drawable {
        private final float dp;
        private final int sizeW;
        private final int sizeH;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public EvaSeekThumbDrawable(int style, boolean emergency, float dp) {
            this.dp = dp;
            this.sizeW = Math.round(12f * dp);
            this.sizeH = Math.round(20f * dp);
        }

        @Override public int getIntrinsicWidth() { return sizeW; }
        @Override public int getIntrinsicHeight() { return sizeH; }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float cx = b.exactCenterX();
            // Tall crisp white I-beam blade marker
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawRect(cx - 1.3f * dp, b.top + 1.5f * dp, cx + 1.3f * dp, b.bottom - 1.5f * dp, paint);
            canvas.drawRect(cx - 3.6f * dp, b.top + 1.5f * dp, cx + 3.6f * dp, b.top + 3.2f * dp, paint);
            canvas.drawRect(cx - 3.6f * dp, b.bottom - 3.2f * dp, cx + 3.6f * dp, b.bottom - 1.5f * dp, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Real 18-degree slanted neon-green active-lyric accent bar with soft fade fill. */
    public static final class SlantedLyricBarDrawable extends Drawable {
        private final float dp;
        private final int accentColor;
        private final boolean showLeftBar;
        private final int secondaryBarColor;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path barPath = new Path();
        private final Path bgPath = new Path();
        private int cachedW = -1;
        private int cachedH = -1;
        private int cachedAccent = 0;
        private int cachedSecondary = 0;
        private boolean shaderDirty = true;

        public SlantedLyricBarDrawable(int accentColor, float dp) {
            this(accentColor, dp, true, 0);
        }

        public SlantedLyricBarDrawable(int accentColor, float dp, boolean showLeftBar) {
            this(accentColor, dp, showLeftBar, 0);
        }

        public SlantedLyricBarDrawable(int accentColor, float dp, boolean showLeftBar, int secondaryBarColor) {
            this.accentColor = accentColor;
            this.dp = dp;
            this.showLeftBar = showLeftBar;
            this.secondaryBarColor = secondaryBarColor;
            barPaint.setStyle(Paint.Style.FILL);
            barPaint.setColor(accentColor);
            fillPaint.setStyle(Paint.Style.FILL);
        }

        private final RectF pillRect = new RectF();

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;

            // V258 Scheme A: symmetric soft glow rounded pill unified for landscape & portrait
            if (shaderDirty || cachedW != b.width() || cachedH != b.height()
                    || cachedAccent != accentColor || cachedSecondary != secondaryBarColor) {
                cachedW = b.width();
                cachedH = b.height();
                cachedAccent = accentColor;
                cachedSecondary = secondaryBarColor;
                shaderDirty = false;
                int r = Color.red(accentColor), g = Color.green(accentColor), bl = Color.blue(accentColor);
                fillPaint.setShader(null);
                fillPaint.setStyle(Paint.Style.FILL);
                fillPaint.setColor(Color.argb(26, 255, 255, 255));
                barPaint.setShader(null);
                barPaint.setStyle(Paint.Style.STROKE);
                barPaint.setStrokeWidth(1.0f * dp);
                barPaint.setColor(Color.argb(46, r, g, bl));
            }

            float radius = Math.min(8f * dp, h * 0.28f);
            float inset = 0.5f * dp;
            pillRect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
            canvas.drawRoundRect(pillRect, radius, radius, fillPaint);
            canvas.drawRoundRect(pillRect, radius, radius, barPaint);
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); barPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); barPaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Lightweight near-frameless smoked-glass dock button for EVA-01 Floating Cockpit. */
    public static final class FloatingDockGhostButtonDrawable extends Drawable {
        private final int fillColor;
        private final int accentColor;
        private final float chamfer;
        private final float strokePx;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private boolean pressed = false;

        public FloatingDockGhostButtonDrawable(int fillColor, int accentColor, float chamfer, float strokePx) {
            this.fillColor = fillColor;
            this.accentColor = accentColor;
            this.chamfer = chamfer;
            this.strokePx = Math.max(1f, strokePx);
            fill.setStyle(Paint.Style.FILL);
            line.setStyle(Paint.Style.STROKE);
        }

        @Override public boolean isStateful() { return true; }
        @Override protected boolean onStateChange(int[] state) {
            boolean p = false;
            for (int s : state) if (s == android.R.attr.state_pressed) p = true;
            if (p != pressed) { pressed = p; invalidateSelf(); return true; }
            return super.onStateChange(state);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            float l = b.left + 1f, t = b.top + 1f, r = b.right - 1f, bt = b.bottom - 1f;
            float c = Math.min(chamfer, Math.min(w, h) * 0.22f);
            path.reset();
            path.moveTo(l + c, t);
            path.lineTo(r - c * 0.4f, t);
            path.lineTo(r, t + c * 0.4f);
            path.lineTo(r - c, bt);
            path.lineTo(l + c * 0.4f, bt);
            path.lineTo(l, bt - c * 0.4f);
            path.close();

            int baseAlpha = pressed ? 170 : 62;
            fill.setColor(pressed
                    ? Color.argb(baseAlpha, Color.red(accentColor) / 3, Color.green(accentColor) / 3, Color.blue(accentColor) / 3)
                    : Color.argb(baseAlpha, Color.red(fillColor), Color.green(fillColor), Color.blue(fillColor)));
            canvas.drawPath(path, fill);

            line.setStrokeWidth(strokePx * 0.72f);
            line.setColor(Color.argb(pressed ? 210 : 74, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
            canvas.drawPath(path, line);

            // Subtle crisp bottom accent tick
            line.setStrokeWidth(strokePx * 1.15f);
            line.setColor(Color.argb(pressed ? 255 : 155, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
            canvas.drawLine(l + c * 0.7f, bt - strokePx * 0.6f, l + (r - l) * (pressed ? 0.92f : 0.34f), bt - strokePx * 0.6f, line);
        }

        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); line.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); line.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Sleek 18-deg slanted neon-green minimal SeekBar rail for EVA-01 Floating Cockpit. */
    public static final class FloatingSlantSeekBarDrawable extends Drawable {
        private final boolean emergency;
        private final float dp;
        private final int startColor;
        private final int endColor;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private float cachedGradLeft = Float.NaN;
        private float cachedGradRight = Float.NaN;
        private int cachedGradStart = 0;
        private int cachedGradEnd = 0;

        public FloatingSlantSeekBarDrawable(boolean emergency, float dp) {
            this(emergency, dp, emergency ? COLOR_EMERGENCY_RED : COLOR_GREEN, emergency ? COLOR_EMERGENCY_RED : COLOR_GREEN, Color.argb(120, 48, 44, 72));
        }

        public FloatingSlantSeekBarDrawable(boolean emergency, float dp, int startColor, int endColor, int trackColor) {
            this.emergency = emergency;
            this.dp = dp;
            this.startColor = startColor;
            this.endColor = endColor;
            trackPaint.setStyle(Paint.Style.FILL);
            trackPaint.setColor(trackColor);
            glowPaint.setStyle(Paint.Style.FILL);
            fillPaint.setStyle(Paint.Style.FILL);
        }

        @Override protected boolean onLevelChange(int level) {
            invalidateSelf();
            return true;
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            if (w <= 0) return;
            float cy = b.exactCenterY();
            float rh = 4.2f * dp;
            float top = cy - rh * 0.5f;
            float bot = cy + rh * 0.5f;
            float sl = rh * 0.85f;

            // Unfilled slanted smoked rail
            path.reset();
            path.moveTo(b.left + sl, top);
            path.lineTo(b.right, top);
            path.lineTo(b.right - sl, bot);
            path.lineTo(b.left, bot);
            path.close();
            canvas.drawPath(path, trackPaint);

            float frac = Math.max(0f, Math.min(1f, getLevel() / 10000f));
            if (frac <= 0.001f) return;
            float px = b.left + w * frac;
            int acc = emergency ? COLOR_EMERGENCY_RED : startColor;
            int accEnd = emergency ? COLOR_EMERGENCY_RED : endColor;

            // Soft low-alpha glow band under filled rail
            glowPaint.setColor(Color.argb(72, Color.red(acc), Color.green(acc), Color.blue(acc)));
            path.reset();
            path.moveTo(b.left + sl, top - 2.2f * dp);
            path.lineTo(Math.min(b.right, px + sl), top - 2.2f * dp);
            path.lineTo(px, bot + 2.2f * dp);
            path.lineTo(b.left, bot + 2.2f * dp);
            path.close();
            canvas.drawPath(path, glowPaint);

            // Crisp filled slanted rail (cached dual-tone gradient for UNIT-02 / UNIT-00)
            if (accEnd != acc) {
                float gradR = Math.max(b.left + 1f, px);
                if (Math.abs(cachedGradLeft - b.left) > 0.5f || Math.abs(cachedGradRight - gradR) > 1.5f
                        || cachedGradStart != acc || cachedGradEnd != accEnd) {
                    cachedGradLeft = b.left;
                    cachedGradRight = gradR;
                    cachedGradStart = acc;
                    cachedGradEnd = accEnd;
                    fillPaint.setShader(new LinearGradient(b.left, 0, gradR, 0,
                            acc, accEnd, Shader.TileMode.CLAMP));
                }
            } else {
                fillPaint.setShader(null);
                fillPaint.setColor(acc);
            }
            path.reset();
            path.moveTo(b.left + sl, top);
            path.lineTo(Math.min(b.right, px + sl), top);
            path.lineTo(px, bot);
            path.lineTo(b.left, bot);
            path.close();
            canvas.drawPath(path, fillPaint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter cf) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * Full-screen EVA Condition-RED emergency backdrop for destructive confirmation dialogs.
     * Pure Canvas + ValueAnimator: scrolling red caution ribbons, 4 corner amber 警報 blocks,
     * top 非常事態 hex banner, MAGI 3-unit verification badges, and cascading red honeycomb hex grid.
     */
    /** Crisp 18-deg slanted wedge thumb for FloatingSlantSeekBarDrawable. */
    public static final class FloatingSlantThumbDrawable extends Drawable {
        private final boolean emergency;
        private final float dp;
        private final int accentColor;
        private final boolean diamond;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public FloatingSlantThumbDrawable(boolean emergency, float dp) {
            this(emergency, dp, emergency ? COLOR_EMERGENCY_RED : COLOR_GREEN, false);
        }

        public FloatingSlantThumbDrawable(boolean emergency, float dp, int accentColor, boolean diamond) {
            this.emergency = emergency;
            this.dp = dp;
            this.accentColor = accentColor;
            this.diamond = diamond;
            paint.setStyle(Paint.Style.FILL);
        }

        @Override public int getIntrinsicWidth() { return Math.round(12f * dp); }
        @Override public int getIntrinsicHeight() { return Math.round(16f * dp); }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float cx = b.exactCenterX();
            float cy = b.exactCenterY();
            float hw = 3.2f * dp;
            float hh = 6.5f * dp;
            float sl = 2.6f * dp;
            int acc = emergency ? COLOR_EMERGENCY_RED : accentColor;

            paint.setColor(Color.argb(95, Color.red(acc), Color.green(acc), Color.blue(acc)));
            canvas.drawCircle(cx, cy, 6.5f * dp, paint);

            paint.setColor(diamond ? acc : Color.WHITE);
            path.reset();
            if (diamond) {
                float r = 5.4f * dp;
                path.moveTo(cx, cy - r);
                path.lineTo(cx + r, cy);
                path.lineTo(cx, cy + r);
                path.lineTo(cx - r, cy);
            } else {
                path.moveTo(cx - hw + sl, cy - hh);
                path.lineTo(cx + hw + sl, cy - hh);
                path.lineTo(cx + hw - sl, cy + hh);
                path.lineTo(cx - hw - sl, cy + hh);
            }
            path.close();
            canvas.drawPath(path, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    /**
     * MAGI Design System 2.0: chamfered dark-glass surface for Settings & Playlist drawers.
     * Zero third-party deps; pairs with API 31+ backdrop RenderEffect blur on full phone builds
     * while staying crisp and low-cost on Android 5.1.1 / carLite.
     */
    /** V187/V196 Stage 2: Delegated to theme.RingMaterialDrawableFactory. */
    public static Drawable makeRingMatchedButtonDrawable(int ringStyle, int accent, float dp, boolean isPlayButton) {
        return RingMaterialDrawableFactory.makeButtonDrawable(ringStyle, accent, dp, isPlayButton);
    }

    /** V190/V196 Stage 2: Delegated to theme.RingMaterialDrawableFactory. */
    public static Drawable makeRingMatchedTopPadDrawable(int ringStyle, int accent, float dp) {
        return RingMaterialDrawableFactory.makeTopPadDrawable(ringStyle, accent, dp);
    }

    /** V191/V196 Stage 2: Delegated to theme.RingMaterialDrawableFactory. */
    public static Drawable makeRingMatchedChipDrawable(int ringStyle, boolean active, int fill, int stroke,
                                                       float chamferPx, float strokePx, float dp) {
        return RingMaterialDrawableFactory.makeChipDrawable(ringStyle, active, fill, stroke, chamferPx, strokePx, dp);
    }

    /** V190/V196 Stage 2: Delegated to theme.RingMaterialDrawableFactory. */
    public static Drawable makeRingMatchedDrawerDrawable(int ringStyle, int panelFill, int panelStroke, int accent,
                                                         float chamferPx, float strokePx, float dp,
                                                         boolean glassBoost, boolean bottomSheet) {
        return RingMaterialDrawableFactory.makeDrawerDrawable(ringStyle, panelFill, panelStroke, accent,
                chamferPx, strokePx, dp, glassBoost, bottomSheet);
    }

    public static class GlassPanelDrawable extends Drawable {
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int baseFill;
        private final int strokeColor;
        private final int accentColor;
        private final float chamferPx;
        private final float strokePx;
        private final boolean glassBoost;
        private int lastH = -1;

        public GlassPanelDrawable(int baseFill, int strokeColor, int accentColor,
                                  float chamferPx, float strokePx, boolean glassBoost) {
            this.baseFill = baseFill;
            this.strokeColor = strokeColor;
            this.accentColor = accentColor;
            this.chamferPx = Math.max(0f, chamferPx);
            this.strokePx = Math.max(1f, strokePx);
            this.glassBoost = glassBoost;
            fillPaint.setStyle(Paint.Style.FILL);
            edgePaint.setStyle(Paint.Style.STROKE);
            edgePaint.setColor(strokeColor);
            edgePaint.setStrokeWidth(this.strokePx);
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeWidth(Math.max(1f, this.strokePx * 0.9f));
        }

        private void rebuildPath(Rect b) {
            float half = strokePx * 0.5f;
            float l = b.left + half;
            float t = b.top + half;
            float r = b.right - half;
            float bt = b.bottom - half;
            float c = Math.min(chamferPx, Math.min((r - l) * 0.16f, (bt - t) * 0.16f));
            path.reset();
            path.moveTo(l + c, t);
            path.lineTo(r - c, t);
            path.lineTo(r, t + c);
            path.lineTo(r, bt - c);
            path.lineTo(r - c, bt);
            path.lineTo(l + c, bt);
            path.lineTo(l, bt - c);
            path.lineTo(l, t + c);
            path.close();
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            rebuildPath(b);
            if (lastH != b.height()) {
                lastH = b.height();
                int r = Color.red(baseFill);
                int gr = Color.green(baseFill);
                int bl = Color.blue(baseFill);
                int aTop = glassBoost ? Math.min(220, Color.alpha(baseFill) + 8) : Color.alpha(baseFill);
                int aMid = glassBoost ? Math.max(168, Color.alpha(baseFill) - 24) : Color.alpha(baseFill);
                int aBot = glassBoost ? Math.min(238, Color.alpha(baseFill) + 18) : Math.min(244, Color.alpha(baseFill) + 10);
                int topCol = Color.argb(aTop,
                        Math.min(255, r + (glassBoost ? 22 : 10)),
                        Math.min(255, gr + (glassBoost ? 20 : 10)),
                        Math.min(255, bl + (glassBoost ? 30 : 14)));
                int midCol = Color.argb(aMid, r, gr, bl);
                int botCol = Color.argb(aBot, Math.max(0, r - 4), Math.max(0, gr - 4), Math.max(0, bl - 4));
                fillPaint.setShader(new LinearGradient(
                        b.left, b.top, b.left, b.bottom,
                        new int[]{topCol, midCol, botCol},
                        new float[]{0f, 0.42f, 1f},
                        Shader.TileMode.CLAMP));
            }
            canvas.drawPath(path, fillPaint);
            // Subtle top specular hairline matching frosted glass edge
            float c = Math.min(chamferPx, b.width() * 0.16f);
            int topAlpha = glassBoost ? 148 : 88;
            glowPaint.setColor(Color.argb(topAlpha,
                    Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
            canvas.drawLine(b.left + c + strokePx, b.top + strokePx * 1.4f,
                    b.right - c - strokePx, b.top + strokePx * 1.4f, glowPaint);
            if (glassBoost) {
                glowPaint.setColor(Color.argb(38, 255, 255, 255));
                canvas.drawLine(b.left + c + strokePx * 2f, b.top + strokePx * 2.6f,
                        b.right - c - strokePx * 2f, b.top + strokePx * 2.6f, glowPaint);
            }
            canvas.drawPath(path, edgePaint);
        }

        @Override public void setAlpha(int alpha) {
            fillPaint.setAlpha(alpha);
            edgePaint.setAlpha(alpha);
            glowPaint.setAlpha(alpha);
        }

        @Override public void setColorFilter(ColorFilter cf) {
            fillPaint.setColorFilter(cf);
            edgePaint.setColorFilter(cf);
            glowPaint.setColorFilter(cf);
        }

        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
    /**
     * MAGI Design System 2.0: industrial pill toggle switch drawable (zero third-party deps).
     * Active state uses emerald-green energy fill with crisp right-aligned thumb;
     * inactive state uses muted obsidian track with left-aligned slate thumb.
     */
    public static class MagiToggleSwitchDrawable extends Drawable {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final boolean checked;
        private final float strokePx;

        public MagiToggleSwitchDrawable(boolean checked, float strokePx) {
            this.checked = checked;
            this.strokePx = Math.max(1f, strokePx);
            trackPaint.setStyle(Paint.Style.FILL);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(this.strokePx);
            thumbPaint.setStyle(Paint.Style.FILL);
            glowPaint.setStyle(Paint.Style.FILL);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float pad = strokePx * 0.6f;
            rect.set(b.left + pad, b.top + pad, b.right - pad, b.bottom - pad);
            float rad = rect.height() * 0.5f;

            trackPaint.setColor(checked ? Color.argb(185, 22, 128, 76) : Color.argb(165, 28, 30, 44));
            borderPaint.setColor(checked ? Color.argb(225, 76, 232, 134) : Color.argb(120, 126, 132, 162));
            canvas.drawRoundRect(rect, rad, rad, trackPaint);
            canvas.drawRoundRect(rect, rad, rad, borderPaint);

            float thumbInset = Math.max(2f, rect.height() * 0.14f);
            float thumbR = (rect.height() - thumbInset * 2f) * 0.5f;
            float cy = rect.centerY();
            float cx = checked ? (rect.right - thumbInset - thumbR) : (rect.left + thumbInset + thumbR);

            if (checked) {
                glowPaint.setColor(Color.argb(72, 92, 255, 160));
                canvas.drawCircle(cx, cy, thumbR * 1.45f, glowPaint);
                thumbPaint.setColor(Color.rgb(220, 255, 234));
            } else {
                thumbPaint.setColor(Color.rgb(168, 174, 198));
            }
            canvas.drawCircle(cx, cy, thumbR, thumbPaint);
        }

        @Override public void setAlpha(int alpha) {
            trackPaint.setAlpha(alpha);
            borderPaint.setAlpha(alpha);
            thumbPaint.setAlpha(alpha);
            glowPaint.setAlpha(alpha);
        }

        @Override public void setColorFilter(ColorFilter cf) {
            trackPaint.setColorFilter(cf);
            borderPaint.setColorFilter(cf);
            thumbPaint.setColorFilter(cf);
            glowPaint.setColorFilter(cf);
        }

        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}


