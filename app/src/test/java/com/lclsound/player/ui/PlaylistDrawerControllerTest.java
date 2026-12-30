package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.*;

public class PlaylistDrawerControllerTest {

    @Test
    public void validatesAndSwitchesTabs() {
        PlaylistDrawerController c = new PlaylistDrawerController();
        assertEquals(PlaylistDrawerController.TAB_QUEUE, c.getActiveTab());
        assertFalse(c.setActiveTab(PlaylistDrawerController.TAB_QUEUE));
        assertTrue(c.setActiveTab(PlaylistDrawerController.TAB_LIBRARY));
        assertEquals(PlaylistDrawerController.TAB_LIBRARY, c.getActiveTab());
        assertFalse(c.setActiveTab(9));
    }

    @Test
    public void formatsSourceBannerCleanly() {
        assertEquals("○ 當前播放來源：出擊序列", PlaylistDrawerController.formatSourceBanner(""));
        assertEquals("● 當前播放來源：收藏歌單", PlaylistDrawerController.formatSourceBanner(" 收藏歌單 "));
    }

    @Test
    public void delegatesSearchFiltering() {
        PlaylistDrawerController c = new PlaylistDrawerController();
        c.setSearchQuery("eva");
        assertTrue(c.matchesFilter("Cruel Angel", "Yoko", "EVA OST", "/music/1.flac"));
        assertFalse(c.matchesFilter("Track", "Artist", "Other", "/music/2.flac"));
    }
}
