package com.lclsound.player.player;

import android.content.Context;
import android.os.PowerManager;

/**
 * Safe, timeout-capped wrapper around PARTIAL_WAKE_LOCK.
 * Compatible with Android 5.1.1 (API 22) through Android 15+.
 */
public final class WakeLockController {

    private static final long DEFAULT_TIMEOUT_MS = 10L * 60L * 1000L; // 10 minutes safety cap

    private PowerManager.WakeLock wakeLock;

    public WakeLockController(Context context, String tag) {
        if (context == null) return;
        try {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, tag);
                wakeLock.setReferenceCounted(false);
            }
        } catch (Throwable ignored) {
            wakeLock = null;
        }
    }

    public synchronized boolean acquire() {
        return acquire(DEFAULT_TIMEOUT_MS);
    }

    public synchronized boolean acquire(long timeoutMs) {
        if (wakeLock == null) return false;
        try {
            if (!wakeLock.isHeld()) {
                if (timeoutMs > 0L) {
                    wakeLock.acquire(timeoutMs);
                } else {
                    wakeLock.acquire();
                }
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public synchronized boolean release() {
        if (wakeLock == null) return false;
        try {
            if (wakeLock.isHeld()) {
                wakeLock.release();
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public synchronized boolean isHeld() {
        return wakeLock != null && wakeLock.isHeld();
    }
}
