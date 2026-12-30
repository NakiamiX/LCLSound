package com.lclsound.player.media;

/**
 * Centralized transport, queue, and state broadcast action constants (Stage 3B).
 * Strictly preserves every string value from PlayerService V197 for full
 * backwards compatibility with notifications, headset buttons, widgets, and car head units.
 */
public final class MediaTransportActions {

    public static final String ACTION_PLAY = "com.lclsound.player.PLAY";
    public static final String ACTION_TOGGLE = "com.lclsound.player.TOGGLE";
    public static final String ACTION_NEXT = "com.lclsound.player.NEXT";
    public static final String ACTION_PREV = "com.lclsound.player.PREV";
    public static final String ACTION_PLAY_ONLY = "com.lclsound.player.PLAY_ONLY";
    public static final String ACTION_PAUSE_ONLY = "com.lclsound.player.PAUSE_ONLY";
    public static final String ACTION_AUTO_RESUME = "com.lclsound.player.AUTO_RESUME";
    public static final String ACTION_SEEK = "com.lclsound.player.SEEK";
    public static final String ACTION_CYCLE_MODE = "com.lclsound.player.CYCLE_MODE";
    public static final String ACTION_SLEEP_STATE = "com.lclsound.player.ACTION_SLEEP_STATE";
    public static final String ACTION_APPEND_QUEUE = "com.lclsound.player.APPEND_QUEUE";
    public static final String ACTION_PLAY_QUEUE_INDEX = "com.lclsound.player.PLAY_QUEUE_INDEX";
    public static final String ACTION_PLAY_LIST = "com.lclsound.player.PLAY_LIST";
    public static final String ACTION_PLAY_TEMP_LIST = "com.lclsound.player.PLAY_TEMP_LIST";
    public static final String ACTION_REMOVE_QUEUE_INDEX = "com.lclsound.player.REMOVE_QUEUE_INDEX";
    public static final String ACTION_CLEAR_QUEUE = "com.lclsound.player.CLEAR_QUEUE";
    public static final String ACTION_TOGGLE_FAV = "com.lclsound.player.TOGGLE_FAV";
    public static final String ACTION_CLEAR_FAVS = "com.lclsound.player.CLEAR_FAVS";
    public static final String ACTION_STOP_EXIT = "com.lclsound.player.STOP_EXIT";
    public static final String ACTION_REQUEST_STATE = "com.lclsound.player.REQUEST_STATE";
    public static final String ACTION_SET_SLEEP_TIMER = "com.lclsound.player.SET_SLEEP_TIMER";
    public static final String ACTION_SET_COVER_OVERRIDE = "com.lclsound.player.SET_COVER_OVERRIDE";
    public static final String ACTION_STATE = "com.lclsound.player.STATE";
    public static final String ACTION_QUEUE_RESULT = "com.lclsound.player.ACTION_QUEUE_RESULT";
    public static final String ACTION_TRACK_ERROR = "com.lclsound.player.TRACK_ERROR";

    private MediaTransportActions() {}
}
