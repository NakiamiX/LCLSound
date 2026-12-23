package com.lclsound.player;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.KeyEvent;

public class MediaButtonReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        if (!Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction())) return;

        KeyEvent event = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
        if (event == null) {
            PlaybackPrefs.appendLifecycleLog(context, "MBR", "onReceive null KeyEvent");
            return;
        }
        PlaybackPrefs.appendLifecycleLog(context, "MBR", "onReceive key=" + event.getKeyCode()
                + " act=" + event.getAction() + " rep=" + event.getRepeatCount()
                + " ordered=" + isOrderedBroadcast());
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) return;

        String serviceAction = null;
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                || keyCode == KeyEvent.KEYCODE_HEADSETHOOK) {
            serviceAction = PlayerService.ACTION_TOGGLE;
        } else if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY) {
            serviceAction = PlayerService.ACTION_PLAY_ONLY;
        } else if (keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE
                || keyCode == KeyEvent.KEYCODE_MEDIA_STOP) {
            serviceAction = PlayerService.ACTION_PAUSE_ONLY;
        } else if (keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
            serviceAction = PlayerService.ACTION_NEXT;
        } else if (keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
            serviceAction = PlayerService.ACTION_PREV;
        }

        if (serviceAction != null) {
            Intent svc = new Intent(context, PlayerService.class);
            svc.setAction(serviceAction);
            svc.putExtra("source", "mbr");
            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(svc);
                } else {
                    context.startService(svc);
                }
            } catch (Exception e) {
                PlaybackPrefs.appendLifecycleLog(context, "MBR", "startService err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
            }
            try {
                if (isOrderedBroadcast()) abortBroadcast();
            } catch (Exception e) {
                PlaybackPrefs.appendLifecycleLog(context, "MBR", "abortBroadcast err=" + e.getClass().getSimpleName());
            }
        }
    }
}
