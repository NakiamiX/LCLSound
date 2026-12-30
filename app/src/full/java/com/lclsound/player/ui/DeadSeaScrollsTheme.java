package com.lclsound.player.ui;

import android.graphics.Color;

/**
 * Palette & tab constants extracted from full-flavor DeadSeaScrollsDialog (Stage 3A).
 * Strictly isolated inside app/src/full/ so carLite stays untouched.
 */
public final class DeadSeaScrollsTheme {

    public static final int TAB_VERSIONS = 0;
    public static final int TAB_FIXES = 1;
    public static final int TAB_TIMELINE = 2;
    public static final int TAB_STATUS = 3;
    public static final int TAB_RUNTIME = 4;

    public static final int COLOR_BG = Color.argb(246, 10, 9, 18);
    public static final int COLOR_CARD_BG = Color.argb(210, 18, 16, 26);
    public static final int COLOR_AMBER = Color.rgb(238, 174, 72);
    public static final int COLOR_AMBER_SOFT = Color.rgb(236, 198, 122);
    public static final int COLOR_VIOLET = Color.rgb(122, 86, 206);
    public static final int COLOR_GREEN = Color.rgb(72, 232, 122);
    public static final int COLOR_TEXT = Color.rgb(228, 224, 240);
    public static final int COLOR_MUTED = Color.rgb(156, 148, 184);
    public static final int COLOR_NERV_RED = Color.rgb(218, 52, 68);
    public static final int COLOR_NERV_RED_SOFT = Color.rgb(242, 118, 126);
    public static final int COLOR_ALERT_BG = Color.argb(220, 28, 12, 18);

    public static float scaleSp(float baseSp, boolean carLowResMode) {
        return carLowResMode ? Math.max(9.5f, baseSp - 2f) : baseSp;
    }

    private DeadSeaScrollsTheme() {}
}
