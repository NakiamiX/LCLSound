package com.lclsound.player.data;

import java.util.Locale;

/**
 * Pure Java track search & duration filter helpers (Stage 3B).
 * Zero Android dependencies; 100% JVM unit-testable.
 */
public final class TrackFilterHelper {

    private TrackFilterHelper() {}

    public static boolean matchesQuery(String query, String title, String artist, String album) {
        if (query == null) return true;
        String q = query.trim().toLowerCase(Locale.US);
        if (q.isEmpty()) return true;
        return containsIgnoreCase(title, q)
                || containsIgnoreCase(artist, q)
                || containsIgnoreCase(album, q);
    }

    public static boolean meetsMinDurationMs(long durationMs, int minMinutes) {
        if (minMinutes <= 0) return true;
        return durationMs >= minMinutes * 60000L;
    }

    private static boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.US).contains(lowerQuery);
    }
}
