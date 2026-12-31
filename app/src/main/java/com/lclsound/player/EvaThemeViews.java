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

    public static final class MagiHudBackgroundView extends View {
        private final Paint bgPaint = new Paint();
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF tempRect = new RectF();
        private final float dp;

        private Bitmap localHexGlow;
        private int cachedGlowSize = 0;
        private Bitmap ambientBlurBitmap;
        private int hudRingStyle = 0;
        private final RectF topBadgeRect = new RectF();
        private final Paint topBadgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint topBadgeStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public void setRingStyle(int style) {
            int clamped = (style >= 0 && style <= 3) ? style : 0;
            if (this.hudRingStyle != clamped) {
                this.hudRingStyle = clamped;
                invalidate();
            }
        }
        private Bitmap unit01LogoBitmap;
        private boolean unit01LogoTried = false;
        private Bitmap unit02LogoBitmap;
        private boolean unit02LogoTried = false;
        private Bitmap unit00LogoBitmap;
        private final Path hexPath = new Path();
        private boolean unit00LogoTried = false;
        private final Paint unit01LogoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF unit01LogoDst = new RectF();
        private boolean ambientBlurEnabled = true;
        private boolean carLiteMode = false;
        private long lastAmbientFadeFrameMs = 0L;
        public void setCarLiteMode(boolean enabled) {
            this.carLiteMode = enabled;
        }
        private int ambientAccentColor = COLOR_PURPLE;
        private int safeTop = 0;
        private int safeBottom = 0;
        private int safeLeft = 0;
        private int safeRight = 0;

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
        private final Paint blurPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Rect blurDstRect = new Rect();
        private final Paint washPaint = new Paint();
        // Dedicated opaque paint for the bottom shader. Do not reuse washPaint:
        // its alpha is intentionally reduced for the ambient wash overlay.
        private final Paint bottomScrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private LinearGradient bottomScrimShader;
        private float bottomScrimCachedH = -1f;
        private boolean emergencyMode = false;
        private boolean hideMidDivider = false;
        private float overrideDockTop = -1f;
        private float overrideDockBottom = -1f;

        public void setDockBounds(float top, float bottom) {
            if (Math.abs(this.overrideDockTop - top) > 0.5f || Math.abs(this.overrideDockBottom - bottom) > 0.5f) {
                this.overrideDockTop = top;
                this.overrideDockBottom = bottom;
                invalidate();
            }
        }
        private int themeMode = THEME_UNIT_00;
        private float emergencyPulse = 0f;
        private float hazardShift = 0f;
        private boolean animationsEnabled = true;
        private ValueAnimator emergencyAnimator;
        private long lastEmergencyDrawMs = 0L;
        private ValueAnimator flashAnimator;
        private float flashProgress = 0f;
        private boolean flashEnteringCombat = true;
        private final Path flashPath = new Path();
        private final Path flashSegPath = new Path();
        private final PathMeasure flashMeasure = new PathMeasure();
        private final Paint flashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public MagiHudBackgroundView(Context context) {
            super(context);
            dp = context.getResources().getDisplayMetrics().density;
            linePaint.setStyle(Paint.Style.STROKE);
            flashPaint.setStyle(Paint.Style.STROKE);
            flashPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        public void setThemeMode(int mode) {
            if (this.themeMode != mode) {
                this.themeMode = mode;
                if (mode != THEME_UNIT_00) {
                    releaseLocalHexGlow();
                }
                invalidate();
            }
        }

        public void releaseLocalHexGlow() {
            if (localHexGlow != null && !localHexGlow.isRecycled()) {
                localHexGlow.recycle();
            }
            localHexGlow = null;
            cachedGlowSize = 0;
        }

        public void setAmbientBlurEnabled(boolean enabled) {
            if (this.ambientBlurEnabled != enabled) {
                this.ambientBlurEnabled = enabled;
                syncAmbientAuraAnimator();
                invalidate();
            }
        }

        public void setAmbientStyle(int style) {
            int clamped = (style >= 0 && style <= 2) ? style : AMBIENT_STYLE_BLUR;
            if (this.ambientStyle != clamped) {
                this.ambientStyle = clamped;
                syncAmbientAuraAnimator();
                invalidate();
            }
        }

        private void syncAmbientAuraAnimator() {
            boolean shouldRun = ambientBlurEnabled && animationsEnabled
                    && ambientStyle != AMBIENT_STYLE_BLUR && isShown();
            if (shouldRun) {
                if (ambientAuraAnimator == null) {
                    ambientAuraAnimator = ValueAnimator.ofFloat(0f, 1f);
                    ambientAuraAnimator.setDuration(8000L);
                    ambientAuraAnimator.setRepeatCount(ValueAnimator.INFINITE);
                    ambientAuraAnimator.setRepeatMode(ValueAnimator.RESTART);
                    ambientAuraAnimator.setInterpolator(new LinearInterpolator());
                    ambientAuraAnimator.addUpdateListener(anim -> {
                        long nowMs = android.os.SystemClock.elapsedRealtime();
                        if (lastAmbientFrameMs != 0L && (nowMs - lastAmbientFrameMs < AMBIENT_MIN_FRAME_MS)) {
                            return;
                        }
                        lastAmbientFrameMs = nowMs;
                        ambientPhase = (Float) anim.getAnimatedValue();
                        invalidate();
                    });
                } else {
                    ambientAuraAnimator.setDuration(8000L);
                }
                if (!ambientAuraAnimator.isStarted()) ambientAuraAnimator.start();
            } else if (ambientAuraAnimator != null) {
                ambientAuraAnimator.cancel();
            }
        }

        public static final int AMBIENT_STYLE_BLUR = 0;
        public static final int AMBIENT_STYLE_AURORA = 1;
        public static final int AMBIENT_STYLE_TACTICAL = 2;

        private static final class CachedBlur {
            final Bitmap bitmap;
            final int accent;
            final int secondary;
            CachedBlur(Bitmap bitmap, int accent, int secondary) {
                this.bitmap = bitmap;
                this.accent = accent;
                this.secondary = secondary;
            }
        }

        private static final int AMBIENT_BLUR_SIZE = BuildConfig.HAS_CAR_LITE_MODE ? 32 : 64;
        private static final int AMBIENT_CACHE_MAX = 12;
        private static final long AMBIENT_CROSSFADE_MS = 750L;
        private static final long AMBIENT_MIN_FRAME_MS = 33L; // ~30fps cap for smooth low-cost backdrop motion

        private int ambientStyle = AMBIENT_STYLE_TACTICAL;
        private int ambientSecondaryColor = COLOR_GREEN;
        private int prevAmbientAccentColor = COLOR_PURPLE;
        private int prevAmbientSecondaryColor = COLOR_GREEN;
        private Bitmap prevAmbientBlurBitmap;
        private float ambientFadeProgress = 1f;
        private float ambientPhase = 0f;
        private long lastAmbientFrameMs = 0L;
        private ValueAnimator ambientFadeAnimator;
        private ValueAnimator ambientAuraAnimator;
        private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Cached static shaders to eliminate per-frame allocations on Tactical Grid & Blur vignette
        private LinearGradient cachedTacBgShader;
        private RadialGradient cachedTacGlowAShader;
        private RadialGradient cachedTacGlowBShader;
        private RadialGradient cachedBlurVignetteShader;
        private float cachedShaderW = -1f, cachedShaderH = -1f;
        private int cachedShaderA = 0, cachedShaderB = 0;
        private int ambientBlurGen = 0;

        private final java.util.LinkedHashMap<Integer, CachedBlur> ambientBlurCache =
                new java.util.LinkedHashMap<Integer, CachedBlur>(AMBIENT_CACHE_MAX + 2, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(java.util.Map.Entry<Integer, CachedBlur> eldest) {
                        return size() > AMBIENT_CACHE_MAX;
                    }
                };
        private final java.util.LinkedHashMap<String, CachedBlur> ambientPathCache =
                new java.util.LinkedHashMap<String, CachedBlur>(AMBIENT_CACHE_MAX + 2, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(java.util.Map.Entry<String, CachedBlur> eldest) {
                        return size() > AMBIENT_CACHE_MAX;
                    }
                };

        private static final java.util.concurrent.ExecutorService BLUR_EXEC =
                java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "lcl-ambient-blur");
                    t.setDaemon(true);
                    return t;
                });

        public void releaseAmbientBlur() {
            if (ambientFadeAnimator != null) {
                ambientFadeAnimator.cancel();
                ambientFadeAnimator = null;
            }
            if (ambientAuraAnimator != null) {
                ambientAuraAnimator.cancel();
            }
            prevAmbientBlurBitmap = null;
            ambientBlurBitmap = null;
            ambientFadeProgress = 1f;
        }

        public int getAmbientAccentColor() {
            return ambientAccentColor;
        }

        public boolean hasActiveAmbientBlur() {
            return ambientBlurEnabled && (ambientStyle != AMBIENT_STYLE_BLUR
                    || (ambientBlurBitmap != null && !ambientBlurBitmap.isRecycled()));
        }

        private void applyAmbientBlurResult(Bitmap next, int nextAccent, int nextSecondary) {
            if (ambientFadeAnimator != null) {
                ambientFadeAnimator.cancel();
                ambientFadeAnimator = null;
            }
            if (!carLiteMode && animationsEnabled && ambientBlurEnabled
                    && (ambientBlurBitmap != null || ambientStyle != AMBIENT_STYLE_BLUR)
                    && ambientBlurBitmap != next) {
                prevAmbientBlurBitmap = ambientBlurBitmap;
                prevAmbientAccentColor = ambientAccentColor;
                prevAmbientSecondaryColor = ambientSecondaryColor;
                ambientBlurBitmap = next;
                ambientAccentColor = nextAccent;
                ambientSecondaryColor = nextSecondary;
                ambientFadeProgress = 0f;
                lastAmbientFadeFrameMs = 0L;
                ambientFadeAnimator = ValueAnimator.ofFloat(0f, 1f);
                ambientFadeAnimator.setDuration(AMBIENT_CROSSFADE_MS);
                ambientFadeAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
                ambientFadeAnimator.addUpdateListener(anim -> {
                    float v = (Float) anim.getAnimatedValue();
                    if (v >= 0.995f) {
                        ambientFadeProgress = 1f;
                        prevAmbientBlurBitmap = null;
                        invalidate();
                        return;
                    }
                    long nowMs = android.os.SystemClock.elapsedRealtime();
                    if (lastAmbientFadeFrameMs != 0L && (nowMs - lastAmbientFadeFrameMs < AMBIENT_MIN_FRAME_MS)) {
                        return;
                    }
                    lastAmbientFadeFrameMs = nowMs;
                    ambientFadeProgress = v;
                    invalidate();
                });
                ambientFadeAnimator.start();
            } else {
                prevAmbientBlurBitmap = null;
                ambientBlurBitmap = next;
                ambientAccentColor = nextAccent;
                ambientSecondaryColor = nextSecondary;
                ambientFadeProgress = 1f;
                invalidate();
            }
        }

        private CachedBlur computeAmbientBlurSync(Bitmap src) {
            final int sz = AMBIENT_BLUR_SIZE;
            if (src == null || src.isRecycled()) return null;
            Bitmap small = Bitmap.createScaledBitmap(src, sz, sz, true);
            int[] px = new int[sz * sz];
            int[] tmp = new int[sz * sz];
            small.getPixels(px, 0, sz, 0, 0, sz, sz);
            if (small != src) small.recycle();
            for (int pass = 0; pass < 2; pass++) {
                for (int y = 0; y < sz; y++) {
                    int row = y * sz;
                    for (int x = 0; x < sz; x++) {
                        int rs = 0, gs = 0, bs = 0, cnt = 0;
                        for (int k = -2; k <= 2; k++) {
                            int nx = x + k;
                            if (nx >= 0 && nx < sz) {
                                int c = px[row + nx];
                                rs += (c >> 16) & 0xFF;
                                gs += (c >> 8) & 0xFF;
                                bs += c & 0xFF;
                                cnt++;
                            }
                        }
                        tmp[row + x] = 0xFF000000 | ((rs / cnt) << 16) | ((gs / cnt) << 8) | (bs / cnt);
                    }
                }
                for (int x = 0; x < sz; x++) {
                    for (int y = 0; y < sz; y++) {
                        int rs = 0, gs = 0, bs = 0, cnt = 0;
                        for (int k = -2; k <= 2; k++) {
                            int ny = y + k;
                            if (ny >= 0 && ny < sz) {
                                int c = tmp[ny * sz + x];
                                rs += (c >> 16) & 0xFF;
                                gs += (c >> 8) & 0xFF;
                                bs += c & 0xFF;
                                cnt++;
                            }
                        }
                        px[y * sz + x] = 0xFF000000 | ((rs / cnt) << 16) | ((gs / cnt) << 8) | (bs / cnt);
                    }
                }
            }
            Bitmap blurred = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            blurred.setPixels(px, 0, sz, 0, 0, sz, sz);
            float[] hsv = new float[3];
            double rSum = 0, gSum = 0, bSum = 0, wSum = 0;
            double rTop = 0, gTop = 0, bTop = 0, wTop = 0;
            double rBot = 0, gBot = 0, bBot = 0, wBot = 0;
            int half = px.length / 2;
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                Color.colorToHSV(c, hsv);
                float s = hsv[1], v = hsv[2];
                if (s < 0.14f || v < 0.18f || v > 0.96f) continue;
                double wgt = s * (1.0 - Math.abs(v - 0.58));
                int rr = (c >> 16) & 0xFF, gg = (c >> 8) & 0xFF, bb = c & 0xFF;
                rSum += rr * wgt; gSum += gg * wgt; bSum += bb * wgt; wSum += wgt;
                if (i < half) {
                    rTop += rr * wgt; gTop += gg * wgt; bTop += bb * wgt; wTop += wgt;
                } else {
                    rBot += rr * wgt; gBot += gg * wgt; bBot += bb * wgt; wBot += wgt;
                }
            }
            int nextAccent;
            if (wSum > 0.5) {
                int avg = Color.rgb((int) (rSum / wSum), (int) (gSum / wSum), (int) (bSum / wSum));
                Color.colorToHSV(avg, hsv);
                hsv[1] = Math.max(0.38f, Math.min(0.68f, hsv[1]));
                hsv[2] = Math.max(0.62f, Math.min(0.88f, hsv[2]));
                nextAccent = Color.HSVToColor(hsv);
            } else {
                nextAccent = COLOR_PURPLE;
            }
            int nextSecondary;
            if (wBot > 0.4) {
                int avgB = Color.rgb((int) (rBot / wBot), (int) (gBot / wBot), (int) (bBot / wBot));
                Color.colorToHSV(avgB, hsv);
                if (wTop > 0.4) {
                    float[] hsvT = new float[3];
                    Color.colorToHSV(Color.rgb((int) (rTop / wTop), (int) (gTop / wTop), (int) (bTop / wTop)), hsvT);
                    if (Math.abs(hsv[0] - hsvT[0]) < 24f) hsv[0] = (hsv[0] + 52f) % 360f;
                }
                hsv[1] = Math.max(0.42f, Math.min(0.75f, hsv[1]));
                hsv[2] = Math.max(0.55f, Math.min(0.82f, hsv[2]));
                nextSecondary = Color.HSVToColor(hsv);
            } else {
                Color.colorToHSV(nextAccent, hsv);
                hsv[0] = (hsv[0] + 55f) % 360f;
                hsv[1] = Math.max(0.42f, Math.min(0.72f, hsv[1]));
                hsv[2] = Math.max(0.52f, Math.min(0.78f, hsv[2]));
                nextSecondary = Color.HSVToColor(hsv);
            }
            return new CachedBlur(blurred, nextAccent, nextSecondary);
        }

        /** Background prefetch: computes only the 32x32 blur + dual accent colors (~4 KB) for the upcoming track. */
        public void prefetchAmbientBlurForPath(final String trackPath) {
            if (!ambientBlurEnabled || trackPath == null || trackPath.isEmpty()) return;
            synchronized (ambientPathCache) {
                CachedBlur existing = ambientPathCache.get(trackPath);
                if (existing != null && existing.bitmap != null && !existing.bitmap.isRecycled()) return;
            }
            BLUR_EXEC.execute(() -> {
                android.media.MediaMetadataRetriever mmr = null;
                Bitmap decoded = null;
                try {
                    mmr = new android.media.MediaMetadataRetriever();
                    mmr.setDataSource(trackPath);
                    byte[] art = mmr.getEmbeddedPicture();
                    if (art == null || art.length == 0) return;
                    android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
                    opts.inJustDecodeBounds = true;
                    android.graphics.BitmapFactory.decodeByteArray(art, 0, art.length, opts);
                    int sample = 1;
                    while (opts.outWidth / sample > 128 || opts.outHeight / sample > 128) sample *= 2;
                    opts.inJustDecodeBounds = false;
                    opts.inSampleSize = sample;
                    decoded = android.graphics.BitmapFactory.decodeByteArray(art, 0, art.length, opts);
                    if (decoded == null) return;
                    CachedBlur computed = computeAmbientBlurSync(decoded);
                    if (computed != null) {
                        synchronized (ambientPathCache) {
                            ambientPathCache.put(trackPath, computed);
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (decoded != null && !decoded.isRecycled()) decoded.recycle();
                    if (mmr != null) {
                        try { mmr.release(); } catch (Throwable ignored) {}
                    }
                }
            });
        }

        public void setAmbientBlurSource(Bitmap src) {
            setAmbientBlurSource(src, null);
        }

        /** Downscales cover to 32x32, hits path/bitmap LRU caches in 0ms when prefetched, and crossfades smoothly. */
        public void setAmbientBlurSource(Bitmap src, final String trackPath) {
            if (src == null || src.isRecycled()) {
                ++ambientBlurGen;
                ambientAccentColor = COLOR_PURPLE;
                releaseAmbientBlur();
                invalidate();
                return;
            }
            final int gen = ++ambientBlurGen;
            if (trackPath != null && !trackPath.isEmpty()) {
                CachedBlur pathHit;
                synchronized (ambientPathCache) {
                    pathHit = ambientPathCache.get(trackPath);
                }
                if (pathHit != null && pathHit.bitmap != null && !pathHit.bitmap.isRecycled()) {
                    applyAmbientBlurResult(pathHit.bitmap, pathHit.accent, pathHit.secondary);
                    return;
                }
            }
            final int cacheKey = src.getGenerationId();
            final CachedBlur hit;
            synchronized (ambientBlurCache) {
                hit = ambientBlurCache.get(cacheKey);
            }
            if (hit != null && hit.bitmap != null && !hit.bitmap.isRecycled()) {
                applyAmbientBlurResult(hit.bitmap, hit.accent, hit.secondary);
                return;
            }
            BLUR_EXEC.execute(() -> {
                try {
                    CachedBlur computed = computeAmbientBlurSync(src);
                    if (computed == null) return;
                    synchronized (ambientBlurCache) {
                        ambientBlurCache.put(cacheKey, computed);
                    }
                    if (trackPath != null && !trackPath.isEmpty()) {
                        synchronized (ambientPathCache) {
                            ambientPathCache.put(trackPath, computed);
                        }
                    }
                    post(() -> {
                        if (gen != ambientBlurGen) return;
                        applyAmbientBlurResult(computed.bitmap, computed.accent, computed.secondary);
                    });
                } catch (Throwable ignored) {}
            });
        }

        private void drawAmbientBitmap(Canvas canvas, Bitmap bmp, float w, float h, int alpha) {
            if (bmp == null || bmp.isRecycled() || alpha <= 0) return;
            int bw = bmp.getWidth();
            int bh = bmp.getHeight();
            float scale = Math.max(w / bw, h / bh);
            float dw = bw * scale;
            float dh = bh * scale;
            int left = Math.round((w - dw) * 0.5f);
            int top = Math.round((h - dh) * 0.5f);
            blurDstRect.set(left, top, Math.round(left + dw), Math.round(top + dh));
            blurPaint.setDither(true);
            blurPaint.setFilterBitmap(true);
            blurPaint.setAlpha(alpha);
            canvas.drawBitmap(bmp, null, blurDstRect, blurPaint);
        }

        private static int blendColors(int c1, int c2, float t) {
            float u = 1f - t;
            return Color.rgb(
                    Math.round(Color.red(c1) * u + Color.red(c2) * t),
                    Math.round(Color.green(c1) * u + Color.green(c2) * t),
                    Math.round(Color.blue(c1) * u + Color.blue(c2) * t));
        }

        private void drawAmbientBackdrop(Canvas canvas, float w, float h) {
            if (!ambientBlurEnabled) return;
            int activeA = (ambientFadeProgress < 1f)
                    ? blendColors(prevAmbientAccentColor, ambientAccentColor, ambientFadeProgress)
                    : ambientAccentColor;
            int activeB = (ambientFadeProgress < 1f)
                    ? blendColors(prevAmbientSecondaryColor, ambientSecondaryColor, ambientFadeProgress)
                    : ambientSecondaryColor;

            if (ambientStyle == AMBIENT_STYLE_AURORA) {
                double ang = ambientPhase * Math.PI * 2.0;
                float minD = Math.min(w, h);
                // Slightly boost saturation & value so dark/muted covers still produce unmistakable aurora glow
                float[] ahsv = new float[3];
                Color.colorToHSV(activeA, ahsv);
                ahsv[1] = Math.max(0.55f, Math.min(0.88f, ahsv[1] * 1.18f));
                ahsv[2] = Math.max(0.76f, Math.min(0.96f, ahsv[2] * 1.15f));
                int glowA = Color.HSVToColor(ahsv);
                Color.colorToHSV(activeB, ahsv);
                ahsv[1] = Math.max(0.55f, Math.min(0.88f, ahsv[1] * 1.18f));
                ahsv[2] = Math.max(0.72f, Math.min(0.94f, ahsv[2] * 1.15f));
                int glowB = Color.HSVToColor(ahsv);
                int glowC = blendColors(glowA, glowB, 0.52f);

                int darkBase = blendColors(COLOR_BG_OLED, glowA, 0.26f);
                canvas.drawColor(darkBase);

                // Wider orbits for visibly fluid motion
                float c1x = w * (0.28f + 0.24f * (float) Math.sin(ang));
                float c1y = h * (0.24f + 0.16f * (float) Math.cos(ang));
                float c2x = w * (0.72f + 0.22f * (float) Math.cos(ang + 1.3));
                float c2y = h * (0.54f + 0.16f * (float) Math.sin(ang + 0.8));
                float c3x = w * (0.50f + 0.26f * (float) Math.sin(ang + 2.5));
                float c3y = h * (0.38f + 0.18f * (float) Math.cos(ang * 2.0 + 1.9));

                float r1 = minD * 1.08f;
                auraPaint.setShader(new RadialGradient(c1x, c1y, r1,
                        new int[]{
                                Color.argb(215, Color.red(glowA), Color.green(glowA), Color.blue(glowA)),
                                Color.argb(118, Color.red(glowA), Color.green(glowA), Color.blue(glowA)),
                                Color.argb(0, Color.red(glowA), Color.green(glowA), Color.blue(glowA))
                        },
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, auraPaint);

                float r2 = minD * 1.02f;
                auraPaint.setShader(new RadialGradient(c2x, c2y, r2,
                        new int[]{
                                Color.argb(198, Color.red(glowB), Color.green(glowB), Color.blue(glowB)),
                                Color.argb(104, Color.red(glowB), Color.green(glowB), Color.blue(glowB)),
                                Color.argb(0, Color.red(glowB), Color.green(glowB), Color.blue(glowB))
                        },
                        new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, auraPaint);

                float r3 = minD * 0.88f;
                auraPaint.setShader(new RadialGradient(c3x, c3y, r3,
                        new int[]{
                                Color.argb(150, Color.red(glowC), Color.green(glowC), Color.blue(glowC)),
                                Color.argb(72, Color.red(glowC), Color.green(glowC), Color.blue(glowC)),
                                Color.argb(0, Color.red(glowC), Color.green(glowC), Color.blue(glowC))
                        },
                        new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, auraPaint);

                // Gentle dark edge vignette so foreground lyrics stay sharp & readable
                auraPaint.setShader(new RadialGradient(w * 0.5f, h * 0.44f, Math.max(w, h) * 0.82f,
                        Color.TRANSPARENT, Color.argb(128, 0, 0, 0), Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, auraPaint);
                auraPaint.setShader(null);
            } else if (ambientStyle == AMBIENT_STYLE_TACTICAL) {
                float minD = Math.min(w, h);
                if (cachedTacBgShader == null || Math.abs(cachedShaderW - w) > 0.5f || Math.abs(cachedShaderH - h) > 0.5f
                        || cachedShaderA != activeA || cachedShaderB != activeB) {
                    cachedShaderW = w;
                    cachedShaderH = h;
                    cachedShaderA = activeA;
                    cachedShaderB = activeB;
                    int darkTop = blendColors(COLOR_BG_OLED, activeA, 0.28f);
                    int darkBot = blendColors(COLOR_BG_OLED, activeB, 0.16f);
                    cachedTacBgShader = new LinearGradient(0, 0, w, h, darkTop, darkBot, Shader.TileMode.CLAMP);
                    cachedTacGlowAShader = new RadialGradient(w * 0.24f, h * 0.24f, minD * 0.82f,
                            Color.argb(122, Color.red(activeA), Color.green(activeA), Color.blue(activeA)),
                            Color.TRANSPARENT, Shader.TileMode.CLAMP);
                    cachedTacGlowBShader = new RadialGradient(w * 0.78f, h * 0.58f, minD * 0.76f,
                            Color.argb(96, Color.red(activeB), Color.green(activeB), Color.blue(activeB)),
                            Color.TRANSPARENT, Shader.TileMode.CLAMP);
                }
                auraPaint.setShader(cachedTacBgShader);
                canvas.drawRect(0, 0, w, h, auraPaint);
                auraPaint.setShader(cachedTacGlowAShader);
                canvas.drawRect(0, 0, w, h, auraPaint);
                auraPaint.setShader(cachedTacGlowBShader);
                canvas.drawRect(0, 0, w, h, auraPaint);
                auraPaint.setShader(null);

                // Dual-layer MAGI coordinate grid driven by UiThemeSpec 2.0 restraint tokens
                UiThemeSpec ds = UiThemeSpec.of(themeMode);
                float strokeK = ds.tacStrokeScale;
                float step = Math.max(42f, minD / 10f);
                gridLinePaint.setStyle(Paint.Style.STROKE);
                int idxX = 0;
                for (float gx = 0; gx <= w; gx += step, idxX++) {
                    boolean major = (idxX % 2 == 0);
                    gridLinePaint.setStrokeWidth((major ? 1.25f : 0.8f) * strokeK);
                    gridLinePaint.setColor(Color.argb(major ? ds.tacGridMajorAlpha : ds.tacGridMinorAlpha,
                            Color.red(activeA), Color.green(activeA), Color.blue(activeA)));
                    canvas.drawLine(gx, 0, gx, h, gridLinePaint);
                }
                int idxY = 0;
                for (float gy = 0; gy <= h; gy += step, idxY++) {
                    boolean major = (idxY % 2 == 0);
                    gridLinePaint.setStrokeWidth((major ? 1.25f : 0.8f) * strokeK);
                    gridLinePaint.setColor(Color.argb(major ? ds.tacGridMajorAlpha : ds.tacGridMinorAlpha,
                            Color.red(activeA), Color.green(activeA), Color.blue(activeA)));
                    canvas.drawLine(0, gy, w, gy, gridLinePaint);
                }
                // Restrained crosshair ticks on major intersections
                gridLinePaint.setStrokeWidth(1.3f * strokeK);
                gridLinePaint.setColor(Color.argb(ds.tacCrosshairAlpha, Color.red(activeB), Color.green(activeB), Color.blue(activeB)));
                float tick = 5.5f;
                for (float gx = step * 2f; gx < w; gx += step * 2f) {
                    for (float gy = step * 2f; gy < h * 0.84f; gy += step * 2f) {
                        canvas.drawLine(gx - tick, gy, gx + tick, gy, gridLinePaint);
                        canvas.drawLine(gx, gy - tick, gx, gy + tick, gridLinePaint);
                    }
                }
                // Subtle pulsing central radar ring aligned with the disc center (yields focus to vinyl)
                float pulse = 0.5f + 0.5f * (float) Math.sin(ambientPhase * Math.PI * 2.0);
                float ringCy = (h > w) ? h * 0.255f : h * 0.42f;
                float ringR = minD * (0.39f + 0.016f * pulse * ds.energyPulseScale);
                gridLinePaint.setStrokeWidth(1.1f * strokeK);
                gridLinePaint.setColor(Color.argb(Math.round(ds.tacRadarBaseAlpha + ds.tacRadarPulseAlpha * pulse),
                        Color.red(activeA), Color.green(activeA), Color.blue(activeA)));
                canvas.drawCircle(w * 0.5f, ringCy, ringR, gridLinePaint);
                gridLinePaint.setColor(Color.argb(Math.round((ds.tacRadarBaseAlpha * 0.7f) + (ds.tacRadarPulseAlpha * 0.65f) * (1f - pulse)),
                        Color.red(activeB), Color.green(activeB), Color.blue(activeB)));
                canvas.drawCircle(w * 0.5f, ringCy, ringR * 1.18f, gridLinePaint);

                // Minimal corner L-brackets (shifted clear of the top status bar on portrait phones)
                float padX = Math.max(14f, minD * 0.035f);
                float padTop = (h > w) ? Math.max(padX, h * 0.052f) : padX;
                float br = Math.max(18f, minD * 0.045f);
                gridLinePaint.setStrokeWidth(1.5f * strokeK);
                gridLinePaint.setColor(Color.argb(ds.tacCornerAlpha, Color.red(activeA), Color.green(activeA), Color.blue(activeA)));
                canvas.drawLine(padX, padTop, padX + br, padTop, gridLinePaint);
                canvas.drawLine(padX, padTop, padX, padTop + br, gridLinePaint);
                canvas.drawLine(w - padX, padTop, w - padX - br, padTop, gridLinePaint);
                canvas.drawLine(w - padX, padTop, w - padX, padTop + br, gridLinePaint);

                // Sleek translucent sweeping scanline trail + crisp hairline leading edge
                float scanY = h * ambientPhase;
                float bandH = Math.max(58f, h * 0.085f);
                auraPaint.setShader(new LinearGradient(0, scanY - bandH, 0, scanY,
                        new int[]{
                                Color.TRANSPARENT,
                                Color.argb(14, Color.red(activeA), Color.green(activeA), Color.blue(activeA)),
                                Color.argb(34, Color.red(activeA), Color.green(activeA), Color.blue(activeA))
                        },
                        new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, Math.max(0f, scanY - bandH), w, Math.min(h, scanY), auraPaint);
                auraPaint.setShader(null);
                gridLinePaint.setStrokeWidth(1.4f);
                gridLinePaint.setColor(Color.argb(76, Color.red(activeA), Color.green(activeA), Color.blue(activeA)));
                canvas.drawLine(0, scanY, w, scanY, gridLinePaint);
            } else {
                if (ambientBlurBitmap == null || ambientBlurBitmap.isRecycled()) return;
                if (ambientFadeProgress < 1f && prevAmbientBlurBitmap != null && !prevAmbientBlurBitmap.isRecycled()) {
                    int prevAlpha = Math.round(155 * (1f - ambientFadeProgress));
                    int nextAlpha = Math.round(155 * ambientFadeProgress);
                    drawAmbientBitmap(canvas, prevAmbientBlurBitmap, w, h, prevAlpha);
                    drawAmbientBitmap(canvas, ambientBlurBitmap, w, h, nextAlpha);
                } else {
                    drawAmbientBitmap(canvas, ambientBlurBitmap, w, h, 155);
                }
                washPaint.setColor(Color.argb(56, 4, 4, 8));
                canvas.drawRect(0, 0, w, h, washPaint);
                // Subtle cinematic radial vignette for deeper contrast behind lyrics (cached per viewport)
                if (cachedBlurVignetteShader == null || Math.abs(cachedShaderW - w) > 0.5f || Math.abs(cachedShaderH - h) > 0.5f) {
                    cachedShaderW = w;
                    cachedShaderH = h;
                    cachedBlurVignetteShader = new RadialGradient(w * 0.5f, h * 0.44f, Math.max(w, h) * 0.74f,
                            Color.TRANSPARENT, Color.argb(115, 0, 0, 0), Shader.TileMode.CLAMP);
                }
                auraPaint.setShader(cachedBlurVignetteShader);
                canvas.drawRect(0, 0, w, h, auraPaint);
                auraPaint.setShader(null);
            }
            // Smooth multi-stop bottom scrim from 78% height, reaching 100% opaque COLOR_BG_OLED
            // by 94% height so the entire system nav / gesture-bar zone sits on uniform OLED black.
            float scrimTop = h * 0.78f;
            if (bottomScrimShader == null || Math.abs(bottomScrimCachedH - h) > 0.5f) {
                bottomScrimCachedH = h;
                int br = Color.red(COLOR_BG_OLED);
                int bg = Color.green(COLOR_BG_OLED);
                int bb = Color.blue(COLOR_BG_OLED);
                bottomScrimShader = new LinearGradient(
                        0, scrimTop, 0, h,
                        new int[]{
                                Color.argb(0, br, bg, bb),
                                Color.argb(115, br, bg, bb),
                                Color.argb(225, br, bg, bb),
                                COLOR_BG_OLED,
                                COLOR_BG_OLED
                        },
                        new float[]{0f, 0.32f, 0.60f, 0.73f, 1f},
                        Shader.TileMode.CLAMP);
            }
            // Shader alpha is multiplied by Paint alpha. washPaint was set to
            // alpha 56 for the ambient wash above, so reusing it would make even
            // the nominally opaque final shader stops translucent.
            bottomScrimPaint.setAlpha(255);
            bottomScrimPaint.setColor(Color.WHITE);
            bottomScrimPaint.setShader(bottomScrimShader);
            canvas.drawRect(0, scrimTop, w, h, bottomScrimPaint);
            bottomScrimPaint.setShader(null);
        }

        public void setAnimationsEnabled(boolean enabled) {
            this.animationsEnabled = enabled;
            if (!enabled && ambientFadeAnimator != null) {
                ambientFadeAnimator.cancel();
                ambientFadeAnimator = null;
                ambientFadeProgress = 1f;
                prevAmbientBlurBitmap = null;
            }
            syncAmbientAuraAnimator();
            updateEmergencyAnimator();
        }

        public void setEmergencyMode(boolean emergency) {
            if (this.emergencyMode != emergency) {
                this.emergencyMode = emergency;
                updateEmergencyAnimator();
                invalidate();
            }
        }

        public void setHideMidDivider(boolean hide) {
            if (this.hideMidDivider != hide) {
                this.hideMidDivider = hide;
                invalidate();
            }
        }

        private void updateEmergencyAnimator() {
            if (emergencyMode && animationsEnabled) {
                if (emergencyAnimator == null) {
                    emergencyAnimator = ValueAnimator.ofFloat(0f, 1f);
                    emergencyAnimator.setDuration(1800);
                    emergencyAnimator.setRepeatCount(ValueAnimator.INFINITE);
                    emergencyAnimator.setInterpolator(new LinearInterpolator());
                    emergencyAnimator.addUpdateListener(anim -> {
                        long now = android.os.SystemClock.uptimeMillis();
                        if (now - lastEmergencyDrawMs < 42L) return;
                        lastEmergencyDrawMs = now;
                        float v = (Float) anim.getAnimatedValue();
                        hazardShift = v;
                        emergencyPulse = 0.5f + 0.5f * (float) Math.sin(v * Math.PI * 2.0);
                        invalidate();
                    });
                }
                if (!emergencyAnimator.isRunning()) emergencyAnimator.start();
            } else {
                if (emergencyAnimator != null) emergencyAnimator.cancel();
                emergencyPulse = 0f;
                hazardShift = 0f;
            }
        }

        public void triggerCombatFlash(boolean enteringCombat) {
            if (!animationsEnabled) return;
            this.flashEnteringCombat = enteringCombat;
            if (flashAnimator != null) flashAnimator.cancel();
            flashAnimator = ValueAnimator.ofFloat(0f, 1f);
            flashAnimator.setDuration(650);
            flashAnimator.setInterpolator(new LinearInterpolator());
            flashAnimator.addUpdateListener(anim -> {
                flashProgress = (Float) anim.getAnimatedValue();
                invalidate();
            });
            flashAnimator.start();
        }

        private void drawCombatMarqueeFlash(Canvas canvas, float w, float h) {
            if (flashProgress <= 0.005f || flashProgress >= 0.995f) return;
            float m = 10f * dp;
            float ch = 12f * dp;
            flashPath.reset();
            flashPath.moveTo(m + ch, m);
            flashPath.lineTo(w - m - ch, m);
            flashPath.lineTo(w - m, m + ch);
            flashPath.lineTo(w - m, h - m - ch);
            flashPath.lineTo(w - m - ch, h - m);
            flashPath.lineTo(m + ch, h - m);
            flashPath.lineTo(m, h - m - ch);
            flashPath.lineTo(m, m + ch);
            flashPath.close();

            flashMeasure.setPath(flashPath, false);
            float totalLen = flashMeasure.getLength();
            if (totalLen <= 0f) return;

            int baseColor = flashEnteringCombat ? Color.rgb(255, 59, 48) : COLOR_GREEN;
            int hiColor = flashEnteringCombat ? COLOR_AMBER : Color.rgb(186, 128, 255);
            float fade = flashProgress < 0.72f ? 1f : (1f - (flashProgress - 0.72f) / 0.28f);

            // Brief double-pulse perimeter border glow
            float pulse = (float) Math.abs(Math.sin(flashProgress * Math.PI * 2.0));
            flashPaint.setStrokeWidth(2.2f * dp);
            flashPaint.setColor(Color.argb(Math.round(fade * pulse * 145f),
                    Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)));
            canvas.drawPath(flashPath, flashPaint);

            // Racing twin marquee light beams around the bezel
            float segLen = totalLen * 0.22f;
            float start1 = (flashProgress * totalLen * 1.15f) % totalLen;
            float start2 = (start1 + totalLen * 0.5f) % totalLen;
            flashPaint.setStrokeWidth(3.4f * dp);
            flashPaint.setColor(Color.argb(Math.round(fade * 235f),
                    Color.red(hiColor), Color.green(hiColor), Color.blue(hiColor)));

            drawWrappedSegment(canvas, start1, segLen, totalLen);
            drawWrappedSegment(canvas, start2, segLen, totalLen);
        }

        private void drawWrappedSegment(Canvas canvas, float start, float segLen, float totalLen) {
            flashSegPath.reset();
            float end = start + segLen;
            if (end <= totalLen) {
                flashMeasure.getSegment(start, end, flashSegPath, true);
            } else {
                flashMeasure.getSegment(start, totalLen, flashSegPath, true);
                flashMeasure.getSegment(0f, end - totalLen, flashSegPath, true);
            }
            canvas.drawPath(flashSegPath, flashPaint);
        }

        @Override
        protected void onDetachedFromWindow() {
            if (emergencyAnimator != null) emergencyAnimator.cancel();
            if (flashAnimator != null) flashAnimator.cancel();
            releaseLocalHexGlow();
            releaseLogos();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (themeMode == THEME_UNIT_00) {
                ensureLocalHexGlow(w, h);
            } else {
                releaseLocalHexGlow();
            }
        }

        private void ensureLocalHexGlow(float w, float h) {
            boolean portrait = h > w;
            int rawTarget = Math.max(64, Math.round(portrait ? w * 0.68f : h * 0.64f));
            int targetSize = Math.min(256, rawTarget);
            if (localHexGlow == null || localHexGlow.isRecycled() || targetSize != cachedGlowSize) {
                buildLocalHexGlow(targetSize);
            }
        }

        private void buildLocalHexGlow(int size) {
            if (localHexGlow != null && !localHexGlow.isRecycled()) {
                localHexGlow.recycle();
            }
            cachedGlowSize = size;
            localHexGlow = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(localHexGlow);

            float cx = size * 0.5f;
            float cy = size * 0.5f;
            float rad = size * 0.48f;

            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new RadialGradient(cx, cy, rad,
                    new int[]{Color.argb(46, 57, 255, 20), Color.argb(34, 148, 74, 255), Color.TRANSPARENT},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, rad, glow);

            Bitmap hexLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas hc = new Canvas(hexLayer);
            Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG);
            hp.setStyle(Paint.Style.STROKE);
            hp.setStrokeWidth(Math.max(1f, 0.9f * dp));
            hp.setColor(Color.argb(42, 57, 255, 20));

            float r = 14f * dp;
            float dx = r * 1.5f;
            float dy = (float) (Math.sqrt(3.0) * r);
            int cols = (int) (size / dx) + 2;
            int rows = (int) (size / dy) + 2;
            for (int col = -1; col <= cols; col++) {
                for (int row = -1; row <= rows; row++) {
                    float hx = col * dx;
                    float hy = row * dy + ((col & 1) == 1 ? dy * 0.5f : 0f);
                    drawHex(hc, hp, hx, hy, r);
                }
            }

            Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
            mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            mask.setShader(new RadialGradient(cx, cy, rad,
                    new int[]{Color.argb(255, 0, 0, 0), Color.argb(120, 0, 0, 0), Color.TRANSPARENT},
                    new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
            hc.drawRect(0, 0, size, size, mask);

            c.drawBitmap(hexLayer, 0, 0, null);
            hexLayer.recycle();
        }

        private void releaseLogos() {
            if (unit01LogoBitmap != null && !unit01LogoBitmap.isRecycled()) unit01LogoBitmap.recycle();
            if (unit02LogoBitmap != null && !unit02LogoBitmap.isRecycled()) unit02LogoBitmap.recycle();
            if (unit00LogoBitmap != null && !unit00LogoBitmap.isRecycled()) unit00LogoBitmap.recycle();
            unit01LogoBitmap = null;
            unit02LogoBitmap = null;
            unit00LogoBitmap = null;
            unit01LogoTried = false;
            unit02LogoTried = false;
            unit00LogoTried = false;
        }

        private void recycleLogoIfUnused(boolean keep01, boolean keep02, boolean keep00) {
            if (!keep01 && unit01LogoBitmap != null) {
                if (!unit01LogoBitmap.isRecycled()) unit01LogoBitmap.recycle();
                unit01LogoBitmap = null;
                unit01LogoTried = false;
            }
            if (!keep02 && unit02LogoBitmap != null) {
                if (!unit02LogoBitmap.isRecycled()) unit02LogoBitmap.recycle();
                unit02LogoBitmap = null;
                unit02LogoTried = false;
            }
            if (!keep00 && unit00LogoBitmap != null) {
                if (!unit00LogoBitmap.isRecycled()) unit00LogoBitmap.recycle();
                unit00LogoBitmap = null;
                unit00LogoTried = false;
            }
        }

        private void drawHex(Canvas c, Paint p, float cx, float cy, float r) {
            hexPath.reset();
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(60 * i);
                float x = cx + (float) (r * Math.cos(a));
                float y = cy + (float) (r * Math.sin(a));
                if (i == 0) hexPath.moveTo(x, y);
                else hexPath.lineTo(x, y);
            }
            hexPath.close();
            c.drawPath(hexPath, p);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            drawFloatingCockpit(canvas, w, h);
            drawCombatMarqueeFlash(canvas, w, h);
        }

        private void drawMagi3(Canvas canvas, float w, float h) {
            boolean portrait = h > w;
            bgPaint.setColor(COLOR_BG_OLED);
            canvas.drawRect(0, 0, w, h, bgPaint);
            drawAmbientBackdrop(canvas, w, h);

            int accentPrimary = emergencyMode ? COLOR_EMERGENCY_RED : COLOR_GREEN;
            float m = 10 * dp;
            float ch = 12 * dp;
            float nervW = Math.round((portrait ? 54f : 64f) * dp * 280f / 262f);
            float nervLeft = w - 16 * dp - nervW - 8 * dp;

            // Outer 45-degree chamfered tactical perimeter bezel (open at top-right for NERV)
            linePaint.setStrokeWidth(1.2f * dp);
            linePaint.setColor(emergencyMode ? Color.argb(120 + Math.round(emergencyPulse * 110f), 236, 48, 56) : Color.rgb(62, 37, 112));
            path.reset();
            path.moveTo(m + ch, m);
            path.lineTo(nervLeft, m);
            path.moveTo(m, m + ch);
            path.lineTo(m + ch, m);
            path.moveTo(m, m + ch);
            path.lineTo(m, h - m - ch);
            path.lineTo(m + ch, h - m);
            path.lineTo(w - m - ch, h - m);
            path.lineTo(w - m, h - m - ch);
            path.lineTo(w - m, (portrait ? 74 : 76) * dp);
            canvas.drawPath(path, linePaint);

            // Top-left brand module
            float eqX = 22 * dp;
            float eqBaseY = portrait ? 38 * dp : 34 * dp;
            int[] eqH = {6, 12, 18, 10, 20, 13, 7};
            for (int i = 0; i < eqH.length; i++) {
                fillPaint.setColor(i % 2 == 0 ? COLOR_PURPLE : Color.rgb(176, 124, 245));
                float bx = eqX + i * 3.8f * dp;
                float bh = eqH[i] * dp * 0.75f;
                canvas.drawRect(bx, eqBaseY - bh, bx + 2.3f * dp, eqBaseY, fillPaint);
            }

            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setColor(Color.rgb(244, 242, 255));
            textPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
            textPaint.setTextSize(17 * dp);
            canvas.drawText("LCL Sound", 54 * dp, portrait ? 30 * dp : 26 * dp, textPaint);

            textPaint.setColor(COLOR_TEXT_MUTED);
            textPaint.setTypeface(Typeface.MONOSPACE);
            textPaint.setTextSize(8.0f * dp);
            canvas.drawText("MAGI CASPER-3 // TACTICAL HUD", 55 * dp, portrait ? 40 * dp : 36 * dp, textPaint);

            // Crisp tactical underline rule
            float barY = portrait ? 49 * dp : 45 * dp;
            drawHazardStripes(canvas, 22 * dp, barY, 26 * dp, 3.2f * dp, accentPrimary);
            linePaint.setStrokeWidth(1.3f * dp);
            linePaint.setColor(Color.rgb(74, 46, 136));
            float ruleEnd = portrait ? (nervLeft - 8 * dp) : w * 0.245f;
            canvas.drawLine(52 * dp, barY + 1.6f * dp, ruleEnd, barY + 1.6f * dp, linePaint);

            if (!portrait) {
                float centerLineY = 39 * dp;
                linePaint.setColor(Color.rgb(52, 34, 96));
                canvas.drawLine(w * 0.255f, centerLineY, nervLeft - 14 * dp, centerLineY, linePaint);

                String statusStr = emergencyMode ? "UNIT-01 // EMERGENCY MODE" : "UNIT-01 // LCL-LINK ACTIVE";
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.setTypeface(Typeface.MONOSPACE);
                textPaint.setTextSize(8.5f * dp);
                float statusW = textPaint.measureText(statusStr) + 18 * dp;
                bgPaint.setColor(COLOR_BG_OLED);
                canvas.drawRect(w * 0.50f - statusW * 0.5f, centerLineY - 7 * dp,
                        w * 0.50f + statusW * 0.5f, centerLineY + 5 * dp, bgPaint);
                textPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : Color.rgb(168, 164, 192));
                canvas.drawText(statusStr, w * 0.50f, centerLineY + 2.5f * dp, textPaint);

                // Smoked-glass subtle backing for right lyric panel when ambient blur is active
                if (ambientBlurEnabled && ambientBlurBitmap != null && !ambientBlurBitmap.isRecycled() && !hideMidDivider) {
                    float gx0 = w * 0.654f, gy0 = h * 0.245f, gx1 = w * 0.976f, gy1 = h * 0.725f;
                    washPaint.setColor(Color.argb(96, 8, 7, 16));
                    canvas.drawRect(gx0, gy0, gx1, gy1, washPaint);
                    linePaint.setStrokeWidth(1.0f * dp);
                    int ac = emergencyMode ? COLOR_EMERGENCY_RED : ambientAccentColor;
                    linePaint.setColor(Color.argb(125, Color.red(ac), Color.green(ac), Color.blue(ac)));
                    canvas.drawRect(gx0, gy0, gx1, gy1, linePaint);
                }

                // Graduated vertical ruler divider between center & right lyrics
                if (!hideMidDivider) {
                    float rx = w * 0.652f;
                    float ryTop = h * 0.245f;
                    float ryBot = h * 0.715f;
                    linePaint.setStrokeWidth(1.1f * dp);
                    linePaint.setColor(Color.rgb(66, 42, 118));
                    canvas.drawLine(rx, ryTop, rx, ryBot, linePaint);
                    canvas.drawLine(rx - 5 * dp, ryTop, rx + 5 * dp, ryTop, linePaint);
                    canvas.drawLine(rx - 5 * dp, ryBot, rx + 5 * dp, ryBot, linePaint);
                    for (float ty = ryTop + 10 * dp; ty < ryBot - 6 * dp; ty += 9 * dp) {
                        canvas.drawLine(rx, ty, rx + 4 * dp, ty, linePaint);
                    }
                }
            }

            // Bottom stage hairline + safe-margin hazard accents
            float divY = portrait ? h * 0.768f : h * 0.742f;
            linePaint.setStrokeWidth(1.0f * dp);
            linePaint.setColor(Color.rgb(52, 34, 96));
            canvas.drawLine(20 * dp, divY, w - 20 * dp, divY, linePaint);

            int stripeColor = emergencyMode ? COLOR_EMERGENCY_RED : COLOR_AMBER;
            drawHazardStripes(canvas, 24 * dp, h - m - 5 * dp, 72 * dp, 3.8f * dp, stripeColor);
            drawHazardStripes(canvas, w - 96 * dp, h - m - 5 * dp, 72 * dp, 3.8f * dp, stripeColor);
        }

        private void drawMagi2(Canvas canvas, float w, float h) {
            boolean portrait = h > w;

            bgPaint.setColor(COLOR_BG_OLED);
            canvas.drawRect(0, 0, w, h, bgPaint);
            drawAmbientBackdrop(canvas, w, h);

            float ringCx = portrait ? w * 0.50f : Math.max(h * 0.258f + 12f * dp, w * 0.184f);
            float ringCy = portrait ? h * 0.265f : h * 0.435f;
            ensureLocalHexGlow(w, h);
            if (localHexGlow != null && !localHexGlow.isRecycled()) {
                canvas.drawBitmap(localHexGlow,
                        ringCx - localHexGlow.getWidth() * 0.5f,
                        ringCy - localHexGlow.getHeight() * 0.5f, null);
            }

            float eqX = 18 * dp;
            float eqBaseY = portrait ? 39 * dp : 33 * dp;
            int[] eqH = {7, 13, 20, 11, 22, 14, 8};
            for (int i = 0; i < eqH.length; i++) {
                fillPaint.setColor(i % 2 == 0 ? COLOR_PURPLE : Color.rgb(184, 126, 255));
                float bx = eqX + i * 4.2f * dp;
                float bh = eqH[i] * dp * 0.78f;
                tempRect.set(bx, eqBaseY - bh, bx + 2.6f * dp, eqBaseY);
                canvas.drawRoundRect(tempRect, 1.3f * dp, 1.3f * dp, fillPaint);
            }

            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setColor(Color.rgb(244, 242, 255));
            textPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
            textPaint.setTextSize(17.5f * dp);
            canvas.drawText("LCL Sound", 54 * dp, portrait ? 30 * dp : 24 * dp, textPaint);

            textPaint.setColor(COLOR_TEXT_MUTED);
            textPaint.setTypeface(Typeface.MONOSPACE);
            textPaint.setTextSize(8.2f * dp);
            canvas.drawText("MAGI MELCHIOR-1 // LCL RADAR", 55 * dp, portrait ? 41 * dp : 35 * dp, textPaint);

            float barY = portrait ? 50 * dp : 44 * dp;
            int accentPrimary = emergencyMode ? COLOR_EMERGENCY_RED : COLOR_GREEN;
            float nervW = Math.round((portrait ? 54f : 64f) * dp * 280f / 262f);
            float gearLeft = w - 16f * dp - nervW - 10f * dp - 28f * dp;
            float accentGreenEnd = portrait ? Math.min(w * 0.28f, gearLeft - 48f * dp) : w * 0.135f;
            float accentPurpleEnd = portrait ? Math.max(accentGreenEnd + 24f * dp, gearLeft - 18f * dp) : w * 0.242f;
            fillPaint.setColor(accentPrimary);
            canvas.drawRect(18 * dp, barY, accentGreenEnd, barY + 3.2f * dp, fillPaint);

            linePaint.setStrokeWidth(1.5f * dp);
            linePaint.setColor(COLOR_PURPLE);
            canvas.drawLine(accentGreenEnd, barY + 1.6f * dp, accentPurpleEnd, barY + 1.6f * dp, linePaint);
            canvas.drawLine(accentPurpleEnd + 4 * dp, barY + 3f * dp, accentPurpleEnd + 11 * dp, barY - 4f * dp, linePaint);

            if (!portrait) {
                float centerLineY = 43 * dp;
                linePaint.setStrokeWidth(1.0f * dp);
                linePaint.setColor(Color.rgb(42, 33, 74));
                canvas.drawLine(w * 0.268f, centerLineY, w * 0.792f, centerLineY, linePaint);

                String statusStr = emergencyMode ? "UNIT-01 // EMERGENCY MODE" : "UNIT-01 // LCL-LINK ACTIVE";
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.setTypeface(Typeface.MONOSPACE);
                textPaint.setTextSize(8.5f * dp);
                float statusW = textPaint.measureText(statusStr) + 18 * dp;
                bgPaint.setColor(COLOR_BG_OLED);
                canvas.drawRect(w * 0.50f - statusW * 0.5f, centerLineY - 7 * dp,
                        w * 0.50f + statusW * 0.5f, centerLineY + 5 * dp, bgPaint);
                textPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : Color.rgb(112, 224, 96));
                canvas.drawText(statusStr, w * 0.50f, centerLineY + 2.5f * dp, textPaint);

                if (!hideMidDivider) {
                    linePaint.setStrokeWidth(1.0f * dp);
                    linePaint.setColor(Color.rgb(38, 30, 66));
                    canvas.drawLine(w * 0.652f, h * 0.245f, w * 0.652f, h * 0.715f, linePaint);
                }
            }

            float divY = portrait ? h * 0.768f : h * 0.742f;
            linePaint.setStrokeWidth(1.2f * dp);
            linePaint.setColor(Color.rgb(42, 33, 74));
            canvas.drawLine(24 * dp, divY, w - 24 * dp, divY, linePaint);

            fillPaint.setColor(accentPrimary);
            canvas.drawRect(24 * dp, divY - 1.5f * dp, 56 * dp, divY + 1.5f * dp, fillPaint);
            canvas.drawRect(w - 56 * dp, divY - 1.5f * dp, w - 24 * dp, divY + 1.5f * dp, fillPaint);

            int stripeColor = emergencyMode ? COLOR_EMERGENCY_RED : COLOR_AMBER;
            drawHazardStripes(canvas, 28 * dp, h - 7 * dp, 76 * dp, 4.5f * dp, stripeColor);
            drawHazardStripes(canvas, w - 104 * dp, h - 7 * dp, 76 * dp, 4.5f * dp, stripeColor);
        }

        private void drawFloatingCockpit(Canvas canvas, float w, float h) {
            boolean portrait = h > w;
            boolean isUnit02 = (themeMode == THEME_UNIT_02);
            boolean isUnit00 = (themeMode == THEME_UNIT_00);

            bgPaint.setColor(isUnit02 ? COLOR_UNIT02_BG : (isUnit00 ? COLOR_UNIT00_BG : COLOR_BG_OLED));
            canvas.drawRect(0, 0, w, h, bgPaint);
            drawAmbientBackdrop(canvas, w, h);

            int accent = emergencyMode ? COLOR_EMERGENCY_RED
                    : (isUnit02 ? COLOR_UNIT02_SECONDARY : (isUnit00 ? COLOR_UNIT00_PRIMARY : COLOR_GREEN));
            int badgePrimary = emergencyMode ? COLOR_EMERGENCY_RED
                    : (isUnit02 ? COLOR_UNIT02_PRIMARY : (isUnit00 ? COLOR_UNIT00_PRIMARY : Color.rgb(124, 82, 214)));
            int structCol = emergencyMode
                    ? Color.argb(170, 236, 48, 56)
                    : (isUnit02 ? Color.argb(175, 255, 59, 48)
                    : (isUnit00 ? Color.argb(165, 56, 189, 248)
                    : (hasActiveAmbientBlur() ? Color.argb(150, Color.red(ambientAccentColor), Color.green(ambientAccentColor), Color.blue(ambientAccentColor))
                                              : Color.argb(165, 124, 82, 214))));

            // 2. Top-left brand badge (V190: smartly follows ringStyle; 0/carLite/emergency keeps classic slanted badge)
            float bx = safeLeft + 18 * dp;
            float by = safeTop + (portrait ? 10 * dp : 8 * dp);
            float bh = 26 * dp;
            float bw = portrait ? 172 * dp : 202 * dp;
            boolean useAltTopBar = hudRingStyle != 0;
            if (useAltTopBar) {
                // V191: Completely hide top bar in non-classic modes (Settings opens via upward swipe on bottom controls)
            } else {
                float sl = 10 * dp;
                fillPaint.setColor(isUnit02 ? Color.argb(200, 26, 10, 12)
                        : (isUnit00 ? Color.argb(190, 8, 20, 34) : Color.argb(185, 16, 13, 30)));
                path.reset();
                path.moveTo(bx + sl, by);
                path.lineTo(bx + bw, by);
                path.lineTo(bx + bw - sl, by + bh);
                path.lineTo(bx, by + bh);
                path.close();
                canvas.drawPath(path, fillPaint);

                linePaint.setStrokeWidth(1.2f * dp);
                linePaint.setColor(structCol);
                canvas.drawPath(path, linePaint);

                // Left accent stripe aligned flush with the 18-deg slanted edge
                fillPaint.setColor(badgePrimary);
                float barW = 3.8f * dp;
                path.reset();
                path.moveTo(bx + sl, by);
                path.lineTo(bx + sl + barW, by);
                path.lineTo(bx + barW, by + bh);
                path.lineTo(bx, by + bh);
                path.close();
                canvas.drawPath(path, fillPaint);

                float ribX0 = bx;
                float ribX1 = bx + bw - sl;
                float ribY0 = by + bh;
                if (isUnit00 && !emergencyMode) {
                    // Clean ice-cyan tactical hairline underline for EVA-00
                    fillPaint.setColor(COLOR_UNIT00_PRIMARY);
                    canvas.drawRect(ribX0, ribY0, ribX0 + (ribX1 - ribX0) * 0.58f, ribY0 + 2.2f * dp, fillPaint);
                    fillPaint.setColor(Color.argb(120, 224, 242, 254));
                    canvas.drawRect(ribX0 + (ribX1 - ribX0) * 0.62f, ribY0, ribX1, ribY0 + 1.4f * dp, fillPaint);
                } else {
                    // Tight EVA caution ribbon (////////////) for UNIT-02 & UNIT-01
                    float ribH = (emergencyMode ? 4.4f : 3.0f) * dp;
                    float ribSl = 2.8f * dp;
                    float ribStep = 5.6f * dp;
                    float ribW = 2.2f * dp;
                    int baseHz = emergencyMode ? COLOR_EMERGENCY_RED
                            : (isUnit02 ? COLOR_UNIT02_SECONDARY : (isUnit00 ? COLOR_UNIT00_PRIMARY : COLOR_AMBER));
                    int hzCol = emergencyMode ? baseHz
                            : Color.argb(145, Color.red(baseHz), Color.green(baseHz), Color.blue(baseHz));
                    fillPaint.setColor(isUnit02 ? Color.argb(200, 18, 6, 8) : Color.argb(185, 10, 8, 16));
                    canvas.drawRect(ribX0, ribY0, ribX1, ribY0 + ribH, fillPaint);
                    canvas.save();
                    canvas.clipRect(ribX0, ribY0, ribX1, ribY0 + ribH);
                    fillPaint.setColor(hzCol);
                    for (float rx = ribX0 - ribSl; rx <= ribX1 + ribSl; rx += ribStep) {
                        path.reset();
                        path.moveTo(rx + ribSl, ribY0 + 0.4f * dp);
                        path.lineTo(rx + ribSl + ribW, ribY0 + 0.4f * dp);
                        path.lineTo(rx + ribW, ribY0 + ribH - 0.4f * dp);
                        path.lineTo(rx, ribY0 + ribH - 0.4f * dp);
                        path.close();
                        canvas.drawPath(path, fillPaint);
                    }
                    canvas.restore();
                }

                recycleLogoIfUnused(!isUnit02 && !isUnit00, isUnit02, isUnit00);
                Bitmap activeLogo = null;
                if (isUnit02) {
                    if (!unit02LogoTried) {
                        unit02LogoTried = true;
                        try {
                            unit02LogoBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.logo_lclsound_unit02);
                        } catch (Throwable ignored) {
                            unit02LogoBitmap = null;
                        }
                    }
                    activeLogo = unit02LogoBitmap;
                } else if (isUnit00) {
                    if (!unit00LogoTried) {
                        unit00LogoTried = true;
                        try {
                            unit00LogoBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.logo_lclsound_unit00);
                        } catch (Throwable ignored) {
                            unit00LogoBitmap = null;
                        }
                    }
                    activeLogo = unit00LogoBitmap;
                } else {
                    if (!unit01LogoTried) {
                        unit01LogoTried = true;
                        try {
                            unit01LogoBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.logo_lclsound_unit01);
                        } catch (Throwable ignored) {
                            unit01LogoBitmap = null;
                        }
                    }
                    activeLogo = unit01LogoBitmap;
                }
                if (activeLogo != null && !activeLogo.isRecycled() && activeLogo.getWidth() > 0 && activeLogo.getHeight() > 0) {
                    float availLeft = bx + sl * 0.5f + barW + 6f * dp;
                    float availRight = bx + bw - sl * 0.5f - 7f * dp;
                    float availW = Math.max(20f * dp, availRight - availLeft);
                    float maxH = bh * 0.68f;
                    float bmpRatio = (float) activeLogo.getWidth() / (float) activeLogo.getHeight();
                    float drawH = Math.min(maxH, availW / bmpRatio);
                    float drawW = drawH * bmpRatio;
                    float drawX = availLeft + (availW - drawW) * 0.5f;
                    float drawY = by + (bh - drawH) * 0.5f;
                    unit01LogoDst.set(drawX, drawY, drawX + drawW, drawY + drawH);
                    canvas.drawBitmap(activeLogo, null, unit01LogoDst, unit01LogoPaint);
                } else {
                    textPaint.setTextAlign(Paint.Align.LEFT);
                    textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                    textPaint.setTextSize((portrait ? 11.0f : 12.2f) * dp);
                    textPaint.setColor(isUnit02 ? Color.rgb(255, 240, 236) : (isUnit00 ? COLOR_UNIT00_SECONDARY : Color.rgb(245, 243, 255)));
                    canvas.drawText(isUnit02 ? "LCL Sound // UNIT-02" : (isUnit00 ? "LCL Sound // UNIT-00" : "LCL Sound // UNIT-01"),
                            bx + 15 * dp, by + bh * 0.65f, textPaint);
                }
            }

            // V258 Scheme A + V262 adaptive centering matching midPanel/rightPanel bounds
            if (!portrait && !hideMidDivider) {
                boolean wideLand = (w >= h * 1.9f);
                float rpLeft = w * (wideLand ? 0.44f : 0.415f);
                float rpRight = w * (wideLand ? 0.90f : 0.935f);
                float rpMid = (rpLeft + rpRight) * 0.5f;
                float halfDiv = Math.min((rpRight - rpLeft) * 0.34f, w * 0.18f);
                float divY = h * 0.402f;
                float divLeft = rpMid - halfDiv;
                float divRight = rpMid + halfDiv;
                int dr = isUnit02 ? 255 : (isUnit00 ? 120 : 210);
                int dg = isUnit02 ? 120 : (isUnit00 ? 205 : 225);
                int db = isUnit02 ? 115 : (isUnit00 ? 250 : 255);
                linePaint.setStrokeWidth(1.0f * dp);
                linePaint.setShader(new LinearGradient(divLeft, divY, divRight, divY,
                        new int[]{Color.argb(0, dr, dg, db), Color.argb(90, dr, dg, db), Color.argb(0, dr, dg, db)},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawLine(divLeft, divY, divRight, divY, linePaint);
                linePaint.setShader(null);
            }

            // 3. V180: Open bottom control region over OLED scrim (removed cramped box-in-a-box frame)



        }

        private void drawHazardStripes(Canvas canvas, float x, float y, float width, float height, int color) {
            fillPaint.setColor(color);
            float step = 8.5f * dp;
            float stripeW = 4.2f * dp;
            float shiftPx = emergencyMode ? (hazardShift * step) : 0f;
            canvas.save();
            canvas.clipRect(x, y, x + width, y + height);
            for (float sx = x - step; sx < x + width + step; sx += step) {
                float px = sx + shiftPx;
                path.reset();
                path.moveTo(px + 2.8f * dp, y);
                path.lineTo(px + 2.8f * dp + stripeW, y);
                path.lineTo(px + stripeW, y + height);
                path.lineTo(px, y + height);
                path.close();
                canvas.drawPath(path, fillPaint);
            }
            canvas.restore();
        }
    }

    public static final class LclSyncTurntableView extends View {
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
        private int themeMode = THEME_UNIT_00;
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
                lastRawRotation = wrapped;
                this.discRotation = wrapped;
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
            float haloFactor = (themeMode == THEME_UNIT_02) ? -0.34f : ((themeMode == THEME_UNIT_00) ? -0.26f : -0.42f);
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
        public void triggerAtTrackSwitchDeploy() {
            if (!isShown() || getWindowVisibility() != View.VISIBLE) return;
            long now = android.os.SystemClock.elapsedRealtime();
            // A new track supersedes the previous visual event; never let an old deploy linger.
            lastAtDeployElapsedMs = now;
            final int gen = ++atGeneration;
            removeCallbacks(atArmedTimeoutRunnable);
            removeCallbacks(atChargeTickRunnable);
            removeCallbacks(atAutoDeployTickRunnable);
            if (atFieldAnimator != null) atFieldAnimator.cancel();
            atFillPaint.setStyle(Paint.Style.FILL);
            atStrokePaint.setStyle(Paint.Style.STROKE);
            atState = AT_AUTO_DEPLOY;
            atFieldProgress = 0.02f;
            atChargeProgress = 0f;
            lastAtFrameElapsedMs = 0L;
            atAutoGen = gen;
            atAutoElapsedMs = 0L;
            atAutoDurationMs = (BuildConfig.HAS_CAR_LITE_MODE || minFrameIntervalMs >= 30L) ? 650L : 460L;
            atAutoLastTickMs = 0L;
            atAutoWallStartMs = now;
            atAutoMaxDtMs = 0L;
            atAutoFrames = 0;
            invalidate();
            postOnAnimation(atAutoDeployTickRunnable);
        }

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
            super.onDetachedFromWindow();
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

            boolean isUnit02 = (themeMode == THEME_UNIT_02);
            boolean isUnit00 = (themeMode == THEME_UNIT_00);
            // Unified floating skeleton geometry across all 3 unit themes (portrait & landscape)
            // Keep clear of the top-left badge (by + bh + caution ribbon) and bottom dock / cutout insets.
            boolean compactPortraitSplit = portrait && h < 540f * dp;
            boolean ultraShortSplit = !portrait && ((h - safeTop - safeBottom) < 340f * dp
                    || (w < 560f * dp && (h - safeTop - safeBottom) < 430f * dp));
            boolean narrowDock = portrait || w < 560f * dp;
            boolean altLandNoTopBar = !portrait && !ultraShortSplit && ringStyle != 0;
            float badgeBottom = safeTop + (portrait ? (10f + 26f + 4.6f) : (8f + 26f + 4.6f)) * dp;
            float topLimit = altLandNoTopBar ? (safeTop + 10f * dp) : (badgeBottom + 10f * dp);
            float bottomLimit = portrait
                    ? (h * (compactPortraitSplit ? 0.370f : 0.440f) - 6f * dp)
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
            float pHF = compactPortraitSplit ? 0.158f : (widePortraitFold ? 0.178f : 0.176f);
            float pWF = compactPortraitSplit ? 0.280f : (widePortraitFold ? 0.285f : 0.345f);
            float landScale = altLandNoTopBar ? 0.295f : 0.276f;
            float baseR = portrait ? Math.min(w * pWF, h * pHF) : h * ((narrowDock && ultraShortSplit) ? 0.215f : (ultraShortSplit ? 0.245f : landScale));
            float outerR = Math.min(baseR, maxR);
            float brSafe = outerR + bracketPad;
            float minCy = topLimit + brSafe;
            float maxCy = bottomLimit - brSafe;
            float targetCy = portrait
                    ? h * (widePortraitFold ? 0.268f : 0.258f)
                    : (altLandNoTopBar ? ((topLimit + bottomLimit) * 0.5f) : h * 0.448f);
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
            // MAGI 2.0 (V187): Switchable turntable outer ring material (0=Classic, 1=Liquid Glass, 2=Floating Halo, 3=Ceramic)
            if (ringStyle != 0) {
                int rKey = ringStyle * 100 + (emergencyMode ? 9 : (isUnit02 ? 2 : (isUnit00 ? 0 : 1)));
                if (altRingShader == null
                        || Math.abs(altRingCachedCx - cx) > 0.5f
                        || Math.abs(altRingCachedCy - cy) > 0.5f
                        || Math.abs(altRingCachedR - outerR) > 0.5f
                        || altRingCachedKey != rKey) {
                    altRingCachedCx = cx;
                    altRingCachedCy = cy;
                    altRingCachedR = outerR;
                    altRingCachedKey = rKey;
                    if (ringStyle == 1) {
                        // 1: Integrated Liquid Glass (V193) — bezel hugs cover directly with zero hollow moat
                        int cA = emergencyMode ? Color.argb(215, 255, 118, 102)
                                : (isUnit02 ? Color.argb(220, 255, 146, 118)
                                : (isUnit00 ? Color.argb(225, 140, 224, 255)
                                : Color.argb(220, 204, 180, 255)));
                        int cB = emergencyMode ? Color.argb(175, 255, 214, 178)
                                : (isUnit02 ? Color.argb(175, 255, 220, 180)
                                : (isUnit00 ? Color.argb(185, 232, 248, 255)
                                : Color.argb(185, 156, 248, 216)));
                        int cClear = Color.argb(28, 232, 240, 255);
                        altRingShader = new SweepGradient(cx, cy,
                                new int[]{cClear, Color.argb(235, 255, 255, 255), cA, cClear, cB, Color.argb(230, 255, 255, 255), cClear},
                                new float[]{0f, 0.14f, 0.26f, 0.50f, 0.68f, 0.84f, 1f});
                        altRingBodyShader = new RadialGradient(cx, cy, outerR * 1.050f,
                                new int[]{Color.TRANSPARENT, Color.argb(0, 255, 255, 255), Color.argb(38, 255, 255, 255), Color.argb(18, 214, 230, 255), Color.TRANSPARENT},
                                new float[]{0f, 0.85f, 0.91f, 0.96f, 1f}, Shader.TileMode.CLAMP);
                    } else if (ringStyle == 2) {
                        // 2: Integrated Floating Halo (V193) — aura blooms directly from cover rim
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
                    } else {
                        // 3: Integrated Stepped Ceramic (V193) — crisp porcelain flange seated against cover
                        altRingShader = new LinearGradient(cx - outerR, cy - outerR, cx + outerR, cy + outerR,
                                new int[]{Color.argb(252, 250, 252, 255), Color.argb(228, 218, 224, 236),
                                        Color.argb(175, 152, 158, 174), Color.argb(242, 238, 242, 250)},
                                new float[]{0f, 0.34f, 0.72f, 1f}, Shader.TileMode.CLAMP);
                        altRingBodyShader = new RadialGradient(cx, cy, outerR * 1.060f,
                                new int[]{Color.TRANSPARENT, Color.argb(0, 0, 0, 0), Color.argb(115, 0, 0, 0), Color.argb(0, 0, 0, 0)},
                                new float[]{0f, 0.84f, 0.91f, 1f}, Shader.TileMode.CLAMP);
                    }
                }
                if (ringStyle == 1) {
                    // Integrated clear liquid glass bezel hugging cover edge (0.935f -> 1.018f)
                    altRingGlowPaint.setStyle(Paint.Style.FILL);
                    altRingGlowPaint.setShader(altRingBodyShader);
                    canvas.drawCircle(cx, cy, outerR * 1.050f, altRingGlowPaint);
                    canvas.save();
                    canvas.rotate(bezelSpecAngle, cx, cy);
                    altRingPaint.setStyle(Paint.Style.STROKE);
                    altRingPaint.setShader(altRingShader);
                    altRingPaint.setStrokeWidth(4.4f * dp);
                    altRingPaint.setAlpha(72);
                    canvas.drawCircle(cx, cy, outerR * 0.980f, altRingPaint);
                    altRingPaint.setStrokeWidth(1.35f * dp);
                    altRingPaint.setAlpha(242);
                    canvas.drawCircle(cx, cy, outerR * 1.018f, altRingPaint);
                    altRingPaint.setStrokeWidth(1.0f * dp);
                    altRingPaint.setAlpha(210);
                    canvas.drawCircle(cx, cy, outerR * 0.942f, altRingPaint);
                    canvas.restore();
                } else if (ringStyle == 2) {
                    // Borderless floating feathered aura blooming seamlessly from cover rim (0.960f)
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
                } else {
                    // Integrated porcelain flange seated directly against cover edge (0.930f -> 1.016f)
                    altRingGlowPaint.setStyle(Paint.Style.FILL);
                    altRingGlowPaint.setShader(altRingBodyShader);
                    canvas.drawCircle(cx, cy, outerR * 1.060f, altRingGlowPaint);
                    altRingPaint.setStyle(Paint.Style.STROKE);
                    altRingPaint.setShader(altRingShader);
                    altRingPaint.setAlpha(255);
                    altRingPaint.setStrokeWidth(5.8f * dp);
                    canvas.drawCircle(cx, cy, outerR * 0.978f, altRingPaint);
                    hexRimStrokePaint.setStyle(Paint.Style.STROKE);
                    hexRimStrokePaint.setPathEffect(null);
                    hexRimStrokePaint.setStrokeWidth(1.0f * dp);
                    hexRimStrokePaint.setColor(Color.argb(220, 255, 255, 255));
                    canvas.drawCircle(cx, cy, outerR * 1.016f, hexRimStrokePaint);
                    hexRimStrokePaint.setColor(Color.argb(150, 24, 28, 38));
                    canvas.drawCircle(cx, cy, outerR * 0.938f, hexRimStrokePaint);
                    int cAcc = emergencyMode ? COLOR_EMERGENCY_RED
                            : (isUnit02 ? COLOR_UNIT02_PRIMARY : (isUnit00 ? COLOR_UNIT00_PRIMARY : COLOR_PURPLE));
                    float cr = outerR * 0.978f;
                    arcRect.set(cx - cr, cy - cr, cx + cr, cy + cr);
                    canvas.save();
                    canvas.rotate(bezelSpecAngle, cx, cy);
                    ringPaint.setStrokeWidth(1.6f * dp);
                    ringPaint.setColor(Color.argb(230, Color.red(cAcc), Color.green(cAcc), Color.blue(cAcc)));
                    canvas.drawArc(arcRect, -62f, 88f, false, ringPaint);
                    canvas.restore();
                }
            } else {
                int bezelThemeKey = emergencyMode ? 9 : (isUnit02 ? 2 : (isUnit00 ? 0 : 1));
                float bezelR = outerR * 1.075f;
                if (bezelSpecShader == null || bezelGrooveShader == null
                        || Math.abs(bezelCachedCx - cx) > 0.5f
                        || Math.abs(bezelCachedCy - cy) > 0.5f
                        || Math.abs(bezelCachedR - outerR) > 0.5f
                        || bezelCachedThemeKey != bezelThemeKey) {
                    bezelCachedCx = cx;
                    bezelCachedCy = cy;
                    bezelCachedR = outerR;
                    bezelCachedThemeKey = bezelThemeKey;
                    int specHi = emergencyMode ? Color.argb(185, 255, 198, 180)
                            : (isUnit02 ? Color.argb(180, 255, 212, 196)
                            : (isUnit00 ? Color.argb(190, 216, 242, 255)
                            : Color.argb(182, 232, 228, 255)));
                    int specTint = emergencyMode ? Color.argb(72, 236, 48, 56)
                            : (isUnit02 ? Color.argb(70, 255, 92, 64)
                            : (isUnit00 ? Color.argb(72, 56, 189, 248)
                            : Color.argb(66, 148, 114, 232)));
                    int specSoft = Color.argb(14, 255, 255, 255);
                    bezelSpecShader = new SweepGradient(cx, cy,
                            new int[]{specSoft, specHi, specTint, specSoft, specSoft, specHi, specTint, specSoft},
                            new float[]{0.0f, 0.14f, 0.24f, 0.42f, 0.52f, 0.65f, 0.75f, 1.0f});
                    bezelSpecPaint.setStyle(Paint.Style.STROKE);
                    bezelSpecPaint.setShader(bezelSpecShader);

                    float grooveR = outerR * 1.015f;
                    bezelGrooveShader = new RadialGradient(cx, cy, grooveR,
                            new int[]{Color.TRANSPARENT, Color.argb(0, 0, 0, 0), Color.argb(110, 0, 0, 0), Color.argb(56, 255, 255, 255)},
                            new float[]{0.0f, 0.80f, 0.94f, 1.0f}, Shader.TileMode.CLAMP);
                    bezelGroovePaint.setStyle(Paint.Style.FILL);
                    bezelGroovePaint.setShader(bezelGrooveShader);

                    bezelTickMinorPath.reset();
                    bezelTickMajorPath.reset();
                    bezelTickCardPath.reset();
                    float tickIn = outerR * 1.094f;
                    float tickOutMinor = outerR * 1.109f;
                    float tickOutCard = outerR * 1.124f;
                    for (int ti = 0; ti < COS_6.length; ti++) {
                        boolean cardinal = (ti % 15 == 0);
                        boolean major = (ti % 5 == 0);
                        float tOut = cardinal ? tickOutCard : (major ? (tickOutMinor + 2.2f * dp) : tickOutMinor);
                        Path target = cardinal ? bezelTickCardPath : (major ? bezelTickMajorPath : bezelTickMinorPath);
                        target.moveTo(cx + COS_6[ti] * tickIn, cy + SIN_6[ti] * tickIn);
                        target.lineTo(cx + COS_6[ti] * tOut, cy + SIN_6[ti] * tOut);
                    }
                }

                // Layer 1: Soft recessed shadow groove framing the spinning cover edge
                canvas.drawCircle(cx, cy, outerR * 1.015f, bezelGroovePaint);

                // Layer 2: Translucent curved sapphire-glass specular rim with seamless continuous drift
                canvas.save();
                canvas.rotate(bezelSpecAngle, cx, cy);
                bezelSpecPaint.setStrokeWidth(2.0f * dp);
                canvas.drawCircle(cx, cy, bezelR, bezelSpecPaint);
                canvas.restore();

                // Whisper-thin outer bezel chamfer edge for machined glass thickness
                hexRimStrokePaint.setStyle(Paint.Style.STROKE);
                hexRimStrokePaint.setPathEffect(null);
                hexRimStrokePaint.setStrokeWidth(0.75f * dp);
                hexRimStrokePaint.setColor(Color.argb(40, 255, 255, 255));
                canvas.drawCircle(cx, cy, outerR * 1.087f, hexRimStrokePaint);

                // Layer 3: Ultra-fine 60-tick precision ring (3 cached Paths instead of 60 drawLine calls)
                int tickBase = emergencyMode ? COLOR_EMERGENCY_RED
                        : (isUnit02 ? Color.rgb(255, 198, 178)
                        : (isUnit00 ? Color.rgb(208, 238, 255)
                        : Color.rgb(228, 224, 248)));
                int tr = Color.red(tickBase), tg = Color.green(tickBase), tb = Color.blue(tickBase);
                ringPaint.setStrokeWidth(0.65f * dp);
                ringPaint.setColor(Color.argb(44, tr, tg, tb));
                canvas.drawPath(bezelTickMinorPath, ringPaint);
                ringPaint.setStrokeWidth(0.8f * dp);
                ringPaint.setColor(Color.argb(82, tr, tg, tb));
                canvas.drawPath(bezelTickMajorPath, ringPaint);
                ringPaint.setStrokeWidth(1.0f * dp);
                ringPaint.setColor(Color.argb(128, tr, tg, tb));
                canvas.drawPath(bezelTickCardPath, ringPaint);

                // Delicate inner hairline anchoring the optical bezel
                hexRimStrokePaint.setStyle(Paint.Style.STROKE);
                hexRimStrokePaint.setPathEffect(null);
                hexRimStrokePaint.setStrokeWidth(0.75f * dp);
                hexRimStrokePaint.setColor(Color.argb(52, 255, 255, 255));
                canvas.drawCircle(cx, cy, outerR * 1.015f, hexRimStrokePaint);
            }
            if (ringStyle == 0) {
                canvas.save();
                float haloAngle = haloSweepAngle;
                canvas.rotate(haloAngle, cx, cy);
                haloSweepPaint.setStrokeWidth((isUnit00 ? 2.4f : (isUnit02 ? 3.8f : 3.4f)) * dp);
                canvas.drawCircle(cx, cy, haloRingR, haloSweepPaint);
                canvas.restore();
            }

            if (ringStyle != 0) {
                // Alternate outer ring materials already render their complete outer framing above
            } else if (isUnit02) {
                // EVA-02 紅蓮: Segmented crimson armor arcs + mechanical degree ticks + corner brackets
                float outerArcR = outerR * 1.035f;
                arcRect.set(cx - outerArcR, cy - outerArcR, cx + outerArcR, cy + outerArcR);
                canvas.save();
                canvas.rotate(outerArcAngle, cx, cy);
                ringPaint.setStrokeWidth(3.4f * dp);
                ringPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : COLOR_UNIT02_PRIMARY);
                canvas.drawArc(arcRect, -70f, 52f, false, ringPaint);
                canvas.drawArc(arcRect, 20f, 68f, false, ringPaint);
                canvas.drawArc(arcRect, 128f, 80f, false, ringPaint);
                canvas.drawArc(arcRect, 232f, 44f, false, ringPaint);
                ringPaint.setStrokeWidth(1.6f * dp);
                ringPaint.setColor(COLOR_UNIT02_SECONDARY);
                canvas.drawArc(arcRect, -8f, 20f, false, ringPaint);
                canvas.drawArc(arcRect, 98f, 20f, false, ringPaint);
                canvas.drawArc(arcRect, 214f, 12f, false, ringPaint);
                canvas.restore();

                if (unitTickCachedKey != 2
                        || Math.abs(unitTickCachedCx - cx) > 0.5f
                        || Math.abs(unitTickCachedCy - cy) > 0.5f
                        || Math.abs(unitTickCachedR - outerR) > 0.5f) {
                    unitTickCachedKey = 2;
                    unitTickCachedCx = cx;
                    unitTickCachedCy = cy;
                    unitTickCachedR = outerR;
                    unitTickMinorPath.reset();
                    unitTickMajorPath.reset();
                    float inner = outerR - 3f * dp;
                    for (int i = 0; i < COS_6.length; i++) {
                        boolean major = ((i * 6) % 30 == 0);
                        float outer = outerR + (major ? 5.2f : 2.2f) * dp;
                        Path tp = major ? unitTickMajorPath : unitTickMinorPath;
                        tp.moveTo(cx + COS_6[i] * inner, cy + SIN_6[i] * inner);
                        tp.lineTo(cx + COS_6[i] * outer, cy + SIN_6[i] * outer);
                    }
                }
                canvas.save();
                canvas.rotate(tickAngle, cx, cy);
                ringPaint.setStrokeWidth(1.1f * dp);
                ringPaint.setColor(Color.argb(82, 255, 59, 48));
                canvas.drawPath(unitTickMinorPath, ringPaint);
                ringPaint.setColor(Color.argb(190, 255, 149, 0));
                canvas.drawPath(unitTickMajorPath, ringPaint);
                canvas.restore();

                // 4 subtle corner L-brackets framing the disc
                float br = outerR + 10f * dp;
                float arm = 9f * dp;
                ringPaint.setStrokeWidth(1.3f * dp);
                ringPaint.setColor(Color.argb(160, 255, 149, 0));
                canvas.drawLine(cx - br, cy - br, cx - br + arm, cy - br, ringPaint);
                canvas.drawLine(cx - br, cy - br, cx - br, cy - br + arm, ringPaint);
                canvas.drawLine(cx + br, cy - br, cx + br - arm, cy - br, ringPaint);
                canvas.drawLine(cx + br, cy - br, cx + br, cy - br + arm, ringPaint);
                canvas.drawLine(cx - br, cy + br, cx - br + arm, cy + br, ringPaint);
                canvas.drawLine(cx - br, cy + br, cx - br, cy + br - arm, ringPaint);
                canvas.drawLine(cx + br, cy + br, cx + br - arm, cy + br, ringPaint);
                canvas.drawLine(cx + br, cy + br, cx + br, cy + br - arm, ringPaint);
            } else if (isUnit00) {
                // EVA-00 蒼藍: Fine concentric radar rings + crisp degree ticks & cardinal hairlines
                float outerArcR = outerR * 1.045f;
                ringPaint.setStrokeWidth(1.0f * dp);
                ringPaint.setColor(emergencyMode ? Color.argb(170, 236, 48, 56) : Color.argb(120, 56, 189, 248));
                canvas.drawCircle(cx, cy, outerArcR, ringPaint);

                arcRect.set(cx - outerArcR, cy - outerArcR, cx + outerArcR, cy + outerArcR);
                canvas.save();
                canvas.rotate(outerArcAngle, cx, cy);
                ringPaint.setStrokeWidth(2.0f * dp);
                ringPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : COLOR_UNIT00_PRIMARY);
                canvas.drawArc(arcRect, -45f, 84f, false, ringPaint);
                canvas.drawArc(arcRect, 135f, 84f, false, ringPaint);
                ringPaint.setStrokeWidth(1.2f * dp);
                ringPaint.setColor(Color.argb(185, 224, 242, 254));
                canvas.drawArc(arcRect, 62f, 44f, false, ringPaint);
                canvas.drawArc(arcRect, 242f, 44f, false, ringPaint);
                canvas.restore();

                if (unitTickCachedKey != 0
                        || Math.abs(unitTickCachedCx - cx) > 0.5f
                        || Math.abs(unitTickCachedCy - cy) > 0.5f
                        || Math.abs(unitTickCachedR - outerR) > 0.5f) {
                    unitTickCachedKey = 0;
                    unitTickCachedCx = cx;
                    unitTickCachedCy = cy;
                    unitTickCachedR = outerR;
                    unitTickMinorPath.reset();
                    unitTickMajorPath.reset();
                    float inner = outerR - 2.5f * dp;
                    for (int i = 0; i < COS_6.length; i++) {
                        boolean major = ((i * 6) % 30 == 0);
                        float outer = outerR + (major ? 4.8f : 1.8f) * dp;
                        Path tp = major ? unitTickMajorPath : unitTickMinorPath;
                        tp.moveTo(cx + COS_6[i] * inner, cy + SIN_6[i] * inner);
                        tp.lineTo(cx + COS_6[i] * outer, cy + SIN_6[i] * outer);
                    }
                }
                canvas.save();
                canvas.rotate(tickAngle, cx, cy);
                ringPaint.setStrokeWidth(0.9f * dp);
                ringPaint.setColor(Color.argb(65, 56, 189, 248));
                canvas.drawPath(unitTickMinorPath, ringPaint);
                ringPaint.setColor(Color.argb(180, 224, 242, 254));
                canvas.drawPath(unitTickMajorPath, ringPaint);
                canvas.restore();

                // 4 short precision crosshair ticks
                float br = outerR + 7f * dp;
                float ext = 7f * dp;
                ringPaint.setStrokeWidth(1.1f * dp);
                ringPaint.setColor(Color.argb(150, 224, 242, 254));
                canvas.drawLine(cx - br, cy, cx - br - ext, cy, ringPaint);
                canvas.drawLine(cx + br, cy, cx + br + ext, cy, ringPaint);
                canvas.drawLine(cx, cy - br, cx, cy - br - ext, ringPaint);
                canvas.drawLine(cx, cy + br, cx, cy + br + ext, ringPaint);
            } else {
                // EVA-01 懸浮: unchanged broken segmented violet arcs
                float outerArcR = outerR * 1.03f;
                arcRect.set(cx - outerArcR, cy - outerArcR, cx + outerArcR, cy + outerArcR);
                canvas.save();
                canvas.rotate(outerArcAngle, cx, cy);
                ringPaint.setStrokeWidth(2.0f * dp);
                ringPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : Color.argb(202, 134, 96, 226));
                canvas.drawArc(arcRect, -72f, 58f, false, ringPaint);
                canvas.drawArc(arcRect, 22f, 84f, false, ringPaint);
                canvas.drawArc(arcRect, 142f, 92f, false, ringPaint);
                ringPaint.setStrokeWidth(1.0f * dp);
                ringPaint.setColor(Color.argb(102, 134, 96, 226));
                canvas.drawArc(arcRect, -5f, 20f, false, ringPaint);
                canvas.drawArc(arcRect, 114f, 20f, false, ringPaint);
                canvas.drawArc(arcRect, 244f, 34f, false, ringPaint);
                canvas.restore();
            }

            // Inner segmented HUD arcs (hidden on alternate ring styles for clean gallery aesthetic)
            if (ringStyle == 0) {
            float arcR = outerR * 0.92f;
            arcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
            if (isUnit02) {
                ringPaint.setStrokeWidth(2.0f * dp);
                ringPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : COLOR_UNIT02_PRIMARY);
                canvas.drawArc(arcRect, 130f, 150f, false, ringPaint);
                ringPaint.setColor(COLOR_UNIT02_SECONDARY);
                canvas.drawArc(arcRect, -32f, 86f, false, ringPaint);
            } else if (isUnit00) {
                ringPaint.setStrokeWidth(1.6f * dp);
                ringPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : COLOR_UNIT00_PRIMARY);
                canvas.drawArc(arcRect, 132f, 146f, false, ringPaint);
                ringPaint.setColor(Color.argb(215, 224, 242, 254));
                canvas.drawArc(arcRect, -34f, 88f, false, ringPaint);
            } else {
                ringPaint.setStrokeWidth(1.9f * dp);
                ringPaint.setColor(emergencyMode ? COLOR_EMERGENCY_RED : Color.rgb(128, 86, 224));
                canvas.drawArc(arcRect, 132f, 146f, false, ringPaint);
                ringPaint.setColor(emergencyMode ? Color.argb(180, 236, 48, 56) : COLOR_GREEN);
                canvas.drawArc(arcRect, -34f, 88f, false, ringPaint);
            }

            float midR = outerR * (portrait && !widePortraitFold ? 0.90f : 0.85f);
            ringPaint.setStrokeWidth(1.0f * dp);
            ringPaint.setColor(isUnit02 ? Color.argb(120, 255, 149, 0)
                    : (isUnit00 ? Color.argb(130, 56, 189, 248) : Color.argb(115, 168, 152, 224)));
            canvas.drawCircle(cx, cy, midR, ringPaint);
            }

            // Rotating Unobstructed True-Circle Album Cover
            boolean isAltRing = (ringStyle != 0);
            float coverR = isAltRing
                    ? outerR * (ringStyle == 2 ? 0.960f : (ringStyle == 3 ? 0.930f : 0.935f))
                    : outerR * (portrait && !widePortraitFold ? 0.85f : 0.78f);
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

            // Inner fast forward-rotating restraint ring (classic style only)
            if (ringStyle == 0) {
                float innerArcR = coverR + 3.2f * dp;
                arcRect.set(cx - innerArcR, cy - innerArcR, cx + innerArcR, cy + innerArcR);
                ringPaint.setStrokeWidth(1.4f * dp);
                ringPaint.setColor(emergencyMode ? Color.argb(175, 236, 48, 56)
                        : (isUnit02 ? Color.argb(180, 255, 149, 0)
                        : (isUnit00 ? Color.argb(180, 56, 189, 248) : Color.argb(165, 57, 255, 20))));
                canvas.save();
                canvas.rotate(innerArcAngle, cx, cy);
                canvas.drawArc(arcRect, 0f, 52f, false, ringPaint);
                canvas.drawArc(arcRect, 120f, 52f, false, ringPaint);
                canvas.drawArc(arcRect, 240f, 52f, false, ringPaint);
                canvas.restore();
            }

            if (isAltRing) {
                ringPaint.setStrokeWidth(0.9f * dp);
                ringPaint.setColor(ringStyle == 3
                        ? Color.argb(115, 18, 22, 30)
                        : (isUnit02 ? Color.argb(82, 255, 188, 168)
                        : (isUnit00 ? Color.argb(90, 224, 242, 254) : Color.argb(82, 226, 216, 255))));
                canvas.drawCircle(cx, cy, coverR, ringPaint);
            } else {
                ringPaint.setStrokeWidth(1.5f * dp);
                ringPaint.setColor(isUnit02 ? Color.argb(175, 255, 120, 96)
                        : (isUnit00 ? Color.argb(185, 224, 242, 254) : Color.argb(175, 215, 200, 255)));
                canvas.drawCircle(cx, cy, coverR, ringPaint);
            }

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
            float clamped = Math.max(0f, Math.min(1f, startFrac));
            this.sweepEnabled = true;
            this.sweepColor = color;
            this.sweepProgress = clamped;
            if (animate && remainingMs > 80L && clamped < 0.995f) {
                sweepAnimator = ValueAnimator.ofFloat(clamped, 1f);
                sweepAnimator.setDuration(remainingMs);
                sweepAnimator.setInterpolator(new LinearInterpolator());
                sweepAnimator.addUpdateListener(anim -> {
                    long now = android.os.SystemClock.uptimeMillis();
                    float val = (Float) anim.getAnimatedValue();
                    sweepProgress = val;
                    if (val < 0.999f && now - lastSweepDrawMs < 30L) return;
                    lastSweepDrawMs = now;
                    invalidate();
                });
                sweepAnimator.start();
            } else {
                invalidate();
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
            if (sweepEnabled && Math.abs(sweepProgress - clamped) > 0.004f) {
                sweepProgress = clamped;
                invalidate();
            }
        }

        public void clearSweep() {
            if (sweepAnimator != null) {
                sweepAnimator.cancel();
                sweepAnimator = null;
            }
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

    /** Pure-Canvas EVA SeekBar track drawable supporting 4 switchable archetypes. */
    public static final class EvaSeekBarDrawable extends Drawable {
        private final int style;
        private final boolean emergency;
        private final float dp;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Path clipPath = new Path();

        public EvaSeekBarDrawable(int style, boolean emergency, float dp) {
            this.style = style;
            this.emergency = emergency;
            this.dp = dp;
            fillPaint.setStyle(Paint.Style.FILL);
            strokePaint.setStyle(Paint.Style.STROKE);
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

            if (style == SEEK_CELL_SYNC) {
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
            } else if (style == SEEK_SYNC_CELL_GRID) {
                // 同步率能量格：18-degree slanted uniform capacitor cells (filled vs hollow outline)
                float cellH = Math.min(h * 0.66f, 11.5f * dp);
                float top = cy - cellH * 0.5f;
                float bot = cy + cellH * 0.5f;
                float slant = cellH * 0.34f;
                float cellW = 7.2f * dp;
                float gap = 3.0f * dp;
                float step = cellW + gap;
                int count = Math.max(1, (int) ((w - slant) / step));
                int dimOutline = Color.rgb(74, 62, 112);
                int highlightCol = Color.argb(110, 255, 255, 255);
                strokePaint.setStrokeWidth(1.05f * dp);
                for (int i = 0; i < count; i++) {
                    float x0 = b.left + i * step;
                    float cxMid = x0 + cellW * 0.5f + slant * 0.5f;
                    path.reset();
                    path.moveTo(x0 + slant, top);
                    path.lineTo(x0 + slant + cellW, top);
                    path.lineTo(x0 + cellW, bot);
                    path.lineTo(x0, bot);
                    path.close();
                    if (cxMid <= splitX) {
                        fillPaint.setColor(activeCol);
                        canvas.drawPath(path, fillPaint);
                        strokePaint.setColor(highlightCol);
                        canvas.drawLine(x0 + slant + 0.8f * dp, top + 0.8f * dp,
                                x0 + slant + cellW - 0.8f * dp, top + 0.8f * dp, strokePaint);
                    } else {
                        strokePaint.setColor(dimOutline);
                        canvas.drawPath(path, strokePaint);
                    }
                }
            } else if (style == SEEK_HAZARD_STRIPE) {
                float slotH = Math.min(h * 0.66f, 11.5f * dp);
                float top = cy - slotH * 0.5f;
                float bot = cy + slotH * 0.5f;
                float ch = 3.5f * dp;
                clipPath.reset();
                clipPath.moveTo(b.left + ch, top);
                clipPath.lineTo(b.right - ch, top);
                clipPath.lineTo(b.right, top + ch);
                clipPath.lineTo(b.right, bot - ch);
                clipPath.lineTo(b.right - ch, bot);
                clipPath.lineTo(b.left + ch, bot);
                clipPath.lineTo(b.left, bot - ch);
                clipPath.lineTo(b.left, top + ch);
                clipPath.close();

                canvas.save();
                canvas.clipPath(clipPath);
                fillPaint.setColor(Color.rgb(20, 14, 12));
                canvas.drawRect(b.left, top, b.right, bot, fillPaint);

                float step = 9.0f * dp;
                float sw = 4.6f * dp;
                int litStripe = emergency ? COLOR_EMERGENCY_RED : Color.rgb(255, 136, 0);
                int dimStripe = Color.rgb(58, 51, 42);
                for (float sx = b.left - step; sx < b.right + step; sx += step) {
                    boolean lit = (sx + sw) <= splitX;
                    fillPaint.setColor(lit ? litStripe : dimStripe);
                    path.reset();
                    path.moveTo(sx + slotH * 0.55f, top);
                    path.lineTo(sx + slotH * 0.55f + sw, top);
                    path.lineTo(sx + sw, bot);
                    path.lineTo(sx, bot);
                    path.close();
                    canvas.drawPath(path, fillPaint);
                }
                canvas.restore();

                strokePaint.setStrokeWidth(1.1f * dp);
                strokePaint.setColor(emergency ? COLOR_EMERGENCY_RED : Color.rgb(180, 100, 18));
                canvas.drawPath(clipPath, strokePaint);
            } else {
                // SEEK_DUAL_FIBER（雙軌光纖）：平行雙軌＋亮色臍帶主芯＋未播放虛線暗軌
                float halfGap = Math.min(h * 0.28f, 4.8f * dp);
                float railTop = cy - halfGap;
                float railBot = cy + halfGap;
                float railStroke = 1.15f * dp;
                int activeRail = Color.argb(175, Color.red(activeCol), Color.green(activeCol), Color.blue(activeCol));
                int dimRail = Color.rgb(72, 62, 106);
                strokePaint.setStrokeWidth(railStroke);
                // Unplayed rails
                strokePaint.setColor(dimRail);
                canvas.drawLine(splitX, railTop, b.right, railTop, strokePaint);
                canvas.drawLine(splitX, railBot, b.right, railBot, strokePaint);
                // Played rails
                if (splitX > b.left) {
                    strokePaint.setColor(activeRail);
                    canvas.drawLine(b.left, railTop, splitX, railTop, strokePaint);
                    canvas.drawLine(b.left, railBot, splitX, railBot, strokePaint);
                    float coreHalf = 1.6f * dp;
                    fillPaint.setColor(activeCol);
                    canvas.drawRect(b.left, cy - coreHalf, splitX, cy + coreHalf, fillPaint);
                }
                // Subtle dashed center line for unplayed section
                float dashLen = 5.0f * dp;
                float dashGap = 4.0f * dp;
                strokePaint.setStrokeWidth(1.2f * dp);
                strokePaint.setColor(Color.rgb(92, 80, 130));
                for (float dx = splitX + 4f * dp; dx < b.right; dx += dashLen + dashGap) {
                    float xEnd = Math.min(b.right, dx + dashLen);
                    if (xEnd > dx) canvas.drawLine(dx, cy, xEnd, cy, strokePaint);
                }
            }
        }

        @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); strokePaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); strokePaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Matching pure-Canvas playhead thumb for each of the 4 EVA SeekBar styles. */
    public static final class EvaSeekThumbDrawable extends Drawable {
        private final int style;
        private final boolean emergency;
        private final float dp;
        private final int sizeW;
        private final int sizeH;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public EvaSeekThumbDrawable(int style, boolean emergency, float dp) {
            this.style = style;
            this.emergency = emergency;
            this.dp = dp;
            this.sizeW = Math.round((style == SEEK_DUAL_FIBER ? 14f : 12f) * dp);
            this.sizeH = Math.round(20f * dp);
        }

        @Override public int getIntrinsicWidth() { return sizeW; }
        @Override public int getIntrinsicHeight() { return sizeH; }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float cx = b.exactCenterX();
            float cy = b.exactCenterY();
            if (style == SEEK_CELL_SYNC) {
                // Tall crisp white I-beam blade marker
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                canvas.drawRect(cx - 1.3f * dp, b.top + 1.5f * dp, cx + 1.3f * dp, b.bottom - 1.5f * dp, paint);
                canvas.drawRect(cx - 3.6f * dp, b.top + 1.5f * dp, cx + 3.6f * dp, b.top + 3.2f * dp, paint);
                canvas.drawRect(cx - 3.6f * dp, b.bottom - 3.2f * dp, cx + 3.6f * dp, b.bottom - 1.5f * dp, paint);
            } else if (style == SEEK_SYNC_CELL_GRID) {
                // Slanted blade marker matching the 18-degree capacitor cell angle
                int c = emergency ? COLOR_EMERGENCY_RED : COLOR_GREEN;
                float halfH = Math.max(4f * dp, b.height() * 0.44f);
                float slant = halfH * 0.34f;
                float halfW = 1.6f * dp;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(c);
                path.reset();
                path.moveTo(cx + slant - halfW, cy - halfH);
                path.lineTo(cx + slant + halfW, cy - halfH);
                path.lineTo(cx - slant + halfW, cy + halfH);
                path.lineTo(cx - slant - halfW, cy + halfH);
                path.close();
                canvas.drawPath(path, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(0.9f * dp);
                paint.setColor(Color.WHITE);
                canvas.drawLine(cx + slant, cy - halfH + 1f * dp, cx - slant, cy + halfH - 1f * dp, paint);
            } else if (style == SEEK_HAZARD_STRIPE) {
                // Crisp red I-bracket marker
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(COLOR_EMERGENCY_RED);
                canvas.drawRect(cx - 1.4f * dp, b.top + 1.5f * dp, cx + 1.4f * dp, b.bottom - 1.5f * dp, paint);
                canvas.drawRect(cx - 4.0f * dp, b.top + 1.5f * dp, cx + 4.0f * dp, b.top + 3.4f * dp, paint);
                canvas.drawRect(cx - 4.0f * dp, b.bottom - 3.4f * dp, cx + 4.0f * dp, b.bottom - 1.5f * dp, paint);
            } else {
                // SEEK_DUAL_FIBER: crisp glowing diamond connector between dual rails
                int c = emergency ? COLOR_EMERGENCY_RED : COLOR_GREEN;
                float r = 4.6f * dp;
                path.reset();
                path.moveTo(cx, cy - r);
                path.lineTo(cx + r, cy);
                path.lineTo(cx, cy + r);
                path.lineTo(cx - r, cy);
                path.close();
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(c);
                canvas.drawPath(path, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.0f * dp);
                paint.setColor(Color.WHITE);
                canvas.drawPath(path, paint);
            }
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
            RectF rf = new RectF(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
            canvas.drawRoundRect(rf, radius, radius, fillPaint);
            canvas.drawRoundRect(rf, radius, radius, barPaint);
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
    public static final class EvaEmergencyAlertBackdropView extends View {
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
            drawStripeBand(canvas, bandX0, topY, bandX1, topY + barH, COLOR_AMBER, 10f * dp, 4.8f * dp, stripePhase * 0.35f * phaseSign);
            drawStripeBand(canvas, bandX0, topY + bh - barH, bandX1, topY + bh, COLOR_AMBER, 10f * dp, 4.8f * dp, -stripePhase * 0.35f * phaseSign);
            float safeW = textSafeX1 - textSafeX0;
            if (safeW < 28f * dp) return;
            textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            textPaint.setColor(COLOR_AMBER);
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
            strokePaint.setColor(COLOR_EMERGENCY_RED);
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
            textPaint.setColor(COLOR_EMERGENCY_RED);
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
            drawStripeBand(canvas, 0f, safeT, w, safeT + bandH, COLOR_EMERGENCY_RED, 22f * dp, 11f * dp, stripePhase);
            drawStripeBand(canvas, 0f, safeB - bandH, w, safeB, COLOR_EMERGENCY_RED, 22f * dp, 11f * dp, 1f - stripePhase);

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
                int stColor = waveProgress < 0.85f ? COLOR_EMERGENCY_RED : COLOR_AMBER;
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


