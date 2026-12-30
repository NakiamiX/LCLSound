package com.lclsound.player.ui;

import java.util.Locale;

/**
 * Pure Java formatting helpers extracted from MainActivity (Stage 3A).
 * Zero Android dependencies; 100% JVM unit-testable and API 22 safe.
 */
public final class PlayerFormatters {

    private PlayerFormatters() {}

    public static String formatMs(long ms) {
        if (ms <= 0L) return "00:00";
        long totalSec = ms / 1000L;
        return String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L);
    }

    public static String formatScanCount(int count) {
        return String.format(Locale.US, "%04d 曲", Math.max(0, count));
    }

    public static String formatOffsetLabel(long offsetMs) {
        double sec = offsetMs / 1000.0;
        String sign = sec > 0 ? "+" : "";
        return String.format(Locale.US, "05 // 同步偏移：%s%.1fs（長按 2s 銷毀）", sign, sec);
    }
}
