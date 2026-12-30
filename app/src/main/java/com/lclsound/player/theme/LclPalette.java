package com.lclsound.player.theme;

import android.graphics.Color;

/**
 * Stage 2 extracted theme color palette & mode constants for LCL Sound.
 * Zero Context references; strictly identical RGB/ARGB values to V195 EvaThemeViews.
 */
public final class LclPalette {

    // V200 aligned numeric IDs matching real EVA unit designations: 0=EVA-00, 1=EVA-01, 2=EVA-02
    public static final int THEME_MAGI_2 = 0;            // EVA-00 蒼藍 (V200 default)
    public static final int THEME_FLOATING_COCKPIT = 1;  // EVA-01 懸浮
    public static final int THEME_MAGI_3 = 2;            // EVA-02 紅蓮

    public static final int COLOR_BG_OLED = Color.rgb(4, 4, 7);
    public static final int COLOR_PANEL = Color.rgb(13, 11, 22);
    public static final int COLOR_PURPLE = Color.rgb(148, 74, 255);
    public static final int COLOR_PURPLE_DIM = Color.rgb(66, 40, 118);
    public static final int COLOR_GREEN = Color.rgb(57, 255, 20);
    public static final int COLOR_AMBER = Color.rgb(245, 166, 35);
    public static final int COLOR_EMERGENCY_RED = Color.rgb(236, 48, 56);
    public static final int COLOR_TEXT_MUTED = Color.rgb(148, 142, 176);

    public static final int COLOR_UNIT02_BG = Color.rgb(10, 6, 8);
    public static final int COLOR_UNIT02_PRIMARY = Color.rgb(255, 59, 48);
    public static final int COLOR_UNIT02_SECONDARY = Color.rgb(255, 149, 0);
    public static final int COLOR_UNIT02_DOCK = Color.argb(148, 20, 8, 10);

    public static final int COLOR_UNIT00_BG = Color.rgb(5, 10, 18);
    public static final int COLOR_UNIT00_PRIMARY = Color.rgb(56, 189, 248);
    public static final int COLOR_UNIT00_SECONDARY = Color.rgb(224, 242, 254);
    public static final int COLOR_UNIT00_DOCK = Color.argb(138, 7, 16, 28);

    private LclPalette() {}
}
