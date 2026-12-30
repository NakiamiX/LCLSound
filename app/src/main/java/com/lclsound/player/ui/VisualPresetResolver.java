package com.lclsound.player.ui;

/**
 * Pure Java reverse-resolver determining whether current visual flags match a curated preset
 * or represent a custom user configuration (V220 / P3).
 */
public final class VisualPresetResolver {

    private VisualPresetResolver() {}

    public static int match(int ringStyle,
                            boolean ambientEnabled, int ambientStyle,
                            boolean atAutoEnabled, int atStyle,
                            boolean animationsEnabled, boolean nightMode,
                            int seekBarStyle) {
        for (VisualPreset p : VisualPreset.ALL) {
            if (p.ringStyle == ringStyle
                    && p.ambientEnabled == ambientEnabled
                    && (!ambientEnabled || p.ambientStyle == ambientStyle)
                    && p.atAutoEnabled == atAutoEnabled
                    && (!atAutoEnabled || p.atStyle == atStyle)
                    && p.animationsEnabled == animationsEnabled
                    && p.nightMode == nightMode
                    && p.seekBarStyle == seekBarStyle) {
                return p.id;
            }
        }
        return VisualPreset.PRESET_CUSTOM;
    }
}
