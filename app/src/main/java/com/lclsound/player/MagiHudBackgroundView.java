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


public final class MagiHudBackgroundView extends View {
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
    private final Path hexPath = new Path();
    private boolean ambientBlurEnabled = true;
    private boolean carLiteMode = false;
    private long lastAmbientFadeFrameMs = 0L;
    public void setCarLiteMode(boolean enabled) {
        this.carLiteMode = enabled;
    }
    private int ambientAccentColor = EvaThemeViews.COLOR_PURPLE;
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
    private boolean immersiveMode = false;
    private boolean emergencyMode = false;
    private boolean hideMidDivider = false;
    private float overrideDockTop = -1f;
    private float overrideDockBottom = -1f;

    public void setImmersiveMode(boolean enabled) {
        if (this.immersiveMode != enabled) {
            this.immersiveMode = enabled;
            invalidate();
        }
    }

    public void setDockBounds(float top, float bottom) {
        if (Math.abs(this.overrideDockTop - top) > 0.5f || Math.abs(this.overrideDockBottom - bottom) > 0.5f) {
            this.overrideDockTop = top;
            this.overrideDockBottom = bottom;
            invalidate();
        }
    }
    private int themeMode = EvaThemeViews.THEME_UNIT_00;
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
            if (mode != EvaThemeViews.THEME_UNIT_00) {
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
    private int ambientSecondaryColor = EvaThemeViews.COLOR_GREEN;
    private int prevAmbientAccentColor = EvaThemeViews.COLOR_PURPLE;
    private int prevAmbientSecondaryColor = EvaThemeViews.COLOR_GREEN;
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
            nextAccent = EvaThemeViews.COLOR_PURPLE;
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
            ambientAccentColor = EvaThemeViews.COLOR_PURPLE;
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

            int darkBase = blendColors(EvaThemeViews.COLOR_BG_OLED, glowA, 0.26f);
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
                int darkTop = blendColors(EvaThemeViews.COLOR_BG_OLED, activeA, 0.28f);
                int darkBot = blendColors(EvaThemeViews.COLOR_BG_OLED, activeB, 0.16f);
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
        // In immersive mode (bottom dock hidden), keep the ambient background uniform to the bottom edge.
        if (immersiveMode) {
            return;
        }
        // Smooth multi-stop bottom scrim from 78% height, reaching 100% opaque COLOR_BG_OLED
        // by 94% height so the entire system nav / gesture-bar zone sits on uniform OLED black.
        float scrimTop = h * 0.78f;
        if (bottomScrimShader == null || Math.abs(bottomScrimCachedH - h) > 0.5f) {
            bottomScrimCachedH = h;
            int br = Color.red(EvaThemeViews.COLOR_BG_OLED);
            int bg = Color.green(EvaThemeViews.COLOR_BG_OLED);
            int bb = Color.blue(EvaThemeViews.COLOR_BG_OLED);
            bottomScrimShader = new LinearGradient(
                    0, scrimTop, 0, h,
                    new int[]{
                            Color.argb(0, br, bg, bb),
                            Color.argb(115, br, bg, bb),
                            Color.argb(225, br, bg, bb),
                            EvaThemeViews.COLOR_BG_OLED,
                            EvaThemeViews.COLOR_BG_OLED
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

        int baseColor = flashEnteringCombat ? Color.rgb(255, 59, 48) : EvaThemeViews.COLOR_GREEN;
        int hiColor = flashEnteringCombat ? EvaThemeViews.COLOR_AMBER : Color.rgb(186, 128, 255);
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
        if (themeMode == EvaThemeViews.THEME_UNIT_00) {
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
        bgPaint.setColor(EvaThemeViews.COLOR_BG_OLED);
        canvas.drawRect(0, 0, w, h, bgPaint);
        drawAmbientBackdrop(canvas, w, h);

        int accentPrimary = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_GREEN;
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
            fillPaint.setColor(i % 2 == 0 ? EvaThemeViews.COLOR_PURPLE : Color.rgb(176, 124, 245));
            float bx = eqX + i * 3.8f * dp;
            float bh = eqH[i] * dp * 0.75f;
            canvas.drawRect(bx, eqBaseY - bh, bx + 2.3f * dp, eqBaseY, fillPaint);
        }

        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setColor(Color.rgb(244, 242, 255));
        textPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
        textPaint.setTextSize(17 * dp);
        canvas.drawText("LCL Sound", 54 * dp, portrait ? 30 * dp : 26 * dp, textPaint);

        textPaint.setColor(EvaThemeViews.COLOR_TEXT_MUTED);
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
            bgPaint.setColor(EvaThemeViews.COLOR_BG_OLED);
            canvas.drawRect(w * 0.50f - statusW * 0.5f, centerLineY - 7 * dp,
                    w * 0.50f + statusW * 0.5f, centerLineY + 5 * dp, bgPaint);
            textPaint.setColor(emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : Color.rgb(168, 164, 192));
            canvas.drawText(statusStr, w * 0.50f, centerLineY + 2.5f * dp, textPaint);

            // Smoked-glass subtle backing for right lyric panel when ambient blur is active
            if (ambientBlurEnabled && ambientBlurBitmap != null && !ambientBlurBitmap.isRecycled() && !hideMidDivider) {
                float gx0 = w * 0.654f, gy0 = h * 0.245f, gx1 = w * 0.976f, gy1 = h * 0.725f;
                washPaint.setColor(Color.argb(96, 8, 7, 16));
                canvas.drawRect(gx0, gy0, gx1, gy1, washPaint);
                linePaint.setStrokeWidth(1.0f * dp);
                int ac = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : ambientAccentColor;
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

        int stripeColor = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_AMBER;
        drawHazardStripes(canvas, 24 * dp, h - m - 5 * dp, 72 * dp, 3.8f * dp, stripeColor);
        drawHazardStripes(canvas, w - 96 * dp, h - m - 5 * dp, 72 * dp, 3.8f * dp, stripeColor);
    }

    private void drawMagi2(Canvas canvas, float w, float h) {
        boolean portrait = h > w;

        bgPaint.setColor(EvaThemeViews.COLOR_BG_OLED);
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
            fillPaint.setColor(i % 2 == 0 ? EvaThemeViews.COLOR_PURPLE : Color.rgb(184, 126, 255));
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

        textPaint.setColor(EvaThemeViews.COLOR_TEXT_MUTED);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setTextSize(8.2f * dp);
        canvas.drawText("MAGI MELCHIOR-1 // LCL RADAR", 55 * dp, portrait ? 41 * dp : 35 * dp, textPaint);

        float barY = portrait ? 50 * dp : 44 * dp;
        int accentPrimary = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_GREEN;
        float nervW = Math.round((portrait ? 54f : 64f) * dp * 280f / 262f);
        float gearLeft = w - 16f * dp - nervW - 10f * dp - 28f * dp;
        float accentGreenEnd = portrait ? Math.min(w * 0.28f, gearLeft - 48f * dp) : w * 0.135f;
        float accentPurpleEnd = portrait ? Math.max(accentGreenEnd + 24f * dp, gearLeft - 18f * dp) : w * 0.242f;
        fillPaint.setColor(accentPrimary);
        canvas.drawRect(18 * dp, barY, accentGreenEnd, barY + 3.2f * dp, fillPaint);

        linePaint.setStrokeWidth(1.5f * dp);
        linePaint.setColor(EvaThemeViews.COLOR_PURPLE);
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
            bgPaint.setColor(EvaThemeViews.COLOR_BG_OLED);
            canvas.drawRect(w * 0.50f - statusW * 0.5f, centerLineY - 7 * dp,
                    w * 0.50f + statusW * 0.5f, centerLineY + 5 * dp, bgPaint);
            textPaint.setColor(emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : Color.rgb(112, 224, 96));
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

        int stripeColor = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_AMBER;
        drawHazardStripes(canvas, 28 * dp, h - 7 * dp, 76 * dp, 4.5f * dp, stripeColor);
        drawHazardStripes(canvas, w - 104 * dp, h - 7 * dp, 76 * dp, 4.5f * dp, stripeColor);
    }

    private void drawFloatingCockpit(Canvas canvas, float w, float h) {
        boolean portrait = h > w;
        boolean isUnit02 = (themeMode == EvaThemeViews.THEME_UNIT_02);
        boolean isUnit00 = (themeMode == EvaThemeViews.THEME_UNIT_00);

        bgPaint.setColor(isUnit02 ? EvaThemeViews.COLOR_UNIT02_BG : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_BG : EvaThemeViews.COLOR_BG_OLED));
        canvas.drawRect(0, 0, w, h, bgPaint);
        drawAmbientBackdrop(canvas, w, h);

        int accent = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED
                : (isUnit02 ? EvaThemeViews.COLOR_UNIT02_SECONDARY : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_PRIMARY : EvaThemeViews.COLOR_GREEN));
        int badgePrimary = emergencyMode ? EvaThemeViews.COLOR_EMERGENCY_RED
                : (isUnit02 ? EvaThemeViews.COLOR_UNIT02_PRIMARY : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_PRIMARY : Color.rgb(124, 82, 214)));
        int structCol = emergencyMode
                ? Color.argb(170, 236, 48, 56)
                : (isUnit02 ? Color.argb(175, 255, 59, 48)
                : (isUnit00 ? Color.argb(165, 56, 189, 248)
                : (hasActiveAmbientBlur() ? Color.argb(150, Color.red(ambientAccentColor), Color.green(ambientAccentColor), Color.blue(ambientAccentColor))
                                          : Color.argb(165, 124, 82, 214))));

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
