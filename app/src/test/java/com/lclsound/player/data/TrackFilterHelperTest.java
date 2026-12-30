package com.lclsound.player.data;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TrackFilterHelperTest {

    @Test
    public void matchesQueryAcrossTitleArtistAlbum() {
        assertTrue(TrackFilterHelper.matchesQuery("", "A", "B", "C"));
        assertTrue(TrackFilterHelper.matchesQuery("angel", "Angel Song", "Artist", "Album"));
        assertTrue(TrackFilterHelper.matchesQuery("hebe", "Track", "Hebe Tien", "Album"));
        assertTrue(TrackFilterHelper.matchesQuery("my love", "Track", "Artist", "My Love LP"));
        assertFalse(TrackFilterHelper.matchesQuery("xyz", "Angel", "Hebe", "My Love"));
    }

    @Test
    public void meetsMinDurationMsFiltersShortClips() {
        assertTrue(TrackFilterHelper.meetsMinDurationMs(1000L, 0));
        assertFalse(TrackFilterHelper.meetsMinDurationMs(59000L, 1));
        assertTrue(TrackFilterHelper.meetsMinDurationMs(60000L, 1));
        assertTrue(TrackFilterHelper.meetsMinDurationMs(185000L, 3));
    }
}
