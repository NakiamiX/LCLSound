package com.lclsound.player.audio;

/**
 * Pure Java ReplayGain / EBU R128 (ITU-R BS.1770) loudness normalization math (V250).
 *
 * Converts gain tags into peak-safe linear attenuation for MediaPlayer.setVolume()
 * and bounded millibel boost for Android LoudnessEnhancer (API 19+).
 */
public final class ReplayGainParser {

    /** Streaming-era default target offset relative to traditional ReplayGain (-18 LUFS -> -14 LUFS). */
    public static final float DEFAULT_PREAMP_DB = 0.0f;
    /** EBU R128 true-peak ceiling (-1.0 dBTP ≈ 0.89125 linear). */
    public static final float TRUE_PEAK_CEILING = 0.89125f;
    /** Maximum boost applied via LoudnessEnhancer (8.0 dB = 800 mB) to avoid noise-floor pumping. */
    public static final int MAX_BOOST_MB = 800;

    private ReplayGainParser() {}

    public static final class GainResult {
        public final boolean hasTag;
        public final float gainDb;
        public final float peak;
        public final float linearVolume;
        public final int boostMillibels;

        public GainResult(boolean hasTag, float gainDb, float peak, float linearVolume, int boostMillibels) {
            this.hasTag = hasTag;
            this.gainDb = gainDb;
            this.peak = peak;
            this.linearVolume = linearVolume;
            this.boostMillibels = boostMillibels;
        }

        public static GainResult identity() {
            return new GainResult(false, 0f, 1f, 1f, 0);
        }
    }

    /**
     * Parses a ReplayGain dB string such as "-6.42 dB", "+2.10 dB", or "-4.5".
     * Returns Float.NaN if invalid or blank.
     */
    public static float parseGainDb(String raw) {
        if (raw == null) return Float.NaN;
        String s = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.isEmpty()) return Float.NaN;
        if (s.endsWith("db")) {
            s = s.substring(0, s.length() - 2).trim();
        }
        try {
            float val = Float.parseFloat(s);
            if (Float.isNaN(val) || Float.isInfinite(val)) return Float.NaN;
            return Math.max(-36f, Math.min(24f, val));
        } catch (NumberFormatException ignored) {
            return Float.NaN;
        }
    }

    /**
     * Parses an R128 Q7.8 fixed-point integer string (RFC 7845, e.g. "-1280" -> -5.0 dB)
     * and shifts from -23 LUFS reference toward -18 LUFS ReplayGain baseline (+5 dB).
     */
    public static float parseR128GainDb(String raw) {
        if (raw == null) return Float.NaN;
        try {
            int q78 = Integer.parseInt(raw.trim());
            float db = q78 / 256.0f;
            if (Float.isNaN(db) || Float.isInfinite(db)) return Float.NaN;
            return Math.max(-36f, Math.min(24f, db + 5.0f));
        } catch (NumberFormatException ignored) {
            return Float.NaN;
        }
    }

    /**
     * Parses a positive peak amplitude string (e.g. "0.988231"). Returns 1.0f if absent/invalid.
     */
    public static float parsePeak(String raw) {
        if (raw == null) return 1.0f;
        try {
            float val = Float.parseFloat(raw.trim());
            if (Float.isNaN(val) || Float.isInfinite(val) || val <= 0f) return 1.0f;
            return Math.min(2.0f, val);
        } catch (NumberFormatException ignored) {
            return 1.0f;
        }
    }

    /**
     * Computes peak-safe linear volume (0..1) and optional LoudnessEnhancer boost (0..800 mB).
     */
    public static GainResult computeGain(float gainDb, float peak, float preampDb) {
        if (Float.isNaN(gainDb) || Float.isInfinite(gainDb)) {
            return GainResult.identity();
        }
        float safePeak = (Float.isNaN(peak) || peak <= 0f) ? 1.0f : peak;
        float totalDb = gainDb + preampDb;

        // Prevent inter-sample clipping above -1 dBTP.
        float maxGainBeforeClip = TRUE_PEAK_CEILING / safePeak;
        float requestedLinear = (float) Math.pow(10.0, totalDb / 20.0);
        float safeLinear = Math.min(requestedLinear, maxGainBeforeClip);
        safeLinear = Math.max(0.05f, safeLinear);

        if (safeLinear <= 1.0f) {
            return new GainResult(true, gainDb, safePeak, safeLinear, 0);
        }
        int boostMb = (int) Math.round(2000.0 * Math.log10(safeLinear));
        boostMb = Math.max(0, Math.min(MAX_BOOST_MB, boostMb));
        return new GainResult(true, gainDb, safePeak, 1.0f, boostMb);
    }
}
