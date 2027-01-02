package com.lclsound.player;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Registers MainActivity's cross-process broadcast receivers (same-package, zero Host boilerplate).
 */
final class MainActivityReceivers {
    private MainActivityReceivers() {}

    static void registerStateReceiver(final MainActivity a) {
        a.stateReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                boolean playing = intent.getBooleanExtra("playing", false);
                String path = intent.getStringExtra("path");
                final String nextPath = intent.getStringExtra("nextPath");
                if (nextPath != null && !nextPath.isEmpty() && !nextPath.equals(a.lastPrefetchedNextPath)) {
                    a.lastPrefetchedNextPath = nextPath;
                    final Handler h = (a.hudBg != null) ? a.hudBg.getHandler() : null;
                    Runnable prefetchTask = () -> {
                        if (!nextPath.equals(a.lastPrefetchedNextPath)) return;
                        if (a.hudBg != null && PlaybackPrefs.isAmbientBlurEnabled(a)) {
                            a.hudBg.prefetchAmbientBlurForPath(nextPath);
                        }
                        if (!a.ioExecutor.isShutdown()) a.ioExecutor.execute(() -> {
                            try {
                                MetadataHelper.getOrLoadCached(a, nextPath);
                                File lf = LyricsParser.findLyrics(new File(nextPath));
                                long lm = (lf != null && lf.isFile()) ? lf.lastModified() : -1L;
                                List<LyricLine> pl = (lf != null) ? LyricsParser.parse(lf) : new ArrayList<>();
                                synchronized (a.lyricPrefetchCache) {
                                    a.lyricPrefetchCache.put(nextPath, new MainActivity.PrefetchedLyrics(lf, lm, pl));
                                }
                            } catch (Throwable ignored) {}
                        });
                    };
                    if (a.hudBg != null) a.hudBg.postDelayed(prefetchTask, 1800L);
                    else if (h != null) h.postDelayed(prefetchTask, 1800L);
                }
                int mode = intent.getIntExtra("playMode", PlayerService.MODE_LOOP_ALL);
                int qSize = intent.getIntExtra("queueSize", a.svcQueueSize);
                int qIdx = intent.getIntExtra("queueIndex", a.svcQueueIndex);
                String srcExtra = intent.getStringExtra("activeQueueSource");
                String nextSrc = srcExtra == null ? "" : srcExtra;
                boolean inlineSourceChanged = false;
                boolean inlineNeedsRebuild = false;
                if (!nextSrc.equals(a.svcActiveQueueSource)) {
                    a.svcActiveQueueSource = nextSrc;
                    a.refreshDrawerSourceBanner();
                    inlineSourceChanged = true;
                    inlineNeedsRebuild = true;
                }
                int pos = intent.getIntExtra("position", a.svcPositionMs);
                int dur = intent.getIntExtra("duration", a.svcDurationMs);
                ArrayList<String> qList = intent.getStringArrayListExtra("queue");
                ArrayList<String> favList = intent.getStringArrayListExtra("favorites");
                ArrayList<String> recentList = intent.getStringArrayListExtra("recentPaths");
                ArrayList<String> mostList = intent.getStringArrayListExtra("mostPlayedPaths");
                if (recentList != null) {
                    a.svcRecentPaths = recentList;
                    if ("recent".equals(a.svcActiveQueueSource)) inlineNeedsRebuild = true;
                }
                if (mostList != null) {
                    a.svcMostPlayedPaths = mostList;
                    if ("most".equals(a.svcActiveQueueSource)) inlineNeedsRebuild = true;
                }
                if ((recentList != null || mostList != null) && a.favViewMode != 0
                        && a.activeDrawerTab == 1 && a.playlistOverlay != null
                        && a.playlistOverlay.getVisibility() == View.VISIBLE) {
                    a.refreshFavoritesData();
                }
                a.svcSleepMode = intent.getIntExtra("sleepMode", a.svcSleepMode);
                a.svcSleepRemainingMs = intent.getLongExtra("sleepRemainingMs", 0L);
                a.svcSleepFadeActive = intent.getBooleanExtra("sleepFadeActive", false);
                a.svcRepeatCount = intent.getIntExtra("repeatCount", 1);
                int newStartSeq = intent.getIntExtra("trackStartSeq", a.svcTrackStartSeq);
                boolean startedAgain = newStartSeq > a.svcTrackStartSeq;
                a.svcTrackStartSeq = newStartSeq;
                a.svcQueueSwitchSeq = intent.getIntExtra("queueSwitchSeq", a.svcQueueSwitchSeq);
                a.updateSleepTimerUI();

                a.svcPlaying = playing;
                a.svcPath = path == null ? "" : path;
                a.svcPlayMode = mode;
                a.svcQueueSize = qSize;
                a.svcQueueIndex = qIdx;
                a.svcPositionMs = Math.max(0, pos);
                a.svcDurationMs = Math.max(0, dur);
                a.svcStateElapsedMs = SystemClock.elapsedRealtime();
                if (qList != null) {
                    a.svcQueue = qList;
                    if (a.svcActiveQueueSource == null || a.svcActiveQueueSource.isEmpty() || "main".equals(a.svcActiveQueueSource)) {
                        inlineNeedsRebuild = true;
                    }
                }
                if (favList != null) {
                    a.svcFavorites = favList;
                    if ("favorites".equals(a.svcActiveQueueSource)) inlineNeedsRebuild = true;
                    a.refreshFavoriteIndicators();
                    if (a.activeDrawerTab == 1 && a.playlistOverlay != null && a.playlistOverlay.getVisibility() == View.VISIBLE) {
                        a.refreshFavoritesData();
                    }
                }

                a.updateModeButton(mode);
                a.updatePlayStateUI(playing);
                a.updatePlaylistButtonCount(qSize);
                if (path != null && !path.equals(a.loadedTrackPath)) {
                    a.onTrackChanged(path, playing);
                    if (inlineNeedsRebuild) {
                        a.refreshInlinePlaylistNow(inlineSourceChanged);
                    }
                } else {
                    if (path != null && path.equals(a.loadedTrackPath)) {
                        a.inlinePendingPath = "";
                    }
                    if (startedAgain && path != null && path.equals(a.loadedTrackPath) && a.currentMeta != null) {
                        a.refreshCurrentTrackDisplayCover();
                    }
                    a.adapter.notifyDataSetChanged();
                    if (inlineNeedsRebuild) {
                        a.refreshInlinePlaylistNow(inlineSourceChanged);
                    } else if (a.inlinePlaylistAdapter != null) {
                        a.inlinePlaylistAdapter.notifyDataSetChanged();
                    }
                    if (a.playlistOverlay.getVisibility() == View.VISIBLE) {
                        if (qList != null) a.rebuildPlaylistRowsFromProxy();
                        else a.playlistAdapter.notifyDataSetChanged();
                    }
                }
            }
        };
        register(a, a.stateReceiver, PlayerService.ACTION_STATE);
    }

    static void registerSecondaryReceivers(final MainActivity a) {
        a.sleepStateReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (a.activityDestroyed || intent == null) return;
                a.svcSleepMode = intent.getIntExtra("sleepMode", a.svcSleepMode);
                a.svcSleepRemainingMs = intent.getLongExtra("sleepRemainingMs", 0L);
                a.svcSleepFadeActive = intent.getBooleanExtra("sleepFadeActive", false);
                a.updateSleepTimerUI();
            }
        };
        register(a, a.sleepStateReceiver, PlayerService.ACTION_SLEEP_STATE);

        a.queueResultReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (a.activityDestroyed || intent == null) return;
                long reqId = intent.getLongExtra("reqId", 0L);
                if (reqId <= 0L || reqId != a.pendingQueueReqId) return;
                a.pendingQueueReqId = 0L;
                String op = intent.getStringExtra("op");
                boolean ok = intent.getBooleanExtra("ok", false);
                int added = intent.getIntExtra("addedCount", 0);
                int qSize = intent.getIntExtra("queueSize", 0);
                String scope = a.pendingQueueScope;
                if ("append".equals(op)) {
                    if (ok) {
                        a.updateScanHud("編隊追加完成",
                                "已實際追加 " + added + " 首（隊列共 " + qSize + " 首）",
                                added, MainActivity.SCAN_TONE_OK, false, false);
                        Toast.makeText(a,
                                ZhConverter.tr("編隊完成 · 實際追加 " + added + " 曲至待命隊列"), Toast.LENGTH_SHORT).show();
                        if (added > 0 && a.playlistOverlay.getVisibility() == View.VISIBLE) a.switchDrawerTab(0);
                    } else {
                        a.updateScanHud("序列寫入失敗",
                                "隊列追加未確認 // " + scope,
                                0, MainActivity.SCAN_TONE_ERROR, false, false);
                        Toast.makeText(a, ZhConverter.tr("隊列追加失敗，請重試"), Toast.LENGTH_SHORT).show();
                    }
                } else if ("play".equals(op)) {
                    if (ok && qSize > 0) {
                        a.updateScanHud("序列載入完成",
                                "已確認 " + qSize + " 首 · 播放序列就緒",
                                qSize, MainActivity.SCAN_TONE_OK, false, false);
                        Toast.makeText(a,
                                ZhConverter.tr("同步確認 · " + scope + " 已接駁（" + qSize + " 曲）"),
                                Toast.LENGTH_SHORT).show();
                        if (a.playlistOverlay.getVisibility() == View.VISIBLE) a.switchDrawerTab(0);
                    } else {
                        a.updateScanHud("序列寫入失敗",
                                "服務未建立有效隊列 // " + scope,
                                0, MainActivity.SCAN_TONE_ERROR, false, false);
                        Toast.makeText(a, ZhConverter.tr("序列寫入失敗，請重試"), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        };
        register(a, a.queueResultReceiver, PlayerService.ACTION_QUEUE_RESULT);

        a.storageReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String event = intent.getStringExtra("event");
                if (Intent.ACTION_MEDIA_MOUNTED.equals(event)) {
                    Toast.makeText(a, ZhConverter.tr("外部儲存已接駁 · 刷新扇區"), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(a, ZhConverter.tr("外部儲存已斷開"), Toast.LENGTH_SHORT).show();
                }
                if (a.currentDir != null && !a.currentDir.isDirectory()) {
                    a.currentDir = null;
                }
                a.refreshBrowser();
                if (a.playlistOverlay.getVisibility() == View.VISIBLE) {
                    a.refreshPlaylistData();
                }
            }
        };
        register(a, a.storageReceiver, MediaMountReceiver.ACTION_STORAGE_CHANGED);

        a.trackErrorReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (a.inlinePendingPath != null && !a.inlinePendingPath.isEmpty()) {
                    a.inlinePendingPath = "";
                    if (a.inlinePlaylistAdapter != null) a.inlinePlaylistAdapter.notifyDataSetChanged();
                }
                String bad = intent.getStringExtra("name");
                Toast.makeText(a,
                        ZhConverter.tr("⚠ 檔案損毀 · 已跳過：" + (bad == null ? "未登錄曲目" : bad)),
                        Toast.LENGTH_SHORT).show();
            }
        };
        register(a, a.trackErrorReceiver, PlayerService.ACTION_TRACK_ERROR);
    }

    private static void register(MainActivity a, BroadcastReceiver receiver, String action) {
        if (Build.VERSION.SDK_INT >= 33) {
            a.registerReceiver(receiver, new IntentFilter(action), Context.RECEIVER_NOT_EXPORTED);
        } else {
            a.registerReceiver(receiver, new IntentFilter(action));
        }
    }
}
