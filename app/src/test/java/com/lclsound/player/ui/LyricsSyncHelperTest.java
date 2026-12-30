package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LyricsSyncHelperTest {

    @Test
    public void clampAndNudgeRespectBounds() {
        assertEquals(LyricsSyncHelper.MAX_OFFSET_MS, LyricsSyncHelper.clampOffsetMs(150000L));
        assertEquals(LyricsSyncHelper.MIN_OFFSET_MS, LyricsSyncHelper.clampOffsetMs(-150000L));
        assertEquals(500L, LyricsSyncHelper.nudgeOffsetMs(0L, 500L));
        assertEquals(-500L, LyricsSyncHelper.nudgeOffsetMs(0L, -500L));
        assertEquals(LyricsSyncHelper.MAX_OFFSET_MS, LyricsSyncHelper.nudgeOffsetMs(119800L, 500L));
    }

    @Test
    public void effectivePositionNeverGoesNegative() {
        assertEquals(0L, LyricsSyncHelper.effectivePositionMs(200L, -1000L));
        assertEquals(1500L, LyricsSyncHelper.effectivePositionMs(1000L, 500L));
    }
}
