package com.lclsound.player.ui;

import com.lclsound.player.LclSyncTurntableView;

import android.content.Context;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

/**
 * Builds the transparent turntable touch overlay managing:
 * - Directional swipe (all modes, portrait & landscape): left/up=prev, right/down=next
 * - Portrait (normal) tap/hold: AT-Field tap/charge/deploy gestures
 * - Landscape & Immersive Mode tap: play/pause
 * - Immersive Mode long-press (>=650ms): exit immersive mode and restore bottom dock
 */
public final class DiscTapZoneHelper {
    public interface Host {
        Context getUiContext();
        boolean isPortraitUi();
        LclSyncTurntableView discView();
        void onTogglePortraitLyrics();
        void onTogglePlay();
        void onPrevTrack();
        void onNextTrack();
        void onDiscSwipe(float dirX, float dirY, boolean isNext);
        boolean isImmersiveMode();
        void onExitImmersiveMode();
        void onToggleCombatFromImmersive();
    }

    private DiscTapZoneHelper() {}

    public static View create(final Host host) {
        final Context ctx = host.getUiContext();
        final View discTapZone = new View(ctx);
        discTapZone.setBackgroundColor(Color.TRANSPARENT);
        discTapZone.setClickable(true);
        discTapZone.setContentDescription(ZhConverter.tr("左滑或上滑上一首，右滑或下滑下一首，輕點播放／暫停或啟動 AT 力場"));

        final float density = ctx.getResources().getDisplayMetrics().density;
        final int touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        final float swipeThreshold = Math.max(touchSlop * 2f, 44f * density);
        final float[] downXY = new float[2];
        final boolean[] chargeStarted = {false};
        final boolean[] holdCancelled = {false};
        final boolean[] swipeHandled = {false};
        final boolean[] exitLongFired = {false};
        final long[] downElapsedMs = {0L};
        final long autoChargeDelayMs = Math.max(140L, ViewConfiguration.getTapTimeout() + 60L);
        final long exitImmersiveHoldMs = 650L;
        final long[] lastImmersiveTapMs = {0L};
        final Runnable pendingImmersiveSingleTap = () -> {
            lastImmersiveTapMs[0] = 0L;
            host.onTogglePlay();
        };
        final long doubleTapWindowMs = 260L;


        final Runnable exitImmersiveTask = () -> {
            if (!holdCancelled[0] && !swipeHandled[0] && host.isImmersiveMode()) {
                discTapZone.removeCallbacks(pendingImmersiveSingleTap);
                lastImmersiveTapMs[0] = 0L;
                exitLongFired[0] = true;
                holdCancelled[0] = true;
                host.onExitImmersiveMode();
            }
        };

        final Runnable autoChargeTask = () -> {
            LclSyncTurntableView discView = host.discView();
            if (holdCancelled[0] || chargeStarted[0] || swipeHandled[0]
                    || host.isImmersiveMode() || !host.isPortraitUi() || discView == null) return;
            if (!PlaybackPrefs.isAnimationsEnabled(ctx)) return;
            int st = discView.getAtFieldState();
            if (st == LclSyncTurntableView.AT_IDLE
                    || st == LclSyncTurntableView.AT_RIPPLE
                    || st == LclSyncTurntableView.AT_ARMED) {
                chargeStarted[0] = true;
                discView.beginAtCharge(downElapsedMs[0]);
            }
        };

        discTapZone.setOnTouchListener((v, ev) -> {
            final boolean immersive = host.isImmersiveMode();
            final boolean portraitNormal = host.isPortraitUi() && !immersive && PlaybackPrefs.isAnimationsEnabled(ctx);
            final LclSyncTurntableView discView = host.discView();
            int action = ev.getActionMasked();

            if (action == MotionEvent.ACTION_DOWN) {
                discTapZone.removeCallbacks(autoChargeTask);
                discTapZone.removeCallbacks(exitImmersiveTask);
                downXY[0] = ev.getX();
                downXY[1] = ev.getY();
                downElapsedMs[0] = SystemClock.elapsedRealtime();
                holdCancelled[0] = false;
                chargeStarted[0] = false;
                swipeHandled[0] = false;
                exitLongFired[0] = false;
                if (immersive) {
                    discTapZone.postDelayed(exitImmersiveTask, exitImmersiveHoldMs);
                } else if (portraitNormal && discView != null) {
                    discTapZone.postDelayed(autoChargeTask, autoChargeDelayMs);
                }
                return true;
            } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
                discTapZone.removeCallbacks(autoChargeTask);
                discTapZone.removeCallbacks(exitImmersiveTask);
                holdCancelled[0] = true;
                swipeHandled[0] = true;
                if (chargeStarted[0] && discView != null) {
                    chargeStarted[0] = false;
                    discView.cancelAtChargeToArmed();
                }
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                float dx = ev.getX() - downXY[0];
                float dy = ev.getY() - downXY[1];
                if (!holdCancelled[0] && (dx * dx + dy * dy) > (touchSlop * touchSlop)) {
                    discTapZone.removeCallbacks(autoChargeTask);
                    discTapZone.removeCallbacks(exitImmersiveTask);
                    discTapZone.removeCallbacks(pendingImmersiveSingleTap);
                    lastImmersiveTapMs[0] = 0L;
                    holdCancelled[0] = true;
                    if (chargeStarted[0] && discView != null) {
                        chargeStarted[0] = false;
                        discView.cancelAtChargeToArmed();
                    }
                }
                // Check horizontal (left=prev, right=next) and vertical (up=prev, down=next) swipes
                boolean hSwipe = !swipeHandled[0] && Math.abs(dx) >= swipeThreshold && Math.abs(dx) > Math.abs(dy) * 1.35f;
                boolean vSwipe = !swipeHandled[0] && Math.abs(dy) >= swipeThreshold && Math.abs(dy) > Math.abs(dx) * 1.35f;
                if (hSwipe || vSwipe) {
                    discTapZone.removeCallbacks(autoChargeTask);
                    discTapZone.removeCallbacks(exitImmersiveTask);
                    discTapZone.removeCallbacks(pendingImmersiveSingleTap);
                    lastImmersiveTapMs[0] = 0L;
                    holdCancelled[0] = true;
                    swipeHandled[0] = true;
                    if (chargeStarted[0] && discView != null) {
                        chargeStarted[0] = false;
                        discView.cancelAtChargeToArmed();
                    }
                    if (hSwipe) {
                        boolean isNext = dx > 0f;
                        host.onDiscSwipe(isNext ? 1f : -1f, 0f, isNext);
                    } else {
                        boolean isNext = dy > 0f;
                        host.onDiscSwipe(0f, isNext ? 1f : -1f, isNext);
                    }
                    return true;
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                discTapZone.removeCallbacks(autoChargeTask);
                discTapZone.removeCallbacks(exitImmersiveTask);
                if (exitLongFired[0] || swipeHandled[0]) {
                    return true;
                }
                if (!holdCancelled[0]) {
                    if (portraitNormal && discView != null) {
                        long heldMs = SystemClock.elapsedRealtime() - downElapsedMs[0];
                        if (chargeStarted[0] || heldMs >= 550L) {
                            if (!chargeStarted[0]) {
                                int state = discView.getAtFieldState();
                                if (state == LclSyncTurntableView.AT_IDLE
                                        || state == LclSyncTurntableView.AT_RIPPLE
                                        || state == LclSyncTurntableView.AT_ARMED) {
                                    discView.beginAtCharge(downElapsedMs[0]);
                                }
                            }
                            chargeStarted[0] = false;
                            if (!discView.finishAtChargeIfElapsed()
                                    && discView.getAtFieldState() == LclSyncTurntableView.AT_CHARGING) {
                                discView.cancelAtChargeToArmed();
                            }
                        } else {
                            v.performClick();
                        }
                    } else {
                        v.performClick();
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                discTapZone.removeCallbacks(autoChargeTask);
                discTapZone.removeCallbacks(exitImmersiveTask);
                holdCancelled[0] = true;
                if (chargeStarted[0] && discView != null) {
                    chargeStarted[0] = false;
                    discView.cancelAtChargeToArmed();
                }
                return true;
            }
            return false;
        });

        discTapZone.setOnClickListener(v -> {
            if (host.isImmersiveMode()) {
                long now = SystemClock.elapsedRealtime();
                if (lastImmersiveTapMs[0] != 0L && (now - lastImmersiveTapMs[0]) <= doubleTapWindowMs) {
                    discTapZone.removeCallbacks(pendingImmersiveSingleTap);
                    lastImmersiveTapMs[0] = 0L;
                    host.onToggleCombatFromImmersive();
                } else {
                    lastImmersiveTapMs[0] = now;
                    discTapZone.removeCallbacks(pendingImmersiveSingleTap);
                    discTapZone.postDelayed(pendingImmersiveSingleTap, doubleTapWindowMs);
                }
                return;
            }
            if (!host.isPortraitUi()) {
                host.onTogglePlay();
                return;
            }
            LclSyncTurntableView discView = host.discView();
            if (!PlaybackPrefs.isAnimationsEnabled(ctx)) {
                host.onTogglePortraitLyrics();
            } else if (discView != null) {
                if (discView.getAtFieldState() == LclSyncTurntableView.AT_ARMED) {
                    discView.deployAtFromArmed();
                } else {
                    discView.triggerAtRippleToArmed();
                }
            }
        });

        return discTapZone;
    }
}
