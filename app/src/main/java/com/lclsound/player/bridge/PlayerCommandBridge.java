package com.lclsound.player.bridge;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import com.lclsound.player.PlayerService;

/**
 * Narrow command & state-query bridge between UI layer and PlayerService (:playback).
 * Keeps all cross-process Intent action/extra contracts strictly unchanged.
 */
public final class PlayerCommandBridge {
    private final Context appContext;

    public PlayerCommandBridge(Context context) {
        this.appContext = context.getApplicationContext() != null
                ? context.getApplicationContext()
                : context;
    }

    public boolean sendPlayerCmd(Intent intent) {
        if (intent == null) return false;
        try {
            return appContext.startService(intent) != null;
        } catch (Exception e) {
            return false;
        }
    }

    public void sendPlayerAction(String action) {
        if (action == null || action.isEmpty()) return;
        Intent i = new Intent(appContext, PlayerService.class);
        i.setAction(action);
        sendPlayerCmd(i);
    }

    public void requestPlayerState(boolean includeQueue) {
        requestPlayerState(includeQueue, false);
    }

    public void requestPlayerState(boolean includeQueue, boolean fromForeground) {
        Intent i = new Intent(appContext, PlayerService.class);
        i.setAction(PlayerService.ACTION_REQUEST_STATE);
        i.putExtra("includeQueue", includeQueue);
        if (fromForeground) i.putExtra("fromForeground", true);
        sendPlayerCmd(i);
    }

    public void sendCoverOverride(String path, int mode, int presetIdx) {
        if (path == null || path.isEmpty()) return;
        Intent i = new Intent(appContext, PlayerService.class);
        i.setAction(PlayerService.ACTION_SET_COVER_OVERRIDE);
        i.putExtra(PlayerService.EXTRA_COVER_PATH, path);
        i.putExtra(PlayerService.EXTRA_COVER_MODE, mode);
        i.putExtra(PlayerService.EXTRA_COVER_PRESET_IDX, presetIdx);
        sendPlayerCmd(i);
    }

    public int getEstimatedPositionMs(boolean playing, int positionMs, int durationMs, long stateElapsedMs) {
        return estimatePositionMs(playing, positionMs, durationMs, stateElapsedMs, SystemClock.elapsedRealtime());
    }

    /** Pure position estimator for JVM unit testing. */
    public static int estimatePositionMs(boolean playing, int positionMs, int durationMs,
                                         long stateElapsedMs, long nowElapsedMs) {
        if (!playing) return positionMs;
        long delta = Math.max(0L, nowElapsedMs - stateElapsedMs);
        int est = positionMs + (int) delta;
        return durationMs > 0 ? Math.min(est, durationMs) : est;
    }
}
