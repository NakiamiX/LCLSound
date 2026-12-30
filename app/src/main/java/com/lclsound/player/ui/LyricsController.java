package com.lclsound.player.ui;

/**
 * Coordinates lyrics auto-search deduplication, batch download state, and offset clamping (V230).
 * Pure Java — zero Android dependencies so all state transitions are JVM-testable.
 */
public final class LyricsController {

    private String lastAutoSearchedPath = "";
    private boolean batchRunning = false;
    private int batchCompleted = 0;
    private int batchTotal = 0;
    private int batchMatched = 0;

    public boolean shouldAutoSearch(String trackPath, boolean lyricsEmpty, boolean autoEnabled, boolean blocked) {
        if (!autoEnabled || !lyricsEmpty || blocked) return false;
        if (trackPath == null || trackPath.isEmpty()) return false;
        return !trackPath.equals(lastAutoSearchedPath);
    }

    public void markAutoSearched(String trackPath) {
        this.lastAutoSearchedPath = trackPath == null ? "" : trackPath;
    }

    public void resetAutoSearch() {
        this.lastAutoSearchedPath = "";
    }

    public String getLastAutoSearchedPath() {
        return lastAutoSearchedPath;
    }

    public long nudgeOffsetMs(long currentMs, long deltaMs) {
        return LyricsSyncHelper.nudgeOffsetMs(currentMs, deltaMs);
    }

    public boolean startBatch(int total) {
        if (batchRunning || total <= 0) return false;
        batchRunning = true;
        batchCompleted = 0;
        batchTotal = total;
        batchMatched = 0;
        return true;
    }

    public void recordBatchStep(boolean matched) {
        if (!batchRunning) return;
        batchCompleted++;
        if (matched) batchMatched++;
    }

    public void finishBatch() {
        batchRunning = false;
    }

    public boolean isBatchRunning() {
        return batchRunning;
    }

    public int getBatchCompleted() {
        return batchCompleted;
    }

    public int getBatchTotal() {
        return batchTotal;
    }

    public int getBatchMatched() {
        return batchMatched;
    }
}
