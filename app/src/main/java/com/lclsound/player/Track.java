package com.lclsound.player;

public class Track {
    public final String path;
    public final String title;
    public final String artist;
    public final String album;
    public final int durationMs;

    public Track(String path, String title) {
        this(path, title, "", "", 0);
    }

    public Track(String path, String title, String artist, String album, int durationMs) {
        this.path = path;
        this.title = title;
        this.artist = artist == null ? "" : artist;
        this.album = album == null ? "" : album;
        this.durationMs = durationMs;
    }
}
