package com.lclsound.player.lyrics;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.lclsound.player.LyricLine;
import com.lclsound.player.LyricsParser;
import com.lclsound.player.MetadataHelper;
import com.lclsound.player.OnlineLyricsHelper;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Coordinates single-track and batch online lyrics lookup via OnlineLyricsHelper
 * with V273 empty-lyric rejection guard and memory-LRC fallback when sidecar file parse returns empty.
 */
public final class OnlineLyricsCoordinator {
    public interface Host {
        Context getContext();
        ExecutorService networkExecutor();
        boolean isDestroyed();
        void runOnUiThread(Runnable r);
        String getLoadedTrackPath();
        MetadataHelper.TrackMeta getCurrentMeta();
        View searchBarRow();
        EditText searchInput();
        TextView lyricStatusView();
        String effectiveCoverSource(MetadataHelper.TrackMeta meta);
        void setLyricStatusBase(String base);
        void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta);
        void showToast(String message);
    }

    public interface BatchHost {
        Context getContext();
        ExecutorService networkExecutor();
        boolean isDestroyed();
        void runOnUiThread(Runnable r);
        String getLoadedTrackPath();
        MetadataHelper.TrackMeta getCurrentMeta();
        Button btnBatchLyrics();
        TextView batchLyricStatusView();
        AtomicBoolean batchLyricCancel();
        boolean isBatchRunning();
        void setBatchRunning(boolean running);
        void onBatchStart(int total);
        void onBatchStep(boolean added);
        void onBatchFinish();
        void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta);
        void showToast(String message);
    }

    private final Host host;

    public OnlineLyricsCoordinator(Host host) {
        this.host = host;
    }

    public void triggerOnlineSearch(final String customQuery) {
        final Context ctx = host.getContext();
        final String loadedTrackPath = host.getLoadedTrackPath();
        if (loadedTrackPath != null && !loadedTrackPath.isEmpty()) {
            PlaybackPrefs.setLyricAutoSearchBlocked(ctx, loadedTrackPath, false);
        }
        final MetadataHelper.TrackMeta currentMeta = host.getCurrentMeta();
        if (loadedTrackPath == null || loadedTrackPath.isEmpty() || currentMeta == null) {
            host.showToast(ZhConverter.tr("請先鎖定目標曲目"));
            return;
        }
        if (customQuery == null) {
            View bar = host.searchBarRow();
            EditText input = host.searchInput();
            if (bar != null) bar.setVisibility(View.VISIBLE);
            if (input != null) input.setText(OnlineLyricsHelper.buildSearchQuery(currentMeta.title, currentMeta.artist));
        }
        final String targetPath = loadedTrackPath;
        final MetadataHelper.TrackMeta targetMeta = currentMeta;
        TextView statusView = host.lyricStatusView();
        if (statusView != null) statusView.setText("正在接入 MAGI 檢索…");

        final ExecutorService net = host.networkExecutor();
        if (net == null || net.isShutdown()) return;
        final boolean useLrcLib = true;
        net.execute(() -> {
            final boolean overwriteExisting = (customQuery != null && !customQuery.trim().isEmpty());
            final OnlineLyricsHelper.SearchResult res = OnlineLyricsHelper.searchAndSave(
                    targetPath, targetMeta.title, targetMeta.artist, targetMeta.durationMs,
                    customQuery, useLrcLib, overwriteExisting);
            host.runOnUiThread(() -> {
                if (host.isDestroyed()) return;
                String nowPath = host.getLoadedTrackPath();
                if (!res.success && targetPath.equals(nowPath)) {
                    TextView sv = host.lyricStatusView();
                    if (sv != null) {
                        sv.setText(res.message != null && !res.message.isEmpty() ? res.message : "NO-LRC 信號遺失");
                    }
                    return;
                }
                if (res.success && targetPath.equals(nowPath)) {
                    View bar = host.searchBarRow();
                    if (bar != null) bar.setVisibility(View.GONE);
                    File localFile = LyricsParser.findLyrics(new File(targetPath));
                    List<LyricLine> parsed = localFile != null
                            ? LyricsParser.parse(localFile)
                            : LyricsParser.parseText(res.lyrics);
                    if ((parsed == null || parsed.isEmpty()) && res.lyrics != null && !res.lyrics.trim().isEmpty()) {
                        parsed = LyricsParser.parseText(res.lyrics);
                        localFile = null;
                    }
                    // V273 guard: never announce sync success if final parsed lines are empty.
                    if (parsed == null || parsed.isEmpty()) {
                        host.setLyricStatusBase(host.effectiveCoverSource(targetMeta) + " · 歌詞解析失敗（格式異常）");
                        host.showToast(ZhConverter.tr("歌詞解析失敗，請重試或換關鍵詞"));
                        return;
                    }
                    host.applyLyrics(localFile, parsed, targetMeta);
                    if (localFile == null) {
                        host.setLyricStatusBase(host.effectiveCoverSource(targetMeta) + " · MAGI 譯碼並線");
                    }
                    String srcTag = (res.source == null || res.source.trim().isEmpty()) ? "" : (" [" + res.source.trim() + "]");
                    host.showToast(ZhConverter.tr("同調確認 · 歌詞已接駁" + srcTag));
                }
            });
        });
    }

    private static final String CHECKPOINT_NAME = "batch_lrc_checkpoint.txt";

    private static final class BatchCheckpoint {
        final boolean overwrite;
        int added;
        int skipped;
        int failed;
        final Set<String> donePaths = new HashSet<>();

        BatchCheckpoint(boolean overwrite) {
            this.overwrite = overwrite;
        }
    }

    private static File checkpointFile(Context ctx) {
        return new File(ctx.getFilesDir(), CHECKPOINT_NAME);
    }

    private static BatchCheckpoint loadCheckpoint(Context ctx, boolean overwriteExisting) {
        BatchCheckpoint cp = new BatchCheckpoint(overwriteExisting);
        if (ctx == null) return cp;
        File f = checkpointFile(ctx);
        if (!f.isFile()) return cp;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), Charset.forName("UTF-8")));
            String header = reader.readLine();
            if (header == null || !header.startsWith("v1;")) return cp;
            boolean cpOverwrite = false;
            int added = 0, skipped = 0, failed = 0;
            String[] parts = header.split(";");
            for (String p : parts) {
                if (p.startsWith("overwrite=")) cpOverwrite = "1".equals(p.substring(10));
                else if (p.startsWith("added=")) added = parseIntSafe(p.substring(6));
                else if (p.startsWith("skipped=")) skipped = parseIntSafe(p.substring(8));
                else if (p.startsWith("failed=")) failed = parseIntSafe(p.substring(7));
            }
            if (cpOverwrite != overwriteExisting) {
                return cp;
            }
            cp.added = added;
            cp.skipped = skipped;
            cp.failed = failed;
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isEmpty()) cp.donePaths.add(line);
            }
        } catch (Exception ignored) {
            return new BatchCheckpoint(overwriteExisting);
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
        }
        return cp;
    }

    private static void saveCheckpoint(Context ctx, BatchCheckpoint cp) {
        if (ctx == null || cp == null) return;
        File target = checkpointFile(ctx);
        File tmp = new File(ctx.getFilesDir(), CHECKPOINT_NAME + ".tmp");
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(tmp, false), Charset.forName("UTF-8")));
            writer.write("v1;overwrite=" + (cp.overwrite ? "1" : "0")
                    + ";added=" + cp.added
                    + ";skipped=" + cp.skipped
                    + ";failed=" + cp.failed);
            writer.newLine();
            for (String path : cp.donePaths) {
                if (path != null && !path.isEmpty()) {
                    writer.write(path);
                    writer.newLine();
                }
            }
            writer.flush();
            writer.close();
            writer = null;
            if (!tmp.renameTo(target)) {
                // Fallback overwrite if renameTo fails across filesystems/older Android
                if (target.exists()) target.delete();
                tmp.renameTo(target);
            }
        } catch (Exception ignored) {
            if (tmp.exists()) tmp.delete();
        } finally {
            if (writer != null) {
                try { writer.close(); } catch (Exception ignored) {}
            }
        }
    }

    private static void clearCheckpoint(Context ctx) {
        if (ctx == null) return;
        File f = checkpointFile(ctx);
        if (f.exists()) f.delete();
        File tmp = new File(ctx.getFilesDir(), CHECKPOINT_NAME + ".tmp");
        if (tmp.exists()) tmp.delete();
    }

    private static int parseIntSafe(String s) {
        try { return Math.max(0, Integer.parseInt(s.trim())); }
        catch (Exception ignored) { return 0; }
    }

    public static void startBatchDownload(final BatchHost host,
                                          final ArrayList<String> queuePaths,
                                          final boolean overwriteExisting) {
        if (host.isBatchRunning() || queuePaths == null || queuePaths.isEmpty()) return;
        host.setBatchRunning(true);
        final AtomicBoolean cancelFlag = host.batchLyricCancel();
        cancelFlag.set(false);
        host.onBatchStart(queuePaths.size());
        final boolean enableLrclib = true;
        final Context ctx = host.getContext();
        final BatchCheckpoint checkpoint = loadCheckpoint(ctx, overwriteExisting);
        final boolean resuming = !checkpoint.donePaths.isEmpty();

        final Button btnBatch = host.btnBatchLyrics();
        if (btnBatch != null) btnBatch.setText("中止檢索");
        final TextView statusView = host.batchLyricStatusView();
        if (statusView != null) {
            statusView.setText((resuming ? "續傳啟動 · " : "檢索啟動 · ")
                    + checkpoint.donePaths.size() + "/" + queuePaths.size());
        }

        final ExecutorService net = host.networkExecutor();
        if (net == null || net.isShutdown()) {
            host.setBatchRunning(false);
            return;
        }
        net.execute(() -> {
            int added = checkpoint.added;
            int skipped = checkpoint.skipped;
            int failed = checkpoint.failed;
            int total = queuePaths.size();
            boolean aborted = false;

            for (int i = 0; i < total; i++) {
                if (cancelFlag.get() || Thread.currentThread().isInterrupted()) {
                    aborted = true;
                    break;
                }
                final int curNum = i + 1;
                String audioPath = queuePaths.get(i);
                if (checkpoint.donePaths.contains(audioPath)) {
                    continue;
                }
                File audioFile = new File(audioPath);
                if (!audioFile.isFile() || PlaybackPrefs.isLyricAutoSearchBlocked(ctx, audioPath)) {
                    skipped++;
                    checkpoint.skipped = skipped;
                    checkpoint.donePaths.add(audioPath);
                    saveCheckpoint(ctx, checkpoint);
                    final int fAdded = added, fSkipped = skipped, fFailed = failed;
                    host.runOnUiThread(() -> {
                        if (host.isDestroyed()) return;
                        TextView sv = host.batchLyricStatusView();
                        if (sv != null) {
                            sv.setText("檢索中 " + curNum + "/" + total
                                    + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed);
                        }
                    });
                    continue;
                }
                if (!overwriteExisting && LyricsParser.findLyrics(audioFile) != null) {
                    skipped++;
                    checkpoint.skipped = skipped;
                    checkpoint.donePaths.add(audioPath);
                    saveCheckpoint(ctx, checkpoint);
                    final int fAdded = added, fSkipped = skipped, fFailed = failed;
                    host.runOnUiThread(() -> {
                        if (host.isDestroyed()) return;
                        TextView sv = host.batchLyricStatusView();
                        if (sv != null) {
                            sv.setText("檢索中 " + curNum + "/" + total
                                    + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed);
                        }
                    });
                    continue;
                }

                MetadataHelper.LyricsLookupMeta meta = MetadataHelper.loadLyricsLookupMeta(ctx, audioPath);
                OnlineLyricsHelper.SearchResult res = OnlineLyricsHelper.searchAndSave(
                        audioPath, meta.title, meta.artist, meta.durationMs, null, enableLrclib, overwriteExisting);
                if (res != null && res.success) {
                    added++;
                    checkpoint.added = added;
                    checkpoint.donePaths.add(audioPath);
                    saveCheckpoint(ctx, checkpoint);
                    host.onBatchStep(true);
                    if (audioPath.equals(host.getLoadedTrackPath())) {
                        final File newLrc = LyricsParser.findLyrics(audioFile);
                        final List<LyricLine> parsed = newLrc != null
                                ? LyricsParser.parse(newLrc)
                                : LyricsParser.parseText(res.lyrics);
                        host.runOnUiThread(() -> {
                            if (host.isDestroyed()) return;
                            if (audioPath.equals(host.getLoadedTrackPath()) && parsed != null && !parsed.isEmpty()) {
                                MetadataHelper.TrackMeta current = host.getCurrentMeta();
                                if (current != null) host.applyLyrics(newLrc, parsed, current);
                            }
                        });
                    }
                } else {
                    failed++;
                    checkpoint.failed = failed;
                    // Only persist checkpoint counters; keep failed track eligible for retry on resume.
                    saveCheckpoint(ctx, checkpoint);
                    host.onBatchStep(false);
                }

                final int fAdded = added, fSkipped = skipped, fFailed = failed;
                host.runOnUiThread(() -> {
                    if (host.isDestroyed()) return;
                    TextView sv = host.batchLyricStatusView();
                    if (sv != null) {
                        sv.setText("檢索中 " + curNum + "/" + total
                                + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed);
                    }
                });

                try {
                    Thread.sleep(300L);
                } catch (InterruptedException ignored) {
                    aborted = true;
                    break;
                }
            }

            if (!aborted) {
                clearCheckpoint(ctx);
            } else {
                saveCheckpoint(ctx, checkpoint);
            }
            final int fAdded = added, fSkipped = skipped, fFailed = failed;
            final boolean fAborted = aborted;
            host.runOnUiThread(() -> {
                if (host.isDestroyed()) return;
                host.setBatchRunning(false);
                host.onBatchFinish();
                Button b = host.btnBatchLyrics();
                if (b != null) b.setText(fAborted ? "續傳補全" : "全域補全");
                String summary = (fAborted ? "已暫停（進度已保存，下次可續傳）" : "補全完了")
                        + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed;
                TextView sv = host.batchLyricStatusView();
                if (sv != null) sv.setText(summary);
                host.showToast(summary);
            });
        });
    }
}
