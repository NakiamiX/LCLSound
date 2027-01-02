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


public final class LclSyncTurntableView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint coverPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloAmbientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloSweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hexRimFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hexRimStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path hexRimPath = new Path();
    private final Paint bezelSpecPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bezelGroovePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private SweepGradient bezelSpecShader;
    private RadialGradient bezelGrooveShader;
    private float bezelCachedCx = -1f, bezelCachedCy = -1f, bezelCachedR = -1f;
    private int bezelCachedThemeKey = -1;
    private final Path bezelTickMinorPath = new Path();
    private final Path bezelTickMajorPath = new Path();
    private final Path bezelTickCardPath = new Path();
    private final Path unitTickMinorPath = new Path();
    private final Path unitTickMajorPath = new Path();
    private float unitTickCachedCx = -1f, unitTickCachedCy = -1f, unitTickCachedR = -1f;
    private int unitTickCachedKey = -1;
    private int ringStyle = 0;
    private final Paint altRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint altRingGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shader altRingShader;
    private Shader altRingBodyShader;
    private float altRingCachedCx = -1f, altRingCachedCy = -1f, altRingCachedR = -1f;
    private int altRingCachedKey = -1;
    private float lastHexCx = -1f, lastHexCy = -1f, lastHexR = -1f;
    private final Matrix matrix = new Matrix();
    private final RectF arcRect = new RectF();
    private float cachedHaloCx = -1f, cachedHaloCy = -1f, cachedHaloR = -1f;
    private int cachedHaloTheme = -1;
    private boolean cachedHaloEmg = false;

    private Bitmap bitmap;
    private float discRotation = 0f;

    // V324 Directional disc swipe transition (0=particle dissolve, 1=smooth roll), zero-GC per frame
    private static final int SWIPE_PARTICLE_COUNT = 64;
    private static final int SWIPE_SNAP_SIZE = 256;
    private boolean swipeActive = false;
    private int swipeStyle = 0;
    private float swipeDirX = 1f;
    private float swipeDirY = 0f;
    private float swipeProgress = 0f;
    private float swipeStartRotation = 0f;
    private android.animation.ValueAnimator swipeAnimator;
    private Bitmap outgoingSnap;
    private android.graphics.Canvas outgoingSnapCanvas;
    private android.graphics.BitmapShader outgoingSnapShader;
    private final Paint outgoingSnapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint incomingCoverPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint swipeParticlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint swipeParticleGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Matrix swipeMatrix = new android.graphics.Matrix();
    private final java.util.Random swipeRng = new java.util.Random(324L);
    private final float[] spNx = new float[SWIPE_PARTICLE_COUNT];
    private final float[] spNy = new float[SWIPE_PARTICLE_COUNT];
    private final float[] spVx = new float[SWIPE_PARTICLE_COUNT];
    private final float[] spVy = new float[SWIPE_PARTICLE_COUNT];
    private final float[] spSize = new float[SWIPE_PARTICLE_COUNT];
    private final float[] spDelay = new float[SWIPE_PARTICLE_COUNT];
    private final int[] spColor = new int[SWIPE_PARTICLE_COUNT];
    private float lastRawRotation = 0f;
    private float outerArcAngle = 0f;
    private float tickAngle = 0f;
    private float innerArcAngle = 0f;
    private float haloSweepAngle = 0f;
    private float bezelSpecAngle = 0f;
    private long lastDiscDrawMs = 0L;
    private long minFrameIntervalMs = 15L;
    private int lastDiscLeft = 0, lastDiscTop = 0, lastDiscRight = 0, lastDiscBottom = 0;
    private static final float[] COS_4 = new float[90];
    private static final float[] SIN_4 = new float[90];
    private static final float[] COS_6 = new float[60];
    private static final float[] SIN_6 = new float[60];
    static {
        for (int i = 0; i < 90; i++) {
            double r = Math.toRadians(i * 4);
            COS_4[i] = (float) Math.cos(r);
            SIN_4[i] = (float) Math.sin(r);
        }
        for (int i = 0; i < 60; i++) {
            double r = Math.toRadians(i * 6);
            COS_6[i] = (float) Math.cos(r);
            SIN_6[i] = (float) Math.sin(r);
        }
    }
    private String syncText = "[ SYNC 98.4% ]";
    private int themeMode = EvaThemeViews.THEME_UNIT_00;
    private boolean emergencyMode = false;
    private int safeTop = 0;
    private int safeBottom = 0;
    private int safeLeft = 0;
    private int safeRight = 0;
    private float pulseProgress = 0f;
    private ValueAnimator pulseAnimator;
    private final Path hexPulsePath = new Path();
    public static final int AT_IDLE = 0;
    public static final int AT_RIPPLE = 1;
    public static final int AT_ARMED = 2;
    public static final int AT_CHARGING = 3;
    public static final int AT_CONTRACTING = 4;
    public static final int AT_DEPLOYING = 5;
    public static final int AT_HANDOFF = 6;
    public static final int AT_AUTO_DEPLOY = 7;

    public interface AtFieldInteractionListener {
        void onAtFieldHandoff();
        void onAtFieldDeployPerf(int frames, long totalMs, long avgFrameMs, long maxFrameMs);
        void onAtFieldAutoDeployPerf(int frames, long totalMs, long maxDtMs, boolean carLite);
        void onAtFieldChargeComplete();
    }

    private static final long AT_DEPLOY_DEBOUNCE_MS = 220L;
    private static final long AT_RIPPLE_MS = 320L;
    private static final long AT_ARMED_TIMEOUT_MS = 6000L;
    private static final long AT_CHARGE_MS = 550L;
    private static final long AT_CONTRACT_MS = 220L;
    private static final long AT_FULL_DEPLOY_MS = 1180L;
    private static final int[] AT_COLORS_NORMAL = {
            Color.rgb(255, 136, 0),
            Color.rgb(255, 198, 52),
            Color.rgb(255, 152, 24),
            Color.rgb(255, 240, 184)
    };
    private static final int[] AT_COLORS_EMERGENCY = {
            Color.rgb(255, 42, 42),
            Color.rgb(255, 119, 51),
            Color.rgb(255, 178, 86),
            Color.rgb(255, 232, 184)
    };
    private static final float[] AT_OCT_COS = new float[8];
    private static final float[] AT_OCT_SIN = new float[8];
    private static final Path AT_UNIT_OCT_PATH = new Path();
    static {
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(45.0 * i);
            float c = (float) Math.cos(a);
            float s = (float) Math.sin(a);
            AT_OCT_COS[i] = c;
            AT_OCT_SIN[i] = s;
            if (i == 0) AT_UNIT_OCT_PATH.moveTo(c, s);
            else AT_UNIT_OCT_PATH.lineTo(c, s);
        }
        AT_UNIT_OCT_PATH.close();
    }
    private float atFieldProgress = 0f;
    private int atFieldStyle = PlaybackPrefs.AT_FIELD_STYLE_CLASSIC;
    private AtFieldRenderer classicAtRenderer;
    private AtFieldRenderer breachAtRenderer;
    private com.lclsound.player.theme.BakedAtFieldCache bakedAtFieldCache;
    private int atState = AT_IDLE;
    private int atGeneration = 0;
    private float atChargeProgress = 0f;
    private float atContractStart = 0f;
    private long atChargeStartElapsedMs = 0L;
    private long atDeployStartElapsedMs = 0L;
    private long atDeployLastDrawElapsedMs = 0L;
    private long atDeployMaxFrameMs = 0L;
    private int atDeployFrameCount = 0;
    private boolean atHapticFired = false;
    private boolean atHandoffDispatched = false;
    private ValueAnimator atFieldAnimator;
    private AtFieldInteractionListener atListener;
    private long lastAtDeployElapsedMs = 0L;
    private long lastAtFrameElapsedMs = 0L;
    private final Paint atFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint atStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // V137: one cached sparse membrane mesh; rebuilt only when the View size changes.
    private final Path atMembranePath = new Path();
    private final Path atBarrierClipPath = new Path();
    private static final long AT_AUTO_MAX_DT_MS = 40L;
    private final DecelerateInterpolator atAutoInterpolator = new DecelerateInterpolator(2.2f);
    private int atAutoGen = 0;
    private long atAutoElapsedMs = 0L;
    private long atAutoDurationMs = 460L;
    private long atAutoLastTickMs = 0L;
    private long atAutoWallStartMs = 0L;
    private long atAutoMaxDtMs = 0L;
    private int atAutoFrames = 0;
    private final Runnable atAutoDeployTickRunnable = new Runnable() {
        @Override
        public void run() {
            if (atState != AT_AUTO_DEPLOY || atAutoGen != atGeneration) return;
            if (!isShown() || getWindowVisibility() != View.VISIBLE) {
                resetAtField();
                return;
            }
            long now = android.os.SystemClock.elapsedRealtime();
            long rawDt = (atAutoLastTickMs == 0L) ? 16L : Math.max(1L, now - atAutoLastTickMs);
            atAutoLastTickMs = now;
            if (rawDt > atAutoMaxDtMs) atAutoMaxDtMs = rawDt;
            long clampedDt = Math.min(rawDt, AT_AUTO_MAX_DT_MS);
            atAutoElapsedMs += clampedDt;
            atAutoFrames++;
            float t = Math.min(1f, atAutoElapsedMs / (float) Math.max(1L, atAutoDurationMs));
            if (t >= 0.995f) {
                long totalWallMs = Math.max(1L, now - atAutoWallStartMs);
                if (atListener != null) {
                    atListener.onAtFieldAutoDeployPerf(atAutoFrames, totalWallMs, atAutoMaxDtMs, minFrameIntervalMs >= 30L);
                }
                atState = AT_IDLE;
                atFieldProgress = 0f;
                invalidate();
                return;
            }
            atFieldProgress = atAutoInterpolator.getInterpolation(t);
            invalidate();
            postOnAnimation(this);
        }
    };
    private final Runnable atArmedTimeoutRunnable = () -> {
        if (atState == AT_ARMED) {
            resetAtField();
        }
    };
    private final Runnable atChargeTickRunnable = new Runnable() {
        @Override
        public void run() {
            if (atState != AT_CHARGING) return;
            if (!isShown() || getWindowVisibility() != View.VISIBLE) {
                resetAtField();
                return;
            }
            long elapsed = android.os.SystemClock.elapsedRealtime() - atChargeStartElapsedMs;
            float p = Math.max(0f, Math.min(1f, elapsed / (float) AT_CHARGE_MS));
            atChargeProgress = p;
            if (p >= 1f) {
                finishAtChargeIfElapsed();
                return;
            }
            invalidate();
            postDelayed(this, minFrameIntervalMs);
        }
    };

    public LclSyncTurntableView(Context context) {
        super(context);
        ringPaint.setStyle(Paint.Style.STROKE);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildAtMembranePath(w, h, getResources().getDisplayMetrics().density);
    }

    /** Build a sparse, pointy-hex membrane once per size/density change (never per frame). */
    private void rebuildAtMembranePath(int width, int height, float density) {
        atMembranePath.reset();
        if (width <= 0 || height <= 0) return;
        float radius = 54f * density;
        float xStep = radius * 1.5f;
        float yStep = radius * 1.7320508f;
        int row = 0;
        for (float cy = -radius; cy <= height + radius; cy += yStep, row++) {
            float offsetX = (row & 1) == 0 ? 0f : xStep * 0.5f;
            for (float cx = -radius + offsetX; cx <= width + radius; cx += xStep) {
                for (int i = 0; i < 6; i++) {
                    int idx = (i * 10 + 5) % 60;
                    float x = cx + COS_6[idx] * radius;
                    float y = cy + SIN_6[idx] * radius;
                    if (i == 0) atMembranePath.moveTo(x, y);
                    else atMembranePath.lineTo(x, y);
                }
                atMembranePath.close();
            }
        }
    }

    /** Draw V137.1 ABSOLUTE BARRIER: a center-out membrane, traveling shell nodes, a held field, then a clean handoff. */
    private void drawAtAbsoluteBarrier(Canvas canvas, float w, float h, float cx, float cy,
                                       float coverR, float maxExpand, float progress,
                                       float dp, int rc0, int gc0, int bc0,
                                       int rc1, int gc1, int bc1) {
        float p = Math.max(0f, Math.min(1f, progress));
        // The barrier reaches the full screen before the dedicated stabilization window.
        final float expandStart = 0.10f;
        final float expandEnd = 0.72f;
        float expand = Math.max(0f, Math.min(1f, (p - expandStart) / (expandEnd - expandStart)));
        float eased = expand * expand * (3f - 2f * expand);
        float radius = coverR * 0.34f + (maxExpand - coverR * 0.34f) * eased;
        float fade = p > 0.94f ? Math.max(0f, 1f - (p - 0.94f) / 0.06f) : 1f;
        float membraneIn = Math.max(0f, Math.min(1f, (p - 0.20f) / 0.52f));
        float stable = p >= 0.74f && p <= 0.94f ? 1f : 0f;

        // CORE IGNITION: compact white-gold pulse at the record center.
        if (p < 0.20f) {
            float flash = 1f - p / 0.20f;
            atFillPaint.setStyle(Paint.Style.FILL);
            atFillPaint.setColor(Color.argb(Math.round(flash * 82f), 255, 248, 226));
            canvas.drawCircle(cx, cy, coverR * (0.12f + flash * 0.22f), atFillPaint);
        }

        // HEX MEMBRANE: reveal the cached mesh only inside the growing octagonal boundary.
        // The clip Path object is reused; only its eight points are updated per frame (no allocation).
        if (p > 0.20f) {
            atBarrierClipPath.reset();
            for (int i = 0; i < 8; i++) {
                float ox = AT_OCT_COS[i];
                float oy = AT_OCT_SIN[i];
                // Match the 22.5-degree shell rotation without per-frame trigonometry.
                float px = cx + (ox * 0.9238795f - oy * 0.38268343f) * radius;
                float py = cy + (ox * 0.38268343f + oy * 0.9238795f) * radius;
                if (i == 0) atBarrierClipPath.moveTo(px, py);
                else atBarrierClipPath.lineTo(px, py);
            }
            atBarrierClipPath.close();
            int veilAlpha = Math.round((5f + membraneIn * 13f + stable * 3f) * fade);
            atFillPaint.setStyle(Paint.Style.FILL);
            atFillPaint.setColor(Color.argb(Math.max(0, Math.min(24, veilAlpha)), rc0, gc0, bc0));
            int meshAlpha = Math.max(0, Math.min(88, Math.round((12f + membraneIn * 50f + stable * 8f) * fade)));
            atStrokePaint.setStyle(Paint.Style.STROKE);
            atStrokePaint.setStrokeWidth(0.70f * dp);
            atStrokePaint.setColor(Color.argb(meshAlpha, rc1, gc1, bc1));
            canvas.save();
            canvas.clipPath(atBarrierClipPath);
            canvas.drawRect(0f, 0f, w, h, atFillPaint);
            canvas.drawPath(atMembranePath, atStrokePaint);
            canvas.restore();
        }

        // BARRIER SHELL: the double contour tracks the same expanding membrane boundary.
        if (p > expandStart) {
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(22.5f);
            canvas.scale(radius, radius);
            atStrokePaint.setStyle(Paint.Style.STROKE);
            atStrokePaint.setStrokeWidth((2.8f * dp) / radius);
            atStrokePaint.setColor(Color.argb(Math.round(242f * fade), rc0, gc0, bc0));
            canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
            float innerScale = Math.max(0.70f, (radius - 7.0f * dp) / radius);
            canvas.save();
            canvas.scale(innerScale, innerScale);
            atStrokePaint.setStrokeWidth((1.25f * dp) / (radius * innerScale));
            atStrokePaint.setColor(Color.argb(Math.round(188f * fade), rc1, gc1, bc1));
            canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
            canvas.restore();

            // Sequential vertex ignition follows the expanding perimeter.
            float vertexProgress = Math.max(0f, Math.min(8f, ((p - 0.12f) / 0.56f) * 8f));
            int litCount = (int) vertexProgress;
            float active = vertexProgress - litCount;
            atFillPaint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 8; i++) {
                if (i > litCount || (i == litCount && litCount >= 8)) continue;
                int a = Math.round((i < litCount ? 205f : 145f + active * 105f) * fade);
                atFillPaint.setColor(Color.argb(Math.max(0, Math.min(255, a)), 255, 250, 230));
                float dot = (i < litCount ? 1.9f : 3.0f) * dp / radius;
                canvas.drawCircle(AT_OCT_COS[i], AT_OCT_SIN[i], dot, atFillPaint);
            }
            canvas.restore();
        }

        // FIELD STABILIZATION: hold the completed transparent barrier long enough to read it.
        if (stable > 0f) {
            int edgeAlpha = Math.round(78f * fade);
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(22.5f);
            canvas.scale(maxExpand, maxExpand);
            atStrokePaint.setStyle(Paint.Style.STROKE);
            atStrokePaint.setStrokeWidth((0.95f * dp) / maxExpand);
            atStrokePaint.setColor(Color.argb(edgeAlpha, 255, 248, 226));
            canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
            canvas.restore();
        }
    }

    public void setSafeInsets(int top, int bottom, int left, int right) {
        int nt = Math.max(0, top), nb = Math.max(0, bottom);
        int nl = Math.max(0, left), nr = Math.max(0, right);
        if (nt != safeTop || nb != safeBottom || nl != safeLeft || nr != safeRight) {
            safeTop = nt;
            safeBottom = nb;
            safeLeft = nl;
            safeRight = nr;
            invalidate();
        }
    }

    public void setThemeMode(int mode) {
        if (this.themeMode != mode) {
            this.themeMode = mode;
            invalidate();
        }
    }

    public void setRingStyle(int style) {
        int clamped = Math.max(0, Math.min(3, style));
        if (this.ringStyle != clamped) {
            this.ringStyle = clamped;
            this.altRingCachedKey = -1;
            invalidate();
        }
    }

    public void setBitmap(Bitmap bmp) {
        if (this.bitmap == bmp && (bmp == null || !bmp.isRecycled())) {
            return;
        }
        this.bitmap = bmp;
        if (bmp != null && !bmp.isRecycled()) {
            coverPaint.setShader(new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        } else {
            coverPaint.setShader(null);
        }
        invalidate();
    }

    private boolean immersiveMode = false;

    public void setImmersiveMode(boolean immersive) {
        if (this.immersiveMode != immersive) {
            this.immersiveMode = immersive;
            invalidate();
        }
    }

    public void setCarLiteMode(boolean enabled) {
        boolean legacyCar = BuildConfig.HAS_CAR_LITE_MODE || Build.VERSION.SDK_INT <= 22;
        this.minFrameIntervalMs = enabled ? 30L : (legacyCar ? 28L : 15L);
    }

    public void setDiscRotation(float deg) {
        if (getVisibility() != View.VISIBLE) return;
        long now = android.os.SystemClock.uptimeMillis();
        long threshold = Math.max(0L, minFrameIntervalMs - 2L);
        if (lastDiscDrawMs != 0L && (now - lastDiscDrawMs < threshold)) return;
        boolean freshFrame = (lastDiscDrawMs == 0L);
        lastDiscDrawMs = now;
        float wrapped = ((deg % 360f) + 360f) % 360f;
        if (freshFrame) {
            // Preserve current visual discRotation across background/foreground resume to prevent angle snap.
            lastRawRotation = wrapped;
            return;
        }
        float delta = wrapped - lastRawRotation;
        if (delta < -180f) delta += 360f;
        else if (delta > 180f) delta -= 360f;
        if (Math.abs(delta) < 0.001f) return;
        // Clamp resume/unlock time-warp spikes so ring arcs never jump multiple degrees in one frame
        if (delta > 2.5f) delta = 2.5f;
        else if (delta < -2.5f) delta = -2.5f;
        lastRawRotation = wrapped;
        this.discRotation = wrapped;
        this.outerArcAngle = ((outerArcAngle - delta * 0.25f) % 360f + 360f) % 360f;
        this.tickAngle = ((tickAngle - delta * 0.35f) % 360f + 360f) % 360f;
        this.innerArcAngle = ((innerArcAngle + delta * 1.45f) % 360f + 360f) % 360f;
        float haloFactor = (themeMode == EvaThemeViews.THEME_UNIT_02) ? -0.34f : ((themeMode == EvaThemeViews.THEME_UNIT_00) ? -0.26f : -0.42f);
        this.haloSweepAngle = ((haloSweepAngle + delta * haloFactor) % 360f + 360f) % 360f;
        // Smooth monotonic wrap without harsh SweepGradient seam jumps
        this.bezelSpecAngle -= delta * 0.14f;
        while (this.bezelSpecAngle < 0f) this.bezelSpecAngle += 360f;
        while (this.bezelSpecAngle >= 360f) this.bezelSpecAngle -= 360f;
        if (lastDiscRight > lastDiscLeft && lastDiscBottom > lastDiscTop) {
            invalidate(lastDiscLeft, lastDiscTop, lastDiscRight, lastDiscBottom);
        } else {
            invalidate();
        }
    }

    public float getDiscRotation() {
        return discRotation;
    }

    /** Resets frame-delta baseline across onPause/onResume to eliminate unlock jump/stutter. */
    public void resetRotationClock() {
        lastDiscDrawMs = 0L;
        lastRawRotation = discRotation;
    }

    public void releaseBakedAtField() {
        if (bakedAtFieldCache != null) bakedAtFieldCache.release();
    }

    public void setEmergencyMode(boolean emergency) {
        this.emergencyMode = emergency;
        invalidate();
    }

    public void triggerSyncPulse() {
        if (pulseAnimator != null) pulseAnimator.cancel();
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(520);
        pulseAnimator.setInterpolator(new DecelerateInterpolator());
        pulseAnimator.addUpdateListener(anim -> {
            pulseProgress = (Float) anim.getAnimatedValue();
            invalidate();
        });
        pulseAnimator.start();
    }

    public void setAtFieldInteractionListener(AtFieldInteractionListener listener) {
        this.atListener = listener;
    }

    public int getAtFieldState() {
        return atState;
    }

    public int getAtFieldStyle() {
        return atFieldStyle;
    }

    /** Switch AT Field renderer cleanly without sharing mutable state across V138, CLASSIC, and BREACH. */
    public void setAtFieldStyle(int style) {
        int clamped;
        if (style == PlaybackPrefs.AT_FIELD_STYLE_CLASSIC) {
            clamped = PlaybackPrefs.AT_FIELD_STYLE_CLASSIC;
        } else if (style == PlaybackPrefs.AT_FIELD_STYLE_BREACH) {
            clamped = PlaybackPrefs.AT_FIELD_STYLE_BREACH;
        } else {
            clamped = PlaybackPrefs.AT_FIELD_STYLE_ABSOLUTE_BARRIER;
        }
        if (clamped != atFieldStyle) {
            atFieldStyle = clamped;
            resetAtField();
        }
    }

    public void resetAtField() {
        atGeneration++;
        removeCallbacks(atArmedTimeoutRunnable);
        removeCallbacks(atChargeTickRunnable);
        removeCallbacks(atAutoDeployTickRunnable);
        if (atFieldAnimator != null) {
            atFieldAnimator.cancel();
            atFieldAnimator = null;
        }
        atState = AT_IDLE;
        atFieldProgress = 0f;
        atChargeProgress = 0f;
        atContractStart = 0f;
        atHapticFired = false;
        atHandoffDispatched = false;
        invalidate();
    }

    private void scheduleArmedTimeout() {
        removeCallbacks(atArmedTimeoutRunnable);
        postDelayed(atArmedTimeoutRunnable, AT_ARMED_TIMEOUT_MS);
    }

    /** Single tap on disc: plays 320ms 2-layer octagon ripple, then rests in static ARMED halo. */
    public void triggerAtRippleToArmed() {
        if (!isShown() || getWindowVisibility() != View.VISIBLE) return;
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastAtDeployElapsedMs < AT_DEPLOY_DEBOUNCE_MS && atState == AT_RIPPLE) return;
        lastAtDeployElapsedMs = now;
        final int gen = ++atGeneration;
        removeCallbacks(atArmedTimeoutRunnable);
        removeCallbacks(atChargeTickRunnable);
        removeCallbacks(atAutoDeployTickRunnable);
        if (atFieldAnimator != null) atFieldAnimator.cancel();
        atFillPaint.setStyle(Paint.Style.FILL);
        atStrokePaint.setStyle(Paint.Style.STROKE);
        atState = AT_RIPPLE;
        atFieldProgress = 0.01f;
        atChargeProgress = 0f;
        lastAtFrameElapsedMs = 0L;
        atFieldAnimator = ValueAnimator.ofFloat(0f, 1f);
        atFieldAnimator.setDuration(AT_RIPPLE_MS);
        atFieldAnimator.setInterpolator(new DecelerateInterpolator(2.0f));
        atFieldAnimator.addUpdateListener(anim -> {
            if (gen != atGeneration || !isShown()) return;
            float val = (Float) anim.getAnimatedValue();
            if (val >= 0.995f) {
                atState = AT_ARMED;
                atFieldProgress = 0f;
                invalidate();
                scheduleArmedTimeout();
                return;
            }
            long frameNow = android.os.SystemClock.elapsedRealtime();
            if (lastAtFrameElapsedMs != 0L && (frameNow - lastAtFrameElapsedMs < minFrameIntervalMs)) {
                return;
            }
            lastAtFrameElapsedMs = frameNow;
            atFieldProgress = val;
            invalidate();
        });
        atFieldAnimator.start();
    }

    /** Hold gesture started while ARMED: monotonic-clock charge (~550ms) toward full-screen breach. */
    public void beginAtCharge() {
        beginAtCharge(android.os.SystemClock.elapsedRealtime());
    }

    /** Starts charge using the original ACTION_DOWN monotonic timestamp. */
    public void beginAtCharge(long downElapsedRealtimeMs) {
        if (!isShown() || getWindowVisibility() != View.VISIBLE) return;
        if (atState == AT_DEPLOYING || atState == AT_HANDOFF) return;
        atGeneration++;
        removeCallbacks(atArmedTimeoutRunnable);
        removeCallbacks(atChargeTickRunnable);
        removeCallbacks(atAutoDeployTickRunnable);
        if (atFieldAnimator != null) atFieldAnimator.cancel();
        atFillPaint.setStyle(Paint.Style.FILL);
        atStrokePaint.setStyle(Paint.Style.STROKE);
        atState = AT_CHARGING;
        atChargeProgress = 0f;
        atHapticFired = false;
        atHandoffDispatched = false;
        atChargeStartElapsedMs = Math.max(0L, downElapsedRealtimeMs);
        invalidate();
        postDelayed(atChargeTickRunnable, 0L);
    }

    /** Handles ACTION_UP arriving before the next charge tick after the 550ms threshold. */
    public boolean finishAtChargeIfElapsed() {
        if (atState != AT_CHARGING) return false;
        long elapsed = android.os.SystemClock.elapsedRealtime() - atChargeStartElapsedMs;
        if (elapsed < AT_CHARGE_MS) return false;
        atChargeProgress = 1f;
        if (!atHapticFired) {
            atHapticFired = true;
            if (atListener != null) atListener.onAtFieldChargeComplete();
        }
        startAtFullDeploy(atGeneration);
        return true;
    }

    /** Early release / cancel / touchSlop during charge: 220ms shrink back to static ARMED halo. */
    public void cancelAtChargeToArmed() {
        if (atState != AT_CHARGING) return;
        final int gen = ++atGeneration;
        removeCallbacks(atChargeTickRunnable);
        if (atFieldAnimator != null) atFieldAnimator.cancel();
        atContractStart = Math.max(0.05f, atChargeProgress);
        atState = AT_CONTRACTING;
        lastAtFrameElapsedMs = 0L;
        atFieldAnimator = ValueAnimator.ofFloat(1f, 0f);
        atFieldAnimator.setDuration(AT_CONTRACT_MS);
        atFieldAnimator.setInterpolator(new DecelerateInterpolator(1.8f));
        atFieldAnimator.addUpdateListener(anim -> {
            if (gen != atGeneration || !isShown()) return;
            float val = (Float) anim.getAnimatedValue();
            if (val <= 0.01f) {
                atChargeProgress = 0f;
                atState = AT_ARMED;
                invalidate();
                scheduleArmedTimeout();
                return;
            }
            long frameNow = android.os.SystemClock.elapsedRealtime();
            if (lastAtFrameElapsedMs != 0L && (frameNow - lastAtFrameElapsedMs < minFrameIntervalMs)) {
                return;
            }
            lastAtFrameElapsedMs = frameNow;
            atChargeProgress = atContractStart * val;
            invalidate();
        });
        atFieldAnimator.start();
    }

    /** One-shot full-screen 2-layer octagon expand using postInvalidateOnAnimation(), then HANDOFF. */
    /** Optional one-shot track-switch AT Field deploy (V133 style, never triggers lyrics handoff). */


            /** Accessibility / explicit deploy helper when already ARMED. */
    public void deployAtFromArmed() {
        if (atState != AT_ARMED) return;
        if (!isShown() || getWindowVisibility() != View.VISIBLE) return;
        removeCallbacks(atArmedTimeoutRunnable);
        removeCallbacks(atChargeTickRunnable);
        removeCallbacks(atAutoDeployTickRunnable);
        if (atFieldAnimator != null) atFieldAnimator.cancel();
        // Accessibility/armed short-tap deploy is not a completed hold; no LONG_PRESS haptic.
        atHapticFired = false;
        atHandoffDispatched = false;
        startAtFullDeploy(++atGeneration);
    }

    private void startAtFullDeploy(final int gen) {
        if (gen != atGeneration) return;
        removeCallbacks(atChargeTickRunnable);
        removeCallbacks(atArmedTimeoutRunnable);
        if (atFieldAnimator != null) atFieldAnimator.cancel();
        atState = AT_DEPLOYING;
        atFieldProgress = 0.01f;
        atDeployStartElapsedMs = android.os.SystemClock.elapsedRealtime();
        atDeployLastDrawElapsedMs = 0L;
        atDeployMaxFrameMs = 0L;
        atDeployFrameCount = 0;
        lastAtFrameElapsedMs = 0L;
        atHandoffDispatched = false;
        atFieldAnimator = ValueAnimator.ofFloat(0f, 1f);
        atFieldAnimator.setDuration(AT_FULL_DEPLOY_MS);
        atFieldAnimator.setInterpolator(new DecelerateInterpolator(2.1f));
        atFieldAnimator.addUpdateListener(anim -> {
            if (gen != atGeneration || !isShown()) return;
            float val = (Float) anim.getAnimatedValue();
            long now = android.os.SystemClock.elapsedRealtime();
            atFieldProgress = val;
            if (val >= 0.995f) {
                long totalMs = Math.max(1L, now - atDeployStartElapsedMs);
                long avgMs = atDeployFrameCount > 1 ? totalMs / (atDeployFrameCount - 1) : totalMs;
                if (atListener != null) {
                    atListener.onAtFieldDeployPerf(atDeployFrameCount, totalMs, avgMs, atDeployMaxFrameMs);
                }
                atState = AT_HANDOFF;
                if (!atHandoffDispatched) {
                    atHandoffDispatched = true;
                    if (atListener != null) atListener.onAtFieldHandoff();
                }
                // Immediately stop animation requests and return to IDLE
                atState = AT_IDLE;
                atFieldProgress = 0f;
                atChargeProgress = 0f;
                invalidate();
                return;
            }
            // Keep the one-shot deployment lightweight on the 768 MiB CarLite target.
            // The animator may tick at vsync, but actual Canvas invalidation obeys 30ms/15ms.
            if (lastAtFrameElapsedMs == 0L || now - lastAtFrameElapsedMs >= minFrameIntervalMs) {
                lastAtFrameElapsedMs = now;
                postInvalidateOnAnimation();
            }
        });
        atFieldAnimator.start();
    }

    /** Retained API for backward compatibility (no longer auto-called on track load). */
    public void triggerAtFieldDeploy() {
        triggerAtRippleToArmed();
    }

    public void cancelPulse() {
        if (pulseAnimator != null) pulseAnimator.cancel();
        pulseProgress = 0f;
        resetAtField();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (bakedAtFieldCache != null) bakedAtFieldCache.release();
        cancelPulse();
        cancelSwipeTransition();
        if (outgoingSnap != null && !outgoingSnap.isRecycled()) {
            outgoingSnap.recycle();
        }
        outgoingSnap = null;
        outgoingSnapCanvas = null;
        outgoingSnapShader = null;
        super.onDetachedFromWindow();
    }

    private void cancelSwipeTransition() {
        if (swipeAnimator != null) {
            swipeAnimator.cancel();
            swipeAnimator = null;
        }
        swipeActive = false;
        swipeProgress = 0f;
    }

    public void triggerDiscSwipeTransition(float dirX, float dirY, int style) {
        if (!PlaybackPrefs.isAnimationsEnabled(getContext())) {
            cancelSwipeTransition();
            invalidate();
            return;
        }
        float len = (float) Math.hypot(dirX, dirY);
        if (len < 0.001f) { dirX = 1f; dirY = 0f; }
        else { dirX /= len; dirY /= len; }

        if (swipeAnimator != null) {
            swipeAnimator.cancel();
            swipeAnimator = null;
        }

        // Snapshot current disc cover into compact 256x256 buffer (safe even if source bitmap gets recycled)
        if (outgoingSnap == null || outgoingSnap.isRecycled()) {
            outgoingSnap = Bitmap.createBitmap(SWIPE_SNAP_SIZE, SWIPE_SNAP_SIZE, Bitmap.Config.ARGB_8888);
            outgoingSnapCanvas = new android.graphics.Canvas(outgoingSnap);
            outgoingSnapShader = new android.graphics.BitmapShader(
                    outgoingSnap, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
            outgoingSnapPaint.setShader(outgoingSnapShader);
        }
        outgoingSnap.eraseColor(Color.TRANSPARENT);
        if (bitmap != null && !bitmap.isRecycled()) {
            float sc = Math.max(
                    (float) SWIPE_SNAP_SIZE / bitmap.getWidth(),
                    (float) SWIPE_SNAP_SIZE / bitmap.getHeight());
            float dx = (SWIPE_SNAP_SIZE - bitmap.getWidth() * sc) * 0.5f;
            float dy = (SWIPE_SNAP_SIZE - bitmap.getHeight() * sc) * 0.5f;
            swipeMatrix.reset();
            swipeMatrix.setScale(sc, sc);
            swipeMatrix.postTranslate(dx, dy);
            outgoingSnapCanvas.save();
            outgoingSnapCanvas.rotate(discRotation, SWIPE_SNAP_SIZE * 0.5f, SWIPE_SNAP_SIZE * 0.5f);
            outgoingSnapCanvas.drawBitmap(bitmap, swipeMatrix, incomingCoverPaint);
            outgoingSnapCanvas.restore();
        } else {
            swipeParticlePaint.setStyle(Paint.Style.FILL);
            swipeParticlePaint.setColor(Color.rgb(24, 18, 42));
            outgoingSnapCanvas.drawCircle(SWIPE_SNAP_SIZE * 0.5f, SWIPE_SNAP_SIZE * 0.5f, SWIPE_SNAP_SIZE * 0.48f, swipeParticlePaint);
        }

        swipeStyle = (style == 1) ? 1 : 0;
        swipeDirX = dirX;
        swipeDirY = dirY;
        swipeStartRotation = discRotation;
        swipeProgress = 0f;
        swipeActive = true;

        if (swipeStyle == 0) {
            boolean isUnit02 = (themeMode == EvaThemeViews.THEME_UNIT_02);
            boolean isUnit00 = (themeMode == EvaThemeViews.THEME_UNIT_00);
            int fallbackColor = emergencyMode ? Color.rgb(255, 78, 66)
                    : (isUnit02 ? Color.rgb(255, 138, 102)
                    : (isUnit00 ? Color.rgb(96, 214, 255)
                    : Color.rgb(186, 138, 255)));
            float perpX = -dirY;
            float perpY = dirX;
            for (int i = 0; i < SWIPE_PARTICLE_COUNT; i++) {
                float a = swipeRng.nextFloat() * (float) (Math.PI * 2.0);
                float rr = (float) Math.sqrt(swipeRng.nextFloat()) * 0.94f;
                float nx = (float) Math.cos(a) * rr;
                float ny = (float) Math.sin(a) * rr;
                spNx[i] = nx;
                spNy[i] = ny;
                float proj = nx * dirX + ny * dirY; // -1..1 along swipe direction
                float along = 1.05f + swipeRng.nextFloat() * 1.45f;
                float spread = (swipeRng.nextFloat() - 0.5f) * 1.15f;
                spVx[i] = dirX * along + perpX * spread;
                spVy[i] = dirY * along + perpY * spread;
                spSize[i] = 2.6f + swipeRng.nextFloat() * 4.8f;
                // Leading edge dissolves first!
                spDelay[i] = Math.max(0f, Math.min(0.36f, (1f - proj) * 0.18f + swipeRng.nextFloat() * 0.08f));
                int px = Math.max(0, Math.min(SWIPE_SNAP_SIZE - 1, Math.round((nx * 0.5f + 0.5f) * SWIPE_SNAP_SIZE)));
                int py = Math.max(0, Math.min(SWIPE_SNAP_SIZE - 1, Math.round((ny * 0.5f + 0.5f) * SWIPE_SNAP_SIZE)));
                int sampled = outgoingSnap.getPixel(px, py);
                if (Color.alpha(sampled) < 80) {
                    spColor[i] = fallbackColor;
                } else {
                    // Gently brighten toward accent for crisp luminous particle feel
                    int r = Math.min(255, (Color.red(sampled) * 3 + Color.red(fallbackColor)) / 4 + 18);
                    int g = Math.min(255, (Color.green(sampled) * 3 + Color.green(fallbackColor)) / 4 + 18);
                    int b = Math.min(255, (Color.blue(sampled) * 3 + Color.blue(fallbackColor)) / 4 + 18);
                    spColor[i] = Color.rgb(r, g, b);
                }
            }
        }

        final long dur = (swipeStyle == 0) ? 520L : 440L;
        swipeAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        swipeAnimator.setDuration(dur);
        swipeAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator(swipeStyle == 0 ? 1.8f : 2.2f));
        swipeAnimator.addUpdateListener(anim -> {
            swipeProgress = (Float) anim.getAnimatedValue();
            invalidate();
        });
        swipeAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                swipeActive = false;
                swipeProgress = 0f;
                swipeAnimator = null;
                invalidate();
            }
            @Override public void onAnimationCancel(android.animation.Animator animation) {
                swipeActive = false;
                swipeProgress = 0f;
                swipeAnimator = null;
            }
        });
        swipeAnimator.start();
    }

    public void setSyncText(String text) {
        this.syncText = text == null ? "[ SYNC 98.4% ]" : "[ " + text + " ]";
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float dp = getResources().getDisplayMetrics().density;
        boolean portrait = h > w;
        // Count actual Canvas draws, not ValueAnimator callbacks, for deploy performance telemetry.
        if (atState == AT_DEPLOYING) {
            long drawNow = android.os.SystemClock.elapsedRealtime();
            if (atDeployFrameCount > 0) {
                long drawGap = Math.max(0L, drawNow - atDeployLastDrawElapsedMs);
                if (drawGap > atDeployMaxFrameMs) atDeployMaxFrameMs = drawGap;
            }
            atDeployLastDrawElapsedMs = drawNow;
            atDeployFrameCount++;
        }

        boolean isUnit02 = (themeMode == EvaThemeViews.THEME_UNIT_02);
        boolean isUnit00 = (themeMode == EvaThemeViews.THEME_UNIT_00);
        // Unified floating skeleton geometry across all 3 unit themes (portrait & landscape)
        // Keep clear of the top-left badge (by + bh + caution ribbon) and bottom dock / cutout insets.
        boolean compactPortraitSplit = portrait && h < 540f * dp;
        boolean ultraShortSplit = !portrait && ((h - safeTop - safeBottom) < 340f * dp
                || (w < 560f * dp && (h - safeTop - safeBottom) < 430f * dp));
        boolean narrowDock = portrait || w < 560f * dp;
        boolean altLandNoTopBar = !portrait && !ultraShortSplit && ringStyle != 0;
        float badgeBottom = safeTop + (portrait ? (10f + 26f + 4.6f) : (8f + 26f + 4.6f)) * dp;
        boolean immLand = immersiveMode && !portrait && !ultraShortSplit;
        boolean immPort = immersiveMode && portrait && !compactPortraitSplit;
        float topLimit = (altLandNoTopBar || immLand)
                ? (safeTop + (immLand ? 16f : 10f) * dp)
                : (immPort ? (safeTop + 14f * dp) : (badgeBottom + 10f * dp));
        float bottomLimit = portrait
                ? (h * (compactPortraitSplit ? 0.370f : (immPort ? 0.435f : 0.440f)) - 6f * dp)
                : immLand
                    ? (h * 0.895f - 10f * dp)
                    : altLandNoTopBar
                        ? (h * 0.790f - 6f * dp)
                        : (h * ((narrowDock && !ultraShortSplit) ? 0.635f : (ultraShortSplit ? 0.680f : 0.768f)) - 8f * dp);
        float availH = Math.max(64f * dp, bottomLimit - topLimit);
        boolean wideLandDisc = !portrait && (w >= h * 1.9f);
        float bracketPad = altLandNoTopBar ? 14f * dp : ((ultraShortSplit || compactPortraitSplit) ? 6f * dp : 10f * dp);
        float maxR = Math.max(32f * dp, availH * 0.5f - bracketPad);
        float leftZoneStart = safeLeft + (altLandNoTopBar ? 24f * dp : 10f * dp);
        float leftZoneEnd = w * (wideLandDisc ? 0.43f : 0.415f) - 18f * dp;
        if (altLandNoTopBar) {
            float maxRByWidth = Math.max(32f * dp, (leftZoneEnd - leftZoneStart) * 0.5f);
            maxR = Math.min(maxR, maxRByWidth);
        }
        boolean widePortraitFold = portrait && ((float) w / h) >= 0.65f;
        float pHF = compactPortraitSplit ? 0.158f : (widePortraitFold ? 0.178f : (immPort ? 0.172f : 0.176f));
        float pWF = compactPortraitSplit ? 0.280f : (widePortraitFold ? 0.285f : 0.345f);
        float landScale = immLand ? 0.305f : (altLandNoTopBar ? 0.295f : 0.276f);
        float baseR = portrait ? Math.min(w * pWF, h * pHF) : h * ((narrowDock && ultraShortSplit) ? 0.215f : (ultraShortSplit ? 0.245f : landScale));
        float outerR = Math.min(baseR, maxR);
        float brSafe = outerR + bracketPad;
        float minCy = topLimit + brSafe;
        float maxCy = bottomLimit - brSafe;
        float targetCy = portrait
                ? (immPort ? ((topLimit + bottomLimit) * 0.50f) : h * (widePortraitFold ? 0.268f : 0.258f))
                : ((altLandNoTopBar || immLand) ? ((topLimit + bottomLimit) * 0.5f) : h * 0.448f);
        float cy = (minCy <= maxCy)
                ? Math.max(minCy, Math.min(maxCy, targetCy))
                : (topLimit + bottomLimit) * 0.5f;
        float targetLandCx = wideLandDisc
                ? Math.min(leftZoneEnd - brSafe, Math.max((leftZoneStart + leftZoneEnd) * 0.5f, w * 0.25f))
                : (leftZoneStart + leftZoneEnd) * 0.5f;
        float cx = portrait
                ? w * 0.50f
                : (altLandNoTopBar
                    ? Math.max(safeLeft + brSafe + 12f * dp, targetLandCx)
                    : Math.max(safeLeft + brSafe + 12f * dp, w * 0.205f));
        float dirtyPad = brSafe + 24f * dp;
        lastDiscLeft = Math.max(0, (int) Math.floor(cx - dirtyPad));
        lastDiscTop = Math.max(0, (int) Math.floor(cy - dirtyPad));
        lastDiscRight = Math.min((int) Math.ceil(w), (int) Math.ceil(cx + dirtyPad));
        lastDiscBottom = Math.min((int) Math.ceil(h), (int) Math.ceil(cy + dirtyPad));

        // V150 Theme 2.0 Disc Halo (zero per-frame alloc, zero BlurMaskFilter, API 22 safe).
        // Driven strictly by existing angles so paused/CarLite states freeze with 0 background redraw.
        float haloOuterR = outerR * 1.16f;
        float haloRingR = outerR * 1.005f;
        if (Math.abs(cachedHaloCx - cx) > 0.5f || Math.abs(cachedHaloCy - cy) > 0.5f
                || Math.abs(cachedHaloR - outerR) > 0.5f
                || cachedHaloTheme != themeMode || cachedHaloEmg != emergencyMode) {
            cachedHaloCx = cx;
            cachedHaloCy = cy;
            cachedHaloR = outerR;
            cachedHaloTheme = themeMode;
            cachedHaloEmg = emergencyMode;
            haloAmbientPaint.setStyle(Paint.Style.FILL);
            haloSweepPaint.setStyle(Paint.Style.STROKE);
            haloRimPaint.setStyle(Paint.Style.STROKE);
            if (emergencyMode) {
                haloAmbientPaint.setShader(new RadialGradient(cx, cy, haloOuterR,
                        new int[]{Color.argb(74, 210, 34, 42), Color.argb(26, 236, 48, 56), Color.TRANSPARENT},
                        new float[]{0.56f, 0.78f, 1f}, Shader.TileMode.CLAMP));
                haloSweepPaint.setShader(new SweepGradient(cx, cy,
                        new int[]{Color.TRANSPARENT, Color.argb(170, 236, 48, 56), Color.argb(90, 255, 110, 60), Color.TRANSPARENT, Color.TRANSPARENT},
                        new float[]{0f, 0.16f, 0.30f, 0.52f, 1f}));
            } else if (isUnit02) {
                // EVA-02 紅蓮: deep charcoal-crimson bed + asymmetric orange-red ember comet tail
                haloAmbientPaint.setShader(new RadialGradient(cx, cy, haloOuterR,
                        new int[]{Color.argb(66, 148, 22, 18), Color.argb(26, 255, 118, 0), Color.TRANSPARENT},
                        new float[]{0.55f, 0.79f, 1f}, Shader.TileMode.CLAMP));
                haloSweepPaint.setShader(new SweepGradient(cx, cy,
                        new int[]{Color.TRANSPARENT, Color.argb(210, 255, 149, 0), Color.argb(185, 255, 59, 48), Color.argb(40, 120, 20, 18), Color.TRANSPARENT,
                                  Color.TRANSPARENT, Color.argb(145, 255, 96, 36), Color.TRANSPARENT},
                        new float[]{0f, 0.08f, 0.22f, 0.38f, 0.48f, 0.62f, 0.76f, 1f}));
            } else if (isUnit00) {
                // EVA-00 蒼藍: restrained deep navy bed + narrow cool-white radar shimmer sweep
                haloAmbientPaint.setShader(new RadialGradient(cx, cy, haloOuterR,
                        new int[]{Color.argb(58, 16, 68, 130), Color.argb(22, 56, 189, 248), Color.TRANSPARENT},
                        new float[]{0.58f, 0.80f, 1f}, Shader.TileMode.CLAMP));
                haloSweepPaint.setShader(new SweepGradient(cx, cy,
                        new int[]{Color.TRANSPARENT, Color.argb(45, 56, 189, 248), Color.argb(195, 224, 242, 254), Color.TRANSPARENT, Color.TRANSPARENT},
                        new float[]{0f, 0.09f, 0.14f, 0.20f, 1f}));
            } else {
                // EVA-01 懸浮: deep obsidian-violet bed + dual purple-green coherent ribbon
                haloAmbientPaint.setShader(new RadialGradient(cx, cy, haloOuterR,
                        new int[]{Color.argb(68, 118, 62, 220), Color.argb(26, 57, 255, 20), Color.TRANSPARENT},
                        new float[]{0.56f, 0.79f, 1f}, Shader.TileMode.CLAMP));
                haloSweepPaint.setShader(new SweepGradient(cx, cy,
                        new int[]{Color.TRANSPARENT, Color.argb(175, 148, 74, 255), Color.argb(110, 210, 245, 255), Color.argb(165, 57, 255, 20), Color.TRANSPARENT,
                                  Color.TRANSPARENT, Color.argb(135, 148, 74, 255), Color.TRANSPARENT},
                        new float[]{0f, 0.14f, 0.22f, 0.34f, 0.50f, 0.64f, 0.80f, 1f}));
            }
        }
        canvas.drawCircle(cx, cy, haloOuterR, haloAmbientPaint);
        // V312 Less is More: unified Integrated Floating Halo ring material only
        int rKey = 200 + (emergencyMode ? 9 : (isUnit02 ? 2 : (isUnit00 ? 0 : 1)));
        if (altRingShader == null
                || Math.abs(altRingCachedCx - cx) > 0.5f
                || Math.abs(altRingCachedCy - cy) > 0.5f
                || Math.abs(altRingCachedR - outerR) > 0.5f
                || altRingCachedKey != rKey) {
            altRingCachedCx = cx;
            altRingCachedCy = cy;
            altRingCachedR = outerR;
            altRingCachedKey = rKey;
            int hA = emergencyMode ? Color.argb(185, 255, 92, 78)
                    : (isUnit02 ? Color.argb(175, 255, 118, 96)
                    : (isUnit00 ? Color.argb(180, 96, 214, 255)
                    : Color.argb(175, 182, 134, 255)));
            int hB = emergencyMode ? Color.argb(150, 255, 188, 120)
                    : (isUnit02 ? Color.argb(135, 255, 198, 138)
                    : (isUnit00 ? Color.argb(145, 196, 244, 255)
                    : Color.argb(155, 114, 248, 206)));
            altRingShader = new SweepGradient(cx, cy,
                    new int[]{Color.TRANSPARENT, hA, Color.argb(195, 255, 255, 255), hB, Color.TRANSPARENT, Color.TRANSPARENT},
                    new float[]{0f, 0.14f, 0.25f, 0.36f, 0.56f, 1f});
            altRingBodyShader = new RadialGradient(cx, cy, outerR * 1.140f,
                    new int[]{Color.TRANSPARENT, Color.argb(0, 0, 0, 0),
                            Color.argb(66, Color.red(hA), Color.green(hA), Color.blue(hA)),
                            Color.argb(26, Color.red(hB), Color.green(hB), Color.blue(hB)),
                            Color.TRANSPARENT},
                    new float[]{0f, 0.78f, 0.85f, 0.93f, 1f}, Shader.TileMode.CLAMP);
        }
        altRingGlowPaint.setStyle(Paint.Style.FILL);
        altRingGlowPaint.setShader(altRingBodyShader);
        canvas.drawCircle(cx, cy, outerR * 1.140f, altRingGlowPaint);
        canvas.save();
        canvas.rotate(haloSweepAngle, cx, cy);
        altRingPaint.setStyle(Paint.Style.STROKE);
        altRingPaint.setShader(altRingShader);
        altRingPaint.setStrokeWidth(2.4f * dp);
        altRingPaint.setAlpha(220);
        canvas.drawCircle(cx, cy, outerR * 0.976f, altRingPaint);
        canvas.restore();

        float coverR = outerR * 0.960f;
        if (swipeActive && outgoingSnap != null && !outgoingSnap.isRecycled() && outgoingSnapShader != null) {
            float p = swipeProgress;
            if (swipeStyle == 1) {
                // Smooth directional roll/slide out & in
                float outTx = swipeDirX * coverR * 2.15f * p;
                float outTy = swipeDirY * coverR * 2.15f * p;
                float outScale = 1f - 0.14f * p;
                float outRot = (swipeDirX != 0f ? swipeDirX * 145f : -swipeDirY * 95f) * p;
                int outAlpha = Math.max(0, Math.round(255f * (1f - p * 1.15f)));

                float inTx = -swipeDirX * coverR * 2.15f * (1f - p);
                float inTy = -swipeDirY * coverR * 2.15f * (1f - p);
                float inScale = 0.86f + 0.14f * p;
                float inRot = (swipeDirX != 0f ? -swipeDirX * 145f : swipeDirY * 95f) * (1f - p);
                int inAlpha = Math.min(255, Math.round(255f * Math.min(1f, p * 1.25f)));

                // Outgoing cover
                if (outAlpha > 2) {
                    canvas.save();
                    canvas.translate(cx + outTx, cy + outTy);
                    canvas.scale(outScale, outScale);
                    canvas.rotate(outRot);
                    float ss = (coverR * 2f) / SWIPE_SNAP_SIZE;
                    swipeMatrix.reset();
                    swipeMatrix.setScale(ss, ss);
                    swipeMatrix.postTranslate(-coverR, -coverR);
                    outgoingSnapShader.setLocalMatrix(swipeMatrix);
                    outgoingSnapPaint.setAlpha(outAlpha);
                    canvas.drawCircle(0f, 0f, coverR, outgoingSnapPaint);
                    canvas.restore();
                }

                // Incoming cover
                if (inAlpha > 2) {
                    canvas.save();
                    canvas.translate(cx + inTx, cy + inTy);
                    canvas.scale(inScale, inScale);
                    canvas.rotate(discRotation + inRot);
                    if (bitmap != null && !bitmap.isRecycled() && coverPaint.getShader() != null) {
                        float scale = Math.max((coverR * 2f) / bitmap.getWidth(), (coverR * 2f) / bitmap.getHeight());
                        matrix.reset();
                        matrix.setScale(scale, scale);
                        matrix.postTranslate(-(bitmap.getWidth() * scale) * 0.5f, -(bitmap.getHeight() * scale) * 0.5f);
                        coverPaint.getShader().setLocalMatrix(matrix);
                        coverPaint.setAlpha(inAlpha);
                        canvas.drawCircle(0f, 0f, coverR, coverPaint);
                        coverPaint.setAlpha(255);
                    } else {
                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor(Color.argb(inAlpha, 18, 14, 32));
                        canvas.drawCircle(0f, 0f, coverR, paint);
                    }
                    canvas.restore();
                }
            } else {
                // Particle dissolve out + soft glide in
                float inP = Math.max(0f, Math.min(1f, (p - 0.16f) / 0.84f));
                float inTx = -swipeDirX * coverR * 0.42f * (1f - inP);
                float inTy = -swipeDirY * coverR * 0.42f * (1f - inP);
                float inScale = 0.84f + 0.16f * inP;
                int inAlpha = Math.round(255f * inP);
                if (inAlpha > 2) {
                    canvas.save();
                    canvas.translate(cx + inTx, cy + inTy);
                    canvas.scale(inScale, inScale);
                    canvas.rotate(discRotation);
                    if (bitmap != null && !bitmap.isRecycled() && coverPaint.getShader() != null) {
                        float scale = Math.max((coverR * 2f) / bitmap.getWidth(), (coverR * 2f) / bitmap.getHeight());
                        matrix.reset();
                        matrix.setScale(scale, scale);
                        matrix.postTranslate(-(bitmap.getWidth() * scale) * 0.5f, -(bitmap.getHeight() * scale) * 0.5f);
                        coverPaint.getShader().setLocalMatrix(matrix);
                        coverPaint.setAlpha(inAlpha);
                        canvas.drawCircle(0f, 0f, coverR, coverPaint);
                        coverPaint.setAlpha(255);
                    } else {
                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor(Color.argb(inAlpha, 18, 14, 32));
                        canvas.drawCircle(0f, 0f, coverR, paint);
                    }
                    canvas.restore();
                }

                // Outgoing fading disc shell
                float outP = Math.min(1f, p / 0.48f);
                int outAlpha = Math.round(255f * (1f - outP));
                if (outAlpha > 2) {
                    canvas.save();
                    canvas.translate(cx + swipeDirX * coverR * 0.28f * outP, cy + swipeDirY * coverR * 0.28f * outP);
                    float outScale = 1f - 0.10f * outP;
                    canvas.scale(outScale, outScale);
                    float ss = (coverR * 2f) / SWIPE_SNAP_SIZE;
                    swipeMatrix.reset();
                    swipeMatrix.setScale(ss, ss);
                    swipeMatrix.postTranslate(-coverR, -coverR);
                    outgoingSnapShader.setLocalMatrix(swipeMatrix);
                    outgoingSnapPaint.setAlpha(outAlpha);
                    canvas.drawCircle(0f, 0f, coverR, outgoingSnapPaint);
                    canvas.restore();
                }

                // Luminous cover-tinted particles launching along swipe vector
                swipeParticlePaint.setStyle(Paint.Style.FILL);
                swipeParticleGlowPaint.setStyle(Paint.Style.FILL);
                for (int i = 0; i < SWIPE_PARTICLE_COUNT; i++) {
                    float localP = (p - spDelay[i]) / (1f - spDelay[i]);
                    if (localP <= 0f || localP >= 1f) continue;
                    float ease = 1f - (1f - localP) * (1f - localP);
                    float px = cx + spNx[i] * coverR + spVx[i] * coverR * ease * 0.95f;
                    float py = cy + spNy[i] * coverR + spVy[i] * coverR * ease * 0.95f;
                    float rad = spSize[i] * dp * (1f - 0.55f * localP);
                    int alpha = Math.round(240f * (1f - localP * localP));
                    int col = spColor[i];
                    swipeParticleGlowPaint.setColor(Color.argb(alpha / 3, Color.red(col), Color.green(col), Color.blue(col)));
                    canvas.drawCircle(px, py, rad * 2.1f, swipeParticleGlowPaint);
                    swipeParticlePaint.setColor(Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col)));
                    canvas.drawCircle(px, py, rad, swipeParticlePaint);
                }
            }
        } else {
            canvas.save();
            canvas.rotate(discRotation, cx, cy);

            if (bitmap != null && !bitmap.isRecycled() && coverPaint.getShader() != null) {
                float scale = Math.max((coverR * 2f) / bitmap.getWidth(), (coverR * 2f) / bitmap.getHeight());
                float dx = cx - (bitmap.getWidth() * scale) / 2f;
                float dy = cy - (bitmap.getHeight() * scale) / 2f;
                matrix.reset();
                matrix.setScale(scale, scale);
                matrix.postTranslate(dx, dy);
                coverPaint.getShader().setLocalMatrix(matrix);
                canvas.drawCircle(cx, cy, coverR, coverPaint);
            } else {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.rgb(18, 14, 32));
                canvas.drawCircle(cx, cy, coverR, paint);
                ringPaint.setStrokeWidth(1.6f * dp);
                ringPaint.setColor(Color.argb(95, 148, 74, 255));
                canvas.drawCircle(cx, cy, coverR * 0.45f, ringPaint);
            }
            canvas.restore();
        }

        // V150 Specular glass rim highlight along cover perimeter (zero alloc)
        float rimR = coverR + 0.9f * dp;
        arcRect.set(cx - rimR, cy - rimR, cx + rimR, cy + rimR);
        haloRimPaint.setStrokeWidth(Math.max(1f, 1.0f * dp));
        if (isUnit00 && !emergencyMode) {
            haloRimPaint.setColor(Color.argb(115, 224, 242, 254));
            canvas.drawCircle(cx, cy, rimR, haloRimPaint);
        } else {
            // Subtle dark-glass separator ring keeps cover edge razor sharp against the glowing halo
            haloRimPaint.setColor(Color.argb(135, 8, 8, 14));
            canvas.drawCircle(cx, cy, rimR, haloRimPaint);
            float rimDrift = discRotation * 0.15f;
            haloRimPaint.setColor(emergencyMode
                    ? Color.argb(140, 255, 190, 190)
                    : (isUnit02 ? Color.argb(155, 255, 224, 196) : Color.argb(150, 232, 226, 255)));
            canvas.drawArc(arcRect, -58f + rimDrift, 38f, false, haloRimPaint);
            canvas.drawArc(arcRect, 122f + rimDrift, 30f, false, haloRimPaint);
        }

        ringPaint.setStrokeWidth(0.9f * dp);
        ringPaint.setColor(isUnit02 ? Color.argb(82, 255, 188, 168)
                : (isUnit00 ? Color.argb(90, 224, 242, 254) : Color.argb(82, 226, 216, 255)));
        canvas.drawCircle(cx, cy, coverR, ringPaint);

        // Expanding hexagonal AT-field sync pulse on play/pause/switch
        if (pulseProgress > 0.01f && pulseProgress < 0.99f) {
            float pr = outerR * (0.88f + pulseProgress * 0.42f);
            int pa = Math.round((1f - pulseProgress) * 185f);
            ringPaint.setStrokeWidth((2.2f - pulseProgress * 1.2f) * dp);
            ringPaint.setColor(emergencyMode
                    ? Color.argb(pa, 255, 78, 66)
                    : (isUnit02 ? Color.argb(pa, 255, 149, 0)
                    : (isUnit00 ? Color.argb(pa, 56, 189, 248) : Color.argb(pa, 57, 255, 20))));
            hexPulsePath.reset();
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(60 * i + 30);
                float hx = cx + (float) (pr * Math.cos(a));
                float hy = cy + (float) (pr * Math.sin(a));
                if (i == 0) hexPulsePath.moveTo(hx, hy);
                else hexPulsePath.lineTo(hx, hy);
            }
            hexPulsePath.close();
            canvas.drawPath(hexPulsePath, ringPaint);
        }

        // State-driven A.T. Field interaction renderer (zero GC, prebuilt Path, no BlurMaskFilter)
        if (atState != AT_IDLE) {
            int[] rgbRing = emergencyMode ? AT_COLORS_EMERGENCY : AT_COLORS_NORMAL;
            float farLeftTop = (float) Math.hypot(cx, cy);
            float farRightTop = (float) Math.hypot(w - cx, cy);
            float farLeftBottom = (float) Math.hypot(cx, h - cy);
            float farRightBottom = (float) Math.hypot(w - cx, h - cy);
            float farthestCorner = Math.max(Math.max(farLeftTop, farRightTop),
                    Math.max(farLeftBottom, farRightBottom));
            // Rotated regular octagon's minimum support radius is cos(22.5°) * circumradius.
            float maxExpand = farthestCorner / 0.9238795f + 12f * dp;
            boolean altHandled = false;
            if ((BuildConfig.HAS_CAR_LITE_MODE || minFrameIntervalMs >= 30L)
                    && (atState == AT_AUTO_DEPLOY || atState == AT_DEPLOYING
                    || atState == AT_RIPPLE || atState == AT_CONTRACTING)) {
                try {
                    if (bakedAtFieldCache == null) {
                        bakedAtFieldCache = new com.lclsound.player.theme.BakedAtFieldCache();
                    }
                    altHandled = bakedAtFieldCache.draw(
                            canvas, atFieldStyle, emergencyMode,
                            cx, cy, Math.max(coverR * 0.90f, 12f), maxExpand, atFieldProgress);
                } catch (Throwable t) {
                    android.util.Log.w("LCL-ATField", "Baked AT Field draw failed", t);
                    altHandled = false;
                }
            }
            if (!altHandled && atFieldStyle == PlaybackPrefs.AT_FIELD_STYLE_CLASSIC) {
                try {
                    if (classicAtRenderer == null) {
                        classicAtRenderer = new ClassicAtFieldRenderer();
                    }
                    classicAtRenderer.drawState(
                            canvas, atState, atFieldProgress, atChargeProgress,
                            cx, cy, coverR, outerR, maxExpand, bottomLimit,
                            dp, emergencyMode, "");
                    altHandled = true;
                } catch (Throwable t) {
                    android.util.Log.w("LCL-ATField", "AT Field vector renderer failed; falling back", t);
                    // Safe fallback to protected V138 ABSOLUTE BARRIER baseline
                    altHandled = false;
                }
            } else if (!altHandled && atFieldStyle == PlaybackPrefs.AT_FIELD_STYLE_BREACH) {
                try {
                    if (breachAtRenderer == null) {
                        breachAtRenderer = new BreachAtFieldRenderer();
                    }
                    breachAtRenderer.drawState(
                            canvas, atState, atFieldProgress, atChargeProgress,
                            cx, cy, coverR, outerR, maxExpand, bottomLimit,
                            dp, emergencyMode, "");
                    altHandled = true;
                } catch (Throwable t) {
                    android.util.Log.w("LCL-ATField", "AT Field vector renderer failed; falling back", t);
                    // Safe fallback to protected V138 ABSOLUTE BARRIER baseline
                    altHandled = false;
                }
            }
            if (!altHandled) {
            int rc0 = Color.red(rgbRing[0]), gc0 = Color.green(rgbRing[0]), bc0 = Color.blue(rgbRing[0]);
            int rc1 = Color.red(rgbRing[1]), gc1 = Color.green(rgbRing[1]), bc1 = Color.blue(rgbRing[1]);

            if (atState == AT_RIPPLE) {
                // 320ms 2-layer local ripple
                float p = atFieldProgress;
                for (int k = 0; k < 2; k++) {
                    float delay = k * 0.14f;
                    float local = (p - delay) / (1f - delay);
                    if (local <= 0f || local >= 1f) continue;
                    float octR = coverR * (1.02f + local * 0.34f);
                    float fade = 1f - local;
                    int alpha = Math.max(0, Math.min(230, Math.round(fade * fade * (k == 0 ? 230f : 160f))));
                    int rc = k == 0 ? rc0 : rc1;
                    int gc = k == 0 ? gc0 : gc1;
                    int bc = k == 0 ? bc0 : bc1;
                    canvas.save();
                    canvas.translate(cx, cy);
                    canvas.rotate(22.5f + (k == 0 ? local * 6f : -local * 5f));
                    canvas.scale(octR, octR);
                    atStrokePaint.setStrokeWidth(((k == 0 ? 2.6f : 1.5f) * dp) / octR);
                    atStrokePaint.setColor(Color.argb(alpha, rc, gc, bc));
                    canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                    canvas.restore();
                }
            } else if (atState == AT_ARMED) {
                // Static low-alpha armed halo (0 continuous animation, 0 periodic invalidate)
                float octR = coverR * 1.12f;
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate(22.5f);
                canvas.scale(octR, octR);
                atStrokePaint.setStrokeWidth((1.8f * dp) / octR);
                atStrokePaint.setColor(Color.argb(92, rc0, gc0, bc0));
                canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                float innerScale = Math.max(0.85f, (octR - 3.0f * dp) / octR);
                canvas.scale(innerScale, innerScale);
                atStrokePaint.setStrokeWidth((0.9f * dp) / (octR * innerScale));
                atStrokePaint.setColor(Color.argb(64, 255, 248, 224));
                canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                canvas.restore();
                // Subtle static hint text strictly outside the entire turntable frame (never covers cover/grooves)
                float hintY = cy + outerR + 24f * dp;
                if (hintY > bottomLimit - 2f * dp) {
                    hintY = cy - outerR - 14f * dp;
                }
                Paint.Align prevAlign = textPaint.getTextAlign();
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.setColor(Color.argb(150, 255, 232, 184));
                textPaint.setTextSize(Math.max(9.5f * dp, 10.5f * dp));
                // V202: HOLD prompt text removed per user request
                textPaint.setTextAlign(prevAlign);
            } else if (atState == AT_CHARGING || atState == AT_CONTRACTING) {
                // Monotonic-clock hold charge (0..1) or 220ms shrink back to ARMED
                float cp = atChargeProgress;
                float octR = coverR * (1.12f - (cp < 0.25f ? cp * 0.20f : 0.05f) + cp * 0.36f);
                float rotDeg = 22.5f + cp * 18f;
                int mainAlpha = Math.max(90, Math.min(248, Math.round(105f + cp * 143f)));
                int coreAlpha = Math.max(60, Math.min(235, Math.round(64f + cp * 171f)));
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate(rotDeg);
                canvas.scale(octR, octR);
                atFillPaint.setColor(Color.argb(Math.round(cp * 36f), rc0, gc0, bc0));
                canvas.drawPath(AT_UNIT_OCT_PATH, atFillPaint);
                atStrokePaint.setStrokeWidth(((2.0f + cp * 1.8f) * dp) / octR);
                atStrokePaint.setColor(Color.argb(mainAlpha, rc0, gc0, bc0));
                canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                float innerScale = Math.max(0.84f, (octR - 2.8f * dp) / octR);
                canvas.save();
                canvas.scale(innerScale, innerScale);
                atStrokePaint.setStrokeWidth(((0.95f + cp * 0.7f) * dp) / (octR * innerScale));
                atStrokePaint.setColor(Color.argb(coreAlpha, 255, 250, 228));
                canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                canvas.restore();
                // Corner highlight dots intensify with charge
                if (cp > 0.12f) {
                    float dotR = ((1.6f + cp * 1.6f) * dp) / octR;
                    atFillPaint.setColor(Color.argb(coreAlpha, 255, 252, 232));
                    for (int i = 0; i < 8; i++) {
                        canvas.drawCircle(AT_OCT_COS[i], AT_OCT_SIN[i], dotR, atFillPaint);
                    }
                }
                canvas.restore();
            } else if (atState == AT_AUTO_DEPLOY) {
                // Optional classic V133 4-layer track-switch AT Field deploy (zero GC, prebuilt Path, no BlurMaskFilter)
                float p = atFieldProgress;
                if (p < 0.16f) {
                    float flash = 1f - (p / 0.16f);
                    atFillPaint.setColor(Color.argb(Math.round(flash * 52f), 255, emergencyMode ? 210 : 244, emergencyMode ? 190 : 206));
                    canvas.drawCircle(cx, cy, coverR * (1.02f + p * 1.15f), atFillPaint);
                }
                final int ringCount = (minFrameIntervalMs >= 30L) ? 2 : 4;
                for (int k = 0; k < ringCount; k++) {
                    float delay = k * 0.08f;
                    float local = (p - delay) / (1f - delay);
                    if (local <= 0f || local >= 1f) continue;
                    float octR = coverR * 0.96f + local * (maxExpand - coverR * 0.72f);
                    float fade = 1f - local;
                    int baseRgb = rgbRing[k];
                    int rc = Color.red(baseRgb), gc = Color.green(baseRgb), bc = Color.blue(baseRgb);
                    int alpha = Math.max(0, Math.min(240, Math.round(fade * fade * (k == 0 ? 235f : 180f))));
                    float rot = 22.5f + (k % 2 == 0 ? local * 8f : -local * 6f);
                    canvas.save();
                    canvas.translate(cx, cy);
                    canvas.rotate(rot);
                    canvas.scale(octR, octR);
                    atStrokePaint.setStrokeWidth(((k == 0 ? 2.8f : 1.7f) * dp) / octR);
                    atStrokePaint.setColor(Color.argb(alpha, rc, gc, bc));
                    canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                    if (k == 0) {
                        float innerScale = Math.max(0.84f, (octR - 2.6f * dp) / octR);
                        canvas.scale(innerScale, innerScale);
                        atStrokePaint.setStrokeWidth((1.05f * dp) / (octR * innerScale));
                        atStrokePaint.setColor(Color.argb(Math.round(alpha * 0.92f), 255, 250, 228));
                        canvas.drawPath(AT_UNIT_OCT_PATH, atStrokePaint);
                    }
                    if (k < 2) {
                        float dotR = ((k == 0 ? 2.3f : 1.6f) * dp) / octR;
                        atFillPaint.setColor(Color.argb(alpha, 255, 252, 232));
                        for (int i = 0; i < 8; i++) {
                            canvas.drawCircle(AT_OCT_COS[i], AT_OCT_SIN[i], dotR, atFillPaint);
                        }
                    }
                    canvas.restore();
                }
            } else if (atState == AT_DEPLOYING) {
                // V137 ABSOLUTE BARRIER: core ignition → double shell → hex membrane → stable handoff.
                drawAtAbsoluteBarrier(canvas, w, h, cx, cy, coverR, maxExpand, atFieldProgress,
                        dp, rc0, gc0, bc0, rc1, gc1, bc1);
            }
            }
        }

        // SYNC badge removed to prevent overlapping adjacent panels
    }
}
