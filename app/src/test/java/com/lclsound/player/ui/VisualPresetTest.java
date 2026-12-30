package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.*;

public class VisualPresetTest {

    @Test
    public void nightDrivePresetEnablesNightModeAndDisablesMotion() {
        VisualPreset p = VisualPreset.of(VisualPreset.PRESET_NIGHT_DRIVE);
        assertNotNull(p);
        assertTrue(p.nightMode);
        assertFalse(p.animationsEnabled);
        assertFalse(p.ambientEnabled);
        assertFalse(p.atAutoEnabled);
        assertEquals(0, p.ringStyle);
    }

    @Test
    public void immersiveDiscPresetEnablesLiquidGlassAuroraAndAtField() {
        VisualPreset p = VisualPreset.of(VisualPreset.PRESET_IMMERSIVE_DISC);
        assertNotNull(p);
        assertFalse(p.nightMode);
        assertTrue(p.animationsEnabled);
        assertTrue(p.ambientEnabled);
        assertEquals(1, p.ambientStyle);
        assertTrue(p.atAutoEnabled);
        assertEquals(1, p.ringStyle);
    }

    @Test
    public void oledMinimalAndUnknownReturnExpectedResults() {
        VisualPreset p = VisualPreset.of(VisualPreset.PRESET_OLED_MINIMAL);
        assertNotNull(p);
        assertFalse(p.nightMode);
        assertFalse(p.ambientEnabled);
        assertFalse(p.animationsEnabled);
        assertNull(VisualPreset.of(VisualPreset.PRESET_CUSTOM));
        assertNull(VisualPreset.of(99));
    }
}
