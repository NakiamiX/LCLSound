package com.lclsound.player;

import com.lclsound.player.ui.LyricsSyncHelper;
import com.lclsound.player.ui.PlayerFormatters;
import com.lclsound.player.ui.SettingsDrawerViewBuilder;
import com.lclsound.player.ui.SettingsDrawerController;
import com.lclsound.player.ui.PlaylistDrawerViewBuilder;
import com.lclsound.player.ui.FolderDrawerViewBuilder;
import com.lclsound.player.ui.DiscTapZoneHelper;
import com.lclsound.player.ui.MidInfoPanelBuilder;
import com.lclsound.player.ui.LyricsPanelBuilder;
import com.lclsound.player.ui.BottomDockBarBuilder;
import com.lclsound.player.ui.CombatStateApplier;
import com.lclsound.player.ui.MainUiRefs;
import com.lclsound.player.ui.TrackChangeCoordinator;
import com.lclsound.player.lyrics.ProgressLyricSyncer;
import com.lclsound.player.ui.PlaylistDrawerController;
import com.lclsound.player.ui.LyricsDialogBuilder;
import com.lclsound.player.ui.VisualPreset;
import com.lclsound.player.bridge.PlayerCommandBridge;
import com.lclsound.player.intent.ExternalAudioIntentHandler;
import com.lclsound.player.cover.CoverDisplayController;
import com.lclsound.player.library.LibraryScanCoordinator;
import com.lclsound.player.playlist.PlaylistCoordinator;
import com.lclsound.player.playlist.FavoritesCoordinator;
import com.lclsound.player.ui.TrackRowFactory;
import com.lclsound.player.lyrics.LyricsSession;
import com.lclsound.player.lyrics.OnlineLyricsCoordinator;
import com.lclsound.player.settings.SettingsDrawerHost;
import com.lclsound.player.update.UpdateUiCoordinator;
import com.lclsound.player.layout.OrientationLayoutController;
import com.lclsound.player.cover.TrackEditDialogHelper;
import com.lclsound.player.update.UpdateEmergencyOverlay;
import com.lclsound.player.ui.EvaEmergencyConfirmDialog;
import com.lclsound.player.ui.SleepTimerUiHelper;
import com.lclsound.player.lyrics.LyricRowStyler;
import com.lclsound.player.layout.DockLayoutHelper;
import com.lclsound.player.cover.ManualCoverStorage;
import com.lclsound.player.layout.PortraitLyricsExpandHelper;
import com.lclsound.player.ui.ThemeApplier;
import com.lclsound.player.layout.ProportionalHudLayer;
import android.Manifest;
import android.animation.ObjectAnimator;
import android.app.Activity;
import java.io.FileReader;
import java.io.BufferedReader;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Centralized same-package Host factories and UI ref sync for MainActivity.
 * Keeps MainActivity focused on lifecycle and high-level wiring without adding extra interfaces.
 */
final class MainActivityHosts {
    private MainActivityHosts() {}

    static ExternalAudioIntentHandler.Host externalAudioHost(final MainActivity a) {
        return new ExternalAudioIntentHandler.Host() {
                @Override public Context getContext() { return a.getApplicationContext(); }
                @Override public PlayerCommandBridge bridge() { return a.bridge(); }
                @Override public java.util.concurrent.ExecutorService ioExecutor() { return a.ioExecutor; }
                @Override public boolean isDestroyed() { return a.activityDestroyed; }
                @Override public void runOnUiThread(Runnable r) { a.runOnUiThread(r); }
                @Override public void showToast(String message) {
                    Toast.makeText(a, message, Toast.LENGTH_SHORT).show();
                }
            };
    }

    static DockLayoutHelper.Host dockLayoutHost(final MainActivity a) {
        return new DockLayoutHelper.Host() {
            @Override public Context getUiContext() { return a; }
            @Override public int dp(int value) { return a.dp(value); }
            @Override public boolean isCompactSplitUi() { return a.isCompactSplitUi; }
            @Override public boolean isUltraShortSplitUi() { return a.isUltraShortSplitUi; }
            @Override public void setNarrowDockUi(boolean narrow) { a.isNarrowDockUi = narrow; }
            @Override public void detachFromParent(View v) { a.detachFromParent(v); }
        };
    }

    static OrientationLayoutController.Host orientationHost(final MainActivity a) {
        return new OrientationLayoutController.Host() {
                @Override public Context getContext() { return a; }
                @Override public android.view.Window getWindow() { return a.getWindow(); }
                @Override public int dp(int value) { return a.dp(value); }
                @Override public boolean isLowResCarHeadUnit() { return a.isLowResCarHeadUnit(); }
                @Override public FrameLayout rootFrame() { return a.rootFrame; }
                @Override public LinearLayout plPanel() { return a.plPanel; }
                @Override public FrameLayout playlistOverlay() { return a.playlistOverlay; }
                @Override public LinearLayout settingsPanel() { return a.settingsPanel; }
                @Override public FrameLayout settingsOverlay() { return a.settingsOverlay; }
            };
    }

    static PortraitLyricsExpandHelper.Host portraitLyricsHost(final MainActivity a) {
        return new PortraitLyricsExpandHelper.Host() {
            @Override public Context getUiContext() { return a; }
            @Override public int dp(int value) { return a.dp(value); }
            @Override public boolean isPortraitUi() { return a.isPortraitUi; }
            @Override public boolean isCompactSplitUi() { return a.isCompactSplitUi; }
            @Override public boolean isPortraitLyricsExpanded() { return a.portraitLyricsExpanded; }
            @Override public void setPortraitLyricsExpanded(boolean exp) { a.portraitLyricsExpanded = exp; }
            @Override public void setHudLayerPortraitLyricsExpanded(boolean exp) {
                if (a.hudLayer != null) a.hudLayer.setPortraitLyricsExpanded(exp);
            }
            @Override public String currentEggQuoteText() { return a.currentEggQuoteText; }
            @Override public Runnable getExpandSyncRunnable() { return a.lyricExpandSyncRunnable; }
            @Override public void setExpandSyncRunnable(Runnable r) { a.lyricExpandSyncRunnable = r; }
            @Override public void updateLyricFadingEdge() { a.updateLyricFadingEdge(); }
            @Override public void resetManualScrollCooldown() { a.lyricManualScrollCooldownUntilMs = 0L; }
            @Override public void syncProgressAndLyrics() { a.syncProgressAndLyrics(); }
            @Override public void refreshActiveLyricStyle() { a.refreshActiveLyricStyle(); }
            @Override public void recenterActiveLyric() { a.recenterActiveLyric(); }
            @Override public void refreshLyricTextSizes() { a.refreshLyricTextSizes(); }
        };
    }

    static ThemeApplier.Host themeApplierHost(final MainActivity a) {
        return new ThemeApplier.Host() {
            @Override public Context getUiContext() { return a; }
            @Override public int dp(int value) { return a.dp(value); }
            @Override public float dpFloat(float value) { return a.dp(value); }
            @Override public boolean isPortraitUi() { return a.isPortraitUi; }
            @Override public void setCurrentUiTheme(int themeId) { a.currentUiTheme = themeId; }
            @Override public void setHudLayerUiTheme(int themeId) {
                if (a.hudLayer != null) a.hudLayer.setUiTheme(themeId);
            }
            @Override public int activeDrawerTab() { return a.activeDrawerTab; }
            @Override public int getUnitAccentSoftTextColor() { return a.getUnitAccentSoftTextColor(); }
            @Override public Drawable makeThemeButtonBg(int fillColor, int strokeColor, float strokeDp) {
                return a.makeThemeButtonBg(fillColor, strokeColor, strokeDp);
            }
            @Override public Drawable makeDrawerChamferBg(boolean active) {
                return a.makeDrawerChamferBg(active);
            }
            @Override public void updateNervBadgeDrawable() { a.updateNervBadgeDrawable(); }
            @Override public void applyEvaSeekBarStyle(SeekBar bar) { a.applyEvaSeekBarStyle(bar); }
            @Override public void applySearchBarTheme() { a.applySearchBarTheme(); }
            @Override public void onPostThemeApplied() {
                for (Runnable r : a.drawerThemeRefreshers) {
                    if (r != null) r.run();
                }
                a.settingsController.refreshAllThemes();
                a.applyCombatAndEmergencyState();
                a.refreshActiveLyricStyle();
                a.applyUiLanguage();
            }
        };
    }

    static CombatStateApplier.Host combatStateHost(final MainActivity a) {
        return new CombatStateApplier.Host() {
            @Override public Context getContext() { return a; }
            @Override public int dp(int v) { return a.dp(v); }
            @Override public float hudText(float baseSp) { return a.hudText(baseSp); }
            @Override public void refreshUiRuntimeFlags() { a.refreshUiRuntimeFlags(); }
            @Override public boolean uiCombatModeCached() { return a.uiCombatModeCached; }
            @Override public boolean uiAnimationsEnabledCached() { return a.uiAnimationsEnabledCached; }
            @Override public int currentUiTheme() { return a.currentUiTheme; }
            @Override public boolean isPortraitUi() { return a.isPortraitUi; }
            @Override public boolean isCompactSplitUi() { return a.isCompactSplitUi; }
            @Override public boolean isUltraShortSplitUi() { return a.isUltraShortSplitUi; }
            @Override public boolean portraitLyricsExpanded() { return a.portraitLyricsExpanded; }
            @Override public String currentEggQuoteText() { return a.currentEggQuoteText; }
            @Override public void setHudLayerCombatAndPortrait(boolean combatExpand, boolean portraitFull) {
                if (a.hudLayer != null) {
                    a.hudLayer.setCombatExpanded(combatExpand);
                    a.hudLayer.setPortraitCombatActive(a.isPortraitUi && a.uiCombatModeCached);
                    a.hudLayer.setPortraitLyricsExpanded(portraitFull);
                }
            }
            @Override public Drawable makeThemeButtonBg(int fillColor, int strokeColor, float strokeDp) {
                return a.makeThemeButtonBg(fillColor, strokeColor, strokeDp);
            }
            @Override public void applyEvaSeekBarStyle(SeekBar bar) { a.applyEvaSeekBarStyle(bar); }
            @Override public void refreshLyricTextSizes() { a.refreshLyricTextSizes(); }
            @Override public void refreshActiveLyricStyle() { a.refreshActiveLyricStyle(); }
            @Override public boolean combatStateInitialized() { return a.combatStateInitialized; }
            @Override public boolean lastCombatState() { return a.lastCombatState; }
            @Override public void setCombatStateSnapshot(boolean combat) {
                a.lastCombatState = combat;
                a.combatStateInitialized = true;
            }
            @Override public List<LyricLine> currentLyrics() { return a.currentLyrics; }
            @Override public int lastLyricIndex() { return a.lastLyricIndex; }
            @Override public int getSvcPosition() { return a.getSvcPosition(); }
            @Override public int svcDurationMs() { return a.svcDurationMs; }
            @Override public boolean svcPlaying() { return a.svcPlaying; }
            @Override public int getUnitLyricSweepColor(boolean combat) { return a.getUnitLyricSweepColor(combat); }
        };
    }

    static SettingsDrawerHost.Host settingsDrawerHost(final MainActivity a) {
        return new SettingsDrawerHost.Host() {
                @Override public Context getContext() { return a; }
                @Override public int dp(int value) { return a.dp(value); }
                @Override public SettingsDrawerController controller() { return a.settingsController; }
                @Override public FrameLayout settingsOverlay() { return a.settingsOverlay; }
                @Override public LinearLayout settingsPanel() { return a.settingsPanel; }
                @Override public ScrollView settingsScroll() { return a.settingsScroll; }
                @Override public int getCurrentUiTheme() { return a.currentUiTheme; }
                @Override public boolean isUiAnimationsEnabled() { return a.uiAnimationsEnabledCached; }
                @Override public void closePlaylistDrawerInstant() { a.closePlaylistDrawerInstant(); }
                @Override public void refreshSettingsOffsetUi() { a.refreshSettingsOffsetUi(); }
                @Override public void refreshCoverMode() {
                    if (a.settingsCoverModeRefresher != null) a.settingsCoverModeRefresher.run();
                }
                @Override public void refreshSettingsUpdateFooter() { a.refreshSettingsUpdateFooter(); }
                @Override public void updateOverlayPanelWidths() {
                    a.updateOverlayPanelWidths(a.isPortraitUi);
                }
                @Override public void applyDrawerBackdropBlur(boolean active) {
                    a.applyDrawerBackdropBlur(active);
                }
                @Override public void syncDrawerBackdropBlur() { a.syncDrawerBackdropBlur(); }
            };
    }

    static FavoritesCoordinator.Host favoritesHost(final MainActivity a) {
        return new FavoritesCoordinator.Host() {
                @Override public Context getUiContext() { return a; }
                @Override public PlayerCommandBridge bridge() { return a.bridge(); }
                @Override public int getFavViewMode() { return a.favViewMode; }
                @Override public List<String> getFavorites() { return a.svcFavorites; }
                @Override public List<String> getRecentPaths() { return a.svcRecentPaths; }
                @Override public List<String> getMostPlayedPaths() { return a.svcMostPlayedPaths; }
                @Override public void showTrackEditDialog(String path, String title, String artist, String album) {
                    a.showTrackEditDialog(path, title, artist, album);
                }
                @Override public void refreshFavoriteIndicators() { a.refreshFavoriteIndicators(); }
                @Override public void refreshFavoritesData() { a.refreshFavoritesData(); }
                @Override public void closePlaylistDrawer() { a.closePlaylistDrawer(); }
                @Override public void showToast(String message) {
                    Toast.makeText(a, message, Toast.LENGTH_SHORT).show();
                }
            };
    }

    static LibraryScanCoordinator.Host libraryScanHost(final MainActivity a) {
        return new LibraryScanCoordinator.Host() {
                @Override public Context getContext() { return a.getApplicationContext(); }
                @Override public PlayerCommandBridge bridge() { return a.bridge(); }
                @Override public java.util.concurrent.ExecutorService scanExecutor() { return a.scanExecutor; }
                @Override public ScanCacheStore scanCacheStore() { return a.scanCacheStore; }
                @Override public java.util.concurrent.atomic.AtomicInteger scanGeneration() { return a.scanGeneration; }
                @Override public java.util.concurrent.atomic.AtomicLong queueReqSeq() { return a.queueReqSeq; }
                @Override public boolean isDestroyedOrFinishing() {
                    if (a.activityDestroyed || a.isFinishing()) return true;
                    return Build.VERSION.SDK_INT >= 17 && a.isDestroyed();
                }
                @Override public void runOnUiThread(Runnable r) { a.runOnUiThread(r); }
                @Override public void postDelayed(Runnable r, long delayMs) { a.uiHandler.postDelayed(r, delayMs); }
                @Override public void showToast(String message) {
                    Toast.makeText(a, message, Toast.LENGTH_SHORT).show();
                }
                @Override public List<String> getQueueSnapshot() { return new ArrayList<>(a.svcQueue); }
                @Override public java.util.HashSet<String> loadExcludedQueuePaths() {
                    return a.loadExcludedQueuePaths();
                }
                @Override public void putCachedTrackMeta(java.util.Map<String, ScanCacheStore.CacheEntry> entries) {
                    a.cachedTrackMeta.putAll(entries);
                }
                @Override public void putDurationCache(String path, int durationMs) {
                    a.durationCacheMs.put(path, durationMs);
                }
                @Override public void replaceBrowserItems(List<BrowserItem> items, String breadcrumbText) {
                    a.allBrowserItems.clear();
                    a.allBrowserItems.addAll(items);
                    a.applyBrowserFilter();
                    a.adapter.notifyDataSetChanged();
                    a.breadcrumbView.setText(breadcrumbText);
                }
                @Override public void setPendingQueueAck(long reqId, String op, String scopeName) {
                    a.pendingQueueReqId = reqId;
                    a.pendingQueueOp = op;
                    a.pendingQueueScope = scopeName;
                }
                @Override public void clearPendingQueueAck() { a.pendingQueueReqId = 0L; }
                @Override public long getPendingQueueReqId() { return a.pendingQueueReqId; }
                @Override public int getDisplayedScanCount() { return a.displayedScanCount; }
                @Override public void setDisplayedScanCount(int value) { a.displayedScanCount = value; }
                @Override public View scanAccentBar() { return a.scanAccentBar; }
                @Override public View scanPulseDot() { return a.scanPulseDot; }
                @Override public TextView scanTitleView() { return a.scanTitleView; }
                @Override public TextView scanCountView() { return a.scanCountView; }
                @Override public TextView storageStatusView() { return a.storageStatusView; }
                @Override public void cancelActiveScanFuture() {
                    if (a.activeScanFuture != null) {
                        a.activeScanFuture.cancel(false);
                        a.activeScanFuture = null;
                    }
                }
                @Override public void setActiveScanFuture(java.util.concurrent.Future<?> future) {
                    a.activeScanFuture = future;
                }
            };
    }

    static SleepTimerUiHelper.Host sleepTimerHost(final MainActivity a) {
        return new SleepTimerUiHelper.Host() {
            @Override public int dp(int value) { return a.dp(value); }
            @Override public int dp(float value) { return a.dp(value); }
            @Override public int sleepMode() { return a.svcSleepMode; }
            @Override public boolean isSleepFadeActive() { return a.svcSleepFadeActive; }
            @Override public long sleepRemainingMs() { return a.svcSleepRemainingMs; }
            @Override public boolean isSleepPanelExpanded() { return a.sleepPanelExpanded; }
            @Override public int getLastSleepStyleBucket() { return a.lastSleepStyleBucket; }
            @Override public void setLastSleepStyleBucket(int bucket) { a.lastSleepStyleBucket = bucket; }
            @Override public int getUnitNeutralStrokeColor() { return a.getUnitNeutralStrokeColor(); }
            @Override public void refreshOptionGroup(Button[] buttons, int activeIdx) {
                a.refreshOptionGroup(buttons, activeIdx);
            }
        };
    }

    static TrackChangeCoordinator.Host trackChangeHost(final MainActivity a) {
        return new TrackChangeCoordinator.Host() {
            @Override public Activity getActivity() { return a; }
            @Override public int dp(int value) { return a.dp(value); }
            @Override public java.util.concurrent.ExecutorService ioExecutor() { return a.ioExecutor; }
            @Override public boolean isActivityDestroyed() { return a.activityDestroyed; }
            @Override public long nextTrackGeneration() { return ++a.trackGeneration; }
            @Override public long nextDisplayCoverGeneration() { return ++a.displayCoverGeneration; }
            @Override public long currentTrackGeneration() { return a.trackGeneration; }
            @Override public long currentDisplayCoverGeneration() { return a.displayCoverGeneration; }
            @Override public String loadedTrackPath() { return a.loadedTrackPath; }
            @Override public void setLoadedTrackPath(String p) { a.loadedTrackPath = p; }
            @Override public void onTrackResetUi(boolean p) {
                a.refreshFavoriteIndicators();
                a.updatePlayStateUI(p);
                a.adapter.notifyDataSetChanged();
                if (a.playlistOverlay.getVisibility() == View.VISIBLE) {
                    a.playlistAdapter.notifyDataSetChanged();
                }
            }
            @Override public View searchBarRow() { return a.searchBarRow; }
            @Override public EditText searchInput() { return a.searchInput; }
            @Override public void clearCurrentLyricsState() {
                a.currentLyricFile = null;
                a.currentLyricOffsetMs = 0;
                a.refreshSettingsOffsetUi();
            }
            @Override public void onEmptyTrackUi() {
                a.currentMeta = null;
                a.currentDisplayCoverSource = "";
                a.trackTitleView.setText("待命 · 無信號");
                a.trackSubView.setText("點擊「檔案庫」接入曲目");
                a.updateAudioSpecPills("OFFLINE / NO SIGNAL / STANDBY");
                a.lyricStatusView.setText("MAGI 待命");
                a.setCoverBitmap(null);
                a.maybeShowEggQuote("", null, PlaybackPrefs.COVER_MODE_EGG, -1, -1L, -1L);
                a.lyricRows.removeAllViews();
                a.currentLyrics = new ArrayList<>();
                a.lastLyricIndex = -2;
            }
            @Override public TrackChangeCoordinator.ResolvedLyrics resolveLyricsOffMain(String targetPath) {
                return a.resolveLyricsOffMain(targetPath);
            }
            @Override public void onTrackMetaLoaded(String targetPath, MetadataHelper.TrackMeta meta, MetadataHelper.DisplayCover displayCover) {
                a.currentMeta = meta;
                if (meta.durationMs > 0) a.durationCacheMs.put(targetPath, meta.durationMs);
                PlaybackPrefs.saveLastTrackMeta(a, targetPath,
                        meta.title, meta.artist, meta.album, meta.durationMs);
                a.updateAudioSpecPills(meta.audioSpec);
                a.currentDisplayCoverSource = displayCover != null ? displayCover.coverSource : meta.coverSource;
                a.setCoverBitmap(displayCover != null ? displayCover.bitmap : null);
            }
            @Override public void refreshUiRuntimeFlagsIfNeeded() {
                if (!a.uiRuntimeFlagsInitialized) a.refreshUiRuntimeFlags();
            }
            @Override public boolean uiAnimationsEnabledCached() { return a.uiAnimationsEnabledCached; }
            @Override public void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
                a.applyLyrics(lyricFile, parsed, meta);
            }
            @Override public void maybeShowEggQuote(String p, MetadataHelper.DisplayCover dc, int cm, int pi, long fs, long lm) {
                a.maybeShowEggQuote(p, dc, cm, pi, fs, lm);
            }
            @Override public void sendCoverOverrideToService(String targetPath, int coverMode, int presetIdx) {
                a.sendCoverOverrideToService(targetPath, coverMode, presetIdx);
            }
            @Override public Runnable pendingAtAutoDeployRunnable() { return a.pendingAtAutoDeployRunnable; }
            @Override public void setPendingAtAutoDeployRunnable(Runnable r) { a.pendingAtAutoDeployRunnable = r; }
            @Override public String lastAutoDeployedTrackPath() { return a.lastAutoDeployedTrackPath; }
            @Override public void setLastAutoDeployedTrackPath(String p) { a.lastAutoDeployedTrackPath = p; }
            @Override public void maybeTriggerAutoOnlineLyrics(String targetPath, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
                if (a.lyricsController.shouldAutoSearch(
                        targetPath,
                        parsed.isEmpty(),
                        PlaybackPrefs.isAutoOnlineLyrics(a),
                        PlaybackPrefs.isLyricAutoSearchBlocked(a, targetPath))) {
                    a.lyricsController.markAutoSearched(targetPath);
                    a.lastAutoSearchedPath = targetPath;
                    a.triggerOnlineSearch(OnlineLyricsHelper.buildSearchQuery(meta.title, meta.artist));
                }
            }
        };
    }

    static OnlineLyricsCoordinator.Host onlineLyricsHost(final MainActivity a) {
        return new OnlineLyricsCoordinator.Host() {
                @Override public Context getContext() { return a.getApplicationContext(); }
                @Override public java.util.concurrent.ExecutorService networkExecutor() { return a.networkExecutor; }
                @Override public boolean isDestroyed() { return a.activityDestroyed; }
                @Override public void runOnUiThread(Runnable r) { a.runOnUiThread(r); }
                @Override public String getLoadedTrackPath() { return a.loadedTrackPath; }
                @Override public MetadataHelper.TrackMeta getCurrentMeta() { return a.currentMeta; }
                @Override public View searchBarRow() { return a.searchBarRow; }
                @Override public EditText searchInput() { return a.searchInput; }
                @Override public TextView lyricStatusView() { return a.lyricStatusView; }
                @Override public String effectiveCoverSource(MetadataHelper.TrackMeta meta) {
                    return a.effectiveCoverSource(meta);
                }
                @Override public void setLyricStatusBase(String base) {
                    a.setLyricStatusBase(base);
                }
                @Override public void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
                    a.applyLyrics(lyricFile, parsed, meta);
                }
                @Override public void showToast(String message) {
                    Toast.makeText(a, message, Toast.LENGTH_SHORT).show();
                }
            };
    }

    static CoverDisplayController.Host coverDisplayHost(final MainActivity a) {
        return new CoverDisplayController.Host() {
                @Override public Context getContext() { return a.getApplicationContext(); }
                @Override public PlayerCommandBridge bridge() { return a.bridge(); }
                @Override public java.util.concurrent.ExecutorService ioExecutor() { return a.ioExecutor; }
                @Override public boolean isDestroyed() { return a.activityDestroyed; }
                @Override public void runOnUiThread(Runnable r) { a.runOnUiThread(r); }
                @Override public String getLoadedTrackPath() { return a.loadedTrackPath; }
                @Override public long getTrackGeneration() { return a.trackGeneration; }
                @Override public void onApplyCoverBitmap(Bitmap bmp, boolean sameCover) {
                    a.currentCoverBitmap = bmp;
                    if (!sameCover) a.discView.setBitmap(bmp);
                    if (a.hudBg != null && !sameCover) {
                        a.hudBg.setAmbientStyle(PlaybackPrefs.getAmbientStyle(a));
                        a.hudBg.setAmbientBlurEnabled(PlaybackPrefs.isAmbientBlurEnabled(a));
                        a.hudBg.setAmbientBlurSource(bmp, a.loadedTrackPath);
                    }
                    if (!sameCover) a.applyUiTheme();
                }
                @Override public void onCoverMetadataUpdated(MetadataHelper.TrackMeta fresh,
                                                             MetadataHelper.DisplayCover dc,
                                                             String displayCoverSource,
                                                             int coverMode, int presetIdx,
                                                             long fileSize, long lastModified) {
                    a.currentMeta = fresh;
                    a.currentDisplayCoverSource = displayCoverSource;
                    a.maybeShowEggQuote(a.loadedTrackPath, dc, coverMode, presetIdx, fileSize, lastModified);
                    if (a.lastLyricStatusBase != null && !a.lastLyricStatusBase.isEmpty()) {
                        int sep = a.lastLyricStatusBase.indexOf(" · ");
                        if (sep > 0) {
                            a.setLyricStatusBase(displayCoverSource + a.lastLyricStatusBase.substring(sep));
                        }
                    }
                }
            };
    }

    static LyricsSession.Host lyricsSessionHost(final MainActivity a) {
        return new LyricsSession.Host() {
                @Override public Context getContext() { return a.getApplicationContext(); }
                @Override public int dp(int value) { return a.dp(value); }
                @Override public String getLoadedTrackPath() { return a.loadedTrackPath; }
                @Override public boolean isCenterEmptyPanel() {
                    return a.isPortraitUi || PlaybackPrefs.isCombatMode(a);
                }
                @Override public TextView lyricStatusView() { return a.lyricStatusView; }
                @Override public LinearLayout lyricRows() { return a.lyricRows; }
                @Override public ScrollView lyricScroll() { return a.lyricScroll; }
                @Override public LyricsDialogBuilder lyricsDialogBuilder() { return a.getLyricsDialogBuilder(); }
                @Override public String effectiveCoverSource(MetadataHelper.TrackMeta meta) {
                    return a.effectiveCoverSource(meta);
                }
                @Override public void onOffsetChanged(int offsetMs) {
                    a.currentLyricOffsetMs = offsetMs;
                    a.lastLyricIndex = -2;
                }
                @Override public void onLyricsStateReplaced(File lyricFile, List<LyricLine> parsed) {
                    a.currentLyricFile = lyricFile;
                    a.currentLyrics = parsed;
                    a.lastLyricIndex = -2;
                }
                @Override public void addLyricLineView(String text) { a.addInfoLine(text, false); }
                @Override public void refreshSettingsOffsetUi() { a.refreshSettingsOffsetUi(); }
                @Override public void updateLyricScrollSpacers() { a.updateLyricScrollSpacers(); }
                @Override public void refreshActiveLyricStyle() { a.refreshActiveLyricStyle(); }
                @Override public void syncProgressAndLyrics() { a.syncProgressAndLyrics(); }
                @Override public void showToast(String message) {
                    Toast.makeText(a, message, Toast.LENGTH_SHORT).show();
                }
            };
    }

    static LyricsDialogBuilder.Host lyricsDialogHost(final MainActivity a) {
        return new LyricsDialogBuilder.Host() {
                @Override public Context getContext() { return a; }
                @Override public int dp(int v) { return a.dp(v); }
                @Override public int dp(float v) { return a.dp(v); }
                @Override public float hudText(float v) { return a.hudText(v); }
                @Override public Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click) {
                    return a.makeHexPillButton(text, fillColor, strokeColor, click);
                }
                @Override public Drawable makeThemeButtonBg(int fill, int stroke, float strokeDp) {
                    return a.makeThemeButtonBg(fill, stroke, strokeDp);
                }
                @Override public GradientDrawable roundedBox(int color, int radiusPx) {
                    return a.roundedBox(color, radiusPx);
                }
                @Override public int getUnitBtnFillColor(int alpha) { return a.getUnitBtnFillColor(alpha); }
                @Override public int getUnitAccentStrokeColor() { return a.getUnitAccentStrokeColor(); }
                @Override public void onRunLyricsSearch(String query) { a.triggerOnlineSearch(query); }
                @Override public void onHideSearchBar() {
                    if (a.searchBarRow != null) a.searchBarRow.setVisibility(View.GONE);
                }
                @Override public void onSyncLyricsClicked() { a.triggerOnlineSearch(null); }
            };
    }

    static ProgressLyricSyncer.Host progressLyricSyncHost(final MainActivity a) {
        return new ProgressLyricSyncer.Host() {
            @Override public Context getContext() { return a; }
            @Override public int getSvcPosition() { return a.getSvcPosition(); }
            @Override public int svcDurationMs() { return a.svcDurationMs; }
            @Override public boolean svcPlaying() { return a.svcPlaying; }
            @Override public boolean isSeeking() { return a.isSeeking; }
            @Override public int lastUiTimeCurSec() { return a.lastUiTimeCurSec; }
            @Override public void setLastUiTimeCurSec(int v) { a.lastUiTimeCurSec = v; }
            @Override public int lastUiTimeDurSec() { return a.lastUiTimeDurSec; }
            @Override public void setLastUiTimeDurSec(int v) { a.lastUiTimeDurSec = v; }
            @Override public int lastUiSeekProg() { return a.lastUiSeekProg; }
            @Override public void setLastUiSeekProg(int v) { a.lastUiSeekProg = v; }
            @Override public int lastUiSyncRatioTenths() { return a.lastUiSyncRatioTenths; }
            @Override public void setLastUiSyncRatioTenths(int v) { a.lastUiSyncRatioTenths = v; }
            @Override public String formatMs(long ms) { return a.formatMs(ms); }
            @Override public List<LyricLine> currentLyrics() { return a.currentLyrics; }
            @Override public int currentLyricOffsetMs() { return a.currentLyricOffsetMs; }
            @Override public boolean uiRuntimeFlagsInitialized() { return a.uiRuntimeFlagsInitialized; }
            @Override public void refreshUiRuntimeFlags() { a.refreshUiRuntimeFlags(); }
            @Override public boolean uiCombatModeCached() { return a.uiCombatModeCached; }
            @Override public boolean uiAnimationsEnabledCached() { return a.uiAnimationsEnabledCached; }
            @Override public int lastLyricIndex() { return a.lastLyricIndex; }
            @Override public void setLastLyricIndex(int v) { a.lastLyricIndex = v; }
            @Override public boolean isPortraitUi() { return a.isPortraitUi; }
            @Override public boolean portraitLyricsExpanded() { return a.portraitLyricsExpanded; }
            @Override public long lyricManualScrollCooldownUntilMs() { return a.lyricManualScrollCooldownUntilMs; }
            @Override public int getUnitLyricSweepColor(boolean combat) { return a.getUnitLyricSweepColor(combat); }
            @Override public void refreshActiveLyricRows(int prevIdx, int curIdx) {
                a.refreshActiveLyricRows(prevIdx, curIdx);
            }
            @Override public int computeLyricTargetScrollY(View target, int innerH) {
                return a.computeLyricTargetScrollY(target, innerH);
            }
            @Override public void animateLyricScrollTo(int targetY, boolean instant) {
                a.animateLyricScrollTo(targetY, instant);
            }
            @Override public void triggerAppleLyricWave(int activeIdx, int scrollDelta) {
                a.triggerAppleLyricWave(activeIdx, scrollDelta);
            }
        };
    }

    static LyricRowStyler.Host lyricRowStylerHost(final MainActivity a) {
        return new LyricRowStyler.Host() {
            @Override public Context getUiContext() { return a; }
            @Override public int dp(int value) { return a.dp(value); }
            @Override public boolean isPortraitUi() { return a.isPortraitUi; }
            @Override public float getLyricFontSize(boolean selected) { return a.getLyricFontSize(selected); }
        };
    }

    static PlaylistCoordinator.Host playlistHost(final MainActivity a) {
        return new PlaylistCoordinator.Host() {
                private java.util.Map<String, TrackMetaOverrideStore.Record> ovMap;
                @Override public List<String> getQueuePaths() { return a.svcQueue; }
                @Override public java.util.Map<String, ScanCacheStore.CacheEntry> getCachedTrackMeta() { return a.cachedTrackMeta; }
                @Override public String getFilterQuery() {
                    return a.playlistFilterInput != null ? a.playlistFilterInput.getText().toString() : "";
                }
                @Override public void clearAllRows() {
                    a.allPlaylistRows.clear();
                    TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(a);
                    ovMap = ovStore != null ? ovStore.getAllMap() : null;
                }
                @Override public void addRow(int queueIndex, String path, String title, String artist, String album, String fileName) {
                    String effTitle = title;
                    String effArtist = artist;
                    String effAlbum = album;
                    if (ovMap != null) {
                        TrackMetaOverrideStore.Record ov = ovMap.get(path);
                        if (ov != null) {
                            if (ov.title != null && !ov.title.isEmpty()) effTitle = ov.title;
                            if (ov.artist != null && !ov.artist.isEmpty()) effArtist = ov.artist;
                            if (ov.album != null && !ov.album.isEmpty()) effAlbum = ov.album;
                        }
                    }
                    a.allPlaylistRows.add(new MainActivity.PlaylistRow(queueIndex, path, effTitle, effArtist, effAlbum, fileName));
                }
                @Override public void applyFilter(String query) { a.applyPlaylistFilter(query); }
            };
    }

    static UpdateUiCoordinator.Host updateUiHost(final MainActivity a) {
        return new UpdateUiCoordinator.Host() {
                @Override public Context getContext() { return a; }
                @Override public boolean isDestroyed() { return a.activityDestroyed; }
                @Override public String getBaseVersionName() { return a.updateBaseVerName; }
                @Override public AppUpdateManager.UpdateInfo getCachedUpdateInfo() { return a.cachedUpdateInfo; }
                @Override public void setCachedUpdateInfo(AppUpdateManager.UpdateInfo info) { a.cachedUpdateInfo = info; }
                @Override public boolean isUpdateCheckingUi() { return a.updateCheckingUi; }
                @Override public boolean isUpdateTrioArmed() { return a.updateTrioArmed; }
                @Override public TextView updateVerTitleView() { return a.updateVerTitleView; }
                @Override public TextView updateNewBadgeView() { return a.updateNewBadgeView; }
                @Override public TextView updateBadgeLabelView() { return a.updateBadgeLabelView; }
                @Override public ImageView updateBadgeImgView() { return a.updateBadgeImgView; }
            };
    }

    static void syncUiRefs(final MainActivity a) {
        a.uiRefs.hudBg = a.hudBg;
        a.uiRefs.discView = a.discView;
        a.uiRefs.discTapZone = a.discTapZone;
        a.uiRefs.btnGear = a.btnGear;
        a.uiRefs.nervLogoView = a.nervLogoView;
        a.uiRefs.midCol = a.midCol;
        a.uiRefs.trackTitleView = a.trackTitleView;
        a.uiRefs.trackSubView = a.trackSubView;
        a.uiRefs.specPillsRow = a.specPillsRow;
        a.uiRefs.specInlineView = a.specInlineView;
        a.uiRefs.lyricStatusRow = a.lyricStatusRow;
        a.uiRefs.lyricStatusView = a.lyricStatusView;
        a.uiRefs.mainFavBtn = a.mainFavBtn;
        a.uiRefs.eggQuoteView = a.eggQuoteView;
        a.uiRefs.sleepMiniBadge = a.sleepMiniBadge;
        a.uiRefs.lyricScroll = a.lyricScroll;
        a.uiRefs.lyricRows = a.lyricRows;
        a.uiRefs.combatMiniTitleView = a.combatMiniTitleView;
        a.uiRefs.syncRatioView = a.syncRatioView;
        a.uiRefs.bottomDockBar = a.bottomDockBar;
        a.uiRefs.timeCurView = a.timeCurView;
        a.uiRefs.timeDurView = a.timeDurView;
        a.uiRefs.seekBar = a.seekBar;
        a.uiRefs.ctrlRow = a.ctrlRow;
        a.uiRefs.ctrlRow2 = a.ctrlRow2;
        a.uiRefs.leftZone = a.leftZone;
        a.uiRefs.centerZone = a.centerZone;
        a.uiRefs.rightZone = a.rightZone;
        a.uiRefs.btnCombat = a.btnCombat;
        a.uiRefs.btnFavorites = a.btnFavorites;
        a.uiRefs.btnPrev = a.btnPrev;
        a.uiRefs.btnPlay = a.btnPlay;
        a.uiRefs.btnNext = a.btnNext;
        a.uiRefs.btnMode = a.btnMode;
        a.uiRefs.btnPlaylist = a.btnPlaylist;
        a.uiRefs.settingsPanel = a.settingsPanel;
        a.uiRefs.plPanel = a.plPanel;
        a.uiRefs.tabQueueBtn = a.tabQueueBtn;
        a.uiRefs.tabFavBtn = a.tabFavBtn;
        a.uiRefs.tabLibBtn = a.tabLibBtn;
        a.uiRefs.drawerPanel = a.drawerPanel;
        a.uiRefs.sleepStatusView = a.sleepStatusView;
        a.uiRefs.sleepHeadTitle = a.sleepHeadTitle;
        a.uiRefs.sleepHeadSummary = a.sleepHeadSummary;
        a.uiRefs.sleepHeadView = a.sleepHeadView;
        a.uiRefs.sleepModeBtns = a.sleepModeBtns;
    }
}
