package com.lclsound.player;

/*
 * ============================================================================
 * LCL Sound · MainActivity 职责分区索引（Phase A 基线 · V275 / 3.33.275）
 * 重构前原始行数：7,197 行（含本索引注释后见 ci-static-check.py 基线）
 * 目标：≤ 1,800 行，单向依赖 Activity -> Coordinator -> Store/Helper。
 * 说明：本 Phase 仅建立分区索引注释与行数/金样门禁，未移动任何业务方法。
 * ============================================================================
 * [Bridge]    -> bridge/PlayerCommandBridge
 *   sendPlayerCmd (L392), sendPlayerAction (L400),
 *   requestPlayerState (L406, L410), getSvcPosition (L418, L3024, L5738)
 *
 * [Intent]    -> intent/ExternalAudioIntentHandler
 *   playExternalResolvedPath (L433), handleExternalAudioIntent (L452),
 *   resolveContentAudioUriPath (L474)
 *
 * [Library]   -> library/LibraryScanCoordinator
 *   restoreLastFolderAndScan (L4514), executeUnifiedScan (L4635),
 *   runSongScan (L4877)
 *
 * [Playlist]  -> playlist/PlaylistCoordinator
 *   applyPlaylistFilter (L4399), rebuildPlaylistRowsFromProxy (L6151)
 *
 * [Fav]       -> playlist/FavoritesCoordinator
 *   handleFavRowLongClick (L3951), buildTrackRowWithHeart (L6949)
 *
 * [Lyrics]    -> lyrics/LyricsSession + lyrics/OnlineLyricsCoordinator
 *   triggerOnlineSearch (L5363), parseMemoryLrc (L5413),
 *   adjustLyricOffset (L5545), renderEmptyLyricsPanel (L5623),
 *   applyLyrics (L5631)
 *
 * [Cover]     -> cover/CoverDisplayController
 *   setCoverBitmap (L5419), effectiveCoverSource (L5441),
 *   refreshCurrentTrackDisplayCover (L5448), sendCoverOverrideToService (L5521)
 *
 * [Settings]  -> settings/SettingsDrawerHost
 *   openSettingsDrawer (L3312, L3316), closeSettingsDrawer (L3418),
 *   buildSettingsOverlay (L3488)
 *
 * [Layout]    -> layout/OrientationLayoutController (+ Theme/Combat 编排)
 *   onConfigurationChanged (L2178), applyDockLayout (L2230),
 *   applyOrientationLayout (L2327, L2331), updateOverlayPanelWidths (L2387, L2391),
 *   setPortraitLyricsExpanded (L831, L2449), applySystemBarsPreference (L2562),
 *   applyUiTheme (L2715), applyCombatAndEmergencyState (L2857)
 *
 * [Update]    -> update/UpdateUiCoordinator
 *   scheduleSilentUpdateCheck (L6293), showUpdateEmergencyOverlay (L6387),
 *   showEvaEmergencyConfirmDialog (L6639, L6644)
 *
 * [Shell]     -> MainActivity 保留（生命周期 / 组装 / 转发）
 *   onCreate / onNewIntent / onResume / onPause / onDestroy,
 *   dispatchTouchEvent (L1436) [Phase F 谨慎评估]
 * ============================================================================
 */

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

public class MainActivity extends Activity {
    private static final int REQ_STORAGE = 20;

    // Cross-process state mirror synced via PlayerService.ACTION_STATE
    boolean svcPlaying = false;
    String svcPath = "";
    String svcActiveQueueSource = "";
    int svcPlayMode = PlayerService.MODE_LOOP_ALL;
    String lastPrefetchedNextPath = "";
    static final class PrefetchedLyrics {
        final File file;
        final long lastModified;
        final List<LyricLine> lines;
        PrefetchedLyrics(File file, long lastModified, List<LyricLine> lines) {
            this.file = file;
            this.lastModified = lastModified;
            this.lines = lines;
        }
    }
    final java.util.LinkedHashMap<String, PrefetchedLyrics> lyricPrefetchCache =
            new java.util.LinkedHashMap<String, PrefetchedLyrics>(8, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<String, PrefetchedLyrics> eldest) {
                    return size() > 6;
                }
            };
    int svcDurationMs = 0;
    int svcPositionMs = 0;
    long svcStateElapsedMs = 0L;
    int svcQueueIndex = -1;
    int svcQueueSize = 0;
    ArrayList<String> svcQueue = new ArrayList<>();
    ArrayList<String> svcFavorites = null;
    ArrayList<String> svcRecentPaths = new ArrayList<>();
    ArrayList<String> svcMostPlayedPaths = new ArrayList<>();
    int svcSleepMode = PlayerService.SLEEP_OFF;
    long svcSleepRemainingMs = 0L;
    boolean svcSleepFadeActive = false;
    TextView sleepStatusView;
    LinearLayout sleepHeadView;
    TextView sleepHeadTitle;
    TextView sleepHeadSummary;
    TextView sleepMiniBadge;
    boolean sleepPanelExpanded = false;
    int lastSleepStyleBucket = -1;
    Button[] sleepModeBtns;

    final List<BrowserItem> allBrowserItems = new ArrayList<>();
    private final List<BrowserItem> browserItems = new ArrayList<>();
    private String browserFilterText = "";
    private EditText browserSearchInput;
    TextView syncRatioView;
    BroadcastReceiver trackErrorReceiver;
    File currentDir = null;

    // Left folder drawer
    private FrameLayout drawerOverlay;
    TextView breadcrumbView;
    private Button btnUpDir;
    TextView storageStatusView;
    private LinearLayout scanHudPanel;
    View scanAccentBar;
    View scanPulseDot;
    TextView scanTitleView;
    TextView scanCountView;
    private android.animation.ValueAnimator scanCountAnimator;
    private android.animation.ObjectAnimator scanPulseAnimator;
    int displayedScanCount = 0;
    volatile boolean activityDestroyed = false;
    final java.util.concurrent.atomic.AtomicInteger scanGeneration = new java.util.concurrent.atomic.AtomicInteger(0);
    final java.util.concurrent.ExecutorService scanExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-scan-worker");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    java.util.concurrent.Future<?> activeScanFuture = null;
    final java.util.concurrent.ExecutorService ioExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-ui-io");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    final java.util.concurrent.ExecutorService networkExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-ui-net");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    final java.util.concurrent.atomic.AtomicLong queueReqSeq = new java.util.concurrent.atomic.AtomicLong(1L);
    long pendingQueueReqId = 0L;
    String pendingQueueOp = "";
    String pendingQueueScope = "";
    BroadcastReceiver queueResultReceiver;
    BroadcastReceiver sleepStateReceiver;
    BrowserAdapter adapter;

    // Right playlist drawer
    Button btnPlaylist;
    FrameLayout playlistOverlay;
    private TextView playlistHeaderTitle;
    EditText playlistFilterInput;
    private TextView playlistFilterCountView;
    private TextView playlistFilterClearBtn;
    ScanCacheStore scanCacheStore;
    volatile java.util.Map<String, ScanCacheStore.CacheEntry> cachedTrackMeta =
            new java.util.concurrent.ConcurrentHashMap<>();
    private ListView playlistListView;
    PlaylistAdapter playlistAdapter;
    final List<PlaylistRow> allPlaylistRows = new ArrayList<>();
    final List<PlaylistRow> filteredPlaylistRows = new ArrayList<>();
    final Map<String, Integer> durationCacheMs = new java.util.LinkedHashMap<String, Integer>(128, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
            return size() > 2048;
        }
    };

    // MAGI HUD Views
    final MainUiRefs uiRefs = new MainUiRefs();
    FrameLayout rootFrame;
    MagiHudBackgroundView hudBg;
    LclSyncTurntableView discView;
    private ObjectAnimator discAnimator;
    Bitmap currentCoverBitmap;
    ImageView nervLogoView;
    TextView trackTitleView;
    TextView trackSubView;
    LinearLayout specPillsRow;
    private TextView specSampleView;
    private TextView specBitrateView;
    private TextView specCodecView;
    TextView specInlineView;
    ProportionalHudLayer hudLayer;
    Button btnGear;
    Button btnPrev;
    Button btnNext;
    int currentUiTheme = EvaThemeViews.THEME_UNIT_00;
    TextView lyricStatusView;
    LinearLayout midCol;
    LinearLayout bottomDockBar;
    LinearLayout midPanelRef;
    android.widget.ListView inlinePlaylistView;
    LinearLayout lyricStatusRow;
    private boolean lastUiPlaying = false;
    ImageView mainFavBtn;
    Button btnFavorites;
    Button tabQueueBtn;
    Button tabFavBtn;
    Button tabLibBtn;
    private LinearLayout queuePage;
    private LinearLayout favPage;
    private LinearLayout libPage;
    private TextView favHeaderTitle;
    private EditText favFilterInput;
    private ListView favListView;
    private FavAdapter favAdapter;
    InlinePlaylistAdapter inlinePlaylistAdapter;
    final ArrayList<PlaylistRow> allFavRows = new ArrayList<>();
    private final ArrayList<PlaylistRow> inlineActiveRows = new ArrayList<>();
    private String inlineActiveSource = "main";
    private final ArrayList<String> inlineActivePaths = new ArrayList<>();
    String inlinePendingPath = "";
    private final Runnable clearInlinePendingTask = () -> {
        if (!inlinePendingPath.isEmpty()) {
            inlinePendingPath = "";
            if (inlinePlaylistAdapter != null) inlinePlaylistAdapter.notifyDataSetChanged();
        }
    };
    private boolean inlineUserTouching = false;
    private boolean inlineProgrammaticScroll = false;
    private long inlineProgrammaticUntilMs = 0L;
    private long inlineLastUserScrollMs = 0L;
    private String inlineAnimTargetPath = "";
    private long inlineAnimExpireMs = 0L;
    private String inlineLastAutoScrollPath = "";
    private Runnable inlinePendingScrollRunnable;
    private static final long INLINE_MANUAL_SCROLL_GUARD_MS = 3500L;
    private final java.util.WeakHashMap<View, android.animation.ValueAnimator> inlineRowBounceAnimators = new java.util.WeakHashMap<>();
    private final java.util.WeakHashMap<View, android.animation.ValueAnimator> inlineRowSweepAnimators = new java.util.WeakHashMap<>();
    private final java.util.WeakHashMap<View, android.graphics.drawable.Drawable> inlineRowSweepDrawables = new java.util.WeakHashMap<>();
    final ArrayList<PlaylistRow> filteredFavRows = new ArrayList<>();
    int activeDrawerTab = 0;
    int favViewMode = 0; // 0=favorites, 1=recent, 2=most played
    private Button btnRecentList;
    private Button btnMostList;
    private Button btnClearFav;
    Button btnBatchLyrics;
    TextView batchLyricStatusView;
    private volatile boolean batchLyricRunning = false;
    private final java.util.concurrent.atomic.AtomicBoolean batchLyricCancel = new java.util.concurrent.atomic.AtomicBoolean(false);
    LinearLayout searchBarRow;
    EditText searchInput;
    private Button btnRunSearch;
    private Button btnCloseSearch;
    Button btnViewLog;
    LinearLayout lyricRows;
    private int lyricRowsGravity = -1;
    ScrollView lyricScroll;

    SeekBar seekBar;
    TextView timeCurView;
    TextView timeDurView;
    private Button btnLibrary;
    Button btnCombat;
    Button btnMode;
    Button btnPlay;
    LinearLayout ctrlRow;
    LinearLayout ctrlRow2;
    LinearLayout leftZone;
    LinearLayout centerZone;
    LinearLayout rightZone;
    boolean isPortraitUi = false;
    boolean isNarrowDockUi = false;
    boolean isCompactSplitUi = false;
    boolean isUltraShortSplitUi = false;

    boolean isLowResCarHeadUnit() {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        return !isPortraitUi && (Build.VERSION.SDK_INT <= 22 || (dm.density <= 1.25f && dm.widthPixels <= 1280));
    }

    float stText(float baseSp) {
        return isLowResCarHeadUnit() ? (baseSp + 2.0f) : baseSp;
    }

    float hudText(float baseSp) {
        return isLowResCarHeadUnit() ? (baseSp + (baseSp <= 11f ? 2.0f : 1.5f)) : baseSp;
    }

    private int getStatusBarHeightFallback() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) return getResources().getDimensionPixelSize(resId);
        return dp(25);
    }
    boolean portraitLyricsExpanded = false;
    View discTapZone;
    TextView combatMiniTitleView;
    boolean lastCombatState = false;
    boolean combatStateInitialized = false;

    LinearLayout drawerPanel;
    LinearLayout plPanel;
    LinearLayout settingsPanel;
    FrameLayout settingsOverlay;
    private TextView drawerSourceBanner;
    private boolean drawerBackdropBlurred = false;
    private float settingsSwipeStartX = 0f;
    private float settingsSwipeStartY = 0f;
    private boolean settingsSwipeArmed = false;
    private boolean settingsClosing = false;
    private boolean playlistClosing = false;
    private FrameLayout emergencyOverlay;
    ScrollView settingsScroll;
    SettingsDrawerViewBuilder.BoolCallback syncAnimToggle;
    final ArrayList<Runnable> drawerThemeRefreshers = new ArrayList<>();
    private Button browserClearFilterBtn;
    private View emergencyCardView;
    private EvaEmergencyAlertBackdropView emergencyBgView;
    private int emgInsetT, emgInsetB, emgInsetL, emgInsetR;
    String lastAutoSearchedPath = "";

    boolean isSeeking = false;
    List<LyricLine> currentLyrics = new ArrayList<>();
    File currentLyricFile = null;
    int currentLyricOffsetMs = 0;
    Runnable settingsOffsetRefresher;
    Runnable settingsCoverModeRefresher;
    String lastLyricStatusBase = "";
    private float lyricDownX = 0f;
    private float lyricDownY = 0f;
    private boolean lyricLongHoldFired = false;
    private final Runnable lyricDeleteHoldTask = () -> {
        lyricLongHoldFired = true;
        promptDeleteCurrentLyric();
    };
    String loadedTrackPath = "";
    // Main-thread generation token prevents stale background track results from repainting a newer track.
    private static final int REQ_PICK_MANUAL_COVER = 4124;
    private String pendingManualCoverPath = "";
    private TextView pendingManualCoverStatus;
    long trackGeneration = 0L;
    long displayCoverGeneration = 0L;
    boolean uiCombatModeCached = false;
    boolean uiAnimationsEnabledCached = true;
    Runnable pendingAtAutoDeployRunnable;
    String lastAutoDeployedTrackPath = "";
    private Runnable pendingResumeSpinRunnable;
    private final com.lclsound.player.ui.ResumeAnimationCoordinator animCoordinator = new com.lclsound.player.ui.ResumeAnimationCoordinator();
    final com.lclsound.player.ui.SettingsDrawerController settingsController = new com.lclsound.player.ui.SettingsDrawerController();
    final com.lclsound.player.ui.LyricsController lyricsController = new com.lclsound.player.ui.LyricsController();
    private final com.lclsound.player.ui.PlaylistDrawerController playlistController = new com.lclsound.player.ui.PlaylistDrawerController();
    boolean uiRuntimeFlagsInitialized = false;
    MetadataHelper.TrackMeta currentMeta = null;
    String currentDisplayCoverSource = null;
    private String lastEggQuoteIdentity = null;
    int svcRepeatCount = 1;
    int svcTrackStartSeq = 0;
    int svcQueueSwitchSeq = 0;
    private int lastConsumedQueueSwitchSeq = 0;
    String currentEggQuoteText = "";
    TextView eggQuoteView;
    int lastLyricIndex = -2;
    private android.animation.ValueAnimator lyricScrollAnimator;
    long lyricManualScrollCooldownUntilMs = 0L;
    Runnable lyricExpandSyncRunnable;
    AppUpdateManager.UpdateInfo cachedUpdateInfo;
    boolean updateTrioArmed = false;
    boolean updateCheckingUi = false;
    String updateBaseVerName = BuildConfig.VERSION_NAME;
    TextView updateVerTitleView;
    TextView updateNewBadgeView;
    ImageView updateBadgeImgView;
    TextView updateBadgeLabelView;
    private android.animation.ObjectAnimator updateBadgePulseAnimator;
    int lastUiTimeCurSec = -1;
    int lastUiTimeDurSec = -1;
    int lastUiSeekProg = -1;
    int lastUiSyncRatioTenths = -1;

    BroadcastReceiver stateReceiver;
    BroadcastReceiver storageReceiver;

    final Handler uiHandler = new Handler(android.os.Looper.getMainLooper());
    private static final android.view.animation.DecelerateInterpolator LYRIC_SCROLL_INTERP =
            new android.view.animation.DecelerateInterpolator(2.2f);
    private static final android.view.animation.DecelerateInterpolator LYRIC_WAVE_INTERP =
            new android.view.animation.DecelerateInterpolator(2.0f);

    private final Runnable uiTicker = new Runnable() {
        @Override public void run() {
            syncProgressAndLyrics();
            uiHandler.postDelayed(this, svcPlaying ? 350L : 900L);
        }
    };

    static final class PlaylistRow {
        final int queueIndex;
        final String path;
        final String title;
        final String artist;
        final String album;
        final String searchBlob;
        PlaylistRow(int queueIndex, String path, String title, String artist, String album, String fileName) {
            this.queueIndex = queueIndex;
            this.path = path;
            this.title = title == null ? "" : title;
            this.artist = artist == null ? "" : artist;
            this.album = album == null ? "" : album;
            this.searchBlob = (this.title + " " + this.artist + " " + this.album + " "
                    + (fileName == null ? "" : fileName)).toLowerCase(Locale.ROOT);
        }
    }

    private PlayerCommandBridge playerCommandBridge;
    private ExternalAudioIntentHandler externalAudioIntentHandler;

    PlayerCommandBridge bridge() {
        if (playerCommandBridge == null) {
            playerCommandBridge = new PlayerCommandBridge(this);
        }
        return playerCommandBridge;
    }

    private ExternalAudioIntentHandler externalAudioHandler() {
        if (externalAudioIntentHandler == null) {
            externalAudioIntentHandler = new ExternalAudioIntentHandler(MainActivityHosts.externalAudioHost(this));
        }
        return externalAudioIntentHandler;
    }

    boolean sendPlayerCmd(Intent intent) {
        return bridge().sendPlayerCmd(intent);
    }

    private void sendPlayerAction(String action) {
        bridge().sendPlayerAction(action);
    }

    private void requestPlayerState(boolean includeQueue) {
        bridge().requestPlayerState(includeQueue);
    }

    private void requestPlayerState(boolean includeQueue, boolean fromForeground) {
        bridge().requestPlayerState(includeQueue, fromForeground);
    }

    int getSvcPosition() {
        return bridge().getEstimatedPositionMs(svcPlaying, svcPositionMs, svcDurationMs, svcStateElapsedMs);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleExternalAudioIntent(intent);
    }

    private boolean handleExternalAudioIntent(Intent intent) {
        return externalAudioHandler().handle(intent);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ZhConverter.setEnabled(PlaybackPrefs.isSimplifiedChinese(this));
        scanCacheStore = new ScanCacheStore(this);
        scanExecutor.submit(() -> {
            java.util.Map<String, ScanCacheStore.CacheEntry> loaded = scanCacheStore.loadAll();
            if (!loaded.isEmpty() && !activityDestroyed) {
                cachedTrackMeta.putAll(loaded);
                runOnUiThread(() -> {
                    if (!activityDestroyed && !svcQueue.isEmpty()) rebuildPlaylistRowsFromProxy();
                });
            }
        });
        currentUiTheme = PlaybackPrefs.getUiTheme(this);
        applyOrientationPreference();
        buildUi();
        applySystemBarsPreference();
        applyOrientationLayout(getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT);
        applyUiTheme();
        recordUpgradeEventIfNeeded();
        preloadLastTrackFrame();

        MainActivityReceivers.registerStateReceiver(this);

        // Send initial state/resume command only after stateReceiver is registered
        // so an immediate :playback reply is never dropped on cold UI recreate.
        Intent serviceIntent = new Intent(this, PlayerService.class);
        if (PlaybackPrefs.isAutoResume(this)) {
            serviceIntent.setAction(PlayerService.ACTION_AUTO_RESUME);
        } else {
            serviceIntent.setAction(PlayerService.ACTION_REQUEST_STATE);
            serviceIntent.putExtra("includeQueue", true);
        }
        if (!handleExternalAudioIntent(getIntent())) {
            sendPlayerCmd(serviceIntent);
        }

        MainActivityReceivers.registerSecondaryReceivers(this);

        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
            }, REQ_STORAGE);
        } else {
            restoreLastFolderAndScan();
        }
    }

    private void buildUi() {
        rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(EvaThemeViews.COLOR_BG_OLED);
        if (Build.VERSION.SDK_INT >= 20) {
            rootFrame.setOnApplyWindowInsetsListener((v, insets) -> {
                int it, ib, il, ir;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets sys = insets.getInsets(
                            android.view.WindowInsets.Type.systemBars()
                                    | android.view.WindowInsets.Type.displayCutout());
                    it = sys.top;
                    ib = sys.bottom;
                    il = sys.left;
                    ir = sys.right;
                } else {
                    it = insets.getSystemWindowInsetTop();
                    ib = insets.getSystemWindowInsetBottom();
                    il = insets.getSystemWindowInsetLeft();
                    ir = insets.getSystemWindowInsetRight();
                    if (Build.VERSION.SDK_INT >= 21 && ib > dp(96)) {
                        ib = insets.getStableInsetBottom();
                    }
                    if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                        android.view.DisplayCutout dc = insets.getDisplayCutout();
                        it = Math.max(it, dc.getSafeInsetTop());
                        ib = Math.max(ib, dc.getSafeInsetBottom());
                        il = Math.max(il, dc.getSafeInsetLeft());
                        ir = Math.max(ir, dc.getSafeInsetRight());
                    }
                }
                if (it == 0 && PlaybackPrefs.isShowStatusBar(MainActivity.this)) {
                    it = getStatusBarHeightFallback();
                }
                if (hudBg != null) hudBg.setSafeInsets(it, ib, il, ir);
                if (discView != null) discView.setSafeInsets(it, ib, il, ir);
                if (hudLayer != null) hudLayer.setPadding(il, it, ir, ib);
                if (playlistOverlay != null) playlistOverlay.setPadding(il, it, ir, ib);
                if (settingsOverlay != null) settingsOverlay.setPadding(il, it, ir, ib);
                return insets;
            });
        }

        // 1. Pure OLED Black MAGI HUD Background (cached honeycomb + scanlines + hazard stripes)
        hudBg = new MagiHudBackgroundView(this);
        rootFrame.addView(hudBg, new FrameLayout.LayoutParams(-1, -1));

        // 2. 100% True-Circle LCL Synchronization Turntable
        discView = new LclSyncTurntableView(this);
        discView.setAtFieldStyle(PlaybackPrefs.getAtFieldStyle(this));
        discView.setAtFieldInteractionListener(new LclSyncTurntableView.AtFieldInteractionListener() {
            @Override
            public void onAtFieldHandoff() {
                if (isPortraitUi && !portraitLyricsExpanded) {
                    setPortraitLyricsExpanded(true);
                }
            }
            @Override
            public void onAtFieldDeployPerf(int frames, long totalMs, long avgFrameMs, long maxFrameMs) {
                long avgFps = avgFrameMs > 0 ? Math.round(1000.0 / avgFrameMs) : 0L;
                PlaybackPrefs.appendLifecycleLog(MainActivity.this, "ATField",
                        "deploy frames=" + frames + " totalMs=" + totalMs
                                + " avgFrameMs=" + avgFrameMs + " avgFps=" + avgFps
                                + " maxFrameMs=" + maxFrameMs
                                + " carLite=" + PlaybackPrefs.isCarLiteMode(MainActivity.this));
            }
            @Override
            public void onAtFieldAutoDeployPerf(int frames, long totalMs, long maxDtMs, boolean carLite) {
                PlaybackPrefs.appendLifecycleLog(MainActivity.this, "ATField",
                        "autoDeploy frames=" + frames + " totalMs=" + totalMs
                                + " maxDtMs=" + maxDtMs + " carLite=" + carLite);
            }
            @Override
            public void onAtFieldChargeComplete() {
                if (discTapZone != null) {
                    discTapZone.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                }
            }
        });
        rootFrame.addView(discView, new FrameLayout.LayoutParams(-1, -1));

        discAnimator = ObjectAnimator.ofFloat(discView, "discRotation", 0f, 360f);
        discAnimator.setDuration(18000);
        discAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        discAnimator.setInterpolator(new LinearInterpolator());

        // 3. Proportional MAGI HUD Layer
        hudLayer = new ProportionalHudLayer(this);
        hudLayer.setLayoutModeListener((portraitMode, narrowDockMode, compactSplitMode, ultraShortMode) -> {
            boolean modeChanged = (portraitMode != isPortraitUi)
                    || (narrowDockMode != isNarrowDockUi)
                    || (compactSplitMode != isCompactSplitUi)
                    || (ultraShortMode != isUltraShortSplitUi);
            if (!modeChanged) return;
            isCompactSplitUi = compactSplitMode;
            isUltraShortSplitUi = ultraShortMode;
            isNarrowDockUi = narrowDockMode;
            if (portraitMode != isPortraitUi) {
                applyOrientationLayout(portraitMode);
            } else {
                applyDockLayout(narrowDockMode);
                applyCombatAndEmergencyState();
            }
        });
        rootFrame.addView(hudLayer, new FrameLayout.LayoutParams(-1, -1));

        // Top-Right Settings Gear Badge + Asuka NERV Logo (both open Settings)
        btnGear = new Button(this);
        btnGear.setText("⚙");
        btnGear.setTextColor(EvaThemeViews.COLOR_AMBER);
        btnGear.setTextSize(14);
        btnGear.setPadding(0, 0, 0, 0);
        btnGear.setMinWidth(0);
        btnGear.setMinimumWidth(0);
        btnGear.setMinHeight(0);
        btnGear.setMinimumHeight(0);
        btnGear.setBackground(EvaThemeViews.makeCircularGlowButton(
                Color.rgb(22, 16, 40), EvaThemeViews.COLOR_PURPLE_DIM, dp(1)));
        btnGear.setOnClickListener(v -> openSettingsDrawer(nervLogoView != null ? nervLogoView : v));
        btnGear.setVisibility(View.GONE); // NERV logo is the sole settings entry (remove duplicate [SYS] button)
        hudLayer.addView(btnGear);

        nervLogoView = new ImageView(this);
        nervLogoView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        nervLogoView.setAlpha(0.90f);
        nervLogoView.setOnClickListener(v -> openSettingsDrawer(nervLogoView));
        updateNervBadgeDrawable();
        hudLayer.addView(nervLogoView);

        // --- Middle Column (V294: extracted to MidInfoPanelBuilder) ---
        MidInfoPanelBuilder.Result midRes = MidInfoPanelBuilder.build(new MidInfoPanelBuilder.Host() {
            @Override public Context getContext() { return MainActivity.this; }
            @Override public int dp(int v) { return MainActivity.this.dp(v); }
            @Override public int dp(float v) { return MainActivity.this.dp(v); }
            @Override public float hudText(float baseSp) { return MainActivity.this.hudText(baseSp); }
            @Override public TextView makeTelemetryPill(String text, int strokeColor, int bgColor) {
                return MainActivity.this.makeTelemetryPill(text, strokeColor, bgColor);
            }
            @Override public void onMainFavClicked() {
                if (loadedTrackPath == null || loadedTrackPath.isEmpty()) {
                    Toast.makeText(MainActivity.this, ZhConverter.tr("當前無輸出曲目"), Toast.LENGTH_SHORT).show();
                    return;
                }
                toggleFavoritePath(loadedTrackPath);
            }
            @Override public void onSleepMiniBadgeClicked(View anchor) {
                openSettingsDrawer(nervLogoView != null ? nervLogoView : anchor);
            }
        });
        midCol = midRes.midCol;
        trackTitleView = midRes.trackTitleView;
        trackSubView = midRes.trackSubView;
        specPillsRow = midRes.specPillsRow;
        specSampleView = midRes.specSampleView;
        specBitrateView = midRes.specBitrateView;
        specCodecView = midRes.specCodecView;
        specInlineView = midRes.specInlineView;
        lyricStatusRow = midRes.lyricStatusRow;
        lyricStatusView = midRes.lyricStatusView;
        mainFavBtn = midRes.mainFavBtn;
        eggQuoteView = midRes.eggQuoteView;
        sleepMiniBadge = midRes.sleepMiniBadge;
        hudLayer.addView(midCol);

        // --- Right Column (V294: extracted to LyricsPanelBuilder) ---
        LyricsDialogBuilder.SearchBarResult sb = getLyricsDialogBuilder().buildSearchBar();
        searchBarRow = sb.searchBarRow;
        searchInput = sb.searchInput;
        btnRunSearch = sb.btnRunSearch;
        btnCloseSearch = sb.btnCloseSearch;
        applySearchBarTheme();
        LyricsPanelBuilder.Result lrRes = LyricsPanelBuilder.build(new LyricsPanelBuilder.Host() {
            @Override public Context getContext() { return MainActivity.this; }
            @Override public int dp(int v) { return MainActivity.this.dp(v); }
            @Override public float hudText(float baseSp) { return MainActivity.this.hudText(baseSp); }
            @Override public void onLyricTouchDown(float x, float y) {
                lyricDownX = x;
                lyricDownY = y;
                lyricLongHoldFired = false;
                uiHandler.removeCallbacks(lyricDeleteHoldTask);
                uiHandler.postDelayed(lyricDeleteHoldTask, 2000L);
            }
            @Override public void onLyricTouchMovePastSlop() {
                uiHandler.removeCallbacks(lyricDeleteHoldTask);
                lyricManualScrollCooldownUntilMs = android.os.SystemClock.uptimeMillis() + 2800L;
                if (lyricScrollAnimator != null && lyricScrollAnimator.isRunning()) {
                    lyricScrollAnimator.cancel();
                }
            }
            @Override public boolean consumeLyricLongHoldFired() {
                if (lyricLongHoldFired) {
                    lyricLongHoldFired = false;
                    return true;
                }
                return false;
            }
            @Override public void onLyricTouchUpOrCancel() { uiHandler.removeCallbacks(lyricDeleteHoldTask); }
            @Override public void updateLyricScrollSpacers() { MainActivity.this.updateLyricScrollSpacers(); }
            @Override public void onLyricRowsClicked() {
                if (isPortraitUi && portraitLyricsExpanded) {
                    setPortraitLyricsExpanded(false);
                }
            }
            @Override public void onRightPanelPageChanged(int page) {
                applyRightPanelPage(page);
            }
        }, searchBarRow);
        LinearLayout rightCol = lrRes.rightCol;
        lyricScroll = lrRes.lyricScroll;
        lyricRows = lrRes.lyricRows;
        lyricRowsGravity = lrRes.lyricRowsGravity;
        combatMiniTitleView = lrRes.combatMiniTitleView;
        syncRatioView = lrRes.syncRatioView;
        View.OnClickListener exitCombatBadgeClick = v -> {
            if (!PlaybackPrefs.isCombatMode(MainActivity.this)) return;
            PlaybackPrefs.setCombatMode(MainActivity.this, false);
            applyCombatAndEmergencyState();
            recenterActiveLyric(true);
            Toast.makeText(MainActivity.this,
                    ZhConverter.tr(PlaybackPrefs.isImmersiveMusicMode(MainActivity.this)
                            ? "沉浸模式 // 標準" : "MODE: NORMAL // 標準 MAGI 視圖"),
                    Toast.LENGTH_SHORT).show();
        };
        if (syncRatioView != null) {
            syncRatioView.setClickable(true);
            syncRatioView.setOnClickListener(exitCombatBadgeClick);
        }
        if (combatMiniTitleView != null) {
            combatMiniTitleView.setClickable(true);
            combatMiniTitleView.setOnClickListener(exitCombatBadgeClick);
        }
        inlinePlaylistView = lrRes.inlinePlaylistView;
        if (lrRes.inlinePlaylistView != null) {
            final android.widget.ListView inlineList = lrRes.inlinePlaylistView;
            inlinePlaylistAdapter = new InlinePlaylistAdapter();
            inlineList.setAdapter(inlinePlaylistAdapter);
            inlineList.setOnTouchListener((v, ev) -> {
                int act = ev.getActionMasked();
                if (act == android.view.MotionEvent.ACTION_DOWN || act == android.view.MotionEvent.ACTION_MOVE) {
                    inlineUserTouching = true;
                    inlineProgrammaticScroll = false;
                    inlineLastUserScrollMs = android.os.SystemClock.uptimeMillis();
                } else if (act == android.view.MotionEvent.ACTION_UP || act == android.view.MotionEvent.ACTION_CANCEL) {
                    inlineUserTouching = false;
                    inlineLastUserScrollMs = android.os.SystemClock.uptimeMillis();
                }
                return false;
            });
            inlineList.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
                @Override public void onScrollStateChanged(android.widget.AbsListView view, int scrollState) {
                    long now = android.os.SystemClock.uptimeMillis();
                    if (scrollState == SCROLL_STATE_TOUCH_SCROLL) {
                        inlineUserTouching = true;
                        inlineProgrammaticScroll = false;
                        inlineLastUserScrollMs = now;
                    } else if (scrollState == SCROLL_STATE_FLING) {
                        if (!inlineProgrammaticScroll && now > inlineProgrammaticUntilMs) {
                            inlineLastUserScrollMs = now;
                        }
                    } else if (scrollState == SCROLL_STATE_IDLE) {
                        inlineUserTouching = false;
                        if (inlineProgrammaticScroll || now <= inlineProgrammaticUntilMs) {
                            inlineProgrammaticScroll = false;
                        } else {
                            inlineLastUserScrollMs = now;
                        }
                    }
                }
                @Override public void onScroll(android.widget.AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
                    if (inlineUserTouching) {
                        inlineLastUserScrollMs = android.os.SystemClock.uptimeMillis();
                    }
                }
            });
            inlineList.setOnItemClickListener((parent, view, position, id) -> {
                if (position < 0 || position >= inlineActiveRows.size()) return;
                PlaylistRow row = inlineActiveRows.get(position);
                if (row == null) return;
                Intent pi = new Intent(MainActivity.this, PlayerService.class);
                if (!"main".equals(inlineActiveSource) && !inlineActivePaths.isEmpty()) {
                    pi.setAction(PlayerService.ACTION_PLAY_TEMP_LIST);
                    pi.putExtra("source", inlineActiveSource);
                    pi.putStringArrayListExtra("paths", new ArrayList<>(inlineActivePaths));
                    pi.putExtra("index", position);
                } else {
                    pi.setAction(PlayerService.ACTION_PLAY_QUEUE_INDEX);
                    pi.putExtra("index", row.queueIndex);
                }
                inlinePendingPath = row.path != null ? row.path : "";
                uiHandler.removeCallbacks(clearInlinePendingTask);
                if (!inlinePendingPath.isEmpty()) {
                    uiHandler.postDelayed(clearInlinePendingTask, 1800L);
                }
                if (inlinePlaylistAdapter != null) inlinePlaylistAdapter.notifyDataSetChanged();
                if (!inlinePendingPath.isEmpty()) {
                    inlineLastAutoScrollPath = inlinePendingPath;
                    smoothScrollAndAnimateInlineCurrent(inlinePendingPath, true);
                }
                sendPlayerCmd(pi);
            });
        }
        midPanelRef = midCol;
        hudLayer.addView(rightCol);
        final LyricsPanelBuilder.Result finalLrRes = lrRes;
        final float midSwipeSlop = Math.max(android.view.ViewConfiguration.get(this).getScaledTouchSlop() * 2f, dp(44));
        final float[] midDown = new float[2];
        final boolean[] midSwiped = {false};
        midCol.setOnTouchListener((v, ev) -> {
            int act = ev.getActionMasked();
            if (act == android.view.MotionEvent.ACTION_DOWN) {
                midDown[0] = ev.getX();
                midDown[1] = ev.getY();
                midSwiped[0] = false;
                return true;
            } else if (act == android.view.MotionEvent.ACTION_MOVE && !midSwiped[0]) {
                float dx = ev.getX() - midDown[0];
                float dy = ev.getY() - midDown[1];
                if (Math.abs(dx) > midSwipeSlop && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                    midSwiped[0] = true;
                    int next = (PlaybackPrefs.getRightPanelPage(MainActivity.this) == 0) ? 1 : 0;
                    PlaybackPrefs.setRightPanelPage(MainActivity.this, next);
                    LyricsPanelBuilder.applyVisibility(finalLrRes, next);
                    applyRightPanelPage(next);
                    return true;
                }
            }
            return false;
        });
        applyRightPanelPage(PlaybackPrefs.getRightPanelPage(this));

        discTapZone = DiscTapZoneHelper.create(new DiscTapZoneHelper.Host() {
            @Override public Context getUiContext() { return MainActivity.this; }
            @Override public boolean isPortraitUi() { return isPortraitUi; }
            @Override public LclSyncTurntableView discView() { return discView; }
            @Override public void onTogglePortraitLyrics() { setPortraitLyricsExpanded(!portraitLyricsExpanded); }
            @Override public void onTogglePlay() { sendPlayerAction(PlayerService.ACTION_TOGGLE); }
            @Override public void onPrevTrack() { sendPlayerAction(PlayerService.ACTION_PREV); }
            @Override public void onNextTrack() { sendPlayerAction(PlayerService.ACTION_NEXT); }
            @Override public void onDiscSwipe(float dirX, float dirY, boolean isNext) {
                if (discView != null && PlaybackPrefs.isAnimationsEnabled(MainActivity.this)) {
                    discView.triggerDiscSwipeTransition(dirX, dirY);
                }
                sendPlayerAction(isNext ? PlayerService.ACTION_NEXT : PlayerService.ACTION_PREV);
            }
            @Override public boolean isImmersiveMode() { return PlaybackPrefs.isImmersiveMusicMode(MainActivity.this); }
            @Override public void onExitImmersiveMode() {
                PlaybackPrefs.setImmersiveMusicMode(MainActivity.this, false);
                if (PlaybackPrefs.isCombatMode(MainActivity.this)) {
                    PlaybackPrefs.setCombatMode(MainActivity.this, false);
                    applyCombatAndEmergencyState();
                }
                applyImmersiveMusicMode();
                recenterActiveLyric(true);
                Toast.makeText(MainActivity.this, ZhConverter.tr("MODE: NORMAL // 已返回通常待機"), Toast.LENGTH_SHORT).show();
            }
            @Override public void onToggleCombatFromImmersive() {
                toggleCombatFromImmersive();
            }
        });
        hudLayer.addView(discTapZone);


        // --- Bottom Bar (V294: extracted to BottomDockBarBuilder) ---
        BottomDockBarBuilder.Result dockRes = BottomDockBarBuilder.build(new BottomDockBarBuilder.Host() {
            @Override public Context getContext() { return MainActivity.this; }
            @Override public int dp(int v) { return MainActivity.this.dp(v); }
            @Override public Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click) {
                return MainActivity.this.makeHexPillButton(text, fillColor, strokeColor, click);
            }
            @Override public void applyEvaSeekBarStyle(SeekBar bar) { MainActivity.this.applyEvaSeekBarStyle(bar); }
            @Override public void onSeekProgressChanged(int progress, boolean fromUser) {
                if (fromUser && svcDurationMs > 0) {
                    timeCurView.setText(formatMs((long) progress * svcDurationMs / 1000L));
                }
            }
            @Override public void onSeekStart() { isSeeking = true; }
            @Override public void onSeekStop(int progress) {
                isSeeking = false;
                if (svcDurationMs > 0) {
                    Intent sk = new Intent(MainActivity.this, PlayerService.class);
                    sk.setAction(PlayerService.ACTION_SEEK);
                    sk.putExtra("posMs", (int) ((long) progress * svcDurationMs / 1000L));
                    sendPlayerCmd(sk);
                }
            }
            @Override public void onToggleCombatMode() { toggleCombatMode(); }
            @Override public void onOpenFavorites() { openFavoritesDrawer(); }
            @Override public void onPrev() { sendPlayerAction(PlayerService.ACTION_PREV); }
            @Override public void onTogglePlay() { sendPlayerAction(PlayerService.ACTION_TOGGLE); }
            @Override public void onNext() { sendPlayerAction(PlayerService.ACTION_NEXT); }
            @Override public void onCycleMode() { sendPlayerAction(PlayerService.ACTION_CYCLE_MODE); }
            @Override public void onOpenPlaylist() { openPlaylistDrawer(); }
        });
        LinearLayout bottomBar = dockRes.bottomBar;
        bottomDockBar = bottomBar;
        applyImmersiveMusicMode();
        timeCurView = dockRes.timeCurView;
        seekBar = dockRes.seekBar;
        timeDurView = dockRes.timeDurView;
        ctrlRow = dockRes.ctrlRow;
        ctrlRow2 = dockRes.ctrlRow2;
        leftZone = dockRes.leftZone;
        centerZone = dockRes.centerZone;
        rightZone = dockRes.rightZone;
        btnCombat = dockRes.btnCombat;
        btnFavorites = dockRes.btnFavorites;
        btnPrev = dockRes.btnPrev;
        btnPlay = dockRes.btnPlay;
        btnNext = dockRes.btnNext;
        btnMode = dockRes.btnMode;
        btnPlaylist = dockRes.btnPlaylist;
        hudLayer.addView(bottomBar);
        hudLayer.bindRegions(btnGear, nervLogoView, midCol, rightCol, bottomBar, discTapZone);
        hudLayer.bindHudBackground(hudBg);
        hudLayer.bindPlayButton(btnPlay);

        // --- Left Slide-over Folder Drawer (V292: extracted to FolderDrawerViewBuilder) ---
        FolderDrawerViewBuilder.Result fdResult = new FolderDrawerViewBuilder(new FolderDrawerViewBuilder.Host() {
            @Override public Context getContext() { return MainActivity.this; }
            @Override public int dp(int v) { return MainActivity.this.dp(v); }
            @Override public Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener) {
                return MainActivity.this.makeDrawerChamferButton(text, highlight, listener);
            }
            @Override public void setDrawerChamferHighlight(Button b, boolean highlight) {
                MainActivity.this.setDrawerChamferHighlight(b, highlight);
            }
            @Override public void addDrawerThemeRefresher(Runnable r) { drawerThemeRefreshers.add(r); }
            @Override public void refreshOptionGroup(Button[] btns, int selectedIdx) {
                MainActivity.this.refreshOptionGroup(btns, selectedIdx);
            }
            @Override public Drawable roundedBox(int color, int radiusPx) { return MainActivity.this.roundedBox(color, radiusPx); }
            @Override public Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click) {
                return MainActivity.this.makeHexPillButton(text, fillColor, strokeColor, click);
            }
            @Override public int getUnitBtnFillColor(int alpha) { return MainActivity.this.getUnitBtnFillColor(alpha); }
            @Override public int getUnitNeutralStrokeColor() { return MainActivity.this.getUnitNeutralStrokeColor(); }
            @Override public void closeDrawer() { MainActivity.this.closeDrawer(); }
            @Override public void navigateUp() { MainActivity.this.navigateUp(); }
            @Override public void runSongScan() { MainActivity.this.runSongScan(); }
            @Override public void appendCurrentFolder() { MainActivity.this.appendCurrentFolder(); }
            @Override public void confirmCurrentFolder() { MainActivity.this.confirmCurrentFolder(); }
            @Override public void onBrowserFilterChanged(String filterText) {
                browserFilterText = filterText;
                applyBrowserFilter();
            }
            @Override public void onBrowserItemClicked(int pos) { MainActivity.this.onBrowserItemClicked(pos); }
            @Override public void showToast(String message) { Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show(); }
        }).build();
        drawerOverlay = fdResult.drawerOverlay;
        drawerPanel = fdResult.drawerPanel;
        btnUpDir = fdResult.btnUpDir;
        breadcrumbView = fdResult.breadcrumbView;
        scanHudPanel = fdResult.scanHudPanel;
        scanAccentBar = fdResult.scanAccentBar;
        scanPulseDot = fdResult.scanPulseDot;
        scanTitleView = fdResult.scanTitleView;
        scanCountView = fdResult.scanCountView;
        storageStatusView = fdResult.storageStatusView;
        browserSearchInput = fdResult.browserSearchInput;
        browserClearFilterBtn = fdResult.browserClearFilterBtn;
        adapter = new BrowserAdapter();
        fdResult.listView.setAdapter(adapter);
        libPage = drawerPanel;

        // --- Right Slide-over Playlist Drawer (V240: extracted to PlaylistDrawerViewBuilder) ---
        PlaylistDrawerViewBuilder.Result plResult = new PlaylistDrawerViewBuilder(new PlaylistDrawerViewBuilder.Host() {
            @Override public Context getContext() { return MainActivity.this; }
            @Override public int dp(int v) { return MainActivity.this.dp(v); }
            @Override public int dp(float v) { return MainActivity.this.dp(v); }
            @Override public float stText(float v) { return MainActivity.this.stText(v); }
            @Override public Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener) {
                return MainActivity.this.makeDrawerChamferButton(text, highlight, listener);
            }
            @Override public GradientDrawable roundedBox(int color, int radiusPx) {
                return MainActivity.this.roundedBox(color, radiusPx);
            }
            @Override public BaseAdapter createPlaylistAdapter() {
                playlistAdapter = new PlaylistAdapter();
                return playlistAdapter;
            }
            @Override public BaseAdapter createFavAdapter() {
                favAdapter = new FavAdapter();
                return favAdapter;
            }
            @Override public boolean isPortraitUi() { return isPortraitUi; }
            @Override public boolean isPlaylistClosing() { return playlistClosing; }
            @Override public void closePlaylistDrawer() { MainActivity.this.closePlaylistDrawer(); }
            @Override public void openSettingsDrawerFromDrawer() { openSettingsDrawer(null); }
            @Override public void switchDrawerTab(int tab) { MainActivity.this.switchDrawerTab(tab); }
            @Override public void scrollToCurrentInPlaylist() { MainActivity.this.scrollToCurrentInPlaylist(); }
            @Override public void scrollToCurrentInFavorites(boolean showToastIfMissing) {
                MainActivity.this.scrollToCurrentInFavorites(showToastIfMissing);
            }
            @Override public void confirmClearQueue() { MainActivity.this.confirmClearQueue(); }
            @Override public void confirmClearFavorites() { MainActivity.this.confirmClearFavorites(); }
            @Override public void toggleRecentFavMode() { MainActivity.this.toggleRecentFavMode(); }
            @Override public void toggleMostFavMode() { MainActivity.this.toggleMostFavMode(); }
            @Override public void playAllFavoritesFromCurrentTab() { MainActivity.this.playAllFavoritesFromCurrentTab(); }
            @Override public void handlePlaylistRowClick(int pos) { MainActivity.this.handlePlaylistRowClick(pos); }
            @Override public boolean handlePlaylistRowLongClick(int pos) { return MainActivity.this.handlePlaylistRowLongClick(pos); }
            @Override public void handleFavRowClick(int pos) { MainActivity.this.handleFavRowClick(pos); }
            @Override public boolean handleFavRowLongClick(int pos) { return MainActivity.this.handleFavRowLongClick(pos); }
            @Override public void applyPlaylistFilter(String query) { MainActivity.this.applyPlaylistFilter(query); }
            @Override public void applyFavFilter(String query) { MainActivity.this.applyFavFilter(query); }
        }, playlistController).build(libPage);
        playlistOverlay = plResult.playlistOverlay;
        plPanel = plResult.plPanel;
        tabQueueBtn = plResult.tabQueueBtn;
        tabFavBtn = plResult.tabFavBtn;
        tabLibBtn = plResult.tabLibBtn;
        drawerSourceBanner = plResult.drawerSourceBanner;
        queuePage = plResult.queuePage;
        playlistHeaderTitle = plResult.playlistHeaderTitle;
        playlistFilterInput = plResult.playlistFilterInput;
        playlistFilterCountView = plResult.playlistFilterCountView;
        playlistFilterClearBtn = plResult.playlistFilterClearBtn;
        playlistListView = plResult.playlistListView;
        favPage = plResult.favPage;
        favHeaderTitle = plResult.favHeaderTitle;
        btnRecentList = plResult.btnRecentList;
        btnMostList = plResult.btnMostList;
        btnClearFav = plResult.btnClearFav;
        favFilterInput = plResult.favFilterInput;
        favListView = plResult.favListView;
        rootFrame.addView(playlistOverlay, new FrameLayout.LayoutParams(-1, -1));


        // --- EVA NERV Settings Overlay ---
        settingsOverlay = buildSettingsOverlay();
        syncUiRefs();
        applyUiLanguage();
        rootFrame.addView(settingsOverlay, new FrameLayout.LayoutParams(-1, -1));

        setContentView(rootFrame);
        uiHandler.postDelayed(() -> scheduleSilentUpdateCheck(), 5000L);
    }

    void syncUiRefs() {
        MainActivityHosts.syncUiRefs(this);
    }

    void updateLyricScrollSpacers() {
        if (lyricScroll == null || lyricRows == null) return;
        int innerH = lyricScroll.getHeight() - lyricScroll.getPaddingTop() - lyricScroll.getPaddingBottom();
        if (innerH <= 0) return;
        boolean empty = currentLyrics.isEmpty();
        int targetGrav = empty ? Gravity.CENTER : (Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        if (lyricRowsGravity != targetGrav) {
            lyricRowsGravity = targetGrav;
            lyricRows.setGravity(targetGrav);
        }
        int padV = empty ? dp(isPortraitUi ? 10 : 16) : Math.max(dp(24), Math.round(innerH * 0.46f));
        int padL = isPortraitUi ? dp(8) : (empty ? dp(2) : dp(8));
        int padR = isPortraitUi ? dp(8) : dp(6);
        if (lyricRows.getPaddingTop() != padV || lyricRows.getPaddingBottom() != padV
                || lyricRows.getPaddingLeft() != padL || lyricRows.getPaddingRight() != padR) {
            lyricRows.setPadding(padL, padV, padR, padV);
            if (!empty) {
                recenterActiveLyric();
            }
        }
    }

    void updateLyricFadingEdge() {
        if (lyricScroll == null) return;
        int edgeDp = (isPortraitUi && portraitLyricsExpanded) ? 56 : 22;
        lyricScroll.setFadingEdgeLength(dp(edgeDp));
    }

    int computeLyricTargetScrollY(View target, int innerH) {
        float anchorFrac = (isPortraitUi && portraitLyricsExpanded) ? 0.40f : 0.48f;
        int raw = target.getTop() + target.getHeight() / 2 - Math.round(innerH * anchorFrac);
        int maxScroll = 0;
        if (lyricRows != null) {
            maxScroll = Math.max(0, lyricRows.getHeight() - innerH);
        }
        return Math.max(0, Math.min(maxScroll, raw));
    }

    void animateLyricScrollTo(int targetY, boolean forceImmediate) {
        if (lyricScroll == null) return;
        if (lyricScrollAnimator != null) {
            lyricScrollAnimator.cancel();
            lyricScrollAnimator = null;
        }
        int startY = lyricScroll.getScrollY();
        int delta = Math.abs(targetY - startY);
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        if (forceImmediate || !uiAnimationsEnabledCached || delta < dp(2)) {
            lyricScroll.scrollTo(0, targetY);
            return;
        }
        long minMs = BuildConfig.HAS_CAR_LITE_MODE ? 260L : 360L;
        long maxMs = BuildConfig.HAS_CAR_LITE_MODE ? 320L : 480L;
        long durMs = Math.max(minMs, Math.min(maxMs, minMs + (long) (delta * 0.42f)));
        lyricScrollAnimator = android.animation.ValueAnimator.ofInt(startY, targetY);
        lyricScrollAnimator.setDuration(durMs);
        lyricScrollAnimator.setInterpolator(LYRIC_SCROLL_INTERP);
        lyricScrollAnimator.addUpdateListener(anim -> {
            if (lyricScroll != null) {
                lyricScroll.scrollTo(0, (Integer) anim.getAnimatedValue());
            }
        });
        lyricScrollAnimator.start();
    }

    void triggerAppleLyricWave(int activeIdx, int scrollDeltaPx) {
        if (BuildConfig.HAS_CAR_LITE_MODE || lyricRows == null || !uiAnimationsEnabledCached) return;
        if (!isPortraitUi || !portraitLyricsExpanded || Math.abs(scrollDeltaPx) < dp(6)) return;
        float maxShift = Math.max(-dp(10), Math.min(dp(10), scrollDeltaPx * 0.18f));
        int count = lyricRows.getChildCount();
        int start = Math.max(0, activeIdx - 4);
        int end = Math.min(count - 1, activeIdx + 4);
        for (int i = start; i <= end; i++) {
            if (i == activeIdx) continue;
            View row = lyricRows.getChildAt(i);
            if (!(row instanceof TextView)) continue;
            int dist = Math.abs(i - activeIdx);
            float shift = maxShift * (1f - dist * 0.14f);
            long delayMs = dist * 24L;
            row.animate().cancel();
            row.setTranslationY(shift);
            row.animate().translationY(0f).setStartDelay(delayMs).setDuration(320L)
                    .setInterpolator(LYRIC_WAVE_INTERP).start();
        }
    }

    void recenterActiveLyric() {
        recenterActiveLyric(false);
    }

    void recenterActiveLyric(final boolean immediate) {
        if (lyricScroll == null || lyricRows == null || lastLyricIndex < 0
                || lastLyricIndex >= lyricRows.getChildCount()) return;
        final View target = lyricRows.getChildAt(lastLyricIndex);
        if (target == null) return;
        final Runnable scrollTask = () -> {
            if (lyricScroll == null || target.getParent() != lyricRows) return;
            int sh = lyricScroll.getHeight();
            if (sh <= 0) {
                lyricScroll.postDelayed(() -> {
                    if (lyricScroll == null || target.getParent() != lyricRows) return;
                    int sh2 = lyricScroll.getHeight();
                    if (sh2 <= 0) return;
                    int innerH2 = sh2 - lyricScroll.getPaddingTop() - lyricScroll.getPaddingBottom();
                    updateLyricScrollSpacers();
                    int targetY2 = computeLyricTargetScrollY(target, innerH2);
                    animateLyricScrollTo(targetY2, true);
                }, 90);
                return;
            }
            int pt = lyricScroll.getPaddingTop();
            int innerH = sh - pt - lyricScroll.getPaddingBottom();
            int targetY = computeLyricTargetScrollY(target, innerH);
            animateLyricScrollTo(targetY, immediate);
        };
        if (immediate) {
            lyricScroll.post(scrollTask);
        } else {
            lyricScroll.postDelayed(scrollTask, 80);
        }
    }

    private boolean berserkAlertShownThisSession = false;

    private void toggleCombatMode() {
        // V314 Plan A: bottom-left button enters Immersive Mode directly (no blocking dialog).
        if (!PlaybackPrefs.isImmersiveMusicMode(this)) {
            PlaybackPrefs.setImmersiveMusicMode(this, true);
            PlaybackPrefs.setCombatMode(this, false);
            applyImmersiveMusicMode();
            applyCombatAndEmergencyState();
            recenterActiveLyric(true);
            Toast.makeText(this,
                    ZhConverter.tr("沉浸模式已啟動（雙擊封面切換暴走／長按返回）"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        PlaybackPrefs.setImmersiveMusicMode(this, false);
        PlaybackPrefs.setCombatMode(this, false);
        applyCombatAndEmergencyState();
        applyImmersiveMusicMode();
        recenterActiveLyric(true);
        Toast.makeText(this,
                ZhConverter.tr("MODE: NORMAL // 標準 MAGI 視圖"),
                Toast.LENGTH_SHORT).show();
    }

    private void toggleCombatFromImmersive() {
        boolean nextCombat = !PlaybackPrefs.isCombatMode(this);
        PlaybackPrefs.setCombatMode(this, nextCombat);
        applyCombatAndEmergencyState();
        recenterActiveLyric(true);
        if (nextCombat) {
            boolean fullBanner = !berserkAlertShownThisSession;
            berserkAlertShownThisSession = true;
            showBerserkFlashOverlay(fullBanner);
            Toast.makeText(this,
                    ZhConverter.tr("暴走模式（點按狀態列或長按封面退出）"),
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this,
                    ZhConverter.tr("沉浸模式 // 標準"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showBerserkFlashOverlay(final boolean fullBanner) {
        if (activityDestroyed || !(getWindow() != null && getWindow().getDecorView() instanceof ViewGroup)) return;
        final ViewGroup root = (ViewGroup) getWindow().getDecorView();
        final FrameLayout flash = new FrameLayout(this);
        flash.setClickable(true);
        flash.setBackgroundColor(fullBanner ? Color.argb(175, 42, 0, 4) : Color.argb(105, 180, 12, 18));
        if (fullBanner) {
            EvaEmergencyAlertBackdropView backdrop = new EvaEmergencyAlertBackdropView(this, true);
            flash.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(dp(22), dp(14), dp(22), dp(14));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(Color.argb(220, 26, 4, 8));
            bg.setStroke(dp(2), EvaThemeViews.COLOR_EMERGENCY_RED);
            bg.setCornerRadius(dp(6));
            card.setBackground(bg);

            TextView code = new TextView(this);
            code.setText("EMERGENCY // BERSERK-01");
            code.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
            code.setTextSize(stText(13f));
            code.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            code.setGravity(Gravity.CENTER);
            card.addView(code);

            TextView sub = new TextView(this);
            sub.setText(ZhConverter.tr("暴走模式已同步啟動"));
            sub.setTextColor(Color.rgb(255, 224, 196));
            sub.setTextSize(stText(16f));
            sub.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, dp(4), 0, 0);
            card.addView(sub);

            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
            flash.addView(card, clp);
        }
        root.addView(flash, new ViewGroup.LayoutParams(-1, -1));
        final Runnable dismiss = () -> {
            flash.animate().cancel();
            if (flash.getParent() instanceof ViewGroup) {
                ((ViewGroup) flash.getParent()).removeView(flash);
            }
        };
        flash.setOnClickListener(v -> dismiss.run());
        flash.setAlpha(0f);
        long holdMs = fullBanner ? 1150L : 260L;
        long fadeOutMs = fullBanner ? 260L : 220L;
        flash.animate().alpha(1f).setDuration(fullBanner ? 140L : 90L).withEndAction(() ->
                flash.postDelayed(() ->
                        flash.animate().alpha(0f).setDuration(fadeOutMs).withEndAction(dismiss).start(),
                        holdMs)
        ).start();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        final boolean portrait = newConfig.orientation == Configuration.ORIENTATION_PORTRAIT;
        final int estW = newConfig.screenWidthDp > 0
                ? dp(newConfig.screenWidthDp)
                : getResources().getDisplayMetrics().widthPixels;
        if (discView != null) discView.resetAtField();
        applyOrientationLayout(portrait, estW);
        applyImmersiveMusicMode();
        if (hudBg != null) {
            boolean showListNow = (PlaybackPrefs.getRightPanelPage(this) == 1);
            boolean combatHideNow = PlaybackPrefs.isCombatMode(this) && !portrait;
            hudBg.setHideMidDivider(showListNow || combatHideNow);
        }
        applySystemBarsPreference();
        if (rootFrame != null) {
            rootFrame.post(() -> {
                int realW = rootFrame.getWidth();
                if (realW > 0) {
                    applyOrientationLayout(isPortraitUi, realW);
                } else {
                    updateOverlayPanelWidths(isPortraitUi, 0);
                }
                if (settingsPanel != null && settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE) {
                    settingsPanel.animate().cancel();
                    settingsPanel.setTranslationX(0f);
                }
                if (plPanel != null && playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE) {
                    plPanel.animate().cancel();
                    plPanel.setTranslationX(0f);
                }
            });
        }
        if (emergencyOverlay != null) {
            if (Build.VERSION.SDK_INT >= 20) emergencyOverlay.requestApplyInsets();
            emergencyOverlay.post(this::updateEmergencyCardLayout);
        }
        DeadSeaScrollsDialog.onOrientationChanged(this, isPortraitUi);
        recenterActiveLyric();
    }

    void applyOrientationPreference() {
        int mode = PlaybackPrefs.getOrientationMode(this);
        if (mode == 1) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        } else if (mode == 2) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
        }
    }

    void detachFromParent(View v) {
        if (v != null && v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
    }

    private void applyDockLayout(boolean narrowDock) {
        DockLayoutHelper.apply(uiRefs, MainActivityHosts.dockLayoutHost(this), narrowDock);
    }

    private void applyOrientationLayout(boolean portrait) {
        applyOrientationLayout(portrait, 0);
    }

    private void applyOrientationLayout(boolean portrait, int widthOverridePx) {
        isPortraitUi = portrait;
        if (discTapZone != null) {
            discTapZone.setContentDescription(ZhConverter.tr(
                    PlaybackPrefs.isImmersiveMusicMode(this)
                            ? "單擊播放／暫停，雙擊切換暴走模式，長按返回通常待機"
                            : (isPortraitUi ? "輕點啟動 AT 力場，按住展開全屏歌詞"
                                            : "點擊切換播放或暫停")));
        }
        if (!portrait && portraitLyricsExpanded) {
            setPortraitLyricsExpanded(false);
        }
        if (ctrlRow == null || ctrlRow2 == null) return;

        if (eggQuoteView != null) {
            detachFromParent(eggQuoteView);
            if (portrait && midCol != null) {
                eggQuoteView.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams pEqLp = new LinearLayout.LayoutParams(-1, -2);
                pEqLp.topMargin = dp(4);
                pEqLp.leftMargin = dp(12);
                pEqLp.rightMargin = dp(12);
                midCol.addView(eggQuoteView, pEqLp);
            } else if (!portrait && lyricStatusRow != null) {
                eggQuoteView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams lEqLp = new LinearLayout.LayoutParams(-2, -2);
                lEqLp.gravity = Gravity.CENTER_VERTICAL;
                lEqLp.leftMargin = dp(6);
                int insertIdx = Math.min(2, lyricStatusRow.getChildCount());
                lyricStatusRow.addView(eggQuoteView, insertIdx, lEqLp);
            }
            eggQuoteView.setSelected(true);
        }

        int curW = widthOverridePx > 0
                ? widthOverridePx
                : ((rootFrame != null && rootFrame.getWidth() > 0)
                        ? rootFrame.getWidth()
                        : getResources().getDisplayMetrics().widthPixels);
        boolean narrowDock = portrait || curW < dp(560);
        applyDockLayout(narrowDock);

        if (hudLayer != null) {
            boolean combatNow = PlaybackPrefs.isCombatMode(this);
            hudLayer.setCombatExpanded(!portrait && combatNow);
            hudLayer.setPortraitCombatActive(portrait && combatNow);
        }
        applyCombatAndEmergencyState();
        if (trackTitleView != null) {
            trackTitleView.setTextSize(isCompactSplitUi ? (portrait ? 17f : 16.5f) : (portrait ? 21 : 24));
            trackTitleView.setSelected(true);
        }
        if (trackSubView != null) {
            trackSubView.setSelected(true);
        }
        if (lyricRows != null) {
            updateLyricScrollSpacers();
            refreshActiveLyricStyle();
        }
        updateOverlayPanelWidths(portrait, widthOverridePx);
    }

    private OrientationLayoutController orientationLayoutController;

    private OrientationLayoutController layoutController() {
        if (orientationLayoutController == null) {
            orientationLayoutController = new OrientationLayoutController(MainActivityHosts.orientationHost(this));
        }
        return orientationLayoutController;
    }

    void updateOverlayPanelWidths(boolean portrait) {
        layoutController().updateOverlayPanelWidths(portrait);
    }

    void updateOverlayPanelWidths(boolean portrait, int widthOverridePx) {
        layoutController().updateOverlayPanelWidths(portrait, widthOverridePx);
    }

    private void setPortraitLyricsExpanded(boolean expanded) {
        PortraitLyricsExpandHelper.setExpanded(uiRefs, MainActivityHosts.portraitLyricsHost(this), expanded);
    }

    @Override
    public void onBackPressed() {
        if (emergencyOverlay != null) {
            dismissEmergencyOverlay();
            return;
        }
        if (isPortraitUi && portraitLyricsExpanded) {
            setPortraitLyricsExpanded(false);
            return;
        }
        if (settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE) {
            closeSettingsDrawer();
            return;
        }
        if (playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE) {
            closePlaylistDrawer();
            return;
        }
        if (drawerOverlay != null && drawerOverlay.getVisibility() == View.VISIBLE) {
            closeDrawer();
            return;
        }
        if (searchBarRow != null && searchBarRow.getVisibility() == View.VISIBLE) {
            searchBarRow.setVisibility(View.GONE);
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applySystemBarsPreference();
    }

    void applyRightPanelPage(int page) {
        boolean showList = (page == 1);
        if (hudLayer != null) {
            hudLayer.setRightPanelListMode(showList);
        }
        if (midPanelRef != null) {
            if (showList) {
                midPanelRef.setVisibility(View.GONE);
            } else if (PlaybackPrefs.isCombatMode(this) || (isPortraitUi && portraitLyricsExpanded)) {
                midPanelRef.setVisibility(View.INVISIBLE);
            } else {
                midPanelRef.setVisibility(View.VISIBLE);
            }
        }
        if (hudBg != null) {
            boolean combatHide = PlaybackPrefs.isCombatMode(this) && !isPortraitUi;
            hudBg.setHideMidDivider(showList || combatHide);
        }
        if (showList && inlinePlaylistView != null) {
            if (inlinePlaylistAdapter == null) {
                inlinePlaylistAdapter = new InlinePlaylistAdapter();
            }
            if (inlinePlaylistView.getAdapter() != inlinePlaylistAdapter) {
                inlinePlaylistView.setAdapter(inlinePlaylistAdapter);
            }
            if (svcQueue != null && !svcQueue.isEmpty()) {
                refreshPlaylistData();
            }
            rebuildInlineActiveRows();
            inlinePlaylistAdapter.notifyDataSetChanged();
            inlinePlaylistView.requestLayout();
            int curPos = findCurrentInRows(inlineActiveRows);
            if (curPos >= 0) {
                scrollListViewToPosition(inlinePlaylistView, curPos);
            }
        } else if (!showList) {
            if (lyricScroll != null) {
                lyricScroll.post(() -> {
                    updateLyricScrollSpacers();
                    recenterActiveLyric(true);
                });
            }
        }
        if (hudLayer != null) {
            hudLayer.requestLayout();
        }
    }

    void applyImmersiveMusicMode() {
        boolean immersive = PlaybackPrefs.isImmersiveMusicMode(this);
        if (bottomDockBar != null) {
            bottomDockBar.setVisibility(immersive ? View.GONE : View.VISIBLE);
        }
        if (hudBg != null) {
            hudBg.setImmersiveMode(immersive);
        }
        if (discView != null) {
            discView.setImmersiveMode(immersive);
        }
        if (hudLayer != null) {
            hudLayer.requestLayout();
        }
    }

    void applySystemBarsPreference() {
        layoutController().applySystemBarsPreference();
    }

    android.graphics.drawable.Drawable makeThemeButtonBg(int fill, int stroke, float strokeDp) {
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) {
            int rs = PlaybackPrefs.getRingStyle(this);
            return EvaThemeViews.makeRingMatchedChipDrawable(rs, strokeDp > 1.2f, fill, stroke, dp(6), dp(strokeDp), getResources().getDisplayMetrics().density);
        }
        return new EvaThemeViews.FloatingDockGhostButtonDrawable(fill, stroke, dp(6), dp(strokeDp));
    }

    int getUnitAccentColor() {
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) return EvaThemeViews.COLOR_UNIT02_PRIMARY;
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) return EvaThemeViews.COLOR_UNIT00_PRIMARY;
        return EvaThemeViews.COLOR_GREEN;
    }

    int getUnitAccentStrokeColor() {
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) return EvaThemeViews.COLOR_UNIT02_PRIMARY;
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) return EvaThemeViews.COLOR_UNIT00_PRIMARY;
        return EvaThemeViews.COLOR_PURPLE;
    }

    int getUnitAccentSoftTextColor() {
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) return Color.rgb(255, 188, 178);
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) return Color.rgb(186, 230, 253);
        return Color.rgb(142, 238, 152);
    }

    int getUnitBtnFillColor(int alpha) {
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) return Color.argb(alpha, 32, 11, 14);
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) return Color.argb(alpha, 7, 22, 38);
        return Color.argb(alpha, 16, 13, 28);
    }

    int getUnitNeutralStrokeColor() {
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) return Color.argb(110, 200, 96, 86);
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) return Color.argb(106, 86, 168, 212);
        return Color.argb(102, 122, 108, 174);
    }

    void applySearchBarTheme() {
        int stroke = getUnitAccentStrokeColor();
        int dimStroke = Color.argb(185, Color.red(stroke), Color.green(stroke), Color.blue(stroke));
        int fill = getUnitBtnFillColor(195);
        int inputFill = currentUiTheme == EvaThemeViews.THEME_UNIT_02 ? Color.argb(225, 24, 10, 12)
                : (currentUiTheme == EvaThemeViews.THEME_UNIT_00 ? Color.argb(225, 6, 18, 32) : Color.argb(220, 18, 14, 34));
        if (searchInput != null) {
            searchInput.setBackground(roundedBox(inputFill, dp(6)));
        }
        if (playlistFilterInput != null) {
            playlistFilterInput.setBackground(roundedBox(inputFill, dp(6)));
        }
        if (favFilterInput != null) {
            favFilterInput.setBackground(roundedBox(inputFill, dp(6)));
        }
        if (browserSearchInput != null) {
            browserSearchInput.setBackground(roundedBox(inputFill, dp(4)));
        }
        if (browserClearFilterBtn != null) {
            browserClearFilterBtn.setBackground(makeThemeButtonBg(getUnitBtnFillColor(150), dimStroke, 1.1f));
        }
        if (btnRunSearch != null) {
            btnRunSearch.setBackground(makeThemeButtonBg(fill, stroke, 1.4f));
        }
        if (btnCloseSearch != null) {
            btnCloseSearch.setBackground(makeThemeButtonBg(getUnitBtnFillColor(170), dimStroke, 1.2f));
        }
        if (lyricRows != null) {
            View inlineBtn = lyricRows.findViewWithTag("inline_search_btn");
            if (inlineBtn != null) {
                inlineBtn.setBackground(makeThemeButtonBg(fill, stroke, 1.4f));
            }
        }
        if (btnRecentList != null) setDrawerChamferHighlight(btnRecentList, favViewMode == 1);
        if (btnMostList != null) setDrawerChamferHighlight(btnMostList, favViewMode == 2);
        if (btnViewLog != null) {
            int acc = getUnitAccentColor();
            btnViewLog.setTextColor(acc);
            btnViewLog.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    getUnitBtnFillColor(175),
                    Color.argb(215, Color.red(acc), Color.green(acc), Color.blue(acc)),
                    dp(6), dp(1.4f)));
        }
    }

    int getUnitLyricSweepColor(boolean combat) {
        if (combat) {
            return PlaybackPrefs.isNightMode(this) ? EvaThemeViews.COLOR_AMBER : EvaThemeViews.COLOR_EMERGENCY_RED;
        }
        if (PlaybackPrefs.isNightMode(this)) {
            return currentUiTheme == EvaThemeViews.THEME_UNIT_02 ? Color.rgb(232, 168, 73)
                    : (currentUiTheme == EvaThemeViews.THEME_UNIT_00 ? Color.rgb(125, 200, 232) : Color.rgb(124, 214, 120));
        }
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) return EvaThemeViews.COLOR_UNIT02_PRIMARY;
        if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) return EvaThemeViews.COLOR_UNIT00_PRIMARY;
        return EvaThemeViews.COLOR_GREEN;
    }

    void updateNervBadgeDrawable() {
        // V313: top-right NERV emblem & bitmap resources removed
        if (nervLogoView != null) nervLogoView.setVisibility(View.GONE);
    }

    void applyUiTheme() {
        ThemeApplier.apply(uiRefs, MainActivityHosts.themeApplierHost(this));
    }

    void applyUiLanguage() {
        boolean simp = PlaybackPrefs.isSimplifiedChinese(this);
        ZhConverter.setEnabled(simp);
        if (rootFrame != null) ZhConverter.applyToViewTree(rootFrame);
        if (lyricRows != null) {
            for (int i = 0; i < lyricRows.getChildCount(); i++) {
                View ch = lyricRows.getChildAt(i);
                if ("empty_lyrics_wrap".equals(ch.getTag())) {
                    ZhConverter.applyToViewTree(ch);
                }
            }
        }
        if (playlistOverlay != null) ZhConverter.applyToViewTree(playlistOverlay);
        if (settingsOverlay != null) ZhConverter.applyToViewTree(settingsOverlay);
        if (drawerOverlay != null) ZhConverter.applyToViewTree(drawerOverlay);
        if (emergencyOverlay != null) ZhConverter.applyToViewTree(emergencyOverlay);
        if (hudBg != null) hudBg.invalidate();
    }

    void applyCombatAndEmergencyState() {
        CombatStateApplier.apply(uiRefs, MainActivityHosts.combatStateHost(this));
    }

    void applyEvaSeekBarStyle(SeekBar bar) {
        boolean emergency = PlaybackPrefs.isCombatMode(this) || PlaybackPrefs.isEmergencyStripes(this);
        float dpF = getResources().getDisplayMetrics().density;
        int max = Math.max(1, bar.getMax());
        {
            EvaThemeViews.FloatingSlantSeekBarDrawable track;
            EvaThemeViews.FloatingSlantThumbDrawable thumb;
            if (currentUiTheme == EvaThemeViews.THEME_UNIT_02) {
                track = new EvaThemeViews.FloatingSlantSeekBarDrawable(emergency, dpF,
                        EvaThemeViews.COLOR_UNIT02_PRIMARY, EvaThemeViews.COLOR_UNIT02_SECONDARY, Color.argb(135, 58, 28, 30));
                thumb = new EvaThemeViews.FloatingSlantThumbDrawable(emergency, dpF, EvaThemeViews.COLOR_UNIT02_SECONDARY, false);
            } else if (currentUiTheme == EvaThemeViews.THEME_UNIT_00) {
                track = new EvaThemeViews.FloatingSlantSeekBarDrawable(emergency, dpF,
                        EvaThemeViews.COLOR_UNIT00_PRIMARY, EvaThemeViews.COLOR_UNIT00_SECONDARY, Color.argb(120, 28, 52, 76));
                thumb = new EvaThemeViews.FloatingSlantThumbDrawable(emergency, dpF, EvaThemeViews.COLOR_UNIT00_PRIMARY, true);
            } else {
                track = new EvaThemeViews.FloatingSlantSeekBarDrawable(emergency, dpF,
                        UiThemeSpec.UNIT_01.seekStart, UiThemeSpec.UNIT_01.seekEnd, Color.argb(128, 38, 28, 62));
                thumb = new EvaThemeViews.FloatingSlantThumbDrawable(emergency, dpF);
            }
            bar.setProgressDrawable(track);
            track.setLevel(Math.round(bar.getProgress() * 10000f / max));
            bar.setThumb(thumb);
            bar.setThumbOffset(dp(6));
        }
        if (Build.VERSION.SDK_INT >= 21) {
            bar.setSplitTrack(false);
            bar.setThumbTintList(null);
            bar.setProgressTintList(null);
            bar.setProgressBackgroundTintList(null);
        }
    }

    void switchDrawerTab(int tab) {
        activeDrawerTab = tab;
        playlistController.setActiveTab(tab);
        if (queuePage != null) queuePage.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        if (favPage != null) favPage.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        if (libPage != null) libPage.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        if (drawerSourceBanner != null) drawerSourceBanner.setVisibility((tab == 0 || tab == 1) ? View.VISIBLE : View.GONE);
        if (tabQueueBtn != null) {
            tabQueueBtn.setBackground(makeDrawerChamferBg(tab == 0));
            tabQueueBtn.setTextColor(tab == 0 ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        }
        if (tabFavBtn != null) {
            tabFavBtn.setBackground(makeDrawerChamferBg(tab == 1));
            tabFavBtn.setTextColor(tab == 1 ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        }
        if (tabLibBtn != null) {
            tabLibBtn.setBackground(makeDrawerChamferBg(tab == 2));
            tabLibBtn.setTextColor(tab == 2 ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        }
        applyUiLanguage();
        if (tab == 0) {
            refreshPlaylistData();
            scrollToCurrentInPlaylist();
        } else if (tab == 1) {
            refreshFavoritesData();
            scrollToCurrentInFavorites(false);
        } else {
            refreshBrowser();
        }
    }

    Drawable makeDrawerChamferBg(boolean accent) {
        int hiAcc = getUnitAccentColor();
        int fill = accent ? getUnitBtnFillColor(165) : Color.argb(115, 16, 15, 28);
        int stroke = accent
                ? Color.argb(215, Color.red(hiAcc), Color.green(hiAcc), Color.blue(hiAcc))
                : getUnitNeutralStrokeColor();
        float d = getResources().getDisplayMetrics().density;
        int ringStyle = PlaybackPrefs.getRingStyle(this);
        return EvaThemeViews.makeRingMatchedChipDrawable(ringStyle, accent, fill, stroke, dp(6), Math.max(1f, (accent ? 1.35f : 1.05f) * d), d);
    }

    void applyDrawerBackdropBlur(boolean active) {
        if (BuildConfig.HAS_CAR_LITE_MODE) return;
        if (drawerBackdropBlurred == active) return;
        drawerBackdropBlurred = active;
        if (Build.VERSION.SDK_INT >= 31) {
            android.graphics.RenderEffect fx = active
                    ? android.graphics.RenderEffect.createBlurEffect(18f, 18f, android.graphics.Shader.TileMode.CLAMP)
                    : null;
            if (hudBg != null) hudBg.setRenderEffect(fx);
            if (discView != null) discView.setRenderEffect(fx);
            if (hudLayer != null) hudLayer.setRenderEffect(fx);
        }
        // V190: Subtle spatial depth pullback (scale 0.965 + alpha 0.72) when drawer opens
        float tgtScale = active ? 0.965f : 1f;
        float tgtAlpha = active ? 0.72f : 1f;
        long dur = active ? 320L : 220L;
        for (View v : new View[]{discView, hudLayer}) {
            if (v == null) continue;
            v.animate().cancel();
            if (uiAnimationsEnabledCached) {
                v.animate().scaleX(tgtScale).scaleY(tgtScale).alpha(tgtAlpha)
                        .setDuration(dur)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(2.0f))
                        .start();
            } else {
                v.setScaleX(tgtScale);
                v.setScaleY(tgtScale);
                v.setAlpha(tgtAlpha);
            }
        }
    }

    void syncDrawerBackdropBlur() {
        boolean plVis = playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE && !playlistClosing;
        boolean setVis = settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE && !settingsClosing;
        applyDrawerBackdropBlur(plVis || setVis);
    }

    void refreshDrawerSourceBanner() {
        if (drawerSourceBanner == null) return;
        String src = svcActiveQueueSource == null ? "" : svcActiveQueueSource;
        String srcLabel;
        if ("favorites".equals(src)) srcLabel = "精選";
        else if ("recent".equals(src)) srcLabel = "最近";
        else if ("most".equals(src)) srcLabel = "常聽";
        else srcLabel = "";
        int acc = getUnitAccentColor();
        if (!srcLabel.isEmpty()) {
            drawerSourceBanner.setText(ZhConverter.tr(PlaylistDrawerController.formatSourceBanner(srcLabel)));
            drawerSourceBanner.setTextColor(Color.rgb(142, 238, 152));
            drawerSourceBanner.setBackground(EvaThemeViews.makeRingMatchedChipDrawable(
                    PlaybackPrefs.getRingStyle(this),
                    true, Color.argb(62, Color.red(acc), Color.green(acc), Color.blue(acc)),
                    Color.argb(145, Color.red(acc), Color.green(acc), Color.blue(acc)),
                    dp(5), dp(0.9f), getResources().getDisplayMetrics().density));
        } else {
            drawerSourceBanner.setText(ZhConverter.tr(PlaylistDrawerController.formatSourceBanner("")));
            drawerSourceBanner.setTextColor(Color.argb(190, 200, 208, 228));
            drawerSourceBanner.setBackground(EvaThemeViews.makeRingMatchedChipDrawable(
                    PlaybackPrefs.getRingStyle(this),
                    false, Color.argb(46, 16, 18, 30),
                    Color.argb(96, Color.red(acc), Color.green(acc), Color.blue(acc)),
                    dp(5), dp(0.8f), getResources().getDisplayMetrics().density));
        }
    }

    private void openUnifiedDrawer(int tab) {
        closeSettingsDrawerInstant();
        updateOverlayPanelWidths(isPortraitUi);
        refreshFavoriteIndicators();
        refreshDrawerSourceBanner();
        switchDrawerTab(tab);
        if (playlistOverlay == null) return;
        boolean wasVisible = playlistOverlay.getVisibility() == View.VISIBLE && !playlistClosing;
        playlistClosing = false;
        playlistOverlay.animate().cancel();
        if (plPanel != null) plPanel.animate().cancel();
        playlistOverlay.setVisibility(View.VISIBLE);
        playlistOverlay.bringToFront();
        applyDrawerBackdropBlur(true);
        if (!uiAnimationsEnabledCached || plPanel == null) {
            playlistOverlay.setAlpha(1f);
            if (plPanel != null) {
                plPanel.setTranslationY(0f);
                plPanel.setAlpha(1f);
            }
            return;
        }
        if (wasVisible) {
            playlistOverlay.setAlpha(1f);
            plPanel.setTranslationY(0f);
            plPanel.setAlpha(1f);
            return;
        }
        UiThemeSpec spec = UiThemeSpec.of(currentUiTheme);
        float startY = plPanel.getHeight() > 0
                ? plPanel.getHeight()
                : getResources().getDisplayMetrics().heightPixels * 0.85f;
        playlistOverlay.setAlpha(0f);
        plPanel.setTranslationY(startY);
        plPanel.setAlpha(0.72f);
        playlistOverlay.animate()
                .alpha(1f)
                .setDuration(spec.motionStdMs)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(2.0f))
                .start();
        plPanel.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(spec.motionStdMs)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(2.3f))
                .start();
    }

    private void openDrawer() {
        openUnifiedDrawer(2);
    }

    private void closeDrawer() {
        closePlaylistDrawer();
    }

    private void openFavoritesDrawer() {
        favViewMode = 0;
        openUnifiedDrawer(1);
    }

    private void openPlaylistDrawer() {
        playlistController.markOpen();
        openUnifiedDrawer(svcQueue.isEmpty() ? 2 : 0);
    }

    void closePlaylistDrawerInstant() {
        playlistClosing = false;
        if (playlistOverlay != null) {
            playlistOverlay.animate().cancel();
            playlistOverlay.setAlpha(1f);
            playlistOverlay.setVisibility(View.GONE);
        }
        if (plPanel != null) {
            plPanel.animate().cancel();
            plPanel.setTranslationY(0f);
            plPanel.setAlpha(1f);
        }
    }

    void closePlaylistDrawer() {
        playlistController.markClosed();
        if (playlistOverlay == null || playlistOverlay.getVisibility() != View.VISIBLE) {
            syncDrawerBackdropBlur();
            return;
        }
        if (!uiAnimationsEnabledCached || plPanel == null) {
            closePlaylistDrawerInstant();
            syncDrawerBackdropBlur();
            return;
        }
        if (playlistClosing) return;
        playlistClosing = true;
        UiThemeSpec spec = UiThemeSpec.of(currentUiTheme);
        float endY = plPanel.getHeight() > 0
                ? plPanel.getHeight()
                : getResources().getDisplayMetrics().heightPixels * 0.85f;
        playlistOverlay.animate().cancel();
        plPanel.animate().cancel();
        playlistOverlay.animate()
                .alpha(0f)
                .setDuration(spec.motionFastMs)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.6f))
                .start();
        plPanel.animate()
                .translationY(endY)
                .alpha(0.55f)
                .setDuration(spec.motionFastMs)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.6f))
                .withEndAction(() -> {
                    playlistClosing = false;
                    playlistOverlay.setVisibility(View.GONE);
                    playlistOverlay.setAlpha(1f);
                    plPanel.setTranslationY(0f);
                    plPanel.setAlpha(1f);
                    syncDrawerBackdropBlur();
                })
                .start();
    }

    void refreshSettingsOffsetUi() {
        if (settingsOffsetRefresher != null) {
            settingsOffsetRefresher.run();
        }
    }

    private void openSettingsDrawer() {
        openSettingsDrawer(nervLogoView);
    }

    private SettingsDrawerHost settingsDrawerHost;

    private SettingsDrawerHost settingsHost() {
        if (settingsDrawerHost == null) {
            settingsDrawerHost = new SettingsDrawerHost(MainActivityHosts.settingsDrawerHost(this));
        }
        return settingsDrawerHost;
    }

    private void openSettingsDrawer(final View anchor) {
        settingsHost().open(anchor);
    }

    private void closeSettingsDrawerInstant() {
        settingsHost().closeInstant();
    }

    void closeSettingsDrawer() {
        settingsHost().close();
    }

    private void resetSettingsCollapsedState() {
        settingsHost().resetCollapsedState();
    }

    private FrameLayout buildSettingsOverlay() {
        return new SettingsDrawerViewBuilder(new MainActivitySettingsHost(this), settingsController).build();
    }

    void onPresetClicked(final com.lclsound.player.ui.VisualPreset preset, final int idx, final Button[] presetBtns) {
        PlaybackPrefs.setVisualPreset(this, preset.id);
        if (!PlaybackPrefs.isEffectCustomized(this, "ring_style")) {
            PlaybackPrefs.setRingStyle(this, preset.ringStyle);
        }
        if (!PlaybackPrefs.isEffectCustomized(this, "ambient")) {
            PlaybackPrefs.setAmbientBlurEnabled(this, preset.ambientEnabled);
            if (preset.ambientEnabled) PlaybackPrefs.setAmbientStyle(this, preset.ambientStyle);
        }
        if (!PlaybackPrefs.isEffectCustomized(this, "at_field")) {
            PlaybackPrefs.setAtFieldAutoDeployEnabled(this, preset.atAutoEnabled);
            if (preset.atAutoEnabled) PlaybackPrefs.setAtFieldStyle(this, preset.atStyle);
        }
        if (!PlaybackPrefs.isEffectCustomized(this, "animations")) {
            PlaybackPrefs.setAnimationsEnabled(this, preset.animationsEnabled);
        }
        if (!PlaybackPrefs.isEffectCustomized(this, "night_mode")) {
            PlaybackPrefs.setNightMode(this, preset.nightMode);
        }
        if (!PlaybackPrefs.isEffectCustomized(this, "seek_bar_style")) {
            PlaybackPrefs.setSeekBarStyle(this, preset.seekBarStyle);
        }
        final int effRingStyle = PlaybackPrefs.getRingStyle(this);
        final boolean effAmbientEnabled = PlaybackPrefs.isAmbientBlurEnabled(this);
        final int effAmbientStyle = PlaybackPrefs.getAmbientStyle(this);
        final boolean effAtAutoEnabled = PlaybackPrefs.isAtFieldAutoDeployEnabled(this);
        final int effAtStyle = PlaybackPrefs.getAtFieldStyle(this);
        final boolean effAnimations = PlaybackPrefs.isAnimationsEnabled(this);
        boolean enableImmersive = (preset.id == com.lclsound.player.ui.VisualPreset.PRESET_IMMERSIVE_DISC);
        PlaybackPrefs.setImmersiveMusicMode(this, enableImmersive);
        applyImmersiveMusicMode();
        if (BuildConfig.HAS_CAR_LITE_MODE) {
            boolean enableCarLite = (preset.id == com.lclsound.player.ui.VisualPreset.PRESET_NIGHT_DRIVE);
            PlaybackPrefs.setCarLiteMode(this, enableCarLite);
            if (hudBg != null) hudBg.setCarLiteMode(enableCarLite);
            if (discView != null) {
                discView.setCarLiteMode(enableCarLite);
                if (enableCarLite) discView.resetAtField();
            }
            if (enableCarLite) {
                PlaybackPrefs.setAutoResume(this, true);
                PlaybackPrefs.setEmergencyStripes(this, false);
            }
            applyCombatAndEmergencyState();
        }
        uiAnimationsEnabledCached = effAnimations;
        uiRuntimeFlagsInitialized = true;
        if (hudBg != null) {
            hudBg.setAmbientBlurEnabled(effAmbientEnabled);
            if (effAmbientEnabled) {
                hudBg.setAmbientStyle(effAmbientStyle);
                if (currentCoverBitmap != null) hudBg.setAmbientBlurSource(currentCoverBitmap);
            }
            hudBg.setAnimationsEnabled(animCoordinator.shouldAnimateHud(effAnimations));
        }
        if (discView != null) {
            discView.setRingStyle(effRingStyle);
            if (effAtAutoEnabled) discView.setAtFieldStyle(effAtStyle);
            else discView.resetAtField();
        }
        if (seekBar != null) applyEvaSeekBarStyle(seekBar);
        refreshOptionGroup(presetBtns, idx);
        refreshActiveLyricStyle();
        applyUiTheme();
        updatePlayStateUI(svcPlaying);
        PlaybackPrefs.appendLifecycleLog(this, "Preset", "apply_preset=" + preset.id);
        Toast.makeText(this, ZhConverter.tr("場景預設：" + preset.label), Toast.LENGTH_SHORT).show();
    }

    void onOrientationSelected(final int idx, final Button[] oriBtns) {
        final String[] oriLabels = {"自律感應", "固定橫置", "固定縱置"};
        PlaybackPrefs.setOrientationMode(this, idx);
        refreshOptionGroup(oriBtns, idx);
        applyOrientationPreference();
        Toast.makeText(this, ZhConverter.tr("視界方向：" + oriLabels[idx]), Toast.LENGTH_SHORT).show();
    }

    void onLanguageSelected(final int idx, final Button[] langBtns) {
        boolean toSimp = (idx == 1);
        PlaybackPrefs.setSimplifiedChinese(this, toSimp);
        ZhConverter.setEnabled(toSimp);
        refreshOptionGroup(langBtns, idx);
        applyUiLanguage();
    }

    void onUiThemeCardClicked(final int themeId, final UiThemeSpec spec, final Runnable refreshUnitCards) {
        PlaybackPrefs.setUiTheme(this, themeId);
        currentUiTheme = themeId;
        int boundAt = PlaybackPrefs.atFieldStyleForTheme(themeId);
        PlaybackPrefs.setAtFieldStyle(this, boundAt);
        if (discView != null) discView.setAtFieldStyle(boundAt);
        refreshUnitCards.run();
        applyUiTheme();
        if (hudLayer != null) hudLayer.requestLayout();
        Toast.makeText(this, ZhConverter.tr("顯示協議已重構：" + spec.toastName), Toast.LENGTH_SHORT).show();
    }

    void onRingStyleSelected(final int idx, final Button[] ringStyleBtns) {
        final String[] ringStyleLabels = {"經典機械", "液態玻璃", "懸浮光暈", "冷冽陶瓷"};
        PlaybackPrefs.markEffectCustomized(this, "ring_style");
        PlaybackPrefs.setRingStyle(this, idx);
        refreshOptionGroup(ringStyleBtns, idx);
        if (discView != null) discView.setRingStyle(idx);
        applyUiTheme();
        Toast.makeText(this, ZhConverter.tr("唱片與按鍵材質：" + ringStyleLabels[idx]), Toast.LENGTH_SHORT).show();
    }

    void onAmbientStyleSelected(final int idx, final Button[] ambientBtns) {
        final String[] ambientLabels = {"關閉", "柔光", "流光", "網格"};
        boolean enabled = (idx > 0);
        PlaybackPrefs.markEffectCustomized(this, "ambient");
        PlaybackPrefs.setAmbientBlurEnabled(this, enabled);
        PlaybackPrefs.updateCarLiteSnapshotBlurIfActive(this, enabled);
        if (enabled) {
            int style = idx - 1;
            PlaybackPrefs.setAmbientStyle(this, style);
            if (hudBg != null) {
                hudBg.setAmbientBlurEnabled(true);
                hudBg.setAmbientStyle(style);
                if (currentCoverBitmap != null) hudBg.setAmbientBlurSource(currentCoverBitmap);
            }
        } else if (hudBg != null) {
            hudBg.setAmbientBlurEnabled(false);
        }
        refreshOptionGroup(ambientBtns, idx);
        applyUiTheme();
        Toast.makeText(this, ZhConverter.tr("背景氛圍：" + ambientLabels[idx]), Toast.LENGTH_SHORT).show();
    }

    void onCoverModeSelected(final int idx, final Button[] coverModeBtns) {
        final String[] coverModeLabels = {"原始優先", "三機彩蛋", "NERV 強制"};
        PlaybackPrefs.setCoverDisplayMode(this, idx);
        refreshOptionGroup(coverModeBtns, idx);
        refreshCurrentTrackDisplayCover();
        Toast.makeText(this, ZhConverter.tr("封面映像模式：" + coverModeLabels[idx]), Toast.LENGTH_SHORT).show();
    }

    void onAtFieldStyleSelected(final int idx, final Button[] atBtns) {
        final String[] atToastNames = {"關閉", "絕對屏障 (ABSOLUTE BARRIER)", "經典力場 (CLASSIC)", "撕裂突破 (BREACH)"};
        boolean enabled = (idx > 0);
        PlaybackPrefs.markEffectCustomized(this, "at_field");
        PlaybackPrefs.setAtFieldAutoDeployEnabled(this, enabled);
        PlaybackPrefs.updateCarLiteSnapshotAtAutoIfActive(this, enabled);
        if (enabled) {
            int style = idx - 1;
            PlaybackPrefs.setAtFieldStyle(this, style);
            if (discView != null) discView.setAtFieldStyle(style);
            if (!uiAnimationsEnabledCached) {
                PlaybackPrefs.setAnimationsEnabled(this, true);
                PlaybackPrefs.updateCarLiteSnapshotAnimIfActive(this, true);
                uiAnimationsEnabledCached = true;
                uiRuntimeFlagsInitialized = true;
                if (syncAnimToggle != null) syncAnimToggle.onChanged(true);
                updatePlayStateUI(svcPlaying);
                PlaybackPrefs.appendLifecycleLog(this, "ATField",
                        "auto_enable_anim_for_at_style=" + style);
                Toast.makeText(this,
                        ZhConverter.tr("AT 力場：" + atToastNames[idx] + "（已聯動開啟同步動效）"),
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, ZhConverter.tr("AT 力場：" + atToastNames[idx]), Toast.LENGTH_SHORT).show();
            }
        } else {
            if (discView != null) discView.resetAtField();
            Toast.makeText(this, ZhConverter.tr("AT 力場：已關閉"), Toast.LENGTH_SHORT).show();
        }
        refreshOptionGroup(atBtns, idx);
    }

    void onSeekStyleSelected(final int idx, final Button[] seekBtns) {
        PlaybackPrefs.markEffectCustomized(this, "seek_bar_style");
        PlaybackPrefs.setSeekBarStyle(this, idx);
        refreshOptionGroup(seekBtns, idx);
        if (seekBar != null) applyEvaSeekBarStyle(seekBar);
        Toast.makeText(this, ZhConverter.tr("進度軌協議已切換：" + seekBtns[idx].getText()), Toast.LENGTH_SHORT).show();
    }

    void setAnimationsEnabledToggle(boolean enabled) {
        PlaybackPrefs.markEffectCustomized(this, "animations");
        PlaybackPrefs.setAnimationsEnabled(this, enabled);
        PlaybackPrefs.updateCarLiteSnapshotAnimIfActive(this, enabled);
        uiAnimationsEnabledCached = enabled;
        uiRuntimeFlagsInitialized = true;
        if (!enabled && discView != null) discView.resetAtField();
        updatePlayStateUI(svcPlaying);
    }

    void onBatchLyricsButtonClicked() {
        if (batchLyricRunning) {
            batchLyricCancel.set(true);
            if (batchLyricStatusView != null) ZhConverter.setText(batchLyricStatusView, "正在中止檢索…");
            return;
        }
        if (svcQueue.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr("出擊序列為空 · 無需補全歌詞"), Toast.LENGTH_SHORT).show();
            return;
        }
        final ArrayList<String> snapshot = new ArrayList<>(svcQueue);
        showEvaEmergencyConfirmDialog(
                "BATCH_LRC",
                "批量同調下載確認",
                "對「出擊序列」全部 " + snapshot.size() + " 首曲目執行跨源自動擇優檢索（優先逐字歌詞）？\n· 僅補缺詞：跳過已有本地 .lrc\n· 重配覆蓋：重新比對並覆寫現有 .lrc",
                "僅補缺詞",
                () -> startBatchLyricDownload(snapshot, false),
                "重配覆蓋",
                () -> startBatchLyricDownload(snapshot, true));
    }

    void onClearLogButtonClicked() {
        File logFile = getLifecycleLogFile();
        if (logFile == null || !logFile.exists() || logFile.length() == 0) {
            Toast.makeText(this, ZhConverter.tr("死海文書空置 · 無需執行銷毀"), Toast.LENGTH_SHORT).show();
            return;
        }
        showEvaEmergencyConfirmDialog(
                "PURGE_SCROLLS",
                "死海文書銷毀確認",
                "確認銷毀「死海文書」全部運行記錄？\n（僅清空運行日誌 · 內建版本履歷不受影響）",
                "立即執行",
                this::clearDeadSeaScrollsLog);
    }

    void onVersionFooterClicked() {
        if (cachedUpdateInfo != null) {
            updateTrioArmed = true;
            refreshSettingsUpdateFooter();
            if (settingsScroll != null) {
                settingsScroll.post(() -> settingsScroll.fullScroll(View.FOCUS_DOWN));
            }
        }
    }

    Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(stText(11f));
        b.setSingleLine(true);
        int hiAcc = getUnitAccentColor();
        b.setTextColor(highlight ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                highlight ? getUnitBtnFillColor(135) : Color.argb(98, 16, 15, 28),
                highlight ? Color.argb(180, Color.red(hiAcc), Color.green(hiAcc), Color.blue(hiAcc)) : getUnitNeutralStrokeColor(),
                dp(6), dp(highlight ? 1.25f : 1.0f)));
        if (listener != null) b.setOnClickListener(listener);
        return b;
    }

    void setDrawerChamferHighlight(Button b, boolean highlight) {
        if (b == null) return;
        int hiAcc = getUnitAccentColor();
        b.setTextColor(highlight ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        b.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                highlight ? getUnitBtnFillColor(135) : Color.argb(98, 16, 15, 28),
                highlight ? Color.argb(180, Color.red(hiAcc), Color.green(hiAcc), Color.blue(hiAcc)) : getUnitNeutralStrokeColor(),
                dp(6), dp(highlight ? 1.25f : 1.0f)));
    }

    void refreshOptionGroup(Button[] btns, int selectedIdx) {
        for (int i = 0; i < btns.length; i++) {
            boolean sel = (i == selectedIdx);
            int hiAcc = getUnitAccentColor();
            btns[i].setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    sel ? getUnitBtnFillColor(135) : Color.argb(92, 16, 15, 28),
                    sel ? Color.argb(185, Color.red(hiAcc), Color.green(hiAcc), Color.blue(hiAcc)) : getUnitNeutralStrokeColor(),
                    dp(6), dp(sel ? 1.4f : 1.0f)));
            btns[i].setTextColor(sel ? getUnitAccentSoftTextColor() : Color.rgb(208, 204, 226));
        }
    }


    private void handlePlaylistRowClick(int pos) {
        if (pos >= 0 && pos < filteredPlaylistRows.size()) {
            PlaylistRow row = filteredPlaylistRows.get(pos);
            Intent pi = new Intent(this, PlayerService.class);
            pi.setAction(PlayerService.ACTION_PLAY_QUEUE_INDEX);
            pi.putExtra("index", row.queueIndex);
            sendPlayerCmd(pi);
            closePlaylistDrawer();
        }
    }

    private boolean handlePlaylistRowLongClick(int pos) {
        if (pos >= 0 && pos < filteredPlaylistRows.size()) {
            final PlaylistRow row = filteredPlaylistRows.get(pos);
            String[] opts = {
                    ZhConverter.tr("編輯歌曲資訊與封面"),
                    ZhConverter.tr("解除編隊（從清單移除）")
            };
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle(row.title)
                    .setItems(opts, (d, which) -> {
                        if (which == 0) {
                            showTrackEditDialog(row.path, row.title, row.artist, row.album);
                        } else {
                            addExcludedQueuePath(row.path);
                            Intent ri = new Intent(MainActivity.this, PlayerService.class);
                            ri.setAction(PlayerService.ACTION_REMOVE_QUEUE_INDEX);
                            ri.putExtra("index", row.queueIndex);
                            sendPlayerCmd(ri);
                            refreshPlaylistData();
                            Toast.makeText(MainActivity.this, ZhConverter.tr("已解除編隊：") + row.title, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
            return true;
        }
        return false;
    }

    private void confirmClearQueue() {
        if (svcQueue.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr("出擊序列為空 · 無需執行解除"), Toast.LENGTH_SHORT).show();
            return;
        }
        int cnt = svcQueue.size();
        showEvaEmergencyConfirmDialog(
                "CLEAR_QUEUE",
                "出擊序列解除確認",
                "確認解除「出擊序列」全部 " + cnt + " 首曲目編隊？\n（僅清空編隊隊列 · 不會銷毀本地音訊檔案）",
                "立即執行",
                () -> {
                    sendPlayerAction(PlayerService.ACTION_CLEAR_QUEUE);
                    refreshPlaylistData();
                    Toast.makeText(MainActivity.this, ZhConverter.tr("出擊序列已全部解除"), Toast.LENGTH_SHORT).show();
                });
    }

    private void toggleRecentFavMode() {
        switchFavViewMode(favViewMode == 1 ? 0 : 1);
    }

    private void toggleMostFavMode() {
        switchFavViewMode(favViewMode == 2 ? 0 : 2);
    }

    private void playAllFavoritesFromCurrentTab() {
        ArrayList<String> paths = getCurrentFavTabPaths();
        String label = getFavViewModeLabel();
        if (paths.isEmpty()) {
            Toast.makeText(MainActivity.this, ZhConverter.tr(label + "為空"), Toast.LENGTH_SHORT).show();
            return;
        }
        Intent pl = new Intent(MainActivity.this, PlayerService.class);
        pl.setAction(PlayerService.ACTION_PLAY_TEMP_LIST);
        pl.putExtra("source", favViewMode == 1 ? "recent" : (favViewMode == 2 ? "most" : "favorites"));
        pl.putStringArrayListExtra("paths", paths);
        pl.putExtra("index", 0);
        sendPlayerCmd(pl);
        Toast.makeText(MainActivity.this, ZhConverter.tr("已由" + label + "啟動輸出（" + paths.size() + " 曲）"), Toast.LENGTH_SHORT).show();
        closePlaylistDrawer();
    }

    private void confirmClearFavorites() {
        ArrayList<String> curFavs = getExistingFavorites();
        if (curFavs.isEmpty()) {
            Toast.makeText(MainActivity.this, ZhConverter.tr("精選檔案為空 · 無需執行抹除"), Toast.LENGTH_SHORT).show();
            return;
        }
        int cnt = curFavs.size();
        showEvaEmergencyConfirmDialog(
                "PURGE_FAV",
                "精選檔案抹除確認",
                "確認抹除「精選檔案」全部 " + cnt + " 首封存曲目？\n（僅移出精選檔案 · 不會銷毀本地音訊檔案）",
                "立即執行",
                () -> {
                    svcFavorites = new ArrayList<>();
                    Intent clearFavCmd = new Intent(MainActivity.this, PlayerService.class);
                    clearFavCmd.setAction(PlayerService.ACTION_CLEAR_FAVS);
                    sendPlayerCmd(clearFavCmd);
                    refreshFavoriteIndicators();
                    refreshFavoritesData();
                    Toast.makeText(MainActivity.this, ZhConverter.tr("精選檔案已全部抹除"), Toast.LENGTH_SHORT).show();
                });
    }

    private FavoritesCoordinator favoritesCoordinator;

    private FavoritesCoordinator favCoordinator() {
        if (favoritesCoordinator == null) {
            favoritesCoordinator = new FavoritesCoordinator(MainActivityHosts.favoritesHost(this));
        }
        return favoritesCoordinator;
    }

    private List<FavoritesCoordinator.FavItem> snapshotFavItems() {
        List<FavoritesCoordinator.FavItem> list = new ArrayList<>(filteredFavRows.size());
        for (PlaylistRow r : filteredFavRows) {
            list.add(new FavoritesCoordinator.FavItem(r.path, r.title, r.artist, r.album));
        }
        return list;
    }

    private boolean handleFavRowLongClick(int pos) {
        return favCoordinator().handleRowLongClick(snapshotFavItems(), pos);
    }

    private void handleFavRowClick(int pos) {
        favCoordinator().handleRowClick(snapshotFavItems(), pos);
    }

    void updatePlaylistButtonCount(int size) {
        if (btnPlaylist != null) {
            ZhConverter.setText(btnPlaylist, size <= 0 ? "▤ 檔案庫" : "≡ 序列 (" + size + ")");
        }
        if (playlistHeaderTitle != null) {
            playlistHeaderTitle.setText(ZhConverter.tr("出擊序列 (" + size + ")"));
        }
        if (tabQueueBtn != null) {
            tabQueueBtn.setText(ZhConverter.tr("出擊序列 (" + size + ")"));
        }
    }

    private void openCurrentTrackEditDialog() {
        String path = (loadedTrackPath != null && !loadedTrackPath.isEmpty()) ? loadedTrackPath : "";
        if (path.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr("請先鎖定目標曲目"), Toast.LENGTH_SHORT).show();
            return;
        }
        String t = currentMeta != null ? currentMeta.title : "";
        String a = currentMeta != null ? currentMeta.artist : "";
        String al = currentMeta != null ? currentMeta.album : "";
        showTrackEditDialog(path, t, a, al);
    }

    private void reloadTrackDisplayAfterEdit(String path) {
        MetadataHelper.invalidateCache(path);
        if (path != null && path.equals(loadedTrackPath)) {
            loadedTrackPath = "";
            onTrackChanged(path, svcPlaying);
        }
        refreshPlaylistData();
    }

    void showTrackEditDialog(final String path, String curTitle, String curArtist, String curAlbum) {
        TrackEditDialogHelper.show(new TrackEditDialogHelper.Host() {
            @Override public Context getUiContext() { return MainActivity.this; }
            @Override public int dp(int value) { return MainActivity.this.dp(value); }
            @Override public String getLoadedTrackPath() { return loadedTrackPath; }
            @Override public void setPendingManualCoverStatus(TextView statusView) { pendingManualCoverStatus = statusView; }
            @Override public TextView getPendingManualCoverStatus() { return pendingManualCoverStatus; }
            @Override public void onPickManualCover(String targetPath) {
                pendingManualCoverPath = targetPath;
                Intent intent;
                if (Build.VERSION.SDK_INT >= 19) {
                    intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                } else {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                }
                intent.setType("image/*");
                try {
                    startActivityForResult(intent, REQ_PICK_MANUAL_COVER);
                } catch (Throwable t) {
                    Toast.makeText(MainActivity.this, ZhConverter.tr("系統無可用圖片選擇器"), Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void cleanupPrivateManualCover(String targetPath) { MainActivity.this.cleanupPrivateManualCover(targetPath); }
            @Override public void reloadTrackDisplayAfterEdit(String targetPath) { MainActivity.this.reloadTrackDisplayAfterEdit(targetPath); }
            @Override public void scheduleOnlineLyricsSearch(String query, long delayMs) { uiHandler.postDelayed(() -> { if (!activityDestroyed) triggerOnlineSearch(query); }, delayMs); }
            @Override public void showResetConfirmDialog(Runnable onConfirm) {
                showEvaEmergencyConfirmDialog(
                        "RESET_TRACK_META",
                        "歌曲資訊恢復預設確認",
                        "確認清除該曲的本地資訊覆寫與手動鎖定封面？\n（僅恢復原檔案標籤與自動封面 · 不會刪除音訊檔案）",
                        "立即執行",
                        onConfirm);
            }
            @Override public void showToast(String message) { Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show(); }
        }, path, curTitle, curArtist, curAlbum);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_MANUAL_COVER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            android.net.Uri uri = data.getData();
            boolean persistedOk = false;
            if (Build.VERSION.SDK_INT >= 19) {
                int takeFlags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                if (takeFlags == 0) takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                try {
                    getContentResolver().takePersistableUriPermission(uri, takeFlags);
                    java.util.List<android.content.UriPermission> perms = getContentResolver().getPersistedUriPermissions();
                    if (perms != null) {
                        for (android.content.UriPermission p : perms) {
                            if (p != null && uri.equals(p.getUri()) && p.isReadPermission()) {
                                persistedOk = true;
                                break;
                            }
                        }
                    }
                } catch (Throwable ignored) {
                    persistedOk = false;
                }
            }
            if (pendingManualCoverPath != null && !pendingManualCoverPath.isEmpty()) {
                String savedUri = null;
                boolean copiedLocal = false;
                if (persistedOk) {
                    savedUri = uri.toString();
                    cleanupPrivateManualCover(pendingManualCoverPath);
                } else {
                    savedUri = copyManualCoverToPrivateStorage(pendingManualCoverPath, uri);
                    copiedLocal = (savedUri != null);
                }
                if (savedUri == null) {
                    if (pendingManualCoverStatus != null) {
                        pendingManualCoverStatus.setText(ZhConverter.tr("封面狀態：授權與快取失敗，未鎖定"));
                    }
                    Toast.makeText(this, ZhConverter.tr("無法取得持久權限且複製失敗，請改選其他圖片"), Toast.LENGTH_SHORT).show();
                } else {
                    CoverRollStore rollStore = CoverRollStore.getInstance(this);
                    if (rollStore != null && rollStore.setManualCover(pendingManualCoverPath, savedUri)) {
                        if (pendingManualCoverStatus != null) {
                            pendingManualCoverStatus.setText(ZhConverter.tr(
                                    copiedLocal ? "封面狀態：已鎖定自訂封面（本地快取）" : "封面狀態：已鎖定自訂封面"));
                        }
                        reloadTrackDisplayAfterEdit(pendingManualCoverPath);
                        Toast.makeText(this, ZhConverter.tr(
                                copiedLocal ? "已鎖定自訂封面（已快取至應用目錄）" : "已鎖定自訂封面"), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        }
    }

    private void cleanupPrivateManualCover(String trackPath) {
        ManualCoverStorage.cleanup(this, trackPath);
    }

    private String copyManualCoverToPrivateStorage(String trackPath, android.net.Uri srcUri) {
        return ManualCoverStorage.copyToPrivateStorage(this, trackPath, srcUri);
    }

    void refreshPlaylistData() {
        TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(this);
        java.util.Map<String, TrackMetaOverrideStore.Record> ovMap = ovStore != null ? ovStore.getAllMap() : null;
        allPlaylistRows.clear();
        for (int i = 0; i < svcQueue.size(); i++) {
            String p = svcQueue.get(i);
            String name = LibraryScanner.stripExt(new File(p).getName());
            ScanCacheStore.CacheEntry meta = cachedTrackMeta.get(p);
            String title = (meta != null && !meta.title.isEmpty()) ? meta.title : name;
            String artist = meta != null ? meta.artist : "";
            String album = meta != null ? meta.album : "";
            if (ovMap != null) {
                TrackMetaOverrideStore.Record ov = ovMap.get(p);
                if (ov != null) {
                    if (!ov.title.isEmpty()) title = ov.title;
                    if (!ov.artist.isEmpty()) artist = ov.artist;
                    if (!ov.album.isEmpty()) album = ov.album;
                }
            }
            allPlaylistRows.add(new PlaylistRow(i, p, title, artist, album, name));
        }
        updatePlaylistButtonCount(svcQueue.size());
        requestPlayerState(true);
        String query = playlistFilterInput != null ? playlistFilterInput.getText().toString() : "";
        applyPlaylistFilter(query);
    }

    void applyPlaylistFilter(String query) {
        filteredPlaylistRows.clear();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (PlaylistRow r : allPlaylistRows) {
            if (PlaylistCoordinator.matchesQuery(r.searchBlob, q)) {
                filteredPlaylistRows.add(r);
            }
        }
        boolean filtering = !q.isEmpty();
        if (playlistFilterCountView != null) {
            if (filtering) {
                playlistFilterCountView.setText(filteredPlaylistRows.size() + "/" + allPlaylistRows.size());
                playlistFilterCountView.setVisibility(View.VISIBLE);
            } else {
                playlistFilterCountView.setVisibility(View.GONE);
            }
        }
        if (playlistFilterClearBtn != null) {
            playlistFilterClearBtn.setVisibility(filtering ? View.VISIBLE : View.GONE);
        }
        playlistAdapter.notifyDataSetChanged();
        if (inlinePlaylistAdapter != null) inlinePlaylistAdapter.notifyDataSetChanged();
    }

    private void scrollListViewToPosition(final ListView lv, final int pos) {
        if (lv == null || pos < 0) return;
        final Runnable doScroll = () -> {
            if (lv.getAdapter() == null || pos >= lv.getAdapter().getCount()) return;
            lv.setSelectionFromTop(pos, Math.max(0, lv.getHeight() / 3));
        };
        if (lv.isShown() && lv.getHeight() > 0) {
            // Double-post so setSelectionFromTop runs AFTER notifyDataSetChanged() layout settles
            lv.post(() -> lv.post(doScroll));
            return;
        }
        lv.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (lv.isShown() && lv.getHeight() > 0) {
                    if (Build.VERSION.SDK_INT >= 16) {
                        lv.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    } else {
                        lv.getViewTreeObserver().removeGlobalOnLayoutListener(this);
                    }
                    lv.post(() -> lv.post(doScroll));
                }
            }
        });
    }

    private int findCurrentInRows(List<PlaylistRow> rows) {
        int curIdx = svcQueueIndex;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).queueIndex == curIdx) return i;
        }
        if (loadedTrackPath != null && !loadedTrackPath.isEmpty()) {
            for (int i = 0; i < rows.size(); i++) {
                if (loadedTrackPath.equals(rows.get(i).path)) return i;
            }
        }
        return -1;
    }

    private static final String PREF_EXCLUDED_QUEUE_PATHS = "excluded_queue_paths";

    java.util.HashSet<String> loadExcludedQueuePaths() {
        android.content.SharedPreferences sp = getSharedPreferences("lclsound_ui_prefs", MODE_PRIVATE);
        java.util.Set<String> raw = sp.getStringSet(PREF_EXCLUDED_QUEUE_PATHS, null);
        return raw == null ? new java.util.HashSet<>() : new java.util.HashSet<>(raw);
    }

    private void addExcludedQueuePath(String path) {
        if (path == null || path.isEmpty()) return;
        java.util.HashSet<String> set = loadExcludedQueuePaths();
        if (set.add(path)) {
            getSharedPreferences("lclsound_ui_prefs", MODE_PRIVATE)
                    .edit()
                    .putStringSet(PREF_EXCLUDED_QUEUE_PATHS, set)
                    .apply();
        }
    }

    private void scrollToCurrentInPlaylist() {
        int pos = findCurrentInRows(filteredPlaylistRows);
        if (pos >= 0) {
            scrollListViewToPosition(playlistListView, pos);
            return;
        }
        // Current track may be hidden by active search filter -> auto-clear and locate!
        int fullPos = findCurrentInRows(allPlaylistRows);
        if (fullPos >= 0 && playlistFilterInput != null
                && !playlistFilterInput.getText().toString().trim().isEmpty()) {
            playlistFilterInput.setText("");
            Toast.makeText(this, ZhConverter.tr("已清除篩選並定位當前曲目"), Toast.LENGTH_SHORT).show();
            scrollListViewToPosition(playlistListView, fullPos);
        }
    }

    private void scrollToCurrentInFavorites(boolean showToastIfMissing) {
        if (loadedTrackPath == null || loadedTrackPath.isEmpty()) {
            if (showToastIfMissing) {
                Toast.makeText(this, ZhConverter.tr("目前無正在播放的曲目"), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        for (int i = 0; i < filteredFavRows.size(); i++) {
            if (loadedTrackPath.equals(filteredFavRows.get(i).path)) {
                scrollListViewToPosition(favListView, i);
                return;
            }
        }
        if (showToastIfMissing) {
            Toast.makeText(this, ZhConverter.tr("當前曲目不在精選檔案中"), Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreLastFolderAndScan() {
        String savedFolder = PlaybackPrefs.getLastFolder(this);
        if (savedFolder != null && !savedFolder.isEmpty()) {
            File f = new File(savedFolder);
            if (f.isDirectory() && f.canRead()) currentDir = f;
        }
        refreshBrowser();
    }

    private static final int SCAN_TONE_IDLE = 0;
    private static final int SCAN_TONE_ACTIVE = 1;
    static final int SCAN_TONE_OK = 2;
    private static final int SCAN_TONE_WARN = 3;
    static final int SCAN_TONE_ERROR = 4;

    private LibraryScanCoordinator libraryScanCoordinator;

    private LibraryScanCoordinator scanCoordinator() {
        if (libraryScanCoordinator == null) {
            libraryScanCoordinator = new LibraryScanCoordinator(MainActivityHosts.libraryScanHost(this));
        }
        return libraryScanCoordinator;
    }

    private boolean isScanContextDead(int myGen) {
        return scanCoordinator().isScanContextDead(myGen);
    }

    private String formatScanCount(int count) {
        return PlayerFormatters.formatScanCount(count);
    }

    private void animateScanCount(int target, boolean immediate) {
        scanCoordinator().animateScanCount(target, immediate);
    }

    private void setScanPulseRunning(boolean running) {
        scanCoordinator().setScanPulseRunning(running);
    }

    void updateScanHud(String title, String sectorLine, int count, int tone,
                               boolean animateCount, boolean pulsing) {
        scanCoordinator().updateScanHud(title, sectorLine, count, tone, animateCount, pulsing);
    }

    private void scheduleQueueAckTimeout(final long reqId, final String scopeName) {
        scanCoordinator().scheduleQueueAckTimeout(reqId, scopeName);
    }

    private void executeUnifiedScan(final int mode, final File targetDir, final String scopeName) {
        scanCoordinator().executeUnifiedScan(mode, targetDir, scopeName);
    }

    private void runSongScan() {
        final File targetDir = currentDir;
        final String scopeName = targetDir == null ? "全部儲存" : targetDir.getName();
        executeUnifiedScan(0, targetDir, scopeName);
    }

    private void appendCurrentFolder() {
        final File targetDir = currentDir;
        final String scopeName = targetDir == null ? "全部儲存" : targetDir.getName();
        executeUnifiedScan(1, targetDir, scopeName);
    }

    private void confirmCurrentFolder() {
        final File targetDir = currentDir;
        final String scopeName = targetDir == null ? "全部儲存" : targetDir.getName();
        PlaybackPrefs.saveLastFolder(this, targetDir == null ? "" : targetDir.getAbsolutePath());
        executeUnifiedScan(2, targetDir, scopeName);
    }

    void updateSleepTimerUI() {
        SleepTimerUiHelper.update(uiRefs, MainActivityHosts.sleepTimerHost(this));
    }

    private String getFavViewModeLabel() {
        if (favViewMode == 1) return "最近播放";
        if (favViewMode == 2) return "最常播放";
        return "精選檔案";
    }

    private ArrayList<String> getExistingHistoryPaths(boolean mostPlayed) {
        ArrayList<String> src = mostPlayed ? svcMostPlayedPaths : svcRecentPaths;
        ArrayList<String> valid = new ArrayList<>();
        if (src != null) {
            for (String p : src) {
                if (p != null && new File(p).isFile()) valid.add(p);
            }
        }
        return valid;
    }

    private ArrayList<String> getCurrentFavTabPaths() {
        if (favViewMode == 1) return getExistingHistoryPaths(false);
        if (favViewMode == 2) return getExistingHistoryPaths(true);
        return getExistingFavorites();
    }

    private void switchFavViewMode(int mode) {
        favViewMode = mode;
        if (mode == 1 || mode == 2) {
            requestPlayerState(true);
        }
        if (favFilterInput != null) {
            favFilterInput.setText("");
        }
        refreshFavoritesData();
        if ((mode == 1 || mode == 2) && allFavRows.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr(getFavViewModeLabel() + " 尚無有效聆聽記錄（需播放滿 30 秒或 50%）"), Toast.LENGTH_SHORT).show();
        }
        if (favListView != null && !filteredFavRows.isEmpty()) {
            favListView.setSelection(0);
        }
    }

    private void playHistoryTempList(boolean mostPlayed) {
        requestPlayerState(true);
        ArrayList<String> src = mostPlayed ? svcMostPlayedPaths : svcRecentPaths;
        ArrayList<String> valid = new ArrayList<>();
        if (src != null) {
            for (String p : src) {
                if (p != null && new File(p).isFile()) valid.add(p);
            }
        }
        String label = mostPlayed ? "最常播放" : "最近播放";
        if (valid.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr(label + " 尚無有效聆聽記錄（需播放滿 30 秒或 50%）"), Toast.LENGTH_SHORT).show();
            return;
        }
        Intent pl = new Intent(this, PlayerService.class);
        pl.setAction(PlayerService.ACTION_PLAY_TEMP_LIST);
        pl.putExtra("source", mostPlayed ? "most" : "recent");
        pl.putStringArrayListExtra("paths", valid);
        pl.putExtra("index", 0);
        sendPlayerCmd(pl);
        Toast.makeText(this, ZhConverter.tr("已載入" + label + "（" + valid.size() + " 曲）"), Toast.LENGTH_SHORT).show();
    }

    void refreshBrowser() {
        if (!ioExecutor.isShutdown()) ioExecutor.execute(() -> {
            final List<BrowserItem> items = currentDir == null
                    ? LibraryScanner.getStorageRoots()
                    : LibraryScanner.listFolder(currentDir);
            runOnUiThread(() -> {
                allBrowserItems.clear();
                allBrowserItems.addAll(items);
                applyBrowserFilter();
                adapter.notifyDataSetChanged();
                breadcrumbView.setText(currentDir == null ? "/儲存根目錄" : currentDir.getAbsolutePath());
                btnUpDir.setEnabled(currentDir != null);
                storageStatusView.setText("扇區檔案 " + browserItems.size() + " 項");
            });
        });
    }

    private void navigateUp() {
        if (currentDir == null) return;
        File parent = currentDir.getParentFile();
        if (parent == null || "/storage".equals(currentDir.getAbsolutePath())
                || isStorageRoot(currentDir)) {
            currentDir = null;
        } else {
            currentDir = parent;
        }
        PlaybackPrefs.saveLastFolder(this, currentDir == null ? "" : currentDir.getAbsolutePath());
        refreshBrowser();
    }

    private boolean isStorageRoot(File dir) {
        for (BrowserItem root : LibraryScanner.getStorageRoots()) {
            if (root.file != null && root.file.getAbsolutePath().equals(dir.getAbsolutePath())) {
                return true;
            }
        }
        return false;
    }

    void applyBrowserFilter() {
        browserItems.clear();
        if (browserFilterText.isEmpty()) {
            browserItems.addAll(allBrowserItems);
        } else {
            for (BrowserItem b : allBrowserItems) {
                String n = b.displayName == null ? "" : b.displayName.toLowerCase(java.util.Locale.ROOT);
                if (n.contains(browserFilterText)) {
                    browserItems.add(b);
                }
            }
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void onBrowserItemClicked(int position) {
        if (position < 0 || position >= browserItems.size()) return;
        BrowserItem item = browserItems.get(position);
        if (item.isFolder) {
            if (item.file != null && item.file.isDirectory() && item.file.canRead()) {
                currentDir = item.file;
                PlaybackPrefs.saveLastFolder(this, currentDir.getAbsolutePath());
                refreshBrowser();
            } else {
                Toast.makeText(this, ZhConverter.tr("扇區存取失敗 · 請確認儲存掛載"), Toast.LENGTH_SHORT).show();
            }
        } else if (item.track != null) {
            ArrayList<String> queue = new ArrayList<>();
            int selectedIndex = 0;
            for (BrowserItem b : browserItems) {
                if (!b.isFolder && b.track != null) {
                    if (b.track.path.equals(item.track.path)) selectedIndex = queue.size();
                    queue.add(b.track.path);
                }
            }
            Intent pl = new Intent(this, PlayerService.class);
            pl.setAction(PlayerService.ACTION_PLAY);
            pl.putStringArrayListExtra("paths", queue);
            pl.putExtra("index", selectedIndex);
            sendPlayerCmd(pl);
            closeDrawer();
        }
    }

    void updatePlayStateUI(boolean playing) {
        boolean stateChanged = (playing != lastUiPlaying);
        lastUiPlaying = playing;
        PlaybackPrefs.setLastPlaying(this, playing);
        btnPlay.setText(playing ? "❚❚" : "▶");
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean animOn = uiAnimationsEnabledCached;
        if (!animOn && discView != null) discView.resetAtField();
        if (animCoordinator.isResumedForAnim() && hudBg != null) hudBg.setAnimationsEnabled(animOn);
        if (stateChanged && animCoordinator.shouldAnimate(playing, animOn) && discView != null) discView.triggerSyncPulse();
        discView.setSyncText(playing ? "SYNC 98.4%" : "STANDBY");
        if (discAnimator != null) {
            if (animCoordinator.shouldAnimate(playing, animOn)) {
                if (!discAnimator.isStarted()) discAnimator.start();
                else if (Build.VERSION.SDK_INT >= 19 && discAnimator.isPaused()) discAnimator.resume();
            } else {
                if (Build.VERSION.SDK_INT >= 19 && discAnimator.isRunning()) discAnimator.pause();
            }
        }
    }

    private void preloadLastTrackFrame() {
        String lastPath = PlaybackPrefs.getLastTrackPathForUi(this);
        if (lastPath == null || lastPath.isEmpty()) return;
        File f = new File(lastPath);
        if (!f.isFile() || !f.canRead()) return;
        String lastTitle = PlaybackPrefs.getLastTitle(this);
        String lastArtist = PlaybackPrefs.getLastArtist(this);
        String lastAlbum = PlaybackPrefs.getLastAlbum(this);
        int lastDur = PlaybackPrefs.getLastDurationMs(this);
        int lastPos = PlaybackPrefs.getLastPosition(this);
        if (lastTitle == null || lastTitle.trim().isEmpty()) {
            lastTitle = LibraryScanner.stripExt(f.getName());
        }
        if (trackTitleView != null) {
            trackTitleView.setText(lastTitle);
            trackTitleView.setSelected(true);
        }
        if (trackSubView != null) {
            if (lastArtist != null && !lastArtist.trim().isEmpty()) {
                String sub = (lastAlbum != null && !lastAlbum.trim().isEmpty())
                        ? (lastArtist.trim() + " · " + lastAlbum.trim())
                        : lastArtist.trim();
                trackSubView.setText(sub);
            } else {
                trackSubView.setText("");
            }
            trackSubView.setSelected(true);
        }
        if (lyricStatusView != null) {
            lyricStatusView.setText("");
        }
        if (timeDurView != null && lastDur > 0) {
            timeDurView.setText(formatMs(lastDur));
        }
        if (timeCurView != null && lastPos > 0) {
            timeCurView.setText(formatMs(lastPos));
        }
        if (seekBar != null && lastDur > 0) {
            int pct = (int) Math.max(0L, Math.min(1000L, (long) lastPos * 1000L / lastDur));
            seekBar.setProgress(pct);
        }
        updateModeButton(PlaybackPrefs.getPlayMode(this));
        // Pre-load cover & LRC immediately using atomic CoverRollStore (no dual-roll or empty flash)
        onTrackChanged(lastPath, false);
    }

    TrackChangeCoordinator.ResolvedLyrics resolveLyricsOffMain(String targetPath) {
        PrefetchedLyrics cachedLrc;
        synchronized (lyricPrefetchCache) {
            cachedLrc = lyricPrefetchCache.get(targetPath);
        }
        if (cachedLrc != null) {
            if (cachedLrc.file == null) {
                return new TrackChangeCoordinator.ResolvedLyrics(null, cachedLrc.lines);
            } else if (cachedLrc.file.isFile() && cachedLrc.file.lastModified() == cachedLrc.lastModified) {
                return new TrackChangeCoordinator.ResolvedLyrics(cachedLrc.file, cachedLrc.lines);
            }
        }
        File resolvedLyricFile = LyricsParser.findLyrics(new File(targetPath));
        List<LyricLine> resolvedParsed = resolvedLyricFile != null ? LyricsParser.parse(resolvedLyricFile) : new ArrayList<>();
        return new TrackChangeCoordinator.ResolvedLyrics(resolvedLyricFile, resolvedParsed);
    }

    void onTrackChanged(String path, boolean playing) {
        uiHandler.removeCallbacks(clearInlinePendingTask);
        inlinePendingPath = "";
        TrackChangeCoordinator.onTrackChanged(uiRefs, MainActivityHosts.trackChangeHost(this), path, playing);
        if ("favorites".equals(inlineActiveSource)) {
            refreshInlinePlaylistNow(false);
        } else if (inlinePlaylistAdapter != null) {
            inlinePlaylistAdapter.notifyDataSetChanged();
        }
        if (path != null && !path.isEmpty()) {
            inlineLastAutoScrollPath = path;
            smoothScrollAndAnimateInlineCurrent(path, false);
        }
    }

    private OnlineLyricsCoordinator onlineLyricsCoordinator;

    private OnlineLyricsCoordinator onlineLyricsCoord() {
        if (onlineLyricsCoordinator == null) {
            onlineLyricsCoordinator = new OnlineLyricsCoordinator(MainActivityHosts.onlineLyricsHost(this));
        }
        return onlineLyricsCoordinator;
    }

    void triggerOnlineSearch(final String customQuery) {
        onlineLyricsCoord().triggerOnlineSearch(customQuery);
    }

    private List<LyricLine> parseMemoryLrc(String text) {
        // Network lyrics are already in memory; parsing them must not write/read a
        // shared temp file or perform disk I/O on the UI thread.
        return LyricsParser.parseText(text);
    }

    private CoverDisplayController coverDisplayController;

    private CoverDisplayController coverController() {
        if (coverDisplayController == null) {
            coverDisplayController = new CoverDisplayController(MainActivityHosts.coverDisplayHost(this));
        }
        return coverDisplayController;
    }

    void setCoverBitmap(Bitmap bmp) {
        coverController().setCoverBitmap(bmp);
    }

    String formatOffsetLabel() {
        return PlayerFormatters.formatOffsetLabel(currentLyricOffsetMs);
    }

    String effectiveCoverSource(MetadataHelper.TrackMeta meta) {
        coverController().setCurrentDisplayCoverSource(currentDisplayCoverSource);
        return coverController().effectiveCoverSource(meta);
    }

    void refreshCurrentTrackDisplayCover() {
        coverController().refreshCurrentTrackDisplayCover();
    }

    /**
     * Updates the quiet muted single-line caption below the album cover when a preset hits.
     * Clears cleanly on normal album covers; hides when portrait lyrics expand or combat hides the disc.
     */
    void maybeShowEggQuote(String path, MetadataHelper.DisplayCover dc,
                                   int mode, int idx, long fileSize, long lastMod) {
        if (dc == null || !dc.isRandomArchive) {
            currentEggQuoteText = "";
            lastEggQuoteIdentity = null;
            if (eggQuoteView != null) {
                eggQuoteView.setText("");
                eggQuoteView.setVisibility(View.GONE);
            }
            return;
        }
        String identity = (path == null ? "" : path) + "|" + fileSize + "|" + lastMod + "|" + mode + "|" + idx + "|" + svcTrackStartSeq + "|" + svcQueueSwitchSeq;
        if (identity.equals(lastEggQuoteIdentity) && !currentEggQuoteText.isEmpty()) {
            if (eggQuoteView != null) {
                boolean showEq = !portraitLyricsExpanded && !isCompactSplitUi;
                ZhConverter.setText(eggQuoteView, currentEggQuoteText);
            eggQuoteView.setSelected(true);
                eggQuoteView.setVisibility(showEq ? View.VISIBLE : View.GONE);
            }
            return;
        }
        lastEggQuoteIdentity = identity;
        boolean hasValidLrc = currentLyrics != null && !currentLyrics.isEmpty();
        String title = currentMeta != null ? currentMeta.title : null;
        String artist = currentMeta != null ? currentMeta.artist : null;
        boolean queueSwitched = svcQueueSwitchSeq > lastConsumedQueueSwitchSeq;
        if (queueSwitched) lastConsumedQueueSwitchSeq = svcQueueSwitchSeq;
        String quote = (idx >= 0) ? MetadataHelper.pickEggQuote(idx, hasValidLrc, title, artist, svcRepeatCount, queueSwitched) : "";
        currentEggQuoteText = quote == null ? "" : quote;
        if (eggQuoteView != null) {
            ZhConverter.setText(eggQuoteView, currentEggQuoteText);
            eggQuoteView.setSelected(true);
            boolean showEq = !portraitLyricsExpanded && !isCompactSplitUi && !currentEggQuoteText.isEmpty();
            eggQuoteView.setVisibility(showEq ? View.VISIBLE : View.GONE);
        }
    }

    void sendCoverOverrideToService(String path, int mode, int presetIdx) {
        coverController().sendCoverOverrideToService(path, mode, presetIdx);
    }

    private LyricsSession lyricsSession;

    private LyricsSession lyricSession() {
        if (lyricsSession == null) {
            lyricsSession = new LyricsSession(MainActivityHosts.lyricsSessionHost(this));
        }
        return lyricsSession;
    }

    void setLyricStatusBase(String base) {
        lastLyricStatusBase = base == null ? "" : base;
        lyricSession().setLyricStatusBase(lastLyricStatusBase, currentLyricOffsetMs);
    }

    void adjustLyricOffset(int deltaMs) {
        lyricSession().adjustLyricOffset(currentLyricOffsetMs, deltaMs);
    }

    private void promptDeleteCurrentLyric() {
        if (currentLyricFile == null || !currentLyricFile.isFile()) {
            Toast.makeText(this, ZhConverter.tr("當前曲目無本地 LRC 檔案"), Toast.LENGTH_SHORT).show();
            return;
        }
        final File target = currentLyricFile;
        showEvaEmergencyConfirmDialog(
                "PURGE_LRC",
                "偏移歌詞銷毀確認",
                "確認銷毀本地 LRC 檔案：\n" + target.getName() + "？\n（銷毀後將封鎖該曲自動同調 · 可手動重新接入）",
                "立即執行",
                () -> {
                    boolean deleted = target.delete();
                    if (deleted) {
                        currentLyricFile = null;
                        currentLyrics = new ArrayList<>();
                        lastLyricIndex = -2;
                        PlaybackPrefs.setLyricOffsetMs(MainActivity.this, loadedTrackPath, 0);
                        PlaybackPrefs.setLyricAutoSearchBlocked(MainActivity.this, loadedTrackPath, true);
                        currentLyricOffsetMs = 0;
                        refreshSettingsOffsetUi();
                        lyricRows.removeAllViews();
                        renderEmptyLyricsPanel("已刪除偏移歌詞");
                        updateLyricScrollSpacers();
                        refreshActiveLyricStyle();
                        if (lyricScroll != null) lyricScroll.scrollTo(0, 0);
                        setLyricStatusBase("NO-LRC · 已封鎖自動接駁");
                        Toast.makeText(MainActivity.this, ZhConverter.tr("已刪除偏移歌詞 · 已封鎖該曲自動同調：") + target.getName(), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(MainActivity.this, ZhConverter.tr("銷毀失敗 · 儲存唯讀"), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private LyricsDialogBuilder lyricsDialogBuilder;

    LyricsDialogBuilder getLyricsDialogBuilder() {
        if (lyricsDialogBuilder == null) {
            lyricsDialogBuilder = new LyricsDialogBuilder(MainActivityHosts.lyricsDialogHost(this));
        }
        return lyricsDialogBuilder;
    }

    private void renderEmptyLyricsPanel(String messageText) {
        lyricSession().renderEmptyLyricsPanel(messageText);
    }

    void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
        lyricSession().applyLyrics(lyricFile, parsed, meta);
    }

    int getLyricFontSize(boolean active) {
        boolean combat = PlaybackPrefs.isCombatMode(this);
        int lvl = PlaybackPrefs.getLyricSizeLevel(this);
        if (combat && !isPortraitUi) return active ? 30 : 15;
        if (combat && isPortraitUi) return active ? 26 : 14;
        int fullBoost = (active && isPortraitUi && portraitLyricsExpanded) ? 4 : 0;
        if (lvl == 2) return active ? (22 + fullBoost) : 18;
        if (lvl == 1) return active ? (20 + fullBoost) : 16;
        return active ? (18 + fullBoost) : 14;
    }

    void refreshLyricTextSizes() {
        int effActive = currentLyrics.isEmpty() ? -1 : lastLyricIndex;
        for (int i = 0; i < lyricRows.getChildCount(); i++) {
            View child = lyricRows.getChildAt(i);
            if (!(child instanceof TextView) || (child instanceof Button)) continue;
            TextView tv = (TextView) child;
            tv.setTextSize(getLyricFontSize(i == effActive));
        }
    }

    private TextView makeTelemetryPill(String text, int strokeColor, int fillColor) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(strokeColor == EvaThemeViews.COLOR_PURPLE ? Color.rgb(212, 182, 255) : EvaThemeViews.COLOR_GREEN);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(10.5f);
        tv.setSingleLine(true);
        tv.setPadding(dp(8), dp(3), dp(8), dp(3));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(4));
        gd.setStroke(Math.max(1, dp(1)), strokeColor);
        tv.setBackground(gd);
        return tv;
    }

    void updateAudioSpecPills(String spec) {
        if (spec == null || spec.trim().isEmpty()) {
            specSampleView.setText("44.1kHz");
            specBitrateView.setText("AUDIO");
            specCodecView.setText("LCL-LINK");
            return;
        }
        String[] parts = spec.split("/");
        String s0 = parts.length > 0 ? parts[0].trim() : "44.1kHz";
        String s1 = parts.length > 1 ? parts[1].trim() : "AUDIO";
        String s2 = parts.length > 2 ? parts[2].trim() : "LCL-LINK";
        specSampleView.setText(s0);
        specBitrateView.setText(s1);
        specCodecView.setText(s2);
        if (specInlineView != null) {
            specInlineView.setText(s0 + "  │  " + s1 + "  │  " + s2);
        }
    }

    void addInfoLine(String text, boolean highlight) {
        EvaThemeViews.EvaLyricTextView tv = new EvaThemeViews.EvaLyricTextView(this);
        tv.setTag(text);
        tv.setText(highlight ? "▶ " + text : text);
        tv.setTextColor(highlight ? EvaThemeViews.COLOR_GREEN : EvaThemeViews.COLOR_TEXT_MUTED);
        tv.setTextSize(getLyricFontSize(highlight));
        tv.setTypeface(Typeface.SERIF, highlight ? Typeface.BOLD : Typeface.NORMAL);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(16), dp(5), dp(14), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lyricRows.addView(tv, lp);
    }

    void refreshUiRuntimeFlags() {
        uiCombatModeCached = PlaybackPrefs.isCombatMode(this);
        uiAnimationsEnabledCached = PlaybackPrefs.isAnimationsEnabled(this);
        boolean cl = PlaybackPrefs.isCarLiteMode(this);
        if (hudBg != null) hudBg.setCarLiteMode(cl);
        if (discView != null) discView.setCarLiteMode(cl);
        uiRuntimeFlagsInitialized = true;
    }

    void syncProgressAndLyrics() {
        ProgressLyricSyncer.sync(uiRefs, MainActivityHosts.progressLyricSyncHost(this));
    }

    void refreshActiveLyricRows(int prevIdx, int curIdx) {
        if (lyricRows == null) return;
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean combatCard = uiCombatModeCached;
        if (combatCard || currentLyrics.isEmpty() || prevIdx < 0) {
            refreshActiveLyricStyle();
            return;
        }
        boolean isUnit02 = (currentUiTheme == EvaThemeViews.THEME_UNIT_02);
        boolean isUnit00 = (currentUiTheme == EvaThemeViews.THEME_UNIT_00);
        int count = lyricRows.getChildCount();
        int lo = Math.max(0, Math.min(prevIdx, curIdx) - 4);
        int hi = Math.min(count - 1, Math.max(prevIdx, curIdx) + 4);
        for (int i = lo; i <= hi; i++) {
            applyLyricRowStyle(i, lyricRows.getChildAt(i), curIdx, isUnit02, isUnit00, false);
        }
    }

    void refreshActiveLyricStyle() {
        if (lyricRows == null) return;
        boolean isUnit02 = (currentUiTheme == EvaThemeViews.THEME_UNIT_02);
        boolean isUnit00 = (currentUiTheme == EvaThemeViews.THEME_UNIT_00);
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean combatCard = uiCombatModeCached;
        int effActive = currentLyrics.isEmpty() ? -1 : lastLyricIndex;
        for (int i = 0; i < lyricRows.getChildCount(); i++) {
            applyLyricRowStyle(i, lyricRows.getChildAt(i), effActive, isUnit02, isUnit00, combatCard);
        }
    }

    private void applyLyricRowStyle(int i, View child, int effActive, boolean isUnit02, boolean isUnit00, boolean combatCard) {
        LyricRowStyler.apply(MainActivityHosts.lyricRowStylerHost(this), i, child, effActive, isUnit02, isUnit00, combatCard);
    }

    void updateModeButton(int mode) {
        if (mode == PlayerService.MODE_SHUFFLE) ZhConverter.setText(btnMode, "⇄ 亂數");
        else if (mode == PlayerService.MODE_REPEAT_ONE) ZhConverter.setText(btnMode, "↻ 單體");
        else ZhConverter.setText(btnMode, "↻ 順序");
    }

    Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setTextColor(Color.WHITE);
        b.setBackground(new EvaThemeViews.HexButtonDrawable(fillColor, strokeColor, dp(14), dp(2)));
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        return b;
    }

    GradientDrawable roundedBox(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }


    private void recordUpgradeEventIfNeeded() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            int currCode = pi.versionCode;
            String currName = pi.versionName == null ? "" : pi.versionName;
            int prevCode = PlaybackPrefs.getLastSeenVersionCode(this);
            String prevName = PlaybackPrefs.getLastSeenVersionName(this);
            if (prevCode > 0 && currCode > prevCode && PlaybackPrefs.isLifecycleLogEnabled(this)) {
                File logFile = getLifecycleLogFile();
                if (logFile != null) {
                    String ts = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.US)
                            .format(new java.util.Date());
                    String line = ts + " [MAGI] UPGRADE // "
                            + (prevName.isEmpty() ? ("CODE " + prevCode) : prevName)
                            + " -> " + currName + " (CODE " + currCode + ")\n";
                    boolean append = !logFile.exists() || logFile.length() < 32768L;
                    java.io.FileWriter fw = new java.io.FileWriter(logFile, append);
                    fw.write(line);
                    fw.close();
                }
            }
            if (currCode != prevCode || !currName.equals(prevName)) {
                PlaybackPrefs.saveLastSeenVersion(this, currCode, currName);
            }
        } catch (Exception ignored) {}
    }

    private File getLifecycleLogFile() {
        File dir = getExternalFilesDir(null);
        if (dir == null) dir = getFilesDir();
        return dir == null ? null : new File(dir, "lifecycle.log");
    }

    void showDeadSeaScrollsDialog() {
        DeadSeaScrollsDialog.show(this, isPortraitUi, getLifecycleLogFile());
    }

    private void clearDeadSeaScrollsLog() {
        File logFile = getLifecycleLogFile();
        if (logFile != null && logFile.exists()) {
            logFile.delete();
        }
        Toast.makeText(this, ZhConverter.tr("死海文書已銷毀重置"), Toast.LENGTH_SHORT).show();
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    String formatMs(long ms) {
        return PlayerFormatters.formatMs(ms);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            restoreLastFolderAndScan();
        } else {
            Toast.makeText(this, ZhConverter.tr("存取授權缺失 · 無法讀取檔案"), Toast.LENGTH_LONG).show();
        }
    }

    class BrowserAdapter extends BaseAdapter {
        @Override public int getCount() { return browserItems.size(); }
        @Override public Object getItem(int position) { return browserItems.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            TextView tv = convertView instanceof TextView
                    ? (TextView) convertView : new TextView(MainActivity.this);
            BrowserItem item = browserItems.get(position);
            boolean isPlayingThis = !item.isFolder && item.track != null
                    && item.track.path.equals(loadedTrackPath);
            String prefix = item.isFolder ? "[目錄] " : (isPlayingThis ? "▶ " : "♪ ");
            tv.setText(prefix + item.displayName);
            tv.setTextColor(isPlayingThis ? getUnitAccentColor() : Color.WHITE);
            tv.setTextSize(14);
            tv.setPadding(dp(12), dp(11), dp(12), dp(11));
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            return tv;
        }
    }

    private PlaylistCoordinator playlistCoordinator;

    private PlaylistCoordinator playlistCoord() {
        if (playlistCoordinator == null) {
            playlistCoordinator = new PlaylistCoordinator(MainActivityHosts.playlistHost(this));
        }
        return playlistCoordinator;
    }

    void rebuildPlaylistRowsFromProxy() {
        playlistCoord().rebuildFromQueue();
    }

    private void startBatchLyricDownload(final ArrayList<String> queuePaths) {
        startBatchLyricDownload(queuePaths, false);
    }

    private void startBatchLyricDownload(final ArrayList<String> queuePaths, final boolean overwriteExisting) {
        OnlineLyricsCoordinator.startBatchDownload(new OnlineLyricsCoordinator.BatchHost() {
            @Override public Context getContext() { return MainActivity.this; }
            @Override public java.util.concurrent.ExecutorService networkExecutor() { return networkExecutor; }
            @Override public boolean isDestroyed() { return activityDestroyed; }
            @Override public void runOnUiThread(Runnable r) { MainActivity.this.runOnUiThread(r); }
            @Override public String getLoadedTrackPath() { return loadedTrackPath; }
            @Override public MetadataHelper.TrackMeta getCurrentMeta() { return currentMeta; }
            @Override public Button btnBatchLyrics() { return btnBatchLyrics; }
            @Override public TextView batchLyricStatusView() { return batchLyricStatusView; }
            @Override public java.util.concurrent.atomic.AtomicBoolean batchLyricCancel() { return batchLyricCancel; }
            @Override public boolean isBatchRunning() { return batchLyricRunning; }
            @Override public void setBatchRunning(boolean running) { batchLyricRunning = running; }
            @Override public void onBatchStart(int total) { lyricsController.startBatch(total); }
            @Override public void onBatchStep(boolean added) { lyricsController.recordBatchStep(added); }
            @Override public void onBatchFinish() { lyricsController.finishBatch(); }
            @Override public void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
                MainActivity.this.applyLyrics(lyricFile, parsed, meta);
            }
            @Override public void showToast(String message) { Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show(); }
        }, queuePaths, overwriteExisting);
    }

    private void dismissEmergencyOverlay() {
        if (emergencyCardView != null) {
            emergencyCardView.animate().cancel();
            emergencyCardView = null;
        }
        emergencyBgView = null;
        if (emergencyOverlay != null) {
            FrameLayout ov = emergencyOverlay;
            emergencyOverlay = null;
            if (ov.getParent() instanceof ViewGroup) {
                ((ViewGroup) ov.getParent()).removeView(ov);
            }
            ov.removeAllViews();
            applySystemBarsPreference();
        }
    }

    private UpdateUiCoordinator updateUiCoordinator;

    private UpdateUiCoordinator updateUiCoord() {
        if (updateUiCoordinator == null) {
            updateUiCoordinator = new UpdateUiCoordinator(MainActivityHosts.updateUiHost(this));
        }
        return updateUiCoordinator;
    }

    private void scheduleSilentUpdateCheck() {
        updateUiCoord().scheduleSilentUpdateCheck();
    }

    void refreshSettingsUpdateFooter() {
        updateUiCoord().refreshSettingsUpdateFooter();
    }

    void handleTrioUpdateClick() {
        if (AppUpdateManager.isDownloading()) {
            if (cachedUpdateInfo != null) {
                Toast.makeText(this, ZhConverter.tr("正在後台下載更新 " + cachedUpdateInfo.tagName + "..."), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (cachedUpdateInfo != null) {
            showUpdateEmergencyOverlay(cachedUpdateInfo);
            return;
        }
        if (updateCheckingUi) return;
        updateCheckingUi = true;
        refreshSettingsUpdateFooter();
        AppUpdateManager.checkForUpdates(this, true, new AppUpdateManager.CheckCallback() {
            @Override public void onUpdateAvailable(AppUpdateManager.UpdateInfo info) {
                if (activityDestroyed) return;
                updateCheckingUi = false;
                cachedUpdateInfo = info;
                updateTrioArmed = true;
                refreshSettingsUpdateFooter();
                showUpdateEmergencyOverlay(info);
            }
            @Override public void onNoUpdate(String currentVersion) {
                if (activityDestroyed) return;
                updateCheckingUi = false;
                updateTrioArmed = false;
                refreshSettingsUpdateFooter();
                Toast.makeText(MainActivity.this,
                        ZhConverter.tr("已是最新版本：v" + currentVersion), Toast.LENGTH_SHORT).show();
            }
            @Override public void onError(String message) {
                if (activityDestroyed) return;
                updateCheckingUi = false;
                refreshSettingsUpdateFooter();
                Toast.makeText(MainActivity.this,
                        ZhConverter.tr("版本檢查失敗：" + message), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showUpdateEmergencyOverlay(final AppUpdateManager.UpdateInfo info) {
        UpdateEmergencyOverlay.show(new UpdateEmergencyOverlay.Host() {
            @Override public Context getUiContext() { return MainActivity.this; }
            @Override public int dp(int value) { return MainActivity.this.dp(value); }
            @Override public boolean isDestroyed() { return activityDestroyed; }
            @Override public FrameLayout rootFrame() { return rootFrame; }
            @Override public Button makeDrawerChamferButton(String text, boolean active, View.OnClickListener click) {
                return MainActivity.this.makeDrawerChamferButton(text, active, click);
            }
            @Override public int getStatusBarHeightFallback() { return MainActivity.this.getStatusBarHeightFallback(); }
            @Override public void dismissEmergencyOverlay() { MainActivity.this.dismissEmergencyOverlay(); }
            @Override public void onOverlayCreated(FrameLayout root, LinearLayout card,
                                                   EvaEmergencyAlertBackdropView bg, int insetTop) {
                emergencyOverlay = root;
                emergencyCardView = card;
                emergencyBgView = bg;
                emgInsetT = insetTop;
                emgInsetB = 0; emgInsetL = 0; emgInsetR = 0;
            }
            @Override public void updateEmergencyCardLayout() { MainActivity.this.updateEmergencyCardLayout(); }
            @Override public void applySystemBarsPreference() { MainActivity.this.applySystemBarsPreference(); }
            @Override public void showToast(String message, int duration) {
                Toast.makeText(MainActivity.this, message, duration).show();
            }
        }, info);
    }

    private void showEvaEmergencyConfirmDialog(String codeLine, String targetTitle, String message,
                                               String confirmLabel, final Runnable onConfirm) {
        showEvaEmergencyConfirmDialog(codeLine, targetTitle, message, confirmLabel, onConfirm, null, null);
    }

    private void showEvaEmergencyConfirmDialog(String codeLine, String targetTitle, String message,
                                               String confirmLabel, final Runnable onConfirm,
                                               String secondaryLabel, final Runnable onSecondary) {
        EvaEmergencyConfirmDialog.show(new EvaEmergencyConfirmDialog.Host() {
            @Override public Context getUiContext() { return MainActivity.this; }
            @Override public int dp(int value) { return MainActivity.this.dp(value); }
            @Override public FrameLayout rootFrame() { return rootFrame; }
            @Override public Button makeDrawerChamferButton(String text, boolean active, View.OnClickListener click) {
                return MainActivity.this.makeDrawerChamferButton(text, active, click);
            }
            @Override public int getStatusBarHeightFallback() { return MainActivity.this.getStatusBarHeightFallback(); }
            @Override public void dismissEmergencyOverlay() { MainActivity.this.dismissEmergencyOverlay(); }
            @Override public void onOverlayCreated(FrameLayout root, LinearLayout card,
                                                   EvaEmergencyAlertBackdropView bg, int insetTop) {
                emergencyOverlay = root;
                emergencyCardView = card;
                emergencyBgView = bg;
                emgInsetT = insetTop;
                emgInsetB = 0; emgInsetL = 0; emgInsetR = 0;
            }
            @Override public void onSafeInsetsChanged(int insetTop, int insetBottom, int insetLeft, int insetRight) {
                emgInsetT = insetTop;
                emgInsetB = insetBottom;
                emgInsetL = insetLeft;
                emgInsetR = insetRight;
            }
            @Override public void updateEmergencyCardLayout() { MainActivity.this.updateEmergencyCardLayout(); }
            @Override public void applySystemBarsPreference() { MainActivity.this.applySystemBarsPreference(); }
        }, codeLine, targetTitle, message, confirmLabel, onConfirm, secondaryLabel, onSecondary);
    }

    private void updateEmergencyCardLayout() {
        if (emergencyOverlay == null || emergencyCardView == null || emergencyBgView == null) return;
        int w = emergencyOverlay.getWidth() > 0 ? emergencyOverlay.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int h = emergencyOverlay.getHeight() > 0 ? emergencyOverlay.getHeight() : getResources().getDisplayMetrics().heightPixels;
        if (w <= 0 || h <= 0) return;
        boolean portrait = h > w;
        int availW = Math.max(1, w - emgInsetL - emgInsetR);
        int availH = Math.max(1, h - emgInsetT - emgInsetB);
        boolean compactLand = !portrait && availH < dp(430);
        int padV = dp(compactLand ? 10 : 16);
        emergencyCardView.setPadding(dp(compactLand ? 16 : 20), padV, dp(compactLand ? 16 : 20), padV);
        int cardW = portrait ? Math.round(availW * 0.88f) : Math.min(dp(440), Math.round(availW * 0.62f));
        int maxCardW = Math.max(dp(220), availW - dp(16));
        if (cardW > maxCardW) cardW = maxCardW;

        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) emergencyCardView.getLayoutParams();
        lp.width = cardW;
        int safeCenterX = Math.round(emergencyBgView.getSafeCenterX(w));
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        int minLeft = emgInsetL + dp(8);
        int maxLeft = Math.max(minLeft, w - emgInsetR - cardW - dp(8));
        lp.leftMargin = Math.max(minLeft, Math.min(maxLeft, safeCenterX - cardW / 2));
        lp.rightMargin = 0;
        lp.bottomMargin = emgInsetB;

        emergencyCardView.measure(
                View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(availH, View.MeasureSpec.AT_MOST));
        int cardH = emergencyCardView.getMeasuredHeight();

        int headerBottom = Math.round(emergencyBgView.getHeaderBottomPx(w, h));
        int footerTop = Math.round(emergencyBgView.getFooterTopPx(w, h));
        int safeZoneTop = headerBottom + dp(compactLand ? 4 : 8);
        int safeZoneBottom = footerTop - dp(compactLand ? 4 : 8);
        if (safeZoneBottom - safeZoneTop >= cardH) {
            lp.topMargin = safeZoneTop + ((safeZoneBottom - safeZoneTop - cardH) / 2);
        } else {
            // Prioritize keeping the MAGI 3-unit strip uncovered even on ultra-short screens
            lp.topMargin = Math.max(emgInsetT + dp(4), Math.min(safeZoneTop, h - emgInsetB - cardH - dp(4)));
        }
        emergencyCardView.setLayoutParams(lp);
    }

    private ArrayList<String> getCurrentFavoritesRaw() {
        return svcFavorites != null ? new ArrayList<>(svcFavorites) : PlaybackPrefs.getFavorites(this);
    }

    private boolean isFavoriteSynced(String path) {
        if (path == null || path.isEmpty()) return false;
        return svcFavorites != null ? svcFavorites.contains(path) : PlaybackPrefs.isFavorite(this, path);
    }

    private ArrayList<String> getExistingFavorites() {
        ArrayList<String> raw = getCurrentFavoritesRaw();
        ArrayList<String> out = new ArrayList<>();
        for (String p : raw) {
            if (p != null && !p.isEmpty() && new File(p).exists()) out.add(p);
        }
        return out;
    }

    private void toggleFavoritePath(String path) {
        if (path == null || path.isEmpty()) return;
        // Single-owner write inside :playback process to avoid cross-process SharedPreferences races (H2)
        boolean willAdd = !isFavoriteSynced(path);
        ArrayList<String> local = getCurrentFavoritesRaw();
        if (willAdd) {
            if (!local.contains(path)) local.add(0, path);
        } else {
            local.remove(path);
        }
        svcFavorites = local;
        Intent cmd = new Intent(this, PlayerService.class);
        cmd.setAction(PlayerService.ACTION_TOGGLE_FAV);
        cmd.putExtra("path", path);
        sendPlayerCmd(cmd);
        refreshFavoriteIndicators();
        if (activeDrawerTab == 1 && playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE) {
            refreshFavoritesData();
        } else if (playlistAdapter != null) {
            playlistAdapter.notifyDataSetChanged();
        }
        if (inlinePlaylistAdapter != null) {
            inlinePlaylistAdapter.notifyDataSetChanged();
        }
        Toast.makeText(this, ZhConverter.tr(willAdd ? "已封存至精選檔案" : "已移出精選檔案"), Toast.LENGTH_SHORT).show();
    }

    void refreshFavoriteIndicators() {
        boolean isFavNow = isFavoriteSynced(loadedTrackPath);
        if (mainFavBtn != null) {
            mainFavBtn.setImageResource(isFavNow ? R.drawable.ic_notif_heart_filled : R.drawable.ic_notif_heart_outline);
            mainFavBtn.setColorFilter(isFavNow ? Color.rgb(255, 77, 106) : EvaThemeViews.COLOR_TEXT_MUTED, PorterDuff.Mode.SRC_IN);
        }
        int favCount = getExistingFavorites().size();
        if (btnFavorites != null) {
            ZhConverter.setText(btnFavorites, favCount > 0 ? "♡ 精選 (" + favCount + ")" : "♡ 精選");
        }
        if (tabFavBtn != null) {
            tabFavBtn.setText(ZhConverter.tr("精選檔案 (" + favCount + ")"));
        }
        if (favHeaderTitle != null) {
            int headerCount = favViewMode == 0 ? favCount : allFavRows.size();
            favHeaderTitle.setText(getFavViewModeLabel() + " (" + headerCount + ")");
        }
        if (btnRecentList != null) setDrawerChamferHighlight(btnRecentList, favViewMode == 1);
        if (btnMostList != null) setDrawerChamferHighlight(btnMostList, favViewMode == 2);
        if (btnClearFav != null) btnClearFav.setVisibility(favViewMode == 0 ? View.VISIBLE : View.GONE);
        if (favFilterInput != null) {
            favFilterInput.setHint("檢索" + getFavViewModeLabel() + "…");
        }
        refreshDrawerSourceBanner();
    }

    void refreshFavoritesData() {
        allFavRows.clear();
        ArrayList<String> favs = getCurrentFavTabPaths();
        for (int i = 0; i < favs.size(); i++) {
            String p = favs.get(i);
            String name = LibraryScanner.stripExt(new File(p).getName());
            ScanCacheStore.CacheEntry meta = cachedTrackMeta.get(p);
            String title = (meta != null && !meta.title.isEmpty()) ? meta.title : name;
            allFavRows.add(new PlaylistRow(i, p, title, meta != null ? meta.artist : "", meta != null ? meta.album : "", name));
        }
        refreshFavoriteIndicators();
        String query = favFilterInput != null ? favFilterInput.getText().toString() : "";
        applyFavFilter(query);
    }

    private void applyFavFilter(String query) {
        filteredFavRows.clear();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (PlaylistRow r : allFavRows) {
            if (q.isEmpty() || r.title.toLowerCase(Locale.ROOT).contains(q)) {
                filteredFavRows.add(r);
            }
        }
        if (favAdapter != null) favAdapter.notifyDataSetChanged();
    }

    private View buildTrackRowWithHeart(View convertView, PlaylistRow row, boolean isCurrent, String prefix, boolean isFav) {
        final String rowPath = row.path;
        String displayTitle = (row.title != null && !row.title.isEmpty()) ? row.title : LibraryScanner.stripExt(new File(row.path).getName());
        return TrackRowFactory.buildTrackRowWithHeart(
                MainActivity.this,
                convertView,
                displayTitle,
                durationCacheMs.get(row.path),
                isCurrent,
                prefix,
                isFav,
                getUnitAccentColor(),
                v -> toggleFavoritePath(rowPath));
    }

    void refreshInlinePlaylistNow(boolean scrollToCurrent) {
        rebuildInlineActiveRows();
        if (inlinePlaylistAdapter != null) {
            inlinePlaylistAdapter.notifyDataSetChanged();
        }
        if (scrollToCurrent && inlinePlaylistView != null) {
            int curPos = findCurrentInRows(inlineActiveRows);
            if (curPos >= 0) {
                scrollListViewToPosition(inlinePlaylistView, curPos);
            }
        }
    }

    private void rebuildInlineActiveRows() {
        inlineActiveRows.clear();
        inlineActivePaths.clear();
        inlineActiveSource = "main";
        // Always read live cross-process broadcast mirror (never stale SharedPreferences cache!)
        String src = (svcActiveQueueSource == null) ? "" : svcActiveQueueSource.trim();
        ArrayList<String> tempPaths = null;
        if ("favorites".equals(src)) {
            tempPaths = svcFavorites;
        } else if ("recent".equals(src)) {
            tempPaths = svcRecentPaths;
        } else if ("most".equals(src)) {
            tempPaths = svcMostPlayedPaths;
        } else if (!src.isEmpty() && !"main".equals(src)) {
            tempPaths = PlaybackPrefs.getActiveTempQueue(this);
        }
        if (tempPaths != null && !tempPaths.isEmpty()) {
            inlineActiveSource = src;
            inlineActivePaths.addAll(tempPaths);
            TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(this);
            java.util.Map<String, TrackMetaOverrideStore.Record> ovMap = ovStore != null ? ovStore.getAllMap() : null;
            for (int i = 0; i < tempPaths.size(); i++) {
                String p = tempPaths.get(i);
                String name = LibraryScanner.stripExt(new File(p).getName());
                ScanCacheStore.CacheEntry meta = cachedTrackMeta.get(p);
                String title = (meta != null && !meta.title.isEmpty()) ? meta.title : name;
                String artist = meta != null ? meta.artist : "";
                String album = meta != null ? meta.album : "";
                if (ovMap != null) {
                    TrackMetaOverrideStore.Record ov = ovMap.get(p);
                    if (ov != null) {
                        if (ov.title != null && !ov.title.isEmpty()) title = ov.title;
                        if (ov.artist != null && !ov.artist.isEmpty()) artist = ov.artist;
                        if (ov.album != null && !ov.album.isEmpty()) album = ov.album;
                    }
                }
                inlineActiveRows.add(new PlaylistRow(i, p, title, artist, album, name));
            }
            return;
        }
        inlineActiveRows.addAll(allPlaylistRows);
    }

    private int getInlineAccentColor() {
        if (PlaybackPrefs.isCombatMode(this) || PlaybackPrefs.isEmergencyStripes(this)) {
            return android.graphics.Color.rgb(255, 62, 50);
        }
        return getUnitAccentColor();
    }

    private void smoothScrollAndAnimateInlineCurrent(final String targetPath, final boolean forceScroll) {
        if (inlinePlaylistView == null || inlineActiveRows.isEmpty()) return;
        int pos = -1;
        String resolvedPath = targetPath != null ? targetPath : "";
        if (!resolvedPath.isEmpty()) {
            for (int i = 0; i < inlineActiveRows.size(); i++) {
                PlaylistRow r = inlineActiveRows.get(i);
                if (r != null && resolvedPath.equals(r.path)) {
                    pos = i;
                    break;
                }
            }
        }
        if (pos < 0) {
            pos = findCurrentInRows(inlineActiveRows);
            if (pos >= 0 && pos < inlineActiveRows.size()) {
                PlaylistRow r = inlineActiveRows.get(pos);
                if (r != null && r.path != null) resolvedPath = r.path;
            }
        }
        if (pos < 0) return;

        inlineAnimTargetPath = resolvedPath;
        inlineAnimExpireMs = android.os.SystemClock.uptimeMillis() + 900L;

        final int first = inlinePlaylistView.getFirstVisiblePosition();
        final int last = inlinePlaylistView.getLastVisiblePosition();
        final boolean alreadyVisible = (pos >= first && pos <= last);
        final int targetPos = pos;

        long sinceManual = android.os.SystemClock.uptimeMillis() - inlineLastUserScrollMs;
        boolean skipAutoScroll = !forceScroll && (inlineUserTouching || sinceManual < INLINE_MANUAL_SCROLL_GUARD_MS);

        if (!skipAutoScroll) {
            if (inlinePendingScrollRunnable != null) {
                inlinePlaylistView.removeCallbacks(inlinePendingScrollRunnable);
            }
            inlinePendingScrollRunnable = () -> {
                inlinePendingScrollRunnable = null;
                if (inlinePlaylistView == null || targetPos < 0 || targetPos >= inlineActiveRows.size()) return;
                int centerOffset = Math.max(0, (inlinePlaylistView.getHeight() - dp(54)) / 2);
                inlineProgrammaticScroll = true;
                inlineProgrammaticUntilMs = android.os.SystemClock.uptimeMillis() + 520L;
                if (PlaybackPrefs.isAnimationsEnabled(MainActivity.this)) {
                    inlinePlaylistView.smoothScrollToPositionFromTop(targetPos, centerOffset, 280);
                } else {
                    inlinePlaylistView.setSelectionFromTop(targetPos, centerOffset);
                }
            };
            inlinePlaylistView.post(inlinePendingScrollRunnable);
        }

        if (alreadyVisible && PlaybackPrefs.isAnimationsEnabled(this)) {
            final int childIdx = pos - first;
            final String animPathCopy = resolvedPath;
            inlinePlaylistView.post(() -> {
                if (inlinePlaylistView == null) return;
                View child = inlinePlaylistView.getChildAt(childIdx);
                if (child != null && animPathCopy.equals(inlineAnimTargetPath)) {
                    inlineAnimTargetPath = "";
                    playInlineRowEffect(child, getInlineAccentColor());
                }
            });
        }
    }

    private void playInlineRowEffect(final View rowView, final int accentColor) {
        if (rowView == null || !PlaybackPrefs.isAnimationsEnabled(this)) return;
        android.animation.ValueAnimator prevBounce = inlineRowBounceAnimators.remove(rowView);
        if (prevBounce != null) prevBounce.cancel();
        android.animation.ValueAnimator prevSweepAnim = inlineRowSweepAnimators.remove(rowView);
        if (prevSweepAnim != null) prevSweepAnim.cancel();
        if (Build.VERSION.SDK_INT >= 18) {
            android.graphics.drawable.Drawable prevSweep = inlineRowSweepDrawables.remove(rowView);
            if (prevSweep != null) rowView.getOverlay().remove(prevSweep);
        }
        rowView.animate().cancel();
        rowView.setTranslationX(0f);
        rowView.setScaleX(0.96f);
        rowView.setScaleY(0.96f);
        rowView.setAlpha(0.55f);

        // C: Terminal bounce (scale 0.96 -> 1.015 -> 1.0, alpha 0.55 -> 1.0)
        final android.animation.ValueAnimator bounce = android.animation.ValueAnimator.ofFloat(0f, 1f);
        bounce.setDuration(300L);
        bounce.addUpdateListener(anim -> {
            float t = (Float) anim.getAnimatedValue();
            float s;
            float a;
            if (t < 0.6f) {
                float p = t / 0.6f;
                s = 0.96f + (1.015f - 0.96f) * p;
                a = 0.55f + 0.45f * p;
            } else {
                float p = (t - 0.6f) / 0.4f;
                s = 1.015f - (1.015f - 1.0f) * p;
                a = 1.0f;
            }
            rowView.setScaleX(s);
            rowView.setScaleY(s);
            rowView.setAlpha(a);
        });
        bounce.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                rowView.setScaleX(1f);
                rowView.setScaleY(1f);
                rowView.setAlpha(1f);
                inlineRowBounceAnimators.remove(rowView);
            }
            @Override public void onAnimationCancel(android.animation.Animator animation) {
                rowView.setScaleX(1f);
                rowView.setScaleY(1f);
                rowView.setAlpha(1f);
                inlineRowBounceAnimators.remove(rowView);
            }
        });
        inlineRowBounceAnimators.put(rowView, bounce);
        bounce.start();

        // B: Energy beam sweep across the active row (ViewOverlay API 18+, safe fallback below)
        if (Build.VERSION.SDK_INT >= 18) {
            final int w = rowView.getWidth();
            final int h = rowView.getHeight();
            if (w > 0 && h > 0) {
                final float beamW = Math.max(dp(38), w * 0.30f);
                final float slant = h * 0.45f;
                final android.graphics.Paint beamPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                final android.graphics.Path beamPath = new android.graphics.Path();
                final float[] prog = new float[]{0f};
                final int r = android.graphics.Color.red(accentColor);
                final int g = android.graphics.Color.green(accentColor);
                final int b = android.graphics.Color.blue(accentColor);
                final android.graphics.drawable.Drawable sweep = new android.graphics.drawable.Drawable() {
                    @Override public void draw(android.graphics.Canvas canvas) {
                        float p = prog[0];
                        float startX = -beamW - slant + p * (w + beamW + slant * 2f);
                        int alpha = Math.round(120f * (1f - Math.abs(p - 0.5f) * 1.35f));
                        if (alpha < 0) alpha = 0;
                        beamPaint.setShader(new android.graphics.LinearGradient(
                                startX, 0f, startX + beamW, 0f,
                                new int[]{
                                        android.graphics.Color.argb(0, r, g, b),
                                        android.graphics.Color.argb(alpha, r, g, b),
                                        android.graphics.Color.argb(0, r, g, b)
                                },
                                new float[]{0f, 0.5f, 1f},
                                android.graphics.Shader.TileMode.CLAMP));
                        beamPath.reset();
                        beamPath.moveTo(startX + slant, 0f);
                        beamPath.lineTo(startX + beamW + slant, 0f);
                        beamPath.lineTo(startX + beamW, h);
                        beamPath.lineTo(startX, h);
                        beamPath.close();
                        canvas.drawPath(beamPath, beamPaint);
                    }
                    @Override public void setAlpha(int alpha) {}
                    @Override public void setColorFilter(android.graphics.ColorFilter colorFilter) {}
                    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
                };
                sweep.setBounds(0, 0, w, h);
                rowView.getOverlay().add(sweep);
                inlineRowSweepDrawables.put(rowView, sweep);
                final android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
                va.setDuration(420L);
                va.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
                va.addUpdateListener(anim -> {
                    prog[0] = (Float) anim.getAnimatedValue();
                    sweep.invalidateSelf();
                });
                va.addListener(new android.animation.AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(android.animation.Animator animation) {
                        rowView.getOverlay().remove(sweep);
                        inlineRowSweepDrawables.remove(rowView);
                        inlineRowSweepAnimators.remove(rowView);
                    }
                    @Override public void onAnimationCancel(android.animation.Animator animation) {
                        rowView.getOverlay().remove(sweep);
                        inlineRowSweepDrawables.remove(rowView);
                        inlineRowSweepAnimators.remove(rowView);
                    }
                });
                inlineRowSweepAnimators.put(rowView, va);
                va.start();
            }
        }
    }

    class InlinePlaylistAdapter extends BaseAdapter {
        @Override public int getCount() { return inlineActiveRows.size(); }
        @Override public Object getItem(int position) { return inlineActiveRows.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            PlaylistRow row = inlineActiveRows.get(position);
            String activePath = (inlinePendingPath != null && !inlinePendingPath.isEmpty())
                    ? inlinePendingPath : loadedTrackPath;
            boolean isCurrent = (row.path != null && row.path.equals(activePath))
                    || ("main".equals(inlineActiveSource)
                            && (inlinePendingPath == null || inlinePendingPath.isEmpty())
                            && row.queueIndex == svcQueueIndex);
            String prefix = isCurrent ? "▶ " : ((position + 1) + ". ");
            boolean isFav = isFavoriteSynced(row.path);
            final View rowView = buildTrackRowWithHeart(convertView, row, isCurrent, prefix, isFav);
            if (isCurrent && !inlineAnimTargetPath.isEmpty()
                    && inlineAnimTargetPath.equals(row.path)
                    && android.os.SystemClock.uptimeMillis() <= inlineAnimExpireMs) {
                inlineAnimTargetPath = "";
                rowView.post(() -> playInlineRowEffect(rowView, getInlineAccentColor()));
            }
            return rowView;
        }
    }

    class PlaylistAdapter extends BaseAdapter {
        @Override public int getCount() { return filteredPlaylistRows.size(); }
        @Override public Object getItem(int position) { return filteredPlaylistRows.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            PlaylistRow row = filteredPlaylistRows.get(position);
            boolean isCurrent = row.queueIndex == svcQueueIndex;
            String prefix = isCurrent ? "▶ " : ((row.queueIndex + 1) + ". ");
            boolean isFav = isFavoriteSynced(row.path);
            return buildTrackRowWithHeart(convertView, row, isCurrent, prefix, isFav);
        }
    }

    class FavAdapter extends BaseAdapter {
        @Override public int getCount() { return filteredFavRows.size(); }
        @Override public Object getItem(int position) { return filteredFavRows.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            PlaylistRow row = filteredFavRows.get(position);
            boolean isCurrent = row.path != null && row.path.equals(loadedTrackPath);
            String prefix = isCurrent ? "▶ " : ((position + 1) + ". ");
            return buildTrackRowWithHeart(convertView, row, isCurrent, prefix, true);
        }
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (PlaybackPrefs.getRingStyle(this) != 0) {
            boolean anyOverlay = (playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE)
                    || (settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE)
                    || (emergencyOverlay != null && emergencyOverlay.getVisibility() == View.VISIBLE);
            if (!anyOverlay && ev != null) {
                int act = ev.getActionMasked();
                int screenH = getResources().getDisplayMetrics().heightPixels;
                if (act == MotionEvent.ACTION_DOWN) {
                    float x = ev.getRawX();
                    float y = ev.getRawY();
                    // Only arm upward settings swipe inside visible bottomDockBar (never on lyrics/playlist!)
                    boolean inZone = false;
                    if (!PlaybackPrefs.isImmersiveMusicMode(this)
                            && bottomDockBar != null
                            && bottomDockBar.getVisibility() == View.VISIBLE
                            && y <= screenH - dp(20)) {
                        android.graphics.Rect dockRect = new android.graphics.Rect();
                        if (bottomDockBar.getGlobalVisibleRect(dockRect)) {
                            inZone = dockRect.contains(Math.round(x), Math.round(y));
                        }
                    }
                    settingsSwipeArmed = inZone;
                    settingsSwipeStartX = x;
                    settingsSwipeStartY = y;
                } else if (act == MotionEvent.ACTION_MOVE && settingsSwipeArmed) {
                    float dy = ev.getRawY() - settingsSwipeStartY;
                    float dx = ev.getRawX() - settingsSwipeStartX;
                    if (dy < -dp(54) && Math.abs(dy) > Math.abs(dx) * 1.4f) {
                        settingsSwipeArmed = false;
                        openSettingsDrawer(null);
                        MotionEvent cancel = MotionEvent.obtain(ev);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        return true;
                    }
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    settingsSwipeArmed = false;
                }
            } else {
                settingsSwipeArmed = false;
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override protected void onResume() {
        super.onResume();
        PlaybackPrefs.setUiInForeground(this, true);
        if (trackTitleView != null) trackTitleView.setSelected(true);
        if (trackSubView != null) trackSubView.setSelected(true);
        if (combatMiniTitleView != null) combatMiniTitleView.setSelected(true);
        refreshUiRuntimeFlags();
        boolean animOn = uiAnimationsEnabledCached;
        boolean playing = svcPlaying || PlaybackPrefs.getLastPlaying(this);
        if (eggQuoteView != null) eggQuoteView.setSelected(true);
        final int resumeGen = animCoordinator.onResumeStart();
        if (pendingResumeSpinRunnable != null) {
            uiHandler.removeCallbacks(pendingResumeSpinRunnable);
            pendingResumeSpinRunnable = null;
        }
        final boolean legacyCarResume = BuildConfig.HAS_CAR_LITE_MODE || Build.VERSION.SDK_INT <= 22;
        if (legacyCarResume && discAnimator != null && Build.VERSION.SDK_INT >= 19 && discAnimator.isRunning()) {
            discAnimator.pause();
        }
        if (discView != null) {
            discView.resetRotationClock();
        }
        // Serialize the full queue if main queue or active temp queue mirror is empty.
        boolean needFullQ = (svcQueue == null || svcQueue.isEmpty());
        if (!needFullQ) {
            String activeSrcR = (svcActiveQueueSource == null) ? "" : svcActiveQueueSource.trim();
            if ("favorites".equals(activeSrcR) && (svcFavorites == null || svcFavorites.isEmpty())) needFullQ = true;
            else if ("recent".equals(activeSrcR) && (svcRecentPaths == null || svcRecentPaths.isEmpty())) needFullQ = true;
            else if ("most".equals(activeSrcR) && (svcMostPlayedPaths == null || svcMostPlayedPaths.isEmpty())) needFullQ = true;
        }
        requestPlayerState(needFullQ, true);
        refreshInlinePlaylistNow(false);
        uiHandler.removeCallbacks(uiTicker);
        uiHandler.removeCallbacks(lyricDeleteHoldTask);
        pendingResumeSpinRunnable = () -> {
            pendingResumeSpinRunnable = null;
            if (!animCoordinator.onResumeDeferFired(resumeGen, activityDestroyed)) return;
            boolean liveAnim = uiAnimationsEnabledCached;
            boolean livePlaying = svcPlaying || PlaybackPrefs.getLastPlaying(MainActivity.this);
            if (hudBg != null) hudBg.setAnimationsEnabled(animCoordinator.shouldAnimateHud(liveAnim));
            if (discAnimator != null) {
                if (animCoordinator.shouldAnimate(livePlaying, liveAnim)) {
                    if (!discAnimator.isStarted()) discAnimator.start();
                    else if (Build.VERSION.SDK_INT >= 19 && discAnimator.isPaused()) discAnimator.resume();
                } else if (Build.VERSION.SDK_INT >= 19 && discAnimator.isRunning()) {
                    discAnimator.pause();
                }
            }
            uiHandler.post(uiTicker);
        };
        if (legacyCarResume) {
            uiHandler.postDelayed(pendingResumeSpinRunnable, 96L);
        } else if (discView != null) {
            // Defer animation resume by 1 vsync so the restored cover surface finishes compositing first.
            discView.postOnAnimation(pendingResumeSpinRunnable);
        } else {
            uiHandler.postDelayed(pendingResumeSpinRunnable, 16L);
        }
    }

    @Override protected void onPause() {
        PlaybackPrefs.setUiInForeground(this, false);
        animCoordinator.onPause();
        if (pendingResumeSpinRunnable != null) {
            uiHandler.removeCallbacks(pendingResumeSpinRunnable);
            pendingResumeSpinRunnable = null;
        }
        uiHandler.removeCallbacks(uiTicker);
        uiHandler.removeCallbacks(lyricDeleteHoldTask);
        if (discAnimator != null && discAnimator.isRunning()) {
            discAnimator.pause();
        }
        if (hudBg != null) hudBg.setAnimationsEnabled(false);
        if (discView != null) {
            discView.resetRotationClock();
            if (pendingAtAutoDeployRunnable != null) {
                discView.removeCallbacks(pendingAtAutoDeployRunnable);
                pendingAtAutoDeployRunnable = null;
            }
            discView.cancelPulse();
            discView.resetAtField();
        }
        applyDrawerBackdropBlur(false);
        super.onPause();
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW && discView != null) {
            discView.releaseBakedAtField();
        }
    }

    @Override protected void onDestroy() {
        activityDestroyed = true;
        trackGeneration++;
        displayCoverGeneration++;
        scanGeneration.incrementAndGet();
        pendingQueueReqId = 0L;
        if (activeScanFuture != null) { activeScanFuture.cancel(false); activeScanFuture = null; }
        scanExecutor.shutdownNow();
        if (scanCountAnimator != null) { scanCountAnimator.cancel(); scanCountAnimator = null; }
        if (scanPulseAnimator != null) { scanPulseAnimator.cancel(); scanPulseAnimator = null; }
        dismissEmergencyOverlay();
        uiHandler.removeCallbacks(uiTicker);
        uiHandler.removeCallbacks(lyricDeleteHoldTask);
        if (discAnimator != null) discAnimator.cancel();
        if (hudBg != null) hudBg.releaseLocalHexGlow();
        if (hudBg != null) hudBg.releaseAmbientBlur();
        ioExecutor.shutdownNow();
        networkExecutor.shutdownNow();
        setCoverBitmap(null);
        if (stateReceiver != null) {
            try { unregisterReceiver(stateReceiver); } catch (Exception ignored) {}
        }
        if (storageReceiver != null) {
            try { unregisterReceiver(storageReceiver); } catch (Exception ignored) {}
        }
        if (trackErrorReceiver != null) {
            try { unregisterReceiver(trackErrorReceiver); } catch (Exception ignored) {}
        }
        if (queueResultReceiver != null) {
            try { unregisterReceiver(queueResultReceiver); } catch (Exception ignored) {}
        }
        if (sleepStateReceiver != null) {
            try { unregisterReceiver(sleepStateReceiver); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
