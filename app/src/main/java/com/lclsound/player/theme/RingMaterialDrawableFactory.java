package com.lclsound.player.theme;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

/**
 * Drawable factory for the unified Floating Halo ring material (V312 Less is More).
 * Classic (0), Liquid Glass (1), and Ceramic (3) branches were removed per user request.
 * Zero Activity Context retention; API 22 compatible.
 */
public final class RingMaterialDrawableFactory {

    private RingMaterialDrawableFactory() {}

    public static Drawable makeButtonDrawable(int ringStyle, int accent, float dp, boolean isPlayButton) {
        GradientDrawable gd = new GradientDrawable();
        int ar = Color.red(accent), ag = Color.green(accent), ab = Color.blue(accent);
        gd.setShape(isPlayButton ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        if (!isPlayButton) gd.setCornerRadius(14f * dp);
        gd.setColor(isPlayButton ? Color.argb(102, ar, ag, ab) : Color.argb(34, 255, 255, 255));
        gd.setStroke(Math.max(1, Math.round((isPlayButton ? 1.2f : 0.7f) * dp)),
                Color.argb(isPlayButton ? 175 : 58, 255, 255, 255));
        return gd;
    }

    public static Drawable makeTopPadDrawable(int ringStyle, int accent, float dp) {
        return null;
    }

    public static Drawable makeChipDrawable(int ringStyle, boolean active, int fill, int stroke,
                                            float chamferPx, float strokePx, float dp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        int sr = Color.red(stroke), sg = Color.green(stroke), sb = Color.blue(stroke);
        gd.setCornerRadius(14f * dp);
        gd.setColor(active ? Color.argb(110, sr / 2, sg / 2, sb / 2) : Color.argb(28, 255, 255, 255));
        gd.setStroke(active ? Math.max(1, Math.round(1.0f * dp)) : 0,
                active ? Color.argb(150, sr, sg, sb) : Color.TRANSPARENT);
        return gd;
    }

    public static Drawable makeDrawerDrawable(int ringStyle, int panelFill, int panelStroke, int accent,
                                              float chamferPx, float strokePx, float dp,
                                              boolean glassBoost, boolean bottomSheet) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        float r = (bottomSheet ? 24f : 20f) * dp;
        gd.setCornerRadii(bottomSheet ? new float[]{r, r, r, r, 0f, 0f, 0f, 0f}
                : new float[]{r, r, r, r, r, r, r, r});
        gd.setColors(new int[]{Color.argb(226, 14, 16, 24), Color.argb(238, 8, 9, 14)});
        gd.setStroke(Math.max(1, Math.round(0.8f * dp)), Color.argb(46, 255, 255, 255));
        return gd;
    }
}
