package com.lclsound.player.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import com.lclsound.player.BuildConfig;
import com.lclsound.player.LyricLine;
import com.lclsound.player.MetadataHelper;
import com.lclsound.player.PlaybackPrefs;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Coordinates track switch UI reset, off-main metadata/lyrics/cover resolution,
 * AT-Field auto-deploy scheduling, and automatic online lyrics lookup.
 */
public final class TrackChangeCoordinator {
    public static final class ResolvedLyrics {
        public final File file;
        public final List<LyricLine> lines;

        public ResolvedLyrics(File file, List<LyricLine> lines) {
            this.file = file;
            this.lines = lines;
        }
    }

    public interface Host {
        Activity getActivity();
        int dp(int value);
        ExecutorService ioExecutor();
        boolean isActivityDestroyed();
        long nextTrackGeneration();
        long nextDisplayCoverGeneration();
        long currentTrackGeneration();
        long currentDisplayCoverGeneration();
        String loadedTrackPath();
        void setLoadedTrackPath(String path);
        void onTrackResetUi(boolean playing);
        View searchBarRow();
        EditText searchInput();
        void clearCurrentLyricsState();
        void onEmptyTrackUi();
        ResolvedLyrics resolveLyricsOffMain(String targetPath);
        void onTrackMetaLoaded(String targetPath, MetadataHelper.TrackMeta meta, MetadataHelper.DisplayCover displayCover);
        void refreshUiRuntimeFlagsIfNeeded();
        boolean uiAnimationsEnabledCached();
        void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta);
        void maybeShowEggQuote(String path, MetadataHelper.DisplayCover displayCover, int coverMode, int presetIdx, long fileSize, long lastModified);
        void sendCoverOverrideToService(String targetPath, int coverMode, int presetIdx);
        Runnable pendingAtAutoDeployRunnable();
        void setPendingAtAutoDeployRunnable(Runnable r);
        String lastAutoDeployedTrackPath();
        void setLastAutoDeployedTrackPath(String path);
        void maybeTriggerAutoOnlineLyrics(String targetPath, List<LyricLine> parsed, MetadataHelper.TrackMeta meta);
    }

    private TrackChangeCoordinator() {}

    public static void onTrackChanged(final MainUiRefs refs, final Host host, String path, boolean playing) {
        final String targetPath = path == null ? "" : path;
        final long requestGeneration = host.nextTrackGeneration();
        final long coverRequestGeneration = host.nextDisplayCoverGeneration();
        host.setLoadedTrackPath(targetPath);
        host.onTrackResetUi(playing);

        View searchBarRow = host.searchBarRow();
        if (searchBarRow != null && searchBarRow.getVisibility() == View.VISIBLE) {
            searchBarRow.setVisibility(View.GONE);
        }
        EditText searchInput = host.searchInput();
        if (searchInput != null) {
            if (searchInput.hasFocus()) {
                InputMethodManager imm = (InputMethodManager) host.getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
                }
            }
            searchInput.setText("");
            searchInput.clearFocus();
        }
        host.clearCurrentLyricsState();
        if (targetPath.isEmpty()) {
            host.onEmptyTrackUi();
            return;
        }

        final ExecutorService io = host.ioExecutor();
        if (io.isShutdown()) return;
        final Activity act = host.getActivity();
        io.execute(() -> {
            final MetadataHelper.TrackMeta meta = MetadataHelper.getOrLoadCached(act, targetPath);
            final ResolvedLyrics resolved = host.resolveLyricsOffMain(targetPath);
            final File lyricFile = resolved != null ? resolved.file : null;
            final List<LyricLine> parsed = (resolved != null && resolved.lines != null) ? resolved.lines : new ArrayList<>();
            final MetadataHelper.DisplayCover displayCover =
                    MetadataHelper.resolveDisplayCover(act, targetPath, meta);
            final int coverMode = PlaybackPrefs.getCoverDisplayMode(act);
            final int presetIdx = MetadataHelper.getLastSessionPresetIdx(targetPath, coverMode);
            final File trackFile = new File(targetPath);
            final long fileSize = trackFile.isFile() ? trackFile.length() : -1L;
            final long lastModified = trackFile.isFile() ? trackFile.lastModified() : -1L;

            act.runOnUiThread(() -> {
                if (host.isActivityDestroyed()
                        || requestGeneration != host.currentTrackGeneration()
                        || coverRequestGeneration != host.currentDisplayCoverGeneration()
                        || !targetPath.equals(host.loadedTrackPath())
                        || meta == null) {
                    return;
                }
                host.onTrackMetaLoaded(targetPath, meta, displayCover);
                if (refs.trackTitleView != null) {
                    refs.trackTitleView.setText(meta.title);
                    refs.trackTitleView.setSelected(true);
                }
                if (refs.trackSubView != null) {
                    refs.trackSubView.setText(meta.artist + " · " + meta.album);
                    refs.trackSubView.setSelected(true);
                }
                if (refs.combatMiniTitleView != null) {
                    String miniArtist = (meta.artist == null || meta.artist.trim().isEmpty()) ? "LCL Sound" : meta.artist.trim();
                    refs.combatMiniTitleView.setText("⚠ " + meta.title + " · " + miniArtist);
                    refs.combatMiniTitleView.setSelected(true);
                }
                host.refreshUiRuntimeFlagsIfNeeded();
                boolean animOn = host.uiAnimationsEnabledCached();
                if (animOn && refs.trackTitleView != null) {
                    refs.trackTitleView.setAlpha(0.25f);
                    refs.trackTitleView.setTranslationY(-host.dp(6));
                    refs.trackTitleView.animate().alpha(1f).translationY(0f).setDuration(220).start();
                }
                if (refs.discView != null) {
                    refs.discView.resetAtField();
                }
                host.sendCoverOverrideToService(targetPath, coverMode, presetIdx);
                host.applyLyrics(lyricFile, parsed, meta);
                host.maybeShowEggQuote(targetPath, displayCover, coverMode, presetIdx, fileSize, lastModified);
                host.maybeTriggerAutoOnlineLyrics(targetPath, parsed, meta);
            });
        });
    }
}
