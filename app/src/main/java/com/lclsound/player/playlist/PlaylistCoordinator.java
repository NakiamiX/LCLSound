package com.lclsound.player.playlist;

import com.lclsound.player.LibraryScanner;
import com.lclsound.player.ScanCacheStore;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Coordinates playlist row rebuilding and case-insensitive filtering.
 * Uses a narrow Host callback interface so MainActivity owns UI widgets only.
 */
public final class PlaylistCoordinator {
    public interface RowConsumer {
        void onRowRebuilt(int queueIndex, String path, String title, String artist, String album, String fileName);
    }

    public interface Host {
        List<String> getQueuePaths();
        Map<String, ScanCacheStore.CacheEntry> getCachedTrackMeta();
        String getFilterQuery();
        void clearAllRows();
        void addRow(int queueIndex, String path, String title, String artist, String album, String fileName);
        void applyFilter(String query);
    }

    private final Host host;

    public PlaylistCoordinator(Host host) {
        this.host = host;
    }

    public void rebuildFromQueue() {
        host.clearAllRows();
        List<String> queue = host.getQueuePaths();
        Map<String, ScanCacheStore.CacheEntry> metaMap = host.getCachedTrackMeta();
        for (int i = 0; i < queue.size(); i++) {
            String p = queue.get(i);
            String fileName = LibraryScanner.stripExt(new File(p).getName());
            ScanCacheStore.CacheEntry meta = metaMap.get(p);
            String title = (meta != null && !meta.title.isEmpty()) ? meta.title : fileName;
            String artist = meta != null ? meta.artist : "";
            String album = meta != null ? meta.album : "";
            host.addRow(i, p, title, artist, album, fileName);
        }
        host.applyFilter(host.getFilterQuery());
    }

    /** Pure filter matcher for JVM unit testing. */
    public static boolean matchesQuery(String searchBlob, String query) {
        if (query == null) return true;
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        return searchBlob != null && searchBlob.contains(q);
    }
}
