package com.lclsound.player.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates Settings Drawer sector collapse state, theme refreshers, and preset/sector counts (V230).
 * Pure Java — zero Android View/Context coupling so state transitions are JVM-testable.
 */
public final class SettingsDrawerController {

    private final List<Runnable> collapseResetters = new ArrayList<>();
    private final List<Runnable> themeRefreshers = new ArrayList<>();
    private boolean open = false;

    public void markOpen() {
        open = true;
    }

    public void markClosed() {
        open = false;
    }

    public boolean isOpen() {
        return open;
    }

    public void clearCallbacks() {
        collapseResetters.clear();
        themeRefreshers.clear();
    }

    public void registerCollapseResetter(Runnable r) {
        if (r != null) collapseResetters.add(r);
    }

    public void registerThemeRefresher(Runnable r) {
        if (r != null) themeRefreshers.add(r);
    }

    public void resetAllCollapsed() {
        for (int i = 0; i < collapseResetters.size(); i++) {
            collapseResetters.get(i).run();
        }
    }

    public void refreshAllThemes() {
        for (int i = 0; i < themeRefreshers.size(); i++) {
            themeRefreshers.get(i).run();
        }
    }

    public int getCollapseResetterCount() {
        return collapseResetters.size();
    }

    public int getThemeRefresherCount() {
        return themeRefreshers.size();
    }

    public static String sectorOneCountLabel(boolean hasCarLiteMode) {
        return hasCarLiteMode ? "4項" : "3項";
    }

    public static String sectorTwoCountLabel(boolean hasCarLiteMode) {
        return hasCarLiteMode ? "8項" : "7項";
    }
}
