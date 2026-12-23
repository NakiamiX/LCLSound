package com.lclsound.player;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MediaMountReceiver extends BroadcastReceiver {
    private static final String TAG = "MediaMountRcv";
    public static final String ACTION_STORAGE_CHANGED = "com.lclsound.player.STORAGE_CHANGED";

    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || context == null) return;
        String event = intent.getAction();
        String mountPath = intent.getData() != null ? intent.getData().getPath() : "";

        PlaybackPrefs.appendLifecycleLog(context, TAG,
                "storage event=" + event + " mountPath=" + mountPath);

        Intent notify = new Intent(ACTION_STORAGE_CHANGED);
        notify.setPackage(context.getPackageName());
        notify.putExtra("event", event);
        if (mountPath != null && !mountPath.isEmpty()) {
            notify.putExtra("path", mountPath);
        }
        try {
            context.sendBroadcast(notify);
        } catch (Exception e) {
            PlaybackPrefs.appendLifecycleLog(context, TAG,
                    "sendBroadcast STORAGE_CHANGED failed err=" + e.getClass().getSimpleName());
        }

        if (Intent.ACTION_MEDIA_MOUNTED.equals(event)) {
            boolean autoResume = PlaybackPrefs.isAutoResume(context);
            boolean userPaused = PlaybackPrefs.isUserPaused(context);
            boolean hasSaved = !PlaybackPrefs.getLastPath(context).isEmpty()
                    || !PlaybackPrefs.getSavedQueue(context).isEmpty();
            if (!autoResume || userPaused || !hasSaved) {
                PlaybackPrefs.appendLifecycleLog(context, TAG,
                        "skip mount auto-resume autoResume=" + autoResume
                                + " userPaused=" + userPaused + " hasSaved=" + hasSaved);
                return;
            }
            Intent svc = new Intent(context, PlayerService.class);
            svc.setAction(PlayerService.ACTION_AUTO_RESUME);
            svc.putExtra("resumeReason", "media_mounted");
            svc.putExtra("mountPath", mountPath == null ? "" : mountPath);
            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(svc);
                } else {
                    context.startService(svc);
                }
            } catch (Exception e) {
                PlaybackPrefs.appendLifecycleLog(context, TAG,
                        "startService failed on mount err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
            }
        }
    }
}
