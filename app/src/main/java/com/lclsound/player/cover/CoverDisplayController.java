package com.lclsound.player.cover;

import android.content.Context;
import android.graphics.Bitmap;

import com.lclsound.player.MetadataHelper;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.bridge.PlayerCommandBridge;

import java.io.File;
import java.util.concurrent.ExecutorService;

/**
 * Coordinates album cover display updates, ambient blur source binding,
 * cover override forwarding to PlayerService, and async cover resolution
 * with generation guards against stale callbacks.
 */
public final class CoverDisplayController {
    public interface Host {
        Context getContext();
        PlayerCommandBridge bridge();
        ExecutorService ioExecutor();
        boolean isDestroyed();
        void runOnUiThread(Runnable r);
        String getLoadedTrackPath();
        long getTrackGeneration();
        void onApplyCoverBitmap(Bitmap bmp, boolean sameCover);
        void onCoverMetadataUpdated(MetadataHelper.TrackMeta fresh,
                                    MetadataHelper.DisplayCover dc,
                                    String displayCoverSource,
                                    int coverMode,
                                    int presetIdx,
                                    long fileSize,
                                    long lastModified);
    }

    private final Host host;
    private Bitmap currentCoverBitmap;
    private String currentDisplayCoverSource = "";
    private long displayCoverGeneration = 0L;

    public CoverDisplayController(Host host) {
        this.host = host;
    }

    public Bitmap getCurrentCoverBitmap() {
        return currentCoverBitmap;
    }

    public String getCurrentDisplayCoverSource() {
        return currentDisplayCoverSource;
    }

    public void setCurrentDisplayCoverSource(String source) {
        this.currentDisplayCoverSource = source == null ? "" : source;
    }

    public void setCoverBitmap(Bitmap bmp) {
        boolean sameCover = (bmp != null && bmp == currentCoverBitmap && !bmp.isRecycled());
        currentCoverBitmap = bmp;
        host.onApplyCoverBitmap(bmp, sameCover);
    }

    public String effectiveCoverSource(MetadataHelper.TrackMeta meta) {
        if (currentDisplayCoverSource != null && !currentDisplayCoverSource.isEmpty()) {
            return currentDisplayCoverSource;
        }
        return meta != null && meta.coverSource != null ? meta.coverSource : "NERV 預設影像";
    }

    public void refreshCurrentTrackDisplayCover() {
        final String path = host.getLoadedTrackPath();
        final long requestGeneration = host.getTrackGeneration();
        final long coverRequestGeneration = ++displayCoverGeneration;
        final ExecutorService io = host.ioExecutor();
        if (path == null || path.isEmpty() || io == null || io.isShutdown()) return;
        final Context ctx = host.getContext();
        io.execute(() -> {
            final MetadataHelper.TrackMeta fresh = MetadataHelper.getOrLoadCached(ctx, path);
            final MetadataHelper.DisplayCover dc = MetadataHelper.resolveDisplayCover(ctx, path, fresh);
            final int coverMode = PlaybackPrefs.getCoverDisplayMode(ctx);
            final int presetIdx = MetadataHelper.getLastSessionPresetIdx(path, coverMode);
            final File trackFile = new File(path);
            final long fileSize = trackFile.isFile() ? trackFile.length() : -1L;
            final long lastModified = trackFile.isFile() ? trackFile.lastModified() : -1L;
            host.runOnUiThread(() -> {
                if (host.isDestroyed()
                        || requestGeneration != host.getTrackGeneration()
                        || coverRequestGeneration != displayCoverGeneration
                        || !path.equals(host.getLoadedTrackPath())
                        || fresh == null) {
                    return;
                }
                currentDisplayCoverSource = dc != null ? dc.coverSource : fresh.coverSource;
                setCoverBitmap(dc != null ? dc.bitmap : null);
                sendCoverOverrideToService(path, coverMode, presetIdx);
                host.onCoverMetadataUpdated(fresh, dc, currentDisplayCoverSource,
                        coverMode, presetIdx, fileSize, lastModified);
            });
        });
    }

    public void sendCoverOverrideToService(String path, int mode, int presetIdx) {
        host.bridge().sendCoverOverride(path, mode, presetIdx);
    }
}
