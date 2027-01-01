package com.lclsound.player;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

public class BootResumeReceiver extends BroadcastReceiver {
    private static final String TAG = "BootResumeRcv";
    private static final long MAX_BOOT_UPTIME_MS = 5L * 60_000L;
    private static final String GUARD_PREFS = "boot_resume_guard";
    private static final String KEY_LAST_BOOT_COUNT = "last_boot_count";
    private static final String KEY_LAST_BOOT_WALL_MS = "last_boot_wall_ms";

    @Override public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)
                && !"com.htc.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }
        PlaybackPrefs.clearUiForegroundSnapshot(context);
        long uptimeMs = SystemClock.elapsedRealtime();
        boolean autoResume = PlaybackPrefs.isAutoResume(context);
        boolean userPaused = PlaybackPrefs.isUserPaused(context);
        boolean hasSaved = !PlaybackPrefs.getLastPath(context).isEmpty()
                || !PlaybackPrefs.getSavedQueue(context).isEmpty();
        PlaybackPrefs.appendLifecycleLog(context, TAG,
                "boot action=" + action + " uptimeMs=" + uptimeMs + " autoResume=" + autoResume
                        + " userPaused=" + userPaused + " hasSaved=" + hasSaved);

        if (!autoResume || userPaused || !hasSaved) return;

        // Guard 1: ignore delayed/flushed BOOT_COMPLETED broadcasts long after actual boot
        // (e.g., OEM launchers lifting stopped-state when long-pressing the app icon).
        if (uptimeMs > MAX_BOOT_UPTIME_MS) {
            PlaybackPrefs.appendLifecycleLog(context, TAG,
                    "skip stale boot broadcast uptimeMs=" + uptimeMs + " maxMs=" + MAX_BOOT_UPTIME_MS);
            return;
        }

        // Guard 2: allow at most one auto-resume per boot session.
        SharedPreferences guard = context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE);
        int bootCount = -1;
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                bootCount = Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
            } catch (Exception ignored) {}
        }
        long bootWallMs = System.currentTimeMillis() - uptimeMs;
        if (bootCount >= 0) {
            int lastCount = guard.getInt(KEY_LAST_BOOT_COUNT, -1);
            if (lastCount == bootCount) {
                PlaybackPrefs.appendLifecycleLog(context, TAG,
                        "skip duplicate boot broadcast bootCount=" + bootCount);
                return;
            }
            guard.edit().putInt(KEY_LAST_BOOT_COUNT, bootCount).putLong(KEY_LAST_BOOT_WALL_MS, bootWallMs).apply();
        } else {
            long lastWall = guard.getLong(KEY_LAST_BOOT_WALL_MS, 0L);
            if (lastWall > 0L && Math.abs(bootWallMs - lastWall) < 60_000L) {
                PlaybackPrefs.appendLifecycleLog(context, TAG,
                        "skip duplicate boot broadcast bootWallMs=" + bootWallMs);
                return;
            }
            guard.edit().putLong(KEY_LAST_BOOT_WALL_MS, bootWallMs).apply();
        }

        Intent svc = new Intent(context, PlayerService.class);
        svc.setAction(PlayerService.ACTION_AUTO_RESUME);
        svc.putExtra("resumeReason", "boot_completed");
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(svc);
            } else {
                context.startService(svc);
            }
        } catch (Exception e) {
            PlaybackPrefs.appendLifecycleLog(context, TAG,
                    "startService failed err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
        }
    }
}
