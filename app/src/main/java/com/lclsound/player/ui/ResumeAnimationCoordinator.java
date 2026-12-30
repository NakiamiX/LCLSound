package com.lclsound.player.ui;

/**
 * Pure Java state machine coordinating background/foreground resume animation gating (V220 / P3).
 *
 * Prevents IPC playback-state updates (updatePlayStateUI) arriving inside the post-resume
 * deferral window from restarting animations early and racing with resetRotationClock().
 */
public final class ResumeAnimationCoordinator {

    private boolean resumedForAnim = false;
    private boolean resumeDeferPending = false;
    private int generation = 0;

    public int onResumeStart() {
        resumedForAnim = false;
        resumeDeferPending = true;
        return ++generation;
    }

    public boolean onResumeDeferFired(int scheduledGeneration, boolean activityDestroyed) {
        if (activityDestroyed || scheduledGeneration != generation) {
            return false;
        }
        resumeDeferPending = false;
        resumedForAnim = true;
        return true;
    }

    public void onPause() {
        generation++;
        resumeDeferPending = false;
        resumedForAnim = false;
    }

    public boolean isResumedForAnim() {
        return resumedForAnim;
    }

    public boolean isResumeDeferPending() {
        return resumeDeferPending;
    }

    public boolean shouldAnimate(boolean playing, boolean animationsEnabled) {
        return resumedForAnim && playing && animationsEnabled;
    }

    public boolean shouldAnimateHud(boolean animationsEnabled) {
        return resumedForAnim && animationsEnabled;
    }
}
