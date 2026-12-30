package com.lclsound.player;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class LyricsParserTest {

    @Test
    public void parseText_standardLrcAndActiveIndex() {
        String lrc = "[00:01.00]First line\n[00:05.50]Second line\n[00:10.00]Third line\n";
        List<LyricLine> lines = LyricsParser.parseText(lrc);
        assertNotNull(lines);
        assertEquals(3, lines.size());
        assertEquals(1000L, lines.get(0).timeMs);
        assertEquals("First line", lines.get(0).text);
        assertEquals(0, LyricsParser.activeIndex(lines, 1500L));
        assertEquals(1, LyricsParser.activeIndex(lines, 5500L));
        assertEquals(2, LyricsParser.activeIndex(lines, 12000L));
    }

    @Test
    public void parseText_multipleTimestampsOnSameLine() {
        String lrc = "[00:10.00][00:30.00]Chorus\n";
        List<LyricLine> lines = LyricsParser.parseText(lrc);
        assertEquals(2, lines.size());
        assertEquals(10000L, lines.get(0).timeMs);
        assertEquals(30000L, lines.get(1).timeMs);
        assertEquals("Chorus", lines.get(0).text);
        assertEquals("Chorus", lines.get(1).text);
    }

    @Test
    public void parseText_handlesBomMetadataEmptyAndMalformedTags() {
        String bomLrc = "\uFEFF[ar:Artist]\n[ti:Title]\n[00:02.00]Hello\n[bad:tag]Fallback\n\n";
        List<LyricLine> lines = LyricsParser.parseText(bomLrc);
        assertEquals(2, lines.size());
        // parseLines() sorts timed lines first and keeps untimed fallback lines (-1) at the end.
        assertEquals(2000L, lines.get(0).timeMs);
        assertEquals("Hello", lines.get(0).text);
        assertEquals(-1L, lines.get(1).timeMs);
        assertEquals("[bad:tag]Fallback", lines.get(1).text);

        List<LyricLine> empty = LyricsParser.parseText("");
        assertNotNull(empty);
        assertTrue(empty.isEmpty());
    }

    @Test
    public void parseText_duplicateTimestampsRemainSortedAndSafe() {
        String lrc = "[00:05.00]B\n[00:05.00]A\n[00:02.00]First\n";
        List<LyricLine> lines = LyricsParser.parseText(lrc);
        assertEquals(3, lines.size());
        assertEquals(2000L, lines.get(0).timeMs);
        assertEquals(5000L, lines.get(1).timeMs);
        assertEquals(5000L, lines.get(2).timeMs);
    }

    @Test
    public void parseText_untimedPlainTextFallback() {
        String plain = "Line one\nLine two\n";
        List<LyricLine> lines = LyricsParser.parseText(plain);
        assertNotNull(lines);
        assertEquals(2, lines.size());
        assertEquals("Line one", lines.get(0).text);
    }
}
