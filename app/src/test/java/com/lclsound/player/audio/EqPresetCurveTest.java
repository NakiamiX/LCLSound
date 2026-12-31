package com.lclsound.player.audio;

import org.junit.Test;
import static org.junit.Assert.*;

public class EqPresetCurveTest {

    @Test
    public void flatWithoutIso226_needsNoEffectAndZerosAllBands() {
        assertFalse(EqPresetCurve.needsEffect(EqPresetCurve.PRESET_FLAT, false));
        short[] bands = EqPresetCurve.computeDeviceBands(EqPresetCurve.PRESET_FLAT, false, 5, -1500, 1500);
        assertEquals(5, bands.length);
        for (short b : bands) assertEquals(0, b);
        assertEquals(0, EqPresetCurve.bassBoostStrength(EqPresetCurve.PRESET_FLAT, false));
    }

    @Test
    public void iso226Offset_liftsBassAndTrebleOverMidrange() {
        assertTrue(EqPresetCurve.needsEffect(EqPresetCurve.PRESET_FLAT, true));
        short[] bands = EqPresetCurve.computeDeviceBands(EqPresetCurve.PRESET_FLAT, true, 5, -1500, 1500);
        assertTrue(bands[0] > bands[2]);
        assertTrue(bands[4] > bands[2]);
        assertEquals(0, bands[2]);
        assertTrue(EqPresetCurve.bassBoostStrength(EqPresetCurve.PRESET_FLAT, true) > 0);
    }

    @Test
    public void computeDeviceBands_interpolatesToArbitraryBandCounts() {
        short[] tenBands = EqPresetCurve.computeDeviceBands(EqPresetCurve.PRESET_CAR_DRIVE, false, 10, -1500, 1500);
        assertEquals(10, tenBands.length);
        assertEquals(320, tenBands[0]);
        assertEquals(220, tenBands[9]);

        short[] threeBands = EqPresetCurve.computeDeviceBands(EqPresetCurve.PRESET_VOCAL, false, 3, -1500, 1500);
        assertEquals(3, threeBands.length);
        assertEquals(260, threeBands[1]);
    }

    @Test
    public void computeDeviceBands_clampsStrictlyToDeviceRange() {
        short[] clamped = EqPresetCurve.computeDeviceBands(EqPresetCurve.PRESET_BASS, true, 5, -300, 300);
        for (short b : clamped) {
            assertTrue(b >= -300 && b <= 300);
        }
        assertEquals(300, clamped[0]);
    }

    @Test
    public void clampPreset_guardsOutOfRangeIds() {
        assertEquals(EqPresetCurve.PRESET_FLAT, EqPresetCurve.clampPreset(-1));
        assertEquals(EqPresetCurve.PRESET_FLAT, EqPresetCurve.clampPreset(99));
        assertEquals(EqPresetCurve.PRESET_NIGHT_WARM, EqPresetCurve.clampPreset(EqPresetCurve.PRESET_NIGHT_WARM));
    }
}
