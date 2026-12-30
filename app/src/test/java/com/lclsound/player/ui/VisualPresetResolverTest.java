package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.*;

public class VisualPresetResolverTest {

    @Test
    public void matchesImmersiveDiscPreset() {
        int id = VisualPresetResolver.match(1, true, 1, true, 1, true, false, 0);
        assertEquals(VisualPreset.PRESET_IMMERSIVE_DISC, id);
    }

    @Test
    public void matchesNightDriveIgnoringDisabledSubStyles() {
        int id = VisualPresetResolver.match(0, false, 2, false, 2, false, true, 0);
        assertEquals(VisualPreset.PRESET_NIGHT_DRIVE, id);
    }

    @Test
    public void returnsCustomWhenAnyActiveFlagDiverges() {
        int id = VisualPresetResolver.match(3, true, 1, true, 1, true, false, 0);
        assertEquals(VisualPreset.PRESET_CUSTOM, id);
    }
}
