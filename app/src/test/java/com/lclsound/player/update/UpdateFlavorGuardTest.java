package com.lclsound.player.update;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UpdateFlavorGuardTest {

    @Test
    public void matchesFullAndCarLiteStrictly() {
        assertTrue(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-full-release.apk", false));
        assertFalse(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-carLite-release.apk", false));
        assertTrue(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-carLite-release.apk", true));
        assertTrue(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-car-lite-release.apk", true));
        assertFalse(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-full-release.apk", true));
    }

    @Test
    public void rejectsAmbiguousOrNonApkAssets() {
        assertFalse(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-release.apk", false));
        assertFalse(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-release.apk", true));
        assertFalse(UpdateFlavorGuard.matchesCurrentFlavor("LCLSound-3.33.198-full-release.zip", false));
        assertFalse(UpdateFlavorGuard.matchesCurrentFlavor(null, false));
    }
}
