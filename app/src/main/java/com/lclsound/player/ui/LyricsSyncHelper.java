package com.lclsound.player.ui;

/**
 * Pure Java lyric synchronization helpers (Stage 3B).
 * Zero Android dependencies; 100% JVM unit-testable.
 */
public final class LyricsSyncHelper {

    public static final long MIN_OFFSET_MS = -120000L;
    public static final long MAX_OFFSET_MS = 120000L;

    private LyricsSyncHelper() {}

    public static long clampOffsetMs(long offsetMs) {
        if (offsetMs < MIN_OFFSET_MS) return MIN_OFFSET_MS;
        if (offsetMs > MAX_OFFSET_MS) return MAX_OFFSET_MS;
        return offsetMs;
    }

    public static long nudgeOffsetMs(long currentOffsetMs, long deltaMs) {
        return clampOffsetMs(currentOffsetMs + deltaMs);
    }

    public static long effectivePositionMs(long playbackPosMs, long offsetMs) {
        long safe = playbackPosMs + clampOffsetMs(offsetMs);
        return Math.max(0L, safe);
    }
}
