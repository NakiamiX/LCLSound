package com.lclsound.player.ui;

import com.lclsound.player.data.TrackFilterHelper;

/**
 * Coordinates playlist drawer tab state, visibility, search query matching, and source banners (V230).
 * Pure Java — zero Android dependencies so all state transitions are JVM-testable.
 */
public final class PlaylistDrawerController {

    public static final int TAB_QUEUE = 0;
    public static final int TAB_FAVORITES = 1;
    public static final int TAB_LIBRARY = 2;

    private int activeTab = TAB_QUEUE;
    private boolean open = false;
    private String searchQuery = "";

    public int getActiveTab() {
        return activeTab;
    }

    public boolean setActiveTab(int tab) {
        if (tab < TAB_QUEUE || tab > TAB_LIBRARY) return false;
        if (this.activeTab == tab) return false;
        this.activeTab = tab;
        return true;
    }

    public void markOpen() {
        open = true;
    }

    public void markClosed() {
        open = false;
    }

    public boolean isOpen() {
        return open;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String query) {
        this.searchQuery = query == null ? "" : query.trim();
    }

    public boolean matchesFilter(String title, String artist, String album, String path) {
        return TrackFilterHelper.matchesQuery(searchQuery, title, artist, album);
    }

    public static String formatSourceBanner(String sourceLabel) {
        if (sourceLabel == null || sourceLabel.trim().isEmpty()) {
            return "○ 當前播放來源：出擊序列";
        }
        return "● 當前播放來源：" + sourceLabel.trim();
    }
}
