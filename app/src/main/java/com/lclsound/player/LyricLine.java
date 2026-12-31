package com.lclsound.player;

public final class LyricLine {
    public final long timeMs;
    public final String text;
    public final long[] wordTimesMs;
    public final int[] wordCharEnds;

    public LyricLine(long timeMs, String text) {
        this(timeMs, text, null, null);
    }

    public LyricLine(long timeMs, String text, long[] wordTimesMs, int[] wordCharEnds) {
        this.timeMs = timeMs;
        this.text = text;
        this.wordTimesMs = wordTimesMs;
        this.wordCharEnds = wordCharEnds;
    }

    public boolean hasWordTimings() {
        return wordTimesMs != null && wordCharEnds != null
                && wordTimesMs.length > 0 && wordTimesMs.length == wordCharEnds.length;
    }

    /** Computes exact character-weighted karaoke sweep progress (0..1) from word timings. */
    public float wordFractionAt(long positionMs) {
        if (!hasWordTimings() || text == null || text.isEmpty()) return 0f;
        int totalLen = text.length();
        int n = wordTimesMs.length;
        if (positionMs <= wordTimesMs[0]) return 0f;
        for (int i = 0; i < n; i++) {
            long ws = wordTimesMs[i];
            int charStart = (i == 0) ? 0 : wordCharEnds[i - 1];
            int charEnd = Math.min(totalLen, wordCharEnds[i]);
            long we = (i + 1 < n) ? Math.max(ws + 1L, wordTimesMs[i + 1]) : (ws + 450L);
            if (positionMs < we) {
                float local = (positionMs - ws) / (float) Math.max(1L, we - ws);
                if (local < 0f) local = 0f;
                if (local > 1f) local = 1f;
                float posChar = charStart + local * (charEnd - charStart);
                return Math.max(0f, Math.min(1f, posChar / totalLen));
            }
        }
        return 1f;
    }
}
