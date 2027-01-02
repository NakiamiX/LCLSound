package com.lclsound.player;

import android.graphics.Color;

/**
 * Immutable MAGI Design System 2.0 token contract & single source of truth for display order.
 * (Upgraded from Theme 2.0 V148 color tokens in V173 — Direction B: EVA Cinematic Cockpit.)
 *
 * Persisted IDs MUST remain identical to legacy PlaybackPrefs KEY_UI_THEME values (0/1/2)
 * so upgrading users never have their saved theme scrambled:
 *   - 0 = EVA-00 蒼藍 (THEME_UNIT_00, V200 default)
 *   - 1 = EVA-01 懸浮 (THEME_UNIT_01)
 *   - 2 = EVA-02 紅蓮 (THEME_UNIT_02)
 *
 * Fixed UI button display order (V200 aligned IDs):
 *   1. EVA-00 蒼藍 (ID 0, default)
 *   2. EVA-01 懸浮 (ID 1)
 *   3. EVA-02 紅蓮 (ID 2)
 */
public final class UiThemeSpec {

    public static final int ID_UNIT_02 = EvaThemeViews.THEME_UNIT_02;            // 2
    public static final int ID_UNIT_00 = EvaThemeViews.THEME_UNIT_00;            // 0
    public static final int ID_UNIT_01 = EvaThemeViews.THEME_UNIT_01;  // 1
    static final int DEFAULT_THEME_ID = ID_UNIT_00;

    // UI button order decoupled from persisted IDs
    public static final int[] DISPLAY_ORDER = {ID_UNIT_00, ID_UNIT_01, ID_UNIT_02};

    // Shared spacing scale (dp) — single structural skeleton across all 3 units
    static final int SPACE_XS_DP = 4;
    static final int SPACE_SM_DP = 8;
    static final int SPACE_MD_DP = 12;
    static final int SPACE_LG_DP = 16;

    // Color tokens
    public final int id;
    final String label;
    public final String toastName;
    final int bgBase;
    public final int panelFill;
    public final int panelStroke;
    public final int primary;
    final int secondary;
    final int dimStroke;
    final int mutedText;
    final int pillInactiveFill;
    final int pillInactiveStroke;
    final int seekStart;
    final int seekEnd;
    public final boolean roundPlayButton;

    // MAGI Design System 2.0 structural, typography, restraint & motion tokens
    public final float titleLetterSpacing;
    public final float subtitleLetterSpacing;
    final float telemetryLetterSpacing;
    public final int panelChamferDp;
    public final float panelStrokeDp;
    final int tacGridMajorAlpha;
    final int tacGridMinorAlpha;
    final int tacCrosshairAlpha;
    final int tacRadarBaseAlpha;
    final int tacRadarPulseAlpha;
    final int tacCornerAlpha;
    final float tacStrokeScale;
    final float energyPulseScale;
    public final int motionFastMs;
    public final int motionStdMs;
    public final int motionSlowMs;

    private UiThemeSpec(
            int id, String label, String toastName,
            int bgBase, int panelFill, int panelStroke,
            int primary, int secondary, int dimStroke, int mutedText,
            int pillInactiveFill, int pillInactiveStroke,
            int seekStart, int seekEnd, boolean roundPlayButton,
            float titleLetterSpacing, float subtitleLetterSpacing, float telemetryLetterSpacing,
            int panelChamferDp, float panelStrokeDp,
            int tacGridMajorAlpha, int tacGridMinorAlpha, int tacCrosshairAlpha,
            int tacRadarBaseAlpha, int tacRadarPulseAlpha, int tacCornerAlpha,
            float tacStrokeScale, float energyPulseScale,
            int motionFastMs, int motionStdMs, int motionSlowMs) {
        this.id = id;
        this.label = label;
        this.toastName = toastName;
        this.bgBase = bgBase;
        this.panelFill = panelFill;
        this.panelStroke = panelStroke;
        this.primary = primary;
        this.secondary = secondary;
        this.dimStroke = dimStroke;
        this.mutedText = mutedText;
        this.pillInactiveFill = pillInactiveFill;
        this.pillInactiveStroke = pillInactiveStroke;
        this.seekStart = seekStart;
        this.seekEnd = seekEnd;
        this.roundPlayButton = roundPlayButton;
        this.titleLetterSpacing = titleLetterSpacing;
        this.subtitleLetterSpacing = subtitleLetterSpacing;
        this.telemetryLetterSpacing = telemetryLetterSpacing;
        this.panelChamferDp = panelChamferDp;
        this.panelStrokeDp = panelStrokeDp;
        this.tacGridMajorAlpha = tacGridMajorAlpha;
        this.tacGridMinorAlpha = tacGridMinorAlpha;
        this.tacCrosshairAlpha = tacCrosshairAlpha;
        this.tacRadarBaseAlpha = tacRadarBaseAlpha;
        this.tacRadarPulseAlpha = tacRadarPulseAlpha;
        this.tacCornerAlpha = tacCornerAlpha;
        this.tacStrokeScale = tacStrokeScale;
        this.energyPulseScale = energyPulseScale;
        this.motionFastMs = motionFastMs;
        this.motionStdMs = motionStdMs;
        this.motionSlowMs = motionSlowMs;
    }

    // EVA-00: calm precision, tighter hairline geometry, crisp cool restraint
    static final UiThemeSpec UNIT_00 = new UiThemeSpec(
            ID_UNIT_00,
            "EVA-00 蒼藍",
            "EVA-00 蒼藍",
            EvaThemeViews.COLOR_UNIT00_BG,
            Color.argb(214, 6, 13, 24),
            Color.argb(176, 118, 198, 242),
            EvaThemeViews.COLOR_UNIT00_PRIMARY,
            EvaThemeViews.COLOR_UNIT00_SECONDARY,
            Color.argb(150, 96, 182, 234),
            Color.rgb(176, 200, 220),
            Color.rgb(8, 18, 32),
            Color.argb(128, 96, 182, 234),
            EvaThemeViews.COLOR_UNIT00_PRIMARY,
            EvaThemeViews.COLOR_UNIT00_SECONDARY,
            true,
            -0.01f, 0.02f, 0.08f,
            8, 1.0f,
            30, 12, 42,
            18, 12, 62,
            0.88f, 0.92f,
            120, 180, 300
    );

    // EVA-01 (default): poised floating depth, dual purple/green vitality
    static final UiThemeSpec UNIT_01 = new UiThemeSpec(
            ID_UNIT_01,
            "EVA-01 懸浮",
            "EVA-01 懸浮",
            EvaThemeViews.COLOR_BG_OLED,
            Color.argb(198, 10, 9, 20),
            Color.argb(168, 138, 92, 232),
            EvaThemeViews.COLOR_PURPLE,
            EvaThemeViews.COLOR_GREEN,
            Color.rgb(74, 46, 132),
            Color.rgb(172, 164, 202),
            Color.rgb(20, 16, 36),
            Color.rgb(74, 46, 132),
            EvaThemeViews.COLOR_PURPLE,
            EvaThemeViews.COLOR_GREEN,
            false,
            -0.02f, 0.015f, 0.06f,
            10, 1.2f,
            28, 11, 38,
            18, 14, 58,
            1.0f, 1.0f,
            140, 220, 360
    );

    // EVA-02: sharp chamfered presence, decisive speed-line pulse
    static final UiThemeSpec UNIT_02 = new UiThemeSpec(
            ID_UNIT_02,
            "EVA-02 紅蓮",
            "EVA-02 紅蓮",
            EvaThemeViews.COLOR_UNIT02_BG,
            Color.argb(218, 18, 8, 9),
            Color.argb(188, 255, 86, 48),
            EvaThemeViews.COLOR_UNIT02_PRIMARY,
            EvaThemeViews.COLOR_UNIT02_SECONDARY,
            Color.argb(162, 255, 92, 52),
            Color.rgb(214, 170, 160),
            Color.rgb(24, 11, 12),
            Color.argb(136, 255, 92, 52),
            EvaThemeViews.COLOR_UNIT02_PRIMARY,
            EvaThemeViews.COLOR_UNIT02_SECONDARY,
            false,
            -0.015f, 0.025f, 0.07f,
            12, 1.35f,
            34, 14, 46,
            20, 16, 66,
            1.08f, 1.18f,
            110, 170, 280
    );

    public static UiThemeSpec of(int themeId) {
        if (themeId == ID_UNIT_00) return UNIT_00;
        if (themeId == ID_UNIT_02) return UNIT_02;
        return UNIT_01;
    }

    static int displayIndexOf(int themeId) {
        for (int i = 0; i < DISPLAY_ORDER.length; i++) {
            if (DISPLAY_ORDER[i] == themeId) return i;
        }
        return 1; // EVA-01 懸浮 (default center slot)
    }
}
