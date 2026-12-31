package com.lclsound.player.audio;

import org.junit.Test;
import static org.junit.Assert.*;

public class ReplayGainParserTest {

    @Test
    public void parseGainDb_handlesStandardFormatsAndBounds() {
        assertEquals(-6.42f, ReplayGainParser.parseGainDb("-6.42 dB"), 0.001f);
        assertEquals(2.10f, ReplayGainParser.parseGainDb("+2.10 dB"), 0.001f);
        assertEquals(-4.5f, ReplayGainParser.parseGainDb(" -4.5 "), 0.001f);
        assertEquals(-36f, ReplayGainParser.parseGainDb("-99 dB"), 0.001f);
        assertTrue(Float.isNaN(ReplayGainParser.parseGainDb("")));
        assertTrue(Float.isNaN(ReplayGainParser.parseGainDb("abc")));
    }

    @Test
    public void parseR128GainDb_convertsQ78AndShiftsTarget() {
        // -1280 / 256 = -5.0 dB relative to -23 LUFS -> +5 dB shift = 0.0 dB
        assertEquals(0.0f, ReplayGainParser.parseR128GainDb("-1280"), 0.001f);
        // -2560 / 256 = -10.0 dB + 5.0 = -5.0 dB
        assertEquals(-5.0f, ReplayGainParser.parseR128GainDb("-2560"), 0.001f);
        assertTrue(Float.isNaN(ReplayGainParser.parseR128GainDb("bad")));
    }

    @Test
    public void computeGain_attenuatesLoudTracksAndZerosBoost() {
        ReplayGainParser.GainResult r = ReplayGainParser.computeGain(-6.0f, 1.0f, 0.0f);
        assertTrue(r.hasTag);
        assertEquals(0, r.boostMillibels);
        assertTrue(r.linearVolume < 0.55f && r.linearVolume > 0.45f);
    }

    @Test
    public void computeGain_capsPositiveBoostAndRespectsTruePeak() {
        ReplayGainParser.GainResult r = ReplayGainParser.computeGain(12.0f, 0.5f, 0.0f);
        assertTrue(r.hasTag);
        assertEquals(1.0f, r.linearVolume, 0.0001f);
        assertTrue(r.boostMillibels > 0 && r.boostMillibels <= ReplayGainParser.MAX_BOOST_MB);

        // Peak at 1.0 prevents boosting above -1 dBTP ceiling (0.89125)
        ReplayGainParser.GainResult capped = ReplayGainParser.computeGain(6.0f, 1.0f, 0.0f);
        assertEquals(ReplayGainParser.TRUE_PEAK_CEILING, capped.linearVolume, 0.001f);
        assertEquals(0, capped.boostMillibels);
    }

    @Test
    public void computeGain_returnsIdentityWhenNan() {
        ReplayGainParser.GainResult r = ReplayGainParser.computeGain(Float.NaN, 1.0f, 0.0f);
        assertFalse(r.hasTag);
        assertEquals(1.0f, r.linearVolume, 0.0001f);
        assertEquals(0, r.boostMillibels);
    }
}
