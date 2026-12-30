package com.lclsound.player.ui;

/**
 * Curated one-tap visual & performance presets (V210 / P2).
 *
 * Pure Java data contract with zero Android dependencies so presets can be unit-tested on JVM.
 */
public final class VisualPreset {

    public static final int PRESET_CUSTOM = -1;
    public static final int PRESET_NIGHT_DRIVE = 0;
    public static final int PRESET_IMMERSIVE_DISC = 1;
    public static final int PRESET_OLED_MINIMAL = 2;

    public final int id;
    public final String label;
    public final int ringStyle;
    public final boolean ambientEnabled;
    public final int ambientStyle;
    public final boolean atAutoEnabled;
    public final int atStyle;
    public final boolean animationsEnabled;
    public final boolean nightMode;
    public final int seekBarStyle;

    private VisualPreset(int id, String label, int ringStyle,
                         boolean ambientEnabled, int ambientStyle,
                         boolean atAutoEnabled, int atStyle,
                         boolean animationsEnabled, boolean nightMode, int seekBarStyle) {
        this.id = id;
        this.label = label;
        this.ringStyle = ringStyle;
        this.ambientEnabled = ambientEnabled;
        this.ambientStyle = ambientStyle;
        this.atAutoEnabled = atAutoEnabled;
        this.atStyle = atStyle;
        this.animationsEnabled = animationsEnabled;
        this.nightMode = nightMode;
        this.seekBarStyle = seekBarStyle;
    }

    public static final VisualPreset NIGHT_DRIVE = new VisualPreset(
            PRESET_NIGHT_DRIVE, "駕駛夜航",
            0,      // 經典機械
            false, 0,
            false, 1,
            false,  // 零動效干擾
            true,   // 夜航暗琥珀濾鏡
            0       // 懸浮軌
    );

    public static final VisualPreset IMMERSIVE_DISC = new VisualPreset(
            PRESET_IMMERSIVE_DISC, "沉浸唱片",
            1,      // 液態玻璃
            true, 1, // 流光極光
            true, 1, // 經典力場
            true,
            false,
            0
    );

    public static final VisualPreset OLED_MINIMAL = new VisualPreset(
            PRESET_OLED_MINIMAL, "極簡省電",
            0,      // 經典機械
            false, 0,
            false, 1,
            false,
            false,
            0
    );

    public static final VisualPreset[] ALL = {NIGHT_DRIVE, IMMERSIVE_DISC, OLED_MINIMAL};

    public static VisualPreset of(int id) {
        switch (id) {
            case PRESET_NIGHT_DRIVE:
                return NIGHT_DRIVE;
            case PRESET_IMMERSIVE_DISC:
                return IMMERSIVE_DISC;
            case PRESET_OLED_MINIMAL:
                return OLED_MINIMAL;
            default:
                return null;
        }
    }
}
