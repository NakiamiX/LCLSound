package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PlayerFormattersTest {

    @Test
    public void formatMs_handlesZeroNegativeAndRegularDurations() {
        assertEquals("00:00", PlayerFormatters.formatMs(0L));
        assertEquals("00:00", PlayerFormatters.formatMs(-5000L));
        assertEquals("00:09", PlayerFormatters.formatMs(9500L));
        assertEquals("03:45", PlayerFormatters.formatMs(225000L));
        assertEquals("61:05", PlayerFormatters.formatMs(3665000L));
    }

    @Test
    public void formatScanCount_clampsNegativeAndZeroPads() {
        assertEquals("0000 曲", PlayerFormatters.formatScanCount(-3));
        assertEquals("0000 曲", PlayerFormatters.formatScanCount(0));
        assertEquals("0045 曲", PlayerFormatters.formatScanCount(45));
        assertEquals("0586 曲", PlayerFormatters.formatScanCount(586));
        assertEquals("1234 曲", PlayerFormatters.formatScanCount(1234));
    }

    @Test
    public void formatOffsetLabel_formatsPositiveZeroAndNegative() {
        assertEquals("05 // 同步偏移：0.0s（長按 2s 銷毀）", PlayerFormatters.formatOffsetLabel(0L));
        assertEquals("05 // 同步偏移：+1.5s（長按 2s 銷毀）", PlayerFormatters.formatOffsetLabel(1500L));
        assertEquals("05 // 同步偏移：-0.5s（長按 2s 銷毀）", PlayerFormatters.formatOffsetLabel(-500L));
    }
}
