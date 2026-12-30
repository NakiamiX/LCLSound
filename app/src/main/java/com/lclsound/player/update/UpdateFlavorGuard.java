package com.lclsound.player.update;

import java.util.Locale;

/**
 * Pure Java flavor-matching guard for APK self-updates (Stage 3B).
 * Prevents a FULL build from installing a CARLITE APK and vice versa.
 */
public final class UpdateFlavorGuard {

    private UpdateFlavorGuard() {}

    public static boolean isCarLiteAsset(String assetName) {
        if (assetName == null) return false;
        String lower = assetName.toLowerCase(Locale.US);
        return lower.contains("carlite") || lower.contains("car-lite") || lower.contains("car_lite");
    }

    public static boolean isFullAsset(String assetName) {
        if (assetName == null) return false;
        String lower = assetName.toLowerCase(Locale.US);
        return lower.endsWith(".apk") && !isCarLiteAsset(lower) && lower.contains("full");
    }

    /**
     * Strict match: only accepts APKs explicitly labeled for the running edition.
     * Rejects ambiguous APKs lacking flavor tokens.
     */
    public static boolean matchesCurrentFlavor(String assetName, boolean currentIsCarLite) {
        if (assetName == null) return false;
        String lower = assetName.toLowerCase(Locale.US);
        if (!lower.endsWith(".apk")) return false;
        return currentIsCarLite ? isCarLiteAsset(lower) : isFullAsset(lower);
    }
}
