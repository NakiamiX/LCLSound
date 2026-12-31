package com.lclsound.player.audio;

/**
 * Pure Java 5-band scene EQ presets & ISO 226:2023 low-volume equal-loudness compensation (V251).
 *
 * Maps normalized 5-band target gains (60 Hz, 230 Hz, 910 Hz, 3.6 kHz, 14 kHz) in millibels
 * onto any device's Equalizer band count via linear interpolation, clamped to device range.
 */
public final class EqPresetCurve {

    public static final int PRESET_FLAT = 0;        // 原聲
    public static final int PRESET_CAR_DRIVE = 1;   // 駕駛抗噪
    public static final int PRESET_VOCAL = 2;       // 人聲清晰
    public static final int PRESET_BASS = 3;        // 低音澎湃
    public static final int PRESET_NIGHT_WARM = 4;  // 夜間溫潤

    public static final String[] PRESET_LABELS = {
            "原聲", "駕駛抗噪", "人聲清晰", "低音澎湃", "夜間溫潤"
    };

    // 5-band reference curves in millibels (100 mB = 1.0 dB): [60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz]
    private static final int[][] PRESET_CURVES_MB = {
            {   0,    0,    0,    0,    0}, // 原聲 (flat)
            { 320,  150,  -40,  180,  220}, // 駕駛抗噪 (counter tire low-end & wind broadband masking)
            {-100,   60,  260,  240,   80}, // 人聲清晰 (forward mid/presence clarity)
            { 420,  220,  -60,   40,  120}, // 低音澎湃 (punchy sub & mid-bass)
            { 200,  140,    0, -140, -220}, // 夜間溫潤 (gentle warmth, tamed harsh treble)
    };

    // Recommended BassBoost strength (0..1000) per preset.
    private static final short[] PRESET_BASS_STRENGTH = {0, 260, 0, 480, 120};

    // ISO 226:2023-inspired gentle low-volume equal-loudness offset in millibels:
    // At quieter SPL, bass and air fall away faster than midrange.
    private static final int[] ISO226_LOW_VOL_OFFSET_MB = {300, 150, 0, 100, 220};

    private EqPresetCurve() {}

    public static int clampPreset(int preset) {
        if (preset < PRESET_FLAT || preset > PRESET_NIGHT_WARM) return PRESET_FLAT;
        return preset;
    }

    public static int[] baseCurveMb(int preset) {
        return PRESET_CURVES_MB[clampPreset(preset)].clone();
    }

    public static short bassBoostStrength(int preset, boolean iso226Enabled) {
        int base = PRESET_BASS_STRENGTH[clampPreset(preset)];
        if (iso226Enabled) {
            base += 140;
        }
        return (short) Math.max(0, Math.min(1000, base));
    }

    public static boolean needsEffect(int preset, boolean iso226Enabled) {
        return clampPreset(preset) != PRESET_FLAT || iso226Enabled;
    }

    /**
     * Computes target millibel gains for a device Equalizer with {@code numBands} bands,
     * clamped strictly to [{@code minMb}, {@code maxMb}].
     */
    public static short[] computeDeviceBands(int preset, boolean iso226Enabled,
                                             int numBands, int minMb, int maxMb) {
        if (numBands <= 0) return new short[0];
        int safeMin = Math.min(minMb, maxMb);
        int safeMax = Math.max(minMb, maxMb);
        int[] ref = PRESET_CURVES_MB[clampPreset(preset)];
        short[] out = new short[numBands];
        for (int i = 0; i < numBands; i++) {
            float pos = (numBands == 1) ? 2.0f : (i * 4.0f) / (numBands - 1);
            int lo = Math.min(4, Math.max(0, (int) Math.floor(pos)));
            int hi = Math.min(4, lo + 1);
            float frac = pos - lo;
            float target = ref[lo] * (1f - frac) + ref[hi] * frac;
            if (iso226Enabled) {
                float iso = ISO226_LOW_VOL_OFFSET_MB[lo] * (1f - frac) + ISO226_LOW_VOL_OFFSET_MB[hi] * frac;
                target += iso;
            }
            int clamped = Math.max(safeMin, Math.min(safeMax, Math.round(target)));
            out[i] = (short) clamped;
        }
        return out;
    }
}
