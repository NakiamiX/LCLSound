package com.lclsound.player;

import android.graphics.Canvas;

/**
 * Shared contract and single source of truth for AT Field state & style constants (V144+).
 *
 * Protected V138 ABSOLUTE BARRIER drawing code remains intact inside EvaThemeViews as the
 * default path and safe fallback; alternate renderers (CLASSIC, BREACH, future slots) implement
 * this interface cleanly without duplicating state constants or sharing mutable drawing state.
 */
interface AtFieldRenderer {

    // Unified AT Field state machine constants (single source of truth)
    int AT_IDLE = 0;
    int AT_RIPPLE = 1;
    int AT_ARMED = 2;
    int AT_CHARGING = 3;
    int AT_CONTRACTING = 4;
    int AT_DEPLOYING = 5;
    int AT_HANDOFF = 6;
    int AT_AUTO_DEPLOY = 7;

    // Style slot constants (aligned with PlaybackPrefs.AT_FIELD_STYLE_*)
    int STYLE_ABSOLUTE_BARRIER = PlaybackPrefs.AT_FIELD_STYLE_ABSOLUTE_BARRIER;
    int STYLE_CLASSIC = PlaybackPrefs.AT_FIELD_STYLE_CLASSIC;
    int STYLE_BREACH = PlaybackPrefs.AT_FIELD_STYLE_BREACH;

    void drawState(
            Canvas canvas,
            int atState,
            float atFieldProgress,
            float atChargeProgress,
            float cx,
            float cy,
            float coverR,
            float outerR,
            float maxExpand,
            float bottomLimit,
            float dp,
            boolean emergencyMode,
            String armedHintText);
}
