package com.lclsound.player.audio;

/**
 * Pure Java equal-power cosine crossfade envelope (V250).
 * Inspired by DJ AI (Audio Mostly 2025): cosine-shaped envelopes maintain perceived loudness
 * across transitions without the mid-transition dip of linear crossfades.
 */
public final class TransitionEnvelope {

    private static final double HALF_PI = Math.PI * 0.5;

    private TransitionEnvelope() {}

    /** Clamps transition progress to [0, 1]. */
    public static float clampProgress(float t) {
        if (Float.isNaN(t)) return 0f;
        return Math.max(0f, Math.min(1f, t));
    }

    /** Equal-power outgoing gain: cos(t * pi/2). Starts at 1, ends at 0. */
    public static float fadeOut(float t) {
        return (float) Math.cos(clampProgress(t) * HALF_PI);
    }

    /** Equal-power incoming gain: sin(t * pi/2). Starts at 0, ends at 1. */
    public static float fadeIn(float t) {
        return (float) Math.sin(clampProgress(t) * HALF_PI);
    }

    /** Scales outgoing envelope by the track's ReplayGain linear volume. */
    public static float outgoingVolume(float t, float trackLinearVolume) {
        return clampProgress(trackLinearVolume) * fadeOut(t);
    }

    /** Scales incoming envelope by the next track's ReplayGain linear volume. */
    public static float incomingVolume(float t, float nextTrackLinearVolume) {
        return clampProgress(nextTrackLinearVolume) * fadeIn(t);
    }

    /** Returns true when native setNextMediaPlayer() gapless chaining should be armed. */
    public static boolean shouldArmGapless(boolean gaplessEnabled, int crossfadeMs,
                                           boolean isRepeatOne, boolean isSleepEndOfTrack,
                                           int currentIndex, int nextIndex) {
        return gaplessEnabled
                && crossfadeMs <= 0
                && !isRepeatOne
                && !isSleepEndOfTrack
                && nextIndex >= 0
                && nextIndex != currentIndex;
    }

    /** Maps settings UI pill index (0=關閉, 1=無縫, 2=3s, 3=5s) to crossfade seconds. */
    public static int pillToCrossfadeSeconds(int pillIdx) {
        switch (pillIdx) {
            case 2: return 3;
            case 3: return 5;
            default: return 0;
        }
    }

    /** Maps (gaplessEnabled, crossfadeSeconds) back to settings UI pill index (0..3). */
    public static int stateToPill(boolean gaplessEnabled, int crossfadeSeconds) {
        if (crossfadeSeconds >= 5) return 3;
        if (crossfadeSeconds >= 2) return 2;
        if (gaplessEnabled) return 1;
        return 0;
    }
}
