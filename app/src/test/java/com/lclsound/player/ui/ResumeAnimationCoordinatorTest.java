package com.lclsound.player.ui;

import org.junit.Test;

import static org.junit.Assert.*;

public class ResumeAnimationCoordinatorTest {

    @Test
    public void blocksAnimationsDuringDeferWindow() {
        ResumeAnimationCoordinator c = new ResumeAnimationCoordinator();
        int gen = c.onResumeStart();
        assertTrue(c.isResumeDeferPending());
        assertFalse(c.isResumedForAnim());
        assertFalse(c.shouldAnimate(true, true));
        assertFalse(c.shouldAnimateHud(true));
        assertTrue(c.onResumeDeferFired(gen, false));
        assertTrue(c.shouldAnimate(true, true));
    }

    @Test
    public void rapidPauseResumeInvalidatesStaleDeferredCallback() {
        ResumeAnimationCoordinator c = new ResumeAnimationCoordinator();
        int gen1 = c.onResumeStart();
        c.onPause();
        int gen2 = c.onResumeStart();
        assertFalse(c.onResumeDeferFired(gen1, false));
        assertFalse(c.isResumedForAnim());
        assertTrue(c.onResumeDeferFired(gen2, false));
        assertTrue(c.isResumedForAnim());
    }

    @Test
    public void destroyedActivityNeverResumesAnimations() {
        ResumeAnimationCoordinator c = new ResumeAnimationCoordinator();
        int gen = c.onResumeStart();
        assertFalse(c.onResumeDeferFired(gen, true));
        assertFalse(c.isResumedForAnim());
    }

    @Test
    public void pauseClearsActiveAnimationState() {
        ResumeAnimationCoordinator c = new ResumeAnimationCoordinator();
        int gen = c.onResumeStart();
        assertTrue(c.onResumeDeferFired(gen, false));
        assertTrue(c.shouldAnimate(true, true));
        c.onPause();
        assertFalse(c.isResumedForAnim());
        assertFalse(c.shouldAnimate(true, true));
    }
}
