package com.lclsound.player;

import com.lclsound.player.ui.LyricsSyncHelper;
import com.lclsound.player.ui.PlayerFormatters;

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
    private boolean svcPlaying = false;
    private String svcPath = "";
    private String svcActiveQueueSource = "";
    private int svcPlayMode = PlayerService.MODE_LOOP_ALL;
    private String lastPrefetchedNextPath = "";
    private static final class PrefetchedLyrics {
        final File file;
        final long lastModified;
        final List<LyricLine> lines;
        PrefetchedLyrics(File file, long lastModified, List<LyricLine> lines) {
            this.file = file;
            this.lastModified = lastModified;
            this.lines = lines;
        }
    }
    private final java.util.LinkedHashMap<String, PrefetchedLyrics> lyricPrefetchCache =
            new java.util.LinkedHashMap<String, PrefetchedLyrics>(8, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<String, PrefetchedLyrics> eldest) {
                    return size() > 6;
                }
            };
    private int svcDurationMs = 0;
    private int svcPositionMs = 0;
    private long svcStateElapsedMs = 0L;
    private int svcQueueIndex = -1;
    private int svcQueueSize = 0;
    private ArrayList<String> svcQueue = new ArrayList<>();
    private ArrayList<String> svcFavorites = null;
    private ArrayList<String> svcRecentPaths = new ArrayList<>();
    private ArrayList<String> svcMostPlayedPaths = new ArrayList<>();
    private int svcSleepMode = PlayerService.SLEEP_OFF;
    private long svcSleepRemainingMs = 0L;
    private boolean svcSleepFadeActive = false;
    private TextView sleepStatusView;
    private LinearLayout sleepHeadView;
    private TextView sleepHeadTitle;
    private TextView sleepHeadSummary;
    private TextView sleepMiniBadge;
    private boolean sleepPanelExpanded = false;
    private int lastSleepStyleBucket = -1;
    private Button[] sleepModeBtns;

    private final List<BrowserItem> allBrowserItems = new ArrayList<>();
    private final List<BrowserItem> browserItems = new ArrayList<>();
    private String browserFilterText = "";
    private EditText browserSearchInput;
    private TextView syncRatioView;
    private BroadcastReceiver trackErrorReceiver;
    private File currentDir = null;

    // Left folder drawer
    private FrameLayout drawerOverlay;
    private TextView breadcrumbView;
    private Button btnUpDir;
    private TextView storageStatusView;
    private LinearLayout scanHudPanel;
    private View scanAccentBar;
    private View scanPulseDot;
    private TextView scanTitleView;
    private TextView scanCountView;
    private android.animation.ValueAnimator scanCountAnimator;
    private android.animation.ObjectAnimator scanPulseAnimator;
    private int displayedScanCount = 0;
    private volatile boolean activityDestroyed = false;
    private final java.util.concurrent.atomic.AtomicInteger scanGeneration = new java.util.concurrent.atomic.AtomicInteger(0);
    private final java.util.concurrent.ExecutorService scanExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-scan-worker");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    private java.util.concurrent.Future<?> activeScanFuture = null;
    private final java.util.concurrent.ExecutorService ioExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-ui-io");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    private final java.util.concurrent.ExecutorService networkExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-ui-net");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    private final java.util.concurrent.atomic.AtomicLong queueReqSeq = new java.util.concurrent.atomic.AtomicLong(1L);
    private long pendingQueueReqId = 0L;
    private String pendingQueueOp = "";
    private String pendingQueueScope = "";
    private BroadcastReceiver queueResultReceiver;
    private BroadcastReceiver sleepStateReceiver;
    private BrowserAdapter adapter;

    // Right playlist drawer
    private Button btnPlaylist;
    private FrameLayout playlistOverlay;
    private TextView playlistHeaderTitle;
    private EditText playlistFilterInput;
    private TextView playlistFilterCountView;
    private TextView playlistFilterClearBtn;
    private ScanCacheStore scanCacheStore;
    private volatile java.util.Map<String, ScanCacheStore.CacheEntry> cachedTrackMeta =
            new java.util.concurrent.ConcurrentHashMap<>();
    private ListView playlistListView;
    private PlaylistAdapter playlistAdapter;
    private final List<PlaylistRow> allPlaylistRows = new ArrayList<>();
    private final List<PlaylistRow> filteredPlaylistRows = new ArrayList<>();
    private final Map<String, Integer> durationCacheMs = new java.util.LinkedHashMap<String, Integer>(128, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
            return size() > 2048;
        }
    };

    // MAGI HUD Views
    private FrameLayout rootFrame;
    private EvaThemeViews.MagiHudBackgroundView hudBg;
    private EvaThemeViews.LclSyncTurntableView discView;
    private ObjectAnimator discAnimator;
    private Bitmap currentCoverBitmap;
    private ImageView nervLogoView;
    private TextView trackTitleView;
    private TextView trackSubView;
    private LinearLayout specPillsRow;
    private TextView specSampleView;
    private TextView specBitrateView;
    private TextView specCodecView;
    private TextView specInlineView;
    private ProportionalHudLayer hudLayer;
    private Button btnGear;
    private Button btnPrev;
    private Button btnNext;
    private int currentUiTheme = EvaThemeViews.THEME_MAGI_2;
    private TextView lyricStatusView;
    private LinearLayout midCol;
    private LinearLayout bottomDockBar;
    private LinearLayout lyricStatusRow;
    private boolean lastUiPlaying = false;
    private ImageView mainFavBtn;
    private Button btnFavorites;
    private Button tabQueueBtn;
    private Button tabFavBtn;
    private Button tabLibBtn;
    private LinearLayout queuePage;
    private LinearLayout favPage;
    private LinearLayout libPage;
    private TextView favHeaderTitle;
    private EditText favFilterInput;
    private ListView favListView;
    private FavAdapter favAdapter;
    private final ArrayList<PlaylistRow> allFavRows = new ArrayList<>();
    private final ArrayList<PlaylistRow> filteredFavRows = new ArrayList<>();
    private int activeDrawerTab = 0;
    private int favViewMode = 0; // 0=favorites, 1=recent, 2=most played
    private Button btnRecentList;
    private Button btnMostList;
    private Button btnClearFav;
    private Button btnBatchLyrics;
    private TextView batchLyricStatusView;
    private volatile boolean batchLyricRunning = false;
    private final java.util.concurrent.atomic.AtomicBoolean batchLyricCancel = new java.util.concurrent.atomic.AtomicBoolean(false);
    private LinearLayout searchBarRow;
    private EditText searchInput;
    private Button btnRunSearch;
    private Button btnCloseSearch;
    private Button btnViewLog;
    private LinearLayout lyricRows;
    private int lyricRowsGravity = -1;
    private ScrollView lyricScroll;

    private SeekBar seekBar;
    private TextView timeCurView;
    private TextView timeDurView;
    private Button btnLibrary;
    private Button btnCombat;
    private Button btnMode;
    private Button btnPlay;
    private LinearLayout ctrlRow;
    private LinearLayout ctrlRow2;
    private LinearLayout leftZone;
    private LinearLayout centerZone;
    private LinearLayout rightZone;
    private boolean isPortraitUi = false;
    private boolean isNarrowDockUi = false;
    private boolean isCompactSplitUi = false;
    private boolean isUltraShortSplitUi = false;

    private boolean isLowResCarHeadUnit() {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        return !isPortraitUi && (Build.VERSION.SDK_INT <= 22 || (dm.density <= 1.25f && dm.widthPixels <= 1280));
    }

    private float stText(float baseSp) {
        return isLowResCarHeadUnit() ? (baseSp + 2.0f) : baseSp;
    }

    private float hudText(float baseSp) {
        return isLowResCarHeadUnit() ? (baseSp + (baseSp <= 11f ? 2.0f : 1.5f)) : baseSp;
    }

    private int getStatusBarHeightFallback() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) return getResources().getDimensionPixelSize(resId);
        return dp(25);
    }
    private boolean portraitLyricsExpanded = false;
    private View discTapZone;
    private TextView combatMiniTitleView;
    private boolean lastCombatState = false;
    private boolean combatStateInitialized = false;

    private LinearLayout drawerPanel;
    private LinearLayout plPanel;
    private LinearLayout settingsPanel;
    private FrameLayout settingsOverlay;
    private TextView drawerSourceBanner;
    private boolean drawerBackdropBlurred = false;
    private float settingsSwipeStartX = 0f;
    private float settingsSwipeStartY = 0f;
    private boolean settingsSwipeArmed = false;
    private boolean settingsClosing = false;
    private boolean playlistClosing = false;
    private FrameLayout emergencyOverlay;
    private ScrollView settingsScroll;
    private final ArrayList<Runnable> settingsCollapseResetters = new ArrayList<>();
    private final ArrayList<Runnable> settingsThemeRefreshers = new ArrayList<>();
    private final ArrayList<Runnable> drawerThemeRefreshers = new ArrayList<>();
    private Button browserClearFilterBtn;
    private View emergencyCardView;
    private EvaThemeViews.EvaEmergencyAlertBackdropView emergencyBgView;
    private int emgInsetT, emgInsetB, emgInsetL, emgInsetR;
    private String lastAutoSearchedPath = "";

    private boolean isSeeking = false;
    private List<LyricLine> currentLyrics = new ArrayList<>();
    private File currentLyricFile = null;
    private int currentLyricOffsetMs = 0;
    private Runnable settingsOffsetRefresher;
    private Runnable settingsCoverModeRefresher;
    private String lastLyricStatusBase = "";
    private float lyricDownX = 0f;
    private float lyricDownY = 0f;
    private boolean lyricLongHoldFired = false;
    private final Runnable lyricDeleteHoldTask = () -> {
        lyricLongHoldFired = true;
        promptDeleteCurrentLyric();
    };
    private String loadedTrackPath = "";
    // Main-thread generation token prevents stale background track results from repainting a newer track.
    private static final int REQ_PICK_MANUAL_COVER = 4124;
    private String pendingManualCoverPath = "";
    private TextView pendingManualCoverStatus;
    private long trackGeneration = 0L;
    private long displayCoverGeneration = 0L;
    private boolean uiCombatModeCached = false;
    private boolean uiAnimationsEnabledCached = true;
    private Runnable pendingAtAutoDeployRunnable;
    private Runnable pendingResumeSpinRunnable;
    private boolean uiRuntimeFlagsInitialized = false;
    private MetadataHelper.TrackMeta currentMeta = null;
    private String currentDisplayCoverSource = null;
    private String lastEggQuoteIdentity = null;
    private int svcRepeatCount = 1;
    private int svcTrackStartSeq = 0;
    private int svcQueueSwitchSeq = 0;
    private int lastConsumedQueueSwitchSeq = 0;
    private String currentEggQuoteText = "";
    private TextView eggQuoteView;
    private int lastLyricIndex = -2;
    private android.animation.ValueAnimator lyricScrollAnimator;
    private long lyricManualScrollCooldownUntilMs = 0L;
    private Runnable lyricExpandSyncRunnable;
    private AppUpdateManager.UpdateInfo cachedUpdateInfo;
    private boolean updateTrioArmed = false;
    private boolean updateCheckingUi = false;
    private String updateBaseVerName = BuildConfig.VERSION_NAME;
    private TextView updateVerTitleView;
    private TextView updateNewBadgeView;
    private ImageView updateBadgeImgView;
    private TextView updateBadgeLabelView;
    private android.animation.ObjectAnimator updateBadgePulseAnimator;
    private int lastUiTimeCurSec = -1;
    private int lastUiTimeDurSec = -1;
    private int lastUiSeekProg = -1;
    private int lastUiSyncRatioTenths = -1;

    private BroadcastReceiver stateReceiver;
    private BroadcastReceiver storageReceiver;

    private final Handler uiHandler = new Handler(android.os.Looper.getMainLooper());
    private final Runnable uiTicker = new Runnable() {
        @Override public void run() {
            syncProgressAndLyrics();
            uiHandler.postDelayed(this, 350);
        }
    };

    private static final class PlaylistRow {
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

    private boolean sendPlayerCmd(Intent intent) {
        try {
            return startService(intent) != null;
        } catch (Exception e) {
            return false;
        }
    }

    private void sendPlayerAction(String action) {
        Intent i = new Intent(this, PlayerService.class);
        i.setAction(action);
        sendPlayerCmd(i);
    }

    private void requestPlayerState(boolean includeQueue) {
        Intent i = new Intent(this, PlayerService.class);
        i.setAction(PlayerService.ACTION_REQUEST_STATE);
        i.putExtra("includeQueue", includeQueue);
        sendPlayerCmd(i);
    }

    private int getSvcPosition() {
        if (!svcPlaying) return svcPositionMs;
        long delta = Math.max(0L, SystemClock.elapsedRealtime() - svcStateElapsedMs);
        int est = svcPositionMs + (int) delta;
        return svcDurationMs > 0 ? Math.min(est, svcDurationMs) : est;
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleExternalAudioIntent(intent);
    }

    private static final long MAX_EXTERNAL_AUDIO_BYTES = 120L * 1024L * 1024L;

    private void playExternalResolvedPath(String resolvedPath) {
        if (resolvedPath == null || resolvedPath.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr("音訊信號路徑失效"), Toast.LENGTH_SHORT).show();
            return;
        }
        File f = new File(resolvedPath);
        if (!f.isFile() || !f.canRead()) {
            Toast.makeText(this, ZhConverter.tr("音訊檔案無法存取"), Toast.LENGTH_SHORT).show();
            return;
        }
        ArrayList<String> single = new ArrayList<>();
        single.add(f.getAbsolutePath());
        Intent pl = new Intent(this, PlayerService.class);
        pl.setAction(PlayerService.ACTION_PLAY);
        pl.putStringArrayListExtra("paths", single);
        pl.putExtra("index", 0);
        sendPlayerCmd(pl);
    }

    private boolean handleExternalAudioIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return false;
        final Uri uri = intent.getData();
        if (uri == null) return false;
        String scheme = uri.getScheme();
        if ("file".equalsIgnoreCase(scheme)) {
            playExternalResolvedPath(uri.getPath());
            return true;
        }
        if ("content".equalsIgnoreCase(scheme)) {
            ioExecutor.submit(() -> {
                final String resolved = resolveContentAudioUriPath(uri);
                runOnUiThread(() -> {
                    if (!activityDestroyed) playExternalResolvedPath(resolved);
                });
            });
            return true;
        }
        Toast.makeText(this, ZhConverter.tr("音訊信號路徑失效"), Toast.LENGTH_SHORT).show();
        return false;
    }

    private String resolveContentAudioUriPath(Uri uri) {
        if (uri == null) return null;
        Cursor c = null;
        try {
            c = getContentResolver().query(uri,
                    new String[]{MediaStore.Audio.Media.DATA}, null, null, null);
            if (c != null && c.moveToFirst()) {
                int col = c.getColumnIndex(MediaStore.Audio.Media.DATA);
                if (col >= 0) {
                    String p = c.getString(col);
                    if (p != null && !p.isEmpty()) return p;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Exception ignored) {}
        }
        // Fallback for Android 10+ / FileProvider content:// URIs (async, bounded, unique file)
        java.io.InputStream in = null;
        java.io.FileOutputStream out = null;
        File tmp = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) return null;
            String mime = getContentResolver().getType(uri);
            String ext = ".mp3";
            if (mime != null) {
                if (mime.contains("flac")) ext = ".flac";
                else if (mime.contains("wav")) ext = ".wav";
                else if (mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac")) ext = ".m4a";
                else if (mime.contains("ogg")) ext = ".ogg";
            }
            File dir = new File(getCacheDir(), "ext_audio");
            if (!dir.exists()) dir.mkdirs();
            // Prune older temp files keeping at most 2 previous files
            File[] existing = dir.listFiles();
            if (existing != null && existing.length > 2) {
                java.util.Arrays.sort(existing, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
                for (int i = 0; i < existing.length - 2; i++) {
                    if (existing[i].isFile()) existing[i].delete();
                }
            }
            tmp = new File(dir, "ext_" + System.currentTimeMillis() + ext);
            out = new java.io.FileOutputStream(tmp, false);
            byte[] buf = new byte[16384];
            long total = 0L;
            int r;
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > MAX_EXTERNAL_AUDIO_BYTES) {
                    out.close();
                    out = null;
                    tmp.delete();
                    return null;
                }
                out.write(buf, 0, r);
            }
            out.flush();
            return tmp.getAbsolutePath();
        } catch (Exception ignored) {
            if (tmp != null && tmp.exists()) tmp.delete();
            return null;
        } finally {
            if (out != null) try { out.close(); } catch (Exception ignored) {}
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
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

        stateReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                boolean playing = intent.getBooleanExtra("playing", false);
                String path = intent.getStringExtra("path");
                final String nextPath = intent.getStringExtra("nextPath");
                if (nextPath != null && !nextPath.isEmpty() && !nextPath.equals(lastPrefetchedNextPath)) {
                    lastPrefetchedNextPath = nextPath;
                    final android.os.Handler h = (hudBg != null) ? hudBg.getHandler() : null;
                    Runnable prefetchTask = () -> {
                        if (!nextPath.equals(lastPrefetchedNextPath)) return;
                        if (hudBg != null && PlaybackPrefs.isAmbientBlurEnabled(MainActivity.this)) {
                            hudBg.prefetchAmbientBlurForPath(nextPath);
                        }
                        if (!ioExecutor.isShutdown()) ioExecutor.execute(() -> {
                            try {
                                MetadataHelper.getOrLoadCached(MainActivity.this, nextPath);
                                File lf = LyricsParser.findLyrics(new File(nextPath));
                                long lm = (lf != null && lf.isFile()) ? lf.lastModified() : -1L;
                                List<LyricLine> pl = (lf != null) ? LyricsParser.parse(lf) : new ArrayList<>();
                                synchronized (lyricPrefetchCache) {
                                    lyricPrefetchCache.put(nextPath, new PrefetchedLyrics(lf, lm, pl));
                                }
                            } catch (Throwable ignored) {}
                        });
                    };
                    if (hudBg != null) hudBg.postDelayed(prefetchTask, 1800L);
                    else if (h != null) h.postDelayed(prefetchTask, 1800L);
                }
                int mode = intent.getIntExtra("playMode", PlayerService.MODE_LOOP_ALL);
                int qSize = intent.getIntExtra("queueSize", svcQueueSize);
                int qIdx = intent.getIntExtra("queueIndex", svcQueueIndex);
                String srcExtra = intent.getStringExtra("activeQueueSource");
                String nextSrc = srcExtra == null ? "" : srcExtra;
                if (!nextSrc.equals(svcActiveQueueSource)) {
                    svcActiveQueueSource = nextSrc;
                    refreshDrawerSourceBanner();
                }
                int pos = intent.getIntExtra("position", svcPositionMs);
                int dur = intent.getIntExtra("duration", svcDurationMs);
                ArrayList<String> qList = intent.getStringArrayListExtra("queue");
                ArrayList<String> favList = intent.getStringArrayListExtra("favorites");
                ArrayList<String> recentList = intent.getStringArrayListExtra("recentPaths");
                ArrayList<String> mostList = intent.getStringArrayListExtra("mostPlayedPaths");
                if (recentList != null) svcRecentPaths = recentList;
                if (mostList != null) svcMostPlayedPaths = mostList;
                if ((recentList != null || mostList != null) && favViewMode != 0
                        && activeDrawerTab == 1 && playlistOverlay != null
                        && playlistOverlay.getVisibility() == View.VISIBLE) {
                    refreshFavoritesData();
                }
                svcSleepMode = intent.getIntExtra("sleepMode", svcSleepMode);
                svcSleepRemainingMs = intent.getLongExtra("sleepRemainingMs", 0L);
                svcSleepFadeActive = intent.getBooleanExtra("sleepFadeActive", false);
                svcRepeatCount = intent.getIntExtra("repeatCount", 1);
                int newStartSeq = intent.getIntExtra("trackStartSeq", svcTrackStartSeq);
                boolean startedAgain = newStartSeq > svcTrackStartSeq;
                svcTrackStartSeq = newStartSeq;
                svcQueueSwitchSeq = intent.getIntExtra("queueSwitchSeq", svcQueueSwitchSeq);
                updateSleepTimerUI();

                svcPlaying = playing;
                svcPath = path == null ? "" : path;
                svcPlayMode = mode;
                svcQueueSize = qSize;
                svcQueueIndex = qIdx;
                svcPositionMs = Math.max(0, pos);
                svcDurationMs = Math.max(0, dur);
                svcStateElapsedMs = SystemClock.elapsedRealtime();
                if (qList != null) {
                    svcQueue = qList;
                }
                if (favList != null) {
                    svcFavorites = favList;
                    refreshFavoriteIndicators();
                    if (activeDrawerTab == 1 && playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE) {
                        refreshFavoritesData();
                    }
                }

                updateModeButton(mode);
                updatePlayStateUI(playing);
                updatePlaylistButtonCount(qSize);
                if (path != null && !path.equals(loadedTrackPath)) {
                    onTrackChanged(path, playing);
                } else {
                    if (startedAgain && path != null && path.equals(loadedTrackPath) && currentMeta != null) {
                        refreshCurrentTrackDisplayCover();
                    }
                    adapter.notifyDataSetChanged();
                    if (playlistOverlay.getVisibility() == View.VISIBLE) {
                        if (qList != null) rebuildPlaylistRowsFromProxy();
                        else playlistAdapter.notifyDataSetChanged();
                    }
                }
            }
        };
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stateReceiver, new IntentFilter(PlayerService.ACTION_STATE), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, new IntentFilter(PlayerService.ACTION_STATE));
        }

        sleepStateReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (activityDestroyed || intent == null) return;
                svcSleepMode = intent.getIntExtra("sleepMode", svcSleepMode);
                svcSleepRemainingMs = intent.getLongExtra("sleepRemainingMs", 0L);
                svcSleepFadeActive = intent.getBooleanExtra("sleepFadeActive", false);
                updateSleepTimerUI();
            }
        };
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(sleepStateReceiver, new IntentFilter(PlayerService.ACTION_SLEEP_STATE), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(sleepStateReceiver, new IntentFilter(PlayerService.ACTION_SLEEP_STATE));
        }

        queueResultReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (activityDestroyed || intent == null) return;
                long reqId = intent.getLongExtra("reqId", 0L);
                if (reqId <= 0L || reqId != pendingQueueReqId) return;
                pendingQueueReqId = 0L;
                String op = intent.getStringExtra("op");
                boolean ok = intent.getBooleanExtra("ok", false);
                int added = intent.getIntExtra("addedCount", 0);
                int qSize = intent.getIntExtra("queueSize", 0);
                String scope = pendingQueueScope;
                if ("append".equals(op)) {
                    if (ok) {
                        updateScanHud("編隊追加完成",
                                "已實際追加 " + added + " 首（隊列共 " + qSize + " 首）",
                                added, SCAN_TONE_OK, false, false);
                        Toast.makeText(MainActivity.this,
                                ZhConverter.tr("編隊完成 · 實際追加 " + added + " 曲至待命隊列"), Toast.LENGTH_SHORT).show();
                        if (added > 0 && playlistOverlay.getVisibility() == View.VISIBLE) switchDrawerTab(0);
                    } else {
                        updateScanHud("序列寫入失敗",
                                "隊列追加未確認 // " + scope,
                                0, SCAN_TONE_ERROR, false, false);
                        Toast.makeText(MainActivity.this, ZhConverter.tr("隊列追加失敗，請重試"), Toast.LENGTH_SHORT).show();
                    }
                } else if ("play".equals(op)) {
                    if (ok && qSize > 0) {
                        updateScanHud("序列載入完成",
                                "已確認 " + qSize + " 首 · 播放序列就緒",
                                qSize, SCAN_TONE_OK, false, false);
                        Toast.makeText(MainActivity.this,
                                ZhConverter.tr("同步確認 · " + scope + " 已接駁（" + qSize + " 曲）"),
                                Toast.LENGTH_SHORT).show();
                        if (playlistOverlay.getVisibility() == View.VISIBLE) switchDrawerTab(0);
                    } else {
                        updateScanHud("序列寫入失敗",
                                "服務未建立有效隊列 // " + scope,
                                0, SCAN_TONE_ERROR, false, false);
                        Toast.makeText(MainActivity.this, ZhConverter.tr("序列寫入失敗，請重試"), Toast.LENGTH_SHORT).show();
                    }
                }
            }
        };
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(queueResultReceiver, new IntentFilter(PlayerService.ACTION_QUEUE_RESULT), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(queueResultReceiver, new IntentFilter(PlayerService.ACTION_QUEUE_RESULT));
        }

        storageReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String event = intent.getStringExtra("event");
                if (Intent.ACTION_MEDIA_MOUNTED.equals(event)) {
                    Toast.makeText(MainActivity.this, ZhConverter.tr("外部儲存已接駁 · 刷新扇區"), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, ZhConverter.tr("外部儲存已斷開"), Toast.LENGTH_SHORT).show();
                }
                if (currentDir != null && !currentDir.isDirectory()) {
                    currentDir = null;
                }
                refreshBrowser();
                if (playlistOverlay.getVisibility() == View.VISIBLE) {
                    refreshPlaylistData();
                }
            }
        };
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(storageReceiver, new IntentFilter(MediaMountReceiver.ACTION_STORAGE_CHANGED), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(storageReceiver, new IntentFilter(MediaMountReceiver.ACTION_STORAGE_CHANGED));
        }

        trackErrorReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String bad = intent.getStringExtra("name");
                Toast.makeText(MainActivity.this,
                        ZhConverter.tr("⚠ 檔案損毀 · 已跳過：" + (bad == null ? "未登錄曲目" : bad)),
                        Toast.LENGTH_SHORT).show();
            }
        };
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(trackErrorReceiver, new IntentFilter(PlayerService.ACTION_TRACK_ERROR), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(trackErrorReceiver, new IntentFilter(PlayerService.ACTION_TRACK_ERROR));
        }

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

    /**
     * Constrains both onMeasure & onLayout by exact HUD percentages so ScrollView lyrics,
     * middle info/spectrum, top-right Asuka NERV emblem, and bottom controls align cleanly.
     */
    private static final class ProportionalHudLayer extends FrameLayout {
        private int uiTheme = EvaThemeViews.THEME_MAGI_2;
        private View gearView;
        private View nervView;
        private View midPanel;
        private View rightPanel;
        private View bottomPanel;
        private EvaThemeViews.MagiHudBackgroundView hudBgRef;
        private View playBtnRef;
        private View discTapView;
        interface LayoutModeListener {
            void onLayoutModeChanged(boolean portrait, boolean narrowDock, boolean compactSplit, boolean ultraShortSplit);
        }

        private boolean portraitLyricsExpanded = false;
        private boolean combatExpanded = false;
        private LayoutModeListener layoutModeListener;
        private Boolean lastNotifiedPortrait;
        private Boolean lastNotifiedNarrowDock;
        private Boolean lastNotifiedCompactSplit;
        private Boolean lastNotifiedUltraShort;

        void setLayoutModeListener(LayoutModeListener listener) {
            this.layoutModeListener = listener;
        }

        ProportionalHudLayer(Context ctx) {
            super(ctx);
        }

        void setUiTheme(int theme) {
            this.uiTheme = theme;
            requestLayout();
        }

        void setPortraitLyricsExpanded(boolean expanded) {
            if (this.portraitLyricsExpanded != expanded) {
                this.portraitLyricsExpanded = expanded;
                requestLayout();
            }
        }

        void setCombatExpanded(boolean expanded) {
            if (this.combatExpanded != expanded) {
                this.combatExpanded = expanded;
                requestLayout();
            }
        }

        void bindRegions(View gear, View nerv, View mid, View right, View bottom, View discTap) {
            this.gearView = gear;
            this.nervView = nerv;
            this.midPanel = mid;
            this.rightPanel = right;
            this.bottomPanel = bottom;
            this.discTapView = discTap;
        }

        void bindHudBackground(EvaThemeViews.MagiHudBackgroundView bg) {
            this.hudBgRef = bg;
        }

        void bindPlayButton(View playBtn) {
            this.playBtnRef = playBtn;
        }


        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            int h = MeasureSpec.getSize(heightMeasureSpec);
            setMeasuredDimension(w, h);
            if (w <= 0 || h <= 0) return;
            boolean portrait = h > w;
            boolean isFloat = true; // All 3 unit themes share the unified floating skeleton

            float dpLocal = getResources().getDisplayMetrics().density;
            int nervH = Math.round((portrait ? 46f : 56f) * dpLocal);
            int nervW = Math.round(nervH * 420f / 393f);
            boolean isTextSys = (uiTheme != EvaThemeViews.THEME_MAGI_2);
            int gW = Math.round((isTextSys ? 58f : 28f) * dpLocal);
            int gH = Math.round((isTextSys ? 22f : 28f) * dpLocal);
            if (gearView != null) {
                gearView.measure(
                        MeasureSpec.makeMeasureSpec(gW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(gH, MeasureSpec.EXACTLY));
            }
            if (nervView != null) {
                nervView.measure(
                        MeasureSpec.makeMeasureSpec(nervW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(nervH, MeasureSpec.EXACTLY));
            }
            if (midPanel != null) {
                float mw = portrait ? 0.88f : (isFloat ? (0.955f - 0.415f) : (0.650f - 0.345f));
                float mh = portrait ? (isFloat ? 0.160f : 0.185f) : (isFloat ? (0.395f - 0.155f) : (0.730f - 0.220f));
                midPanel.measure(
                        MeasureSpec.makeMeasureSpec(Math.round(w * mw), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.round(h * mh), MeasureSpec.EXACTLY));
            }
            if (rightPanel != null) {
                float pRightH = portraitLyricsExpanded ? 0.640f : (isFloat ? 0.165f : 0.145f);
                float lRightW = combatExpanded ? (0.970f - 0.345f) : (isFloat ? (0.955f - 0.415f) : (0.975f - 0.665f));
                float lRightH = combatExpanded ? (0.735f - 0.215f) : (isFloat ? (0.735f - 0.414f) : (0.725f - 0.27f));
                rightPanel.measure(
                        MeasureSpec.makeMeasureSpec(Math.round(w * (portrait ? 0.88f : lRightW)), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.round(h * (portrait ? pRightH : lRightH)), MeasureSpec.EXACTLY));
            }
            if (discTapView != null) {
                int tw = Math.round(w * (portrait ? 0.62f : 0.29f));
                int th = Math.round(h * (portrait ? 0.34f : 0.50f));
                discTapView.measure(
                        MeasureSpec.makeMeasureSpec(tw, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(th, MeasureSpec.EXACTLY));
            }
            if (bottomPanel != null) {
                float bw = isFloat ? (0.945f - 0.055f) : (portrait ? 0.92f : (0.968f - 0.032f));
                float bh = isFloat ? (portrait ? (0.962f - 0.778f) : (0.962f - 0.768f)) : (portrait ? 0.205f : (0.975f - 0.752f));
                bottomPanel.measure(
                        MeasureSpec.makeMeasureSpec(Math.round(w * bw), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.round(h * bh), MeasureSpec.EXACTLY));
            }
        }

        private void layoutExact(View v, int l, int t, int r, int b) {
            int tw = Math.max(0, r - l);
            int th = Math.max(0, b - t);
            if (v.getMeasuredWidth() != tw || v.getMeasuredHeight() != th) {
                v.measure(
                        MeasureSpec.makeMeasureSpec(tw, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(th, MeasureSpec.EXACTLY));
            }
            v.layout(l, t, r, b);
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int w = right - left;
            int h = bottom - top;
            if (w <= 0 || h <= 0) return;
            boolean portrait = h > w;
            boolean isFloat = true; // All 3 unit themes share the unified floating skeleton

            float dpLocal = getResources().getDisplayMetrics().density;
            boolean widePortraitFold = portrait && ((float) w / h) >= 0.65f;
            boolean foldTriLand = !portrait && ((float) w / h) <= 1.52f && Math.min(w, h) >= Math.round(520f * dpLocal);
            boolean compactPortraitSplit = portrait && h < Math.round(540f * dpLocal);
            int safeHLocal = Math.max(1, h - getPaddingTop() - getPaddingBottom());
            boolean ultraShortSplit = !portrait && (safeHLocal < Math.round(340f * dpLocal)
                    || (w < Math.round(560f * dpLocal) && safeHLocal < Math.round(430f * dpLocal)));
            boolean narrowDock = portrait || w < Math.round(560f * dpLocal);
            boolean compactSplit = compactPortraitSplit || ultraShortSplit || (portrait && h < Math.round(620f * dpLocal));
            if (layoutModeListener != null) {
                if (lastNotifiedPortrait == null
                        || lastNotifiedPortrait != portrait
                        || lastNotifiedNarrowDock != narrowDock
                        || lastNotifiedCompactSplit != compactSplit
                        || lastNotifiedUltraShort != ultraShortSplit) {
                    lastNotifiedPortrait = portrait;
                    lastNotifiedNarrowDock = narrowDock;
                    lastNotifiedCompactSplit = compactSplit;
                    lastNotifiedUltraShort = ultraShortSplit;
                    final LayoutModeListener listener = layoutModeListener;
                    final boolean fp = portrait, fn = narrowDock, fc = compactSplit, fu = ultraShortSplit;
                    post(() -> listener.onLayoutModeChanged(fp, fn, fc, fu));
                }
            }
            int nervW = nervView != null ? nervView.getMeasuredWidth() : Math.round(49f * dpLocal);
            int nervH = nervView != null ? nervView.getMeasuredHeight() : Math.round(46f * dpLocal);
            int pL = getPaddingLeft();
            int pT = getPaddingTop();
            int pR = getPaddingRight();
            int pB = getPaddingBottom();
            int nervRight = w - pR - Math.round(16f * dpLocal);
            int nervLeft = nervRight - nervW;
            int nervTop = pT + Math.round((portrait ? 12f : 8f) * dpLocal);
            if (nervView != null) {
                nervView.layout(nervLeft, nervTop, nervRight, nervTop + nervH);
            }
            if (gearView != null) {
                int gW = gearView.getMeasuredWidth();
                int gH = gearView.getMeasuredHeight();
                int gx = nervLeft - Math.round(10f * dpLocal) - gW;
                int gy = (uiTheme != EvaThemeViews.THEME_MAGI_2)
                        ? (nervTop + nervH - gH - Math.round(2f * dpLocal))
                        : (nervTop + (nervH - gH) / 2);
                gearView.layout(gx, gy, gx + gW, gy + gH);
            }
            int maxBotSafe = h - pB - Math.round(6f * dpLocal);
            int pDockTop;
            int pDockBot = Math.min(Math.round(h * 0.954f), maxBotSafe);
            boolean slimDock = compactSplit;
            if (portrait) {
                if (slimDock) {
                    int exactDockH = Math.round(98f * dpLocal);
                    pDockTop = Math.max(Math.round(h * 0.640f), pDockBot - exactDockH);
                } else {
                    int minDockH = Math.round(136f * dpLocal);
                    pDockTop = Math.min(Math.round(h * 0.790f), Math.max(Math.round(h * 0.640f), pDockBot - minDockH));
                }
            } else {
                int lDockBot = Math.min(Math.round(h * 0.962f), maxBotSafe);
                pDockTop = ultraShortSplit
                        ? Math.max(Math.round(h * 0.680f), lDockBot - Math.round(74f * dpLocal))
                        : (narrowDock
                            ? Math.min(Math.round(h * 0.690f), Math.max(Math.round(h * 0.620f), lDockBot - Math.round(112f * dpLocal)))
                            : Math.round(h * 0.768f));
                pDockBot = lDockBot;
            }
            int computedMidBot = 0;
            if (midPanel != null) {
                if (ultraShortSplit) {
                    midPanel.setVisibility(View.GONE);
                } else {
                    if (midPanel.getVisibility() != View.VISIBLE) midPanel.setVisibility(View.VISIBLE);
                }
                if (portrait) {
                    if (compactPortraitSplit) {
                        int mTopP = Math.round(h * 0.372f);
                        int mBotP = Math.max(Math.round(h * 0.558f), mTopP + Math.round(98f * dpLocal));
                        computedMidBot = mBotP;
                        layoutExact(midPanel, Math.round(w * 0.05f), mTopP,
                                Math.round(w * 0.95f), mBotP);
                    } else if (widePortraitFold) {
                        computedMidBot = Math.round(h * 0.562f);
                        layoutExact(midPanel, Math.round(w * 0.10f), Math.round(h * 0.452f),
                                Math.round(w * 0.90f), computedMidBot);
                    } else {
                        int mTopP = Math.round(h * (isFloat ? 0.415f : 0.428f));
                        int mBotP = Math.max(Math.round(h * (isFloat ? 0.562f : 0.613f)), mTopP + Math.round(118f * dpLocal));
                        computedMidBot = mBotP;
                        layoutExact(midPanel, Math.round(w * 0.06f), mTopP,
                                Math.round(w * 0.94f), mBotP);
                    }
                } else if (isFloat && !ultraShortSplit) {
                    int mRight = Math.min(Math.round(w * 0.955f), w - pR - Math.round(14f * dpLocal));
                    int mTop = foldTriLand
                            ? Math.max(Math.round(h * 0.195f), pT + Math.round(14f * dpLocal))
                            : Math.max(Math.round(h * 0.155f), pT + Math.round(10f * dpLocal));
                    int mBot = Math.round(h * (foldTriLand ? 0.405f : 0.395f));
                    computedMidBot = mBot;
                    layoutExact(midPanel, Math.round(w * 0.415f), mTop, mRight, mBot);
                } else {
                    computedMidBot = Math.round(h * 0.730f);
                    midPanel.layout(Math.round(w * 0.345f), Math.round(h * 0.220f),
                            Math.round(w * 0.650f), computedMidBot);
                }
            }
            if (rightPanel != null) {
                if (portrait) {
                    if (rightPanel.getVisibility() != View.VISIBLE) rightPanel.setVisibility(View.VISIBLE);
                    int rSafeBot = Math.min(Math.round(h * (widePortraitFold ? 0.768f : (compactPortraitSplit ? 0.758f : 0.762f))), pDockTop - Math.round(6f * dpLocal));
                    if (compactPortraitSplit) {
                        int rTop = portraitLyricsExpanded ? Math.round(h * 0.100f) : Math.min(rSafeBot, Math.max(Math.round(h * 0.566f), computedMidBot + Math.round(4f * dpLocal)));
                        layoutExact(rightPanel, Math.round(w * 0.05f), rTop,
                                Math.round(w * 0.95f), rSafeBot);
                    } else if (widePortraitFold) {
                        int rTop = portraitLyricsExpanded ? Math.round(h * 0.115f) : Math.round(h * 0.566f);
                        layoutExact(rightPanel, Math.round(w * 0.10f), rTop,
                                Math.round(w * 0.90f), Math.max(rTop + Math.round(40f * dpLocal), rSafeBot));
                    } else {
                        int rTop = portraitLyricsExpanded ? Math.round(h * 0.120f) : Math.min(rSafeBot, Math.max(Math.round(h * (isFloat ? 0.568f : 0.615f)), computedMidBot + Math.round(6f * dpLocal)));
                        layoutExact(rightPanel, Math.round(w * 0.06f), rTop,
                                Math.round(w * 0.94f), rSafeBot);
                    }
                } else if (combatExpanded) {
                    rightPanel.layout(Math.round(w * 0.345f), Math.round(h * 0.215f),
                            Math.round(w * 0.970f), Math.round(h * 0.735f));
                } else if (isFloat) {
                    if (rightPanel.getVisibility() != View.VISIBLE) rightPanel.setVisibility(View.VISIBLE);
                    int rRight = Math.min(Math.round(w * 0.955f), w - pR - Math.round(14f * dpLocal));
                    if (ultraShortSplit) {
                        int rTopL = Math.max(Math.round(h * 0.180f), pT + Math.round(44f * dpLocal));
                        int rBotL = Math.max(rTopL + Math.round(40f * dpLocal), pDockTop - Math.round(8f * dpLocal));
                        layoutExact(rightPanel, Math.round(w * 0.415f), rTopL, rRight, rBotL);
                    } else {
                        int rBotL = narrowDock ? Math.min(Math.round(h * 0.675f), pDockTop - Math.round(6f * dpLocal)) : Math.round(h * 0.735f);
                        int rTopL = Math.min(rBotL, Math.max(Math.round(h * 0.414f), computedMidBot + Math.round(4f * dpLocal)));
                        layoutExact(rightPanel, Math.round(w * 0.415f), rTopL, rRight, rBotL);
                    }
                } else {
                    rightPanel.layout(Math.round(w * 0.665f), Math.round(h * 0.27f),
                            Math.round(w * 0.970f), Math.round(h * 0.725f));
                }
            }
            if (discTapView != null) {
                if (portrait) {
                    discTapView.layout(Math.round(w * (compactPortraitSplit ? 0.22f : 0.15f)),
                            Math.round(h * 0.085f),
                            Math.round(w * (compactPortraitSplit ? 0.78f : 0.85f)),
                            Math.round(h * (compactPortraitSplit ? 0.375f : 0.435f)));
                } else {
                    int tLeft = Math.max(Math.round(w * 0.035f), pL + Math.round(12f * dpLocal));
                    int tTop = Math.max(Math.round(h * 0.20f), pT + Math.round(46f * dpLocal));
                    discTapView.layout(tLeft, tTop,
                            Math.max(tLeft + Math.round(120f * dpLocal), Math.round(w * 0.345f)), Math.round(h * 0.72f));
                }
            }
            if (hudBgRef != null) {
                if (isFloat && (slimDock || narrowDock)) {
                    float dockPad = ultraShortSplit ? 2f * dpLocal : 4f * dpLocal;
                    hudBgRef.setDockBounds(Math.max(0f, pDockTop - dockPad), Math.min(h, pDockBot + dockPad));
                } else {
                    hudBgRef.setDockBounds(-1f, -1f);
                }
            }
            if (bottomPanel != null) {
                if (isFloat) {
                    if (portrait) {
                        int bTop = pDockTop;
                        int bBot = pDockBot;
                        int pDockL = Math.round(w * 0.055f);
                        int pDockR = Math.round(w * 0.945f);
                        if (widePortraitFold) {
                            int maxDockW = Math.min(pDockR - pDockL, Math.round(h * 0.68f));
                            pDockL = (w - maxDockW) / 2;
                            pDockR = pDockL + maxDockW;
                        }
                        layoutExact(bottomPanel, pDockL, bTop, pDockR, bBot);
                    } else {
                        int bTop = pDockTop;
                        int bBot = pDockBot;
                        int bLeft = Math.max(Math.round(w * 0.055f), pL + Math.round(14f * dpLocal));
                        int bRight = Math.min(Math.round(w * 0.945f), w - pR - Math.round(14f * dpLocal));
                        boolean ultraWideStrip = ((float) w / h) >= 2.35f;
                        if (foldTriLand || ultraWideStrip) {
                            int availW = bRight - bLeft;
                            int cap = foldTriLand ? Math.round(860f * dpLocal) : Math.round(h * 2.20f);
                            int maxDockW = Math.min(availW, cap);
                            if (maxDockW < availW) {
                                int cx = (bLeft + bRight) / 2;
                                bLeft = cx - maxDockW / 2;
                                bRight = bLeft + maxDockW;
                            }
                        }
                        layoutExact(bottomPanel, bLeft, bTop, bRight, bBot);
                        if (playBtnRef != null && playBtnRef.getLayoutParams() != null) {
                            float d = getResources().getDisplayMetrics().density;
                            int dockH = bBot - bTop;
                            int minPlay = Math.round((ultraShortSplit ? 30f : (slimDock ? 36f : (narrowDock ? 34f : 42f))) * d);
                            int maxPlay = Math.round((ultraShortSplit ? 34f : (slimDock ? 42f : (narrowDock ? 38f : 62f))) * d);
                            int padPlay = Math.round((ultraShortSplit ? 38f : (slimDock ? 50f : (narrowDock ? 64f : 40f))) * d);
                            int targetPlay = Math.max(minPlay, Math.min(maxPlay, dockH - padPlay));
                            ViewGroup.LayoutParams pLp = playBtnRef.getLayoutParams();
                            if (pLp.width != targetPlay || pLp.height != targetPlay) {
                                pLp.width = targetPlay;
                                pLp.height = targetPlay;
                                playBtnRef.setLayoutParams(pLp);
                            }
                        }
                    }
                } else if (portrait) {
                    bottomPanel.layout(Math.round(w * 0.04f), Math.round(h * 0.772f),
                            Math.round(w * 0.96f), Math.round(h * 0.977f));
                } else {
                    bottomPanel.layout(Math.round(w * 0.032f), Math.round(h * 0.752f),
                            Math.round(w * 0.968f), Math.round(h * 0.972f));
                }
            }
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
        hudBg = new EvaThemeViews.MagiHudBackgroundView(this);
        rootFrame.addView(hudBg, new FrameLayout.LayoutParams(-1, -1));

        // 2. 100% True-Circle LCL Synchronization Turntable
        discView = new EvaThemeViews.LclSyncTurntableView(this);
        discView.setAtFieldStyle(PlaybackPrefs.getAtFieldStyle(this));
        discView.setAtFieldInteractionListener(new EvaThemeViews.LclSyncTurntableView.AtFieldInteractionListener() {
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

        // --- Middle Column: Centered Heavy Serif Title + Artist + 3 Telemetry Pills + L/R Spectrum ---
        midCol = new LinearLayout(this);
        midCol.setOrientation(LinearLayout.VERTICAL);
        midCol.setGravity(Gravity.CENTER);

        trackTitleView = new TextView(this);
        trackTitleView.setTag(ZhConverter.TAG_NO_CONVERT);
        trackTitleView.setText("點擊「檔案庫」接入曲目");
        trackTitleView.setTextColor(Color.rgb(245, 243, 255));
        trackTitleView.setTextSize(hudText(20));
        trackTitleView.setGravity(Gravity.CENTER);
        trackTitleView.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        trackTitleView.setPaintFlags(trackTitleView.getPaintFlags() | Paint.FAKE_BOLD_TEXT_FLAG);
        if (Build.VERSION.SDK_INT >= 21) {
            trackTitleView.setLetterSpacing(-0.02f);
        }
        trackTitleView.setSingleLine(true);
        trackTitleView.setEllipsize(TextUtils.TruncateAt.END);
        trackTitleView.setMarqueeRepeatLimit(-1);
        trackTitleView.setHorizontallyScrolling(true);
        trackTitleView.setPadding(dp(6), dp(2), dp(6), dp(2));
        trackTitleView.setSelected(true);
        midCol.addView(trackTitleView, new LinearLayout.LayoutParams(-1, -2));

        trackSubView = new TextView(this);
        trackSubView.setTag(ZhConverter.TAG_NO_CONVERT);
        trackSubView.setText("LCL Sound · MAGI SYSTEM");
        trackSubView.setTextColor(Color.rgb(208, 204, 228));
        trackSubView.setTextSize(hudText(12));
        trackSubView.setGravity(Gravity.CENTER);
        trackSubView.setSingleLine(true);
        trackSubView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        trackSubView.setMarqueeRepeatLimit(-1);
        trackSubView.setHorizontallyScrolling(true);
        trackSubView.setPadding(dp(6), dp(4), dp(6), dp(6));
        trackSubView.setSelected(true);
        midCol.addView(trackSubView, new LinearLayout.LayoutParams(-1, -2));

        specPillsRow = new LinearLayout(this);
        specPillsRow.setOrientation(LinearLayout.HORIZONTAL);
        specPillsRow.setGravity(Gravity.CENTER);
        specSampleView = makeTelemetryPill("44.1kHz", EvaThemeViews.COLOR_GREEN, Color.rgb(16, 30, 22));
        specBitrateView = makeTelemetryPill("LOSSLESS", EvaThemeViews.COLOR_GREEN, Color.rgb(16, 30, 22));
        specCodecView = makeTelemetryPill("LCL-LINK", EvaThemeViews.COLOR_PURPLE, Color.rgb(26, 18, 46));
        LinearLayout.LayoutParams pillLp1 = new LinearLayout.LayoutParams(-2, -2);
        pillLp1.setMargins(0, 0, dp(6), 0);
        LinearLayout.LayoutParams pillLp2 = new LinearLayout.LayoutParams(-2, -2);
        pillLp2.setMargins(0, 0, dp(6), 0);
        specPillsRow.addView(specSampleView, pillLp1);
        specPillsRow.addView(specBitrateView, pillLp2);
        specPillsRow.addView(specCodecView, new LinearLayout.LayoutParams(-2, -2));
        midCol.addView(specPillsRow, new LinearLayout.LayoutParams(-1, -2));

        specInlineView = new TextView(this);
        specInlineView.setText("44.1kHz  │  LOSSLESS  │  LCL-LINK");
        specInlineView.setTextColor(Color.rgb(174, 168, 200));
        specInlineView.setTypeface(Typeface.MONOSPACE);
        specInlineView.setGravity(Gravity.CENTER);
        specInlineView.setTextSize(hudText(11));
        specInlineView.setSingleLine(true);
        specInlineView.setEllipsize(TextUtils.TruncateAt.END);
        midCol.addView(specInlineView, new LinearLayout.LayoutParams(-1, -2));

        lyricStatusRow = new LinearLayout(this);
        lyricStatusRow.setOrientation(LinearLayout.HORIZONTAL);
        lyricStatusRow.setBaselineAligned(false);
        lyricStatusRow.setGravity(Gravity.CENTER);

        lyricStatusView = new TextView(this);
        lyricStatusView.setText("NO-LRC 待接入");
        lyricStatusView.setTextColor(Color.rgb(186, 182, 206));
        lyricStatusView.setTypeface(Typeface.MONOSPACE);
        lyricStatusView.setIncludeFontPadding(false);
        lyricStatusView.setGravity(Gravity.CENTER);
        lyricStatusView.setTextSize(hudText(10));
        lyricStatusView.setSingleLine(true);
        lyricStatusView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams statusTextLp = new LinearLayout.LayoutParams(-2, -2);
        statusTextLp.gravity = Gravity.CENTER_VERTICAL;
        lyricStatusRow.addView(lyricStatusView, statusTextLp);

        mainFavBtn = new ImageView(this);
        mainFavBtn.setImageResource(R.drawable.ic_notif_heart_outline);
        mainFavBtn.setColorFilter(EvaThemeViews.COLOR_TEXT_MUTED, PorterDuff.Mode.SRC_IN);
        mainFavBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mainFavBtn.setPadding(dp(6), dp(6), dp(6), dp(6));
        mainFavBtn.setContentDescription("收藏當前曲目");
        mainFavBtn.setClickable(true);
        mainFavBtn.setOnClickListener(v -> {
            if (loadedTrackPath == null || loadedTrackPath.isEmpty()) {
                Toast.makeText(MainActivity.this, ZhConverter.tr("當前無輸出曲目"), Toast.LENGTH_SHORT).show();
                return;
            }
            toggleFavoritePath(loadedTrackPath);
        });
        LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(dp(26), dp(26));
        favLp.gravity = Gravity.CENTER_VERTICAL;
        lyricStatusRow.addView(mainFavBtn, favLp);

        eggQuoteView = new TextView(this);
        eggQuoteView.setTextColor(Color.argb(175, 214, 206, 232));
        eggQuoteView.setTextSize(hudText(9.5f));
        eggQuoteView.setGravity(Gravity.CENTER);
        eggQuoteView.setSingleLine(true);
        eggQuoteView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        eggQuoteView.setMarqueeRepeatLimit(-1);
        eggQuoteView.setHorizontallyScrolling(true);
        eggQuoteView.setIncludeFontPadding(false);
        eggQuoteView.setSelected(true);
        eggQuoteView.setVisibility(View.GONE);

        sleepMiniBadge = new TextView(this);
        sleepMiniBadge.setText("末曲終止");
        sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_AMBER);
        sleepMiniBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sleepMiniBadge.setIncludeFontPadding(false);
        sleepMiniBadge.setTextSize(hudText(9f));
        sleepMiniBadge.setSingleLine(true);
        sleepMiniBadge.setPadding(dp(6), dp(2), dp(6), dp(2));
        sleepMiniBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(150, 42, 28, 10), Color.argb(190, 255, 176, 48), dp(4), dp(0.9f)));
        sleepMiniBadge.setVisibility(View.GONE);
        sleepMiniBadge.setOnClickListener(v -> openSettingsDrawer(nervLogoView != null ? nervLogoView : v));
        LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(-2, -2);
        smLp.leftMargin = dp(6);
        smLp.gravity = Gravity.CENTER_VERTICAL;
        lyricStatusRow.addView(sleepMiniBadge, smLp);

        midCol.addView(lyricStatusRow, new LinearLayout.LayoutParams(-1, -2));

        hudLayer.addView(midCol);

        // --- Right Column: Open Scrolling Lyrics ---
        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);

        searchBarRow = new LinearLayout(this);
        searchBarRow.setOrientation(LinearLayout.HORIZONTAL);
        searchBarRow.setGravity(Gravity.CENTER_VERTICAL);
        searchBarRow.setVisibility(View.GONE);
        searchBarRow.setPadding(0, 0, 0, dp(4));

        searchInput = new EditText(this);
        searchInput.setHint("輸入關鍵詞接入 MAGI 檢索");
        searchInput.setHintTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setTextSize(hudText(12));
        searchInput.setSingleLine(true);
        searchInput.setBackground(roundedBox(Color.argb(220, 18, 14, 34), dp(6)));
        searchInput.setPadding(dp(8), dp(5), dp(8), dp(5));
        searchBarRow.addView(searchInput, new LinearLayout.LayoutParams(0, -2, 1f));

        btnRunSearch = makeHexPillButton("檢索", Color.argb(185, 16, 13, 28), EvaThemeViews.COLOR_PURPLE,
                v -> triggerOnlineSearch(searchInput.getText().toString()));
        btnRunSearch.setBackground(makeThemeButtonBg(Color.argb(185, 16, 13, 28), EvaThemeViews.COLOR_PURPLE, 1.4f));
        btnRunSearch.setTextColor(Color.rgb(245, 243, 255));
        btnRunSearch.setTextSize(hudText(11.5f));
        btnRunSearch.setPadding(dp(12), 0, dp(12), 0);
        btnRunSearch.setMinWidth(0);
        btnRunSearch.setMinimumWidth(0);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(-2, dp(30));
        sLp.setMargins(dp(6), 0, 0, 0);
        searchBarRow.addView(btnRunSearch, sLp);

        btnCloseSearch = makeHexPillButton("✕", Color.argb(165, 16, 13, 28), EvaThemeViews.COLOR_PURPLE_DIM,
                v -> searchBarRow.setVisibility(View.GONE));
        btnCloseSearch.setBackground(makeThemeButtonBg(Color.argb(165, 16, 13, 28), EvaThemeViews.COLOR_PURPLE_DIM, 1.2f));
        btnCloseSearch.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        btnCloseSearch.setTextSize(hudText(11.5f));
        btnCloseSearch.setPadding(dp(10), 0, dp(10), 0);
        btnCloseSearch.setMinWidth(0);
        btnCloseSearch.setMinimumWidth(0);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(-2, dp(30));
        cLp.setMargins(dp(4), 0, 0, 0);
        searchBarRow.addView(btnCloseSearch, cLp);
        applySearchBarTheme();
        rightCol.addView(searchBarRow, new LinearLayout.LayoutParams(-1, -2));

        final int lyricHoldSlop = Math.max(ViewConfiguration.get(this).getScaledTouchSlop(), dp(18));
        lyricScroll = new ScrollView(this) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent ev) {
                int act = ev.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    lyricDownX = ev.getX();
                    lyricDownY = ev.getY();
                    lyricLongHoldFired = false;
                    uiHandler.removeCallbacks(lyricDeleteHoldTask);
                    uiHandler.postDelayed(lyricDeleteHoldTask, 2000L);
                } else if (act == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(ev.getX() - lyricDownX) > lyricHoldSlop
                            || Math.abs(ev.getY() - lyricDownY) > lyricHoldSlop) {
                        uiHandler.removeCallbacks(lyricDeleteHoldTask);
                        lyricManualScrollCooldownUntilMs = android.os.SystemClock.uptimeMillis() + 2800L;
                        if (lyricScrollAnimator != null && lyricScrollAnimator.isRunning()) {
                            lyricScrollAnimator.cancel();
                        }
                    }
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    uiHandler.removeCallbacks(lyricDeleteHoldTask);
                    if (lyricLongHoldFired) {
                        lyricLongHoldFired = false;
                        MotionEvent cancel = MotionEvent.obtain(ev);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        return true;
                    }
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        lyricScroll.setFillViewport(true);
        lyricScroll.setVerticalScrollBarEnabled(false);
        lyricScroll.setVerticalFadingEdgeEnabled(true);
        lyricScroll.setFadingEdgeLength(dp(18));
        lyricRows = new LinearLayout(this);
        lyricRows.setTag(ZhConverter.TAG_NO_CONVERT);
        lyricRows.setOrientation(LinearLayout.VERTICAL);
        lyricRowsGravity = Gravity.TOP | Gravity.LEFT;
        lyricRows.setGravity(lyricRowsGravity);
        lyricRows.setPadding(dp(8), dp(28), dp(6), dp(28));
        lyricScroll.addView(lyricRows);
        lyricScroll.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if ((bottom - top) != (oldBottom - oldTop)) {
                updateLyricScrollSpacers();
            }
        });
        rightCol.addView(lyricScroll, new LinearLayout.LayoutParams(-1, 0, 1f));


        combatMiniTitleView = new TextView(this);
        combatMiniTitleView.setText("⚠ STANDBY");
        combatMiniTitleView.setTextColor(EvaThemeViews.COLOR_AMBER);
        combatMiniTitleView.setTextSize(hudText(12));
        combatMiniTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        combatMiniTitleView.setSingleLine(true);
        combatMiniTitleView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        combatMiniTitleView.setMarqueeRepeatLimit(-1);
        combatMiniTitleView.setHorizontallyScrolling(true);
        combatMiniTitleView.setSelected(true);
        combatMiniTitleView.setGravity(Gravity.CENTER);
        combatMiniTitleView.setPadding(dp(8), dp(2), dp(8), dp(6));
        combatMiniTitleView.setVisibility(View.GONE);
        syncRatioView = new TextView(this);
        syncRatioView.setText("SYNC RATIO  00.0%  //  BERSERK MODE");
        syncRatioView.setTextColor(Color.argb(190, 112, 224, 96));
        syncRatioView.setTextSize(hudText(10));
        syncRatioView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        syncRatioView.setGravity(Gravity.CENTER);
        syncRatioView.setPadding(dp(8), 0, dp(8), dp(4));
        syncRatioView.setVisibility(View.GONE);
        rightCol.addView(syncRatioView, 0, new LinearLayout.LayoutParams(-1, -2));
        rightCol.addView(combatMiniTitleView, 0, new LinearLayout.LayoutParams(-1, -2));

        lyricRows.setOnClickListener(v -> {
            if (isPortraitUi && portraitLyricsExpanded) {
                setPortraitLyricsExpanded(false);
            }
        });

        hudLayer.addView(rightCol);

        discTapZone = new View(this);
        discTapZone.setBackgroundColor(Color.TRANSPARENT);
        discTapZone.setClickable(true);
        discTapZone.setContentDescription(ZhConverter.tr("輕點啟動 AT 力場，長按展開全屏歌詞"));
        final int touchSlop = android.view.ViewConfiguration.get(this).getScaledTouchSlop();
        final float[] downXY = new float[2];
        final boolean[] chargeStarted = {false};
        final boolean[] cancelled = {false};
        final long[] downElapsedMs = {0L};
        final long autoChargeDelayMs = Math.max(140L, android.view.ViewConfiguration.getTapTimeout() + 60L);
        final Runnable autoChargeTask = () -> {
            if (cancelled[0] || chargeStarted[0] || !isPortraitUi || discView == null) return;
            if (!PlaybackPrefs.isAnimationsEnabled(MainActivity.this)) return;
            int st = discView.getAtFieldState();
            if (st == EvaThemeViews.LclSyncTurntableView.AT_IDLE
                    || st == EvaThemeViews.LclSyncTurntableView.AT_RIPPLE
                    || st == EvaThemeViews.LclSyncTurntableView.AT_ARMED) {
                chargeStarted[0] = true;
                discView.beginAtCharge(downElapsedMs[0]);
            }
        };
        discTapZone.setOnTouchListener((v, ev) -> {
            if (!isPortraitUi || !PlaybackPrefs.isAnimationsEnabled(MainActivity.this) || discView == null) {
                discTapZone.removeCallbacks(autoChargeTask);
                return false;
            }
            int action = ev.getActionMasked();
            if (action == android.view.MotionEvent.ACTION_DOWN) {
                discTapZone.removeCallbacks(autoChargeTask);
                downXY[0] = ev.getX();
                downXY[1] = ev.getY();
                downElapsedMs[0] = android.os.SystemClock.elapsedRealtime();
                cancelled[0] = false;
                chargeStarted[0] = false;
                discTapZone.postDelayed(autoChargeTask, autoChargeDelayMs);
                return true;
            } else if (action == android.view.MotionEvent.ACTION_POINTER_DOWN) {
                discTapZone.removeCallbacks(autoChargeTask);
                cancelled[0] = true;
                if (chargeStarted[0]) {
                    chargeStarted[0] = false;
                    discView.cancelAtChargeToArmed();
                }
                return true;
            } else if (action == android.view.MotionEvent.ACTION_MOVE) {
                if (!cancelled[0]) {
                    float dx = ev.getX() - downXY[0];
                    float dy = ev.getY() - downXY[1];
                    if ((dx * dx + dy * dy) > (touchSlop * touchSlop)) {
                        discTapZone.removeCallbacks(autoChargeTask);
                        cancelled[0] = true;
                        if (chargeStarted[0]) {
                            chargeStarted[0] = false;
                            discView.cancelAtChargeToArmed();
                        }
                    }
                }
                return true;
            } else if (action == android.view.MotionEvent.ACTION_UP) {
                discTapZone.removeCallbacks(autoChargeTask);
                if (!cancelled[0]) {
                    long heldMs = android.os.SystemClock.elapsedRealtime() - downElapsedMs[0];
                    if (chargeStarted[0] || heldMs >= 550L) {
                        if (!chargeStarted[0]) {
                            int state = discView.getAtFieldState();
                            if (state == EvaThemeViews.LclSyncTurntableView.AT_IDLE
                                    || state == EvaThemeViews.LclSyncTurntableView.AT_RIPPLE
                                    || state == EvaThemeViews.LclSyncTurntableView.AT_ARMED) {
                                discView.beginAtCharge(downElapsedMs[0]);
                            }
                        }
                        chargeStarted[0] = false;
                        if (!discView.finishAtChargeIfElapsed()
                                && discView.getAtFieldState() == EvaThemeViews.LclSyncTurntableView.AT_CHARGING) {
                            discView.cancelAtChargeToArmed();
                        }
                    } else {
                        // Route short taps through the normal click/accessibility contract.
                        v.performClick();
                    }
                }
                return true;
            } else if (action == android.view.MotionEvent.ACTION_CANCEL) {
                discTapZone.removeCallbacks(autoChargeTask);
                cancelled[0] = true;
                if (chargeStarted[0]) {
                    chargeStarted[0] = false;
                    discView.cancelAtChargeToArmed();
                }
                return true;
            }
            return false;
        });
        discTapZone.setOnClickListener(v -> {
            if (isPortraitUi) {
                if (!PlaybackPrefs.isAnimationsEnabled(MainActivity.this)) {
                    setPortraitLyricsExpanded(!portraitLyricsExpanded);
                } else if (discView != null) {
                    if (discView.getAtFieldState() == EvaThemeViews.LclSyncTurntableView.AT_ARMED) {
                        discView.deployAtFromArmed();
                    } else {
                        discView.triggerAtRippleToArmed();
                    }
                }
            } else {
                sendPlayerAction(PlayerService.ACTION_TOGGLE);
            }
        });
        hudLayer.addView(discTapZone);


        // --- Bottom Bar: Graduated Ruler SeekBar + Symmetric Driving-Safe Controls ---
        LinearLayout bottomBar = new LinearLayout(this);
        bottomDockBar = bottomBar;
        bottomBar.setOrientation(LinearLayout.VERTICAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout seekRow = new LinearLayout(this);
        seekRow.setOrientation(LinearLayout.HORIZONTAL);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);

        timeCurView = new TextView(this);
        timeCurView.setText("00:00");
        timeCurView.setTextColor(Color.WHITE);
        timeCurView.setTypeface(Typeface.MONOSPACE);
        timeCurView.setTextSize(12);
        timeCurView.setPadding(dp(4), 0, dp(10), 0);
        seekRow.addView(timeCurView);

        LinearLayout seekStack = new LinearLayout(this);
        seekStack.setOrientation(LinearLayout.VERTICAL);

        seekBar = new SeekBar(this);
        seekBar.setMax(1000);
        applyEvaSeekBarStyle(seekBar);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    int dur = svcDurationMs;
                    if (dur > 0) timeCurView.setText(formatMs((long) progress * dur / 1000L));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { isSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                isSeeking = false;
                if (svcDurationMs > 0) {
                    Intent sk = new Intent(MainActivity.this, PlayerService.class);
                    sk.setAction(PlayerService.ACTION_SEEK);
                    sk.putExtra("posMs", (int) ((long) bar.getProgress() * svcDurationMs / 1000L));
                    sendPlayerCmd(sk);
                }
            }
        });
        seekStack.addView(seekBar, new LinearLayout.LayoutParams(-1, -2));

        seekRow.addView(seekStack, new LinearLayout.LayoutParams(0, -2, 1f));

        timeDurView = new TextView(this);
        timeDurView.setText("00:00");
        timeDurView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        timeDurView.setTypeface(Typeface.MONOSPACE);
        timeDurView.setTextSize(12);
        timeDurView.setPadding(dp(10), 0, dp(4), 0);
        seekRow.addView(timeDurView);
        bottomBar.addView(seekRow, new LinearLayout.LayoutParams(-1, -2));

        // Symmetric 3-Zone Control Row:
        // Left: [曲库] [⚡ 作战模式] | Center (exact center): [|◀] [▶/❚❚] [▶|] | Right: [≡ 列表 (N)] [↻ 随机]
        ctrlRow = new LinearLayout(this);
        ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
        ctrlRow.setGravity(Gravity.CENTER_VERTICAL);
        ctrlRow.setPadding(0, dp(4), 0, 0);

        leftZone = new LinearLayout(this);
        leftZone.setOrientation(LinearLayout.HORIZONTAL);
        leftZone.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        btnCombat = makeHexPillButton(ZhConverter.tr("⚡ 通常待機"), Color.rgb(16, 28, 22), EvaThemeViews.COLOR_GREEN, v -> toggleCombatMode());
        btnCombat.setTextSize(11);
        leftZone.addView(btnCombat, new LinearLayout.LayoutParams(dp(106), dp(42)));

        btnFavorites = makeHexPillButton(ZhConverter.tr("♡ 精選"), Color.rgb(24, 18, 44), EvaThemeViews.COLOR_PURPLE, v -> openFavoritesDrawer());
        btnFavorites.setTextSize(11);
        btnFavorites.setSingleLine(true);
        ctrlRow.addView(leftZone, new LinearLayout.LayoutParams(0, -2, 1f));

        // Center Zone
        centerZone = new LinearLayout(this);
        centerZone.setOrientation(LinearLayout.HORIZONTAL);
        centerZone.setGravity(Gravity.CENTER);

        btnPrev = makeHexPillButton("|◀", Color.rgb(18, 14, 34), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
            sendPlayerAction(PlayerService.ACTION_PREV);
        });
        btnPrev.setTextSize(15);
        centerZone.addView(btnPrev, new LinearLayout.LayoutParams(dp(82), dp(42)));

        btnPlay = new Button(this);
        btnPlay.setText("▶");
        btnPlay.setTextColor(Color.WHITE);
        btnPlay.setTextSize(21);
        btnPlay.setTypeface(null, Typeface.BOLD);
        btnPlay.setPadding(0, 0, 0, 0);
        btnPlay.setMinWidth(0);
        btnPlay.setMinimumWidth(0);
        btnPlay.setMinHeight(0);
        btnPlay.setMinimumHeight(0);
        btnPlay.setBackground(EvaThemeViews.makeCircularGlowButton(
                Color.rgb(34, 18, 66), EvaThemeViews.COLOR_PURPLE, dp(2)));
        btnPlay.setOnClickListener(v -> {
            sendPlayerAction(PlayerService.ACTION_TOGGLE);
        });
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(dp(62), dp(62));
        playLp.setMargins(dp(12), 0, dp(12), 0);
        centerZone.addView(btnPlay, playLp);

        btnNext = makeHexPillButton("▶|", Color.rgb(18, 14, 34), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
            sendPlayerAction(PlayerService.ACTION_NEXT);
        });
        btnNext.setTextSize(15);
        centerZone.addView(btnNext, new LinearLayout.LayoutParams(dp(82), dp(42)));
        ctrlRow.addView(centerZone, new LinearLayout.LayoutParams(-2, -2));

        // Right Zone
        rightZone = new LinearLayout(this);
        rightZone.setOrientation(LinearLayout.HORIZONTAL);
        rightZone.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        btnMode = makeHexPillButton(ZhConverter.tr("↻ 順序"), Color.rgb(18, 14, 34), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
            sendPlayerAction(PlayerService.ACTION_CYCLE_MODE);
        });
        btnMode.setTextSize(11);
        LinearLayout.LayoutParams mLpInit = new LinearLayout.LayoutParams(dp(84), dp(42));
        mLpInit.setMargins(dp(8), 0, 0, 0);
        leftZone.addView(btnMode, mLpInit);

        rightZone.addView(btnFavorites, new LinearLayout.LayoutParams(dp(100), dp(42)));

        btnPlaylist = makeHexPillButton(ZhConverter.tr("▤ 檔案庫"), Color.rgb(24, 18, 44), EvaThemeViews.COLOR_PURPLE,
                v -> openPlaylistDrawer());
        btnPlaylist.setTextSize(10.5f);
        btnPlaylist.setSingleLine(true);
        LinearLayout.LayoutParams pLpInit = new LinearLayout.LayoutParams(dp(112), dp(42));
        pLpInit.setMargins(dp(8), 0, 0, 0);
        rightZone.addView(btnPlaylist, pLpInit);
        ctrlRow.addView(rightZone, new LinearLayout.LayoutParams(0, -2, 1f));

        bottomBar.addView(ctrlRow, new LinearLayout.LayoutParams(-1, -2));

        ctrlRow2 = new LinearLayout(this);
        ctrlRow2.setOrientation(LinearLayout.HORIZONTAL);
        ctrlRow2.setGravity(Gravity.CENTER_VERTICAL);
        ctrlRow2.setPadding(0, dp(6), 0, 0);
        ctrlRow2.setVisibility(View.GONE);
        bottomBar.addView(ctrlRow2, new LinearLayout.LayoutParams(-1, -2));

        hudLayer.addView(bottomBar);
        hudLayer.bindRegions(btnGear, nervLogoView, midCol, rightCol, bottomBar, discTapZone);
        hudLayer.bindHudBackground(hudBg);
        hudLayer.bindPlayButton(btnPlay);

        // --- Left Slide-over Folder Drawer ---
        drawerOverlay = new FrameLayout(this);
        drawerOverlay.setBackgroundColor(Color.argb(138, 4, 4, 10));
        drawerOverlay.setVisibility(View.GONE);
        drawerOverlay.setOnClickListener(v -> closeDrawer());

        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setBackgroundColor(Color.argb(190, 8, 9, 16));
        drawerPanel.setClickable(true);

        LinearLayout drawerHeader = new LinearLayout(this);
        drawerHeader.setOrientation(LinearLayout.HORIZONTAL);
        drawerHeader.setGravity(Gravity.CENTER_VERTICAL);
        drawerHeader.setBackgroundColor(Color.TRANSPARENT);
        drawerHeader.setClickable(true);
        drawerHeader.setPadding(dp(8), dp(8), dp(8), dp(8));

        btnUpDir = makeDrawerChamferButton("← 上層", false, v -> navigateUp());
        drawerHeader.addView(btnUpDir, new LinearLayout.LayoutParams(-2, dp(34)));

        breadcrumbView = new TextView(this);
        breadcrumbView.setText("/儲存根目錄");
        breadcrumbView.setTextColor(Color.WHITE);
        breadcrumbView.setTextSize(13);
        breadcrumbView.setSingleLine(true);
        breadcrumbView.setEllipsize(TextUtils.TruncateAt.START);
        breadcrumbView.setPadding(dp(8), 0, dp(8), 0);
        drawerHeader.addView(breadcrumbView, new LinearLayout.LayoutParams(0, -2, 1f));


        drawerPanel.addView(drawerHeader, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout drawerActions = new LinearLayout(this);
        drawerActions.setOrientation(LinearLayout.HORIZONTAL);
        drawerActions.setBackgroundColor(Color.TRANSPARENT);
        drawerActions.setPadding(dp(8), dp(6), dp(8), dp(6));

        final Button btnScanAll = makeDrawerChamferButton("全域檢索", false, v -> runSongScan());
        drawerActions.addView(btnScanAll, new LinearLayout.LayoutParams(0, dp(36), 1f));

        final Button btnAppendDir = makeDrawerChamferButton("+ 編入", false, v -> appendCurrentFolder());
        LinearLayout.LayoutParams appLp = new LinearLayout.LayoutParams(0, dp(36), 0.8f);
        appLp.setMargins(dp(6), 0, 0, 0);
        drawerActions.addView(btnAppendDir, appLp);

        final Button btnConfirmDir = makeDrawerChamferButton("載入序列", true, v -> confirmCurrentFolder());
        final Button btnUpDirRef = btnUpDir;
        drawerThemeRefreshers.add(() -> {
            setDrawerChamferHighlight(btnUpDirRef, false);
            setDrawerChamferHighlight(btnScanAll, false);
            setDrawerChamferHighlight(btnAppendDir, false);
            setDrawerChamferHighlight(btnConfirmDir, true);
        });
        LinearLayout.LayoutParams confLp = new LinearLayout.LayoutParams(0, dp(36), 1f);
        confLp.setMargins(dp(6), 0, 0, 0);
        drawerActions.addView(btnConfirmDir, confLp);
        drawerPanel.addView(drawerActions, new LinearLayout.LayoutParams(-1, -2));

        // Compact inline duration filter right before scanning (moved from Settings)
        LinearLayout drawerDurRow = new LinearLayout(this);
        drawerDurRow.setOrientation(LinearLayout.HORIZONTAL);
        drawerDurRow.setGravity(Gravity.CENTER_VERTICAL);
        drawerDurRow.setBackgroundColor(Color.TRANSPARENT);
        drawerDurRow.setPadding(dp(8), dp(4), dp(8), dp(4));
        TextView durLbl = new TextView(this);
        durLbl.setText("濾除");
        durLbl.setTextColor(Color.rgb(168, 162, 198));
        durLbl.setTextSize(10.5f);
        durLbl.setPadding(0, 0, dp(6), 0);
        drawerDurRow.addView(durLbl, new LinearLayout.LayoutParams(-2, -2));
        final long[] dDurValues = {0L, 60_000L, 120_000L, 180_000L};
        final String[] dDurLabels = {"不過濾", "1分", "2分", "3分"};
        final Button[] dDurBtns = new Button[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            dDurBtns[i] = new Button(this);
            dDurBtns[i].setText(dDurLabels[i]);
            dDurBtns[i].setTextSize(10f);
            dDurBtns[i].setSingleLine(true);
            dDurBtns[i].setPadding(0, 0, 0, 0);
            dDurBtns[i].setMinWidth(0); dDurBtns[i].setMinimumWidth(0); dDurBtns[i].setMinHeight(0); dDurBtns[i].setMinimumHeight(0);
            dDurBtns[i].setOnClickListener(v -> {
                PlaybackPrefs.setMinDurationMs(MainActivity.this, dDurValues[idx]);
                refreshOptionGroup(dDurBtns, idx);
                Toast.makeText(MainActivity.this, ZhConverter.tr("濾除閾值：" + dDurLabels[idx] + "（重掃生效）"), Toast.LENGTH_SHORT).show();
            });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, dp(26), 1f);
            if (i > 0) dlp.leftMargin = dp(5);
            drawerDurRow.addView(dDurBtns[i], dlp);
        }
        long initDur = PlaybackPrefs.getMinDurationMs(this);
        int initDurIdx = 2;
        for (int i = 0; i < dDurValues.length; i++) if (dDurValues[i] == initDur) initDurIdx = i;
        refreshOptionGroup(dDurBtns, initDurIdx);
        drawerPanel.addView(drawerDurRow, new LinearLayout.LayoutParams(-1, -2));

        scanHudPanel = new LinearLayout(this);
        scanHudPanel.setOrientation(LinearLayout.HORIZONTAL);
        scanHudPanel.setGravity(Gravity.CENTER_VERTICAL);
        scanHudPanel.setBackgroundColor(Color.argb(90, 0, 0, 0));
        scanHudPanel.setPadding(0, 0, dp(10), 0);

        scanAccentBar = new View(this);
        scanAccentBar.setBackgroundColor(Color.argb(140, 180, 185, 200));
        scanHudPanel.addView(scanAccentBar, new LinearLayout.LayoutParams(dp(3), -1));

        LinearLayout scanTextCol = new LinearLayout(this);
        scanTextCol.setOrientation(LinearLayout.VERTICAL);
        scanTextCol.setPadding(dp(9), dp(4), dp(4), dp(4));

        LinearLayout scanTopRow = new LinearLayout(this);
        scanTopRow.setOrientation(LinearLayout.HORIZONTAL);
        scanTopRow.setGravity(Gravity.CENTER_VERTICAL);

        scanPulseDot = new View(this);
        android.graphics.drawable.GradientDrawable dotBg = new android.graphics.drawable.GradientDrawable();
        dotBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dotBg.setColor(Color.rgb(112, 104, 140));
        scanPulseDot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(6), dp(6));
        dotLp.rightMargin = dp(6);
        scanTopRow.addView(scanPulseDot, dotLp);

        scanTitleView = new TextView(this);
        scanTitleView.setText("檔案庫待命");
        scanTitleView.setTextColor(Color.rgb(214, 206, 238));
        scanTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        scanTitleView.setTextSize(9.5f);
        scanTitleView.setSingleLine(true);
        scanTitleView.setEllipsize(TextUtils.TruncateAt.END);
        scanTopRow.addView(scanTitleView, new LinearLayout.LayoutParams(0, -2, 1f));

        scanCountView = new TextView(this);
        scanCountView.setText("0000 曲");
        scanCountView.setTextColor(Color.rgb(176, 168, 204));
        scanCountView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        scanCountView.setTextSize(11.5f);
        scanCountView.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        scanCountView.setSingleLine(true);
        scanCountView.setMinimumWidth(dp(72));
        scanTopRow.addView(scanCountView, new LinearLayout.LayoutParams(dp(74), -2));

        scanTextCol.addView(scanTopRow, new LinearLayout.LayoutParams(-1, -2));

        storageStatusView = new TextView(this);
        storageStatusView.setText("當前扇區 // 就緒");
        storageStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        storageStatusView.setTypeface(Typeface.MONOSPACE);
        storageStatusView.setTextSize(9.5f);
        storageStatusView.setSingleLine(true);
        storageStatusView.setEllipsize(TextUtils.TruncateAt.END);
        storageStatusView.setPadding(0, dp(1), 0, 0);
        scanTextCol.addView(storageStatusView, new LinearLayout.LayoutParams(-1, -2));

        scanHudPanel.addView(scanTextCol, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setGravity(Gravity.CENTER_VERTICAL);
        filterRow.setBackgroundColor(Color.TRANSPARENT);
        filterRow.setPadding(dp(8), dp(4), dp(8), dp(4));
        browserSearchInput = new EditText(this);
        browserSearchInput.setHint("檢索檔案關鍵詞…");
        browserSearchInput.setHintTextColor(Color.rgb(120, 114, 146));
        browserSearchInput.setTextColor(Color.WHITE);
        browserSearchInput.setTextSize(12);
        browserSearchInput.setSingleLine(true);
        browserSearchInput.setBackground(roundedBox(Color.rgb(20, 16, 36), dp(4)));
        browserSearchInput.setPadding(dp(8), dp(4), dp(8), dp(4));
        browserSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                browserFilterText = s == null ? "" : s.toString().trim().toLowerCase(java.util.Locale.ROOT);
                applyBrowserFilter();
            }
        });
        filterRow.addView(browserSearchInput, new LinearLayout.LayoutParams(0, dp(30), 1f));
        browserClearFilterBtn = makeHexPillButton("×", getUnitBtnFillColor(150), getUnitNeutralStrokeColor(), v -> {
            browserSearchInput.setText("");
        });
        LinearLayout.LayoutParams cfLp = new LinearLayout.LayoutParams(dp(34), dp(30));
        cfLp.setMargins(dp(6), 0, 0, 0);
        filterRow.addView(browserClearFilterBtn, cfLp);
        drawerPanel.addView(filterRow, new LinearLayout.LayoutParams(-1, -2));

        drawerPanel.addView(scanHudPanel, new LinearLayout.LayoutParams(-1, -2));

        ListView listView = new ListView(this);
        listView.setDividerHeight(1);
        adapter = new BrowserAdapter();
        listView.setTag(ZhConverter.TAG_NO_CONVERT);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, pos, id) -> onBrowserItemClicked(pos));
        drawerPanel.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1f));

        libPage = drawerPanel;
        drawerOverlay.setVisibility(View.GONE);

        // --- Right Slide-over Playlist Drawer ---
        playlistOverlay = new FrameLayout(this);
        playlistOverlay.setBackgroundColor(Color.argb(138, 4, 4, 10));
        playlistOverlay.setVisibility(View.GONE);
        playlistOverlay.setOnClickListener(v -> closePlaylistDrawer());

        plPanel = new LinearLayout(this);
        plPanel.setOrientation(LinearLayout.VERTICAL);
        plPanel.setBackgroundColor(Color.argb(190, 8, 9, 16));
        plPanel.setClickable(true);

        // V190: Minimalist centered drag handle pill for portrait bottom-sheet pull-to-dismiss
        final android.widget.FrameLayout dragHandleWrap = new android.widget.FrameLayout(this);
        dragHandleWrap.setPadding(0, dp(8), 0, dp(2));
        final View dragPill = new View(this);
        android.graphics.drawable.GradientDrawable pillBg = new android.graphics.drawable.GradientDrawable();
        pillBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        pillBg.setCornerRadius(dp(2));
        pillBg.setColor(Color.argb(88, 232, 236, 248));
        dragPill.setBackground(pillBg);
        android.widget.FrameLayout.LayoutParams pillLp = new android.widget.FrameLayout.LayoutParams(dp(38), dp(4), Gravity.CENTER);
        dragHandleWrap.addView(dragPill, pillLp);
        final float[] dragStartY = new float[]{0f};
        final boolean[] isDragging = new boolean[]{false};
        dragHandleWrap.setOnTouchListener((v, ev) -> {
            if (!isPortraitUi || playlistClosing || plPanel == null) return false;
            int action = ev.getActionMasked();
            if (action == android.view.MotionEvent.ACTION_DOWN) {
                dragStartY[0] = ev.getRawY();
                isDragging[0] = true;
                plPanel.animate().cancel();
                return true;
            } else if (action == android.view.MotionEvent.ACTION_MOVE && isDragging[0]) {
                float dy = Math.max(0f, ev.getRawY() - dragStartY[0]);
                plPanel.setTranslationY(dy);
                return true;
            } else if ((action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) && isDragging[0]) {
                isDragging[0] = false;
                float dy = ev.getRawY() - dragStartY[0];
                if (dy > dp(88)) {
                    closePlaylistDrawer();
                } else {
                    plPanel.animate().translationY(0f).setDuration(180L)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator(2.0f)).start();
                }
                return true;
            }
            return false;
        });
        plPanel.addView(dragHandleWrap, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setGravity(Gravity.CENTER_VERTICAL);
        tabRow.setBackgroundColor(Color.TRANSPARENT);
        tabRow.setPadding(dp(8), dp(8), dp(8), dp(6));

        tabQueueBtn = makeDrawerChamferButton("出擊序列 (0)", true, v -> switchDrawerTab(0));
        tabQueueBtn.setTextSize(11f);
        tabQueueBtn.setSingleLine(true);
        tabRow.addView(tabQueueBtn, new LinearLayout.LayoutParams(0, dp(34), 1f));

        tabFavBtn = makeDrawerChamferButton("精選檔案 (0)", false, v -> switchDrawerTab(1));
        tabFavBtn.setTextSize(11f);
        tabFavBtn.setSingleLine(true);
        LinearLayout.LayoutParams tfLp = new LinearLayout.LayoutParams(0, dp(34), 1f);
        tfLp.setMargins(dp(5), 0, 0, 0);
        tabRow.addView(tabFavBtn, tfLp);

        tabLibBtn = makeDrawerChamferButton("檔案庫", false, v -> switchDrawerTab(2));
        tabLibBtn.setTextSize(11f);
        tabLibBtn.setSingleLine(true);
        LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(0, dp(34), 0.72f);
        tlLp.setMargins(dp(5), 0, 0, 0);
        tabRow.addView(tabLibBtn, tlLp);

        Button btnDrawerSettings = makeDrawerChamferButton("⚙", false, v -> openSettingsDrawer(null));
        LinearLayout.LayoutParams dsLp = new LinearLayout.LayoutParams(-2, dp(34));
        dsLp.setMargins(dp(5), 0, 0, 0);
        tabRow.addView(btnDrawerSettings, dsLp);

        Button btnCloseUnified = makeDrawerChamferButton("✕", false, v -> closePlaylistDrawer());
        LinearLayout.LayoutParams cuLp = new LinearLayout.LayoutParams(-2, dp(34));
        cuLp.setMargins(dp(5), 0, 0, 0);
        tabRow.addView(btnCloseUnified, cuLp);
        plPanel.addView(tabRow, new LinearLayout.LayoutParams(-1, -2));

        // V192: Shared live playback source banner visible on both Queue (0) & Favorites (1) tabs
        drawerSourceBanner = new TextView(this);
        drawerSourceBanner.setTextSize(stText(9.5f));
        drawerSourceBanner.setTypeface(Typeface.MONOSPACE);
        drawerSourceBanner.setSingleLine(true);
        drawerSourceBanner.setEllipsize(TextUtils.TruncateAt.END);
        drawerSourceBanner.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams srcLp = new LinearLayout.LayoutParams(-1, -2);
        srcLp.setMargins(dp(8), 0, dp(8), dp(2));
        plPanel.addView(drawerSourceBanner, srcLp);

        queuePage = new LinearLayout(this);
        queuePage.setOrientation(LinearLayout.VERTICAL);

        LinearLayout plHeader = new LinearLayout(this);
        plHeader.setOrientation(LinearLayout.HORIZONTAL);
        plHeader.setGravity(Gravity.CENTER_VERTICAL);
        plHeader.setBackgroundColor(Color.TRANSPARENT);
        plHeader.setPadding(dp(10), dp(8), dp(10), dp(8));

        playlistHeaderTitle = new TextView(this);
        playlistHeaderTitle.setText(ZhConverter.tr("出擊序列 (0)"));
        playlistHeaderTitle.setTextColor(Color.WHITE);
        playlistHeaderTitle.setTextSize(13.5f);
        playlistHeaderTitle.setTypeface(null, Typeface.BOLD);
        playlistHeaderTitle.setSingleLine(true);
        playlistHeaderTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        plHeader.addView(playlistHeaderTitle, new LinearLayout.LayoutParams(-2, -2));

        TextView queueLongPressHint = new TextView(this);
        queueLongPressHint.setText(ZhConverter.tr("長按2s抹除"));
        queueLongPressHint.setTextColor(Color.argb(155, 178, 198, 218));
        queueLongPressHint.setTextSize(9.5f);
        queueLongPressHint.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        queueLongPressHint.setSingleLine(true);
        queueLongPressHint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        queueLongPressHint.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(0, -2, 1f);
        hintLp.leftMargin = dp(6);
        hintLp.rightMargin = dp(6);
        plHeader.addView(queueLongPressHint, hintLp);

        Button btnLocateCurrent = makeDrawerChamferButton("追蹤同步", false, v -> scrollToCurrentInPlaylist());
        LinearLayout.LayoutParams locLp = new LinearLayout.LayoutParams(-2, dp(32));
        locLp.setMargins(0, 0, dp(5), 0);
        plHeader.addView(btnLocateCurrent, locLp);

        Button btnClearPl = makeDrawerChamferButton("解除序列", false, v -> {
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
        });
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(-2, dp(32));
        clrLp.setMargins(dp(6), 0, 0, 0);
        plHeader.addView(btnClearPl, clrLp);


        queuePage.addView(plHeader, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout plFilterRow = new LinearLayout(this);
        plFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        plFilterRow.setGravity(Gravity.CENTER_VERTICAL);
        plFilterRow.setBackgroundColor(Color.TRANSPARENT);
        plFilterRow.setPadding(dp(8), dp(6), dp(8), dp(6));

        playlistFilterInput = new EditText(this);
        playlistFilterInput.setHint("搜尋曲名 / 歌手 / 專輯…");
        playlistFilterInput.setHintTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        playlistFilterInput.setTextColor(Color.WHITE);
        playlistFilterInput.setTextSize(12);
        playlistFilterInput.setSingleLine(true);
        playlistFilterInput.setBackground(roundedBox(Color.rgb(28, 22, 46), dp(6)));
        playlistFilterInput.setPadding(dp(10), dp(6), dp(8), dp(6));
        playlistFilterInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyPlaylistFilter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        plFilterRow.addView(playlistFilterInput, new LinearLayout.LayoutParams(0, -2, 1f));

        playlistFilterCountView = new TextView(this);
        playlistFilterCountView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        playlistFilterCountView.setTypeface(Typeface.MONOSPACE);
        playlistFilterCountView.setTextSize(9.5f);
        playlistFilterCountView.setPadding(dp(6), 0, dp(2), 0);
        playlistFilterCountView.setVisibility(View.GONE);
        plFilterRow.addView(playlistFilterCountView, new LinearLayout.LayoutParams(-2, -2));

        playlistFilterClearBtn = new TextView(this);
        playlistFilterClearBtn.setText("✕");
        playlistFilterClearBtn.setTextColor(Color.rgb(255, 138, 128));
        playlistFilterClearBtn.setTextSize(13f);
        playlistFilterClearBtn.setGravity(Gravity.CENTER);
        playlistFilterClearBtn.setPadding(dp(8), dp(4), dp(8), dp(4));
        playlistFilterClearBtn.setVisibility(View.GONE);
        playlistFilterClearBtn.setContentDescription("清除搜尋條件");
        playlistFilterClearBtn.setOnClickListener(v -> {
            if (playlistFilterInput != null) playlistFilterInput.setText("");
        });
        plFilterRow.addView(playlistFilterClearBtn, new LinearLayout.LayoutParams(-2, -2));
        queuePage.addView(plFilterRow, new LinearLayout.LayoutParams(-1, -2));

        playlistListView = new ListView(this);
        playlistListView.setTag(ZhConverter.TAG_NO_CONVERT);
        playlistListView.setDividerHeight(1);
        playlistAdapter = new PlaylistAdapter();
        playlistListView.setAdapter(playlistAdapter);
        playlistListView.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos >= 0 && pos < filteredPlaylistRows.size()) {
                PlaylistRow row = filteredPlaylistRows.get(pos);
                Intent pi = new Intent(this, PlayerService.class);
                pi.setAction(PlayerService.ACTION_PLAY_QUEUE_INDEX);
                pi.putExtra("index", row.queueIndex);
                sendPlayerCmd(pi);
                closePlaylistDrawer();
            }
        });
        playlistListView.setOnItemLongClickListener((parent, view, pos, id) -> {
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
        });
        queuePage.addView(playlistListView, new LinearLayout.LayoutParams(-1, 0, 1f));

        plPanel.addView(queuePage, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Tab 1: 精选档案 (Favorites)
        favPage = new LinearLayout(this);
        favPage.setOrientation(LinearLayout.VERTICAL);
        favPage.setVisibility(View.GONE);

        LinearLayout favHeader = new LinearLayout(this);
        favHeader.setOrientation(LinearLayout.HORIZONTAL);
        favHeader.setGravity(Gravity.CENTER_VERTICAL);
        favHeader.setBackgroundColor(Color.TRANSPARENT);
        favHeader.setPadding(dp(10), dp(8), dp(10), dp(8));

        favHeaderTitle = new TextView(this);
        favHeaderTitle.setText(ZhConverter.tr("精選檔案 (0)"));
        favHeaderTitle.setTextColor(Color.WHITE);
        favHeaderTitle.setTextSize(13.5f);
        favHeaderTitle.setTypeface(null, Typeface.BOLD);
        favHeaderTitle.setSingleLine(true);
        favHeaderTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        favHeader.addView(favHeaderTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        btnRecentList = makeDrawerChamferButton("最近", false, v -> switchFavViewMode(favViewMode == 1 ? 0 : 1));
        LinearLayout.LayoutParams recLp = new LinearLayout.LayoutParams(-2, dp(32));
        recLp.setMargins(0, 0, dp(4), 0);
        favHeader.addView(btnRecentList, recLp);

        btnMostList = makeDrawerChamferButton("常聽", false, v -> switchFavViewMode(favViewMode == 2 ? 0 : 2));
        LinearLayout.LayoutParams mostLp = new LinearLayout.LayoutParams(-2, dp(32));
        mostLp.setMargins(0, 0, dp(4), 0);
        favHeader.addView(btnMostList, mostLp);

        Button btnLocateFav = makeDrawerChamferButton("定位", false, v -> scrollToCurrentInFavorites(true));
        LinearLayout.LayoutParams lfvLp = new LinearLayout.LayoutParams(-2, dp(32));
        lfvLp.setMargins(0, 0, dp(4), 0);
        favHeader.addView(btnLocateFav, lfvLp);

        Button btnPlayAllFav = makeDrawerChamferButton("全部出擊", true, v -> {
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
        });
        favHeader.addView(btnPlayAllFav, new LinearLayout.LayoutParams(-2, dp(32)));

        btnClearFav = makeDrawerChamferButton("抹除", false, v -> {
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
        });
        LinearLayout.LayoutParams cfvLp = new LinearLayout.LayoutParams(-2, dp(32));
        cfvLp.setMargins(dp(6), 0, 0, 0);
        favHeader.addView(btnClearFav, cfvLp);
        favPage.addView(favHeader, new LinearLayout.LayoutParams(-1, -2));



        LinearLayout favFilterRow = new LinearLayout(this);
        favFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        favFilterRow.setBackgroundColor(Color.TRANSPARENT);
        favFilterRow.setPadding(dp(8), dp(6), dp(8), dp(6));

        favFilterInput = new EditText(this);
        favFilterInput.setHint("檢索精選檔案…");
        favFilterInput.setHintTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        favFilterInput.setTextColor(Color.WHITE);
        favFilterInput.setTextSize(12);
        favFilterInput.setSingleLine(true);
        favFilterInput.setBackground(roundedBox(Color.rgb(28, 22, 46), dp(6)));
        favFilterInput.setPadding(dp(10), dp(6), dp(10), dp(6));
        favFilterInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFavFilter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        favFilterRow.addView(favFilterInput, new LinearLayout.LayoutParams(-1, -2));
        favPage.addView(favFilterRow, new LinearLayout.LayoutParams(-1, -2));

        favListView = new ListView(this);
        favListView.setTag(ZhConverter.TAG_NO_CONVERT);
        favListView.setDividerHeight(1);
        favAdapter = new FavAdapter();
        favListView.setAdapter(favAdapter);
        favListView.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos >= 0 && pos < filteredFavRows.size()) {
                ArrayList<String> favs = new ArrayList<>();
                for (PlaylistRow r : filteredFavRows) favs.add(r.path);
                Intent pi = new Intent(MainActivity.this, PlayerService.class);
                pi.setAction(PlayerService.ACTION_PLAY_TEMP_LIST);
                pi.putExtra("source", favViewMode == 1 ? "recent" : (favViewMode == 2 ? "most" : "favorites"));
                pi.putStringArrayListExtra("paths", favs);
                pi.putExtra("index", pos);
                sendPlayerCmd(pi);
                closePlaylistDrawer();
            }
        });
        favPage.addView(favListView, new LinearLayout.LayoutParams(-1, 0, 1f));
        plPanel.addView(favPage, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Tab 2: 档案库 (reused drawerPanel content)
        libPage.setVisibility(View.GONE);
        libPage.setBackgroundColor(Color.TRANSPARENT);
        plPanel.addView(libPage, new LinearLayout.LayoutParams(-1, 0, 1f));

        playlistOverlay.addView(plPanel, new FrameLayout.LayoutParams(dp(430), -1, Gravity.RIGHT));
        rootFrame.addView(playlistOverlay, new FrameLayout.LayoutParams(-1, -1));

        // --- EVA NERV Settings Overlay ---
        settingsOverlay = buildSettingsOverlay();
        applyUiLanguage();
        rootFrame.addView(settingsOverlay, new FrameLayout.LayoutParams(-1, -1));

        setContentView(rootFrame);
        uiHandler.postDelayed(() -> scheduleSilentUpdateCheck(), 5000L);
    }

    private void updateLyricScrollSpacers() {
        if (lyricScroll == null || lyricRows == null) return;
        int innerH = lyricScroll.getHeight() - lyricScroll.getPaddingTop() - lyricScroll.getPaddingBottom();
        if (innerH <= 0) return;
        boolean empty = currentLyrics.isEmpty();
        int targetGrav = empty ? (isPortraitUi ? Gravity.CENTER : (Gravity.CENTER_VERTICAL | Gravity.LEFT)) : (Gravity.TOP | Gravity.LEFT);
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

    private void updateLyricFadingEdge() {
        if (lyricScroll == null) return;
        int edgeDp = (isPortraitUi && portraitLyricsExpanded) ? 56 : 22;
        lyricScroll.setFadingEdgeLength(dp(edgeDp));
    }

    private int computeLyricTargetScrollY(View target, int innerH) {
        float anchorFrac = (isPortraitUi && portraitLyricsExpanded) ? 0.40f : 0.48f;
        int raw = target.getTop() + target.getHeight() / 2 - Math.round(innerH * anchorFrac);
        int maxScroll = 0;
        if (lyricRows != null) {
            maxScroll = Math.max(0, lyricRows.getHeight() - innerH);
        }
        return Math.max(0, Math.min(maxScroll, raw));
    }

    private void animateLyricScrollTo(int targetY, boolean forceImmediate) {
        if (lyricScroll == null) return;
        if (lyricScrollAnimator != null) {
            lyricScrollAnimator.cancel();
            lyricScrollAnimator = null;
        }
        int startY = lyricScroll.getScrollY();
        int delta = Math.abs(targetY - startY);
        if (forceImmediate || !PlaybackPrefs.isAnimationsEnabled(this) || delta < dp(2)) {
            lyricScroll.scrollTo(0, targetY);
            return;
        }
        long minMs = BuildConfig.HAS_CAR_LITE_MODE ? 260L : 360L;
        long maxMs = BuildConfig.HAS_CAR_LITE_MODE ? 320L : 480L;
        long durMs = Math.max(minMs, Math.min(maxMs, minMs + (long) (delta * 0.42f)));
        lyricScrollAnimator = android.animation.ValueAnimator.ofInt(startY, targetY);
        lyricScrollAnimator.setDuration(durMs);
        lyricScrollAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator(2.2f));
        lyricScrollAnimator.addUpdateListener(anim -> {
            if (lyricScroll != null) {
                lyricScroll.scrollTo(0, (Integer) anim.getAnimatedValue());
            }
        });
        lyricScrollAnimator.start();
    }

    private void triggerAppleLyricWave(int activeIdx, int scrollDeltaPx) {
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
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(2.0f)).start();
        }
    }

    private void recenterActiveLyric() {
        if (lyricScroll == null || lyricRows == null || lastLyricIndex < 0
                || lastLyricIndex >= lyricRows.getChildCount()) return;
        final View target = lyricRows.getChildAt(lastLyricIndex);
        if (target == null) return;
        lyricScroll.postDelayed(() -> {
            if (lyricScroll == null || target.getParent() != lyricRows) return;
            int sh = lyricScroll.getHeight();
            if (sh <= 0) return;
            int pt = lyricScroll.getPaddingTop();
            int innerH = sh - pt - lyricScroll.getPaddingBottom();
            int targetY = computeLyricTargetScrollY(target, innerH);
            animateLyricScrollTo(targetY, false);
        }, 80);
    }

    private void toggleCombatMode() {
        boolean next = !PlaybackPrefs.isCombatMode(this);
        if (next) {
            showEvaEmergencyConfirmDialog(
                    "CODE // BERSERK-01",
                    "暴走模式切換",
                    "確認由「通常待機」切換至「暴走模式」？確認後將啟動跑馬燈動效與駕駛高對比介面。",
                    "確認切換",
                    () -> {
                        PlaybackPrefs.setCombatMode(this, true);
                        applyCombatAndEmergencyState();
                        recenterActiveLyric();
                        Toast.makeText(this,
                                ZhConverter.tr("MODE: COMBAT // 駕駛精簡高對比模式已啟動"),
                                Toast.LENGTH_SHORT).show();
                    });
            return;
        }
        PlaybackPrefs.setCombatMode(this, false);
        applyCombatAndEmergencyState();
        recenterActiveLyric();
        Toast.makeText(this,
                ZhConverter.tr("MODE: NORMAL // 標準 MAGI 視圖"),
                Toast.LENGTH_SHORT).show();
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

    private void applyOrientationPreference() {
        int mode = PlaybackPrefs.getOrientationMode(this);
        if (mode == 1) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        } else if (mode == 2) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR);
        }
    }

    private void detachFromParent(View v) {
        if (v != null && v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
    }

    private void applyDockLayout(boolean narrowDock) {
        isNarrowDockUi = narrowDock;
        if (ctrlRow == null || ctrlRow2 == null) return;
        detachFromParent(leftZone);
        detachFromParent(centerZone);
        detachFromParent(rightZone);
        detachFromParent(btnCombat);
        detachFromParent(btnMode);
        detachFromParent(btnFavorites);
        detachFromParent(btnPlaylist);

        boolean tinySplit = isUltraShortSplitUi;
        float fScale = getResources().getConfiguration().fontScale;
        float tinyDiv = (tinySplit && fScale > 1.0f) ? Math.min(fScale, 1.6f) : 1.0f;
        int sideW = isCompactSplitUi ? dp(tinySplit ? 60 : 78) : dp(82);
        int sideH = isCompactSplitUi ? dp(tinySplit ? 28 : 38) : dp(42);
        float sideSp = (isCompactSplitUi ? (tinySplit ? 12f : 14f) : 15f) / tinyDiv;
        int playSz = isCompactSplitUi ? dp(tinySplit ? 34 : 48) : dp(62);
        float playSp = (isCompactSplitUi ? (tinySplit ? 14f : 18f) : 21f) / tinyDiv;
        float timeSp = (isCompactSplitUi ? (tinySplit ? 9.5f : 10.5f) : 12f) / tinyDiv;
        if (btnPrev != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sideW, sideH);
            btnPrev.setLayoutParams(lp);
            btnPrev.setTextSize(sideSp);
        }
        if (btnNext != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sideW, sideH);
            btnNext.setLayoutParams(lp);
            btnNext.setTextSize(sideSp);
        }
        if (btnPlay != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(playSz, playSz);
            lp.setMargins(dp(isCompactSplitUi ? 10 : 12), 0, dp(isCompactSplitUi ? 10 : 12), 0);
            btnPlay.setLayoutParams(lp);
            btnPlay.setTextSize(playSp);
        }
        if (timeCurView != null) timeCurView.setTextSize(timeSp);
        if (timeDurView != null) timeDurView.setTextSize(timeSp);

        if (narrowDock) {
            ctrlRow.setGravity(Gravity.CENTER);
            ctrlRow.addView(centerZone, new LinearLayout.LayoutParams(-2, -2));

            ctrlRow.setPadding(0, dp(isUltraShortSplitUi ? 0 : (isCompactSplitUi ? 6 : 4)), 0, 0);
            ctrlRow2.setPadding(0, dp(isCompactSplitUi ? 4 : 6), 0, 0);
            int btnH = isCompactSplitUi ? dp(32) : dp(38);
            int gap = dp(isCompactSplitUi ? 4 : 6);
            int hPad = dp(isCompactSplitUi ? 2 : 6);
            float bSp = isCompactSplitUi ? 10f : 11f;
            for (TextView b : new TextView[]{btnCombat, btnMode, btnFavorites, btnPlaylist}) {
                if (b != null) {
                    b.setSingleLine(true);
                    b.setTextSize(bSp);
                    b.setPadding(hPad, 0, hPad, 0);
                }
            }
            ctrlRow2.setVisibility(isCompactSplitUi ? View.GONE : View.VISIBLE);
            LinearLayout.LayoutParams u1 = new LinearLayout.LayoutParams(0, btnH, 1f);
            LinearLayout.LayoutParams u2 = new LinearLayout.LayoutParams(0, btnH, 1f);
            u2.setMargins(gap, 0, 0, 0);
            LinearLayout.LayoutParams u3 = new LinearLayout.LayoutParams(0, btnH, 1f);
            u3.setMargins(gap, 0, 0, 0);
            LinearLayout.LayoutParams u4 = new LinearLayout.LayoutParams(0, btnH, 1f);
            u4.setMargins(gap, 0, 0, 0);
            ctrlRow2.addView(btnCombat, u1);
            ctrlRow2.addView(btnMode, u2);
            ctrlRow2.addView(btnFavorites, u3);
            ctrlRow2.addView(btnPlaylist, u4);
        } else {
            ctrlRow.setPadding(0, dp(4), 0, 0);
            ctrlRow2.setPadding(0, dp(6), 0, 0);
            for (TextView b : new TextView[]{btnCombat, btnMode, btnFavorites, btnPlaylist}) {
                if (b != null) {
                    b.setSingleLine(true);
                    b.setTextSize(11f);
                    b.setPadding(dp(6), 0, dp(6), 0);
                }
            }
            ctrlRow2.setVisibility(View.GONE);
            ctrlRow.setGravity(Gravity.CENTER_VERTICAL);

            leftZone.addView(btnCombat, new LinearLayout.LayoutParams(dp(106), dp(42)));
            LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(dp(84), dp(42));
            mLp.setMargins(dp(8), 0, 0, 0);
            leftZone.addView(btnMode, mLp);

            rightZone.addView(btnFavorites, new LinearLayout.LayoutParams(dp(100), dp(42)));
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(112), dp(42));
            pLp.setMargins(dp(8), 0, 0, 0);
            rightZone.addView(btnPlaylist, pLp);

            ctrlRow.addView(leftZone, new LinearLayout.LayoutParams(0, -2, 1f));
            ctrlRow.addView(centerZone, new LinearLayout.LayoutParams(-2, -2));
            ctrlRow.addView(rightZone, new LinearLayout.LayoutParams(0, -2, 1f));
        }
    }

    private void applyOrientationLayout(boolean portrait) {
        applyOrientationLayout(portrait, 0);
    }

    private void applyOrientationLayout(boolean portrait, int widthOverridePx) {
        isPortraitUi = portrait;
        if (discTapZone != null) {
            discTapZone.setContentDescription(ZhConverter.tr(
                    isPortraitUi ? "輕點啟動 AT 力場，按住展開全屏歌詞；待命時再次點擊也可展開"
                                 : "點擊切換播放或暫停"));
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

        if (hudLayer != null) hudLayer.setCombatExpanded(!portrait && PlaybackPrefs.isCombatMode(this));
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

    private void updateOverlayPanelWidths(boolean portrait) {
        updateOverlayPanelWidths(portrait, 0);
    }

    private void updateOverlayPanelWidths(boolean portrait, int widthOverridePx) {
        int screenW = widthOverridePx > 0
                ? widthOverridePx
                : ((rootFrame != null && rootFrame.getWidth() > 0)
                        ? rootFrame.getWidth()
                        : getResources().getDisplayMetrics().widthPixels);
        if (screenW <= 0) return;
        boolean carWide = !portrait && isLowResCarHeadUnit();
        int maxAllowedW = Math.round(screenW * 0.94f);
        int sideW = portrait ? Math.min(dp(560), Math.round(screenW * 0.90f))
                : (carWide ? Math.min(dp(500), Math.round(screenW * 0.62f)) : Math.min(dp(460), Math.round(screenW * 0.56f)));
        int setW = portrait ? Math.min(dp(560), Math.max(dp(300), screenW - dp(24)))
                : (carWide ? Math.min(dp(560), Math.round(screenW * 0.68f)) : Math.min(dp(500), Math.round(screenW * 0.60f)));
        sideW = Math.min(sideW, maxAllowedW);
        setW = Math.min(setW, maxAllowedW);

        if (plPanel != null && plPanel.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams plp = (FrameLayout.LayoutParams) plPanel.getLayoutParams();
            int wantG = portrait ? (Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM) : Gravity.RIGHT;
            int wantW = portrait ? setW : sideW;
            int wantT = portrait ? dp(14) : 0;
            int wantB = portrait ? dp(14) : 0;
            boolean pChanged = false;
            if (plp.width != wantW) { plp.width = wantW; pChanged = true; }
            if (plp.gravity != wantG) { plp.gravity = wantG; pChanged = true; }
            if (plp.topMargin != wantT || plp.bottomMargin != wantB) {
                plp.topMargin = wantT;
                plp.bottomMargin = wantB;
                pChanged = true;
            }
            if (pChanged) {
                plPanel.setLayoutParams(plp);
            }
            if (playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE) {
                plPanel.setTranslationX(0f);
            }
        }
        if (settingsPanel != null && settingsPanel.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams slp = (FrameLayout.LayoutParams) settingsPanel.getLayoutParams();
            int wantGravity = portrait ? Gravity.CENTER_HORIZONTAL : Gravity.RIGHT;
            int wantVPad = portrait ? dp(14) : 0;
            boolean changed = false;
            if (slp.width != setW) { slp.width = setW; changed = true; }
            if (slp.gravity != wantGravity) { slp.gravity = wantGravity; changed = true; }
            if (slp.topMargin != wantVPad || slp.bottomMargin != wantVPad) {
                slp.topMargin = wantVPad;
                slp.bottomMargin = wantVPad;
                changed = true;
            }
            if (changed) {
                settingsPanel.setLayoutParams(slp);
            }
            if (settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE) {
                settingsPanel.setTranslationX(0f);
            }
        }
    }

    private void setPortraitLyricsExpanded(boolean expanded) {
        if (isPortraitUi && PlaybackPrefs.isCombatMode(this)) return;
        portraitLyricsExpanded = expanded && isPortraitUi;
        if (hudLayer != null) {
            hudLayer.setPortraitLyricsExpanded(portraitLyricsExpanded);
        }
        if (discTapZone != null) {
            discTapZone.setVisibility(portraitLyricsExpanded ? View.GONE : View.VISIBLE);
            discTapZone.setContentDescription(ZhConverter.tr(
                    isPortraitUi ? "輕點啟動 AT 力場，按住展開全屏歌詞；待命時再次點擊也可展開"
                                 : "點擊切換播放或暫停"));
        }
        if (eggQuoteView != null) {
            boolean showEq = !portraitLyricsExpanded && !isCompactSplitUi && currentEggQuoteText != null && !currentEggQuoteText.isEmpty();
            eggQuoteView.setVisibility(showEq ? View.VISIBLE : View.GONE);
        }
        boolean animOn = PlaybackPrefs.isAnimationsEnabled(this);
        updateLyricFadingEdge();
        if (discView != null) {
            discView.animate().cancel();
            if (animOn) {
                if (portraitLyricsExpanded) discView.triggerSyncPulse();
                discView.animate()
                        .alpha(portraitLyricsExpanded ? 0f : 1f)
                        .scaleX(portraitLyricsExpanded ? 0.92f : 1f)
                        .scaleY(portraitLyricsExpanded ? 0.92f : 1f)
                        .setDuration(200).start();
            } else {
                discView.setAlpha(portraitLyricsExpanded ? 0f : 1f);
                discView.setScaleX(1f);
                discView.setScaleY(1f);
            }
        }
        if (trackTitleView != null && trackTitleView.getParent() instanceof View) {
            View mid = (View) trackTitleView.getParent();
            mid.animate().cancel();
            if (portraitLyricsExpanded) {
                if (animOn) {
                    mid.animate().alpha(0f).translationY(-dp(18)).setDuration(170).withEndAction(() -> {
                        if (portraitLyricsExpanded) mid.setVisibility(View.INVISIBLE);
                    }).start();
                } else {
                    mid.setAlpha(0f);
                    mid.setVisibility(View.INVISIBLE);
                }
            } else {
                mid.setVisibility(View.VISIBLE);
                if (animOn) {
                    mid.setTranslationY(-dp(14));
                    mid.animate().alpha(1f).translationY(0f).setDuration(200).start();
                } else {
                    mid.setAlpha(1f);
                    mid.setTranslationY(0f);
                }
            }
        }
        if (lyricScroll != null) {
            if (lyricExpandSyncRunnable != null) {
                lyricScroll.removeCallbacks(lyricExpandSyncRunnable);
                lyricExpandSyncRunnable = null;
            }
            if (portraitLyricsExpanded) {
                lyricExpandSyncRunnable = () -> {
                    lyricExpandSyncRunnable = null;
                    if (!portraitLyricsExpanded || lyricRows == null) return;
                    lyricManualScrollCooldownUntilMs = 0L;
                    syncProgressAndLyrics();
                    refreshActiveLyricStyle();
                    recenterActiveLyric();
                };
                lyricScroll.postDelayed(lyricExpandSyncRunnable, 120);
            } else {
                refreshActiveLyricStyle();
                refreshLyricTextSizes();
            }
        }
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

    private void applySystemBarsPreference() {
        boolean show = PlaybackPrefs.isShowStatusBar(this);
        boolean emergencyActive = (emergencyOverlay != null);
        View decor = getWindow().getDecorView();
        if (rootFrame != null) {
            rootFrame.setPadding(0, 0, 0, 0);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                    | android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
            getWindow().setStatusBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            if (lp.layoutInDisplayCutoutMode != android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                lp.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                getWindow().setAttributes(lp);
            }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        if (show) {
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        } else {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        if (Build.VERSION.SDK_INT >= 20 && rootFrame != null) {
            rootFrame.requestApplyInsets();
        }
    }

    private android.graphics.drawable.Drawable makeThemeButtonBg(int fill, int stroke, float strokeDp) {
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) {
            int rs = PlaybackPrefs.getRingStyle(this);
            return EvaThemeViews.makeRingMatchedChipDrawable(rs, strokeDp > 1.2f, fill, stroke, dp(6), dp(strokeDp), getResources().getDisplayMetrics().density);
        }
        return new EvaThemeViews.FloatingDockGhostButtonDrawable(fill, stroke, dp(6), dp(strokeDp));
    }

    private int getUnitAccentColor() {
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) return EvaThemeViews.COLOR_UNIT02_PRIMARY;
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) return EvaThemeViews.COLOR_UNIT00_PRIMARY;
        return EvaThemeViews.COLOR_GREEN;
    }

    private int getUnitAccentStrokeColor() {
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) return EvaThemeViews.COLOR_UNIT02_PRIMARY;
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) return EvaThemeViews.COLOR_UNIT00_PRIMARY;
        return EvaThemeViews.COLOR_PURPLE;
    }

    private int getUnitAccentSoftTextColor() {
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) return Color.rgb(255, 188, 178);
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) return Color.rgb(186, 230, 253);
        return Color.rgb(142, 238, 152);
    }

    private int getUnitBtnFillColor(int alpha) {
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) return Color.argb(alpha, 32, 11, 14);
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) return Color.argb(alpha, 7, 22, 38);
        return Color.argb(alpha, 16, 13, 28);
    }

    private int getUnitNeutralStrokeColor() {
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) return Color.argb(110, 200, 96, 86);
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) return Color.argb(106, 86, 168, 212);
        return Color.argb(102, 122, 108, 174);
    }

    private void applySearchBarTheme() {
        int stroke = getUnitAccentStrokeColor();
        int dimStroke = Color.argb(185, Color.red(stroke), Color.green(stroke), Color.blue(stroke));
        int fill = getUnitBtnFillColor(195);
        int inputFill = currentUiTheme == EvaThemeViews.THEME_MAGI_3 ? Color.argb(225, 24, 10, 12)
                : (currentUiTheme == EvaThemeViews.THEME_MAGI_2 ? Color.argb(225, 6, 18, 32) : Color.argb(220, 18, 14, 34));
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

    private int getUnitLyricSweepColor(boolean combat) {
        if (combat) {
            return PlaybackPrefs.isNightMode(this) ? EvaThemeViews.COLOR_AMBER : EvaThemeViews.COLOR_EMERGENCY_RED;
        }
        if (PlaybackPrefs.isNightMode(this)) {
            return currentUiTheme == EvaThemeViews.THEME_MAGI_3 ? Color.rgb(232, 168, 73)
                    : (currentUiTheme == EvaThemeViews.THEME_MAGI_2 ? Color.rgb(125, 200, 232) : Color.rgb(124, 214, 120));
        }
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) return EvaThemeViews.COLOR_UNIT02_PRIMARY;
        if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) return EvaThemeViews.COLOR_UNIT00_PRIMARY;
        return EvaThemeViews.COLOR_GREEN;
    }

    private void updateNervBadgeDrawable() {
        if (nervLogoView == null) return;
        int mode = PlaybackPrefs.getNervBadgeMode(this);
        int theme = PlaybackPrefs.getUiTheme(this);
        int resId;
        if (mode == 1) {
            // 三機專屬: EVA-00 / EVA-01 / EVA-02
            resId = (theme == UiThemeSpec.ID_UNIT_00) ? R.drawable.nerv_unit_00
                    : ((theme == UiThemeSpec.ID_UNIT_02) ? R.drawable.nerv_unit_02 : R.drawable.nerv_unit_01);
        } else {
            // 經典純標: Official captionless NERV + fig-leaf silhouette × 3 theme gradients
            resId = (theme == UiThemeSpec.ID_UNIT_00) ? R.drawable.nerv_classic_unit00
                    : ((theme == UiThemeSpec.ID_UNIT_02) ? R.drawable.nerv_classic_unit02 : R.drawable.nerv_classic_unit01);
        }
        nervLogoView.setImageResource(resId);
    }

    private void applyUiTheme() {
        currentUiTheme = PlaybackPrefs.getUiTheme(this);
        UiThemeSpec spec = UiThemeSpec.of(currentUiTheme);
        boolean isUnit02 = (currentUiTheme == UiThemeSpec.ID_UNIT_02);
        boolean isUnit00 = (currentUiTheme == UiThemeSpec.ID_UNIT_00);
        if (hudBg != null) hudBg.setThemeMode(currentUiTheme);
        if (Build.VERSION.SDK_INT >= 21) {
            UiThemeSpec dsTypo = UiThemeSpec.of(currentUiTheme);
            if (trackTitleView != null) trackTitleView.setLetterSpacing(dsTypo.titleLetterSpacing);
            if (trackSubView != null) trackSubView.setLetterSpacing(dsTypo.subtitleLetterSpacing);
        }
        if (discView != null) discView.setThemeMode(currentUiTheme);
        if (hudLayer != null) hudLayer.setUiTheme(currentUiTheme);
        updateNervBadgeDrawable();

        if (btnGear != null) {
            btnGear.setVisibility(View.GONE);
            btnGear.setText("[ SYS ]");
            btnGear.setTextSize(9.5f);
            btnGear.setTextColor(Color.rgb(196, 190, 224));
            btnGear.setTypeface(Typeface.MONOSPACE);
            btnGear.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.rgb(16, 14, 28), Color.rgb(74, 46, 136), dp(4), dp(1)));
        }
        if (seekBar != null) applyEvaSeekBarStyle(seekBar);

        boolean useGlass = hudBg != null && hudBg.hasActiveAmbientBlur();
        boolean emgNow = PlaybackPrefs.isCombatMode(this) || PlaybackPrefs.isEmergencyStripes(this);
        int unitAccent = spec.primary;
        // V180: Keep unit primary accent locked so warm/dark covers never muddy EVA-01 controls
        int accent = emgNow ? EvaThemeViews.COLOR_EMERGENCY_RED : unitAccent;
        int fillMuted = useGlass
                ? (isUnit02 ? Color.argb(130, 22, 9, 11) : (isUnit00 ? Color.argb(122, 7, 18, 30) : Color.argb(115, 10, 10, 18)))
                : (isUnit02 ? Color.rgb(24, 10, 12) : (isUnit00 ? Color.rgb(8, 20, 34) : Color.rgb(14, 12, 24)));
        int strokeMuted = useGlass
                ? Color.argb(185, Color.red(accent), Color.green(accent), Color.blue(accent))
                : (isUnit02 ? Color.argb(190, 255, 59, 48)
                : (isUnit00 ? Color.argb(175, 56, 189, 248) : Color.argb(175, 132, 86, 224)));
        if (btnGear != null && useGlass) {
            btnGear.setBackground(new EvaThemeViews.ChamferButtonDrawable(fillMuted, strokeMuted, dp(4), dp(1)));
        }
        int ringStyle = PlaybackPrefs.getRingStyle(this);
        if (discView != null) {
            discView.setRingStyle(ringStyle);
        }
        if (hudBg != null) {
            hudBg.setRingStyle(ringStyle);
        }
        float uiDp = getResources().getDisplayMetrics().density;
        if (ringStyle != 0) {
            if (btnFavorites != null) btnFavorites.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnPlaylist != null) btnPlaylist.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnPrev != null) btnPrev.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnNext != null) btnNext.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnMode != null) btnMode.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnPlay != null) btnPlay.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, PlaybackPrefs.isCombatMode(this) ? EvaThemeViews.COLOR_EMERGENCY_RED : accent, uiDp, true));
        } else {
            if (btnFavorites != null) btnFavorites.setBackground(makeThemeButtonBg(fillMuted, strokeMuted, 1.4f));
            if (btnPlaylist != null) btnPlaylist.setBackground(makeThemeButtonBg(fillMuted, strokeMuted, 1.4f));
            if (btnPrev != null) btnPrev.setBackground(makeThemeButtonBg(fillMuted, strokeMuted, 1.3f));
            if (btnNext != null) btnNext.setBackground(makeThemeButtonBg(fillMuted, strokeMuted, 1.3f));
            if (btnMode != null) btnMode.setBackground(makeThemeButtonBg(fillMuted, strokeMuted, 1.3f));
            if (btnPlay != null) {
                int playFill = useGlass
                        ? Color.argb(148, Color.red(accent) / 5, Color.green(accent) / 5, Color.blue(accent) / 5)
                        : Color.rgb(28, 18, 52);
                btnPlay.setBackground(spec.roundPlayButton
                        ? EvaThemeViews.makeCircularGlowButton(playFill, accent, dp(2))
                        : EvaThemeViews.makeOctagonButtonDrawable(playFill, accent, dp(2)));
            }
        }
        int panelFill = spec.panelFill;
        int panelStroke = spec.panelStroke;
        boolean glassBoost = !BuildConfig.HAS_CAR_LITE_MODE;
        float chamferPx = dp(spec.panelChamferDp);
        float strokePx = dp(spec.panelStrokeDp);
        if (nervLogoView != null) {
            boolean hideTopBar = ringStyle != 0;
            nervLogoView.setVisibility(hideTopBar ? View.GONE : View.VISIBLE);
            nervLogoView.setBackground(null);
            nervLogoView.setPadding(0, 0, 0, 0);
        }
        if (settingsPanel != null) {
            settingsPanel.setBackground(EvaThemeViews.makeRingMatchedDrawerDrawable(
                    ringStyle, panelFill, panelStroke, accent, chamferPx, strokePx, uiDp, glassBoost, false));
        }
        if (plPanel != null) {
            plPanel.setBackground(EvaThemeViews.makeRingMatchedDrawerDrawable(
                    ringStyle, panelFill, panelStroke, accent, chamferPx, strokePx, uiDp, glassBoost, isPortraitUi));
        }
        if (bottomDockBar != null) {
            // V179: Keep bottom control area open over the OLED scrim to avoid box-in-a-box clipping
            bottomDockBar.setBackgroundColor(Color.TRANSPARENT);
        }
        if (tabQueueBtn != null) {
            tabQueueBtn.setBackground(makeDrawerChamferBg(activeDrawerTab == 0));
            tabQueueBtn.setTextColor(activeDrawerTab == 0 ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        }
        if (tabFavBtn != null) {
            tabFavBtn.setBackground(makeDrawerChamferBg(activeDrawerTab == 1));
            tabFavBtn.setTextColor(activeDrawerTab == 1 ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        }
        if (tabLibBtn != null) {
            tabLibBtn.setBackground(makeDrawerChamferBg(activeDrawerTab == 2));
            tabLibBtn.setTextColor(activeDrawerTab == 2 ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        }
        if (drawerPanel != null) {
            if (ringStyle != 0) {
                drawerPanel.setBackgroundColor(Color.TRANSPARENT);
            } else {
                drawerPanel.setBackground(new EvaThemeViews.ChamferButtonDrawable(panelFill, panelStroke, dp(8), dp(1.2f), false));
            }
        }
        applySearchBarTheme();
        for (Runnable r : drawerThemeRefreshers) {
            if (r != null) r.run();
        }
        for (Runnable r : settingsThemeRefreshers) {
            if (r != null) r.run();
        }
        applyCombatAndEmergencyState();
        refreshActiveLyricStyle();
        applyUiLanguage();
    }

    private void applyUiLanguage() {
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

    private void applyCombatAndEmergencyState() {
        refreshUiRuntimeFlags();
        boolean combat = uiCombatModeCached;
        boolean emergency = combat || PlaybackPrefs.isEmergencyStripes(this);
        boolean isUnit02 = (currentUiTheme == EvaThemeViews.THEME_MAGI_3);
        boolean isUnit00 = (currentUiTheme == EvaThemeViews.THEME_MAGI_2);
        if (hudBg != null) {
            hudBg.setAnimationsEnabled(uiAnimationsEnabledCached);
            hudBg.setAmbientStyle(PlaybackPrefs.getAmbientStyle(this));
            hudBg.setAmbientBlurEnabled(PlaybackPrefs.isAmbientBlurEnabled(this));
            hudBg.setEmergencyMode(emergency);
            if (discView != null) discView.setEmergencyMode(emergency);
        }
        if (btnCombat != null) {
            boolean useGlassC = hudBg != null && hudBg.hasActiveAmbientBlur();
            int cUnit = isUnit02 ? EvaThemeViews.COLOR_UNIT02_PRIMARY
                    : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_PRIMARY : EvaThemeViews.COLOR_PURPLE);
            int cAcc = (isUnit02 || isUnit00) ? cUnit : (useGlassC ? hudBg.getAmbientAccentColor() : cUnit);
            int fill = combat
                    ? Color.rgb(72, 22, 24)
                    : (useGlassC
                        ? (isUnit02 ? Color.argb(130, 22, 9, 11) : (isUnit00 ? Color.argb(122, 7, 18, 30) : Color.argb(115, 10, 10, 18)))
                        : (isUnit02 ? Color.rgb(24, 10, 12) : (isUnit00 ? Color.rgb(8, 20, 34) : Color.rgb(14, 18, 24))));
            int stroke = combat
                    ? EvaThemeViews.COLOR_EMERGENCY_RED
                    : ((isUnit02 || isUnit00) ? Color.argb(185, Color.red(cAcc), Color.green(cAcc), Color.blue(cAcc))
                        : (useGlassC ? Color.argb(185, Color.red(cAcc), Color.green(cAcc), Color.blue(cAcc))
                                     : Color.argb(175, 132, 86, 224)));
            int ringStyle = PlaybackPrefs.getRingStyle(this);
            float uiDp = getResources().getDisplayMetrics().density;
            if (ringStyle != 0) {
                btnCombat.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(
                        ringStyle, combat ? EvaThemeViews.COLOR_EMERGENCY_RED : cAcc, uiDp, false));
            } else {
                btnCombat.setBackground(makeThemeButtonBg(fill, stroke, 1.5f));
            }
            btnCombat.setTextColor(combat ? EvaThemeViews.COLOR_AMBER : Color.WHITE);
            ZhConverter.setText(btnCombat, combat ? "⚠ 暴走模式" : "◉ 通常待機");
            if (btnPlay != null && ringStyle != 0) {
                btnPlay.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(
                        ringStyle, combat ? EvaThemeViews.COLOR_EMERGENCY_RED : cAcc, uiDp, true));
            }
        }
        if (specPillsRow != null) {
            specPillsRow.setVisibility(View.GONE);
        }
        if (specInlineView != null) {
            specInlineView.setVisibility(View.GONE);
        }
        if (trackTitleView != null) {
            if (!isPortraitUi) {
                trackTitleView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
                trackTitleView.setTextSize(isCompactSplitUi ? 16.5f : (isPortraitUi ? 21 : 24));
                trackTitleView.setPadding(dp(2), dp(2), dp(6), dp(2));
            } else {
                trackTitleView.setGravity(Gravity.CENTER);
                trackTitleView.setTextSize(isCompactSplitUi ? 17f : (isPortraitUi ? 22 : 20));
                trackTitleView.setPadding(dp(6), dp(2), dp(6), dp(2));
            }
        }
        if (trackSubView != null) {
            if (!isPortraitUi) {
                trackSubView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
                trackSubView.setTextSize(isCompactSplitUi ? 11f : (isPortraitUi ? 13 : 14));
                trackSubView.setPadding(dp(2), dp(4), dp(6), dp(4));
            } else {
                trackSubView.setGravity(Gravity.CENTER);
                trackSubView.setTextSize(isCompactSplitUi ? 11f : hudText(12));
                trackSubView.setPadding(dp(6), dp(4), dp(6), dp(6));
            }
        }
        if (lyricStatusView != null) {
            boolean showStatus = !combat && PlaybackPrefs.isShowLyricStatus(this);
            lyricStatusView.setVisibility(showStatus ? View.VISIBLE : View.GONE);
            if (mainFavBtn != null) mainFavBtn.setVisibility(View.VISIBLE);
            boolean floatLeft = !isPortraitUi;
            lyricStatusView.setGravity(floatLeft ? (Gravity.LEFT | Gravity.CENTER_VERTICAL) : Gravity.CENTER);
            if (lyricStatusRow != null) {
                lyricStatusRow.setGravity(floatLeft ? (Gravity.LEFT | Gravity.CENTER_VERTICAL) : Gravity.CENTER);
            }
            lyricStatusView.setPadding(floatLeft ? dp(2) : 0, 0, 0, 0);
        }
        boolean expandCombatLyrics = combat && !isPortraitUi;
        boolean expandPortraitCombat = combat && isPortraitUi;
        boolean portraitFull = isPortraitUi && (portraitLyricsExpanded || expandPortraitCombat);
        if (hudBg != null) {
            hudBg.setHideMidDivider(expandCombatLyrics || isUltraShortSplitUi);
        }
        if (hudLayer != null) {
            hudLayer.setCombatExpanded(expandCombatLyrics);
            hudLayer.setPortraitLyricsExpanded(portraitFull);
        }
        if (discTapZone != null) {
            discTapZone.setVisibility(portraitFull ? View.GONE : View.VISIBLE);
        }
        if (eggQuoteView != null) {
            boolean showEq = !portraitFull && !portraitLyricsExpanded && !isCompactSplitUi && currentEggQuoteText != null && !currentEggQuoteText.isEmpty();
            eggQuoteView.setVisibility(showEq ? View.VISIBLE : View.GONE);
        }
        if (discView != null) {
            boolean animOn = PlaybackPrefs.isAnimationsEnabled(this);
            discView.animate().cancel();
            if (portraitFull) {
                if (animOn) {
                    discView.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(180).start();
                } else {
                    discView.setAlpha(0f);
                    discView.setScaleX(0.92f);
                    discView.setScaleY(0.92f);
                }
            } else {
                if (animOn) {
                    discView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).start();
                } else {
                    discView.setAlpha(1f);
                    discView.setScaleX(1f);
                    discView.setScaleY(1f);
                }
            }
        }
        if (combatMiniTitleView != null) {
            combatMiniTitleView.setVisibility(combat ? View.VISIBLE : View.GONE);
            if (combat) combatMiniTitleView.setSelected(true);
        }
        if (syncRatioView != null) {
            syncRatioView.setVisibility(combat ? View.VISIBLE : View.GONE);
        }
        if (lyricScroll != null) {
            lyricScroll.setPadding(0, combat ? dp(10) : 0, 0, combat ? dp(10) : 0);
            lyricScroll.setClipToPadding(true);
        }
        if (trackTitleView != null && trackTitleView.getParent() instanceof View) {
            View mid = (View) trackTitleView.getParent();
            boolean hideMid = expandCombatLyrics || portraitFull;
            boolean animOn = PlaybackPrefs.isAnimationsEnabled(this);
            if (hideMid) {
                if (animOn && mid.getVisibility() == View.VISIBLE) {
                    mid.animate().alpha(0f).translationY(-dp(10)).setDuration(180).withEndAction(() -> {
                        boolean cNow = PlaybackPrefs.isCombatMode(MainActivity.this);
                        if (cNow || (isPortraitUi && portraitLyricsExpanded)) {
                            mid.setVisibility(View.INVISIBLE);
                        }
                    }).start();
                } else {
                    mid.setAlpha(0f);
                    mid.setVisibility(View.INVISIBLE);
                }
            } else {
                mid.setVisibility(View.VISIBLE);
                if (animOn) {
                    mid.setTranslationY(-dp(8));
                    mid.animate().alpha(1f).translationY(0f).setDuration(220).start();
                } else {
                    mid.setAlpha(1f);
                    mid.setTranslationY(0f);
                }
            }
        }
        if (combatStateInitialized && combat != lastCombatState) {
            if (hudBg != null) hudBg.triggerCombatFlash(combat);
            if (discView != null && PlaybackPrefs.isAnimationsEnabled(this)) discView.triggerSyncPulse();
        }
        lastCombatState = combat;
        combatStateInitialized = true;
        refreshLyricTextSizes();
        if (seekBar != null) applyEvaSeekBarStyle(seekBar);
        refreshActiveLyricStyle();
        if (!currentLyrics.isEmpty() && lastLyricIndex >= 0 && lastLyricIndex < lyricRows.getChildCount()) {
            View curV = lyricRows.getChildAt(lastLyricIndex);
            if (curV instanceof EvaThemeViews.EvaLyricTextView) {
                int posNow = getSvcPosition();
                long ls = currentLyrics.get(lastLyricIndex).timeMs;
                long le = (lastLyricIndex + 1 < currentLyrics.size())
                        ? currentLyrics.get(lastLyricIndex + 1).timeMs
                        : Math.max(ls + 4000L, (long) svcDurationMs);
                long ld = Math.max(600L, le - ls);
                float frac = Math.max(0f, Math.min(1f, (posNow - ls) / (float) ld));
                long rem = Math.max(0L, le - posNow);
                ((EvaThemeViews.EvaLyricTextView) curV).startSweep(
                        frac, rem, getUnitLyricSweepColor(combat), PlaybackPrefs.isAnimationsEnabled(this) && svcPlaying);
            }
        }
    }

    private void applyEvaSeekBarStyle(SeekBar bar) {
        int style = PlaybackPrefs.getSeekBarStyle(this);
        boolean emergency = PlaybackPrefs.isCombatMode(this) || PlaybackPrefs.isEmergencyStripes(this);
        float dpF = getResources().getDisplayMetrics().density;
        int max = Math.max(1, bar.getMax());
        if (style == 0) {
            EvaThemeViews.FloatingSlantSeekBarDrawable track;
            EvaThemeViews.FloatingSlantThumbDrawable thumb;
            if (currentUiTheme == EvaThemeViews.THEME_MAGI_3) {
                track = new EvaThemeViews.FloatingSlantSeekBarDrawable(emergency, dpF,
                        EvaThemeViews.COLOR_UNIT02_PRIMARY, EvaThemeViews.COLOR_UNIT02_SECONDARY, Color.argb(135, 58, 28, 30));
                thumb = new EvaThemeViews.FloatingSlantThumbDrawable(emergency, dpF, EvaThemeViews.COLOR_UNIT02_SECONDARY, false);
            } else if (currentUiTheme == EvaThemeViews.THEME_MAGI_2) {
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
        } else {
            EvaThemeViews.EvaSeekBarDrawable track = new EvaThemeViews.EvaSeekBarDrawable(style, emergency, dpF);
            bar.setProgressDrawable(track);
            track.setLevel(Math.round(bar.getProgress() * 10000f / max));
            bar.setThumb(new EvaThemeViews.EvaSeekThumbDrawable(style, emergency, dpF));
            bar.setThumbOffset(dp(style == EvaThemeViews.SEEK_DUAL_FIBER ? 7 : 6));
        }
        if (Build.VERSION.SDK_INT >= 21) {
            bar.setSplitTrack(false);
            bar.setThumbTintList(null);
            bar.setProgressTintList(null);
            bar.setProgressBackgroundTintList(null);
        }
    }

    private void switchDrawerTab(int tab) {
        activeDrawerTab = tab;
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

    private Drawable makeDrawerChamferBg(boolean accent) {
        int hiAcc = getUnitAccentColor();
        int fill = accent ? getUnitBtnFillColor(165) : Color.argb(115, 16, 15, 28);
        int stroke = accent
                ? Color.argb(215, Color.red(hiAcc), Color.green(hiAcc), Color.blue(hiAcc))
                : getUnitNeutralStrokeColor();
        float d = getResources().getDisplayMetrics().density;
        int ringStyle = PlaybackPrefs.getRingStyle(this);
        return EvaThemeViews.makeRingMatchedChipDrawable(ringStyle, accent, fill, stroke, dp(6), Math.max(1f, (accent ? 1.35f : 1.05f) * d), d);
    }

    private void applyDrawerBackdropBlur(boolean active) {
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

    private void syncDrawerBackdropBlur() {
        boolean plVis = playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE && !playlistClosing;
        boolean setVis = settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE && !settingsClosing;
        applyDrawerBackdropBlur(plVis || setVis);
    }

    private void refreshDrawerSourceBanner() {
        if (drawerSourceBanner == null) return;
        String src = svcActiveQueueSource == null ? "" : svcActiveQueueSource;
        String srcLabel;
        if ("favorites".equals(src)) srcLabel = "精選";
        else if ("recent".equals(src)) srcLabel = "最近";
        else if ("most".equals(src)) srcLabel = "常聽";
        else srcLabel = "";
        int acc = getUnitAccentColor();
        if (!srcLabel.isEmpty()) {
            drawerSourceBanner.setText(ZhConverter.tr("● 當前播放來源：" + srcLabel));
            drawerSourceBanner.setTextColor(Color.rgb(142, 238, 152));
            drawerSourceBanner.setBackground(EvaThemeViews.makeRingMatchedChipDrawable(
                    PlaybackPrefs.getRingStyle(this),
                    true, Color.argb(62, Color.red(acc), Color.green(acc), Color.blue(acc)),
                    Color.argb(145, Color.red(acc), Color.green(acc), Color.blue(acc)),
                    dp(5), dp(0.9f), getResources().getDisplayMetrics().density));
        } else {
            drawerSourceBanner.setText(ZhConverter.tr("○ 當前播放來源：出擊序列"));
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
        openUnifiedDrawer(svcQueue.isEmpty() ? 2 : 0);
    }

    private void closePlaylistDrawerInstant() {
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

    private void closePlaylistDrawer() {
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

    private void refreshSettingsOffsetUi() {
        if (settingsOffsetRefresher != null) {
            settingsOffsetRefresher.run();
        }
    }

    private void openSettingsDrawer() {
        openSettingsDrawer(nervLogoView);
    }

    private void openSettingsDrawer(final View anchor) {
        closePlaylistDrawerInstant();
        refreshSettingsOffsetUi();
        if (settingsCoverModeRefresher != null) settingsCoverModeRefresher.run();
        refreshSettingsUpdateFooter();
        updateOverlayPanelWidths(isPortraitUi);
        if (settingsOverlay == null) return;
        settingsClosing = false;
        settingsOverlay.animate().cancel();
        if (settingsPanel != null) settingsPanel.animate().cancel();
        settingsOverlay.setVisibility(View.VISIBLE);
        settingsOverlay.bringToFront();
        applyDrawerBackdropBlur(true);
        if (!uiAnimationsEnabledCached || settingsPanel == null) {
            settingsOverlay.setAlpha(1f);
            if (settingsPanel != null) {
                settingsPanel.setScaleX(1f);
                settingsPanel.setScaleY(1f);
                settingsPanel.setAlpha(1f);
            }
            return;
        }
        final UiThemeSpec spec = UiThemeSpec.of(currentUiTheme);
        boolean slideFromBottom = PlaybackPrefs.getRingStyle(this) != 0;
        if (slideFromBottom) {
            float startY = settingsPanel.getHeight() > 0
                    ? settingsPanel.getHeight()
                    : getResources().getDisplayMetrics().heightPixels * 0.85f;
            settingsOverlay.setAlpha(0f);
            settingsPanel.setScaleX(1f);
            settingsPanel.setScaleY(1f);
            settingsPanel.setTranslationY(startY);
            settingsPanel.setAlpha(0.72f);
            settingsOverlay.animate()
                    .alpha(1f)
                    .setDuration(320L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(2.0f))
                    .start();
            settingsPanel.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(320L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(2.3f))
                    .start();
        } else {
            settingsOverlay.setAlpha(0f);
            settingsPanel.setTranslationY(0f);
            settingsPanel.setAlpha(0f);
            settingsPanel.setScaleX(0.16f);
            settingsPanel.setScaleY(0.16f);
            settingsPanel.post(() -> {
                if (settingsPanel == null || settingsOverlay == null || settingsOverlay.getVisibility() != View.VISIBLE) return;
                float pw = Math.max(1f, settingsPanel.getWidth());
                float ph = Math.max(1f, settingsPanel.getHeight());
                float pivotX = pw - dp(36);
                float pivotY = dp(30);
                if (anchor != null && anchor.getWidth() > 0 && anchor.getHeight() > 0) {
                    int[] aLoc = new int[2];
                    int[] pLoc = new int[2];
                    anchor.getLocationInWindow(aLoc);
                    settingsPanel.getLocationInWindow(pLoc);
                    pivotX = (aLoc[0] + anchor.getWidth() * 0.5f) - pLoc[0];
                    pivotY = (aLoc[1] + anchor.getHeight() * 0.5f) - pLoc[1];
                    pivotX = Math.max(0f, Math.min(pw, pivotX));
                    pivotY = Math.max(0f, Math.min(ph, pivotY));
                }
                settingsPanel.setPivotX(pivotX);
                settingsPanel.setPivotY(pivotY);
                settingsOverlay.animate()
                        .alpha(1f)
                        .setDuration(spec.motionStdMs)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(2.0f))
                        .start();
                settingsPanel.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(spec.motionStdMs)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(2.3f))
                        .start();
            });
        }
    }

    private void closeSettingsDrawerInstant() {
        settingsClosing = false;
        if (settingsOverlay != null) {
            settingsOverlay.animate().cancel();
            settingsOverlay.setAlpha(1f);
            settingsOverlay.setVisibility(View.GONE);
        }
        if (settingsPanel != null) {
            settingsPanel.animate().cancel();
            settingsPanel.setTranslationY(0f);
            settingsPanel.setScaleX(1f);
            settingsPanel.setScaleY(1f);
            settingsPanel.setAlpha(1f);
        }
        resetSettingsCollapsedState();
    }

    private void closeSettingsDrawer() {
        if (settingsOverlay == null || settingsOverlay.getVisibility() != View.VISIBLE) {
            syncDrawerBackdropBlur();
            return;
        }
        if (!uiAnimationsEnabledCached || settingsPanel == null) {
            closeSettingsDrawerInstant();
            syncDrawerBackdropBlur();
            return;
        }
        if (settingsClosing) return;
        settingsClosing = true;
        UiThemeSpec spec = UiThemeSpec.of(currentUiTheme);
        settingsOverlay.animate().cancel();
        settingsPanel.animate().cancel();
        settingsOverlay.animate()
                .alpha(0f)
                .setDuration(spec.motionFastMs)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.6f))
                .start();
        boolean slideDown = PlaybackPrefs.getRingStyle(this) != 0;
        if (slideDown) {
            float endY = settingsPanel.getHeight() > 0
                    ? settingsPanel.getHeight()
                    : getResources().getDisplayMetrics().heightPixels * 0.85f;
            settingsPanel.animate()
                    .translationY(endY)
                    .alpha(0.55f)
                    .setDuration(220L)
                    .setInterpolator(new android.view.animation.AccelerateInterpolator(1.6f))
                    .withEndAction(() -> {
                        settingsClosing = false;
                        settingsOverlay.setVisibility(View.GONE);
                        settingsOverlay.setAlpha(1f);
                        settingsPanel.setTranslationY(0f);
                        settingsPanel.setScaleX(1f);
                        settingsPanel.setScaleY(1f);
                        settingsPanel.setAlpha(1f);
                        resetSettingsCollapsedState();
                        syncDrawerBackdropBlur();
                    })
                    .start();
        } else settingsPanel.animate()
                .scaleX(0.16f)
                .scaleY(0.16f)
                .alpha(0f)
                .setDuration(spec.motionFastMs)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.6f))
                .withEndAction(() -> {
                    settingsClosing = false;
                    settingsOverlay.setVisibility(View.GONE);
                    settingsOverlay.setAlpha(1f);
                    settingsPanel.setTranslationY(0f);
                    settingsPanel.setScaleX(1f);
                    settingsPanel.setScaleY(1f);
                    settingsPanel.setAlpha(1f);
                    resetSettingsCollapsedState();
                    syncDrawerBackdropBlur();
                })
                .start();
    }

    private void resetSettingsCollapsedState() {
        for (Runnable r : settingsCollapseResetters) {
            r.run();
        }
        if (settingsScroll != null) {
            settingsScroll.scrollTo(0, 0);
        }
    }

    private FrameLayout buildSettingsOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(195, 4, 3, 10));
        overlay.setVisibility(View.GONE);
        overlay.setOnClickListener(v -> closeSettingsDrawer());

        settingsPanel = new LinearLayout(this);
        LinearLayout panel = settingsPanel;
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.argb(190, 8, 9, 16));
        panel.setClickable(true);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.TRANSPARENT);
        header.setClickable(true);
        header.setPadding(dp(14), dp(10), dp(10), dp(10));

        TextView title = new TextView(this);
        settingsThemeRefreshers.clear();
        title.setText("⚙  NERV / MAGI 系統設定");
        title.setTextColor(getUnitAccentSoftTextColor());
        title.setTextSize(stText(15));
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnClose = new Button(this);
        btnClose.setText("✕");
        btnClose.setTextColor(Color.rgb(214, 208, 236));
        btnClose.setTextSize(stText(13));
        btnClose.setPadding(dp(12), 0, dp(12), 0);
        btnClose.setMinWidth(0); btnClose.setMinimumWidth(0); btnClose.setMinHeight(0); btnClose.setMinimumHeight(0);
        btnClose.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                getUnitBtnFillColor(125), getUnitNeutralStrokeColor(), dp(6), dp(1.1f)));
        btnClose.setOnClickListener(v -> closeSettingsDrawer());
        header.addView(btnClose, new LinearLayout.LayoutParams(-2, dp(32)));
        panel.addView(header, new LinearLayout.LayoutParams(-1, -2));

        final TextView titleRef = title;
        final Button btnCloseRef = btnClose;
        settingsThemeRefreshers.add(() -> {
            titleRef.setTextColor(getUnitAccentSoftTextColor());
            btnCloseRef.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    getUnitBtnFillColor(125), getUnitNeutralStrokeColor(), dp(6), dp(1.1f)));
        });

        settingsCollapseResetters.clear();
        ScrollView scroll = new ScrollView(this);
        settingsScroll = scroll;
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(8), dp(14), dp(16));

        // === SECTION I: 系統與終端行為 ===
        LinearLayout sec1 = addCollapsibleSector(body, "SECTOR 01 // 系統與終端行為", BuildConfig.HAS_CAR_LITE_MODE ? "4項" : "3項", false, Color.rgb(184, 168, 240));

        addSettingLabel(sec1, "01 // 畫面方向");
        LinearLayout oriRow = new LinearLayout(this);
        oriRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] oriLabels = {"自律感應", "固定橫置", "固定縱置"};
        final Button[] oriBtns = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            oriBtns[i] = makeHexPillButton(oriLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                PlaybackPrefs.setOrientationMode(MainActivity.this, idx);
                refreshOptionGroup(oriBtns, idx);
                applyOrientationPreference();
                Toast.makeText(MainActivity.this, ZhConverter.tr("視界方向：" + oriLabels[idx]), Toast.LENGTH_SHORT).show();
            });
            oriBtns[i].setTextSize(stText(11));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
            if (i > 0) lp.setMargins(dp(6), 0, 0, 0);
            oriRow.addView(oriBtns[i], lp);
        }
        refreshOptionGroup(oriBtns, PlaybackPrefs.getOrientationMode(this));
        sec1.addView(oriRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingLabel(sec1, "02 // 介面語言");
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] langLabels = {"繁體中文", "简体中文"};
        final Button[] langBtns = new Button[2];
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            langBtns[i] = makeHexPillButton(langLabels[i], getUnitBtnFillColor(125), getUnitNeutralStrokeColor(), v -> {
                boolean toSimp = (idx == 1);
                PlaybackPrefs.setSimplifiedChinese(MainActivity.this, toSimp);
                ZhConverter.setEnabled(toSimp);
                refreshOptionGroup(langBtns, idx);
                applyUiLanguage();
            });
            langBtns[i].setTag(ZhConverter.TAG_NO_CONVERT);
            langBtns[i].setTextSize(stText(11f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            if (i > 0) lp.leftMargin = dp(6);
            langRow.addView(langBtns[i], lp);
        }
        refreshOptionGroup(langBtns, PlaybackPrefs.isSimplifiedChinese(this) ? 1 : 0);
        settingsThemeRefreshers.add(() -> refreshOptionGroup(langBtns, PlaybackPrefs.isSimplifiedChinese(MainActivity.this) ? 1 : 0));
        sec1.addView(langRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingToggleRow(sec1, "03 // 外部狀態列",
                PlaybackPrefs.isShowStatusBar(this),
                enabled -> {
                    PlaybackPrefs.setShowStatusBar(MainActivity.this, enabled);
                    applySystemBarsPreference();
                });

        final BoolCallback[] syncStripesBtn = new BoolCallback[1];
        final BoolCallback[] syncAnimBtn = new BoolCallback[1];
        final BoolCallback[] syncBlurBtn = new BoolCallback[1];
        final BoolCallback[] syncAtAutoBtn = new BoolCallback[1];
        if (BuildConfig.HAS_CAR_LITE_MODE) {
        final BoolCallback[] syncWakeFrontBtn = new BoolCallback[1];
        final LinearLayout wakeFrontWrap = new LinearLayout(this);
        wakeFrontWrap.setOrientation(LinearLayout.VERTICAL);
        wakeFrontWrap.setPadding(dp(16), 0, 0, 0);
        wakeFrontWrap.setVisibility(View.VISIBLE);

        addSettingToggleRow(sec1, "04 // 車機輕量協議",
                PlaybackPrefs.isCarLiteMode(this),
                enabled -> {
                    if (enabled) {
                        PlaybackPrefs.saveCarLiteSnapshot(
                                MainActivity.this,
                                PlaybackPrefs.isAnimationsEnabled(MainActivity.this),
                                PlaybackPrefs.isAmbientBlurEnabled(MainActivity.this),
                                PlaybackPrefs.isEmergencyStripes(MainActivity.this),
                                PlaybackPrefs.isAtFieldAutoDeployEnabled(MainActivity.this));
                        PlaybackPrefs.setCarLiteMode(MainActivity.this, true);
                        if (hudBg != null) hudBg.setCarLiteMode(true);
                        if (discView != null) {
                            discView.setCarLiteMode(true);
                            discView.resetAtField();
                        }
                        PlaybackPrefs.setAutoResume(MainActivity.this, true);
                        PlaybackPrefs.setWakeBringToFront(MainActivity.this, true);
                        if (syncWakeFrontBtn[0] != null) syncWakeFrontBtn[0].onChanged(true);
                        wakeFrontWrap.setVisibility(View.VISIBLE);
                        PlaybackPrefs.setEmergencyStripes(MainActivity.this, false);
                        PlaybackPrefs.setAnimationsEnabled(MainActivity.this, false);
                        PlaybackPrefs.setAmbientBlurEnabled(MainActivity.this, false);
                        PlaybackPrefs.setAtFieldAutoDeployEnabled(MainActivity.this, false);
                        uiAnimationsEnabledCached = false;
                        uiRuntimeFlagsInitialized = true;
                        if (syncStripesBtn[0] != null) syncStripesBtn[0].onChanged(false);
                        if (syncAnimBtn[0] != null) syncAnimBtn[0].onChanged(false);
                        if (syncBlurBtn[0] != null) syncBlurBtn[0].onChanged(false);
                        if (syncAtAutoBtn[0] != null) syncAtAutoBtn[0].onChanged(false);
                        if (hudBg != null) hudBg.setAmbientBlurEnabled(false);
                        applyCombatAndEmergencyState();
                        updatePlayStateUI(svcPlaying);
                        applyUiTheme();
                        Toast.makeText(MainActivity.this,
                                ZhConverter.tr("車機輕量模式已開啟：已關閉重度渲染並啟用喚醒續播"),
                                Toast.LENGTH_SHORT).show();
                    } else {
                        PlaybackPrefs.setCarLiteMode(MainActivity.this, false);
                        wakeFrontWrap.setVisibility(View.VISIBLE);
                        if (hudBg != null) hudBg.setCarLiteMode(false);
                        if (discView != null) discView.setCarLiteMode(false);
                        boolean[] snap = PlaybackPrefs.consumeCarLiteSnapshot(MainActivity.this);
                        if (snap != null) {
                            boolean prevAtAuto = snap.length > 3 && snap[3];
                            PlaybackPrefs.setAnimationsEnabled(MainActivity.this, snap[0]);
                            PlaybackPrefs.setAmbientBlurEnabled(MainActivity.this, snap[1]);
                            PlaybackPrefs.setEmergencyStripes(MainActivity.this, snap[2]);
                            PlaybackPrefs.setAtFieldAutoDeployEnabled(MainActivity.this, prevAtAuto);
                            uiAnimationsEnabledCached = snap[0];
                            uiRuntimeFlagsInitialized = true;
                            if (!snap[0] && discView != null) discView.resetAtField();
                            if (syncAnimBtn[0] != null) syncAnimBtn[0].onChanged(snap[0]);
                            if (syncBlurBtn[0] != null) syncBlurBtn[0].onChanged(snap[1]);
                            if (syncStripesBtn[0] != null) syncStripesBtn[0].onChanged(snap[2]);
                            if (syncAtAutoBtn[0] != null) syncAtAutoBtn[0].onChanged(prevAtAuto);
                            if (hudBg != null) {
                                hudBg.setAmbientBlurEnabled(snap[1]);
                                if (snap[1] && currentCoverBitmap != null) {
                                    hudBg.setAmbientBlurSource(currentCoverBitmap);
                                }
                            }
                        }
                        applyCombatAndEmergencyState();
                        updatePlayStateUI(svcPlaying);
                        applyUiTheme();
                        Toast.makeText(MainActivity.this,
                                ZhConverter.tr("車機輕量模式已關閉：已恢復原渲染設定"),
                                Toast.LENGTH_SHORT).show();
                    }
                });

        syncWakeFrontBtn[0] = addSettingToggleRowWithSync(wakeFrontWrap, "↳ 喚醒時自動拉回主介面（熄火重啟）",
                PlaybackPrefs.isWakeBringToFront(this),
                enabled -> PlaybackPrefs.setWakeBringToFront(MainActivity.this, enabled));
        sec1.addView(wakeFrontWrap, new LinearLayout.LayoutParams(-1, -2));
        }

        // === SECTION II: 外觀與動力渲染 ===
        LinearLayout sec2 = addCollapsibleSector(body, "SECTOR 02 // 外觀與動力渲染", BuildConfig.HAS_CAR_LITE_MODE ? "8項" : "7項", false, Color.rgb(184, 168, 240));

        // 01-04: 核心外觀標籤組（純 pill 選項，高頻齊整）
        addSettingLabel(sec2, "01 // 機體配色");
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        final int[] themeOrder = UiThemeSpec.DISPLAY_ORDER;
        final Button[] seekBtnsRef = new Button[4];
        final LinearLayout[] unitCards = new LinearLayout[3];
        final TextView[] unitCodes = new TextView[3];
        final TextView[] unitNames = new TextView[3];
        final TextView[] unitBadges = new TextView[3];
        final Runnable refreshUnitCards = () -> {
            int activeId = PlaybackPrefs.getUiTheme(MainActivity.this);
            for (int k = 0; k < 3; k++) {
                UiThemeSpec s = UiThemeSpec.of(themeOrder[k]);
                boolean act = (s.id == activeId);
                int ac = s.primary;
                int fill = act
                        ? Color.argb(150, Color.red(ac) / 4, Color.green(ac) / 4, Color.blue(ac) / 4)
                        : Color.argb(115, 14, 16, 28);
                int stroke = act
                        ? Color.argb(230, Color.red(ac), Color.green(ac), Color.blue(ac))
                        : Color.argb(110, Color.red(ac) / 2 + 40, Color.green(ac) / 2 + 40, Color.blue(ac) / 2 + 40);
                unitCards[k].setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        fill, stroke, dp(7), dp(act ? 1.6f : 1.0f)));
                unitCodes[k].setTextColor(act ? Color.WHITE : Color.argb(185, 204, 210, 228));
                unitNames[k].setTextColor(act ? Color.WHITE : Color.argb(210, 220, 224, 238));
                String unitNum = (s.id == UiThemeSpec.ID_UNIT_00) ? "00" : (s.id == UiThemeSpec.ID_UNIT_02 ? "02" : "01");
                unitBadges[k].setText(act ? "ACTIVE" : unitNum);
                unitBadges[k].setTextColor(act ? Color.rgb(122, 244, 164) : ac);
                unitBadges[k].setBackground(act
                        ? new EvaThemeViews.ChamferButtonDrawable(Color.argb(140, 20, 88, 52), Color.argb(190, 76, 232, 134), dp(4), dp(0.8f))
                        : null);
            }
        };
        for (int i = 0; i < 3; i++) {
            final UiThemeSpec spec = UiThemeSpec.of(themeOrder[i]);
            final int themeId = spec.id;
            final String unitTag = (themeId == UiThemeSpec.ID_UNIT_00) ? "UNIT 00"
                    : (themeId == UiThemeSpec.ID_UNIT_02 ? "UNIT 02" : "UNIT 01");
            final String unitCn = (themeId == UiThemeSpec.ID_UNIT_00) ? "蒼藍"
                    : (themeId == UiThemeSpec.ID_UNIT_02 ? "紅蓮" : "懸浮");
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(9), dp(7), dp(9), dp(8));
            card.setClickable(true);
            card.setOnClickListener(v -> {
                PlaybackPrefs.setUiTheme(MainActivity.this, themeId);
                currentUiTheme = themeId;
                refreshUnitCards.run();
                applyUiTheme();
                if (hudLayer != null) hudLayer.requestLayout();
                Toast.makeText(MainActivity.this, ZhConverter.tr("顯示協議已重構：" + spec.toastName), Toast.LENGTH_SHORT).show();
            });
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView tvCode = new TextView(this);
            tvCode.setTag(ZhConverter.TAG_NO_CONVERT);
            tvCode.setText(unitTag);
            tvCode.setTextSize(stText(9f));
            tvCode.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            top.addView(tvCode, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView tvBadge = new TextView(this);
            tvBadge.setTag(ZhConverter.TAG_NO_CONVERT);
            tvBadge.setTextSize(stText(7.5f));
            tvBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            tvBadge.setPadding(dp(4), dp(1), dp(4), dp(1));
            top.addView(tvBadge, new LinearLayout.LayoutParams(-2, -2));
            card.addView(top, new LinearLayout.LayoutParams(-1, -2));

            TextView tvName = new TextView(this);
            tvName.setText(ZhConverter.tr(unitCn));
            tvName.setTextSize(stText(13f));
            tvName.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams nmLp = new LinearLayout.LayoutParams(-1, -2);
            nmLp.topMargin = dp(4);
            card.addView(tvName, nmLp);

            unitCards[i] = card;
            unitCodes[i] = tvCode;
            unitNames[i] = tvName;
            unitBadges[i] = tvBadge;

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.topMargin = dp(4);
            if (i > 0) lp.setMargins(dp(6), dp(4), 0, 0);
            themeRow.addView(card, lp);
        }
        refreshUnitCards.run();
        settingsThemeRefreshers.add(refreshUnitCards);
        sec2.addView(themeRow, new LinearLayout.LayoutParams(-1, -2));

        // V200 streamlined SECTOR 02: removed redundant NERV badge & persistent EMERGENCY stripes
        {
            addSettingLabel(sec2, "02 // 唱片外圈與按鍵材質");
            LinearLayout ringStyleRow = new LinearLayout(this);
            ringStyleRow.setOrientation(LinearLayout.HORIZONTAL);
            ringStyleRow.setPadding(dp(2), 0, 0, dp(6));
            final String[] ringStyleLabels = {"經典機械", "液態玻璃", "懸浮光暈", "冷冽陶瓷"};
            final Button[] ringStyleBtns = new Button[4];
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                ringStyleBtns[i] = makeHexPillButton(ZhConverter.tr(ringStyleLabels[i]), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                    PlaybackPrefs.setRingStyle(MainActivity.this, idx);
                    refreshOptionGroup(ringStyleBtns, idx);
                    if (discView != null) discView.setRingStyle(idx);
                    applyUiTheme();
                    Toast.makeText(MainActivity.this, ZhConverter.tr("唱片與按鍵材質：" + ringStyleLabels[idx]), Toast.LENGTH_SHORT).show();
                });
                ringStyleBtns[i].setTextSize(stText(10f));
                ringStyleBtns[i].setSingleLine(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(32), 1f);
                if (i > 0) lp.setMargins(dp(5), 0, 0, 0);
                ringStyleRow.addView(ringStyleBtns[i], lp);
            }
            refreshOptionGroup(ringStyleBtns, PlaybackPrefs.getRingStyle(this));
            sec2.addView(ringStyleRow, new LinearLayout.LayoutParams(-1, -2));
        }

        // V200 merged 4-in-1 背景氛圍 (關閉 / 柔光 / 流光 / 網格)
        addSettingLabel(sec2, "03 // 背景氛圍");
        {
            LinearLayout ambientStyleRow = new LinearLayout(this);
            ambientStyleRow.setOrientation(LinearLayout.HORIZONTAL);
            final String[] ambientLabels = {"關閉", "柔光", "流光", "網格"};
            final Button[] ambientBtns = new Button[4];
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                ambientBtns[i] = makeHexPillButton(ZhConverter.tr(ambientLabels[i]), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                    boolean enabled = (idx > 0);
                    PlaybackPrefs.setAmbientBlurEnabled(MainActivity.this, enabled);
                    PlaybackPrefs.updateCarLiteSnapshotBlurIfActive(MainActivity.this, enabled);
                    if (enabled) {
                        int style = idx - 1;
                        PlaybackPrefs.setAmbientStyle(MainActivity.this, style);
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
                    Toast.makeText(MainActivity.this, ZhConverter.tr("背景氛圍：" + ambientLabels[idx]), Toast.LENGTH_SHORT).show();
                });
                ambientBtns[i].setTextSize(stText(10.5f));
                ambientBtns[i].setSingleLine(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
                if (i > 0) lp.setMargins(dp(5), 0, 0, 0);
                ambientStyleRow.addView(ambientBtns[i], lp);
            }
            int initAmbientIdx = PlaybackPrefs.isAmbientBlurEnabled(this)
                    ? (PlaybackPrefs.getAmbientStyle(this) + 1) : 0;
            refreshOptionGroup(ambientBtns, initAmbientIdx);
            syncBlurBtn[0] = enabled -> refreshOptionGroup(
                    ambientBtns, enabled ? (PlaybackPrefs.getAmbientStyle(MainActivity.this) + 1) : 0);
            sec2.addView(ambientStyleRow, new LinearLayout.LayoutParams(-1, -2));
        }

        TextView coverModeLbl = new TextView(this);
        coverModeLbl.setText("04 // 封面映像協議");
        coverModeLbl.setTextColor(Color.rgb(220, 214, 240));
        coverModeLbl.setTextSize(stText(11.5f));
        LinearLayout.LayoutParams cmLblLp = new LinearLayout.LayoutParams(-1, -2);
        cmLblLp.topMargin = dp(10);
        cmLblLp.bottomMargin = dp(6);
        sec2.addView(coverModeLbl, cmLblLp);

        LinearLayout coverModeRow = new LinearLayout(this);
        coverModeRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] coverModeLabels = {"原始優先", "三機彩蛋", "NERV 強制"};
        final Button[] coverModeBtns = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            coverModeBtns[i] = makeHexPillButton(coverModeLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                PlaybackPrefs.setCoverDisplayMode(MainActivity.this, idx);
                refreshOptionGroup(coverModeBtns, idx);
                refreshCurrentTrackDisplayCover();
                Toast.makeText(MainActivity.this, ZhConverter.tr("封面映像模式：" + coverModeLabels[idx]), Toast.LENGTH_SHORT).show();
            });
            coverModeBtns[i].setTextSize(stText(10.5f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            if (i > 0) lp.setMargins(dp(5), 0, 0, 0);
            coverModeRow.addView(coverModeBtns[i], lp);
        }
        settingsCoverModeRefresher = () -> refreshOptionGroup(coverModeBtns, PlaybackPrefs.getCoverDisplayMode(this));
        settingsCoverModeRefresher.run();
        sec2.addView(coverModeRow, new LinearLayout.LayoutParams(-1, -2));

        // V200 merged 4-in-1 切歌 AT 力場 (關閉 / 絕對屏障 / 經典力場 / 撕裂突破)
        addSettingLabel(sec2, "05 // 切歌 AT 力場");
        {
            LinearLayout atStyleRow = new LinearLayout(this);
            atStyleRow.setOrientation(LinearLayout.HORIZONTAL);
            final String[] atLabels = {"關閉", "絕對屏障", "經典力場", "撕裂突破"};
            final String[] atToastNames = {"關閉", "絕對屏障 (ABSOLUTE BARRIER)", "經典力場 (CLASSIC)", "撕裂突破 (BREACH)"};
            final Button[] atBtns = new Button[4];
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                atBtns[i] = makeHexPillButton(ZhConverter.tr(atLabels[i]), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                    boolean enabled = (idx > 0);
                    PlaybackPrefs.setAtFieldAutoDeployEnabled(MainActivity.this, enabled);
                    PlaybackPrefs.updateCarLiteSnapshotAtAutoIfActive(MainActivity.this, enabled);
                    if (enabled) {
                        int style = idx - 1;
                        PlaybackPrefs.setAtFieldStyle(MainActivity.this, style);
                        if (discView != null) discView.setAtFieldStyle(style);
                        if (!uiAnimationsEnabledCached) {
                            PlaybackPrefs.setAnimationsEnabled(MainActivity.this, true);
                            PlaybackPrefs.updateCarLiteSnapshotAnimIfActive(MainActivity.this, true);
                            uiAnimationsEnabledCached = true;
                            uiRuntimeFlagsInitialized = true;
                            if (syncAnimBtn[0] != null) syncAnimBtn[0].onChanged(true);
                            updatePlayStateUI(svcPlaying);
                            PlaybackPrefs.appendLifecycleLog(MainActivity.this, "ATField",
                                    "auto_enable_anim_for_at_style=" + style);
                            Toast.makeText(MainActivity.this,
                                    ZhConverter.tr("AT 力場：" + atToastNames[idx] + "（已聯動開啟同步動效）"),
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(MainActivity.this, ZhConverter.tr("AT 力場：" + atToastNames[idx]), Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        if (discView != null) discView.resetAtField();
                        Toast.makeText(MainActivity.this, ZhConverter.tr("AT 力場：已關閉"), Toast.LENGTH_SHORT).show();
                    }
                    refreshOptionGroup(atBtns, idx);
                });
                atBtns[i].setTextSize(stText(9.5f));
                atBtns[i].setSingleLine(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
                if (i > 0) lp.setMargins(dp(4), 0, 0, 0);
                atStyleRow.addView(atBtns[i], lp);
            }
            int initAtIdx = PlaybackPrefs.isAtFieldAutoDeployEnabled(this)
                    ? (PlaybackPrefs.getAtFieldStyle(this) + 1) : 0;
            refreshOptionGroup(atBtns, initAtIdx);
            syncAtAutoBtn[0] = enabled -> refreshOptionGroup(
                    atBtns, enabled ? (PlaybackPrefs.getAtFieldStyle(MainActivity.this) + 1) : 0);
            sec2.addView(atStyleRow, new LinearLayout.LayoutParams(-1, -2));
        }

        addSettingLabel(sec2, "06 // 進度軌樣式");
        LinearLayout seekStyleRow = new LinearLayout(this);
        seekStyleRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] seekLabels = {"懸浮軌", "同步格", "警示紋", "雙軌"};
        final Button[] seekBtns = seekBtnsRef;
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            seekBtns[i] = makeHexPillButton(seekLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                PlaybackPrefs.setSeekBarStyle(MainActivity.this, idx);
                refreshOptionGroup(seekBtns, idx);
                if (seekBar != null) applyEvaSeekBarStyle(seekBar);
                Toast.makeText(MainActivity.this, ZhConverter.tr("進度軌協議已切換：" + seekBtns[idx].getText()), Toast.LENGTH_SHORT).show();
            });
            seekBtns[i].setTextSize(stText(10.5f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            if (i > 0) lp.setMargins(dp(5), 0, 0, 0);
            seekStyleRow.addView(seekBtns[i], lp);
        }
        refreshOptionGroup(seekBtns, PlaybackPrefs.getSeekBarStyle(this));
        sec2.addView(seekStyleRow, new LinearLayout.LayoutParams(-1, -2));

        syncAnimBtn[0] = addSettingToggleRowWithSync(sec2, "07 // LCL 同步環與歌詞動效",
                PlaybackPrefs.isAnimationsEnabled(this),
                enabled -> {
                    PlaybackPrefs.setAnimationsEnabled(MainActivity.this, enabled);
                    PlaybackPrefs.updateCarLiteSnapshotAnimIfActive(MainActivity.this, enabled);
                    uiAnimationsEnabledCached = enabled;
                    uiRuntimeFlagsInitialized = true;
                    if (!enabled && discView != null) discView.resetAtField();
                    updatePlayStateUI(svcPlaying);
                });

        if (BuildConfig.HAS_CAR_LITE_MODE) {
            addSettingToggleRow(sec2, "08 // 夜航暗琥珀濾鏡",
                    PlaybackPrefs.isNightMode(this),
                    enabled -> {
                        PlaybackPrefs.setNightMode(MainActivity.this, enabled);
                        refreshActiveLyricStyle();
                        applyUiTheme();
                    });
        }

        // === SECTION III: 言语同调与解析模块（默认收起，点击展开） ===
        // SECTOR 03 unified collapsible card

        final String[] fontLabels = {"標準", "偏大", "超大"};
        final boolean[] lyricsExpanded = {false};

        LinearLayout lyricCollapseHeader = new LinearLayout(this);
        lyricCollapseHeader.setOrientation(LinearLayout.HORIZONTAL);
        lyricCollapseHeader.setGravity(Gravity.CENTER_VERTICAL);
        lyricCollapseHeader.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));
        lyricCollapseHeader.setPadding(dp(12), dp(9), dp(12), dp(9));

        final TextView lyricHeadTitle = new TextView(this);
        ZhConverter.setText(lyricHeadTitle, "▸ SECTOR 03 // 歌詞同調與檢索模組");
        lyricHeadTitle.setTextColor(getUnitAccentSoftTextColor());
        lyricHeadTitle.setTextSize(stText(11.5f));
        lyricHeadTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        lyricCollapseHeader.addView(lyricHeadTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView lyricHeadSummary = new TextView(this);
        ZhConverter.setText(lyricHeadSummary, "6項 · 展開 ▾");
        lyricHeadSummary.setTextColor(Color.rgb(154, 148, 184));
        lyricHeadSummary.setTypeface(Typeface.MONOSPACE);
        lyricHeadSummary.setTextSize(stText(10f));
        lyricCollapseHeader.addView(lyricHeadSummary, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout.LayoutParams lhLp = new LinearLayout.LayoutParams(-1, -2);
        lhLp.setMargins(0, dp(8), 0, 0);
        body.addView(lyricCollapseHeader, lhLp);

        final LinearLayout lyricSubGroup = new LinearLayout(this);
        lyricSubGroup.setOrientation(LinearLayout.VERTICAL);
        lyricSubGroup.setBackgroundColor(Color.argb(85, 0, 0, 0));
        lyricSubGroup.setPadding(dp(12), dp(8), dp(12), dp(10));
        lyricSubGroup.setVisibility(View.GONE);

        addSettingLabel(lyricSubGroup, "01 // 歌詞字號");
        LinearLayout fontRow = new LinearLayout(this);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button[] fontBtns = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            fontBtns[i] = makeHexPillButton(fontLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                PlaybackPrefs.setLyricSizeLevel(MainActivity.this, idx);
                refreshOptionGroup(fontBtns, idx);
                refreshLyricTextSizes();
                ZhConverter.setText(lyricHeadSummary, "6項" + (lyricsExpanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            });
            fontBtns[i].setTextSize(stText(11));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            if (i > 0) lp.setMargins(dp(6), 0, 0, 0);
            fontRow.addView(fontBtns[i], lp);
        }
        refreshOptionGroup(fontBtns, PlaybackPrefs.getLyricSizeLevel(this));
        lyricSubGroup.addView(fontRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingToggleRow(lyricSubGroup, "02 // 線上歌詞同步",
                PlaybackPrefs.isAutoOnlineLyrics(this),
                enabled -> PlaybackPrefs.setAutoOnlineLyrics(MainActivity.this, enabled));

        addSettingToggleRow(lyricSubGroup, "03 // 來源狀態列",
                PlaybackPrefs.isShowLyricStatus(this),
                enabled -> {
                    PlaybackPrefs.setShowLyricStatus(MainActivity.this, enabled);
                    applyCombatAndEmergencyState();
                });

        LinearLayout offsetRow = new LinearLayout(this);
        offsetRow.setOrientation(LinearLayout.HORIZONTAL);
        offsetRow.setGravity(Gravity.CENTER_VERTICAL);
        offsetRow.setPadding(0, dp(8), 0, dp(4));
        TextView offsetLbl = new TextView(this);
        offsetLbl.setTextColor(Color.WHITE);
        offsetLbl.setTextSize(stText(12f));
        ZhConverter.setText(offsetLbl, formatOffsetLabel());
        offsetRow.addView(offsetLbl, new LinearLayout.LayoutParams(0, -2, 1f));
        final Button[] offsetBtns = new Button[3];
        final Runnable refreshOffsetHighlight = () -> {
            setDrawerChamferHighlight(offsetBtns[0], currentLyricOffsetMs < 0);
            setDrawerChamferHighlight(offsetBtns[1], currentLyricOffsetMs == 0);
            setDrawerChamferHighlight(offsetBtns[2], currentLyricOffsetMs > 0);
        };
        settingsOffsetRefresher = () -> {
            ZhConverter.setText(offsetLbl, formatOffsetLabel());
            refreshOffsetHighlight.run();
        };
        Button btnMinus = makeDrawerChamferButton("-0.5s", currentLyricOffsetMs < 0, v -> {
            adjustLyricOffset(-500);
            ZhConverter.setText(offsetLbl, formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        Button btnReset = makeDrawerChamferButton("0.0s", currentLyricOffsetMs == 0, v -> {
            adjustLyricOffset(-currentLyricOffsetMs);
            ZhConverter.setText(offsetLbl, formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        Button btnPlus = makeDrawerChamferButton("+0.5s", currentLyricOffsetMs > 0, v -> {
            adjustLyricOffset(500);
            ZhConverter.setText(offsetLbl, formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        offsetBtns[0] = btnMinus;
        offsetBtns[1] = btnReset;
        offsetBtns[2] = btnPlus;
        btnMinus.setTextSize(stText(10f)); btnMinus.setPadding(0, 0, 0, 0);
        btnReset.setTextSize(stText(10f)); btnReset.setPadding(0, 0, 0, 0);
        btnPlus.setTextSize(stText(10f)); btnPlus.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams obLp1 = new LinearLayout.LayoutParams(dp(52), dp(28));
        obLp1.setMargins(dp(5), 0, 0, 0);
        LinearLayout.LayoutParams obLp2 = new LinearLayout.LayoutParams(dp(48), dp(28));
        obLp2.setMargins(dp(5), 0, 0, 0);
        LinearLayout.LayoutParams obLp3 = new LinearLayout.LayoutParams(dp(52), dp(28));
        obLp3.setMargins(dp(5), 0, 0, 0);
        offsetRow.addView(btnMinus, obLp1);
        offsetRow.addView(btnReset, obLp2);
        offsetRow.addView(btnPlus, obLp3);
        lyricSubGroup.addView(offsetRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout offsetCoarseRow = new LinearLayout(this);
        offsetCoarseRow.setOrientation(LinearLayout.HORIZONTAL);
        offsetCoarseRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        offsetCoarseRow.setPadding(0, dp(2), 0, dp(4));
        int[] coarseDeltas = {-15000, -5000, 5000, 15000};
        String[] coarseLabels = {"-15s", "-5s", "+5s", "+15s"};
        for (int ci = 0; ci < coarseDeltas.length; ci++) {
            final int delta = coarseDeltas[ci];
            Button cb = makeDrawerChamferButton(coarseLabels[ci], false, v -> {
                adjustLyricOffset(delta);
                ZhConverter.setText(offsetLbl, formatOffsetLabel());
                refreshOffsetHighlight.run();
            });
            cb.setTextSize(stText(10f));
            cb.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(50), dp(26));
            cLp.setMargins(dp(5), 0, 0, 0);
            offsetCoarseRow.addView(cb, cLp);
        }
        lyricSubGroup.addView(offsetCoarseRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout batchRow = new LinearLayout(this);
        batchRow.setOrientation(LinearLayout.HORIZONTAL);
        batchRow.setGravity(Gravity.CENTER_VERTICAL);
        batchRow.setPadding(0, dp(10), 0, dp(2));

        TextView batchLbl = new TextView(this);
        ZhConverter.setText(batchLbl, "05 // 佇列歌詞補全");
        batchLbl.setTextColor(Color.WHITE);
        batchLbl.setTextSize(stText(12f));
        batchRow.addView(batchLbl, new LinearLayout.LayoutParams(0, -2, 1f));

        btnBatchLyrics = makeDrawerChamferButton("全域補全", true, v -> {
            if (batchLyricRunning) {
                batchLyricCancel.set(true);
                if (batchLyricStatusView != null) ZhConverter.setText(batchLyricStatusView, "正在中止檢索…");
                return;
            }
            if (svcQueue.isEmpty()) {
                Toast.makeText(MainActivity.this, ZhConverter.tr("出擊序列為空 · 無需補全歌詞"), Toast.LENGTH_SHORT).show();
                return;
            }
            final ArrayList<String> snapshot = new ArrayList<>(svcQueue);
            showEvaEmergencyConfirmDialog(
                    "BATCH_LRC",
                    "批量同調下載確認",
                    "確認對「出擊序列」全部 " + snapshot.size() + " 首曲目執行缺詞檢索與落盤？\n（自動跳過已有本地 LRC 與已封鎖曲目 · 建議於 Wi-Fi 下執行）",
                    "立即執行",
                    () -> startBatchLyricDownload(snapshot));
        });
        btnBatchLyrics.setTextSize(stText(11.5f));
        btnBatchLyrics.setSingleLine(true);
        batchRow.addView(btnBatchLyrics, new LinearLayout.LayoutParams(dp(96), dp(34)));
        lyricSubGroup.addView(batchRow, new LinearLayout.LayoutParams(-1, -2));

        batchLyricStatusView = new TextView(this);
        ZhConverter.setText(batchLyricStatusView, "待命 · 自動跳過已有本地 LRC 與封鎖曲目");
        batchLyricStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        batchLyricStatusView.setTypeface(Typeface.MONOSPACE);
        batchLyricStatusView.setTextSize(stText(10f));
        batchLyricStatusView.setPadding(0, dp(3), 0, dp(2));
        lyricSubGroup.addView(batchLyricStatusView, new LinearLayout.LayoutParams(-1, -2));

        body.addView(lyricSubGroup, new LinearLayout.LayoutParams(-1, -2));

        final Runnable applyLyricCollapseUi = () -> {
            lyricSubGroup.setVisibility(lyricsExpanded[0] ? View.VISIBLE : View.GONE);
            ZhConverter.setText(lyricHeadTitle, (lyricsExpanded[0] ? "▾ " : "▸ ") + "SECTOR 03 // 歌詞同調與檢索模組");
            ZhConverter.setText(lyricHeadSummary, "6項" + (lyricsExpanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            lyricHeadSummary.setTextColor(lyricsExpanded[0] ? Color.rgb(142, 238, 152) : Color.rgb(154, 148, 184));
        };
        lyricCollapseHeader.setOnClickListener(v -> {
            lyricsExpanded[0] = !lyricsExpanded[0];
            applyLyricCollapseUi.run();
        });
        settingsCollapseResetters.add(() -> {
            lyricsExpanded[0] = false;
            applyLyricCollapseUi.run();
        });

        settingsThemeRefreshers.add(() -> {
            lyricHeadTitle.setTextColor(getUnitAccentSoftTextColor());
            lyricCollapseHeader.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));
        });

        // SECTOR 04 // 活動限界 · 定時休眠 (default collapsed, runs inside :playback service)
        sleepPanelExpanded = false;
        lastSleepStyleBucket = -1;
        sleepHeadView = new LinearLayout(this);
        sleepHeadView.setOrientation(LinearLayout.HORIZONTAL);
        sleepHeadView.setGravity(Gravity.CENTER_VERTICAL);
        sleepHeadView.setPadding(dp(12), dp(9), dp(12), dp(9));
        sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));

        sleepHeadTitle = new TextView(this);
        ZhConverter.setText(sleepHeadTitle, "▸ SECTOR 04 // 活動限界 · 定時休眠");
        sleepHeadTitle.setTextColor(Color.rgb(214, 158, 72));
        sleepHeadTitle.setTextSize(stText(11.5f));
        sleepHeadTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sleepHeadView.addView(sleepHeadTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        sleepHeadSummary = new TextView(this);
        ZhConverter.setText(sleepHeadSummary, "待機中 · 展開 ▾");
        sleepHeadSummary.setTextColor(Color.rgb(154, 148, 184));
        sleepHeadSummary.setTextSize(stText(10f));
        sleepHeadSummary.setTypeface(Typeface.MONOSPACE);
        sleepHeadView.addView(sleepHeadSummary, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams sleepHeadLp = new LinearLayout.LayoutParams(-1, -2);
        sleepHeadLp.topMargin = dp(8);
        body.addView(sleepHeadView, sleepHeadLp);

        final LinearLayout sleepSubGroup = new LinearLayout(this);
        sleepSubGroup.setOrientation(LinearLayout.VERTICAL);
        sleepSubGroup.setBackgroundColor(Color.argb(85, 0, 0, 0));
        sleepSubGroup.setPadding(dp(12), dp(8), dp(12), dp(10));
        sleepSubGroup.setVisibility(View.GONE);

        sleepStatusView = new TextView(this);
        ZhConverter.setText(sleepStatusView, "狀態 // 協議待機中");
        sleepStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        sleepStatusView.setTypeface(Typeface.MONOSPACE);
        sleepStatusView.setTextSize(stText(10.5f));
        sleepStatusView.setPadding(0, dp(2), 0, dp(6));
        sleepSubGroup.addView(sleepStatusView, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout sleepRow = new LinearLayout(this);
        sleepRow.setOrientation(LinearLayout.HORIZONTAL);
        final int[] sModes = {
                PlayerService.SLEEP_OFF,
                PlayerService.SLEEP_15M,
                PlayerService.SLEEP_30M,
                PlayerService.SLEEP_60M,
                PlayerService.SLEEP_END_OF_TRACK
        };
        final String[] sLabels = {"解除", "15分", "30分", "60分", "末曲終止"};
        sleepModeBtns = new Button[sModes.length];
        for (int i = 0; i < sModes.length; i++) {
            final int mVal = sModes[i];
            Button b = new Button(this);
            b.setText(sLabels[i]);
            b.setTextSize(stText(9.5f));
            b.setSingleLine(true);
            b.setPadding(0, 0, 0, 0);
            b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
            b.setOnClickListener(v -> {
                Intent st = new Intent(MainActivity.this, PlayerService.class);
                st.setAction(PlayerService.ACTION_SET_SLEEP_TIMER);
                st.putExtra("mode", mVal);
                sendPlayerCmd(st);
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(32), i == 4 ? 1.25f : 0.9f);
            if (i > 0) slp.leftMargin = dp(4);
            sleepRow.addView(b, slp);
            sleepModeBtns[i] = b;
        }
        sleepSubGroup.addView(sleepRow, new LinearLayout.LayoutParams(-1, -2));

        final Runnable applySleepCollapseUi = () -> {
            sleepSubGroup.setVisibility(sleepPanelExpanded ? View.VISIBLE : View.GONE);
            updateSleepTimerUI();
        };
        sleepHeadView.setOnClickListener(v -> {
            sleepPanelExpanded = !sleepPanelExpanded;
            applySleepCollapseUi.run();
        });
        settingsCollapseResetters.add(() -> {
            sleepPanelExpanded = false;
            applySleepCollapseUi.run();
        });
        body.addView(sleepSubGroup, new LinearLayout.LayoutParams(-1, -2));
        updateSleepTimerUI();

        // SECTOR 05 // 机密档案记录 — 死海文书 (default collapsed)
        final boolean[] logExpanded = {false};
        final LinearLayout logHead = new LinearLayout(this);
        logHead.setOrientation(LinearLayout.HORIZONTAL);
        logHead.setGravity(Gravity.CENTER_VERTICAL);
        logHead.setPadding(dp(12), dp(9), dp(12), dp(9));
        logHead.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));

        final TextView logHeadTitle = new TextView(this);
        ZhConverter.setText(logHeadTitle, BuildConfig.HAS_ARCHIVE ? "▸ SECTOR 05 // 死海文書" : "▸ SECTOR 05 // 運行記錄");
        logHeadTitle.setTextColor(EvaThemeViews.COLOR_AMBER);
        logHeadTitle.setTextSize(stText(11.5f));
        logHeadTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        logHead.addView(logHeadTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView logHeadSummary = new TextView(this);
        ZhConverter.setText(logHeadSummary, BuildConfig.HAS_ARCHIVE ? "卷宗 · 展開 ▾" : "日誌 · 展開 ▾");
        logHeadSummary.setTextColor(Color.rgb(154, 148, 184));
        logHeadSummary.setTextSize(stText(10f));
        logHeadSummary.setTypeface(Typeface.MONOSPACE);
        logHead.addView(logHeadSummary, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams logHeadLp = new LinearLayout.LayoutParams(-1, -2);
        logHeadLp.topMargin = dp(8);
        body.addView(logHead, logHeadLp);

        final LinearLayout logSubGroup = new LinearLayout(this);
        logSubGroup.setOrientation(LinearLayout.VERTICAL);
        logSubGroup.setBackgroundColor(Color.argb(85, 0, 0, 0));
        logSubGroup.setPadding(dp(12), dp(8), dp(12), dp(10));
        logSubGroup.setVisibility(View.GONE);

        addSettingToggleRow(logSubGroup, "01 // 生命週期日誌",
                PlaybackPrefs.isLifecycleLogEnabled(this),
                enabled -> PlaybackPrefs.setLifecycleLogEnabled(MainActivity.this, enabled));

        LinearLayout logBtnRow = new LinearLayout(this);
        logBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        logBtnRow.setPadding(0, dp(6), 0, dp(4));

        int logBtnH = dp(isLowResCarHeadUnit() ? 40 : 36);
        btnViewLog = new Button(this);
        btnViewLog.setText(ZhConverter.tr(BuildConfig.HAS_ARCHIVE ? "閱覽卷宗" : "檢視日誌"));
        btnViewLog.setTextColor(getUnitAccentColor());
        btnViewLog.setGravity(Gravity.CENTER);
        btnViewLog.setSingleLine(true);
        btnViewLog.setAllCaps(false);
        btnViewLog.setIncludeFontPadding(false);
        btnViewLog.setPadding(dp(8), 0, dp(8), 0);
        btnViewLog.setMinWidth(0); btnViewLog.setMinimumWidth(0); btnViewLog.setMinHeight(0); btnViewLog.setMinimumHeight(0);
        if (Build.VERSION.SDK_INT >= 21) btnViewLog.setStateListAnimator(null);
        int logAcc = getUnitAccentColor();
        btnViewLog.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                getUnitBtnFillColor(175),
                Color.argb(215, Color.red(logAcc), Color.green(logAcc), Color.blue(logAcc)),
                dp(6), dp(1.4f)));
        btnViewLog.setOnClickListener(v -> showDeadSeaScrollsDialog());
        btnViewLog.setTextSize(stText(11));
        LinearLayout.LayoutParams vlLp = new LinearLayout.LayoutParams(0, logBtnH, 1f);
        vlLp.setMargins(0, 0, dp(8), 0);
        logBtnRow.addView(btnViewLog, vlLp);

        Button btnClearLog = new Button(this);
        btnClearLog.setText("銷毀記錄");
        btnClearLog.setTextColor(Color.rgb(248, 128, 128));
        btnClearLog.setGravity(Gravity.CENTER);
        btnClearLog.setSingleLine(true);
        btnClearLog.setAllCaps(false);
        btnClearLog.setIncludeFontPadding(false);
        btnClearLog.setPadding(dp(8), 0, dp(8), 0);
        btnClearLog.setMinWidth(0); btnClearLog.setMinimumWidth(0); btnClearLog.setMinHeight(0); btnClearLog.setMinimumHeight(0);
        if (Build.VERSION.SDK_INT >= 21) btnClearLog.setStateListAnimator(null);
        btnClearLog.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(165, 54, 18, 22), Color.argb(215, 236, 48, 56), dp(6), dp(1.4f)));
        btnClearLog.setOnClickListener(v -> {
            File logFile = getLifecycleLogFile();
            if (logFile == null || !logFile.exists() || logFile.length() == 0) {
                Toast.makeText(MainActivity.this, ZhConverter.tr("死海文書空置 · 無需執行銷毀"), Toast.LENGTH_SHORT).show();
                return;
            }
            showEvaEmergencyConfirmDialog(
                    "PURGE_SCROLLS",
                    "死海文書銷毀確認",
                    "確認銷毀「死海文書」全部運行記錄？\n（僅清空運行日誌 · 內建版本履歷不受影響）",
                    "立即執行",
                    this::clearDeadSeaScrollsLog);
        });
        btnClearLog.setTextSize(stText(11));
        logBtnRow.addView(btnClearLog, new LinearLayout.LayoutParams(0, logBtnH, 1f));
        logSubGroup.addView(logBtnRow, new LinearLayout.LayoutParams(-1, -2));

        TextView logHint = new TextView(this);
        logHint.setText("檔案上限 32KB · 超出自動覆寫");
        logHint.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        logHint.setTextSize(stText(10));
        logHint.setTypeface(Typeface.MONOSPACE);
        logHint.setPadding(0, dp(4), 0, 0);
        logSubGroup.addView(logHint, new LinearLayout.LayoutParams(-1, -2));

        final Runnable applyLogCollapseUi = () -> {
            logSubGroup.setVisibility(logExpanded[0] ? View.VISIBLE : View.GONE);
            ZhConverter.setText(logHeadTitle, (logExpanded[0] ? "▾ " : "▸ ") + (BuildConfig.HAS_ARCHIVE ? "SECTOR 05 // 死海文書" : "SECTOR 05 // 運行記錄"));
            ZhConverter.setText(logHeadSummary, (BuildConfig.HAS_ARCHIVE ? "卷宗" : "日誌") + (logExpanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            logHeadSummary.setTextColor(logExpanded[0] ? Color.rgb(142, 238, 152) : Color.rgb(154, 148, 184));
            if (logExpanded[0]) {
                logBtnRow.requestLayout();
                btnViewLog.invalidate();
                btnClearLog.invalidate();
            }
        };
        settingsThemeRefreshers.add(() -> {
            if (svcSleepMode == PlayerService.SLEEP_OFF && sleepHeadView != null) {
                sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));
            }
            logHead.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));
        });
        logHead.setOnClickListener(v -> {
            logExpanded[0] = !logExpanded[0];
            applyLogCollapseUi.run();
        });
        settingsCollapseResetters.add(() -> {
            logExpanded[0] = false;
            applyLogCollapseUi.run();
        });
        body.addView(logSubGroup, new LinearLayout.LayoutParams(-1, -2));

        // Bottom Centered Version Footer (reads versionName dynamically from build.gradle)
        LinearLayout verFooter = new LinearLayout(this);
        verFooter.setOrientation(LinearLayout.VERTICAL);
        verFooter.setGravity(Gravity.CENTER_HORIZONTAL);
        verFooter.setPadding(dp(12), dp(10), dp(12), dp(14));

        View footerLine = new View(this);
        footerLine.setBackgroundColor(Color.argb(90, 122, 79, 214));
        LinearLayout.LayoutParams flLp = new LinearLayout.LayoutParams(dp(180), Math.max(1, dp(1)));
        flLp.setMargins(0, 0, 0, dp(12));
        verFooter.addView(footerLine, flLp);

        String verName = BuildConfig.VERSION_NAME;
        try {
            String pkgVer = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (pkgVer != null && !pkgVer.trim().isEmpty()) verName = pkgVer.trim();
        } catch (Exception ignored) {}
        updateBaseVerName = verName;

        LinearLayout verRow = new LinearLayout(this);
        verRow.setOrientation(LinearLayout.HORIZONTAL);
        verRow.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        verRow.setBaselineAligned(false);
        verRow.setPadding(dp(8), dp(4), dp(8), dp(4));
        verRow.setOnClickListener(v -> {
            if (cachedUpdateInfo != null) {
                updateTrioArmed = true;
                refreshSettingsUpdateFooter();
                if (settingsScroll != null) {
                    settingsScroll.post(() -> settingsScroll.fullScroll(View.FOCUS_DOWN));
                }
            }
        });

        TextView verTitle = new TextView(this);
        verTitle.setTag(ZhConverter.TAG_NO_CONVERT);
        verTitle.setText("LCL Sound " + verName);
        verTitle.setTextColor(Color.rgb(240, 236, 255));
        float verTitleSp = stText(14);
        verTitle.setTextSize(verTitleSp);
        verTitle.setIncludeFontPadding(false);
        verTitle.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        verTitle.setGravity(Gravity.CENTER_VERTICAL);
        updateVerTitleView = verTitle;
        verRow.addView(verTitle, new LinearLayout.LayoutParams(-2, -2));

        TextView newBadge = new TextView(this);
        newBadge.setTag(ZhConverter.TAG_NO_CONVERT);
        newBadge.setText("NEW");
        newBadge.setTextColor(Color.rgb(255, 191, 0)); // #FFBF00 vivid amber-gold
        newBadge.setTextSize(verTitleSp * 0.50f);      // strictly half height of version text
        newBadge.setIncludeFontPadding(false);
        newBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        newBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams nbLp = new LinearLayout.LayoutParams(-2, -2);
        nbLp.gravity = Gravity.TOP;
        nbLp.setMargins(dp(3), 0, 0, 0);
        newBadge.setTranslationY(-dp(1));
        updateNewBadgeView = newBadge;
        verRow.addView(newBadge, nbLp);

        verFooter.addView(verRow, new LinearLayout.LayoutParams(-1, -2));

        TextView verSub = new TextView(this);
        verSub.setText("「YOU CAN (NOT) REDO」");
        verSub.setTextColor(EvaThemeViews.COLOR_AMBER);
        verSub.setTextSize(stText(11));
        verSub.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        verSub.setGravity(Gravity.CENTER);
        verSub.setPadding(0, dp(4), 0, dp(4));
        if (Build.VERSION.SDK_INT >= 21) {
            verSub.setLetterSpacing(0.06f);
        }
        verFooter.addView(verSub, new LinearLayout.LayoutParams(-1, -2));

        TextView verMeta = new TextView(this);
        verMeta.setText("MAGI AUDIO SYSTEM");
        verMeta.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        verMeta.setTextSize(stText(9));
        verMeta.setTypeface(Typeface.MONOSPACE);
        verMeta.setGravity(Gravity.CENTER);
        verFooter.addView(verMeta, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout iconBadgeCol = new LinearLayout(this);
        iconBadgeCol.setOrientation(LinearLayout.VERTICAL);
        iconBadgeCol.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams ibColLp = new LinearLayout.LayoutParams(-2, -2);
        ibColLp.gravity = Gravity.CENTER_HORIZONTAL;
        ibColLp.topMargin = dp(10);

        ImageView iconBadgeImg = new ImageView(this);
        iconBadgeImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try {
            iconBadgeImg.setImageResource(R.drawable.default_cover_07);
        } catch (Throwable ignored) {
            iconBadgeImg.setVisibility(View.GONE);
        }
        final float ibRadius = dp(10);
        if (Build.VERSION.SDK_INT >= 21) {
            iconBadgeImg.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), ibRadius);
                }
            });
            iconBadgeImg.setClipToOutline(true);
        }
        iconBadgeCol.setClickable(true);
        iconBadgeImg.setClickable(true);
        View.OnClickListener trioUpdateClick = v -> handleTrioUpdateClick();
        iconBadgeImg.setOnClickListener(trioUpdateClick);
        iconBadgeCol.setOnClickListener(trioUpdateClick);
        updateBadgeImgView = iconBadgeImg;
        iconBadgeCol.addView(iconBadgeImg, new LinearLayout.LayoutParams(dp(60), dp(60)));

        TextView iconBadgeLbl = new TextView(this);
        iconBadgeLbl.setTag(ZhConverter.TAG_NO_CONVERT);
        iconBadgeLbl.setText("ICON ARCHIVE");
        iconBadgeLbl.setTextColor(EvaThemeViews.COLOR_AMBER);
        iconBadgeLbl.setTextSize(stText(7.5f));
        iconBadgeLbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        iconBadgeLbl.setGravity(Gravity.CENTER);
        iconBadgeLbl.setPadding(0, dp(4), 0, 0);
        updateBadgeLabelView = iconBadgeLbl;
        iconBadgeCol.addView(iconBadgeLbl, new LinearLayout.LayoutParams(-2, -2));

        verFooter.addView(iconBadgeCol, ibColLp);
        refreshSettingsUpdateFooter();

        LinearLayout.LayoutParams vfLp = new LinearLayout.LayoutParams(-1, -2);
        vfLp.topMargin = dp(10);
        body.addView(verFooter, vfLp);
        scroll.addView(body);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        overlay.addView(panel, new FrameLayout.LayoutParams(dp(460), -1, Gravity.RIGHT));
        return overlay;
    }

    private void addSettingSectionHeader(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(getUnitAccentStrokeColor());
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(stText(10f));
        tv.setPadding(0, dp(12), 0, dp(2));
        parent.addView(tv, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addSettingLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(stText(12));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, dp(10), 0, dp(6));
        parent.addView(tv, new LinearLayout.LayoutParams(-1, -2));
    }

    private interface BoolCallback {
        void onChanged(boolean value);
    }

    private LinearLayout addCollapsibleSector(LinearLayout parent, final String titleText,
                                              final String summaryText, boolean startExpanded, int titleColor) {
        final boolean[] expanded = {startExpanded};
        final LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(12), dp(9), dp(12), dp(9));
        int initAcc = getUnitAccentColor();
        int initStroke = startExpanded
                ? Color.argb(165, Color.red(initAcc), Color.green(initAcc), Color.blue(initAcc))
                : getUnitNeutralStrokeColor();
        UiThemeSpec initSpec = UiThemeSpec.of(currentUiTheme);
        head.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(118, 10, 12, 22), initStroke, dp(initSpec.panelChamferDp * 0.75f), dp(initSpec.panelStrokeDp)));

        final TextView tvTitle = new TextView(this);
        ZhConverter.setText(tvTitle, (startExpanded ? "▾ " : "▸ ") + titleText);
        tvTitle.setTextColor(getUnitAccentSoftTextColor());
        tvTitle.setTextSize(stText(11.5f));
        tvTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        head.addView(tvTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView tvSum = new TextView(this);
        ZhConverter.setText(tvSum, summaryText + (startExpanded ? " · 收起 ▴" : " · 展開 ▾"));
        tvSum.setTextColor(startExpanded ? getUnitAccentSoftTextColor() : Color.rgb(174, 178, 196));
        tvSum.setTextSize(stText(10f));
        tvSum.setTypeface(Typeface.MONOSPACE);
        head.addView(tvSum, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2);
        hLp.topMargin = dp(8);
        parent.addView(head, hLp);

        final LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(108, 6, 8, 16),
                Color.argb(96, Color.red(initAcc), Color.green(initAcc), Color.blue(initAcc)),
                dp(initSpec.panelChamferDp * 0.75f), dp(0.9f)));
        content.setPadding(dp(12), dp(10), dp(12), dp(12));
        content.setVisibility(startExpanded ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(-1, -2);
        cLp.topMargin = dp(3);
        parent.addView(content, cLp);

        final Runnable applySectorUi = () -> {
            int sAcc = getUnitAccentColor();
            content.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
            ZhConverter.setText(tvTitle, (expanded[0] ? "▾ " : "▸ ") + titleText);
            tvTitle.setTextColor(getUnitAccentSoftTextColor());
            ZhConverter.setText(tvSum, summaryText + (expanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            tvSum.setTextColor(expanded[0] ? getUnitAccentSoftTextColor() : Color.rgb(174, 178, 196));
            UiThemeSpec sSpec = UiThemeSpec.of(currentUiTheme);
            head.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(expanded[0] ? 132 : 104, 10, 12, 22),
                    expanded[0] ? Color.argb(180, Color.red(sAcc), Color.green(sAcc), Color.blue(sAcc)) : getUnitNeutralStrokeColor(),
                    dp(sSpec.panelChamferDp * 0.75f), dp(sSpec.panelStrokeDp)));
            content.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(108, 6, 8, 16),
                    Color.argb(96, Color.red(sAcc), Color.green(sAcc), Color.blue(sAcc)),
                    dp(sSpec.panelChamferDp * 0.75f), dp(0.9f)));
        };
        head.setOnClickListener(v -> {
            expanded[0] = !expanded[0];
            applySectorUi.run();
        });
        settingsCollapseResetters.add(() -> {
            expanded[0] = false;
            applySectorUi.run();
        });
        settingsThemeRefreshers.add(applySectorUi);
        return content;
    }

    private void addSettingToggleRow(LinearLayout parent, String label, boolean initial, BoolCallback cb) {
        addSettingToggleRowWithSync(parent, label, initial, cb);
    }

    private BoolCallback addSettingToggleRowWithSync(LinearLayout parent, String label, boolean initial, BoolCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(4));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(stText(12));
        row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));

        final boolean[] state = {initial};
        final View sw = new View(this);
        sw.setClickable(true);
        sw.setContentDescription(label);
        final Runnable renderSw = () -> sw.setBackground(
                new EvaThemeViews.MagiToggleSwitchDrawable(state[0], dp(1.1f)));
        renderSw.run();
        sw.setOnClickListener(v -> {
            state[0] = !state[0];
            renderSw.run();
            cb.onChanged(state[0]);
        });
        row.setOnClickListener(v -> sw.performClick());
        row.addView(sw, new LinearLayout.LayoutParams(dp(52), dp(28)));
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return newVal -> {
            state[0] = newVal;
            renderSw.run();
        };
    }

    private Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener) {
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

    private void setDrawerChamferHighlight(Button b, boolean highlight) {
        if (b == null) return;
        int hiAcc = getUnitAccentColor();
        b.setTextColor(highlight ? getUnitAccentSoftTextColor() : Color.rgb(214, 210, 234));
        b.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                highlight ? getUnitBtnFillColor(135) : Color.argb(98, 16, 15, 28),
                highlight ? Color.argb(180, Color.red(hiAcc), Color.green(hiAcc), Color.blue(hiAcc)) : getUnitNeutralStrokeColor(),
                dp(6), dp(highlight ? 1.25f : 1.0f)));
    }

    private void refreshOptionGroup(Button[] btns, int selectedIdx) {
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

    private void updatePlaylistButtonCount(int size) {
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

    private void showTrackEditDialog(final String path, String curTitle, String curArtist, String curAlbum) {
        if (path == null || path.isEmpty()) return;
        final TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(this);
        final CoverRollStore rollStore = CoverRollStore.getInstance(this);
        TrackMetaOverrideStore.Record existingOv = ovStore != null ? ovStore.get(path) : null;
        CoverRollStore.RollRecord existingRoll = rollStore != null ? rollStore.get(path) : null;

        String initTitle = (existingOv != null && !existingOv.title.isEmpty()) ? existingOv.title : (curTitle == null ? "" : curTitle);
        String initArtist = (existingOv != null && !existingOv.artist.isEmpty()) ? existingOv.artist : (curArtist == null ? "" : curArtist);
        String initAlbum = (existingOv != null && !existingOv.album.isEmpty()) ? existingOv.album : (curAlbum == null ? "" : curAlbum);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(12), dp(18), dp(8));

        final EditText etTitle = new EditText(this);
        etTitle.setHint(ZhConverter.tr("歌名（留空則使用原檔案資訊）"));
        etTitle.setText(initTitle);
        etTitle.setSingleLine(true);
        box.addView(etTitle);

        final EditText etArtist = new EditText(this);
        etArtist.setHint(ZhConverter.tr("歌手（留空則使用原檔案資訊）"));
        etArtist.setText(initArtist);
        etArtist.setSingleLine(true);
        box.addView(etArtist);

        final EditText etAlbum = new EditText(this);
        etAlbum.setHint(ZhConverter.tr("專輯（留空則使用原檔案資訊）"));
        etAlbum.setText(initAlbum);
        etAlbum.setSingleLine(true);
        box.addView(etAlbum);

        LinearLayout assistRow = new LinearLayout(this);
        assistRow.setOrientation(LinearLayout.HORIZONTAL);
        assistRow.setPadding(0, dp(8), 0, dp(4));

        Button btnClean = new Button(this);
        btnClean.setText(ZhConverter.tr("清洗雜詞"));
        btnClean.setAllCaps(false);
        btnClean.setOnClickListener(v -> {
            String cleaned = TrackMetaOverrideStore.cleanVideoTitle(etTitle.getText().toString());
            if (etArtist.getText().toString().trim().isEmpty()) {
                String[] pair = TrackMetaOverrideStore.splitArtistTitle(cleaned);
                if (pair != null) {
                    etArtist.setText(pair[0]);
                    etTitle.setText(pair[1]);
                    return;
                }
            }
            etTitle.setText(cleaned);
        });
        assistRow.addView(btnClean, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnSwap = new Button(this);
        btnSwap.setText(ZhConverter.tr("互換歌名/歌手"));
        btnSwap.setAllCaps(false);
        btnSwap.setOnClickListener(v -> {
            String t = etTitle.getText().toString();
            String a = etArtist.getText().toString();
            etTitle.setText(a);
            etArtist.setText(t);
        });
        assistRow.addView(btnSwap, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(assistRow);

        final TextView coverStatus = new TextView(this);
        boolean hasManualCover = existingRoll != null && existingRoll.manualLocked && !existingRoll.manualCoverUri.isEmpty();
        coverStatus.setText(ZhConverter.tr(hasManualCover ? "封面狀態：已鎖定自訂封面" : "封面狀態：目前使用自動封面"));
        coverStatus.setTextSize(12f);
        coverStatus.setPadding(0, dp(8), 0, dp(4));
        box.addView(coverStatus);
        pendingManualCoverStatus = coverStatus;

        LinearLayout coverRow = new LinearLayout(this);
        coverRow.setOrientation(LinearLayout.HORIZONTAL);

        Button btnPickCover = new Button(this);
        btnPickCover.setText(ZhConverter.tr("選擇封面"));
        btnPickCover.setAllCaps(false);
        btnPickCover.setOnClickListener(v -> {
            pendingManualCoverPath = path;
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
        });
        coverRow.addView(btnPickCover, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnClearCover = new Button(this);
        btnClearCover.setText(ZhConverter.tr("清除封面"));
        btnClearCover.setAllCaps(false);
        btnClearCover.setOnClickListener(v -> {
            if (rollStore != null) rollStore.clearManualCover(path);
            cleanupPrivateManualCover(path);
            coverStatus.setText(ZhConverter.tr("封面狀態：目前使用自動封面"));
            reloadTrackDisplayAfterEdit(path);
            Toast.makeText(MainActivity.this, ZhConverter.tr("已恢復自動封面"), Toast.LENGTH_SHORT).show();
        });
        coverRow.addView(btnClearCover, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(coverRow);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(ZhConverter.tr("編輯歌曲資訊與封面"))
                .setView(sv)
                .setPositiveButton(ZhConverter.tr("儲存並重搜歌詞"), (d, w) -> {
                    String newT = etTitle.getText().toString().trim();
                    String newA = etArtist.getText().toString().trim();
                    String newAl = etAlbum.getText().toString().trim();
                    boolean saved = ovStore != null && ovStore.save(path, newT, newA, newAl);
                    if (!saved) {
                        Toast.makeText(MainActivity.this, ZhConverter.tr("儲存本地資訊覆寫失敗"), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    reloadTrackDisplayAfterEdit(path);
                    if (path.equals(loadedTrackPath)) {
                        String q = !newT.isEmpty() ? OnlineLyricsHelper.cleanTitle(newT) : null;
                        if (q != null && !newA.isEmpty() && !newA.contains("未登錄")) {
                            q = newA + " " + q;
                        }
                        final String finalQ = q;
                        trackTitleView.postDelayed(() -> triggerOnlineSearch(finalQ), 280L);
                    }
                    Toast.makeText(MainActivity.this, ZhConverter.tr("已儲存本地資訊覆寫"), Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton(ZhConverter.tr("僅儲存"), (d, w) -> {
                    boolean saved = ovStore != null && ovStore.save(
                            path, etTitle.getText().toString(), etArtist.getText().toString(), etAlbum.getText().toString());
                    if (!saved) {
                        Toast.makeText(MainActivity.this, ZhConverter.tr("儲存本地資訊覆寫失敗"), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    reloadTrackDisplayAfterEdit(path);
                    Toast.makeText(MainActivity.this, ZhConverter.tr("已儲存本地資訊覆寫"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(ZhConverter.tr("恢復預設"), (d, w) -> {
                    showEvaEmergencyConfirmDialog(
                            "RESET_TRACK_META",
                            "歌曲資訊恢復預設確認",
                            "確認清除該曲的本地資訊覆寫與手動鎖定封面？\n（僅恢復原檔案標籤與自動封面 · 不會刪除音訊檔案）",
                            "立即執行",
                            () -> {
                                if (ovStore != null) ovStore.delete(path);
                                if (rollStore != null) rollStore.clearManualCover(path);
                                cleanupPrivateManualCover(path);
                                reloadTrackDisplayAfterEdit(path);
                                Toast.makeText(MainActivity.this, ZhConverter.tr("已恢復原檔案資訊與自動封面"), Toast.LENGTH_SHORT).show();
                            });
                })
                .create();
        dialog.setOnDismissListener(d -> {
            if (pendingManualCoverStatus == coverStatus) pendingManualCoverStatus = null;
        });
        dialog.show();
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

    private void pruneManualCoversCache(java.io.File dir, java.io.File keepFile, long maxTotalBytes) {
        try {
            java.io.File[] files = dir.listFiles();
            if (files == null || files.length == 0) return;
            long total = 0L;
            java.util.List<java.io.File> imgs = new java.util.ArrayList<>();
            for (java.io.File f : files) {
                if (f != null && f.isFile()) {
                    if (f.getName().endsWith(".tmp")) {
                        if (System.currentTimeMillis() - f.lastModified() > 10 * 60 * 1000L) f.delete();
                        continue;
                    }
                    total += f.length();
                    if (keepFile == null || !f.getAbsolutePath().equals(keepFile.getAbsolutePath())) {
                        imgs.add(f);
                    }
                }
            }
            if (total <= maxTotalBytes) return;
            java.util.Collections.sort(imgs, new java.util.Comparator<java.io.File>() {
                @Override
                public int compare(java.io.File a, java.io.File b) {
                    return Long.compare(a.lastModified(), b.lastModified());
                }
            });
            for (java.io.File old : imgs) {
                if (total <= maxTotalBytes) break;
                long len = old.length();
                if (old.delete()) total -= len;
            }
        } catch (Throwable ignored) {}
    }

    private void cleanupPrivateManualCover(String trackPath) {
        if (trackPath == null || trackPath.isEmpty()) return;
        try {
            java.io.File dir = new java.io.File(getFilesDir(), "manual_covers");
            String key = Integer.toHexString(trackPath.hashCode());
            java.io.File img = new java.io.File(dir, "cover_" + key + ".img");
            java.io.File tmp = new java.io.File(dir, "cover_" + key + ".tmp");
            if (img.exists()) img.delete();
            if (tmp.exists()) tmp.delete();
        } catch (Throwable ignored) {}
    }

    private String copyManualCoverToPrivateStorage(String trackPath, android.net.Uri srcUri) {
        if (srcUri == null || trackPath == null || trackPath.isEmpty()) return null;
        java.io.InputStream in = null;
        java.io.FileOutputStream out = null;
        java.io.File tmp = null;
        try {
            java.io.File dir = new java.io.File(getFilesDir(), "manual_covers");
            if (!dir.exists() && !dir.mkdirs()) return null;
            String key = Integer.toHexString(trackPath.hashCode());
            java.io.File dst = new java.io.File(dir, "cover_" + key + ".img");
            tmp = new java.io.File(dir, "cover_" + key + ".tmp");
            if (tmp.exists()) tmp.delete();
            in = getContentResolver().openInputStream(srcUri);
            if (in == null) return null;
            out = new java.io.FileOutputStream(tmp, false);
            byte[] buf = new byte[8192];
            int n;
            long total = 0L;
            final long maxBytes = 8L * 1024L * 1024L;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > maxBytes) {
                    out.close();
                    out = null;
                    tmp.delete();
                    return null;
                }
                out.write(buf, 0, n);
            }
            out.flush();
            out.close();
            out = null;
            if (total <= 0L) {
                tmp.delete();
                return null;
            }
            android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeFile(tmp.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                tmp.delete();
                return null;
            }
            if (dst.exists() && !dst.delete()) {
                tmp.delete();
                return null;
            }
            if (!tmp.renameTo(dst)) {
                tmp.delete();
                return null;
            }
            pruneManualCoversCache(dir, dst, 48L * 1024L * 1024L);
            return android.net.Uri.fromFile(dst).toString();
        } catch (Throwable ignored) {
            if (tmp != null && tmp.exists()) tmp.delete();
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
        }
    }

    private void refreshPlaylistData() {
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

    private void applyPlaylistFilter(String query) {
        filteredPlaylistRows.clear();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (PlaylistRow r : allPlaylistRows) {
            if (q.isEmpty() || r.searchBlob.contains(q)) {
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

    private java.util.HashSet<String> loadExcludedQueuePaths() {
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
    private static final int SCAN_TONE_OK = 2;
    private static final int SCAN_TONE_WARN = 3;
    private static final int SCAN_TONE_ERROR = 4;

    private boolean isScanContextDead(int myGen) {
        if (activityDestroyed) return true;
        if (Build.VERSION.SDK_INT >= 17 && isDestroyed()) return true;
        return isFinishing() || myGen != scanGeneration.get();
    }

    private String formatScanCount(int count) {
        return PlayerFormatters.formatScanCount(count);
    }

    private void animateScanCount(int target, boolean immediate) {
        if (scanCountView == null) return;
        final int safeTarget = Math.max(0, target);
        if (scanCountAnimator != null) {
            scanCountAnimator.cancel();
            scanCountAnimator = null;
        }
        if (immediate || safeTarget == displayedScanCount) {
            displayedScanCount = safeTarget;
            scanCountView.setText(formatScanCount(safeTarget));
            return;
        }
        final int startVal = displayedScanCount;
        scanCountAnimator = android.animation.ValueAnimator.ofInt(startVal, safeTarget);
        scanCountAnimator.setDuration(180L);
        scanCountAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        scanCountAnimator.addUpdateListener(anim -> {
            if (activityDestroyed || scanCountView == null) return;
            int v = (Integer) anim.getAnimatedValue();
            displayedScanCount = v;
            scanCountView.setText(formatScanCount(v));
        });
        scanCountAnimator.start();
    }

    private void setScanPulseRunning(boolean running) {
        if (scanPulseAnimator != null) {
            scanPulseAnimator.cancel();
            scanPulseAnimator = null;
        }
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

    private void updateScanHud(String title, String sectorLine, int count, int tone,
                               boolean animateCount, boolean pulsing) {
        int accentColor;
        int titleColor;
        int countColor;
        if (tone == SCAN_TONE_ACTIVE) {
            accentColor = Color.rgb(228, 52, 48);
            titleColor = Color.rgb(255, 118, 108);
            countColor = Color.rgb(255, 196, 128);
        } else if (tone == SCAN_TONE_OK) {
            accentColor = Color.rgb(64, 224, 136);
            titleColor = Color.rgb(122, 236, 172);
            countColor = Color.rgb(232, 255, 240);
        } else if (tone == SCAN_TONE_WARN) {
            accentColor = Color.rgb(244, 176, 62);
            titleColor = Color.rgb(255, 206, 120);
            countColor = Color.rgb(248, 214, 148);
        } else if (tone == SCAN_TONE_ERROR) {
            accentColor = Color.rgb(236, 64, 64);
            titleColor = Color.rgb(255, 112, 112);
            countColor = Color.rgb(255, 160, 160);
        } else {
            accentColor = Color.rgb(92, 82, 122);
            titleColor = Color.rgb(214, 206, 238);
            countColor = Color.rgb(176, 168, 204);
        }
        if (scanAccentBar != null) scanAccentBar.setBackgroundColor(accentColor);
        if (scanPulseDot != null && scanPulseDot.getBackground() instanceof android.graphics.drawable.GradientDrawable) {
            ((android.graphics.drawable.GradientDrawable) scanPulseDot.getBackground()).setColor(accentColor);
        }
        if (scanTitleView != null) {
            scanTitleView.setText(title);
            scanTitleView.setTextColor(titleColor);
        }
        if (scanCountView != null) {
            scanCountView.setTextColor(countColor);
        }
        if (storageStatusView != null) {
            storageStatusView.setText(sectorLine);
        }
        animateScanCount(count, !animateCount);
        setScanPulseRunning(pulsing);
    }

    private void scheduleQueueAckTimeout(final long reqId, final String scopeName) {
        uiHandler.postDelayed(() -> {
            if (activityDestroyed || pendingQueueReqId != reqId) return;
            pendingQueueReqId = 0L;
            updateScanHud("服務回應逾時",
                    "未收到隊列確認 // " + scopeName,
                    displayedScanCount, SCAN_TONE_WARN, false, false);
        }, 4500L);
    }

    private void executeUnifiedScan(final int mode, final File targetDir, final String scopeName) {
        // Invalidate previous scan generation immediately; old task exits cooperatively.
        final int myGen = scanGeneration.incrementAndGet();
        pendingQueueReqId = 0L;
        if (activeScanFuture != null) {
            activeScanFuture.cancel(false);
            activeScanFuture = null;
        }
        final long minDurationMs = PlaybackPrefs.getMinDurationMs(MainActivity.this);

        if (targetDir != null && (!targetDir.exists() || !targetDir.isDirectory() || !targetDir.canRead())) {
            updateScanHud("存取權限不足", "扇區無法讀取 // " + scopeName, 0, SCAN_TONE_ERROR, false, false);
            Toast.makeText(this, ZhConverter.tr("無法讀取扇區：" + scopeName), Toast.LENGTH_SHORT).show();
            return;
        }

        updateScanHud("檔案庫檢索啟動", "目標扇區 // " + scopeName, 0, SCAN_TONE_ACTIVE, false, true);
        if (mode == 0) {
            Toast.makeText(this, ZhConverter.tr("MAGI 檢索引擎啟動 · 掃描音訊檔案…"), Toast.LENGTH_SHORT).show();
        } else if (mode == 1) {
            Toast.makeText(this, ZhConverter.tr("接入編隊隊列：" + scopeName + "…"), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, ZhConverter.tr("目標扇區鎖定：" + scopeName + " · 正在解析曲目…"), Toast.LENGTH_SHORT).show();
        }

        final LibraryScanner.ScanCancelCheck cancelCheck = () -> isScanContextDead(myGen);
        try {
            activeScanFuture = scanExecutor.submit(() -> {
                // Fast-skip superseded tasks queued behind a canceling scan.
                if (isScanContextDead(myGen)) return;
                final List<BrowserItem> scanned;
                final ScanCacheStore.ScanStats stats = new ScanCacheStore.ScanStats();
                try {
                    scanned = LibraryScanner.scanSongs(
                            targetDir,
                            minDurationMs,
                            (foundCount, dirName) -> runOnUiThread(() -> {
                                if (isScanContextDead(myGen)) return;
                                String labelDir = (dirName == null || dirName.isEmpty()) ? scopeName : dirName;
                                updateScanHud("音訊信號採集中",
                                        "當前扇區 // " + labelDir,
                                        foundCount, SCAN_TONE_ACTIVE, true, true);
                            }),
                            cancelCheck,
                            scanCacheStore,
                            stats);
                    if (scanCacheStore != null && stats.complete) {
                        java.util.Map<String, ScanCacheStore.CacheEntry> latest = scanCacheStore.loadAll();
                        if (!latest.isEmpty()) cachedTrackMeta.putAll(latest);
                    }
                } catch (final Throwable t) {
                    runOnUiThread(() -> {
                        if (isScanContextDead(myGen)) return;
                        updateScanHud("掃描異常中斷",
                                "採集中止 // " + scopeName,
                                displayedScanCount, SCAN_TONE_ERROR, false, false);
                        Toast.makeText(MainActivity.this, ZhConverter.tr("掃描異常中斷，請重試"), Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                if (isScanContextDead(myGen)) return;
                runOnUiThread(() -> {
                    if (isScanContextDead(myGen)) return;
                    final int total = scanned.size();
                    if (total == 0) {
                        updateScanHud("未偵測到有效信號",
                                "扇區靜默 // " + scopeName + " 無符合條件曲目",
                                0, SCAN_TONE_WARN, false, false);
                        Toast.makeText(MainActivity.this,
                                ZhConverter.tr(scopeName + " 扇區無有效信號"), Toast.LENGTH_SHORT).show();
                        if (mode == 0) {
                            allBrowserItems.clear();
                            applyBrowserFilter();
                            adapter.notifyDataSetChanged();
                            breadcrumbView.setText("檢索檔案: " + scopeName + " // 0 曲");
                        }
                        return;
                    }

                    if (mode == 0) {
                        allBrowserItems.clear();
                        allBrowserItems.addAll(scanned);
                        applyBrowserFilter();
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null && b.track.durationMs > 0) {
                                durationCacheMs.put(b.track.path, b.track.durationMs);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        breadcrumbView.setText("檢索檔案: " + scopeName + " // " + total + " 曲");
                        String cacheNote;
                        if (stats.cacheHits > 0) {
                            cacheNote = " · 快取命中 " + stats.hitRatePercent() + "%";
                        } else if (stats.metadataReads > 0) {
                            cacheNote = " · 已建立索引 (" + stats.metadataReads + ")";
                        } else {
                            cacheNote = "";
                        }
                        java.util.HashSet<String> existingInQueue = new java.util.HashSet<>(svcQueue);
                        java.util.HashSet<String> excluded = loadExcludedQueuePaths();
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
                            Toast.makeText(MainActivity.this,
                                    ZhConverter.tr("檢索完了 · " + total + " 曲均已在序列或已排除"),
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            long reqId = queueReqSeq.incrementAndGet();
                            pendingQueueReqId = reqId;
                            pendingQueueOp = "append";
                            pendingQueueScope = scopeName;
                            String sendNote = "已掃描 " + total + " 首 · 新增 " + extra.size() + " 首"
                                    + (skippedDup > 0 ? "（剔除已有 " + skippedDup + "）" : "")
                                    + (skippedExcluded > 0 ? " · 排除 " + skippedExcluded : "") + cacheNote;
                            updateScanHud("信號採集完成", sendNote, extra.size(), SCAN_TONE_WARN, false, false);
                            Intent ap = new Intent(MainActivity.this, PlayerService.class);
                            ap.setAction(PlayerService.ACTION_APPEND_QUEUE);
                            ap.putStringArrayListExtra("paths", extra);
                            ap.putExtra("reqId", reqId);
                            if (!sendPlayerCmd(ap)) {
                                pendingQueueReqId = 0L;
                                updateScanHud("服務接入失敗",
                                        "無法啟動播放服務 // " + scopeName,
                                        extra.size(), SCAN_TONE_ERROR, false, false);
                                Toast.makeText(MainActivity.this, ZhConverter.tr("服務接入失敗，請重試"), Toast.LENGTH_SHORT).show();
                            } else {
                                scheduleQueueAckTimeout(reqId, scopeName);
                                Toast.makeText(MainActivity.this,
                                        ZhConverter.tr("檢索完了 · 正在加入 " + extra.size() + " 首新曲"
                                                + (skippedDup > 0 ? "（已剔除重複 " + skippedDup + " 首）" : "")),
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    } else if (mode == 1) {
                        java.util.HashSet<String> excluded = loadExcludedQueuePaths();
                        ArrayList<String> extra = new ArrayList<>();
                        int skippedExcluded = 0;
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null) {
                                if (b.track.durationMs > 0) durationCacheMs.put(b.track.path, b.track.durationMs);
                                if (excluded.contains(b.track.path)) {
                                    skippedExcluded++;
                                    continue;
                                }
                                extra.add(b.track.path);
                            }
                        }
                        if (extra.isEmpty() && skippedExcluded > 0) {
                            Toast.makeText(MainActivity.this,
                                    ZhConverter.tr("已過濾 " + skippedExcluded + " 首先前移除的曲目 · 無新曲可加入"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        long reqId = queueReqSeq.incrementAndGet();
                        pendingQueueReqId = reqId;
                        pendingQueueOp = "append";
                        pendingQueueScope = scopeName;
                        updateScanHud("信號採集完成",
                                "已掃描 " + extra.size() + " 首 · 指令已送出，等待服務回報…",
                                extra.size(), SCAN_TONE_WARN, false, false);
                        Intent ap = new Intent(MainActivity.this, PlayerService.class);
                        ap.setAction(PlayerService.ACTION_APPEND_QUEUE);
                        ap.putStringArrayListExtra("paths", extra);
                        ap.putExtra("reqId", reqId);
                        if (!sendPlayerCmd(ap)) {
                            pendingQueueReqId = 0L;
                            updateScanHud("服務接入失敗",
                                    "無法啟動播放服務 // " + scopeName,
                                    extra.size(), SCAN_TONE_ERROR, false, false);
                            Toast.makeText(MainActivity.this, ZhConverter.tr("服務接入失敗，請重試"), Toast.LENGTH_SHORT).show();
                        } else {
                            scheduleQueueAckTimeout(reqId, scopeName);
                        }
                    } else {
                        java.util.HashSet<String> excluded = loadExcludedQueuePaths();
                        ArrayList<String> queue = new ArrayList<>();
                        int skippedExcluded = 0;
                        for (BrowserItem b : scanned) {
                            if (!b.isFolder && b.track != null) {
                                if (b.track.durationMs > 0) durationCacheMs.put(b.track.path, b.track.durationMs);
                                if (excluded.contains(b.track.path)) {
                                    skippedExcluded++;
                                    continue;
                                }
                                queue.add(b.track.path);
                            }
                        }
                        if (queue.isEmpty() && skippedExcluded > 0) {
                            Toast.makeText(MainActivity.this,
                                    ZhConverter.tr("已過濾 " + skippedExcluded + " 首先前移除的曲目 · 序列為空"),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        long reqId = queueReqSeq.incrementAndGet();
                        pendingQueueReqId = reqId;
                        pendingQueueOp = "play";
                        pendingQueueScope = scopeName;
                        updateScanHud("信號採集完成",
                                "已確認 " + queue.size() + " 首 · 指令已送出，等待服務回報…",
                                queue.size(), SCAN_TONE_WARN, false, false);
                        Intent pl = new Intent(MainActivity.this, PlayerService.class);
                        pl.setAction(PlayerService.ACTION_PLAY);
                        pl.putStringArrayListExtra("paths", queue);
                        pl.putExtra("index", 0);
                        pl.putExtra("reqId", reqId);
                        if (!sendPlayerCmd(pl)) {
                            pendingQueueReqId = 0L;
                            updateScanHud("服務接入失敗",
                                    "無法啟動播放服務 // " + scopeName,
                                    queue.size(), SCAN_TONE_ERROR, false, false);
                            Toast.makeText(MainActivity.this, ZhConverter.tr("服務接入失敗，請重試"), Toast.LENGTH_SHORT).show();
                        } else {
                            scheduleQueueAckTimeout(reqId, scopeName);
                        }
                    }
                });
            });
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            updateScanHud("掃描異常中斷", "任務排程已關閉 // " + scopeName, displayedScanCount, SCAN_TONE_ERROR, false, false);
        }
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

    private void updateSleepTimerUI() {
        String shortState;
        boolean active = svcSleepMode != PlayerService.SLEEP_OFF;
        boolean fading = active && svcSleepMode != PlayerService.SLEEP_END_OF_TRACK && svcSleepFadeActive;
        int styleBucket = !active ? 0 : (fading ? 2 : 1);
        int activeAccent = fading ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_AMBER;
        if (svcSleepMode == PlayerService.SLEEP_END_OF_TRACK) {
            shortState = "末曲終止";
            if (sleepStatusView != null) {
                sleepStatusView.setText("活動限界 // 當前信號結束後終止");
                sleepStatusView.setTextColor(EvaThemeViews.COLOR_AMBER);
            }
            if (sleepMiniBadge != null) {
                sleepMiniBadge.setText("末曲終止");
                sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_AMBER);
                sleepMiniBadge.setVisibility(View.VISIBLE);
            }
        } else if (active) {
            long sec = Math.max(0L, svcSleepRemainingMs / 1000L);
            long mm = sec / 60L;
            long ss = sec % 60L;
            String mmss = String.format(java.util.Locale.US, "%02d:%02d", mm, ss);
            if (fading) {
                shortState = "淡出 " + mmss;
                if (sleepStatusView != null) {
                    sleepStatusView.setText("終段淡出 // " + mmss);
                    sleepStatusView.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
                }
                if (sleepMiniBadge != null) {
                    sleepMiniBadge.setText("淡出 " + mmss);
                    sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
                    sleepMiniBadge.setVisibility(View.VISIBLE);
                }
            } else {
                shortState = mmss;
                if (sleepStatusView != null) {
                    sleepStatusView.setText("活動限界 // 剩餘 " + mmss + "（終段 5s 淡出）");
                    sleepStatusView.setTextColor(EvaThemeViews.COLOR_AMBER);
                }
                if (sleepMiniBadge != null) {
                    ZhConverter.setText(sleepMiniBadge, "限界 " + mmss);
                    sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_AMBER);
                    sleepMiniBadge.setVisibility(View.VISIBLE);
                }
            }
        } else {
            shortState = "待機中";
            if (sleepStatusView != null) {
                ZhConverter.setText(sleepStatusView, "狀態 // 協議待機中");
                sleepStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
            }
            if (sleepMiniBadge != null) {
                sleepMiniBadge.setVisibility(View.GONE);
            }
        }
        if (sleepHeadTitle != null) {
            ZhConverter.setText(sleepHeadTitle, (sleepPanelExpanded ? "▾ " : "▸ ") + "SECTOR 04 // 活動限界 · 定時休眠");
            sleepHeadTitle.setTextColor(active ? activeAccent : Color.rgb(214, 158, 72));
        }
        if (sleepHeadSummary != null) {
            ZhConverter.setText(sleepHeadSummary, shortState + (sleepPanelExpanded ? " · 收起 ▴" : " · 展開 ▾"));
            sleepHeadSummary.setTextColor(active
                    ? activeAccent
                    : (sleepPanelExpanded ? Color.rgb(234, 186, 102) : Color.rgb(154, 148, 184)));
        }
        if (styleBucket != lastSleepStyleBucket) {
            lastSleepStyleBucket = styleBucket;
            if (sleepHeadView != null) {
                if (styleBucket == 2) {
                    sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(145, 54, 18, 22), Color.argb(215, 236, 48, 56), dp(6), dp(1.2f)));
                } else if (styleBucket == 1) {
                    sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(135, 36, 24, 12), Color.argb(190, 245, 166, 35), dp(6), dp(1.15f)));
                } else {
                    sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(95, 0, 0, 0), getUnitNeutralStrokeColor(), dp(6), dp(1.05f)));
                }
            }
            if (sleepMiniBadge != null) {
                if (styleBucket == 2) {
                    sleepMiniBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(175, 58, 16, 20), Color.argb(225, 236, 48, 56), dp(4), dp(1.0f)));
                } else if (styleBucket == 1) {
                    sleepMiniBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(150, 42, 28, 10), Color.argb(190, 255, 176, 48), dp(4), dp(0.9f)));
                }
            }
        }
        if (sleepModeBtns != null && sleepModeBtns.length == 5) {
            int activeIdx = 0;
            if (svcSleepMode == PlayerService.SLEEP_15M) activeIdx = 1;
            else if (svcSleepMode == PlayerService.SLEEP_30M) activeIdx = 2;
            else if (svcSleepMode == PlayerService.SLEEP_60M) activeIdx = 3;
            else if (svcSleepMode == PlayerService.SLEEP_END_OF_TRACK) activeIdx = 4;
            refreshOptionGroup(sleepModeBtns, activeIdx);
        }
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

    private void refreshBrowser() {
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

    private void applyBrowserFilter() {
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

    private void updatePlayStateUI(boolean playing) {
        boolean stateChanged = (playing != lastUiPlaying);
        lastUiPlaying = playing;
        PlaybackPrefs.setLastPlaying(this, playing);
        btnPlay.setText(playing ? "❚❚" : "▶");
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean animOn = uiAnimationsEnabledCached;
        if (!animOn && discView != null) discView.resetAtField();
        if (hudBg != null) hudBg.setAnimationsEnabled(animOn);
        if (stateChanged && playing && animOn && discView != null) discView.triggerSyncPulse();
        discView.setSyncText(playing ? "SYNC 98.4%" : "STANDBY");
        if (playing && animOn) {
            if (!discAnimator.isStarted()) discAnimator.start();
            else if (Build.VERSION.SDK_INT >= 19 && discAnimator.isPaused()) discAnimator.resume();
        } else {
            if (Build.VERSION.SDK_INT >= 19 && discAnimator.isRunning()) discAnimator.pause();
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
                trackSubView.setText("正在恢復上次曲目…");
            }
            trackSubView.setSelected(true);
        }
        if (lyricStatusView != null) {
            lyricStatusView.setText("正在恢復上次曲目…");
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

    private void onTrackChanged(String path, boolean playing) {
        final String targetPath = path == null ? "" : path;
        final long requestGeneration = ++trackGeneration;
        final long coverRequestGeneration = ++displayCoverGeneration;
        loadedTrackPath = targetPath;
        refreshFavoriteIndicators();
        updatePlayStateUI(playing);
        adapter.notifyDataSetChanged();
        if (playlistOverlay.getVisibility() == View.VISIBLE) {
            playlistAdapter.notifyDataSetChanged();
        }

        if (searchBarRow != null && searchBarRow.getVisibility() == View.VISIBLE) {
            searchBarRow.setVisibility(View.GONE);
        }
        if (searchInput != null) {
            if (searchInput.hasFocus()) {
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
                }
            }
            searchInput.setText("");
            searchInput.clearFocus();
        }
        currentLyricFile = null;
        currentLyricOffsetMs = 0;
        refreshSettingsOffsetUi();
        if (targetPath.isEmpty()) {
            currentMeta = null;
            currentDisplayCoverSource = "";
            trackTitleView.setText("待命 · 無信號");
            trackSubView.setText("點擊「檔案庫」接入曲目");
            updateAudioSpecPills("OFFLINE / NO SIGNAL / STANDBY");
            lyricStatusView.setText("MAGI 待命");
            setCoverBitmap(null);
            maybeShowEggQuote("", null, PlaybackPrefs.COVER_MODE_EGG, -1, -1L, -1L);
            lyricRows.removeAllViews();
            currentLyrics = new ArrayList<>();
            lastLyricIndex = -2;
            return;
        }

        if (!ioExecutor.isShutdown()) ioExecutor.execute(() -> {
            // All file/metadata/cover/database work is deliberately kept off the UI thread.
            final MetadataHelper.TrackMeta meta = MetadataHelper.getOrLoadCached(MainActivity.this, targetPath);
            PrefetchedLyrics cachedLrc;
            synchronized (lyricPrefetchCache) {
                cachedLrc = lyricPrefetchCache.get(targetPath);
            }
            File resolvedLyricFile = null;
            List<LyricLine> resolvedParsed = null;
            if (cachedLrc != null) {
                if (cachedLrc.file == null) {
                    resolvedLyricFile = null;
                    resolvedParsed = cachedLrc.lines;
                } else if (cachedLrc.file.isFile() && cachedLrc.file.lastModified() == cachedLrc.lastModified) {
                    resolvedLyricFile = cachedLrc.file;
                    resolvedParsed = cachedLrc.lines;
                }
            }
            if (resolvedParsed == null) {
                resolvedLyricFile = LyricsParser.findLyrics(new File(targetPath));
                resolvedParsed = resolvedLyricFile != null ? LyricsParser.parse(resolvedLyricFile) : new ArrayList<>();
            }
            final File lyricFile = resolvedLyricFile;
            final List<LyricLine> parsed = resolvedParsed;
            final MetadataHelper.DisplayCover displayCover =
                    MetadataHelper.resolveDisplayCover(MainActivity.this, targetPath, meta);
            final int coverMode = PlaybackPrefs.getCoverDisplayMode(MainActivity.this);
            final int presetIdx = MetadataHelper.getLastSessionPresetIdx(targetPath, coverMode);
            final File trackFile = new File(targetPath);
            final long fileSize = trackFile.isFile() ? trackFile.length() : -1L;
            final long lastModified = trackFile.isFile() ? trackFile.lastModified() : -1L;
            runOnUiThread(() -> {
                if (activityDestroyed || requestGeneration != trackGeneration
                        || coverRequestGeneration != displayCoverGeneration
                        || !targetPath.equals(loadedTrackPath) || meta == null) return;
                currentMeta = meta;
                if (meta.durationMs > 0) durationCacheMs.put(targetPath, meta.durationMs);
                PlaybackPrefs.saveLastTrackMeta(MainActivity.this, targetPath,
                        meta.title, meta.artist, meta.album, meta.durationMs);
                trackTitleView.setText(meta.title);
                trackTitleView.setSelected(true);
                trackSubView.setText(meta.artist + " · " + meta.album);
                trackSubView.setSelected(true);
                if (combatMiniTitleView != null) {
                    String miniArtist = (meta.artist == null || meta.artist.trim().isEmpty()) ? "LCL Sound" : meta.artist.trim();
                    combatMiniTitleView.setText("⚠ " + meta.title + " · " + miniArtist);
                    combatMiniTitleView.setSelected(true);
                }
                if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
                if (uiAnimationsEnabledCached) {
                    trackTitleView.setAlpha(0.25f);
                    trackTitleView.setTranslationY(-dp(6));
                    trackTitleView.animate().alpha(1f).translationY(0f).setDuration(220).start();
                }
                if (discView != null
                        && (!uiAnimationsEnabledCached
                        || !PlaybackPrefs.isAtFieldAutoDeployEnabled(MainActivity.this))) {
                    discView.resetAtField();
                }
                updateAudioSpecPills(meta.audioSpec);
                currentDisplayCoverSource = displayCover != null ? displayCover.coverSource : meta.coverSource;
                setCoverBitmap(displayCover != null ? displayCover.bitmap : null);
                sendCoverOverrideToService(targetPath, coverMode, presetIdx);
                applyLyrics(lyricFile, parsed, meta);
                maybeShowEggQuote(targetPath, displayCover, coverMode, presetIdx, fileSize, lastModified);
                if (discView != null && pendingAtAutoDeployRunnable != null) {
                    discView.removeCallbacks(pendingAtAutoDeployRunnable);
                    pendingAtAutoDeployRunnable = null;
                }
                if (discView != null
                        && uiAnimationsEnabledCached
                        && PlaybackPrefs.isAtFieldAutoDeployEnabled(MainActivity.this)) {
                    final boolean lite = BuildConfig.HAS_CAR_LITE_MODE || PlaybackPrefs.isCarLiteMode(MainActivity.this);
                    final long staggerMs = lite ? 220L : 80L;
                    final int atStyleLog = PlaybackPrefs.getAtFieldStyle(MainActivity.this);
                    pendingAtAutoDeployRunnable = () -> {
                        pendingAtAutoDeployRunnable = null;
                        if (activityDestroyed || discView == null) return;
                        boolean pathOk = targetPath.equals(loadedTrackPath);
                        boolean shownOk = discView.isShown() && discView.getWindowVisibility() == View.VISIBLE;
                        boolean animOk = uiAnimationsEnabledCached;
                        boolean autoOk = PlaybackPrefs.isAtFieldAutoDeployEnabled(MainActivity.this);
                        if (pathOk && shownOk && animOk && autoOk) {
                            PlaybackPrefs.appendLifecycleLog(MainActivity.this, "ATField",
                                    "auto_deploy_start style=" + atStyleLog + " baked=" + lite + " staggerMs=" + staggerMs);
                            discView.triggerAtTrackSwitchDeploy();
                        } else {
                            PlaybackPrefs.appendLifecycleLog(MainActivity.this, "ATField",
                                    "auto_deploy_skip path=" + pathOk + " shown=" + shownOk + " anim=" + animOk + " auto=" + autoOk);
                        }
                    };
                    discView.postDelayed(pendingAtAutoDeployRunnable, staggerMs);
                } else if (discView != null && PlaybackPrefs.isAtFieldAutoDeployEnabled(MainActivity.this)) {
                    PlaybackPrefs.appendLifecycleLog(MainActivity.this, "ATField",
                            "auto_deploy_blocked_anim_off");
                }
                if (parsed.isEmpty() && PlaybackPrefs.isAutoOnlineLyrics(MainActivity.this)
                        && !PlaybackPrefs.isLyricAutoSearchBlocked(MainActivity.this, targetPath)
                        && !targetPath.equals(lastAutoSearchedPath)) {
                    lastAutoSearchedPath = targetPath;
                    triggerOnlineSearch(OnlineLyricsHelper.buildSearchQuery(meta.title, meta.artist));
                }
            });
        });
    }

    private void triggerOnlineSearch(final String customQuery) {
        if (loadedTrackPath != null && !loadedTrackPath.isEmpty()) {
            PlaybackPrefs.setLyricAutoSearchBlocked(this, loadedTrackPath, false);
        }
        if (loadedTrackPath.isEmpty() || currentMeta == null) {
            Toast.makeText(this, ZhConverter.tr("請先鎖定目標曲目"), Toast.LENGTH_SHORT).show();
            return;
        }
        if (customQuery == null) {
            searchBarRow.setVisibility(View.VISIBLE);
            searchInput.setText(OnlineLyricsHelper.buildSearchQuery(currentMeta.title, currentMeta.artist));
        }
        final String targetPath = loadedTrackPath;
        final MetadataHelper.TrackMeta targetMeta = currentMeta;
        if (lyricStatusView != null) lyricStatusView.setText("正在接入 MAGI 檢索…");

        final boolean useLrcLib = true;
        if (!networkExecutor.isShutdown()) networkExecutor.execute(() -> {
            final OnlineLyricsHelper.SearchResult res = OnlineLyricsHelper.searchAndSave(
                    targetPath, targetMeta.title, targetMeta.artist, targetMeta.durationMs, customQuery, useLrcLib);
            runOnUiThread(() -> {
                if (activityDestroyed) return;
                if (!res.success && targetPath.equals(loadedTrackPath) && lyricStatusView != null) lyricStatusView.setText(res.message != null && !res.message.isEmpty() ? res.message : "NO-LRC 信號遺失");
                if (res.success && targetPath.equals(loadedTrackPath)) {
                    searchBarRow.setVisibility(View.GONE);
                    File localFile = LyricsParser.findLyrics(new File(targetPath));
                    List<LyricLine> parsed = localFile != null
                            ? LyricsParser.parse(localFile)
                            : parseMemoryLrc(res.lyrics);
                    applyLyrics(localFile, parsed, targetMeta);
                    if (localFile == null && !parsed.isEmpty()) {
                        setLyricStatusBase(effectiveCoverSource(targetMeta) + " · MAGI 譯碼並線");
                    }
                    String srcTag = (res.source == null || res.source.trim().isEmpty()) ? "" : (" [" + res.source.trim() + "]");
                    Toast.makeText(MainActivity.this, ZhConverter.tr("同調確認 · 歌詞已接駁" + srcTag), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private List<LyricLine> parseMemoryLrc(String text) {
        // Network lyrics are already in memory; parsing them must not write/read a
        // shared temp file or perform disk I/O on the UI thread.
        return LyricsParser.parseText(text);
    }

    private void setCoverBitmap(Bitmap bmp) {
        currentCoverBitmap = bmp;
        discView.setBitmap(bmp);
        if (hudBg != null) {
            hudBg.setAmbientStyle(PlaybackPrefs.getAmbientStyle(this));
            hudBg.setAmbientBlurEnabled(PlaybackPrefs.isAmbientBlurEnabled(this));
            hudBg.setAmbientBlurSource(bmp, loadedTrackPath);
        }
        applyUiTheme();
    }

    private String formatOffsetLabel() {
        return PlayerFormatters.formatOffsetLabel(currentLyricOffsetMs);
    }

    private String effectiveCoverSource(MetadataHelper.TrackMeta meta) {
        if (currentDisplayCoverSource != null && !currentDisplayCoverSource.isEmpty()) {
            return currentDisplayCoverSource;
        }
        return meta != null && meta.coverSource != null ? meta.coverSource : "NERV 預設影像";
    }

    private void refreshCurrentTrackDisplayCover() {
        final String path = loadedTrackPath;
        final long requestGeneration = trackGeneration;
        final long coverRequestGeneration = ++displayCoverGeneration;
        if (path == null || path.isEmpty() || ioExecutor.isShutdown()) return;
        ioExecutor.execute(() -> {
            final MetadataHelper.TrackMeta fresh = MetadataHelper.getOrLoadCached(MainActivity.this, path);
            final MetadataHelper.DisplayCover dc = MetadataHelper.resolveDisplayCover(MainActivity.this, path, fresh);
            final int coverMode = PlaybackPrefs.getCoverDisplayMode(MainActivity.this);
            final int presetIdx = MetadataHelper.getLastSessionPresetIdx(path, coverMode);
            final File trackFile = new File(path);
            final long fileSize = trackFile.isFile() ? trackFile.length() : -1L;
            final long lastModified = trackFile.isFile() ? trackFile.lastModified() : -1L;
            runOnUiThread(() -> {
                if (activityDestroyed || requestGeneration != trackGeneration
                        || coverRequestGeneration != displayCoverGeneration
                        || !path.equals(loadedTrackPath) || fresh == null) return;
                currentMeta = fresh;
                currentDisplayCoverSource = dc != null ? dc.coverSource : fresh.coverSource;
                setCoverBitmap(dc != null ? dc.bitmap : null);
                sendCoverOverrideToService(path, coverMode, presetIdx);
                maybeShowEggQuote(path, dc, coverMode, presetIdx, fileSize, lastModified);
                if (lastLyricStatusBase != null && !lastLyricStatusBase.isEmpty()) {
                    int sep = lastLyricStatusBase.indexOf(" · ");
                    if (sep > 0) {
                        setLyricStatusBase(currentDisplayCoverSource + lastLyricStatusBase.substring(sep));
                    }
                }
            });
        });
    }

    /**
     * Updates the quiet muted single-line caption below the album cover when a preset hits.
     * Clears cleanly on normal album covers; hides when portrait lyrics expand or combat hides the disc.
     */
    private void maybeShowEggQuote(String path, MetadataHelper.DisplayCover dc,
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

    private void sendCoverOverrideToService(String path, int mode, int presetIdx) {
        if (path == null || path.isEmpty()) return;
        try {
            Intent i = new Intent(this, PlayerService.class);
            i.setAction(PlayerService.ACTION_SET_COVER_OVERRIDE);
            i.putExtra(PlayerService.EXTRA_COVER_PATH, path);
            i.putExtra(PlayerService.EXTRA_COVER_MODE, mode);
            i.putExtra(PlayerService.EXTRA_COVER_PRESET_IDX, presetIdx);
            startService(i);
        } catch (Throwable ignored) {}
    }

    private void setLyricStatusBase(String base) {
        lastLyricStatusBase = base == null ? "" : base;
        if (lyricStatusView == null) return;
        if (currentLyricOffsetMs != 0) {
            double sec = currentLyricOffsetMs / 1000.0;
            String sign = sec > 0 ? "+" : "";
            ZhConverter.setText(lyricStatusView, lastLyricStatusBase + String.format(java.util.Locale.US, " [%s%.1fs]", sign, sec));
        } else {
            ZhConverter.setText(lyricStatusView, lastLyricStatusBase);
        }
    }

    private void adjustLyricOffset(int deltaMs) {
        if (loadedTrackPath == null || loadedTrackPath.isEmpty()) {
            Toast.makeText(this, ZhConverter.tr("請先鎖定目標曲目"), Toast.LENGTH_SHORT).show();
            return;
        }
        int next = (int) LyricsSyncHelper.nudgeOffsetMs(currentLyricOffsetMs, deltaMs);
        currentLyricOffsetMs = next;
        PlaybackPrefs.setLyricOffsetMs(this, loadedTrackPath, next);
        refreshSettingsOffsetUi();
        setLyricStatusBase(lastLyricStatusBase);
        lastLyricIndex = -2;
        syncProgressAndLyrics();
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

    private void renderEmptyLyricsPanel(String messageText) {
        boolean centerEmpty = isPortraitUi || PlaybackPrefs.isCombatMode(this);
        LinearLayout emptyWrap = new LinearLayout(this);
        emptyWrap.setTag("empty_lyrics_wrap");
        emptyWrap.setOrientation(LinearLayout.VERTICAL);
        emptyWrap.setGravity(centerEmpty ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT);

        TextView emptyMsg = new TextView(this);
        emptyMsg.setText(ZhConverter.tr(messageText));
        emptyMsg.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        emptyMsg.setTextSize(hudText(13.5f));
        emptyMsg.setGravity(centerEmpty ? Gravity.CENTER : Gravity.LEFT);
        emptyMsg.setIncludeFontPadding(false);
        LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(-2, -2);
        msgLp.gravity = centerEmpty ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
        emptyWrap.addView(emptyMsg, msgLp);

        int inlineFill = getUnitBtnFillColor(195);
        int inlineStroke = getUnitAccentStrokeColor();
        Button inlineBtn = makeHexPillButton(ZhConverter.tr("同步歌詞"),
                inlineFill, inlineStroke,
                v -> triggerOnlineSearch(null));
        inlineBtn.setBackground(makeThemeButtonBg(inlineFill, inlineStroke, 1.4f));
        inlineBtn.setTextColor(Color.rgb(245, 243, 255));
        inlineBtn.setTextSize(hudText(12f));
        inlineBtn.setPadding(dp(18), 0, dp(18), 0);
        inlineBtn.setMinWidth(0);
        inlineBtn.setMinimumWidth(0);
        inlineBtn.setTag("inline_search_btn");
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-2, dp(34));
        bLp.gravity = centerEmpty ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
        bLp.setMargins(0, dp(12), 0, 0);
        emptyWrap.addView(inlineBtn, bLp);

        LinearLayout.LayoutParams wrapLp = new LinearLayout.LayoutParams(-1, -2);
        wrapLp.topMargin = dp(8);
        lyricRows.addView(emptyWrap, wrapLp);
    }

    private void applyLyrics(File lyricFile, List<LyricLine> parsed, MetadataHelper.TrackMeta meta) {
        currentLyricFile = lyricFile;
        currentLyricOffsetMs = PlaybackPrefs.getLyricOffsetMs(this, loadedTrackPath);
        refreshSettingsOffsetUi();
        currentLyrics = parsed;
        lastLyricIndex = -2;
        lyricRows.removeAllViews();

        if (currentLyrics.isEmpty()) {
            setLyricStatusBase(effectiveCoverSource(meta) + (PlaybackPrefs.isLyricAutoSearchBlocked(this, loadedTrackPath) ? " · NO-LRC 同調封鎖" : " · NO-LRC 信號遺失"));
            renderEmptyLyricsPanel(ZhConverter.tr("暫無同步歌詞"));
            updateLyricScrollSpacers();
            refreshActiveLyricStyle();
            if (lyricScroll != null) lyricScroll.scrollTo(0, 0);
            return;
        }

        setLyricStatusBase(effectiveCoverSource(meta) + " · " + (lyricFile != null ? "LRC 同步鎖定" : "MAGI 譯碼並線"));
        for (LyricLine line : currentLyrics) {
            addInfoLine(line.text.isEmpty() ? "♪" : line.text, false);
        }
        updateLyricScrollSpacers();
        refreshActiveLyricStyle();
        if (lyricScroll != null) lyricScroll.scrollTo(0, 0);
        syncProgressAndLyrics();
    }

    private int getLyricFontSize(boolean active) {
        boolean combat = PlaybackPrefs.isCombatMode(this);
        int lvl = PlaybackPrefs.getLyricSizeLevel(this);
        if (combat && !isPortraitUi) return active ? 30 : 15;
        if (combat && isPortraitUi) return active ? 26 : 14;
        int fullBoost = (active && isPortraitUi && portraitLyricsExpanded) ? 4 : 0;
        if (lvl == 2) return active ? (22 + fullBoost) : 18;
        if (lvl == 1) return active ? (20 + fullBoost) : 16;
        return active ? (18 + fullBoost) : 14;
    }

    private void refreshLyricTextSizes() {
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

    private void updateAudioSpecPills(String spec) {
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

    private void addInfoLine(String text, boolean highlight) {
        EvaThemeViews.EvaLyricTextView tv = new EvaThemeViews.EvaLyricTextView(this);
        tv.setTag(text);
        tv.setText(highlight ? "▶ " + text : text);
        tv.setTextColor(highlight ? EvaThemeViews.COLOR_GREEN : EvaThemeViews.COLOR_TEXT_MUTED);
        tv.setTextSize(getLyricFontSize(highlight));
        tv.setTypeface(Typeface.SERIF, highlight ? Typeface.BOLD : Typeface.NORMAL);
        boolean combatNow = PlaybackPrefs.isCombatMode(this);
        boolean floatLeftNow = !isPortraitUi;
        boolean centerRow = combatNow || (!floatLeftNow && isPortraitUi);
        tv.setGravity(centerRow ? Gravity.CENTER : (floatLeftNow ? (Gravity.LEFT | Gravity.CENTER_VERTICAL) : Gravity.LEFT));
        tv.setPadding(dp(centerRow ? 16 : 6), dp(5), dp(centerRow ? 14 : 4), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(centerRow ? -2 : -1, -2);
        lp.gravity = centerRow ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
        lyricRows.addView(tv, lp);
    }

    private void refreshUiRuntimeFlags() {
        uiCombatModeCached = PlaybackPrefs.isCombatMode(this);
        uiAnimationsEnabledCached = PlaybackPrefs.isAnimationsEnabled(this);
        boolean cl = PlaybackPrefs.isCarLiteMode(this);
        if (hudBg != null) hudBg.setCarLiteMode(cl);
        if (discView != null) discView.setCarLiteMode(cl);
        uiRuntimeFlagsInitialized = true;
    }

    private void syncProgressAndLyrics() {
        int pos = getSvcPosition();
        int dur = svcDurationMs;
        if (!isSeeking) {
            int curSec = Math.max(0, pos / 1000);
            int durSec = Math.max(0, dur / 1000);
            if (curSec != lastUiTimeCurSec) {
                lastUiTimeCurSec = curSec;
                timeCurView.setText(formatMs(pos));
            }
            if (durSec != lastUiTimeDurSec) {
                lastUiTimeDurSec = durSec;
                timeDurView.setText(formatMs(dur));
            }
            int targetProg = dur > 0 ? (int) ((long) pos * 1000L / dur) : 0;
            if (targetProg != lastUiSeekProg) {
                lastUiSeekProg = targetProg;
                seekBar.setProgress(targetProg);
                Drawable pd = seekBar.getProgressDrawable();
                if (pd != null) pd.setLevel(targetProg * 10);
            }
        }
        if (syncRatioView != null && syncRatioView.getVisibility() == View.VISIBLE) {
            float pct = dur > 0 ? Math.max(0f, Math.min(100f, pos * 100f / dur)) : 0f;
            int tenths = Math.round(pct * 10f);
            if (tenths != lastUiSyncRatioTenths) {
                lastUiSyncRatioTenths = tenths;
                String label = String.format(java.util.Locale.US, "SYNC RATIO  %04.1f%%  //  BERSERK MODE", pct);
                syncRatioView.setText(label);
                boolean night = PlaybackPrefs.isNightMode(this);
                syncRatioView.setTextColor(night ? Color.argb(180, 124, 214, 120) : Color.argb(190, 112, 224, 96));
            }
        }

        if (currentLyrics.isEmpty()) return;
        long lyricPos = Math.max(0L, (long) pos + currentLyricOffsetMs);
        int active = LyricsParser.activeIndex(currentLyrics, lyricPos);
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean combatCard = uiCombatModeCached;
        boolean animOn = uiAnimationsEnabledCached;

        if (active == lastLyricIndex) {
            if (active >= 0 && active < lyricRows.getChildCount()) {
                View curView = lyricRows.getChildAt(active);
                if (curView instanceof EvaThemeViews.EvaLyricTextView) {
                    if (curView.getAlpha() < 0.99f && !animOn) curView.setAlpha(1f);
                    EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) curView;
                    long lineStart = currentLyrics.get(active).timeMs;
                    long lineEnd = (active + 1 < currentLyrics.size())
                            ? currentLyrics.get(active + 1).timeMs
                            : Math.max(lineStart + 4000L, (long) dur);
                    long lineDur = Math.max(600L, lineEnd - lineStart);
                    float frac = Math.max(0f, Math.min(1f, (lyricPos - lineStart) / (float) lineDur));
                    if (!svcPlaying) {
                        ev.setSweepProgress(frac);
                    } else if (animOn && !ev.isSweepAnimating() && frac < 0.995f) {
                        ev.startSweep(frac, Math.max(0L, lineEnd - lyricPos), getUnitLyricSweepColor(combatCard), true);
                    }
                }
            }
            return;
        }
        int prevActive = lastLyricIndex;
        lastLyricIndex = active;

        refreshActiveLyricRows(prevActive, active);
        if (prevActive >= 0 && prevActive < lyricRows.getChildCount()) {
            View prev = lyricRows.getChildAt(prevActive);
            prev.animate().cancel();
            if (combatCard && animOn) {
                prev.animate().scaleX(0.92f).scaleY(0.92f).setDuration(160).withEndAction(() -> {
                    prev.setScaleX(1f);
                    prev.setScaleY(1f);
                }).start();
            } else {
                prev.setScaleX(1f);
                prev.setScaleY(1f);
            }
        }
        if (active >= 0 && active < lyricRows.getChildCount()) {
            View target = lyricRows.getChildAt(active);
            if (target instanceof TextView) {
                if (target instanceof EvaThemeViews.EvaLyricTextView) {
                    EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) target;
                    long lineStart = currentLyrics.get(active).timeMs;
                    long lineEnd = (active + 1 < currentLyrics.size())
                            ? currentLyrics.get(active + 1).timeMs
                            : Math.max(lineStart + 4000L, (long) dur);
                    long lineDur = Math.max(600L, lineEnd - lineStart);
                    float frac = Math.max(0f, Math.min(1f, (lyricPos - lineStart) / (float) lineDur));
                    long remain = Math.max(0L, lineEnd - lyricPos);
                    ev.startSweep(frac, remain, getUnitLyricSweepColor(combatCard), animOn && svcPlaying);
                    if (combatCard && animOn) {
                        ev.setAlpha(1f);
                        ev.setTranslationX(0f);
                        ev.setScaleX(0.90f);
                        ev.setScaleY(0.90f);
                        ev.animate().scaleX(1f).scaleY(1f).setDuration(220)
                                .setInterpolator(new OvershootInterpolator(1.35f)).start();
                        ev.startDecodeReveal(EvaThemeViews.COLOR_AMBER);
                    } else if (animOn) {
                        ev.animate().cancel();
                        ev.setTranslationX(0f);
                        ev.setAlpha(0.62f);
                        boolean fsPop = isPortraitUi && portraitLyricsExpanded;
                        float startScale = fsPop ? 0.94f : 0.97f;
                        ev.setScaleX(startScale);
                        ev.setScaleY(startScale);
                        ev.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(fsPop ? 260 : 240)
                                .setInterpolator(fsPop ? new OvershootInterpolator(1.1f) : new android.view.animation.DecelerateInterpolator(2.0f)).start();
                    } else {
                        ev.setTranslationX(0f);
                        ev.setScaleX(1f);
                        ev.setScaleY(1f);
                    }
                }
                final int activeForWave = active;
                lyricScroll.post(() -> {
                    if (lyricScroll == null || target.getParent() != lyricRows) return;
                    if (android.os.SystemClock.uptimeMillis() < lyricManualScrollCooldownUntilMs) return;
                    int innerH = lyricScroll.getHeight() - lyricScroll.getPaddingTop() - lyricScroll.getPaddingBottom();
                    if (innerH <= 0) return;
                    int targetY = computeLyricTargetScrollY(target, innerH);
                    int scrollDelta = targetY - lyricScroll.getScrollY();
                    animateLyricScrollTo(targetY, false);
                    triggerAppleLyricWave(activeForWave, scrollDelta);
                });
            }
        }
    }

    private void refreshActiveLyricRows(int prevIdx, int curIdx) {
        if (lyricRows == null) return;
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean combatCard = uiCombatModeCached;
        if (combatCard || currentLyrics.isEmpty() || prevIdx < 0) {
            refreshActiveLyricStyle();
            return;
        }
        boolean isUnit02 = (currentUiTheme == EvaThemeViews.THEME_MAGI_3);
        boolean isUnit00 = (currentUiTheme == EvaThemeViews.THEME_MAGI_2);
        int count = lyricRows.getChildCount();
        int lo = Math.max(0, Math.min(prevIdx, curIdx) - 4);
        int hi = Math.min(count - 1, Math.max(prevIdx, curIdx) + 4);
        for (int i = lo; i <= hi; i++) {
            applyLyricRowStyle(i, lyricRows.getChildAt(i), curIdx, isUnit02, isUnit00, false);
        }
    }

    private void refreshActiveLyricStyle() {
        if (lyricRows == null) return;
        boolean isUnit02 = (currentUiTheme == EvaThemeViews.THEME_MAGI_3);
        boolean isUnit00 = (currentUiTheme == EvaThemeViews.THEME_MAGI_2);
        if (!uiRuntimeFlagsInitialized) refreshUiRuntimeFlags();
        boolean combatCard = uiCombatModeCached;
        int effActive = currentLyrics.isEmpty() ? -1 : lastLyricIndex;
        for (int i = 0; i < lyricRows.getChildCount(); i++) {
            applyLyricRowStyle(i, lyricRows.getChildAt(i), effActive, isUnit02, isUnit00, combatCard);
        }
    }

    private void applyLyricRowStyle(int i, View child, int effActive, boolean isUnit02, boolean isUnit00, boolean combatCard) {
            if (child instanceof LinearLayout && "empty_lyrics_wrap".equals(child.getTag())) {
                LinearLayout wrap = (LinearLayout) child;
                int targetGrav = (combatCard || isPortraitUi) ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
                int targetTextGrav = (combatCard || isPortraitUi) ? Gravity.CENTER : Gravity.LEFT;
                wrap.setGravity(targetGrav);
                for (int j = 0; j < wrap.getChildCount(); j++) {
                    View sub = wrap.getChildAt(j);
                    if (sub instanceof TextView && !(sub instanceof Button)) {
                        ((TextView) sub).setGravity(targetTextGrav);
                    }
                    if (sub.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                        LinearLayout.LayoutParams slp = (LinearLayout.LayoutParams) sub.getLayoutParams();
                        if (slp.gravity != targetGrav) {
                            slp.gravity = targetGrav;
                            sub.setLayoutParams(slp);
                        }
                    }
                }
                return;
            }
            if (child instanceof Button) {
                if ("inline_search_btn".equals(child.getTag()) && child.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) child.getLayoutParams();
                    int targetGrav = (combatCard || isPortraitUi) ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
                    if (blp.gravity != targetGrav) {
                        blp.gravity = targetGrav;
                        child.setLayoutParams(blp);
                    }
                }
                return;
            }
            if (!(child instanceof TextView)) return;
            TextView tv = (TextView) child;
            boolean sel = (i == effActive);
            Object rawTag = tv.getTag();
            String raw = rawTag != null ? rawTag.toString() : tv.getText().toString();
            if (combatCard) {
                if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams wlp = (LinearLayout.LayoutParams) tv.getLayoutParams();
                    int wantW = sel ? -2 : -1;
                    if (wlp.width != wantW || wlp.gravity != Gravity.CENTER_HORIZONTAL) {
                        wlp.width = wantW;
                        wlp.gravity = Gravity.CENTER_HORIZONTAL;
                        tv.setLayoutParams(wlp);
                    }
                }
                tv.setText(raw);
                tv.setCompoundDrawables(null, null, null, null);
                tv.setGravity(Gravity.CENTER);
                int dist = effActive >= 0 ? Math.abs(i - effActive) : 2;
                if (sel) {
                    int bAcc = PlaybackPrefs.isNightMode(this) ? EvaThemeViews.COLOR_AMBER : EvaThemeViews.COLOR_EMERGENCY_RED;
                    tv.setBackground(new EvaThemeViews.SlantedLyricBarDrawable(bAcc, getResources().getDisplayMetrics().density, isPortraitUi));
                    tv.setTextColor(PlaybackPrefs.isNightMode(this) ? Color.rgb(232, 168, 73) : Color.WHITE);
                    tv.setLetterSpacing(-0.02f);
                    tv.setPadding(dp(isPortraitUi ? 18 : 16), dp(10), dp(isPortraitUi ? 16 : 16), dp(10));
                } else {
                    tv.setBackgroundColor(Color.TRANSPARENT);
                    if (tv instanceof EvaThemeViews.EvaLyricTextView) {
                        EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) tv;
                        ev.cancelDecodeReveal();
                        ev.clearSweep();
                    }
                    int alpha = dist == 1 ? 82 : 42;
                    tv.setTextColor(Color.argb(alpha, 224, 220, 238));
                    tv.setLetterSpacing(0f);
                    tv.setPadding(dp(14), dp(5), dp(14), dp(5));
                }
                tv.setTextSize(getLyricFontSize(sel));
                tv.setTypeface(Typeface.SERIF, sel ? Typeface.BOLD : Typeface.NORMAL);
            } else {
                if (tv instanceof EvaThemeViews.EvaLyricTextView) {
                    EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) tv;
                    ev.cancelDecodeReveal();
                    if (!sel) ev.clearSweep();
                }
                tv.setGravity(isPortraitUi ? Gravity.CENTER : (Gravity.LEFT | Gravity.CENTER_VERTICAL));
                tv.setLetterSpacing(0f);
                tv.setPadding(dp(16), dp(7), dp(12), dp(7));
                if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams wlp = (LinearLayout.LayoutParams) tv.getLayoutParams();
                    int wantW = (sel && isPortraitUi) ? -2 : -1;
                    int wantG = isPortraitUi ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
                    if (wlp.width != wantW || wlp.gravity != wantG) {
                        wlp.width = wantW;
                        wlp.gravity = wantG;
                        tv.setLayoutParams(wlp);
                    }
                }
                int dist = effActive >= 0 ? Math.abs(i - effActive) : 2;
                if (sel) {
                    tv.setText(raw);
                    tv.setCompoundDrawables(null, null, null, null);
                    boolean isEm = PlaybackPrefs.isCombatMode(this) || PlaybackPrefs.isEmergencyStripes(this);
                    boolean isNight = PlaybackPrefs.isNightMode(this);
                    int unitLrAcc = isUnit02 ? EvaThemeViews.COLOR_UNIT02_PRIMARY
                            : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_PRIMARY : EvaThemeViews.COLOR_GREEN);
                    int acc = isEm ? EvaThemeViews.COLOR_EMERGENCY_RED
                            : (isNight ? Color.rgb(232, 168, 73) : unitLrAcc);
                    int barSecondary = (!isEm && !isNight)
                            ? (isUnit02 ? EvaThemeViews.COLOR_UNIT02_SECONDARY
                                : (isUnit00 ? Color.rgb(224, 242, 254) : EvaThemeViews.COLOR_PURPLE))
                            : 0;
                    if (isPortraitUi) {
                        tv.setPadding(dp(18), dp(6), dp(18), dp(6));
                    }
                    tv.setBackground(new EvaThemeViews.SlantedLyricBarDrawable(acc, getResources().getDisplayMetrics().density, true, barSecondary));
                    tv.setTextColor(isNight ? Color.rgb(232, 168, 73) : Color.WHITE);
                    tv.setAlpha(1f);
                    tv.setScaleX(1f);
                    tv.setScaleY(1f);
                } else {
                    tv.setText(raw);
                    tv.setCompoundDrawables(null, null, null, null);
                    tv.setBackgroundColor(Color.TRANSPARENT);
                    tv.setTextColor(Color.rgb(214, 210, 232));
                    float depthAlpha = dist == 1 ? 0.78f : (dist == 2 ? 0.52f : 0.30f);
                    float depthScale = dist == 1 ? 0.96f : (dist == 2 ? 0.93f : 0.91f);
                    tv.setAlpha(depthAlpha);
                    tv.setScaleX(depthScale);
                    tv.setScaleY(depthScale);
                }
                tv.setTextSize(getLyricFontSize(sel));
                tv.setTypeface(Typeface.SERIF, sel ? Typeface.BOLD : Typeface.NORMAL);
            }
    }

    private void updateModeButton(int mode) {
        if (mode == PlayerService.MODE_SHUFFLE) ZhConverter.setText(btnMode, "⇄ 亂數");
        else if (mode == PlayerService.MODE_REPEAT_ONE) ZhConverter.setText(btnMode, "↻ 單體");
        else ZhConverter.setText(btnMode, "↻ 順序");
    }

    private Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click) {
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

    private GradientDrawable roundedBox(int color, int radiusPx) {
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

    private void showDeadSeaScrollsDialog() {
        DeadSeaScrollsDialog.show(this, isPortraitUi, getLifecycleLogFile());
    }

    private void clearDeadSeaScrollsLog() {
        File logFile = getLifecycleLogFile();
        if (logFile != null && logFile.exists()) {
            logFile.delete();
        }
        Toast.makeText(this, ZhConverter.tr("死海文書已銷毀重置"), Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String formatMs(long ms) {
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

    private class BrowserAdapter extends BaseAdapter {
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

    private void rebuildPlaylistRowsFromProxy() {
        allPlaylistRows.clear();
        for (int i = 0; i < svcQueue.size(); i++) {
            String p = svcQueue.get(i);
            String fileName = LibraryScanner.stripExt(new File(p).getName());
            ScanCacheStore.CacheEntry meta = cachedTrackMeta.get(p);
            String title = (meta != null && !meta.title.isEmpty()) ? meta.title : fileName;
            String artist = meta != null ? meta.artist : "";
            String album = meta != null ? meta.album : "";
            allPlaylistRows.add(new PlaylistRow(i, p, title, artist, album, fileName));
        }
        String query = playlistFilterInput != null ? playlistFilterInput.getText().toString() : "";
        applyPlaylistFilter(query);
    }

    private void startBatchLyricDownload(final ArrayList<String> queuePaths) {
        if (batchLyricRunning || queuePaths == null || queuePaths.isEmpty()) return;
        batchLyricRunning = true;
        batchLyricCancel.set(false);
        final boolean enableLrclib = true;
        if (btnBatchLyrics != null) btnBatchLyrics.setText("中止檢索");
        if (batchLyricStatusView != null) {
            batchLyricStatusView.setText("檢索啟動 · 0/" + queuePaths.size());
        }

        if (!networkExecutor.isShutdown()) networkExecutor.execute(() -> {
            int added = 0;
            int skipped = 0;
            int failed = 0;
            int total = queuePaths.size();
            boolean aborted = false;

            for (int i = 0; i < total; i++) {
                if (batchLyricCancel.get()) {
                    aborted = true;
                    break;
                }
                final int curNum = i + 1;
                String audioPath = queuePaths.get(i);
                File audioFile = new File(audioPath);
                if (!audioFile.isFile() || PlaybackPrefs.isLyricAutoSearchBlocked(MainActivity.this, audioPath)) {
                    skipped++;
                    final int fAdded = added, fSkipped = skipped, fFailed = failed;
                    runOnUiThread(() -> {
                        if (activityDestroyed) return;
                        if (batchLyricStatusView != null) {
                            batchLyricStatusView.setText("檢索中 " + curNum + "/" + total
                                    + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed);
                        }
                    });
                    continue;
                }
                if (LyricsParser.findLyrics(audioFile) != null) {
                    skipped++;
                    final int fAdded = added, fSkipped = skipped, fFailed = failed;
                    runOnUiThread(() -> {
                        if (activityDestroyed) return;
                        if (batchLyricStatusView != null) {
                            batchLyricStatusView.setText("檢索中 " + curNum + "/" + total
                                    + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed);
                        }
                    });
                    continue;
                }

                MetadataHelper.LyricsLookupMeta meta = MetadataHelper.loadLyricsLookupMeta(MainActivity.this, audioPath);
                OnlineLyricsHelper.SearchResult res = OnlineLyricsHelper.searchAndSave(
                        audioPath, meta.title, meta.artist, meta.durationMs, null, enableLrclib);
                if (res != null && res.success) {
                    added++;
                    if (audioPath.equals(loadedTrackPath)) {
                        final File newLrc = LyricsParser.findLyrics(audioFile);
                        final List<LyricLine> parsed = newLrc != null
                                ? LyricsParser.parse(newLrc)
                                : parseMemoryLrc(res.lyrics);
                        runOnUiThread(() -> {
                            if (activityDestroyed) return;
                            if (audioPath.equals(loadedTrackPath) && parsed != null && !parsed.isEmpty()) {
                                MetadataHelper.TrackMeta current = currentMeta;
                                if (current != null) applyLyrics(newLrc, parsed, current);
                            }
                        });
                    }
                } else {
                    failed++;
                }

                final int fAdded = added, fSkipped = skipped, fFailed = failed;
                runOnUiThread(() -> {
                    if (batchLyricStatusView != null) {
                        batchLyricStatusView.setText("檢索中 " + curNum + "/" + total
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

            final int fAdded = added, fSkipped = skipped, fFailed = failed;
            final boolean fAborted = aborted;
            runOnUiThread(() -> {
                if (activityDestroyed) return;
                batchLyricRunning = false;
                if (btnBatchLyrics != null) btnBatchLyrics.setText("全域補全");
                String summary = (fAborted ? "已中止" : "補全完了")
                        + " · 新增 " + fAdded + " · 跳過 " + fSkipped + " · 未命中 " + fFailed;
                if (batchLyricStatusView != null) batchLyricStatusView.setText(summary);
                Toast.makeText(MainActivity.this, summary, Toast.LENGTH_SHORT).show();
            });
        });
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

    private void scheduleSilentUpdateCheck() {
        AppUpdateManager.checkForUpdates(this, false, new AppUpdateManager.CheckCallback() {
            @Override public void onUpdateAvailable(AppUpdateManager.UpdateInfo info) {
                if (activityDestroyed) return;
                cachedUpdateInfo = info;
                refreshSettingsUpdateFooter();
            }
            @Override public void onNoUpdate(String currentVersion) {}
            @Override public void onError(String message) {}
        });
    }

    private void refreshSettingsUpdateFooter() {
        if (updateVerTitleView != null) {
            updateVerTitleView.setText("LCL Sound " + updateBaseVerName);
        }
        if (updateNewBadgeView != null) {
            updateNewBadgeView.setTextColor(Color.rgb(255, 191, 0));
            updateNewBadgeView.setVisibility(cachedUpdateInfo != null ? View.VISIBLE : View.GONE);
        }
        if (updateBadgeLabelView != null) {
            if (updateCheckingUi) {
                updateBadgeLabelView.setText(ZhConverter.tr("檢查版本中..."));
                updateBadgeLabelView.setTextColor(EvaThemeViews.COLOR_GREEN);
            } else if (cachedUpdateInfo != null && updateTrioArmed) {
                updateBadgeLabelView.setText(ZhConverter.tr("觸控更新 // " + cachedUpdateInfo.tagName));
                updateBadgeLabelView.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
            } else if (cachedUpdateInfo != null) {
                updateBadgeLabelView.setText(ZhConverter.tr("發現新版 // " + cachedUpdateInfo.tagName));
                updateBadgeLabelView.setTextColor(EvaThemeViews.COLOR_GREEN);
            } else {
                updateBadgeLabelView.setText("ICON ARCHIVE");
                updateBadgeLabelView.setTextColor(EvaThemeViews.COLOR_AMBER);
            }
        }
        if (updateBadgeImgView != null) {
            if (cachedUpdateInfo != null && updateTrioArmed && PlaybackPrefs.isAnimationsEnabled(this)) {
                if (updateBadgePulseAnimator == null) {
                    updateBadgePulseAnimator = android.animation.ObjectAnimator.ofFloat(updateBadgeImgView, "alpha", 1f, 0.58f);
                    updateBadgePulseAnimator.setDuration(680L);
                    updateBadgePulseAnimator.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                    updateBadgePulseAnimator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                }
                if (!updateBadgePulseAnimator.isRunning()) updateBadgePulseAnimator.start();
            } else {
                if (updateBadgePulseAnimator != null) {
                    updateBadgePulseAnimator.cancel();
                }
                updateBadgeImgView.setAlpha(1f);
            }
        }
    }

    private void handleTrioUpdateClick() {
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
        if (rootFrame == null || info == null) return;
        dismissEmergencyOverlay();

        boolean animOn = PlaybackPrefs.isAnimationsEnabled(this);
        final FrameLayout root = new FrameLayout(this);
        root.setClickable(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) v.performClick();
            return true;
        });

        EvaThemeViews.EvaEmergencyAlertBackdropView bg = new EvaThemeViews.EvaEmergencyAlertBackdropView(this, animOn);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));

        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(dp(20), dp(16), dp(20), dp(16));
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(238, 10, 4, 8), EvaThemeViews.COLOR_EMERGENCY_RED, dp(10),
                Math.max(2f, 1.8f * getResources().getDisplayMetrics().density), false));

        TextView secLine = new TextView(this);
        secLine.setText("SECURITY LEVEL: EEE   //   SYSTEM UPDATE");
        secLine.setTextColor(EvaThemeViews.COLOR_AMBER);
        secLine.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        secLine.setTextSize(10.5f);
        secLine.setGravity(Gravity.CENTER);
        card.addView(secLine, new LinearLayout.LayoutParams(-1, -2));

        TextView titleView = new TextView(this);
        titleView.setText(ZhConverter.tr("檢測到新版本 // " + info.tagName));
        titleView.setTextColor(Color.WHITE);
        titleView.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        titleView.setTextSize(17f);
        titleView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-1, -2);
        tLp.setMargins(0, dp(8), 0, dp(10));
        card.addView(titleView, tLp);

        View sep = new View(this);
        sep.setBackgroundColor(Color.argb(170, 236, 48, 56));
        LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        sepLp.setMargins(0, 0, 0, dp(12));
        card.addView(sep, sepLp);

        String flavorTag = BuildConfig.HAS_CAR_LITE_MODE ? "carLite" : "full";
        String sizeText = info.apkSizeBytes > 0 ? (" · " + AppUpdateManager.formatBytes(info.apkSizeBytes)) : "";
        String cleanNotes = "";
        if (info.releaseNotes != null && !info.releaseNotes.isEmpty()) {
            cleanNotes = info.releaseNotes
                    .replaceAll("(?m)^#{1,6}\\s*", "")
                    .replace("**", "")
                    .replace("`", "")
                    .trim();
        }
        final LinearLayout bodyContent = new LinearLayout(this);
        bodyContent.setOrientation(LinearLayout.VERTICAL);
        final TextView bodyHeader = new TextView(this);
        bodyHeader.setText(ZhConverter.tr(
                "當前：v" + BuildConfig.VERSION_NAME + "  →  新版：v" + info.versionName + " (" + flavorTag + ")" + sizeText
                + "\n覆蓋安裝將完整保留所有設定與歌單。"));
        bodyHeader.setTextColor(Color.rgb(236, 226, 232));
        bodyHeader.setTextSize(12f);
        bodyHeader.setLineSpacing(dp(2), 1f);
        bodyHeader.setGravity(Gravity.CENTER);
        bodyContent.addView(bodyHeader, new LinearLayout.LayoutParams(-1, -2));
        if (!cleanNotes.isEmpty()) {
            final TextView bodyView = new TextView(this);
            bodyView.setText(ZhConverter.tr(cleanNotes));
            bodyView.setTextColor(Color.rgb(218, 212, 228));
            bodyView.setTextSize(11.5f);
            bodyView.setLineSpacing(dp(3), 1f);
            bodyView.setGravity(Gravity.START);
            LinearLayout.LayoutParams nvLp = new LinearLayout.LayoutParams(-1, -2);
            nvLp.topMargin = dp(10);
            bodyContent.addView(bodyView, nvLp);
        }
        final ScrollView bodyScroll = new ScrollView(this);
        bodyScroll.setVerticalScrollBarEnabled(true);
        bodyScroll.addView(bodyContent, new ScrollView.LayoutParams(-1, -2));
        boolean isLandDlg = getResources().getDisplayMetrics().widthPixels > getResources().getDisplayMetrics().heightPixels;
        int maxBodyH = isLandDlg
                ? Math.max(dp(72), Math.round(getResources().getDisplayMetrics().heightPixels * 0.24f))
                : Math.min(dp(280), Math.round(getResources().getDisplayMetrics().heightPixels * 0.34f));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-1, maxBodyH);
        bLp.setMargins(0, 0, 0, dp(10));
        card.addView(bodyScroll, bLp);

        // Inline foreground download progress UI (hidden until download starts)
        final LinearLayout progWrap = new LinearLayout(this);
        progWrap.setOrientation(LinearLayout.VERTICAL);
        progWrap.setVisibility(View.GONE);
        final TextView progText = new TextView(this);
        progText.setTextColor(EvaThemeViews.COLOR_GREEN);
        progText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        progText.setTextSize(12f);
        progText.setGravity(Gravity.CENTER);
        progText.setPadding(0, 0, 0, dp(6));
        progWrap.addView(progText, new LinearLayout.LayoutParams(-1, -2));

        final android.widget.ProgressBar progBar = new android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        progBar.setMax(100);
        progBar.setProgress(0);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(-1, dp(10));
        pbLp.setMargins(0, 0, 0, dp(14));
        progWrap.addView(progBar, pbLp);
        card.addView(progWrap, new LinearLayout.LayoutParams(-1, -2));

        final LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);

        final boolean[] inBgMode = {false};
        final Button btnAbort = makeDrawerChamferButton(ZhConverter.tr("作戰中止"), false, v -> {
            if (AppUpdateManager.isDownloading()) {
                AppUpdateManager.cancelDownload();
            }
            dismissEmergencyOverlay();
        });
        btnAbort.setTextSize(12f);
        btnAbort.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(195, 22, 22, 28), Color.argb(190, 168, 174, 188), dp(6),
                Math.max(1.5f, 1.3f * getResources().getDisplayMetrics().density)));
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        aLp.setMargins(0, 0, dp(6), 0);
        actionRow.addView(btnAbort, aLp);

        final Button btnBg = makeDrawerChamferButton(ZhConverter.tr("後台下載"), false, null);
        btnBg.setTextSize(12f);
        btnBg.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(200, 26, 20, 42), EvaThemeViews.COLOR_AMBER, dp(6),
                Math.max(1.5f, 1.3f * getResources().getDisplayMetrics().density)));
        LinearLayout.LayoutParams bgLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        bgLp.setMargins(0, 0, dp(6), 0);
        actionRow.addView(btnBg, bgLp);

        final Button btnExec = new Button(this);
        btnExec.setText(ZhConverter.tr(info.apkUrl != null && !info.apkUrl.isEmpty() ? "立即更新" : "瀏覽器打開"));
        btnExec.setTextColor(Color.WHITE);
        btnExec.setTextSize(12f);
        btnExec.setTypeface(null, Typeface.BOLD);
        btnExec.setSingleLine(true);
        btnExec.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(230, 152, 20, 26), EvaThemeViews.COLOR_EMERGENCY_RED, dp(6),
                Math.max(1.5f, 1.5f * getResources().getDisplayMetrics().density)));
        actionRow.addView(btnExec, new LinearLayout.LayoutParams(0, dp(40), 1.1f));
        card.addView(actionRow, new LinearLayout.LayoutParams(-1, -2));

        final TextView browserLink = new TextView(this);
        browserLink.setText(ZhConverter.tr("無法直連？點此用瀏覽器開啟 Release 頁面"));
        browserLink.setTextColor(Color.argb(190, 180, 198, 224));
        browserLink.setTextSize(10.5f);
        browserLink.setGravity(Gravity.CENTER);
        browserLink.setPadding(dp(4), dp(10), dp(4), dp(2));
        browserLink.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(info.htmlUrl)));
            } catch (Throwable ignored) {}
            dismissEmergencyOverlay();
        });
        card.addView(browserLink, new LinearLayout.LayoutParams(-1, -2));

        final Runnable[] startDlHolder = new Runnable[1];
        startDlHolder[0] = () -> {
            if (info.apkUrl == null || info.apkUrl.isEmpty()) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(info.htmlUrl))); } catch (Throwable ignored) {}
                dismissEmergencyOverlay();
                return;
            }
            progWrap.setVisibility(View.VISIBLE);
            progText.setText(ZhConverter.tr("DOWNLOADING 0%"));
            btnExec.setEnabled(false);
            btnExec.setAlpha(0.45f);
            btnBg.setText(ZhConverter.tr("轉入後台"));
            btnAbort.setText(ZhConverter.tr("取消下載"));
            AppUpdateManager.startDownload(MainActivity.this, info, inBgMode[0], new AppUpdateManager.DownloadCallback() {
                @Override public void onProgress(int percent, long downloadedBytes, long totalBytes) {
                    if (activityDestroyed || inBgMode[0]) return;
                    progBar.setProgress(percent);
                    String sz = AppUpdateManager.formatBytes(downloadedBytes)
                            + (totalBytes > 0 ? " / " + AppUpdateManager.formatBytes(totalBytes) : "");
                    progText.setText("DOWNLOADING " + percent + "%  ·  " + sz);
                }
                @Override public void onCompleted(java.io.File apkFile) {
                    if (activityDestroyed) {
                        AppUpdateManager.launchInstaller(getApplicationContext(), apkFile);
                        return;
                    }
                    if (!inBgMode[0]) dismissEmergencyOverlay();
                    if (!AppUpdateManager.launchInstaller(MainActivity.this, apkFile)) {
                        Toast.makeText(MainActivity.this, ZhConverter.tr("無法拉起安裝器，請點擊通知或瀏覽器安裝"), Toast.LENGTH_LONG).show();
                    }
                }
                @Override public void onCancelled() {
                    if (activityDestroyed) return;
                    if (!inBgMode[0]) dismissEmergencyOverlay();
                    Toast.makeText(MainActivity.this, ZhConverter.tr("已取消更新下載"), Toast.LENGTH_SHORT).show();
                }
                @Override public void onError(String message) {
                    if (activityDestroyed) return;
                    if (!inBgMode[0]) {
                        progText.setText(ZhConverter.tr("下載失敗：" + message));
                        btnExec.setEnabled(true);
                        btnExec.setAlpha(1f);
                        btnExec.setText(ZhConverter.tr("重試下載"));
                    } else {
                        Toast.makeText(MainActivity.this, ZhConverter.tr("後台下載失敗：" + message), Toast.LENGTH_LONG).show();
                    }
                }
            });
        };

        btnExec.setOnClickListener(v -> startDlHolder[0].run());
        btnBg.setOnClickListener(v -> {
            if (info.apkUrl == null || info.apkUrl.isEmpty()) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(info.htmlUrl))); } catch (Throwable ignored) {}
                dismissEmergencyOverlay();
                return;
            }
            inBgMode[0] = true;
            if (!AppUpdateManager.isDownloading()) {
                startDlHolder[0].run();
            }
            dismissEmergencyOverlay();
            Toast.makeText(MainActivity.this, ZhConverter.tr("已轉入後台下載，完成後自動拉起安裝"), Toast.LENGTH_SHORT).show();
        });

        final FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(dp(336), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        root.addView(card, cLp);

        emergencyOverlay = root;
        emergencyCardView = card;
        emergencyBgView = bg;
        emgInsetT = PlaybackPrefs.isShowStatusBar(this) ? getStatusBarHeightFallback() : 0;
        emgInsetB = 0; emgInsetL = 0; emgInsetR = 0;
        bg.setSafeInsets(emgInsetT, emgInsetB, emgInsetL, emgInsetR);
        updateEmergencyCardLayout();
        rootFrame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        applySystemBarsPreference();
        root.bringToFront();
        root.requestFocus();
        if (Build.VERSION.SDK_INT >= 20) root.requestApplyInsets();
        root.post(this::updateEmergencyCardLayout);
    }

    private void showEvaEmergencyConfirmDialog(String codeLine, String targetTitle, String message,
                                               String confirmLabel, final Runnable onConfirm) {
        if (rootFrame == null) return;
        // Prevent duplicate stacked overlays on rapid taps
        dismissEmergencyOverlay();

        boolean animOn = PlaybackPrefs.isAnimationsEnabled(this);
        final FrameLayout root = new FrameLayout(this);
        root.setClickable(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
            }
            return true;
        });

        EvaThemeViews.EvaEmergencyAlertBackdropView bg = new EvaThemeViews.EvaEmergencyAlertBackdropView(this, animOn);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        root.setOnClickListener(v -> dismissEmergencyOverlay());

        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(dp(20), dp(16), dp(20), dp(16));
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(236, 10, 4, 8), EvaThemeViews.COLOR_EMERGENCY_RED, dp(10), Math.max(2f, 1.8f * getResources().getDisplayMetrics().density), false));

        TextView secLine = new TextView(this);
        secLine.setText("SECURITY LEVEL: EEE   //   " + codeLine);
        secLine.setTextColor(EvaThemeViews.COLOR_AMBER);
        secLine.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        secLine.setTextSize(10.5f);
        secLine.setGravity(Gravity.CENTER);
        card.addView(secLine, new LinearLayout.LayoutParams(-1, -2));

        TextView titleView = new TextView(this);
        titleView.setText("FINAL GATE // " + targetTitle);
        titleView.setTextColor(Color.WHITE);
        titleView.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        titleView.setTextSize(17f);
        titleView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-1, -2);
        tLp.setMargins(0, dp(8), 0, dp(10));
        card.addView(titleView, tLp);

        View sep = new View(this);
        sep.setBackgroundColor(Color.argb(170, 236, 48, 56));
        LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        sepLp.setMargins(0, 0, 0, dp(12));
        card.addView(sep, sepLp);

        TextView bodyView = new TextView(this);
        bodyView.setText(message);
        bodyView.setTextColor(Color.rgb(236, 226, 232));
        bodyView.setTextSize(13f);
        bodyView.setLineSpacing(dp(4), 1f);
        bodyView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-1, -2);
        bLp.setMargins(0, 0, 0, dp(16));
        card.addView(bodyView, bLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);

        Button btnAbort = makeDrawerChamferButton(PlaybackPrefs.isSimplifiedChinese(this) ? "作战中止" : "作戦中止", false, v -> dismissEmergencyOverlay());
        btnAbort.setTag(ZhConverter.TAG_NO_CONVERT);
        btnAbort.setTextSize(12.5f);
        btnAbort.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(195, 22, 22, 28), Color.argb(190, 168, 174, 188), dp(6), Math.max(1.5f, 1.3f * getResources().getDisplayMetrics().density)));
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        aLp.setMargins(0, 0, dp(8), 0);
        btnRow.addView(btnAbort, aLp);

        Button btnExec = new Button(this);
        btnExec.setText(confirmLabel);
        btnExec.setTextColor(Color.WHITE);
        btnExec.setTextSize(12.5f);
        btnExec.setTypeface(null, Typeface.BOLD);
        btnExec.setSingleLine(true);
        btnExec.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(230, 152, 20, 26), EvaThemeViews.COLOR_EMERGENCY_RED, dp(6), Math.max(1.5f, 1.5f * getResources().getDisplayMetrics().density)));
        btnExec.setOnClickListener(v -> {
            dismissEmergencyOverlay();
            if (onConfirm != null) onConfirm.run();
        });
        btnRow.addView(btnExec, new LinearLayout.LayoutParams(0, dp(40), 1f));
        card.addView(btnRow, new LinearLayout.LayoutParams(-1, -2));

        final FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(dp(320), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        root.addView(card, cLp);

        emergencyOverlay = root;
        emergencyCardView = card;
        emergencyBgView = bg;
        emgInsetT = PlaybackPrefs.isShowStatusBar(this) ? getStatusBarHeightFallback() : 0;
        emgInsetB = 0; emgInsetL = 0; emgInsetR = 0;
        bg.setSafeInsets(emgInsetT, emgInsetB, emgInsetL, emgInsetR);
        updateEmergencyCardLayout();

        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if ((r - l) != (or - ol) || (b - t) != (ob - ot)) {
                updateEmergencyCardLayout();
            }
        });
        if (Build.VERSION.SDK_INT >= 20) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                int it = insets.getSystemWindowInsetTop();
                int ib = insets.getSystemWindowInsetBottom();
                int il = insets.getSystemWindowInsetLeft();
                int ir = insets.getSystemWindowInsetRight();
                if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                    android.view.DisplayCutout dc = insets.getDisplayCutout();
                    it = Math.max(it, dc.getSafeInsetTop());
                    ib = Math.max(ib, dc.getSafeInsetBottom());
                    il = Math.max(il, dc.getSafeInsetLeft());
                    ir = Math.max(ir, dc.getSafeInsetRight());
                }
                if (it == 0 && PlaybackPrefs.isShowStatusBar(MainActivity.this)) {
                    it = getStatusBarHeightFallback();
                }
                emgInsetT = it; emgInsetB = ib; emgInsetL = il; emgInsetR = ir;
                bg.setSafeInsets(it, ib, il, ir);
                updateEmergencyCardLayout();
                return insets;
            });
        }

        if (animOn) {
            card.setAlpha(0f);
            card.setScaleX(0.92f);
            card.setScaleY(0.92f);
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(180L).setDuration(220L)
                    .setInterpolator(new OvershootInterpolator(1.1f)).start();
        }

        ZhConverter.applyToViewTree(root);
        rootFrame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        applySystemBarsPreference();
        root.bringToFront();
        root.requestFocus();
        if (Build.VERSION.SDK_INT >= 20) {
            root.requestApplyInsets();
        }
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
        Toast.makeText(this, ZhConverter.tr(willAdd ? "已封存至精選檔案" : "已移出精選檔案"), Toast.LENGTH_SHORT).show();
    }

    private void refreshFavoriteIndicators() {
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

    private void refreshFavoritesData() {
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
        LinearLayout box;
        TextView tv;
        TextView heart;
        if (convertView instanceof LinearLayout && ((LinearLayout) convertView).getChildCount() == 2) {
            box = (LinearLayout) convertView;
            tv = (TextView) box.getChildAt(0);
            heart = (TextView) box.getChildAt(1);
        } else {
            box = new LinearLayout(MainActivity.this);
            box.setOrientation(LinearLayout.HORIZONTAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            tv = new TextView(MainActivity.this);
            tv.setTextSize(14);
            tv.setPadding(dp(12), dp(11), dp(6), dp(11));
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
            heart = new TextView(MainActivity.this);
            heart.setTextSize(16);
            heart.setGravity(Gravity.CENTER);
            heart.setPadding(dp(10), dp(8), dp(12), dp(8));
            heart.setFocusable(false);
            heart.setFocusableInTouchMode(false);
            box.addView(heart, new LinearLayout.LayoutParams(-2, -2));
        }
        Integer dur = durationCacheMs.get(row.path);
        String durSuffix = (dur != null && dur > 0) ? ("  [" + formatMs(dur) + "]") : "";
        tv.setText(prefix + row.title + durSuffix);
        int rowAcc = getUnitAccentColor();
        tv.setTextColor(isCurrent ? rowAcc : Color.WHITE);
        tv.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
        if (isCurrent) {
            android.graphics.drawable.GradientDrawable bgFill = new android.graphics.drawable.GradientDrawable();
            bgFill.setColor(Color.argb(46, Color.red(rowAcc), Color.green(rowAcc), Color.blue(rowAcc)));
            android.graphics.drawable.GradientDrawable leftBar = new android.graphics.drawable.GradientDrawable();
            leftBar.setColor(Color.argb(235, Color.red(rowAcc), Color.green(rowAcc), Color.blue(rowAcc)));
            final int barW = dp(3);
            final int barPad = dp(4);
            final int barFill = Color.argb(46, Color.red(rowAcc), Color.green(rowAcc), Color.blue(rowAcc));
            final int barColor = Color.argb(235, Color.red(rowAcc), Color.green(rowAcc), Color.blue(rowAcc));
            box.setBackground(new Drawable() {
                private final android.graphics.Paint p = new android.graphics.Paint();
                @Override public void draw(android.graphics.Canvas c) {
                    android.graphics.Rect b = getBounds();
                    p.setColor(barFill);
                    c.drawRect(b, p);
                    p.setColor(barColor);
                    c.drawRect(b.left, b.top + barPad, b.left + barW, b.bottom - barPad, p);
                }
                @Override public void setAlpha(int a) { p.setAlpha(a); }
                @Override public void setColorFilter(android.graphics.ColorFilter cf) { p.setColorFilter(cf); }
                @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
            });
        } else {
            box.setBackgroundColor(Color.TRANSPARENT);
        }
        heart.setText(isFav ? "♥" : "♡");
        heart.setTextColor(isFav ? Color.rgb(255, 77, 106) : EvaThemeViews.COLOR_TEXT_MUTED);
        final String rowPath = row.path;
        heart.setOnClickListener(v -> toggleFavoritePath(rowPath));
        return box;
    }

    private class PlaylistAdapter extends BaseAdapter {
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

    private class FavAdapter extends BaseAdapter {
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
                    float y = ev.getRawY();
                    // Start zone: lower control dock band, avoiding bottom 28dp Android gesture bar
                    boolean inZone = y >= screenH - dp(210) && y <= screenH - dp(28);
                    settingsSwipeArmed = inZone;
                    settingsSwipeStartX = ev.getRawX();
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
        if (trackTitleView != null) trackTitleView.setSelected(true);
        if (trackSubView != null) trackSubView.setSelected(true);
        if (combatMiniTitleView != null) combatMiniTitleView.setSelected(true);
        refreshUiRuntimeFlags();
        boolean animOn = uiAnimationsEnabledCached;
        boolean playing = svcPlaying || PlaybackPrefs.getLastPlaying(this);
        if (eggQuoteView != null) eggQuoteView.setSelected(true);
        if (pendingResumeSpinRunnable != null) {
            uiHandler.removeCallbacks(pendingResumeSpinRunnable);
            pendingResumeSpinRunnable = null;
        }
        if (discView != null) {
            discView.resetRotationClock();
        }
        requestPlayerState(true);
        uiHandler.removeCallbacks(uiTicker);
        uiHandler.removeCallbacks(lyricDeleteHoldTask);
        final boolean resumeAnim = animOn;
        final boolean resumePlaying = playing;
        pendingResumeSpinRunnable = () -> {
            pendingResumeSpinRunnable = null;
            if (activityDestroyed) return;
            if (hudBg != null) hudBg.setAnimationsEnabled(resumeAnim);
            if (discView != null) discView.resetRotationClock();
            if (discAnimator != null) {
                if (resumePlaying && resumeAnim) {
                    if (!discAnimator.isStarted()) discAnimator.start();
                    else if (Build.VERSION.SDK_INT >= 19 && discAnimator.isPaused()) discAnimator.resume();
                } else if (Build.VERSION.SDK_INT >= 19 && discAnimator.isRunning()) {
                    discAnimator.pause();
                }
            }
            uiHandler.post(uiTicker);
        };
        uiHandler.postDelayed(pendingResumeSpinRunnable, 64L);
    }

    @Override protected void onPause() {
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
