package com.lclsound.player.player;

/**
 * Deterministic, pure-Java playback state machine for LCL Sound.
 * Zero Android framework dependencies so it is 100% unit-testable on JVM
 * and strictly compatible with Android 5.1.1 (API 22) through Android 15+.
 *
 * Centralizes state transitions and disambiguates user-initiated pause
 * from system/focus-initiated pause and pending prepareAsync actions.
 */
public final class PlaybackStateMachine {

    public enum State {
        IDLE,
        INITIALIZED,
        PREPARING,
        PREPARED,
        PLAYING,
        PAUSED,
        STOPPED,
        ERROR,
        RELEASED
    }

    private State state = State.IDLE;
    private boolean userPaused = false;
    private boolean focusPaused = false;
    private boolean pendingPlay = false;
    private boolean delayedFocusPending = false;
    private boolean autoStart = false;

    public synchronized State getState() {
        return state;
    }

    public synchronized boolean isUserPaused() {
        return userPaused;
    }

    public synchronized boolean isFocusPaused() {
        return focusPaused;
    }

    public synchronized boolean isPendingPlay() {
        return pendingPlay;
    }

    public synchronized boolean isDelayedFocusPending() {
        return delayedFocusPending;
    }

    public synchronized boolean isAutoStart() {
        return autoStart;
    }

    public synchronized boolean isPreparing() {
        return state == State.PREPARING;
    }

    public synchronized boolean isPlaying() {
        return state == State.PLAYING;
    }

    public synchronized void onSourceInitialized(boolean autoStart) {
        if (state == State.RELEASED) return;
        this.state = State.INITIALIZED;
        this.autoStart = autoStart;
        this.pendingPlay = autoStart;
        this.focusPaused = false;
        this.delayedFocusPending = false;
        if (autoStart) {
            this.userPaused = false;
        }
    }

    public synchronized void onPrepareStart(boolean autoStart) {
        if (state == State.RELEASED) return;
        this.state = State.PREPARING;
        this.autoStart = autoStart;
        this.pendingPlay = autoStart;
        this.focusPaused = false;
        if (autoStart) {
            this.userPaused = false;
        }
    }

    /**
     * @return true if playback should start immediately upon preparation.
     */
    public synchronized boolean onPrepared(boolean hasAudioFocus) {
        if (state == State.RELEASED || state == State.STOPPED || state == State.ERROR) {
            return false;
        }
        this.state = State.PREPARED;
        boolean shouldStart = (autoStart || pendingPlay) && !userPaused && !focusPaused;
        if (shouldStart && hasAudioFocus) {
            this.state = State.PLAYING;
            this.pendingPlay = false;
            this.delayedFocusPending = false;
            return true;
        }
        if (shouldStart) {
            this.delayedFocusPending = true;
        }
        this.state = State.PAUSED;
        return false;
    }

    public synchronized void onUserPlay() {
        if (state == State.RELEASED) return;
        this.userPaused = false;
        this.focusPaused = false;
        if (state == State.PREPARING) {
            this.pendingPlay = true;
            this.autoStart = true;
        } else if (state == State.PREPARED || state == State.PAUSED || state == State.STOPPED) {
            this.state = State.PLAYING;
            this.pendingPlay = false;
            this.delayedFocusPending = false;
        }
    }

    public synchronized void onUserPause() {
        if (state == State.RELEASED) return;
        this.userPaused = true;
        this.focusPaused = false;
        this.pendingPlay = false;
        this.autoStart = false;
        this.delayedFocusPending = false;
        if (state == State.PLAYING || state == State.PREPARED) {
            this.state = State.PAUSED;
        }
    }

    /**
     * Transient focus loss (e.g. phone call / navigation prompt).
     * Never overwrites userPaused.
     */
    public synchronized void onFocusLostTransient() {
        if (state == State.RELEASED) return;
        if (state == State.PLAYING) {
            this.focusPaused = true;
            this.state = State.PAUSED;
        } else if (state == State.PREPARING && (autoStart || pendingPlay) && !userPaused) {
            this.focusPaused = true;
        }
    }

    /**
     * Permanent focus loss (another media player took over).
     * Stops playback cleanly without marking userPaused unless already paused by user.
     */
    public synchronized void onFocusLostPermanent() {
        if (state == State.RELEASED) return;
        this.focusPaused = false;
        this.pendingPlay = false;
        this.delayedFocusPending = false;
        this.autoStart = false;
        if (state == State.PLAYING || state == State.PREPARED) {
            this.state = State.PAUSED;
        }
    }

    public synchronized void onFocusDelayed() {
        if (state == State.RELEASED) return;
        this.delayedFocusPending = true;
        if (state == State.PLAYING) {
            this.focusPaused = true;
            this.state = State.PAUSED;
        }
    }

    /**
     * @return true if playback should resume automatically on focus gain.
     */
    public synchronized boolean onFocusGained() {
        if (state == State.RELEASED) return false;
        boolean shouldResume = (focusPaused || delayedFocusPending) && !userPaused;
        this.focusPaused = false;
        this.delayedFocusPending = false;
        if (shouldResume && (state == State.PAUSED || state == State.PREPARED)) {
            this.state = State.PLAYING;
            this.pendingPlay = false;
            return true;
        }
        return false;
    }

    public synchronized void onCompletion() {
        if (state == State.RELEASED) return;
        this.state = State.STOPPED;
        this.pendingPlay = false;
        this.focusPaused = false;
        this.delayedFocusPending = false;
    }

    public synchronized void onError() {
        if (state == State.RELEASED) return;
        this.state = State.ERROR;
        this.pendingPlay = false;
        this.focusPaused = false;
        this.delayedFocusPending = false;
        this.autoStart = false;
    }

    public synchronized void onStop() {
        if (state == State.RELEASED) return;
        this.state = State.STOPPED;
        this.pendingPlay = false;
        this.focusPaused = false;
        this.delayedFocusPending = false;
    }

    public synchronized void onRelease() {
        this.state = State.RELEASED;
        this.pendingPlay = false;
        this.focusPaused = false;
        this.delayedFocusPending = false;
        this.autoStart = false;
    }

    public synchronized void resetForNextTrack() {
        if (state == State.RELEASED) return;
        this.state = State.IDLE;
        this.pendingPlay = false;
        this.focusPaused = false;
        this.delayedFocusPending = false;
        this.autoStart = false;
    }
}
