package com.lclsound.player;

import android.graphics.Color;

/**
 * Immutable Theme 2.0 token contract & single source of truth for display order (V148+).
 *
 * Persisted IDs MUST remain identical to legacy PlaybackPrefs KEY_UI_THEME values (0/1/2)
 * so upgrading users never have their saved theme scrambled:
 *   - 0 = EVA-02 紅蓮 (THEME_MAGI_3)
 *   - 1 = EVA-00 蒼藍 (THEME_MAGI_2)
 *   - 2 = EVA-01 懸浮 (THEME_FLOATING_COCKPIT, default for fresh installs)
 *
 * Fixed UI button display order (V147 spec):
 *   1. EVA-00 蒼藍 (ID 1)
 *   2. EVA-01 懸浮 (ID 2)
 *   3. EVA-02 紅蓮 (ID 0)
 */
final class UiThemeSpec {

    static final int ID_UNIT_02 = EvaThemeViews.THEME_MAGI_3;            // 0
    static final int ID_UNIT_00 = EvaThemeViews.THEME_MAGI_2;            // 1
    static final int ID_UNIT_01 = EvaThemeViews.THEME_FLOATING_COCKPIT;  // 2
    static final int DEFAULT_THEME_ID = ID_UNIT_01;

    // UI button order decoupled from persisted IDs
    static final int[] DISPLAY_ORDER = {ID_UNIT_00, ID_UNIT_01, ID_UNIT_02};

    final int id;
    final String label;
    final String toastName;
    final int bgBase;
    final int panelFill;
    final int panelStroke;
    final int primary;
    final int secondary;
    final int dimStroke;
    final int mutedText;
    final int pillInactiveFill;
    final int pillInactiveStroke;
    final int seekStart;
    final int seekEnd;
    final boolean roundPlayButton;

    private UiThemeSpec(
            int id, String label, String toastName,
            int bgBase, int panelFill, int panelStroke,
            int primary, int secondary, int dimStroke, int mutedText,
            int pillInactiveFill, int pillInactiveStroke,
            int seekStart, int seekEnd, boolean roundPlayButton) {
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
    }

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
            Color.rgb(168, 194, 214),
            Color.rgb(8, 18, 32),
            Color.argb(128, 96, 182, 234),
            EvaThemeViews.COLOR_UNIT00_PRIMARY,
            EvaThemeViews.COLOR_UNIT00_SECONDARY,
            true
    );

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
            Color.rgb(162, 154, 194),
            Color.rgb(20, 16, 36),
            Color.rgb(74, 46, 132),
            EvaThemeViews.COLOR_PURPLE,
            EvaThemeViews.COLOR_GREEN,
            false
    );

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
            Color.rgb(206, 162, 152),
            Color.rgb(24, 11, 12),
            Color.argb(136, 255, 92, 52),
            EvaThemeViews.COLOR_UNIT02_PRIMARY,
            EvaThemeViews.COLOR_UNIT02_SECONDARY,
            false
    );

    static UiThemeSpec of(int themeId) {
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
