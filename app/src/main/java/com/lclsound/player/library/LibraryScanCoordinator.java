package com.lclsound.player.library;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.widget.TextView;

import com.lclsound.player.BrowserItem;
import com.lclsound.player.LibraryScanner;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.PlayerService;
import com.lclsound.player.ScanCacheStore;
import com.lclsound.player.ZhConverter;
import com.lclsound.player.bridge.PlayerCommandBridge;
import com.lclsound.player.ui.PlayerFormatters;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Coordinates unified audio scanning (mode 0: browse & append new, mode 1: append folder,
 * mode 2: confirm & replace queue), scan HUD feedback, count/pulse animations, and
 * cooperative scan Future cancellation.
 */
public final class LibraryScanCoordinator {
    public static final int SCAN_TONE_IDLE = 0;
    public static final int SCAN_TONE_ACTIVE = 1;
    public static final int SCAN_TONE_OK = 2;
    public static final int SCAN_TONE_WARN = 3;
    public static final int SCAN_TONE_ERROR = 4;

    public interface Host {
        Context getContext();
        PlayerCommandBridge bridge();
        ExecutorService scanExecutor();
        ScanCacheStore scanCacheStore();
        AtomicInteger scanGeneration();
        AtomicLong queueReqSeq();
        boolean isDestroyedOrFinishing();
        void runOnUiThread(Runnable r);
        void postDelayed(Runnable r, long delayMs);
        void showToast(String message);
        List<String> getQueueSnapshot();
        HashSet<String> loadExcludedQueuePaths();
        void putCachedTrackMeta(Map<String, ScanCacheStore.CacheEntry> entries);
        void putDurationCache(String path, int durationMs);
        void replaceBrowserItems(List<BrowserItem> items, String breadcrumbText);
        void setPendingQueueAck(long reqId, String op, String scopeName);
        void clearPendingQueueAck();
        long getPendingQueueReqId();
        int getDisplayedScanCount();
        void setDisplayedScanCount(int value);
        View scanAccentBar();
        View scanPulseDot();
        TextView scanTitleView();
        TextView scanCountView();
        TextView storageStatusView();
        void cancelActiveScanFuture();
        void setActiveScanFuture(Future<?> future);
    }

    private final Host host;
    private android.animation.ValueAnimator scanCountAnimator;
    private android.animation.ObjectAnimator scanPulseAnimator;

    public LibraryScanCoordinator(Host host) {
        this.host = host;
    }

    public boolean isScanContextDead(int myGen) {
        if (host.isDestroyedOrFinishing()) return true;
        return myGen != host.scanGeneration().get();
    }

    public void animateScanCount(int target, boolean immediate) {
        TextView scanCountView = host.scanCountView();
        if (scanCountView == null) return;
        final int safeTarget = Math.max(0, target);
        if (scanCountAnimator != null) {
            scanCountAnimator.cancel();
            scanCountAnimator = null;
        }
        int displayed = host.getDisplayedScanCount();
        if (immediate || safeTarget == displayed) {
            host.setDisplayedScanCount(safeTarget);
            scanCountView.setText(PlayerFormatters.formatScanCount(safeTarget));
            return;
        }
        final int startVal = displayed;
        scanCountAnimator = android.animation.ValueAnimator.ofInt(startVal, safeTarget);
        scanCountAnimator.setDuration(180L);
        scanCountAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        scanCountAnimator.addUpdateListener(anim -> {
            TextView cv = host.scanCountView();
            if (host.isDestroyedOrFinishing() || cv == null) return;
            int v = (Integer) anim.getAnimatedValue();
            host.setDisplayedScanCount(v);
            cv.setText(PlayerFormatters.formatScanCount(v));
        });
        scanCountAnimator.start();
    }

    public void setScanPulseRunning(boolean running) {
        if (scanPulseAnimator != null) {
            scanPulseAnimator.cancel();
            scanPulseAnimator = null;
        }
        View scanPulseDot = host.scanPulseDot();
        if (scanPulseDot == null) return;
        if (!running) {
            scanPulseDot.setAlpha(1f);
            return;
        }
        scanPulseAnimator = android.animation.ObjectAnimator.ofFloat(scanPulseDot, "alpha", 1f, 0.25f);
        scanPulseAnimator.setDuration(600L);
        scanPulseAnimator.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        scanPulseAnimator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        scanPulseAnimator.start();
    }

    public void cancelAnimators() {
        if (scanCountAnimator != null) {
            scanCountAnimator.cancel();
            scanCountAnimator = null;
        }
        if (scanPulseAnimator != null) {
            scanPulseAnimator.cancel();
            scanPulseAnimator = null;
        }
    }

    public void updateScanHud(String title, String sectorLine, int count, int tone,
                              boolean animateCount, boolean pulsing) {
        int accentColor;
        int titleColor;
        int countColor;
        if (tone == SCAN_TONE_ACTIVE) {
            accentColor = android.graphics.Color.rgb(228, 52, 48);
            titleColor = android.graphics.Color.rgb(255, 118, 108);
            countColor = android.graphics.Color.rgb(255, 196, 128);
        } else if (tone == SCAN_TONE_OK) {
            accentColor = android.graphics.Color.rgb(64, 224, 136);
            titleColor = android.graphics.Color.rgb(122, 236, 172);
            countColor = android.graphics.Color.rgb(232, 255, 240);
        } else if (tone == SCAN_TONE_WARN) {
            accentColor = android.graphics.Color.rgb(244, 176, 62);
            titleColor = android.graphics.Color.rgb(255, 206, 120);
            countColor = android.graphics.Color.rgb(248, 214, 148);
        } else if (tone == SCAN_TONE_ERROR) {
            accentColor = android.graphics.Color.rgb(236, 64, 64);
            titleColor = android.graphics.Color.rgb(255, 112, 112);
            countColor = android.graphics.Color.rgb(255, 160, 160);
        } else {
            accentColor = android.graphics.Color.rgb(92, 82, 122);
            titleColor = android.graphics.Color.rgb(214, 206, 238);
            countColor = android.graphics.Color.rgb(176, 168, 204);
        }
        View scanAccentBar = host.scanAccentBar();
        if (scanAccentBar != null) scanAccentBar.setBackgroundColor(accentColor);
        View scanPulseDot = host.scanPulseDot();
        if (scanPulseDot != null && scanPulseDot.getBackground() instanceof android.graphics.drawable.GradientDrawable) {
            ((android.graphics.drawable.GradientDrawable) scanPulseDot.getBackground()).setColor(accentColor);
        }
        TextView scanTitleView = host.scanTitleView();
        if (scanTitleView != null) {
            scanTitleView.setText(title);
            scanTitleView.setTextColor(titleColor);
        }
        TextView scanCountView = host.scanCountView();
        if (scanCountView != null) {
            scanCountView.setTextColor(countColor);
        }
        TextView storageStatusView = host.storageStatusView();
        if (storageStatusView != null) {
            storageStatusView.setText(sectorLine);
        }
        animateScanCount(count, !animateCount);
        setScanPulseRunning(pulsing);
    }

    public void scheduleQueueAckTimeout(final long reqId, final String scopeName) {
        host.postDelayed(() -> {
            if (host.isDestroyedOrFinishing() || host.getPendingQueueReqId() != reqId) return;
            host.clearPendingQueueAck();
            updateScanHud("服務回應逾時",
                    "未收到隊列確認 // " + scopeName,
                    host.getDisplayedScanCount(), SCAN_TONE_WARN, false, false);
        }, 4500L);
    }

    public void executeUnifiedScan(final int mode, final File targetDir, final String scopeName) {
        final int myGen = host.scanGeneration().incrementAndGet();
        host.clearPendingQueueAck();
        host.cancelActiveScanFuture();

        final Context ctx = host.getContext();
        final long minDurationMs = PlaybackPrefs.getMinDurationMs(ctx);

        if (targetDir != null && (!targetDir.exists() || !targetDir.isDirectory() || !targetDir.canRead())) {
            updateScanHud("存取權限不足", "扇區無法讀取 // " + scopeName, 0, SCAN_TONE_ERROR, false, false);
            host.showToast(ZhConverter.tr("無法讀取扇區：" + scopeName));
            return;
        }

        updateScanHud("檔案庫檢索啟動", "目標扇區 // " + scopeName, 0, SCAN_TONE_ACTIVE, false, true);
        if (mode == 0) {
            host.showToast(ZhConverter.tr("MAGI 檢索引擎啟動 · 掃描音訊檔案…"));
        } else if (mode == 1) {
            host.showToast(ZhConverter.tr("接入編隊隊列：" + scopeName + "…"));
        } else {
            host.showToast(ZhConverter.tr("目標扇區鎖定：" + scopeName + " · 正在解析曲目…"));
        }

        final LibraryScanner.ScanCancelCheck cancelCheck = () -> isScanContextDead(myGen);
        final ScanCacheStore store = host.scanCacheStore();
        try {
            Future<?> fut = host.scanExecutor().submit(() -> {
                if (isScanContextDead(myGen)) return;
                final List<BrowserItem> scanned;
                final ScanCacheStore.ScanStats stats = new ScanCacheStore.ScanStats();
                try {
                    scanned = LibraryScanner.scanSongs(
                            targetDir,
                            minDurationMs,
                            (foundCount, dirName) -> host.runOnUiThread(() -> {
                                if (isScanContextDead(myGen)) return;
                                String labelDir = (dirName == null || dirName.isEmpty()) ? scopeName : dirName;
                                updateScanHud("音訊信號採集中",
                                        "當前扇區 // " + labelDir,
                                        foundCount, SCAN_TONE_ACTIVE, true, true);
                            }),
                            cancelCheck,
                            store,
                            stats);
                    if (store != null && stats.complete) {
                        Map<String, ScanCacheStore.CacheEntry> latest = store.loadAll();
                        if (!latest.isEmpty()) host.putCachedTrackMeta(latest);
                    }
                } catch (final Throwable t) {
                    host.runOnUiThread(() -> {
                        if (isScanContextDead(myGen)) return;
                        updateScanHud("掃描異常中斷",
                                "採集中止 // " + scopeName,
                                host.getDisplayedScanCount(), SCAN_TONE_ERROR, false, false);
                        host.showToast(ZhConverter.tr("掃描異常中斷，請重試"));
                    });
                    return;
                }

                if (isScanContextDead(myGen)) return;
                host.runOnUiThread(() -> {
                    if (isScanContextDead(myGen)) return;
                    final int total = scanned.size();
                    if (total == 0) {
                        updateScanHud("未偵測到有效信號",
                                "扇區靜默 // " + scopeName + " 無符合條件曲目",
                                0, SCAN_TONE_WARN, false, false);
                        host.showToast(ZhConverter.tr(scopeName + " 扇區無有效信號"));
                        if (mode == 0) {
                            host.replaceBrowserItems(java.util.Collections.emptyList(),
                                    "檢索檔案: " + scopeName + " // 0 曲");
                        }
                        return;
                    }

                    if (mode == 0) {
                        host.replaceBrowserItems(scanned, "檢索檔案: " + scopeName + " // " + total + " 曲");
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null && b.track.durationMs > 0) {
                                host.putDurationCache(b.track.path, b.track.durationMs);
                            }
                        }
                        String cacheNote;
                        if (stats.cacheHits > 0) {
                            cacheNote = " · 快取命中 " + stats.hitRatePercent() + "%";
                        } else if (stats.metadataReads > 0) {
                            cacheNote = " · 已建立索引 (" + stats.metadataReads + ")";
                        } else {
                            cacheNote = "";
                        }
                        HashSet<String> existingInQueue = new HashSet<>(host.getQueueSnapshot());
                        HashSet<String> excluded = host.loadExcludedQueuePaths();
                        ArrayList<String> extra = new ArrayList<>();
                        int skippedDup = 0;
                        int skippedExcluded = 0;
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null) {
                                String p = b.track.path;
                                if (existingInQueue.contains(p)) {
                                    skippedDup++;
                                    continue;
                                }
                                if (excluded.contains(p)) {
                                    skippedExcluded++;
                                    continue;
                                }
                                existingInQueue.add(p);
                                extra.add(p);
                            }
                        }
                        if (extra.isEmpty()) {
                            String skipDetail = "已捕獲 " + total + " 首 · 均已在序列 (" + skippedDup + ")"
                                    + (skippedExcluded > 0 ? " · 已排除 " + skippedExcluded : "") + cacheNote;
                            updateScanHud("信號採集完成", skipDetail, total, SCAN_TONE_OK, false, false);
                            host.showToast(ZhConverter.tr("檢索完了 · " + total + " 曲均已在序列或已排除"));
                        } else {
                            long reqId = host.queueReqSeq().incrementAndGet();
                            host.setPendingQueueAck(reqId, "append", scopeName);
                            String sendNote = "已掃描 " + total + " 首 · 新增 " + extra.size() + " 首"
                                    + (skippedDup > 0 ? "（剔除已有 " + skippedDup + "）" : "")
                                    + (skippedExcluded > 0 ? " · 排除 " + skippedExcluded : "") + cacheNote;
                            updateScanHud("信號採集完成", sendNote, extra.size(), SCAN_TONE_WARN, false, false);
                            Intent ap = new Intent(ctx, PlayerService.class);
                            ap.setAction(PlayerService.ACTION_APPEND_QUEUE);
                            ap.putStringArrayListExtra("paths", extra);
                            ap.putExtra("reqId", reqId);
                            if (!host.bridge().sendPlayerCmd(ap)) {
                                host.clearPendingQueueAck();
                                updateScanHud("服務接入失敗",
                                        "無法啟動播放服務 // " + scopeName,
                                        extra.size(), SCAN_TONE_ERROR, false, false);
                                host.showToast(ZhConverter.tr("服務接入失敗，請重試"));
                            } else {
                                scheduleQueueAckTimeout(reqId, scopeName);
                                host.showToast(ZhConverter.tr("檢索完了 · 正在加入 " + extra.size() + " 首新曲"
                                        + (skippedDup > 0 ? "（已剔除重複 " + skippedDup + " 首）" : "")));
                            }
                        }
                    } else if (mode == 1) {
                        HashSet<String> excluded = host.loadExcludedQueuePaths();
                        ArrayList<String> extra = new ArrayList<>();
                        int skippedExcluded = 0;
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null) {
                                if (b.track.durationMs > 0) host.putDurationCache(b.track.path, b.track.durationMs);
                                if (excluded.contains(b.track.path)) {
                                    skippedExcluded++;
                                    continue;
                                }
                                extra.add(b.track.path);
                            }
                        }
                        if (extra.isEmpty() && skippedExcluded > 0) {
                            host.showToast(ZhConverter.tr("已過濾 " + skippedExcluded + " 首先前移除的曲目 · 無新曲可加入"));
                            return;
                        }
                        long reqId = host.queueReqSeq().incrementAndGet();
                        host.setPendingQueueAck(reqId, "append", scopeName);
                        updateScanHud("信號採集完成",
                                "已掃描 " + extra.size() + " 首 · 指令已送出，等待服務回報…",
                                extra.size(), SCAN_TONE_WARN, false, false);
                        Intent ap = new Intent(ctx, PlayerService.class);
                        ap.setAction(PlayerService.ACTION_APPEND_QUEUE);
                        ap.putStringArrayListExtra("paths", extra);
                        ap.putExtra("reqId", reqId);
                        if (!host.bridge().sendPlayerCmd(ap)) {
                            host.clearPendingQueueAck();
                            updateScanHud("服務接入失敗",
                                    "無法啟動播放服務 // " + scopeName,
                                    extra.size(), SCAN_TONE_ERROR, false, false);
                            host.showToast(ZhConverter.tr("服務接入失敗，請重試"));
                        } else {
                            scheduleQueueAckTimeout(reqId, scopeName);
                        }
                    } else {
                        HashSet<String> excluded = host.loadExcludedQueuePaths();
                        ArrayList<String> queue = new ArrayList<>();
                        int skippedExcluded = 0;
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null) {
                                if (b.track.durationMs > 0) host.putDurationCache(b.track.path, b.track.durationMs);
                                if (excluded.contains(b.track.path)) {
                                    skippedExcluded++;
                                    continue;
                                }
                                queue.add(b.track.path);
                            }
                        }
                        if (queue.isEmpty() && skippedExcluded > 0) {
                            host.showToast(ZhConverter.tr("已過濾 " + skippedExcluded + " 首先前移除的曲目 · 序列為空"));
                            return;
                        }
                        long reqId = host.queueReqSeq().incrementAndGet();
                        host.setPendingQueueAck(reqId, "play", scopeName);
                        updateScanHud("信號採集完成",
                                "已確認 " + queue.size() + " 首 · 指令已送出，等待服務回報…",
                                queue.size(), SCAN_TONE_WARN, false, false);
                        Intent pl = new Intent(ctx, PlayerService.class);
                        pl.setAction(PlayerService.ACTION_PLAY);
                        pl.putStringArrayListExtra("paths", queue);
                        pl.putExtra("index", 0);
                        pl.putExtra("reqId", reqId);
                        if (!host.bridge().sendPlayerCmd(pl)) {
                            host.clearPendingQueueAck();
                            updateScanHud("服務接入失敗",
                                    "無法啟動播放服務 // " + scopeName,
                                    queue.size(), SCAN_TONE_ERROR, false, false);
                            host.showToast(ZhConverter.tr("服務接入失敗，請重試"));
                        } else {
                            scheduleQueueAckTimeout(reqId, scopeName);
                        }
                    }
                });
            });
            host.setActiveScanFuture(fut);
        } catch (RejectedExecutionException ignored) {
            updateScanHud("掃描異常中斷", "任務排程已關閉 // " + scopeName,
                    host.getDisplayedScanCount(), SCAN_TONE_ERROR, false, false);
        }
    }

    /** Safe API-17+ guard helper for Host implementations. */
    public static boolean isActivityDestroyedCompat(boolean activityDestroyed, boolean isFinishing, boolean sdkDestroyed) {
        if (activityDestroyed || isFinishing) return true;
        return Build.VERSION.SDK_INT >= 17 && sdkDestroyed;
    }
}
