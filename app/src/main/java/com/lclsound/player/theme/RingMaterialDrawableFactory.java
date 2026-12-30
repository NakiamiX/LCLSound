package com.lclsound.player.theme;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import com.lclsound.player.BuildConfig;
import com.lclsound.player.EvaThemeViews;

/**
 * Stage 2 extracted Drawable factory for switchable ring materials
 * (0=Classic chamfer, 1=Liquid Glass, 2=Floating Halo, 3=Ceramic).
 * Strictly preserves every RGBA, corner radius, orientation, and stroke width from V195.
 * Zero Activity Context retention; API 22 compatible.
 */
public final class RingMaterialDrawableFactory {

    private RingMaterialDrawableFactory() {}

    public static Drawable makeButtonDrawable(int ringStyle, int accent, float dp, boolean isPlayButton) {
        GradientDrawable gd = new GradientDrawable();
        int ar = Color.red(accent), ag = Color.green(accent), ab = Color.blue(accent);
        if (ringStyle == 1) {
            gd.setShape(isPlayButton ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
            if (!isPlayButton) gd.setCornerRadius(10f * dp);
            gd.setColors(isPlayButton
                    ? new int[]{Color.argb(72, 255, 255, 255), Color.argb(108, 14, 18, 28), Color.argb(92, ar / 2, ag / 2, ab / 2)}
                    : new int[]{Color.argb(46, 255, 255, 255), Color.argb(42, 12, 16, 26)});
            gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            gd.setStroke(Math.max(1, Math.round((isPlayButton ? 1.3f : 0.9f) * dp)),
                    Color.argb(isPlayButton ? 215 : 132, 240, 246, 255));
        } else if (ringStyle == 2) {
            gd.setShape(isPlayButton ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
            if (!isPlayButton) gd.setCornerRadius(14f * dp);
            gd.setColor(isPlayButton ? Color.argb(102, ar, ag, ab) : Color.argb(34, 255, 255, 255));
            gd.setStroke(Math.max(1, Math.round((isPlayButton ? 1.2f : 0.7f) * dp)),
                    Color.argb(isPlayButton ? 175 : 58, 255, 255, 255));
        } else {
            gd.setShape(isPlayButton ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
            if (!isPlayButton) gd.setCornerRadius(6f * dp);
            gd.setColors(isPlayButton
                    ? new int[]{Color.argb(222, 42, 46, 58), Color.argb(236, 18, 20, 28)}
                    : new int[]{Color.argb(115, 36, 40, 52), Color.argb(148, 20, 22, 30)});
            gd.setOrientation(GradientDrawable.Orientation.TL_BR);
            gd.setStroke(Math.max(1, Math.round((isPlayButton ? 1.8f : 1.0f) * dp)),
                    Color.argb(isPlayButton ? 235 : 155, 232, 236, 246));
        }
        return gd;
    }

    public static Drawable makeTopPadDrawable(int ringStyle, int accent, float dp) {
        if (ringStyle != 1 && ringStyle != 3) return null;
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius((ringStyle == 1 ? 12f : 9f) * dp);
        if (ringStyle == 1) {
            gd.setColor(Color.argb(42, 255, 255, 255));
            gd.setStroke(Math.max(1, Math.round(0.9f * dp)), Color.argb(128, 240, 246, 255));
        } else {
            gd.setColor(Color.argb(158, 26, 30, 40));
            gd.setStroke(Math.max(1, Math.round(1.0f * dp)), Color.argb(192, 232, 238, 248));
        }
        return gd;
    }

    public static Drawable makeChipDrawable(int ringStyle, boolean active, int fill, int stroke,
                                            float chamferPx, float strokePx, float dp) {
        if (ringStyle == 0) {
            return new EvaThemeViews.ChamferButtonDrawable(fill, stroke, chamferPx, strokePx);
        }
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        int sr = Color.red(stroke), sg = Color.green(stroke), sb = Color.blue(stroke);
        if (ringStyle == 1) {
            gd.setCornerRadius(10f * dp);
            gd.setColor(active ? Color.argb(122, sr / 3, sg / 3, sb / 3) : Color.argb(38, 255, 255, 255));
            gd.setStroke(Math.max(1, Math.round((active ? 1.15f : 0.8f) * dp)),
                    active ? Color.argb(195, sr, sg, sb) : Color.argb(66, 240, 246, 255));
        } else if (ringStyle == 2) {
            gd.setCornerRadius(14f * dp);
            gd.setColor(active ? Color.argb(110, sr / 2, sg / 2, sb / 2) : Color.argb(28, 255, 255, 255));
            gd.setStroke(active ? Math.max(1, Math.round(1.0f * dp)) : 0,
                    active ? Color.argb(150, sr, sg, sb) : Color.TRANSPARENT);
        } else {
            gd.setCornerRadius(8f * dp);
            gd.setColor(active ? Color.argb(180, 42, 46, 58) : Color.argb(110, 24, 28, 36));
            gd.setStroke(Math.max(1, Math.round((active ? 1.25f : 0.8f) * dp)),
                    active ? Color.argb(220, 232, 238, 248) : Color.argb(72, 210, 216, 228));
        }
        return gd;
    }

    public static Drawable makeDrawerDrawable(int ringStyle, int panelFill, int panelStroke, int accent,
                                              float chamferPx, float strokePx, float dp,
                                              boolean glassBoost, boolean bottomSheet) {
        if (ringStyle == 0) {
            return new EvaThemeViews.GlassPanelDrawable(panelFill, panelStroke, accent, chamferPx, strokePx, glassBoost);
        }
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        if (ringStyle == 1) {
            float r = (bottomSheet ? 22f : 18f) * dp;
            gd.setCornerRadii(bottomSheet ? new float[]{r, r, r, r, 0f, 0f, 0f, 0f}
                    : new float[]{r, r, r, r, r, r, r, r});
            gd.setColors(new int[]{Color.argb(218, 18, 22, 32), Color.argb(232, 10, 12, 18)});
            gd.setStroke(Math.max(1, Math.round(1.0f * dp)), Color.argb(115, 240, 246, 255));
        } else if (ringStyle == 2) {
            float r = (bottomSheet ? 24f : 20f) * dp;
            gd.setCornerRadii(bottomSheet ? new float[]{r, r, r, r, 0f, 0f, 0f, 0f}
                    : new float[]{r, r, r, r, r, r, r, r});
            gd.setColors(new int[]{Color.argb(226, 14, 16, 24), Color.argb(238, 8, 9, 14)});
            gd.setStroke(Math.max(1, Math.round(0.8f * dp)), Color.argb(46, 255, 255, 255));
        } else {
            float r = (bottomSheet ? 14f : 12f) * dp;
            gd.setCornerRadii(bottomSheet ? new float[]{r, r, r, r, 0f, 0f, 0f, 0f}
                    : new float[]{r, r, r, r, r, r, r, r});
            gd.setColors(new int[]{Color.argb(236, 24, 28, 38), Color.argb(244, 14, 16, 22)});
            gd.setStroke(Math.max(1, Math.round(1.2f * dp)), Color.argb(172, 228, 234, 246));
        }
        return gd;
    }
}
