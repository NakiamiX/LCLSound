package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.*;

public class SettingsDrawerControllerTest {

    @Test
    public void registersAndRunsResettersAndThemeRefreshers() {
        SettingsDrawerController c = new SettingsDrawerController();
        int[] counts = new int[2];
        c.registerCollapseResetter(() -> counts[0]++);
        c.registerThemeRefresher(() -> counts[1]++);
        c.resetAllCollapsed();
        c.refreshAllThemes();
        assertEquals(1, counts[0]);
        assertEquals(1, counts[1]);
        c.clearCallbacks();
        assertEquals(0, c.getCollapseResetterCount());
        assertEquals(0, c.getThemeRefresherCount());
    }

    @Test
    public void tracksOpenCloseState() {
        SettingsDrawerController c = new SettingsDrawerController();
        assertFalse(c.isOpen());
        c.markOpen();
        assertTrue(c.isOpen());
        c.markClosed();
        assertFalse(c.isOpen());
    }

    @Test
    public void returnsFlavorSpecificSectorCounts() {
        assertEquals("3項", SettingsDrawerController.sectorOneCountLabel(false));
        assertEquals("4項", SettingsDrawerController.sectorOneCountLabel(true));
        assertEquals("7項", SettingsDrawerController.sectorTwoCountLabel(false));
        assertEquals("8項", SettingsDrawerController.sectorTwoCountLabel(true));
    }
}
