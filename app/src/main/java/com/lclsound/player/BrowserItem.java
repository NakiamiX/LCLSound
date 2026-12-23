package com.lclsound.player;

import java.io.File;

public final class BrowserItem {
    public final boolean isFolder;
    public final File file;
    public final String displayName;
    public final Track track;

    public static BrowserItem folder(File dir, String displayName) {
        return new BrowserItem(true, dir, displayName, null);
    }

    public static BrowserItem track(File file, Track track) {
        return new BrowserItem(false, file, track.title, track);
    }

    private BrowserItem(boolean isFolder, File file, String displayName, Track track) {
        this.isFolder = isFolder;
        this.file = file;
        this.displayName = displayName;
        this.track = track;
    }
}
