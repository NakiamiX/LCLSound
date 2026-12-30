package com.lclsound.player.player;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PlaybackStateMachineTest {

    private PlaybackStateMachine sm;

    @Before
    public void setUp() {
        sm = new PlaybackStateMachine();
    }

    @Test
    public void happyPath_idleToPlayingToPausedToPlaying() {
        assertEquals(PlaybackStateMachine.State.IDLE, sm.getState());
        sm.onSourceInitialized(true);
        assertEquals(PlaybackStateMachine.State.INITIALIZED, sm.getState());
        sm.onPrepareStart(true);
        assertTrue(sm.isPreparing());
        assertTrue(sm.onPrepared(true));
        assertEquals(PlaybackStateMachine.State.PLAYING, sm.getState());
        assertFalse(sm.isUserPaused());

        sm.onUserPause();
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());
        assertTrue(sm.isUserPaused());

        sm.onUserPlay();
        assertEquals(PlaybackStateMachine.State.PLAYING, sm.getState());
        assertFalse(sm.isUserPaused());
    }

    @Test
    public void pauseDuringPreparing_preventsAutoStartOnPrepared() {
        sm.onPrepareStart(true);
        sm.onUserPause();
        assertTrue(sm.isUserPaused());
        assertFalse(sm.onPrepared(true));
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());
    }

    @Test
    public void resumeDuringPreparing_startsWhenPrepared() {
        sm.onPrepareStart(false);
        sm.onUserPlay();
        assertTrue(sm.isPendingPlay());
        assertTrue(sm.onPrepared(true));
        assertEquals(PlaybackStateMachine.State.PLAYING, sm.getState());
    }

    @Test
    public void transientFocusLoss_pausesWithoutSettingUserPaused_andResumesOnGain() {
        sm.onPrepareStart(true);
        assertTrue(sm.onPrepared(true));

        sm.onFocusLostTransient();
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());
        assertTrue(sm.isFocusPaused());
        assertFalse(sm.isUserPaused());

        assertTrue(sm.onFocusGained());
        assertEquals(PlaybackStateMachine.State.PLAYING, sm.getState());
        assertFalse(sm.isFocusPaused());
    }

    @Test
    public void userPaused_neverAutoResumesOnFocusGain() {
        sm.onPrepareStart(true);
        assertTrue(sm.onPrepared(true));

        sm.onUserPause();
        sm.onFocusLostTransient();
        assertFalse(sm.onFocusGained());
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());
        assertTrue(sm.isUserPaused());
    }

    @Test
    public void permanentFocusLoss_stopsAutoResume() {
        sm.onPrepareStart(true);
        assertTrue(sm.onPrepared(true));

        sm.onFocusLostPermanent();
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());
        assertFalse(sm.onFocusGained());
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());
    }

    @Test
    public void delayedFocus_waitsUntilFocusGained() {
        sm.onPrepareStart(true);
        assertFalse(sm.onPrepared(false));
        assertTrue(sm.isDelayedFocusPending());
        assertEquals(PlaybackStateMachine.State.PAUSED, sm.getState());

        assertTrue(sm.onFocusGained());
        assertEquals(PlaybackStateMachine.State.PLAYING, sm.getState());
        assertFalse(sm.isDelayedFocusPending());
    }

    @Test
    public void rapidTrackSwitch_resetsStaleFlags() {
        sm.onPrepareStart(true);
        sm.onFocusLostTransient();
        sm.resetForNextTrack();
        assertEquals(PlaybackStateMachine.State.IDLE, sm.getState());
        assertFalse(sm.isFocusPaused());
        assertFalse(sm.isPendingPlay());
        assertFalse(sm.isDelayedFocusPending());
    }

    @Test
    public void errorAndCompletionAndReleaseAreDeterministic() {
        sm.onPrepareStart(true);
        assertTrue(sm.onPrepared(true));
        sm.onCompletion();
        assertEquals(PlaybackStateMachine.State.STOPPED, sm.getState());

        sm.onPrepareStart(true);
        sm.onError();
        assertEquals(PlaybackStateMachine.State.ERROR, sm.getState());
        assertFalse(sm.onPrepared(true));

        sm.onRelease();
        assertEquals(PlaybackStateMachine.State.RELEASED, sm.getState());
        sm.onUserPlay();
        assertEquals(PlaybackStateMachine.State.RELEASED, sm.getState());
    }
}
