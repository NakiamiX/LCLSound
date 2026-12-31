package com.lclsound.player;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class WordByWordLyricTest {

    @Test
    public void parsesEnhancedLrcWordTags() {
        String lrc = "[00:10.00]<00:10.00>你<00:10.50>好<00:11.00>世界\n";
        List<LyricLine> lines = LyricsParser.parseText(lrc);
        assertEquals(1, lines.size());
        LyricLine line = lines.get(0);
        assertEquals("你好世界", line.text);
        assertTrue(line.hasWordTimings());
        assertEquals(0f, line.wordFractionAt(9900L), 0.01f);
        assertTrue(line.wordFractionAt(10500L) > 0.2f);
        assertEquals(1f, line.wordFractionAt(13000L), 0.01f);
    }

    @Test
    public void convertsAndParsesNetEaseYrc() {
        String yrc = "[10000,2000](10000,500,0)天(10500,500,0)亮(11000,1000,0)了\n";
        String enhanced = LyricsParser.convertYrcToEnhancedLrc(yrc);
        assertTrue(enhanced.contains("<00:10.00>天"));
        List<LyricLine> lines = LyricsParser.parseText(enhanced);
        assertEquals(1, lines.size());
        assertEquals("天亮了", lines.get(0).text);
        assertTrue(lines.get(0).hasWordTimings());
    }

    @Test
    public void plainLrcKeepsWordTimingsDisabled() {
        List<LyricLine> lines = LyricsParser.parseText("[00:05.00]普通歌詞");
        assertEquals(1, lines.size());
        assertFalse(lines.get(0).hasWordTimings());
        assertEquals("普通歌詞", lines.get(0).text);
    }
}
