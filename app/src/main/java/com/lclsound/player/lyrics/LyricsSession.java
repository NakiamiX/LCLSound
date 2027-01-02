package com.lclsound.player.lyrics;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.LyricLine;
import com.lclsound.player.MetadataHelper;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;
import com.lclsound.player.ui.LyricsDialogBuilder;
import com.lclsound.player.ui.LyricsSyncHelper;
import com.lclsound.player.ui.PlayerFormatters;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Manages active lyric session state (offset adjustments, status line formatting,
 * empty-state panel rendering, and applying parsed LyricLine lists).
 */
public final class LyricsSession {
    public interface Host {
        Context getContext();
        int dp(int value);
        String getLoadedTrackPath();
        boolean isCenterEmptyPanel();
        TextView lyricStatusView();
        LinearLayout lyricRows();
        ScrollView lyricScroll();
        LyricsDialogBuilder lyricsDialogBuilder();
        String effectiveCoverSource(MetadataHelper.TrackMeta meta);
        void onOffsetChanged(int offsetMs);
        void onLyricsStateReplaced(File lyricFile, List<LyricLine> parsed);
        void addLyricLineView(String text);
        void refreshSettingsOffsetUi();
        void updateLyricScrollSpacers();
        void refreshActiveLyricStyle();
        void syncProgressAndLyrics();
        void showToast(String message);
    }

    private final Host host;
    private String lastLyricStatusBase = "";

    public LyricsSession(Host host) {
        this.host = host;
    }

    public String getLastLyricStatusBase() {
        return lastLyricStatusBase;
    }

    public String formatOffsetLabel(int offsetMs) {
        return PlayerFormatters.formatOffsetLabel(offsetMs);
    }

    public void setLyricStatusBase(String base, int offsetMs) {
        lastLyricStatusBase = base == null ? "" : base;
        TextView statusView = host.lyricStatusView();
        if (statusView == null) return;
        if (offsetMs != 0) {
            double sec = offsetMs / 1000.0;
            String sign = sec > 0 ? "+" : "";
            ZhConverter.setText(statusView, lastLyricStatusBase
                    + String.format(Locale.US, " [%s%.1fs]", sign, sec));
        } else {
            ZhConverter.setText(statusView, lastLyricStatusBase);
        }
    }

    public void adjustLyricOffset(int currentOffsetMs, int deltaMs) {
        String path = host.getLoadedTrackPath();
        if (path == null || path.isEmpty()) {
            host.showToast(ZhConverter.tr("請先鎖定目標曲目"));
            return;
        }
        int next = (int) LyricsSyncHelper.nudgeOffsetMs(currentOffsetMs, deltaMs);
        PlaybackPrefs.setLyricOffsetMs(host.getContext(), path, next);
        host.onOffsetChanged(next);
        host.refreshSettingsOffsetUi();
        setLyricStatusBase(lastLyricStatusBase, next);
        host.syncProgressAndLyrics();
    }

    public void renderEmptyLyricsPanel(String messageText) {
        LinearLayout rows = host.lyricRows();
        if (rows == null) return;
        LinearLayout emptyWrap = host.lyricsDialogBuilder()
                .buildEmptyLyricsPanel(messageText, host.isCenterEmptyPanel());
        LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(-1, -2);
        wrapLp.topMargin = host.dp(8);
        rows.addView(emptyWrap, wrapLp);
    }

    public void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
        Context ctx = host.getContext();
        String path = host.getLoadedTrackPath();
        int offset = PlaybackPrefs.getLyricOffsetMs(ctx, path);
        host.onOffsetChanged(offset);
        host.refreshSettingsOffsetUi();
        host.onLyricsStateReplaced(lyricFile, parsed);
        LinearLayout rows = host.lyricRows();
        if (rows != null) rows.removeAllViews();

        if (parsed == null || parsed.isEmpty()) {
            setLyricStatusBase(host.effectiveCoverSource(meta)
                    + (PlaybackPrefs.isLyricAutoSearchBlocked(ctx, path)
                    ? " · NO-LRC 同調封鎖" : " · NO-LRC 信號遺失"), offset);
            renderEmptyLyricsPanel(ZhConverter.tr("暫無同步歌詞"));
            host.updateLyricScrollSpacers();
            host.refreshActiveLyricStyle();
            ScrollView sc = host.lyricScroll();
            if (sc != null) sc.scrollTo(0, 0);
            return;
        }

        setLyricStatusBase(host.effectiveCoverSource(meta) + " · "
                + (lyricFile != null ? "LRC 同步鎖定" : "MAGI 譯碼並線"), offset);
        for (LyricLine line : parsed) {
            host.addLyricLineView(line.text.isEmpty() ? "♪" : line.text);
        }
        host.updateLyricScrollSpacers();
        host.refreshActiveLyricStyle();
        ScrollView sc = host.lyricScroll();
        if (sc != null) sc.scrollTo(0, 0);
        host.syncProgressAndLyrics();
    }
}
