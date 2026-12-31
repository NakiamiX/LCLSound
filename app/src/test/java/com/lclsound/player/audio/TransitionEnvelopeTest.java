package com.lclsound.player.audio;

import org.junit.Test;
import static org.junit.Assert.*;

public class TransitionEnvelopeTest {

    @Test
    public void cosineEnvelope_preservesEqualPowerEnergy() {
        float[] points = {0f, 0.25f, 0.5f, 0.75f, 1f};
        for (float t : points) {
            float out = TransitionEnvelope.fadeOut(t);
            float in = TransitionEnvelope.fadeIn(t);
            assertEquals(1.0f, out * out + in * in, 0.0001f);
        }
        assertEquals(1.0f, TransitionEnvelope.fadeOut(0f), 0.0001f);
        assertEquals(0.0f, TransitionEnvelope.fadeOut(1f), 0.0001f);
        assertEquals(0.0f, TransitionEnvelope.fadeIn(0f), 0.0001f);
        assertEquals(1.0f, TransitionEnvelope.fadeIn(1f), 0.0001f);
    }

    @Test
    public void clampProgress_handlesOutOfRangeAndNan() {
        assertEquals(0f, TransitionEnvelope.clampProgress(-2f), 0.0001f);
        assertEquals(1f, TransitionEnvelope.clampProgress(5f), 0.0001f);
        assertEquals(0f, TransitionEnvelope.clampProgress(Float.NaN), 0.0001f);
    }

    @Test
    public void volumes_scaleByTrackReplayGain() {
        assertEquals(0.5f, TransitionEnvelope.outgoingVolume(0f, 0.5f), 0.0001f);
        assertEquals(0.6f, TransitionEnvelope.incomingVolume(1f, 0.6f), 0.0001f);
    }

    @Test
    public void shouldArmGapless_respectsModeAndCrossfade() {
        assertTrue(TransitionEnvelope.shouldArmGapless(true, 0, false, false, 0, 1));
        assertFalse(TransitionEnvelope.shouldArmGapless(false, 0, false, false, 0, 1));
        assertFalse(TransitionEnvelope.shouldArmGapless(true, 3000, false, false, 0, 1));
        assertFalse(TransitionEnvelope.shouldArmGapless(true, 0, true, false, 0, 1));
        assertFalse(TransitionEnvelope.shouldArmGapless(true, 0, false, true, 0, 1));
        assertFalse(TransitionEnvelope.shouldArmGapless(true, 0, false, false, 2, 2));
    }

    @Test
    public void pillMapping_roundTrips() {
        assertEquals(0, TransitionEnvelope.stateToPill(false, 0));
        assertEquals(1, TransitionEnvelope.stateToPill(true, 0));
        assertEquals(2, TransitionEnvelope.stateToPill(true, 3));
        assertEquals(3, TransitionEnvelope.stateToPill(true, 5));
        assertEquals(3, TransitionEnvelope.pillToCrossfadeSeconds(2));
        assertEquals(5, TransitionEnvelope.pillToCrossfadeSeconds(3));
        assertEquals(0, TransitionEnvelope.pillToCrossfadeSeconds(1));
    }
}
