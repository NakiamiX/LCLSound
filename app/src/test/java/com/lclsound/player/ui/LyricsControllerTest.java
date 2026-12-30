package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.*;

public class LyricsControllerTest {

    @Test
    public void deduplicatesAutoSearchPerTrack() {
        LyricsController c = new LyricsController();
        assertTrue(c.shouldAutoSearch("/music/a.flac", true, true, false));
        c.markAutoSearched("/music/a.flac");
        assertFalse(c.shouldAutoSearch("/music/a.flac", true, true, false));
        assertTrue(c.shouldAutoSearch("/music/b.flac", true, true, false));
    }

    @Test
    public void blocksAutoSearchWhenDisabledOrBlockedOrHasLyrics() {
        LyricsController c = new LyricsController();
        assertFalse(c.shouldAutoSearch("/music/a.flac", false, true, false));
        assertFalse(c.shouldAutoSearch("/music/a.flac", true, false, false));
        assertFalse(c.shouldAutoSearch("/music/a.flac", true, true, true));
    }

    @Test
    public void tracksBatchDownloadProgress() {
        LyricsController c = new LyricsController();
        assertTrue(c.startBatch(2));
        assertFalse(c.startBatch(5));
        c.recordBatchStep(true);
        c.recordBatchStep(false);
        assertEquals(2, c.getBatchCompleted());
        assertEquals(1, c.getBatchMatched());
        assertEquals(2, c.getBatchTotal());
        c.finishBatch();
        assertFalse(c.isBatchRunning());
    }
}
