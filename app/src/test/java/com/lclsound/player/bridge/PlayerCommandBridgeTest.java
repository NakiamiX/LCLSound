package com.lclsound.player.bridge;

import com.lclsound.player.intent.ExternalAudioIntentHandler;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PlayerCommandBridgeTest {
    @Test
    public void estimatePositionMs_paused_returnsExactPosition() {
        assertEquals(12345, PlayerCommandBridge.estimatePositionMs(false, 12345, 200000, 1000L, 9000L));
    }

    @Test
    public void estimatePositionMs_playing_clampsToDurationAndIgnoresClockBackstep() {
        assertEquals(15000, PlayerCommandBridge.estimatePositionMs(true, 10000, 200000, 1000L, 6000L));
        assertEquals(200000, PlayerCommandBridge.estimatePositionMs(true, 198000, 200000, 1000L, 10000L));
        assertEquals(10000, PlayerCommandBridge.estimatePositionMs(true, 10000, 200000, 5000L, 1000L));
    }

    @Test
    public void guessExtensionForMime_mapsCommonFormats() {
        assertEquals(".flac", ExternalAudioIntentHandler.guessExtensionForMime("audio/flac"));
        assertEquals(".wav", ExternalAudioIntentHandler.guessExtensionForMime("audio/x-wav"));
        assertEquals(".m4a", ExternalAudioIntentHandler.guessExtensionForMime("audio/mp4"));
        assertEquals(".ogg", ExternalAudioIntentHandler.guessExtensionForMime("audio/ogg"));
        assertEquals(".mp3", ExternalAudioIntentHandler.guessExtensionForMime(null));
    }
}
