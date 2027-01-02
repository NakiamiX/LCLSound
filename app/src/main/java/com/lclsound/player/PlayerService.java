package com.lclsound.player;

import com.lclsound.player.media.MediaTransportActions;
import com.lclsound.player.player.PlaybackStateMachine;
import com.lclsound.player.player.WakeLockController;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.LoudnessEnhancer;
import com.lclsound.player.audio.EqPresetCurve;
import com.lclsound.player.audio.ReplayGainParser;
import com.lclsound.player.audio.ReplayGainTagReader;
import com.lclsound.player.audio.TransitionEnvelope;
import android.media.RemoteControlClient;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.view.KeyEvent;
import android.os.Process;
import android.widget.RemoteViews;
import android.util.Log;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class PlayerService extends Service implements AudioManager.OnAudioFocusChangeListener {
    public static final String ACTION_PLAY = MediaTransportActions.ACTION_PLAY;
    public static final String ACTION_TOGGLE = MediaTransportActions.ACTION_TOGGLE;
    public static final String ACTION_NEXT = MediaTransportActions.ACTION_NEXT;
    public static final String ACTION_PREV = MediaTransportActions.ACTION_PREV;
    public static final String ACTION_PLAY_ONLY = MediaTransportActions.ACTION_PLAY_ONLY;
    public static final String ACTION_PAUSE_ONLY = MediaTransportActions.ACTION_PAUSE_ONLY;
    public static final String ACTION_AUTO_RESUME = MediaTransportActions.ACTION_AUTO_RESUME;
    public static final String ACTION_SEEK = MediaTransportActions.ACTION_SEEK;
    public static final String ACTION_CYCLE_MODE = MediaTransportActions.ACTION_CYCLE_MODE;
    public static final String ACTION_SLEEP_STATE = MediaTransportActions.ACTION_SLEEP_STATE;
    public static final String ACTION_APPEND_QUEUE = MediaTransportActions.ACTION_APPEND_QUEUE;
    public static final String ACTION_PLAY_QUEUE_INDEX = MediaTransportActions.ACTION_PLAY_QUEUE_INDEX;
    public static final String ACTION_PLAY_LIST = MediaTransportActions.ACTION_PLAY_LIST;
    public static final String ACTION_PLAY_TEMP_LIST = MediaTransportActions.ACTION_PLAY_TEMP_LIST;
    public static final String ACTION_REMOVE_QUEUE_INDEX = MediaTransportActions.ACTION_REMOVE_QUEUE_INDEX;
    public static final String ACTION_CLEAR_QUEUE = MediaTransportActions.ACTION_CLEAR_QUEUE;
    public static final String ACTION_TOGGLE_FAV = MediaTransportActions.ACTION_TOGGLE_FAV;
    public static final String ACTION_CLEAR_FAVS = MediaTransportActions.ACTION_CLEAR_FAVS;
    public static final String ACTION_STOP_EXIT = MediaTransportActions.ACTION_STOP_EXIT;
    public static final String ACTION_REQUEST_STATE = MediaTransportActions.ACTION_REQUEST_STATE;
    public static final String ACTION_REFRESH_AUDIO_FX = "com.lclsound.player.ACTION_REFRESH_AUDIO_FX";
    public static final String ACTION_SET_SLEEP_TIMER = MediaTransportActions.ACTION_SET_SLEEP_TIMER;
    public static final String ACTION_SET_COVER_OVERRIDE = MediaTransportActions.ACTION_SET_COVER_OVERRIDE;
    public static final String EXTRA_COVER_PATH = "cover_path";
    public static final String EXTRA_COVER_MODE = "cover_mode";
    public static final String EXTRA_COVER_PRESET_IDX = "cover_preset_idx";
    public static final int SLEEP_OFF = 0;
    public static final int SLEEP_15M = 1;
    public static final int SLEEP_30M = 2;
    public static final int SLEEP_60M = 3;
    public static final int SLEEP_END_OF_TRACK = 4;
    public static final String ACTION_STATE = MediaTransportActions.ACTION_STATE;
    public static final String ACTION_QUEUE_RESULT = MediaTransportActions.ACTION_QUEUE_RESULT;
    public static final String ACTION_TRACK_ERROR = MediaTransportActions.ACTION_TRACK_ERROR;

    public static final int MODE_LOOP_ALL = 0;
    public static final int MODE_SHUFFLE = 1;
    public static final int MODE_REPEAT_ONE = 2;

    private final IBinder binder = new LocalBinder();
    private final Random random = new Random();
    private final Handler saveHandler = new Handler(android.os.Looper.getMainLooper());
    private final java.util.concurrent.ExecutorService metaExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "lcl-svc-meta");
                t.setPriority(Thread.MIN_PRIORITY + 1);
                return t;
            });
    private final java.util.concurrent.atomic.AtomicInteger metaLoadSeq =
            new java.util.concurrent.atomic.AtomicInteger(0);
    private PlaybackHistoryStore historyStore;
    private int sleepMode = SLEEP_OFF;
    private long sleepDeadlineElapsedMs = 0L;
    private boolean sleepFadeActive = false;
    private int sleepFadeStep = 0;
    private static final int SLEEP_FADE_STEPS = 20;
    private static final long SLEEP_FADE_INTERVAL_MS = 250L; // 20 * 250ms = 5s
    private String listenTrackedPath = "";
    private long listenAccumulatedMs = 0L;
    private long listenLastTickElapsedMs = 0L;
    private boolean listenRecordedForCurrent = false;
    private boolean playbackTickersActive = false;

    private final Runnable sleepTickRunnable = new Runnable() {
        @Override public void run() {
            if (sleepMode == SLEEP_OFF || sleepMode == SLEEP_END_OF_TRACK || sleepFadeActive) return;
            long rem = sleepDeadlineElapsedMs - android.os.SystemClock.elapsedRealtime();
            if (rem <= 5000L) {
                beginSleepShutdownFade();
                return;
            }
            sendSleepState();
            saveHandler.postDelayed(this, Math.min(1000L, Math.max(200L, rem - 5000L)));
        }
    };

    private final Runnable sleepFadeRunnable = new Runnable() {
        @Override public void run() {
            if (!sleepFadeActive) return;
            sleepFadeStep++;
            float frac = Math.max(0f, 1f - (sleepFadeStep / (float) SLEEP_FADE_STEPS));
            if (player != null) {
                try { player.setVolume(frac, frac); } catch (Throwable ignored) {}
            }
            if (sleepFadeStep >= SLEEP_FADE_STEPS) {
                executeSleepShutdown();
                return;
            }
            if (sleepFadeStep == 1 || (sleepFadeStep % 4) == 0) {
                sendSleepState();
            }
            saveHandler.postDelayed(this, SLEEP_FADE_INTERVAL_MS);
        }
    };

    private final Runnable listenTrackerRunnable = new Runnable() {
        @Override public void run() {
            if (player != null && prepared && player.isPlaying()) {
                checkQualifiedListen();
                saveHandler.postDelayed(this, 2000L);
            }
        }
    };

    private MediaPlayer player;
    private MediaPlayer nextPlayer;
    private boolean nextPrepared = false;
    private int nextIndex = -1;
    private String nextPath = "";
    private float currentTrackVolume = 1.0f;
    private float nextTrackVolume = 1.0f;
    private boolean crossfadeActive = false;
    private long crossfadeStartElapsedMs = 0L;
    private int crossfadeDurationMs = 0;
    private LoudnessEnhancer loudnessEnhancer;
    private Equalizer eqEffect;
    private BassBoost bassBoostEffect;
    private int audioFxSessionId = -1;
    private final java.util.LinkedHashMap<String, ReplayGainParser.GainResult> replayGainCache =
            new java.util.LinkedHashMap<String, ReplayGainParser.GainResult>(64, 0.75f, true) {
                @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, ReplayGainParser.GainResult> eldest) {
                    return size() > 128;
                }
            };
    private final Runnable transitionMonitorRunnable = new Runnable() {
        @Override public void run() {
            if (player == null || !prepared) return;
            try {
                if (!player.isPlaying()) return;
            } catch (IllegalStateException ignored) {
                return;
            }
            int cfSec = PlaybackPrefs.getCrossfadeSeconds(PlayerService.this);
            boolean gapless = PlaybackPrefs.isGaplessEnabled(PlayerService.this);
            if (!gapless || cfSec <= 0 || playMode == MODE_REPEAT_ONE || sleepMode == SLEEP_END_OF_TRACK) {
                if (crossfadeActive) cancelNextPlayer();
                return;
            }
            int dur = 0;
            int pos = 0;
            try {
                dur = player.getDuration();
                pos = player.getCurrentPosition();
            } catch (IllegalStateException ignored) {
                return;
            }
            int cfMs = cfSec * 1000;
            if (dur > cfMs + 1500) {
                int remaining = dur - pos;
                if (remaining <= cfMs + 2500 && nextPlayer == null) {
                    prepareNextPlayerIfNeeded();
                }
                if (nextPrepared && nextPlayer != null && remaining <= cfMs) {
                    if (!crossfadeActive) {
                        crossfadeActive = true;
                        crossfadeDurationMs = Math.max(1000, remaining);
                        crossfadeStartElapsedMs = android.os.SystemClock.elapsedRealtime();
                        try {
                            nextPlayer.setVolume(0f, 0f);
                            nextPlayer.start();
                        } catch (IllegalStateException e) {
                            logEvent("crossfade start err=" + e.getMessage());
                            cancelNextPlayer();
                            return;
                        }
                    }
                    long elapsed = android.os.SystemClock.elapsedRealtime() - crossfadeStartElapsedMs;
                    float t = TransitionEnvelope.clampProgress(elapsed / (float) crossfadeDurationMs);
                    float outVol = TransitionEnvelope.outgoingVolume(t, currentTrackVolume);
                    float inVol = TransitionEnvelope.incomingVolume(t, nextTrackVolume);
                    try { player.setVolume(outVol, outVol); } catch (Exception ignored) {}
                    try { nextPlayer.setVolume(inVol, inVol); } catch (Exception ignored) {}
                    if (t >= 1.0f) {
                        promoteNextPlayer(false);
                        return;
                    }
                }
            }
            saveHandler.postDelayed(this, 64L);
        }
    };
    private ArrayList<String> paths = new ArrayList<>();
    private String lastStartedPath = "";
    private int trackRepeatCount = 0;
    private int trackStartSeq = 0;
    private int queueSwitchSeq = 0;
    private int lastQueueSignature = 0;
    private ArrayList<String> savedMainQueue = new ArrayList<>();
    private int savedMainQueueIndex = 0;
    private boolean playingTempList = false;
    private String activeQueueSource = "";
    private int index = -1;
    private int playMode = MODE_LOOP_ALL;
    private final ArrayList<Integer> shuffleOrder = new ArrayList<>();
    private int shuffleCursor = -1;
    private int shuffleQueueSnapshotSize = -1;
    private int pendingNextCycleFirst = -1;
    private static final int MAX_PLAY_HISTORY = 64;
    private final java.util.ArrayDeque<Integer> playHistory = new java.util.ArrayDeque<>();
    private int pendingSeekMs = 0;
    private int consecutiveErrors = 0;
    private float curVolume = 1.0f;
    private float fadeTargetVol = 1.0f;
    private Runnable fadeEndAction = null;
    private final Runnable fadeStepRunnable = new Runnable() {
        @Override public void run() {
            if (player == null) {
                fadeEndAction = null;
                return;
            }
            float diff = fadeTargetVol - curVolume;
            if (Math.abs(diff) <= 0.14f) {
                curVolume = fadeTargetVol;
                try { player.setVolume(curVolume, curVolume); } catch (Exception ignored) {}
                Runnable end = fadeEndAction;
                fadeEndAction = null;
                if (end != null) end.run();
            } else {
                curVolume += diff > 0 ? 0.16f : -0.16f;
                curVolume = Math.max(0f, Math.min(1f, curVolume));
                try { player.setVolume(curVolume, curVolume); } catch (Exception ignored) {}
                saveHandler.postDelayed(this, 32);
            }
        }
    };
    private static final int MP_IDLE = 0;
    private static final int MP_PREPARING = 1;
    private static final int MP_PREPARED = 2;
    private static final int MP_STARTED = 3;
    private static final int MP_PAUSED = 4;
    private static final int MP_ERROR = 5;

    private static final long[] MOUNT_RETRY_DELAYS_MS = {1500L, 2000L, 3000L, 4000L, 5000L}; // 15.5s total
    private static final long AUTO_RESUME_COOLDOWN_MS = 5000L;
    private static final long BRING_FRONT_COOLDOWN_MS = 5000L;
    private static final long BRING_FRONT_DELAY_MS = 1500L;
    private static final long FOCUS_LOSS_AUTO_RESUME_WINDOW_MS = 180_000L;
    private static final long CAR_FOCUS_PROBE_INTERVAL_MS = 1500L;
    private long lastPermFocusLossElapsedMs = 0L;
    private boolean permFocusLossWasPlaying = false;
    private boolean wasUiFrontBeforeFocusLoss = false;
    private Runnable carFocusProbeRunnable = null;
    private long carFocusProbeStartElapsedMs = 0L;
    private int carFocusProbeTicks = 0;
    private boolean carFocusSawInterruptApp = false;

    private int mpState = MP_IDLE;
    private int playerGeneration = 0;
    private boolean userPaused = false;
    private boolean focusPaused = false;
    private boolean prepared = false;
    private boolean resuming = false;
    private int mountRetryCount = 0;
    private Runnable errorSkipRunnable = null;
    private Runnable mountRetryRunnable = null;
    private AudioManager audioManager;
    private Object audioFocusRequest;
    private static final int AUDIOFOCUS_REQUEST_DELAYED_COMPAT = 2;
    private String currentTitle = "待命 · 無信號";
    private String currentArtist = "LCL Sound";
    private String currentAlbum = "";
    private String currentPath = "";
    private Bitmap currentCover = null;
    private Bitmap defaultCoverFallback = null;
    private String loadedMetaPath = "";
    private String lastStatusText = "STANDBY";
    private static final String TAG = "LCLSoundSvc";
    private static final long MAX_LOG_BYTES = 32L * 1024L;
    private BroadcastReceiver storageReceiver;
    private BroadcastReceiver dynamicMediaButtonReceiver;
    private BroadcastReceiver audioBecomingNoisyReceiver;
    private BroadcastReceiver screenWakeReceiver;
    private long lastAutoResumeElapsedMs = -AUTO_RESUME_COOLDOWN_MS;
    private long lastBringFrontElapsedMs = -BRING_FRONT_COOLDOWN_MS;
    private Runnable bringFrontRunnable = null;
    private long lastMediaKeyTimeMs = 0L;
    private int lastMediaKeyCode = -1;
    private MediaSession mediaSession;
    @SuppressWarnings("deprecation")
    private RemoteControlClient legacyRcc;
    private ComponentName mediaButtonComponent;
    private boolean pendingPlay = false;
    private WakeLockController wakeLockController;
    private final PlaybackStateMachine stateMachine = new PlaybackStateMachine();

    private final Runnable progressSaver = new Runnable() {
        @Override public void run() {
            if (player != null && prepared && player.isPlaying()) {
                if (!currentPath.isEmpty()) {
                    PlaybackPrefs.savePlayback(PlayerService.this, currentPath, getCurrentPosition());
                }
                saveHandler.postDelayed(this, 3000);
            }
        }
    };

    /** Starts the two playback-only periodic tasks exactly once per active playback interval. */
    private void startPlaybackTickers() {
        if (player == null || !prepared || !player.isPlaying()) {
            stopPlaybackTickers();
            return;
        }
        saveHandler.removeCallbacks(progressSaver);
        saveHandler.removeCallbacks(listenTrackerRunnable);
        if (!playbackTickersActive) {
            // Exclude paused/idle wall time from the qualified-listen accumulator.
            listenLastTickElapsedMs = android.os.SystemClock.elapsedRealtime();
        }
        playbackTickersActive = true;
        saveHandler.postDelayed(progressSaver, 3000L);
        saveHandler.postDelayed(listenTrackerRunnable, 2000L);
        saveHandler.removeCallbacks(transitionMonitorRunnable);
        if (PlaybackPrefs.isGaplessEnabled(this) && PlaybackPrefs.getCrossfadeSeconds(this) > 0) {
            saveHandler.postDelayed(transitionMonitorRunnable, 250L);
        }
    }

    /** Stops playback-only periodic work and resets the listen timer baseline. */
    private void stopPlaybackTickers() {
        saveHandler.removeCallbacks(progressSaver);
        saveHandler.removeCallbacks(listenTrackerRunnable);
        saveHandler.removeCallbacks(transitionMonitorRunnable);
        playbackTickersActive = false;
        listenLastTickElapsedMs = android.os.SystemClock.elapsedRealtime();
    }


    public class LocalBinder extends Binder {
        public PlayerService getService() { return PlayerService.this; }
    }

    @Override public void onCreate() {
        super.onCreate();
        historyStore = new PlaybackHistoryStore(this);
        // 1. Immediately promote to foreground before any heavy init
        createNotification("MAGI 引擎啟動中");
        logEvent("onCreate pid=" + Process.myPid());

        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        wakeLockController = new WakeLockController(this, "LCLSound:PlaybackWakeLock");
        playMode = PlaybackPrefs.getPlayMode(this);
        if (playMode < MODE_LOOP_ALL || playMode > MODE_REPEAT_ONE) playMode = MODE_LOOP_ALL;
        userPaused = PlaybackPrefs.isUserPaused(this);
        ArrayList<String> initialMainQueue = PlaybackPrefs.getSavedQueue(this);
        int initialMainIdx = PlaybackPrefs.getSavedQueueIndex(this);
        savedMainQueue = new ArrayList<>(initialMainQueue);
        savedMainQueueIndex = initialMainQueue.isEmpty() ? 0 : Math.max(0, Math.min(initialMainIdx, initialMainQueue.size() - 1));
        String activeSource = PlaybackPrefs.getActiveQueueSource(this);
        ArrayList<String> activeTemp = !"main".equals(activeSource) ? PlaybackPrefs.getActiveTempQueue(this) : new ArrayList<>();
        if (!activeTemp.isEmpty()) {
            playingTempList = true;
            activeQueueSource = (activeSource == null || "main".equals(activeSource)) ? "" : activeSource;
            paths = new ArrayList<>(activeTemp);
            int savedIdx = PlaybackPrefs.getActiveTempQueueIndex(this);
            index = Math.max(0, Math.min(savedIdx, paths.size() - 1));
        } else if (!initialMainQueue.isEmpty()) {
            playingTempList = false;
            paths = new ArrayList<>(initialMainQueue);
            index = savedMainQueueIndex;
        }
        if (!paths.isEmpty()) {
            String lastP = PlaybackPrefs.getLastPath(this);
            if (lastP != null && !lastP.isEmpty()) {
                int match = paths.indexOf(lastP);
                if (match >= 0) index = match;
                currentPath = lastP;
            }
        }

        storageReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (intent == null) return;
                String event = intent.getStringExtra("event");
                String mountPath = intent.getStringExtra("path");
                logEvent("storageReceiver event=" + event + " mountPath=" + mountPath + " currentPath=" + currentPath);
                if (Intent.ACTION_MEDIA_REMOVED.equals(event)
                        || Intent.ACTION_MEDIA_UNMOUNTED.equals(event)) {
                    cancelMountRetry();
                    boolean affected = !currentPath.isEmpty()
                            && (PlaybackPrefs.isPathUnderMount(currentPath, mountPath)
                            || !new File(currentPath).isFile());
                    if (affected) {
                        PlaybackPrefs.savePlaybackSync(PlayerService.this, currentPath, getCurrentPosition());
                        persistMainQueueIfPresent();
                        releasePlayer();
                        // Keep mediaSession alive so buttons continue working after USB re-insert
                        update("外部儲存斷開 · 路徑失效");
                    } else {
                        sendState();
                    }
                } else if (Intent.ACTION_MEDIA_MOUNTED.equals(event)) {
                    scheduleMountResume(mountPath);
                }
            }
        };
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(storageReceiver,
                        new IntentFilter(MediaMountReceiver.ACTION_STORAGE_CHANGED),
                        Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(storageReceiver,
                        new IntentFilter(MediaMountReceiver.ACTION_STORAGE_CHANGED));
            }
        } catch (Exception e) {
            logEvent("registerReceiver failed err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
        }
        registerDynamicMediaButtonReceiver();
        registerAudioBecomingNoisyReceiver();
        syncScreenWakeReceiverRegistration();
        initMediaSession();
        createNotification("MAGI 系統就緒");
        logEvent("onCreate complete pid=" + Process.myPid());
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String actionName = (intent != null && intent.getAction() != null) ? intent.getAction() : "null";
        logEvent("onStartCommand action=" + actionName + " flags=" + flags + " startId=" + startId + " pid=" + Process.myPid());
        if (intent == null) {
            boolean autoResume = PlaybackPrefs.isAutoResume(this);
            boolean paused = PlaybackPrefs.isUserPaused(this);
            logEvent("START_STICKY null intent autoResume=" + autoResume + " userPaused=" + paused + " mpState=" + mpState);
            if (autoResume && !paused && player == null && !resuming) {
                dispatchAutoResume("sticky_null_intent", false, true);
            } else {
                sendState(true);
            }
            return START_STICKY;
        }
        {
            String action = intent.getAction();
            syncScreenWakeReceiverRegistration();
            if (ACTION_SET_COVER_OVERRIDE.equals(action)) {
                final String ovPath = intent.getStringExtra(EXTRA_COVER_PATH);
                final boolean hasOvMode = intent.hasExtra(EXTRA_COVER_MODE);
                final int requestedOvMode = intent.getIntExtra(
                        EXTRA_COVER_MODE, PlaybackPrefs.COVER_MODE_EGG);
                final int ovIdx = intent.getIntExtra(EXTRA_COVER_PRESET_IDX, -1);
                try {
                    metaExecutor.execute(() -> {
                        // If older callers omit the mode, keep the SQLite read off the service main thread.
                        final int ovMode = hasOvMode ? requestedOvMode
                                : PlaybackPrefs.getCoverDisplayMode(PlayerService.this);
                        PlaybackPrefs.setCoverDisplayMode(PlayerService.this, ovMode);
                        final boolean changed = MetadataHelper.applySessionPresetOverride(
                                PlayerService.this, ovPath, ovMode, ovIdx);
                        if (changed && ovPath != null) {
                            saveHandler.post(() -> {
                                if (ovPath.equals(currentPath)) {
                                    loadedMetaPath = "";
                                    loadTrackMetaAsync(ovPath);
                                }
                            });
                        }
                    });
                } catch (java.util.concurrent.RejectedExecutionException e) {
                    logEvent("cover override rejected after service shutdown");
                }
            } else if (ACTION_PLAY.equals(action)) {
                ArrayList<String> list = intent.getStringArrayListExtra("paths");
                int selected = intent.getIntExtra("index", 0);
                long reqId = intent.getLongExtra("reqId", 0L);
                if (list != null && !list.isEmpty()) {
                    playList(list, selected);
                    if (reqId > 0L) {
                        sendQueueResult(reqId, "play", paths != null && !paths.isEmpty(),
                                paths != null ? paths.size() : 0,
                                paths != null ? paths.size() : 0,
                                "");
                    }
                } else if (reqId > 0L) {
                    sendQueueResult(reqId, "play", false, 0, paths != null ? paths.size() : 0, "空序列");
                }
            } else if (ACTION_TOGGLE.equals(action)) {
                String src = intent.getStringExtra("source");
                if ("mbr".equals(src) && shouldSkipDuplicateMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, src)) {
                    return START_STICKY;
                }
                toggle();
            } else if (ACTION_NEXT.equals(action)) {
                String src = intent.getStringExtra("source");
                if (src != null) logEvent("mediaKey NEXT src=" + src);
                if ("mbr".equals(src) && shouldSkipDuplicateMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, src)) {
                    return START_STICKY;
                }
                next();
            } else if (ACTION_PREV.equals(action)) {
                String src = intent.getStringExtra("source");
                if (src != null) logEvent("mediaKey PREV src=" + src);
                if ("mbr".equals(src) && shouldSkipDuplicateMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, src)) {
                    return START_STICKY;
                }
                previous();
            } else if (ACTION_TOGGLE_FAV.equals(action)) {
                String targetPath = intent.getStringExtra("path");
                if (targetPath == null || targetPath.isEmpty()) targetPath = currentPath;
                if (targetPath != null && !targetPath.isEmpty()) {
                    PlaybackPrefs.toggleFavorite(this, targetPath);
                    if (targetPath.equals(currentPath)) {
                        createNotification(isPlaying() ? "同調輸出中" : "輸出掛起");
                    }
                    sendState(true);
                }
            } else if (ACTION_CLEAR_FAVS.equals(action)) {
                PlaybackPrefs.clearFavorites(this);
                if (currentPath != null && !currentPath.isEmpty()) {
                    createNotification(isPlaying() ? "同調輸出中" : "輸出掛起");
                }
                sendState(true);
            } else if (ACTION_STOP_EXIT.equals(action)) {
                cancelSleepTimer(false);
                pendingPlay = false;
                userPaused = true;
                focusPaused = false;
                PlaybackPrefs.setUserPaused(this, true);
                cancelFade();
                if (player != null) {
                    try {
                        PlaybackPrefs.savePlaybackSync(this, currentPath, getCurrentPosition());
                        if (player.isPlaying()) player.pause();
                    } catch (Throwable ignored) {}
                }
                stopPlaybackTickers();
                releaseWakeLock();
                releasePlayer();
                mpState = MP_PAUSED;
                sendState(true);
                stopForeground(true);
                stopSelf(startId);
                return START_NOT_STICKY;
            } else if (ACTION_PLAY_ONLY.equals(action)) {
                String src = intent.getStringExtra("source");
                if ("mbr".equals(src) && shouldSkipDuplicateMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY, src)) {
                    return START_STICKY;
                }
                playByUser("action_play_only");
            } else if (ACTION_PAUSE_ONLY.equals(action)) {
                String src = intent.getStringExtra("source");
                if ("mbr".equals(src) && shouldSkipDuplicateMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE, src)) {
                    return START_STICKY;
                }
                pauseByUser("action_pause_only");
            } else if (ACTION_AUTO_RESUME.equals(action)) {
                String reason = intent.getStringExtra("resumeReason");
                if (reason == null || reason.isEmpty()) reason = "action_auto_resume";
                boolean autoResume = PlaybackPrefs.isAutoResume(this);
                boolean persistedPaused = PlaybackPrefs.isUserPaused(this);
                if (autoResume && !persistedPaused && !userPaused && player == null) {
                    if ("media_mounted".equals(reason)) {
                        scheduleMountResume(intent.getStringExtra("mountPath"));
                    } else {
                        dispatchAutoResume(reason, "boot_completed".equals(reason), true);
                    }
                } else if (autoResume && !persistedPaused && !userPaused
                        && player != null && prepared && !isPlaying()
                        && (focusPaused || permFocusLossWasPlaying)) {
                    logEvent("ACTION_AUTO_RESUME reclaiming focus for paused player reason=" + reason);
                    requestFocusAndStart();
                    sendState(true);
                } else {
                    logEvent("skip ACTION_AUTO_RESUME reason=" + reason
                            + " autoResume=" + autoResume + " userPaused=" + (userPaused || persistedPaused)
                            + " hasPlayer=" + (player != null));
                    sendState(true);
                }
            } else if (ACTION_SEEK.equals(action)) {
                seekTo(intent.getIntExtra("posMs", 0));
            } else if (ACTION_CYCLE_MODE.equals(action)) {
                cyclePlayMode();
            } else if (ACTION_APPEND_QUEUE.equals(action)) {
                ArrayList<String> extra = intent.getStringArrayListExtra("paths");
                long reqId = intent.getLongExtra("reqId", 0L);
                restoreMainQueueIfNeeded();
                int added = appendToQueue(extra);
                sendState(true);
                if (reqId > 0L) {
                    sendQueueResult(reqId, "append", true, added,
                            paths != null ? paths.size() : 0, "");
                }
            } else if (ACTION_PLAY_LIST.equals(action)) {
                ArrayList<String> list = intent.getStringArrayListExtra("paths");
                int selected = intent.getIntExtra("index", 0);
                if (list != null && !list.isEmpty()) {
                    playList(list, selected);
                }
            } else if (ACTION_PLAY_TEMP_LIST.equals(action)) {
                ArrayList<String> list = intent.getStringArrayListExtra("paths");
                int selected = intent.getIntExtra("index", 0);
                String source = intent.getStringExtra("source");
                if (list != null && !list.isEmpty()) {
                    playTempList(list, selected, source);
                }
            } else if (ACTION_PLAY_QUEUE_INDEX.equals(action)) {
                restoreMainQueueIfNeeded();
                playAtQueueIndex(intent.getIntExtra("index", -1));
            } else if (ACTION_REMOVE_QUEUE_INDEX.equals(action)) {
                restoreMainQueueIfNeeded();
                removeFromQueue(intent.getIntExtra("index", -1));
                sendState(true);
            } else if (ACTION_CLEAR_QUEUE.equals(action)) {
                restoreMainQueueIfNeeded();
                clearQueue();
                sendState(true);
            } else if (ACTION_SET_SLEEP_TIMER.equals(action)) {
                int mode = intent.getIntExtra("mode", SLEEP_OFF);
                setSleepTimerMode(mode);
            } else if (ACTION_REFRESH_AUDIO_FX.equals(action)) {
                if (player != null && prepared) {
                    applyTrackLoudness(player, currentPath, true);
                    try { player.setVolume(currentTrackVolume, currentTrackVolume); } catch (Throwable ignored) {}
                    curVolume = currentTrackVolume;
                }
            } else if (ACTION_REQUEST_STATE.equals(action)) {
                boolean wantQueue = intent.getBooleanExtra("includeQueue", false);
                boolean fromFg = intent.getBooleanExtra("fromForeground", false);
                if (fromFg && !userPaused && !PlaybackPrefs.isUserPaused(this)) {
                    if (isPlaying()) {
                        int focus = requestAudioFocusCompat();
                        if (focus == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                            claimMediaButtonOwnership();
                            if (player != null && prepared) {
                                float targetVol = currentTrackVolume > 0f ? currentTrackVolume : 1.0f;
                                curVolume = targetVol;
                                try { player.setVolume(targetVol, targetVol); } catch (Throwable ignored) {}
                            }
                        } else {
                            logEvent("ACTION_REQUEST_STATE(fg) focus not granted result=" + focus);
                        }
                    } else if (player != null && prepared && (focusPaused || permFocusLossWasPlaying)) {
                        logEvent("ACTION_REQUEST_STATE(fg) reclaiming focus for paused player");
                        requestFocusAndStart();
                    }
                }
                sendState(wantQueue);
            }
        }
        return START_STICKY;
    }

    private void sendQueueResult(long reqId, String op, boolean ok, int addedCount,
                                 int queueSize, String message) {
        try {
            Intent r = new Intent(ACTION_QUEUE_RESULT);
            r.setPackage(getPackageName());
            r.putExtra("reqId", reqId);
            r.putExtra("op", op == null ? "" : op);
            r.putExtra("ok", ok);
            r.putExtra("addedCount", Math.max(0, addedCount));
            r.putExtra("queueSize", Math.max(0, queueSize));
            r.putExtra("message", message == null ? "" : message);
            sendBroadcast(r);
        } catch (Throwable ignored) {}
    }

    private void setSleepTimerMode(int mode) {
        cancelSleepTimer(false);
        sleepMode = mode;
        if (mode == SLEEP_15M) {
            sleepDeadlineElapsedMs = android.os.SystemClock.elapsedRealtime() + 15L * 60_000L;
            saveHandler.post(sleepTickRunnable);
        } else if (mode == SLEEP_30M) {
            sleepDeadlineElapsedMs = android.os.SystemClock.elapsedRealtime() + 30L * 60_000L;
            saveHandler.post(sleepTickRunnable);
        } else if (mode == SLEEP_60M) {
            sleepDeadlineElapsedMs = android.os.SystemClock.elapsedRealtime() + 60L * 60_000L;
            saveHandler.post(sleepTickRunnable);
        } else if (mode == SLEEP_END_OF_TRACK) {
            sleepDeadlineElapsedMs = 0L;
        } else {
            sleepMode = SLEEP_OFF;
            sleepDeadlineElapsedMs = 0L;
        }
        sendState(false);
    }

    private void cancelSleepTimer(boolean restoreVolume) {
        saveHandler.removeCallbacks(sleepTickRunnable);
        saveHandler.removeCallbacks(sleepFadeRunnable);
        boolean wasFading = sleepFadeActive;
        sleepFadeActive = false;
        sleepFadeStep = 0;
        sleepMode = SLEEP_OFF;
        sleepDeadlineElapsedMs = 0L;
        if ((restoreVolume || wasFading) && player != null) {
            try { player.setVolume(1f, 1f); } catch (Throwable ignored) {}
        }
    }

    private void beginSleepShutdownFade() {
        if (sleepFadeActive) return;
        cancelFade();
        sleepFadeActive = true;
        sleepFadeStep = 0;
        saveHandler.removeCallbacks(sleepTickRunnable);
        saveHandler.removeCallbacks(sleepFadeRunnable);
        saveHandler.post(sleepFadeRunnable);
    }

    private void executeSleepShutdown() {
        sleepFadeActive = false;
        sleepMode = SLEEP_OFF;
        sleepDeadlineElapsedMs = 0L;
        userPaused = true;
        focusPaused = false;
        PlaybackPrefs.setUserPaused(this, true);
        if (player != null) {
            try {
                PlaybackPrefs.savePlaybackSync(this, currentPath, getCurrentPosition());
                if (player.isPlaying()) player.pause();
                stopPlaybackTickers();
                player.setVolume(1f, 1f);
            } catch (Throwable ignored) {}
        }
        releaseWakeLock();
        mpState = MP_PAUSED;
        sendState(false);
        stopForeground(true);
        stopSelf();
    }

    private long getSleepRemainingMs() {
        if (sleepMode == SLEEP_OFF || sleepMode == SLEEP_END_OF_TRACK) return 0L;
        return Math.max(0L, sleepDeadlineElapsedMs - android.os.SystemClock.elapsedRealtime());
    }

    private void checkQualifiedListen() {
        String p = currentPath == null ? "" : currentPath;
        long now = android.os.SystemClock.elapsedRealtime();
        if (!p.equals(listenTrackedPath)) {
            listenTrackedPath = p;
            listenAccumulatedMs = 0L;
            listenLastTickElapsedMs = now;
            listenRecordedForCurrent = false;
            return;
        }
        if (p.isEmpty() || listenRecordedForCurrent) {
            listenLastTickElapsedMs = now;
            return;
        }
        if (isPlaying()) {
            long delta = Math.max(0L, Math.min(5000L, now - listenLastTickElapsedMs));
            listenAccumulatedMs += delta;
            int dur = getDuration();
            boolean hitTime = listenAccumulatedMs >= 30_000L;
            boolean hitRatio = (dur > 0 && listenAccumulatedMs >= (dur / 2L) && listenAccumulatedMs >= 5000L);
            if (hitTime || hitRatio) {
                listenRecordedForCurrent = true;
                if (historyStore != null) {
                    boolean isComplete = (dur > 0 && listenAccumulatedMs >= (dur * 85L / 100L));
                    historyStore.recordListen(p, listenAccumulatedMs, dur, isComplete);
                }
            }
        }
        listenLastTickElapsedMs = now;
    }

    private void persistMainQueueIfPresent() {
        ArrayList<String> q = playingTempList ? savedMainQueue : paths;
        int idx = playingTempList ? savedMainQueueIndex : index;
        if (q != null && !q.isEmpty()) {
            PlaybackPrefs.saveQueue(this, q, Math.max(0, Math.min(idx, q.size() - 1)));
        }
    }

    private void restoreMainQueueIfNeeded() {
        if (playingTempList) {
            paths = new ArrayList<>(savedMainQueue);
            index = Math.max(0, Math.min(savedMainQueueIndex, Math.max(0, paths.size() - 1)));
            playingTempList = false;
            activeQueueSource = "";
            PlaybackPrefs.clearActiveTempQueue(this);
        }
    }

    public void playTempList(ArrayList<String> list, int selected) {
        playTempList(list, selected, "temp");
    }

    public void playTempList(ArrayList<String> list, int selected, String source) {
        if (list == null || list.isEmpty()) return;
        if (!playingTempList) {
            savedMainQueue = new ArrayList<>(paths);
            savedMainQueueIndex = index;
            persistMainQueueIfPresent();
        }
        playingTempList = true;
        activeQueueSource = (source == null ? "" : source);
        paths = new ArrayList<>(list);
        int qSig = paths.hashCode();
        if (qSig != lastQueueSignature && lastQueueSignature != 0) {
            queueSwitchSeq++;
        }
        lastQueueSignature = qSig;
        int target = Math.max(0, Math.min(selected, paths.size() - 1));
        PlaybackPrefs.saveActiveTempQueue(this, source, paths, target);
        playAt(target, 0, true);
        sendState(true);
    }

    public void playList(ArrayList<String> list, int selected) {
        if (list == null || list.isEmpty()) return;
        playingTempList = false;
        activeQueueSource = "";
        PlaybackPrefs.clearActiveTempQueue(this);
        paths = new ArrayList<>(list);
        int qSig = paths.hashCode();
        if (qSig != lastQueueSignature && lastQueueSignature != 0) {
            queueSwitchSeq++;
        }
        lastQueueSignature = qSig;
        int target = Math.max(0, Math.min(selected, paths.size() - 1));
        PlaybackPrefs.saveQueue(this, paths, target);
        playAt(target, 0, true);
    }

    public int appendToQueue(List<String> extraPaths) {
        if (extraPaths == null || extraPaths.isEmpty()) return 0;
        Set<String> existing = new LinkedHashSet<>(paths);
        int added = 0;
        for (String p : extraPaths) {
            if (p != null && !p.isEmpty() && !existing.contains(p)) {
                existing.add(p);
                paths.add(p);
                added++;
            }
        }
        PlaybackPrefs.saveQueue(this, paths, Math.max(0, index));
        sendState();
        return added;
    }

    public void playAtQueueIndex(int target) {
        if (target < 0 || target >= paths.size()) return;
        playAt(target, 0, true);
    }

    public void removeFromQueue(int removeIdx) {
        if (removeIdx < 0 || removeIdx >= paths.size()) return;
        boolean removingCurrent = (removeIdx == index);
        paths.remove(removeIdx);
        if (paths.isEmpty()) {
            index = -1;
            currentPath = "";
            currentTitle = "待命 · 無信號";
            userPaused = false;
            focusPaused = false;
            pendingPlay = false;
            PlaybackPrefs.setUserPaused(this, false);
            releasePlayer();
            abandonAudioFocusCompat();
            PlaybackPrefs.saveQueue(this, paths, 0);
            PlaybackPrefs.savePlaybackSync(this, "", 0);
            update("出擊序列已解除");
            return;
        }
        if (removeIdx < index) {
            index--;
            if (!playingTempList) PlaybackPrefs.saveQueue(this, paths, index);
            sendState();
        } else if (removingCurrent) {
            int nextIdx = Math.min(removeIdx, paths.size() - 1);
            boolean wasPlaying = isPlaying() || isPlaybackPending();
            playAt(nextIdx, 0, wasPlaying);
        } else {
            if (!playingTempList) PlaybackPrefs.saveQueue(this, paths, Math.max(0, index));
            sendState();
        }
    }

    public void clearQueue() {
        paths.clear();
        index = -1;
        currentPath = "";
        currentTitle = "待命 · 無信號";
        userPaused = false;
        focusPaused = false;
        PlaybackPrefs.setUserPaused(this, false);
        cancelMountRetry();
        releasePlayer();
        abandonAudioFocusCompat();
        PlaybackPrefs.saveQueue(this, paths, 0);
        PlaybackPrefs.savePlaybackSync(this, "", 0);
        update("出擊序列已解除");
    }

    public ArrayList<String> getQueue() {
        return new ArrayList<>(paths);
    }

    public int getCurrentIndex() {
        return index;
    }

    private void cancelMountRetry() {
        if (mountRetryRunnable != null) {
            saveHandler.removeCallbacks(mountRetryRunnable);
            mountRetryRunnable = null;
        }
        mountRetryCount = 0;
    }

    private void scheduleMountResume(final String mountPath) {
        if (player != null && (mpState == MP_PREPARING || mpState == MP_STARTED)) {
            return;
        }
        if (!PlaybackPrefs.isAutoResume(this) || PlaybackPrefs.isUserPaused(this) || userPaused) {
            logEvent("scheduleMountResume skipped autoResume=" + PlaybackPrefs.isAutoResume(this)
                    + " userPaused=" + (userPaused || PlaybackPrefs.isUserPaused(this)));
            return;
        }
        cancelMountRetry();
        final String targetMount = mountPath == null ? "" : mountPath;
        mountRetryRunnable = new Runnable() {
            @Override public void run() {
                if (player != null && (mpState == MP_PREPARING || mpState == MP_STARTED)) {
                    cancelMountRetry();
                    return;
                }
                if (!PlaybackPrefs.isAutoResume(PlayerService.this)
                        || PlaybackPrefs.isUserPaused(PlayerService.this) || userPaused) {
                    cancelMountRetry();
                    return;
                }
                String lastPath = PlaybackPrefs.getLastPath(PlayerService.this);
                boolean targetReadable = false;
                if (lastPath != null && !lastPath.isEmpty()) {
                    File f = new File(lastPath);
                    targetReadable = f.isFile() && f.canRead();
                }
                if (!targetReadable && !targetMount.isEmpty()) {
                    ArrayList<String> saved = PlaybackPrefs.getSavedQueue(PlayerService.this);
                    for (String p : saved) {
                        if (PlaybackPrefs.isPathUnderMount(p, targetMount)) {
                            File sf = new File(p);
                            if (sf.isFile() && sf.canRead()) {
                                targetReadable = true;
                                break;
                            }
                        }
                    }
                }
                if (targetReadable) {
                    logEvent("mount retry readable attempt=" + (mountRetryCount + 1) + " mount=" + targetMount);
                    cancelMountRetry();
                    dispatchAutoResume("media_mounted_retry", false, true);
                    return;
                }
                mountRetryCount++;
                if (mountRetryCount < MOUNT_RETRY_DELAYS_MS.length) {
                    long nextDelay = MOUNT_RETRY_DELAYS_MS[mountRetryCount];
                    logEvent("mount retry waiting attempt=" + mountRetryCount + "/" + MOUNT_RETRY_DELAYS_MS.length
                            + " delayMs=" + nextDelay + " path=" + lastPath);
                    saveHandler.postDelayed(this, nextDelay);
                } else {
                    logEvent("mount retry exhausted max=" + MOUNT_RETRY_DELAYS_MS.length + " path=" + lastPath);
                    cancelMountRetry();
                }
            }
        };
        saveHandler.postDelayed(mountRetryRunnable, MOUNT_RETRY_DELAYS_MS[0]);
    }

    public boolean attemptAutoResume(boolean autoStart) {
        return attemptAutoResume(autoStart, "direct_call");
    }

    public boolean attemptAutoResume(boolean autoStart, String reason) {
        boolean autoPref = PlaybackPrefs.isAutoResume(this);
        boolean persistedPaused = PlaybackPrefs.isUserPaused(this);
        String lastPath = PlaybackPrefs.getLastPath(this);
        int lastPos = PlaybackPrefs.getLastPosition(this);
        boolean lastExists = lastPath != null && !lastPath.isEmpty()
                && new File(lastPath).isFile() && new File(lastPath).canRead();

        logEvent("attemptAutoResume reason=" + reason
                + " autoStart=" + autoStart
                + " autoResumePref=" + autoPref
                + " userPaused=" + (userPaused || persistedPaused)
                + " savedPath=" + lastPath
                + " savedPos=" + lastPos
                + " fileReadable=" + lastExists
                + " mpState=" + mpState);

        if (resuming) {
            logEvent("attemptAutoResume skipped: already resuming");
            return false;
        }
        if (player != null && (prepared || mpState == MP_PREPARING)) {
            if (mpState == MP_PREPARING || isPlaying()) {
                logEvent("attemptAutoResume skipped: active player state=" + mpState);
                return true;
            }
            if (autoStart && (userPaused || persistedPaused)) {
                logEvent("attemptAutoResume aborted: paused player with userPaused=true");
                return false;
            }
            if (autoStart) {
                logEvent("attemptAutoResume resuming prepared paused player reason=" + reason);
                requestFocusAndStart();
                return isPlaying();
            }
            return true;
        }
        if (autoStart && (userPaused || persistedPaused)) {
            logEvent("attemptAutoResume aborted: userPaused=true");
            return false;
        }

        resuming = true;
        try {
            String resumeSource = PlaybackPrefs.getActiveQueueSource(this);
            ArrayList<String> savedTemp = !"main".equals(resumeSource) ? PlaybackPrefs.getActiveTempQueue(this) : new ArrayList<>();
            boolean resumingTemp = !savedTemp.isEmpty();
            ArrayList<String> savedQueue = resumingTemp ? savedTemp : PlaybackPrefs.getSavedQueue(this);
            if (!savedQueue.isEmpty()) {
                ArrayList<String> validQueue = new ArrayList<>();
                for (String p : savedQueue) {
                    if (p != null && !p.isEmpty()) {
                        File qf = new File(p);
                        if (qf.isFile() && qf.canRead()) validQueue.add(p);
                    }
                }
                if (!validQueue.isEmpty()) {
                    int targetIdx = 0;
                    int resumePos = lastPos;
                    if (lastPath != null && !lastPath.isEmpty()) {
                        int found = validQueue.indexOf(lastPath);
                        if (found >= 0) {
                            targetIdx = found;
                        } else {
                            resumePos = 0;
                            logEvent("attemptAutoResume fallback: saved lastPath missing, using queue head");
                        }
                    } else {
                        int idxPref = resumingTemp ? PlaybackPrefs.getActiveTempQueueIndex(this) : PlaybackPrefs.getSavedQueueIndex(this);
                        targetIdx = Math.min(Math.max(0, idxPref), validQueue.size() - 1);
                    }
                    playingTempList = resumingTemp;
                    paths = validQueue;
                    playAt(Math.max(0, targetIdx), resumePos, autoStart);
                    return true;
                }
            }

            if (lastPath == null || lastPath.isEmpty() || !lastExists) {
                logEvent("attemptAutoResume aborted: no readable saved track");
                return false;
            }
            File file = new File(lastPath);
            File parent = file.getParentFile();
            ArrayList<String> folderPaths = new ArrayList<>();
            int foundIdx = 0;
            if (parent != null) {
                List<BrowserItem> items = LibraryScanner.listFolder(parent);
                for (BrowserItem item : items) {
                    if (!item.isFolder && item.track != null) {
                        if (item.track.path.equals(lastPath)) {
                            foundIdx = folderPaths.size();
                        }
                        folderPaths.add(item.track.path);
                    }
                }
            }
            if (folderPaths.isEmpty()) {
                folderPaths.add(lastPath);
                foundIdx = 0;
            }
            paths = folderPaths;
            PlaybackPrefs.saveQueue(this, paths, foundIdx);
            playAt(foundIdx, lastPos, autoStart);
            return true;
        } finally {
            resuming = false;
        }
    }

    public int getCurrentPosition() {
        try { return (player != null && prepared) ? player.getCurrentPosition() : pendingSeekMs; }
        catch (IllegalStateException e) { return 0; }
    }

    public int getDuration() {
        try { return (player != null && prepared) ? player.getDuration() : 0; }
        catch (IllegalStateException e) { return 0; }
    }

    public boolean isPlaying() {
        try { return player != null && prepared && player.isPlaying(); }
        catch (IllegalStateException e) { return false; }
    }

    private boolean isPlaybackPending() {
        return (pendingPlay && mpState == MP_PREPARING)
                || (focusPaused && !userPaused && (mpState == MP_PREPARING || mpState == MP_PAUSED));
    }

    public String getCurrentPath() { return currentPath; }
    public String getCurrentTitle() { return currentTitle; }
    public int getPlayMode() { return playMode; }

    private void rebuildShuffleBag(int currentIdx, int avoidFirstIdx) {
        shuffleOrder.clear();
        pendingNextCycleFirst = -1;
        int n = paths.size();
        shuffleQueueSnapshotSize = n;
        if (n <= 0) {
            shuffleCursor = -1;
            return;
        }
        for (int i = 0; i < n; i++) {
            shuffleOrder.add(i);
        }
        java.util.Collections.shuffle(shuffleOrder, random);
        if (avoidFirstIdx >= 0 && n > 1 && shuffleOrder.get(0) == avoidFirstIdx) {
            int swapWith = 1 + random.nextInt(n - 1);
            int tmp = shuffleOrder.get(0);
            shuffleOrder.set(0, shuffleOrder.get(swapWith));
            shuffleOrder.set(swapWith, tmp);
        }
        if (currentIdx >= 0 && currentIdx < n) {
            // Place current track at slot 0 so every remaining track plays once before reshuffling.
            int pos = shuffleOrder.indexOf(currentIdx);
            if (pos > 0) {
                shuffleOrder.set(pos, shuffleOrder.get(0));
                shuffleOrder.set(0, currentIdx);
            }
            shuffleCursor = 0;
        } else {
            shuffleCursor = -1;
        }
    }

    private void ensureShuffleBagValid() {
        int n = paths.size();
        if (shuffleQueueSnapshotSize != n || shuffleOrder.size() != n) {
            rebuildShuffleBag(index, -1);
        } else if (n > 0 && (shuffleCursor < 0 || shuffleCursor >= n
                || shuffleOrder.get(shuffleCursor) != index)) {
            int found = shuffleOrder.indexOf(index);
            if (found >= 0) shuffleCursor = found;
            else rebuildShuffleBag(index, -1);
        }
    }

    private int peekNextIndex() {
        int n = paths.size();
        if (n <= 1) return -1;
        if (playMode == MODE_REPEAT_ONE) return -1;
        if (playMode == MODE_SHUFFLE) {
            ensureShuffleBagValid();
            int nextCur = shuffleCursor + 1;
            if (nextCur < shuffleOrder.size()) {
                return shuffleOrder.get(nextCur);
            }
            if (pendingNextCycleFirst < 0 || pendingNextCycleFirst >= n || pendingNextCycleFirst == index) {
                int cand = random.nextInt(n);
                if (cand == index) cand = (cand + 1) % n;
                pendingNextCycleFirst = cand;
            }
            return pendingNextCycleFirst;
        }
        return (index + 1) % n;
    }

    public String peekNextPath() {
        if (playMode == MODE_REPEAT_ONE || paths.size() <= 1) return "";
        int ni = peekNextIndex();
        if (ni >= 0 && ni < paths.size()) return paths.get(ni);
        return "";
    }

    private void pushPlayHistory(int idx) {
        if (idx < 0 || idx >= paths.size()) return;
        if (!playHistory.isEmpty() && playHistory.peekLast() == idx) return;
        if (playHistory.size() >= MAX_PLAY_HISTORY) playHistory.pollFirst();
        playHistory.addLast(idx);
    }

    public int cyclePlayMode() {
        playMode = (playMode + 1) % 3;
        if (playMode == MODE_SHUFFLE) {
            rebuildShuffleBag(index, -1);
        }
        PlaybackPrefs.savePlayMode(this, playMode);
        sendState();
        return playMode;
    }

    public void seekTo(int posMs) {
        if (player != null && prepared) {
            try {
                int dur = player.getDuration();
                int target = Math.max(0, dur > 0 ? Math.min(posMs, dur) : posMs);
                player.seekTo(target);
                PlaybackPrefs.savePlayback(this, currentPath, target);
                sendState();
            } catch (IllegalStateException ignored) {}
        }
    }

    private void cancelFade() {
        saveHandler.removeCallbacks(fadeStepRunnable);
        fadeEndAction = null;
    }

    private void fadeTo(float target, Runnable onEnd) {
        saveHandler.removeCallbacks(fadeStepRunnable);
        fadeTargetVol = Math.max(0f, Math.min(1f, target));
        fadeEndAction = onEnd;
        saveHandler.post(fadeStepRunnable);
    }

    public void toggle() {
        // A toggle during asynchronous preparation must cancel the pending start,
        // not recreate the MediaPlayer and restart loading from byte zero.
        if (player != null && mpState == MP_PREPARING && !prepared) {
            if (pendingPlay && !userPaused) pauseByUser("toggle_during_prepare");
            else playByUser("toggle_resume_during_prepare");
        } else if (player == null || !prepared) {
            playByUser("toggle_no_prepared_player");
        } else if (isPlaying()) {
            userPaused = true;
            focusPaused = false;
            pendingPlay = false;
            PlaybackPrefs.setUserPaused(this, true);
            abandonAudioFocusCompat();
            final int gen = playerGeneration;
            fadeTo(0f, () -> {
                if (gen == playerGeneration && player != null && prepared && userPaused) {
                    try {
                        player.pause();
                        mpState = MP_PAUSED;
                        stopPlaybackTickers();
                    } catch (IllegalStateException e) {
                        logEvent("toggle pause err=" + e.getMessage());
                    }
                    curVolume = 1.0f;
                    try { player.setVolume(1.0f, 1.0f); } catch (Exception e) {
                        logEvent("toggle restore vol err=" + e.getClass().getSimpleName());
                    }
                    releaseWakeLock();
                    PlaybackPrefs.savePlaybackSync(PlayerService.this, currentPath, getCurrentPosition());
                    update("輸出掛起");
                }
            });
        } else {
            requestFocusAndStart();
        }
    }

    /** Applies an explicit user pause consistently in preparing, playing and paused states. */
    private void pauseByUser(String reason) {
        logEvent("pauseByUser reason=" + reason + " mpState=" + mpState + " prepared=" + prepared);
        userPaused = true;
        focusPaused = false;
        permFocusLossWasPlaying = false;
        lastPermFocusLossElapsedMs = 0L;
        wasUiFrontBeforeFocusLoss = false;
        stopCarFocusRecoveryProbe();
        pendingPlay = false;
        PlaybackPrefs.setUserPaused(this, true);
        cancelFade();
        abandonAudioFocusCompat();
        if (player != null && prepared) {
            try {
                if (player.isPlaying()) player.pause();
                mpState = MP_PAUSED;
                PlaybackPrefs.savePlaybackSync(this, currentPath, getCurrentPosition());
            } catch (IllegalStateException e) {
                logEvent("pauseByUser pause err=" + e.getMessage());
            }
        }
        stopPlaybackTickers();
        releaseWakeLock();
        update(mpState == MP_PREPARING ? "輸出掛起 · 載入中" : "輸出掛起");
    }

    /** Handles play commands without restarting an in-flight prepareAsync operation. */
    private void playByUser(String reason) {
        logEvent("playByUser reason=" + reason + " mpState=" + mpState + " prepared=" + prepared);
        permFocusLossWasPlaying = false;
        lastPermFocusLossElapsedMs = 0L;
        wasUiFrontBeforeFocusLoss = false;
        stopCarFocusRecoveryProbe();
        if (player != null && mpState == MP_PREPARING && !prepared) {
            int focus = requestAudioFocusCompat();
            if (focus == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                    || focus == AUDIOFOCUS_REQUEST_DELAYED_COMPAT) {
                userPaused = false;
                focusPaused = focus == AUDIOFOCUS_REQUEST_DELAYED_COMPAT;
                pendingPlay = true;
                PlaybackPrefs.setUserPaused(this, false);
                if (!focusPaused) claimMediaButtonOwnership();
                update(focusPaused ? "等待音訊通道授權" : "載入中 · 等待輸出");
            } else {
                // Keep userPaused untouched so transient reverse/nav focus contention never blocks auto-resume.
                pendingPlay = false;
                focusPaused = true;
                update("等待音訊通道授權 · 請重試");
            }
            return;
        }
        if (player != null && prepared) {
            if (!isPlaying()) requestFocusAndStart();
            return;
        }
        userPaused = false;
        PlaybackPrefs.setUserPaused(this, false);
        if (!paths.isEmpty()) playAt(Math.max(0, index), pendingSeekMs, true);
        else attemptAutoResume(true, reason);
    }

    public void next() {
        if (paths.isEmpty()) return;
        int target;
        if (playMode == MODE_SHUFFLE && paths.size() > 1) {
            ensureShuffleBagValid();
            int nextCur = shuffleCursor + 1;
            if (nextCur >= shuffleOrder.size()) {
                int forcedFirst = pendingNextCycleFirst;
                if (forcedFirst >= 0 && forcedFirst < paths.size() && forcedFirst != index) {
                    rebuildShuffleBag(forcedFirst, index);
                } else {
                    rebuildShuffleBag(-1, index);
                }
                nextCur = 0;
            }
            shuffleCursor = nextCur;
            target = shuffleOrder.get(shuffleCursor);
        } else {
            target = (index + 1) % paths.size();
        }
        if (target != index) pushPlayHistory(index);
        playAt(target, 0, true);
    }

    public void previous() {
        if (paths.isEmpty()) return;
        if (player != null && prepared && getCurrentPosition() > 3000) {
            seekTo(0);
        } else {
            int target;
            if (playMode == MODE_SHUFFLE && paths.size() > 1) {
                int popped = -1;
                while (!playHistory.isEmpty()) {
                    int candidate = playHistory.pollLast();
                    if (candidate >= 0 && candidate < paths.size() && candidate != index) {
                        popped = candidate;
                        break;
                    }
                }
                if (popped >= 0) {
                    target = popped;
                    int posInBag = shuffleOrder.indexOf(target);
                    if (posInBag >= 0) shuffleCursor = posInBag;
                } else {
                    ensureShuffleBagValid();
                    int prevCur = (shuffleCursor - 1 + shuffleOrder.size()) % shuffleOrder.size();
                    shuffleCursor = prevCur;
                    target = shuffleOrder.get(shuffleCursor);
                }
            } else {
                target = (index - 1 + paths.size()) % paths.size();
            }
            playAt(target, 0, true);
        }
    }

    private void playAt(int target, int resumeMs, final boolean autoStart) {
        if (paths.isEmpty() || target < 0 || target >= paths.size()) return;
        index = target;
        if (!playingTempList) {
            PlaybackPrefs.saveQueue(this, paths, index);
        }
        String path = paths.get(index);
        File file = new File(path);
        if (!file.isFile() || !file.canRead()) {
            releasePlayer();
            currentPath = "";
            update("檔案遺失或儲存斷開");
            return;
        }

        if (autoStart) {
            // Selecting/advancing to a track is an explicit play command and
            // must override a previous user pause or permanent focus loss.
            userPaused = false;
            PlaybackPrefs.setUserPaused(this, false);
        }
        releasePlayer();
        currentPath = path;
        if (path.equals(lastStartedPath)) {
            trackRepeatCount++;
        } else {
            lastStartedPath = path;
            trackRepeatCount = 1;
        }
        trackStartSeq++;
        currentTitle = LibraryScanner.stripExt(file.getName());
        currentArtist = "LCL Sound";
        currentAlbum = "";
        pendingSeekMs = Math.max(0, resumeMs);
        loadTrackMetaAsync(path);

        pendingPlay = autoStart;
        if (autoStart) {
            int focus = requestAudioFocusCompat();
            if (focus == AUDIOFOCUS_REQUEST_DELAYED_COMPAT) {
                focusPaused = true;
                update("等待音訊通道授權");
            } else if (focus != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                pendingPlay = false;
                update("等待音訊通道授權 · 請重試");
                return;
            } else {
                claimMediaButtonOwnership();
            }
        }

        final int gen = ++playerGeneration;
        try {
            final MediaPlayer mpNew = new MediaPlayer();
            player = mpNew;
            mpState = MP_PREPARING;
            curVolume = 1.0f;
            mpNew.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
            mpNew.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mpNew.setDataSource(path);
            mpNew.setOnPreparedListener(mp -> {
                if (gen != playerGeneration || mp != player) {
                    logEvent("stale onPrepared ignored gen=" + gen + " curGen=" + playerGeneration);
                    return;
                }
                prepared = true;
                mpState = MP_PREPARED;
                if (pendingSeekMs > 0) {
                    try {
                        int dur = mp.getDuration();
                        if (dur > 0 && pendingSeekMs < dur) mp.seekTo(pendingSeekMs);
                    } catch (IllegalStateException e) {
                        logEvent("pendingSeek err=" + e.getMessage());
                    }
                    pendingSeekMs = 0;
                }
                consecutiveErrors = 0;
                boolean userRequestedPlayback = autoStart && !userPaused;
                if (userRequestedPlayback && !focusPaused) {
                    userPaused = false;
                    PlaybackPrefs.setUserPaused(PlayerService.this, false);
                    acquireWakeLock();
                    try {
                        applyTrackLoudness(mp, currentPath, true);
                        mp.setVolume(currentTrackVolume, currentTrackVolume);
                        curVolume = currentTrackVolume;
                        mp.start();
                        mpState = MP_STARTED;
                        pendingPlay = false;
                        startPlaybackTickers();
                        prepareNextPlayerIfNeeded();
                        update("同調輸出中");
                    } catch (IllegalStateException e) {
                        pendingPlay = false;
                        mpState = MP_ERROR;
                        releaseWakeLock();
                        abandonAudioFocusCompat();
                        logEvent("onPrepared start err=" + e.getMessage());
                        update("解碼接入失敗");
                    }
                } else if (userRequestedPlayback && focusPaused) {
                    // A transient focus loss is not a user pause. Keep the play
                    // request alive so AUDIOFOCUS_GAIN can resume this track.
                    pendingPlay = true;
                    mpState = MP_PAUSED;
                    update("外部通訊介入 · 暫掛");
                } else {
                    pendingPlay = false;
                    userPaused = true;
                    mpState = MP_PAUSED;
                    PlaybackPrefs.setUserPaused(PlayerService.this, true);
                    update("已接駁上次進度");
                }
                PlaybackPrefs.savePlayback(PlayerService.this, currentPath, getCurrentPosition());
            });
            mpNew.setOnCompletionListener(mp -> {
                if (gen != playerGeneration || mp != player || !prepared) {
                    return;
                }
                if (sleepMode == SLEEP_END_OF_TRACK) {
                    executeSleepShutdown();
                    return;
                }
                if (playMode == MODE_REPEAT_ONE) {
                    try {
                        trackRepeatCount++;
                        mp.seekTo(0);
                        mp.start();
                        mpState = MP_STARTED;
                        PlaybackPrefs.savePlayback(PlayerService.this, currentPath, 0);
                        startPlaybackTickers();
                        sendState();
                    } catch (IllegalStateException e) {
                        logEvent("repeatOne restart err=" + e.getMessage() + " fallback=playAt");
                        playAt(index, 0, true);
                    }
                } else if (crossfadeActive && nextPlayer != null) {
                    // Outgoing track finished before crossfade ramp hit 1.0: adopt already-playing nextPlayer instead of restarting from 0:00.
                    promoteNextPlayer(false);
                } else if (nextPrepared && nextPlayer != null && !crossfadeActive
                        && PlaybackPrefs.isGaplessEnabled(PlayerService.this)
                        && PlaybackPrefs.getCrossfadeSeconds(PlayerService.this) <= 0) {
                    promoteNextPlayer(true);
                } else {
                    next();
                }
            });
            mpNew.setOnErrorListener((mp, what, extra) -> {
                if (gen != playerGeneration || mp != player) {
                    return true;
                }
                pendingPlay = false;
                prepared = false;
                stopPlaybackTickers();
                mpState = MP_ERROR;
                logEvent("MediaPlayer error what=" + what + " extra=" + extra + " path=" + currentPath);
                String badName = currentTitle.isEmpty() ? currentPath : currentTitle;
                Intent errIntent = new Intent(ACTION_TRACK_ERROR);
                errIntent.setPackage(getPackageName());
                errIntent.putExtra("name", badName);
                sendBroadcast(errIntent);
                consecutiveErrors++;
                if (paths.size() > 1 && consecutiveErrors < Math.min(paths.size(), 5)) {
                    update("檔案損毀 · 自動跳過");
                    if (errorSkipRunnable != null) saveHandler.removeCallbacks(errorSkipRunnable);
                    final int errGen = gen;
                    errorSkipRunnable = () -> {
                        if (errGen == playerGeneration) next();
                    };
                    saveHandler.postDelayed(errorSkipRunnable, 350);
                } else {
                    releasePlayer();
                    update("檔案損毀 · 無法輸出");
                }
                return true;
            });
            mpNew.prepareAsync();
            update("載入中");
        } catch (IOException | IllegalArgumentException | IllegalStateException | SecurityException e) {
            logEvent("playAt prepare failed err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage() + " path=" + path);
            releasePlayer();
            update("解碼接入失敗");
        }
    }

    private void requestFocusAndStart() {
        if (player == null || !prepared) {
            if (!paths.isEmpty()) playAt(Math.max(0, index), pendingSeekMs, true);
            return;
        }
        int result = requestAudioFocusCompat();
        if (result == AUDIOFOCUS_REQUEST_DELAYED_COMPAT) {
            userPaused = false;
            focusPaused = true;
            pendingPlay = true;
            PlaybackPrefs.setUserPaused(this, false);
            stopPlaybackTickers();
            releaseWakeLock();
            update("等待音訊通道授權");
            return;
        }
        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            claimMediaButtonOwnership();
            cancelFade();
            userPaused = false;
            focusPaused = false;
            pendingPlay = false;
            PlaybackPrefs.setUserPaused(this, false);
            acquireWakeLock();
            try {
                curVolume = 1.0f;
                player.setVolume(1.0f, 1.0f);
                if (!player.isPlaying()) player.start();
                startPlaybackTickers();
                mpState = MP_STARTED;
                update("同調輸出中");
            } catch (IllegalStateException e) {
                pendingPlay = false;
                mpState = MP_ERROR;
                releaseWakeLock();
                abandonAudioFocusCompat();
                logEvent("requestFocusAndStart start err=" + e.getMessage());
                update("解碼接入失敗");
            }
        } else {
            logEvent("requestAudioFocus denied result=" + result);
        }
    }

    /** Isolates API-26-only types so Dalvik on Android 5.1 never resolves them. */
    @android.annotation.SuppressLint("NewApi")
    private static final class Api26AudioFocus {
        static Object create(AudioManager.OnAudioFocusChangeListener listener, Handler handler) {
            android.media.AudioAttributes attributes = new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();
            return new android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .setOnAudioFocusChangeListener(listener, handler)
                    .setAcceptsDelayedFocusGain(true)
                    .setWillPauseWhenDucked(false)
                    .build();
        }

        static int request(AudioManager manager, Object request) {
            return manager.requestAudioFocus((android.media.AudioFocusRequest) request);
        }

        static void abandon(AudioManager manager, Object request) {
            manager.abandonAudioFocusRequest((android.media.AudioFocusRequest) request);
        }
    }

    /** Uses the modern focus request on API 26+, while retaining API 22 compatibility. */
    private int requestAudioFocusCompat() {
        if (audioManager == null) {
            logEvent("requestAudioFocus failed: AudioManager unavailable");
            return AudioManager.AUDIOFOCUS_REQUEST_FAILED;
        }
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                if (audioFocusRequest == null) {
                    audioFocusRequest = Api26AudioFocus.create(this, saveHandler);
                }
                return Api26AudioFocus.request(audioManager, audioFocusRequest);
            }
            return audioManager.requestAudioFocus(this, AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN);
        } catch (RuntimeException e) {
            logEvent("requestAudioFocus exception=" + e.getClass().getSimpleName()
                    + " msg=" + e.getMessage());
            return AudioManager.AUDIOFOCUS_REQUEST_FAILED;
        }
    }

    private void abandonAudioFocusCompat() {
        if (audioManager == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 26 && audioFocusRequest != null) {
                Api26AudioFocus.abandon(audioManager, audioFocusRequest);
            } else {
                audioManager.abandonAudioFocus(this);
            }
        } catch (RuntimeException e) {
            logEvent("abandonAudioFocus exception=" + e.getClass().getSimpleName());
        }
    }

    private void acquireWakeLock() {
        if (wakeLockController != null && wakeLockController.acquire()) {
            logEvent("wakeLock acquired");
        }
    }

    private void releaseWakeLock() {
        if (wakeLockController != null && wakeLockController.release()) {
            logEvent("wakeLock released");
        }
    }

    private ReplayGainParser.GainResult getOrReadGain(String trackPath) {
        if (trackPath == null || trackPath.isEmpty()) return ReplayGainParser.GainResult.identity();
        if (!PlaybackPrefs.isLoudnessNormEnabled(this)) return ReplayGainParser.GainResult.identity();
        synchronized (replayGainCache) {
            ReplayGainParser.GainResult cached = replayGainCache.get(trackPath);
            if (cached != null) return cached;
        }
        ReplayGainParser.GainResult parsed = ReplayGainTagReader.readTrackGain(trackPath);
        synchronized (replayGainCache) {
            replayGainCache.put(trackPath, parsed);
        }
        return parsed;
    }

    private void applyTrackLoudness(MediaPlayer mp, String trackPath, boolean isCurrent) {
        ReplayGainParser.GainResult g = getOrReadGain(trackPath);
        if (isCurrent) {
            currentTrackVolume = g.linearVolume;
            releaseLoudnessEnhancer();
            if (mp != null && g.boostMillibels > 0) {
                try {
                    loudnessEnhancer = new LoudnessEnhancer(mp.getAudioSessionId());
                    loudnessEnhancer.setTargetGain(g.boostMillibels);
                    loudnessEnhancer.setEnabled(true);
                } catch (Throwable t) {
                    releaseLoudnessEnhancer();
                }
            }
            applyAudioEffects(mp);
        } else {
            nextTrackVolume = g.linearVolume;
        }
    }

    private void applyAudioEffects(MediaPlayer mp) {
        if (mp == null) return;
        int preset = PlaybackPrefs.getEqPreset(this);
        boolean iso226 = PlaybackPrefs.isIso226LoudnessEnabled(this);
        if (!EqPresetCurve.needsEffect(preset, iso226)) {
            releaseEqEffects();
            return;
        }
        int sid;
        try {
            sid = mp.getAudioSessionId();
        } catch (Throwable t) {
            return;
        }
        if (sid <= 0) return;
        if (audioFxSessionId != sid) {
            releaseEqEffects();
            audioFxSessionId = sid;
        }
        try {
            if (eqEffect == null) {
                eqEffect = new Equalizer(0, sid);
            }
            short numBands = eqEffect.getNumberOfBands();
            short[] range = eqEffect.getBandLevelRange();
            short[] levels = EqPresetCurve.computeDeviceBands(preset, iso226, numBands, range[0], range[1]);
            for (short b = 0; b < levels.length; b++) {
                eqEffect.setBandLevel(b, levels[b]);
            }
            eqEffect.setEnabled(true);
        } catch (Throwable t) {
            logEvent("eq init err=" + t.getClass().getSimpleName());
            Equalizer oldEq = eqEffect;
            eqEffect = null;
            if (oldEq != null) try { oldEq.release(); } catch (Throwable ignored) {}
        }
        try {
            short strength = EqPresetCurve.bassBoostStrength(preset, iso226);
            if (strength > 0) {
                if (bassBoostEffect == null) {
                    bassBoostEffect = new BassBoost(0, sid);
                }
                if (bassBoostEffect.getStrengthSupported()) {
                    bassBoostEffect.setStrength(strength);
                }
                bassBoostEffect.setEnabled(true);
            } else if (bassBoostEffect != null) {
                bassBoostEffect.setEnabled(false);
            }
        } catch (Throwable t) {
            logEvent("bassBoost init err=" + t.getClass().getSimpleName());
            BassBoost oldBb = bassBoostEffect;
            bassBoostEffect = null;
            if (oldBb != null) try { oldBb.release(); } catch (Throwable ignored) {}
        }
    }

    private void releaseEqEffects() {
        audioFxSessionId = -1;
        Equalizer eq = eqEffect;
        eqEffect = null;
        if (eq != null) {
            try { eq.release(); } catch (Throwable ignored) {}
        }
        BassBoost bb = bassBoostEffect;
        bassBoostEffect = null;
        if (bb != null) {
            try { bb.release(); } catch (Throwable ignored) {}
        }
    }

    private void releaseLoudnessEnhancer() {
        LoudnessEnhancer le = loudnessEnhancer;
        loudnessEnhancer = null;
        if (le != null) {
            try { le.release(); } catch (Throwable ignored) {}
        }
        releaseEqEffects();
    }

    private void cancelNextPlayer() {
        crossfadeActive = false;
        crossfadeDurationMs = 0;
        nextPrepared = false;
        nextIndex = -1;
        nextPath = "";
        saveHandler.removeCallbacks(transitionMonitorRunnable);
        MediaPlayer cur = player;
        if (cur != null) {
            try { cur.setNextMediaPlayer(null); } catch (Throwable ignored) {}
        }
        MediaPlayer np = nextPlayer;
        nextPlayer = null;
        if (np != null) {
            try { np.reset(); } catch (Throwable ignored) {}
            try { np.release(); } catch (Throwable ignored) {}
        }
    }

    private void prepareNextPlayerIfNeeded() {
        boolean gapless = PlaybackPrefs.isGaplessEnabled(this);
        int cfMs = PlaybackPrefs.getCrossfadeSeconds(this) * 1000;
        if (!gapless || sleepMode == SLEEP_END_OF_TRACK || playMode == MODE_REPEAT_ONE) return;
        final int candidateIdx = peekNextIndex();
        if (candidateIdx < 0 || candidateIdx == index || candidateIdx >= paths.size()) return;
        final String candidatePath = paths.get(candidateIdx);
        File f = new File(candidatePath);
        if (!f.isFile() || !f.canRead()) return;
        if (nextPlayer != null && candidateIdx == nextIndex && candidatePath.equals(nextPath)) return;

        cancelNextPlayer();
        final int gen = playerGeneration;
        try {
            final MediaPlayer np = new MediaPlayer();
            nextPlayer = np;
            nextIndex = candidateIdx;
            nextPath = candidatePath;
            nextPrepared = false;
            np.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
            np.setAudioStreamType(AudioManager.STREAM_MUSIC);
            np.setDataSource(candidatePath);
            np.setOnPreparedListener(mp -> {
                if (gen != playerGeneration || mp != nextPlayer) {
                    try { mp.release(); } catch (Throwable ignored) {}
                    return;
                }
                nextPrepared = true;
                applyTrackLoudness(mp, candidatePath, false);
                mp.setVolume(cfMs > 0 ? 0f : nextTrackVolume, cfMs > 0 ? 0f : nextTrackVolume);
                if (player != null && TransitionEnvelope.shouldArmGapless(
                        gapless, cfMs, playMode == MODE_REPEAT_ONE, sleepMode == SLEEP_END_OF_TRACK, index, candidateIdx)) {
                    try {
                        player.setNextMediaPlayer(mp);
                    } catch (Throwable t) {
                        logEvent("setNextMediaPlayer err=" + t.getMessage());
                    }
                }
            });
            np.setOnErrorListener((mp, what, extra) -> {
                if (mp == nextPlayer) cancelNextPlayer();
                return true;
            });
            np.prepareAsync();
        } catch (Throwable t) {
            logEvent("prepareNext err=" + t.getMessage());
            cancelNextPlayer();
        }
    }

    private void promoteNextPlayer(boolean fromGaplessCompletion) {
        MediaPlayer old = player;
        MediaPlayer incoming = nextPlayer;
        int promotedIdx = nextIndex;
        String promotedPath = nextPath;
        float promotedVol = nextTrackVolume;

        if (incoming == null || promotedIdx < 0 || promotedIdx >= paths.size()) {
            cancelNextPlayer();
            next();
            return;
        }
        nextPlayer = null;
        nextPrepared = false;
        nextIndex = -1;
        nextPath = "";
        crossfadeActive = false;
        saveHandler.removeCallbacks(transitionMonitorRunnable);

        if (old != null) {
            try { old.setNextMediaPlayer(null); } catch (Throwable ignored) {}
            try { old.reset(); } catch (Throwable ignored) {}
            try { old.release(); } catch (Throwable ignored) {}
        }

        if (playMode == MODE_SHUFFLE && !shuffleOrder.isEmpty() && shuffleCursor + 1 < shuffleOrder.size()
                && shuffleOrder.get(shuffleCursor + 1) == promotedIdx) {
            shuffleCursor++;
        }
        if (promotedIdx != index) pushPlayHistory(index);
        index = promotedIdx;
        currentPath = promotedPath;
        currentTitle = new File(promotedPath).getName();
        trackRepeatCount = 0;
        player = incoming;
        final int gen = ++playerGeneration;
        prepared = true;
        mpState = MP_STARTED;
        currentTrackVolume = promotedVol;
        curVolume = promotedVol;
        applyTrackLoudness(incoming, promotedPath, true);
        try { incoming.setVolume(currentTrackVolume, currentTrackVolume); } catch (Throwable ignored) {}
        if (!playingTempList) PlaybackPrefs.saveQueue(this, paths, index);

        incoming.setOnCompletionListener(mp -> {
            if (gen != playerGeneration || mp != player || !prepared) return;
            if (sleepMode == SLEEP_END_OF_TRACK) {
                executeSleepShutdown();
                return;
            }
            if (playMode == MODE_REPEAT_ONE) {
                try {
                    trackRepeatCount++;
                    mp.seekTo(0);
                    mp.start();
                    mpState = MP_STARTED;
                    PlaybackPrefs.savePlayback(PlayerService.this, currentPath, 0);
                    startPlaybackTickers();
                    sendState();
                } catch (IllegalStateException e) {
                    playAt(index, 0, true);
                }
            } else if (crossfadeActive && nextPlayer != null) {
                // Outgoing track finished mid-crossfade: promote already-playing nextPlayer to avoid replaying its intro.
                promoteNextPlayer(false);
            } else if (nextPrepared && nextPlayer != null && !crossfadeActive
                    && PlaybackPrefs.isGaplessEnabled(PlayerService.this)
                    && PlaybackPrefs.getCrossfadeSeconds(PlayerService.this) <= 0) {
                promoteNextPlayer(true);
            } else {
                next();
            }
        });
        incoming.setOnErrorListener((mp, what, extra) -> {
            if (gen != playerGeneration || mp != player) return true;
            cancelNextPlayer();
            next();
            return true;
        });

        PlaybackPrefs.savePlayback(this, currentPath, 0);
        startPlaybackTickers();
        prepareNextPlayerIfNeeded();
        logEvent("promoteNext " + (fromGaplessCompletion ? "gapless" : "crossfade") + " idx=" + index);
        update("同調輸出中");
        sendState();
    }

    private void logEvent(String msg) {
        PlaybackPrefs.appendLifecycleLog(this, TAG, msg);
    }

    private void releasePlayer() {
        stopPlaybackTickers();
        playerGeneration++;
        cancelFade();
        cancelNextPlayer();
        releaseLoudnessEnhancer();
        if (errorSkipRunnable != null) {
            saveHandler.removeCallbacks(errorSkipRunnable);
            errorSkipRunnable = null;
        }
        prepared = false;
        pendingPlay = false;
        focusPaused = false;
        mpState = MP_IDLE;
        releaseWakeLock();
        abandonAudioFocusCompat();
        MediaPlayer old = player;
        player = null;
        if (old != null) {
            try { old.reset(); } catch (Exception e) {
                logEvent("releasePlayer reset err=" + e.getClass().getSimpleName());
            }
            try { old.release(); } catch (Exception e) {
                logEvent("releasePlayer release err=" + e.getClass().getSimpleName());
            }
        }
    }

    private boolean isHandledMediaKeyCode(int kc) {
        return kc == KeyEvent.KEYCODE_MEDIA_NEXT
                || kc == KeyEvent.KEYCODE_MEDIA_PREVIOUS
                || kc == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                || kc == KeyEvent.KEYCODE_HEADSETHOOK
                || kc == KeyEvent.KEYCODE_MEDIA_PLAY
                || kc == KeyEvent.KEYCODE_MEDIA_PAUSE
                || kc == KeyEvent.KEYCODE_MEDIA_STOP;
    }

    private void handleMediaKeyCode(int kc, String source) {
        if (shouldSkipDuplicateMediaKey(kc, source)) return;
        if (kc == KeyEvent.KEYCODE_MEDIA_NEXT) next();
        else if (kc == KeyEvent.KEYCODE_MEDIA_PREVIOUS) previous();
        else if (kc == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || kc == KeyEvent.KEYCODE_HEADSETHOOK) toggle();
        else if (kc == KeyEvent.KEYCODE_MEDIA_PLAY) playByUser("media_key_" + source);
        else if (kc == KeyEvent.KEYCODE_MEDIA_PAUSE || kc == KeyEvent.KEYCODE_MEDIA_STOP) {
            pauseByUser("media_key_" + source);
        }
    }

    private boolean shouldSkipDuplicateMediaKey(int keyCode, String source) {
        long now = android.os.SystemClock.elapsedRealtime();
        int normalized = (keyCode == KeyEvent.KEYCODE_HEADSETHOOK) ? KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE : keyCode;
        if (normalized == lastMediaKeyCode && (now - lastMediaKeyTimeMs) >= 0L && (now - lastMediaKeyTimeMs) < 250L) {
            logEvent("mediaKey dedup skip key=" + keyCode + " src=" + source);
            return true;
        }
        lastMediaKeyCode = normalized;
        lastMediaKeyTimeMs = now;
        return false;
    }

    private boolean dispatchAutoResume(String reason, boolean allowBringToFront, boolean requireNullPlayer) {
        long nowElapsed = android.os.SystemClock.elapsedRealtime();
        boolean autoResume = PlaybackPrefs.isAutoResume(this);
        boolean persistedPaused = PlaybackPrefs.isUserPaused(this);
        if (!autoResume || persistedPaused || userPaused || resuming) {
            logEvent("[AutoResume] skip reason=" + reason + " autoResume=" + autoResume
                    + " userPaused=" + (userPaused || persistedPaused) + " resuming=" + resuming);
            return false;
        }
        boolean wasUiFront = PlaybackPrefs.isUiInForeground(this);
        if (requireNullPlayer ? (player != null) : isPlaying()) {
            logEvent("[AutoResume] alreadyActive=true reason=" + reason + " wasUiFront=" + wasUiFront);
            if (allowBringToFront && wasUiFront && isPlaying()) {
                scheduleBringMainActivityToFront(reason);
            }
            return false;
        }
        if (nowElapsed - lastAutoResumeElapsedMs < AUTO_RESUME_COOLDOWN_MS) {
            logEvent("[AutoResume] skip reason=" + reason + " cooldownMs="
                    + (nowElapsed - lastAutoResumeElapsedMs));
            return false;
        }
        boolean hasSaved = !PlaybackPrefs.getLastPath(this).isEmpty()
                || !PlaybackPrefs.getSavedQueue(this).isEmpty()
                || !PlaybackPrefs.getActiveTempQueue(this).isEmpty();
        if (!hasSaved) {
            logEvent("[AutoResume] skip reason=" + reason + " noSavedTrack=true");
            return false;
        }
        lastAutoResumeElapsedMs = nowElapsed;
        logEvent("[AutoResume] dispatch reason=" + reason + " allowBringToFront=" + allowBringToFront);
        boolean resumed = attemptAutoResume(true, reason);
        if (resumed && allowBringToFront && wasUiFront) {
            scheduleBringMainActivityToFront(reason);
        }
        return resumed;
    }

    private void cancelBringFront() {
        if (bringFrontRunnable != null) {
            saveHandler.removeCallbacks(bringFrontRunnable);
            bringFrontRunnable = null;
        }
    }

    private void scheduleBringMainActivityToFront(final String reason) {
        scheduleBringMainActivityToFront(reason, false, BRING_FRONT_DELAY_MS);
    }

    private void scheduleBringMainActivityToFront(final String reason, final boolean bypassCurrentUiCheck, long delayMs) {
        if (!PlaybackPrefs.isWakeBringToFront(this)) return;
        long nowElapsed = android.os.SystemClock.elapsedRealtime();
        if (nowElapsed - lastBringFrontElapsedMs < BRING_FRONT_COOLDOWN_MS) {
            logEvent("[WakeResume] bringToFront cooldown reason=" + reason);
            return;
        }
        cancelBringFront();
        stopCarFocusRecoveryProbe();
        bringFrontRunnable = () -> {
            bringFrontRunnable = null;
            if (!PlaybackPrefs.isWakeBringToFront(PlayerService.this)
                    || (!bypassCurrentUiCheck && !PlaybackPrefs.isUiInForeground(PlayerService.this))
                    || userPaused
                    || PlaybackPrefs.isUserPaused(PlayerService.this)) {
                logEvent("[WakeResume] bringToFront aborted by guard reason=" + reason);
                return;
            }
            try {
                lastBringFrontElapsedMs = android.os.SystemClock.elapsedRealtime();
                Intent ui = new Intent(PlayerService.this, MainActivity.class);
                ui.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(ui);
                logEvent("[WakeResume] brought MainActivity to front reason=" + reason);
            } catch (Throwable t) {
                logEvent("[WakeResume] bringToFront skipped reason=" + reason
                        + " err=" + t.getClass().getSimpleName());
            }
        };
        saveHandler.postDelayed(bringFrontRunnable, delayMs);
    }

    private void syncScreenWakeReceiverRegistration() {
        if (PlaybackPrefs.isCarLiteMode(this) || PlaybackPrefs.isWakeBringToFront(this)) {
            registerScreenWakeReceiver();
        } else {
            unregisterScreenWakeReceiver();
        }
    }

    private void registerAudioBecomingNoisyReceiver() {
        if (audioBecomingNoisyReceiver != null) return;
        audioBecomingNoisyReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (intent == null || !AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) return;
                if (isPlaying() || pendingPlay) {
                    logEvent("[Noisy] audio becoming noisy; pausing playback");
                    pauseByUser("becoming_noisy");
                }
            }
        };
        try {
            IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(audioBecomingNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(audioBecomingNoisyReceiver, filter);
            }
        } catch (Exception e) {
            logEvent("[Noisy] register failed err=" + e.getClass().getSimpleName());
            audioBecomingNoisyReceiver = null;
        }
    }

    private void stopCarFocusRecoveryProbe() {
        if (carFocusProbeRunnable != null) {
            saveHandler.removeCallbacks(carFocusProbeRunnable);
            carFocusProbeRunnable = null;
        }
        carFocusProbeStartElapsedMs = 0L;
        carFocusProbeTicks = 0;
        carFocusSawInterruptApp = false;
    }

    private void startCarFocusRecoveryProbe(final String reason) {
        if (!BuildConfig.HAS_CAR_LITE_MODE || Build.VERSION.SDK_INT > 22) return;
        if (!PlaybackPrefs.isCarLiteMode(this) || !PlaybackPrefs.isAutoResume(this)) return;
        if (userPaused || PlaybackPrefs.isUserPaused(this)) return;
        stopCarFocusRecoveryProbe();
        carFocusProbeStartElapsedMs = android.os.SystemClock.elapsedRealtime();
        logEvent("[CarFocusProbe] start reason=" + reason);
        carFocusProbeRunnable = new Runnable() {
            @Override public void run() {
                if (carFocusProbeRunnable != this) return;
                long elapsed = android.os.SystemClock.elapsedRealtime() - carFocusProbeStartElapsedMs;
                if (elapsed < 0L || elapsed > FOCUS_LOSS_AUTO_RESUME_WINDOW_MS
                        || userPaused || PlaybackPrefs.isUserPaused(PlayerService.this)
                        || player == null || !prepared || isPlaying()
                        || (!focusPaused && !permFocusLossWasPlaying)) {
                    stopCarFocusRecoveryProbe();
                    return;
                }
                carFocusProbeTicks++;
                boolean musicActive = false;
                try {
                    AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                    musicActive = (am != null && am.isMusicActive());
                } catch (Throwable ignored) {}
                if (!musicActive) {
                    List<String> fgList = getForegroundProcessesApi22();
                    boolean hasInterrupt = false;
                    boolean hasHome = false;
                    boolean hasSelfUi = false;
                    boolean hasOtherApp = false;
                    String selfPkg = getPackageName();
                    String selfSvcProc = selfPkg + ":playback";
                    for (int i = 0; i < fgList.size(); i++) {
                        String proc = fgList.get(i);
                        String lower = proc.toLowerCase(Locale.US);
                        // Ignore persistent FYT audio daemon and our own foreground playback service process.
                        if ("com.syu.ms".equals(lower) || selfSvcProc.equals(proc)) continue;
                        if (isCarInterruptProcess(lower)) {
                            hasInterrupt = true;
                        } else if (isCarHomeProcess(lower)) {
                            hasHome = true;
                        } else if (selfPkg.equals(proc)) {
                            hasSelfUi = true;
                        } else {
                            hasOtherApp = true;
                        }
                    }
                    if (carFocusProbeTicks == 1) {
                        logEvent("[CarFocusProbe] tick1 fg=" + fgList + " interrupt=" + hasInterrupt
                                + " home=" + hasHome + " selfUi=" + hasSelfUi);
                    }
                    if (hasInterrupt) {
                        carFocusSawInterruptApp = true;
                    } else if (hasSelfUi
                            || (carFocusSawInterruptApp && (hasHome || hasOtherApp))
                            || (hasHome && carFocusProbeTicks >= 2)) {
                        logEvent("[CarFocusProbe] reclaiming focus fg=" + fgList
                                + " sawInterrupt=" + carFocusSawInterruptApp
                                + " home=" + hasHome + " selfUi=" + hasSelfUi
                                + " ticks=" + carFocusProbeTicks);
                        stopCarFocusRecoveryProbe();
                        requestFocusAndStart();
                        return;
                    }
                }
                saveHandler.postDelayed(this, CAR_FOCUS_PROBE_INTERVAL_MS);
            }
        };
        saveHandler.postDelayed(carFocusProbeRunnable, CAR_FOCUS_PROBE_INTERVAL_MS);
    }

    private static boolean isCarInterruptProcess(String lower) {
        return "com.syu.bt".equals(lower)
                || "com.syu.us".equals(lower)
                || lower.startsWith("com.syu.bt:")
                || lower.startsWith("com.syu.us:")
                || lower.contains("bt") || lower.contains("bluetooth")
                || lower.contains("phone") || lower.contains("dialer")
                || lower.contains("backcar") || lower.contains("revers")
                || lower.contains("camera") || lower.contains("avm");
    }

    private static boolean isCarHomeProcess(String lower) {
        return "com.android.launcher4".equals(lower)
                || lower.contains("launcher") || lower.contains("home")
                || lower.contains("desktop");
    }

    private List<String> getForegroundProcessesApi22() {
        List<String> out = new ArrayList<String>();
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return out;
            List<android.app.ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
            if (procs == null) return out;
            for (android.app.ActivityManager.RunningAppProcessInfo p : procs) {
                if (p != null && p.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                        && p.processName != null && !p.processName.isEmpty()) {
                    out.add(p.processName);
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private void unregisterScreenWakeReceiver() {
        if (screenWakeReceiver == null) return;
        try {
            unregisterReceiver(screenWakeReceiver);
            logEvent("[WakeResume] screenWakeReceiver unregistered");
        } catch (Exception e) {
            logEvent("[WakeResume] unregister err=" + e.getClass().getSimpleName());
        } finally {
            screenWakeReceiver = null;
        }
    }

    private void registerScreenWakeReceiver() {
        if (screenWakeReceiver != null) return;
        screenWakeReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (intent == null) return;
                String act = intent.getAction();
                if (!Intent.ACTION_SCREEN_ON.equals(act) && !Intent.ACTION_USER_PRESENT.equals(act)) return;
                boolean carLite = PlaybackPrefs.isCarLiteMode(PlayerService.this);
                boolean wakeFront = PlaybackPrefs.isWakeBringToFront(PlayerService.this);
                if (!carLite && !wakeFront) return;
                String reason = Intent.ACTION_USER_PRESENT.equals(act)
                        ? "user_present_wake"
                        : (carLite ? "screen_on_car_lite" : "screen_on_wake");
                dispatchAutoResume(reason, true, false);
            }
        };
        try {
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenWakeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(screenWakeReceiver, filter);
            }
            logEvent("[WakeResume] screenWakeReceiver registered");
        } catch (Exception e) {
            logEvent("[WakeResume] register failed err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
            screenWakeReceiver = null;
        }
    }

    private void registerDynamicMediaButtonReceiver() {
        if (dynamicMediaButtonReceiver != null) return;
        dynamicMediaButtonReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (intent == null || !Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction())) return;
                KeyEvent event = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (event == null) {
                    logEvent("[DynMBR] onReceive null KeyEvent");
                    return;
                }
                logEvent("[DynMBR] onReceive key=" + event.getKeyCode()
                        + " act=" + event.getAction() + " rep=" + event.getRepeatCount()
                        + " ordered=" + isOrderedBroadcast());
                if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) return;
                if (!isHandledMediaKeyCode(event.getKeyCode())) return;
                handleMediaKeyCode(event.getKeyCode(), "dynmbr");
                try {
                    if (isOrderedBroadcast()) abortBroadcast();
                } catch (Exception e) {
                    logEvent("[DynMBR] abortBroadcast err=" + e.getClass().getSimpleName());
                }
            }
        };
        try {
            IntentFilter filter = new IntentFilter(Intent.ACTION_MEDIA_BUTTON);
            filter.setPriority(999);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(dynamicMediaButtonReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(dynamicMediaButtonReceiver, filter);
            }
            logEvent("[DynMBR] register ok sdk=" + Build.VERSION.SDK_INT);
        } catch (Exception e) {
            logEvent("[DynMBR] register failed err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
            dynamicMediaButtonReceiver = null;
        }
    }

    private void initMediaSession() {
        mediaButtonComponent = new ComponentName(this, MediaButtonReceiver.class);
        if (Build.VERSION.SDK_INT >= 21) {
            mediaSession = new MediaSession(this, "LCLSoundSession");
            mediaSession.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                    | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            Intent mbIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
            mbIntent.setComponent(mediaButtonComponent);
            int piFlags = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
            mediaSession.setMediaButtonReceiver(PendingIntent.getBroadcast(this, 0, mbIntent, piFlags));
            mediaSession.setCallback(new MediaSession.Callback() {
                @Override public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
                    if (mediaButtonIntent != null && Intent.ACTION_MEDIA_BUTTON.equals(mediaButtonIntent.getAction())) {
                        KeyEvent ke = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                        if (ke != null) {
                            logEvent("onMediaButtonEvent key=" + ke.getKeyCode() + " act=" + ke.getAction() + " rep=" + ke.getRepeatCount());
                        }
                        if (ke != null && ke.getAction() == KeyEvent.ACTION_DOWN) {
                            int kc = ke.getKeyCode();
                            if (isHandledMediaKeyCode(kc)) {
                                if (ke.getRepeatCount() != 0) return true;
                                handleMediaKeyCode(kc, "ms");
                                return true;
                            }
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent);
                }
                @Override public void onPlay() {
                    playByUser("media_session_onPlay");
                }
                @Override public void onPause() {
                    pauseByUser("media_session_onPause");
                }
                @Override public void onSkipToNext() {
                    logEvent("mediaSession onSkipToNext");
                    next();
                }
                @Override public void onSkipToPrevious() {
                    logEvent("mediaSession onSkipToPrevious");
                    previous();
                }
                @Override public void onSeekTo(long pos) {
                    seekTo((int) pos);
                }
                @Override public void onStop() {
                    pauseByUser("media_session_onStop");
                }
            });
            mediaSession.setActive(true);
            syncMediaSession();
        }
        registerLegacyMediaButtonAndRcc("init");
    }

    @SuppressWarnings("deprecation")
    private void registerLegacyMediaButtonAndRcc(String reason) {
        if (Build.VERSION.SDK_INT >= 23 || audioManager == null || mediaButtonComponent == null) return;
        try {
            audioManager.registerMediaButtonEventReceiver(mediaButtonComponent);
            logEvent("registerMediaButtonEventReceiver ok reason=" + reason);
        } catch (Exception e) {
            logEvent("registerMediaButtonEventReceiver err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
        }
        try {
            if (legacyRcc == null) {
                Intent rccIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
                rccIntent.setComponent(mediaButtonComponent);
                PendingIntent rccPi = PendingIntent.getBroadcast(this, 1, rccIntent, PendingIntent.FLAG_UPDATE_CURRENT);
                legacyRcc = new RemoteControlClient(rccPi);
                legacyRcc.setTransportControlFlags(
                        RemoteControlClient.FLAG_KEY_MEDIA_PREVIOUS
                        | RemoteControlClient.FLAG_KEY_MEDIA_PLAY_PAUSE
                        | RemoteControlClient.FLAG_KEY_MEDIA_PLAY
                        | RemoteControlClient.FLAG_KEY_MEDIA_PAUSE
                        | RemoteControlClient.FLAG_KEY_MEDIA_STOP
                        | RemoteControlClient.FLAG_KEY_MEDIA_NEXT);
            }
            audioManager.registerRemoteControlClient(legacyRcc);
            legacyRcc.setPlaybackState(isPlaying()
                    ? RemoteControlClient.PLAYSTATE_PLAYING
                    : RemoteControlClient.PLAYSTATE_PAUSED);
            logEvent("registerRemoteControlClient ok reason=" + reason + " playing=" + isPlaying());
        } catch (Exception e) {
            logEvent("registerRemoteControlClient err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
        }
    }

    private void claimMediaButtonOwnership() {
        boolean msActive = false;
        if (Build.VERSION.SDK_INT >= 21 && mediaSession != null) {
            try {
                mediaSession.setActive(true);
                syncMediaSession();
                msActive = mediaSession.isActive();
            } catch (Exception e) {
                logEvent("claimMediaButtonOwnership ms err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
            }
        }
        logEvent("claimMediaButtonOwnership msActive=" + msActive + " sdk=" + Build.VERSION.SDK_INT + " playing=" + isPlaying());
        registerLegacyMediaButtonAndRcc("claim");
    }

    private void syncMediaSession() {
        if (Build.VERSION.SDK_INT < 21 || mediaSession == null) return;
        boolean playing = isPlaying();
        long actions = PlaybackState.ACTION_PLAY
                | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                | PlaybackState.ACTION_SEEK_TO;
        int sessionState = playing ? PlaybackState.STATE_PLAYING
                : (isPlaybackPending() ? PlaybackState.STATE_BUFFERING : PlaybackState.STATE_PAUSED);
        PlaybackState state = new PlaybackState.Builder()
                .setActions(actions)
                .setState(sessionState, getCurrentPosition(), playing ? 1.0f : 0f)
                .build();
        mediaSession.setPlaybackState(state);

        MediaMetadata.Builder mb = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE,
                        currentTitle.isEmpty() ? "LCL Sound" : currentTitle)
                .putString(MediaMetadata.METADATA_KEY_ARTIST,
                        currentArtist.isEmpty() ? "LCL Sound" : currentArtist)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, getDuration());
        if (!currentAlbum.isEmpty()) {
            mb.putString(MediaMetadata.METADATA_KEY_ALBUM, currentAlbum);
        }
        if (currentCover != null && !currentCover.isRecycled()) {
            mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, currentCover);
        }
        mediaSession.setMetadata(mb.build());
    }

    private void loadTrackMetaAsync(final String path) {
        if (path == null || path.isEmpty() || path.equals(loadedMetaPath)) return;
        loadedMetaPath = path;
        final int seq = metaLoadSeq.incrementAndGet();
        if (metaExecutor.isShutdown()) return;
        try {
            metaExecutor.execute(() -> {
                if (seq != metaLoadSeq.get() || !path.equals(currentPath)) return;
                final MetadataHelper.TrackMeta meta = MetadataHelper.getOrLoadCached(PlayerService.this, path);
                if (seq != metaLoadSeq.get()) return;
                saveHandler.post(() -> {
                    if (seq != metaLoadSeq.get() || !path.equals(currentPath)) {
                        return;
                    }
                    if (meta != null) {
                        if (meta.title != null && !meta.title.trim().isEmpty()) {
                            currentTitle = meta.title.trim();
                        }
                        if (meta.artist != null && !meta.artist.trim().isEmpty()) {
                            currentArtist = meta.artist.trim();
                        }
                        if (meta.album != null && !meta.album.trim().isEmpty()) {
                            currentAlbum = meta.album.trim();
                        }
                        currentCover = (meta.cover != null && !meta.cover.isRecycled()) ? meta.cover : MetadataHelper.getRandomDefaultCover(PlayerService.this);
                        update(lastStatusText);
                    }
                });
            });
        } catch (Exception e) {
            logEvent("metaExecutor submit err=" + e.getClass().getSimpleName());
        }
    }

    private void update(String status) {
        lastStatusText = status == null ? "" : status;
        logEvent("state=" + lastStatusText + " playing=" + isPlaying() + " pos=" + getCurrentPosition());
        syncMediaSession();
        String safeTitle = currentTitle.isEmpty() ? "LCL Sound" : currentTitle;
        String safeSub = (currentArtist.isEmpty() || "LCL Sound".equals(currentArtist))
                ? lastStatusText
                : (currentArtist + (lastStatusText.isEmpty() ? "" : " · " + lastStatusText));
        createNotification(safeSub.isEmpty() ? safeTitle : safeSub);
        sendState();
    }

    private void sendSleepState() {
        Intent i = new Intent(ACTION_SLEEP_STATE);
        i.setPackage(getPackageName());
        i.putExtra("sleepMode", sleepMode);
        i.putExtra("sleepRemainingMs", getSleepRemainingMs());
        i.putExtra("sleepFadeActive", sleepFadeActive);
        i.putExtra("repeatCount", trackRepeatCount);
        i.putExtra("trackStartSeq", trackStartSeq);
        i.putExtra("queueSwitchSeq", queueSwitchSeq);
        sendBroadcast(i);
    }

    private void sendState() {
        sendState(false);
    }

    private void sendState(boolean includeQueue) {
        Intent i = new Intent(ACTION_STATE);
        i.setPackage(getPackageName());
        i.putExtra("title", currentTitle);
        i.putExtra("artist", currentArtist);
        i.putExtra("path", currentPath);
        i.putExtra("nextPath", peekNextPath());
        i.putExtra("playing", isPlaying() || isPlaybackPending());
        i.putExtra("playMode", playMode);
        i.putExtra("position", getCurrentPosition());
        i.putExtra("duration", getDuration());
        ArrayList<String> reportQ = playingTempList ? savedMainQueue : paths;
        int reportIdx = playingTempList ? savedMainQueueIndex : index;
        i.putExtra("queueIndex", reportIdx);
        i.putExtra("activeQueueSource", playingTempList ? activeQueueSource : "");
        i.putExtra("userPaused", userPaused);
        i.putExtra("focusPaused", focusPaused);
        i.putExtra("queueSize", reportQ.size());
        i.putExtra("sleepMode", sleepMode);
        i.putExtra("sleepRemainingMs", getSleepRemainingMs());
        i.putExtra("sleepFadeActive", sleepFadeActive);
        if (includeQueue) {
            i.putStringArrayListExtra("queue", new ArrayList<>(reportQ));
            i.putStringArrayListExtra("favorites", PlaybackPrefs.getFavorites(this));
            if (historyStore != null) {
                i.putStringArrayListExtra("recentPaths", historyStore.getRecentPaths(PlaybackHistoryStore.DEFAULT_LIMIT));
                i.putStringArrayListExtra("mostPlayedPaths", historyStore.getMostPlayedPaths(PlaybackHistoryStore.DEFAULT_LIMIT));
            }
        }
        sendBroadcast(i);
    }


    private void createNotification(String text) {
        String channelId = "lclsound_playback";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(channelId) == null) {
                NotificationChannel ch = new NotificationChannel(
                        channelId, "MAGI 音響控制", NotificationManager.IMPORTANCE_LOW);
                ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
        Intent open = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content = PendingIntent.getActivity(this, 1, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);
        boolean playing = isPlaying() || isPlaybackPending();
        int toggleIcon = playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play;
        String toggleLabel = playing ? "暫停" : "播放";

        String safeTitle = currentTitle.isEmpty() ? "LCL Sound" : currentTitle;
        b.setContentTitle(safeTitle)
                .setContentText(text)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(content)
                .setOngoing(playing)
                .setShowWhen(false);
        if (Build.VERSION.SDK_INT <= 22) {
            // Android 5.1.1 car headunit: crisp single-row centered RemoteViews notification
            RemoteViews rv = new RemoteViews(getPackageName(), R.layout.notification_player_car);
            rv.setTextViewText(R.id.notif_title, safeTitle);
            rv.setTextViewText(R.id.notif_sub, text == null ? "" : text);
            rv.setImageViewResource(R.id.notif_toggle, toggleIcon);
            if (currentCover != null && !currentCover.isRecycled()) {
                rv.setImageViewBitmap(R.id.notif_cover, currentCover);
            } else {
                rv.setImageViewResource(R.id.notif_cover, R.drawable.default_cover_07);
            }
            rv.setOnClickPendingIntent(R.id.notif_prev, actionPending(ACTION_PREV, 2));
            rv.setOnClickPendingIntent(R.id.notif_toggle, actionPending(ACTION_TOGGLE, 3));
            rv.setOnClickPendingIntent(R.id.notif_next, actionPending(ACTION_NEXT, 4));
            b.setContent(rv);
            if (Build.VERSION.SDK_INT >= 21) {
                b.setVisibility(Notification.VISIBILITY_PUBLIC);
                b.setCategory(Notification.CATEGORY_TRANSPORT);
            }
        } else {
            // Android 6.0+ phones: native MediaStyle + album cover largeIcon
            if (currentCover != null && !currentCover.isRecycled()) {
                b.setLargeIcon(currentCover);
            } else {
                if (defaultCoverFallback == null || defaultCoverFallback.isRecycled()) {
                    try {
                        defaultCoverFallback = android.graphics.BitmapFactory.decodeResource(
                                getResources(), R.drawable.default_cover_07);
                    } catch (Throwable ignored) {}
                }
                if (defaultCoverFallback != null && !defaultCoverFallback.isRecycled()) {
                    b.setLargeIcon(defaultCoverFallback);
                }
            }
            boolean isFav = currentPath != null && !currentPath.isEmpty()
                    && PlaybackPrefs.isFavorite(this, currentPath);
            int favIcon = isFav ? R.drawable.ic_notif_heart_filled : R.drawable.ic_notif_heart_outline;
            String favLabel = isFav ? "取消收藏" : "收藏";
            int mediaToggleIcon = playing ? R.drawable.ic_notif_pause : R.drawable.ic_notif_play;
            b.addAction(favIcon, favLabel, actionPending(ACTION_TOGGLE_FAV, 5))
                    .addAction(R.drawable.ic_notif_prev, "上一曲", actionPending(ACTION_PREV, 2))
                    .addAction(mediaToggleIcon, toggleLabel, actionPending(ACTION_TOGGLE, 3))
                    .addAction(R.drawable.ic_notif_next, "下一曲", actionPending(ACTION_NEXT, 4))
                    .addAction(R.drawable.ic_notif_close, "關閉", actionPending(ACTION_STOP_EXIT, 6))
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setCategory(Notification.CATEGORY_TRANSPORT);
            if (mediaSession != null) {
                b.setStyle(new Notification.MediaStyle()
                        .setMediaSession(mediaSession.getSessionToken())
                        .setShowActionsInCompactView(1, 2, 3));
            }
        }
        startForeground(7, b.build());
    }

    private PendingIntent actionPending(String action, int requestCode) {
        Intent i = new Intent(this, PlayerService.class);
        i.setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this, requestCode, i, flags);
    }

    @Override public void onAudioFocusChange(int focusChange) {
        logEvent("onAudioFocusChange change=" + focusChange
                + " mpState=" + mpState + " userPaused=" + userPaused + " focusPaused=" + focusPaused);
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
            // Do NOT persist a system/other-app focus loss as a manual user pause.
            // On FYT car head units, reversing cameras often send AUDIOFOCUS_LOSS instead of TRANSIENT;
            // remember short-window playback + foreground state so AUDIOFOCUS_GAIN restores both.
            boolean wasActive = (player != null && prepared && player.isPlaying()) || pendingPlay;
            stopPlaybackTickers();
            pendingPlay = false;
            cancelFade();
            focusPaused = false;
            if (wasActive && !userPaused && !PlaybackPrefs.isUserPaused(this)) {
                permFocusLossWasPlaying = true;
                lastPermFocusLossElapsedMs = android.os.SystemClock.elapsedRealtime();
                wasUiFrontBeforeFocusLoss = PlaybackPrefs.wasUiRecentlyForeground(this, 4);
            } else {
                permFocusLossWasPlaying = false;
                wasUiFrontBeforeFocusLoss = false;
            }
            if (player != null && prepared) {
                try {
                    if (player.isPlaying()) {
                        PlaybackPrefs.savePlaybackSync(this, currentPath, getCurrentPosition());
                        player.pause();
                        mpState = MP_PAUSED;
                        stopPlaybackTickers();
                    }
                    curVolume = 1.0f;
                    player.setVolume(1.0f, 1.0f);
                } catch (IllegalStateException e) {
                    logEvent("AUDIOFOCUS_LOSS err=" + e.getMessage());
                }
            }
            releaseWakeLock();
            if (permFocusLossWasPlaying) startCarFocusRecoveryProbe("audiofocus_loss");
            update("音訊通道遭搶佔");
            return;
        }
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT && mpState == MP_PREPARING) {
            // Preserve a real pending start while preparation finishes without focus.
            // Do not persist a transient interruption as a user-initiated pause.
            focusPaused = pendingPlay && !userPaused;
            update("外部通訊介入 · 暫掛");
            return;
        }
        if (focusChange == AudioManager.AUDIOFOCUS_GAIN
                && player != null && !prepared && mpState == MP_PREPARING) {
            // Focus can return before MediaPlayer fires onPrepared. Clear the
            // transient gate now; onPrepared will honor the user's pause state.
            if (focusPaused) {
                focusPaused = false;
                claimMediaButtonOwnership();
                logEvent("audio focus regained while preparing; start decision deferred to onPrepared");
            }
            return;
        }
        if (player == null || !prepared) return;
        try {
            if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                stopPlaybackTickers();
                cancelFade();
                if (player.isPlaying()) {
                    PlaybackPrefs.savePlaybackSync(this, currentPath, getCurrentPosition());
                    focusPaused = true;
                    wasUiFrontBeforeFocusLoss = PlaybackPrefs.wasUiRecentlyForeground(this, 4);
                    player.pause();
                    mpState = MP_PAUSED;
                    stopPlaybackTickers();
                    releaseWakeLock();
                    startCarFocusRecoveryProbe("audiofocus_loss_transient");
                    update("外部通訊介入 · 暫掛");
                }
            } else if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                if (player.isPlaying()) {
                    fadeTo(0.28f, null);
                }
            } else if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
                stopCarFocusRecoveryProbe();
                cancelFade();
                curVolume = 1.0f;
                player.setVolume(1.0f, 1.0f);
                long nowGainMs = android.os.SystemClock.elapsedRealtime();
                boolean recentPermLoss = permFocusLossWasPlaying
                        && lastPermFocusLossElapsedMs > 0L
                        && (nowGainMs - lastPermFocusLossElapsedMs) >= 0L
                        && (nowGainMs - lastPermFocusLossElapsedMs) <= FOCUS_LOSS_AUTO_RESUME_WINDOW_MS;
                boolean restoreUiFront = wasUiFrontBeforeFocusLoss;
                if ((focusPaused || recentPermLoss) && !userPaused && !PlaybackPrefs.isUserPaused(this)) {
                    focusPaused = false;
                    permFocusLossWasPlaying = false;
                    wasUiFrontBeforeFocusLoss = false;
                    claimMediaButtonOwnership();
                    if (!player.isPlaying()) {
                        acquireWakeLock();
                        try {
                            player.start();
                            pendingPlay = false;
                            startPlaybackTickers();
                            mpState = MP_STARTED;
                            update("通訊結束 · 恢復輸出");
                            if (restoreUiFront && PlaybackPrefs.isWakeBringToFront(this)) {
                                scheduleBringMainActivityToFront("focus_gain_restore", true, 350L);
                            }
                        } catch (IllegalStateException startError) {
                            pendingPlay = false;
                            mpState = MP_ERROR;
                            releaseWakeLock();
                            logEvent("focus gain restart err=" + startError.getMessage());
                            update("音訊恢復失敗");
                        }
                    } else if (restoreUiFront && PlaybackPrefs.isWakeBringToFront(this)) {
                        scheduleBringMainActivityToFront("focus_gain_front", true, 350L);
                    }
                } else {
                    permFocusLossWasPlaying = false;
                    wasUiFrontBeforeFocusLoss = false;
                    if (!userPaused && !PlaybackPrefs.isUserPaused(this) && player.isPlaying()) {
                        claimMediaButtonOwnership();
                    }
                }
            }
        } catch (IllegalStateException e) {
            logEvent("onAudioFocusChange err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
        }
    }

    @Override public IBinder onBind(Intent intent) { return binder; }

    @Override public void onTaskRemoved(Intent rootIntent) {
        logEvent("onTaskRemoved pid=" + Process.myPid() + " playing=" + isPlaying());
        PlaybackPrefs.setUiInForeground(this, false);
        permFocusLossWasPlaying = false;
        lastPermFocusLossElapsedMs = 0L;
        wasUiFrontBeforeFocusLoss = false;
        stopCarFocusRecoveryProbe();
        if (!currentPath.isEmpty()) {
            PlaybackPrefs.savePlayback(this, currentPath, getCurrentPosition());
        }
        persistMainQueueIfPresent();
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (!isPlaying() && level >= TRIM_MEMORY_BACKGROUND) {
            releaseTrimableCaches("onTrimMemory:" + level);
        } else if (level >= TRIM_MEMORY_RUNNING_CRITICAL) {
            releaseTrimableCaches("onTrimMemory:critical:" + level);
        }
    }

    @Override public void onLowMemory() {
        super.onLowMemory();
        releaseTrimableCaches("onLowMemory");
    }

    private void releaseTrimableCaches(String reason) {
        if (defaultCoverFallback != null) {
            defaultCoverFallback = null;
            logEvent("released defaultCoverFallback cache (" + reason + ")");
        }
    }

    @Override public void onDestroy() {
        stateMachine.onRelease();
        if (wakeLockController != null) wakeLockController.release();
        logEvent("onDestroy pid=" + Process.myPid() + " playing=" + isPlaying());
        stopPlaybackTickers();
        metaLoadSeq.incrementAndGet();
        metaExecutor.shutdownNow();
        cancelSleepTimer(false);
        cancelFade();
        cancelMountRetry();
        cancelBringFront();
        if (!currentPath.isEmpty()) {
            PlaybackPrefs.savePlaybackSync(this, currentPath, getCurrentPosition());
        }
        persistMainQueueIfPresent();
        if (storageReceiver != null) {
            try { unregisterReceiver(storageReceiver); } catch (Exception e) {
                logEvent("unregisterReceiver err=" + e.getClass().getSimpleName());
            }
        }
        if (dynamicMediaButtonReceiver != null) {
            try { unregisterReceiver(dynamicMediaButtonReceiver); } catch (Exception e) {
                logEvent("[DynMBR] unregister err=" + e.getClass().getSimpleName());
            }
            dynamicMediaButtonReceiver = null;
        }
        if (audioBecomingNoisyReceiver != null) {
            try { unregisterReceiver(audioBecomingNoisyReceiver); } catch (Exception e) {
                logEvent("[Noisy] unregister err=" + e.getClass().getSimpleName());
            }
            audioBecomingNoisyReceiver = null;
        }
        if (screenWakeReceiver != null) {
            try { unregisterReceiver(screenWakeReceiver); } catch (Exception e) {
                logEvent("[WakeResume] unregister err=" + e.getClass().getSimpleName());
            }
            screenWakeReceiver = null;
        }
        if (Build.VERSION.SDK_INT >= 21 && mediaSession != null) {
            try {
                mediaSession.setActive(false);
                mediaSession.release();
            } catch (Exception e) {
                logEvent("mediaSession release err=" + e.getClass().getSimpleName());
            }
            mediaSession = null;
        }
        releasePlayer();
        currentCover = null;
        if (Build.VERSION.SDK_INT < 23 && audioManager != null) {
            if (legacyRcc != null) {
                try { audioManager.unregisterRemoteControlClient(legacyRcc); } catch (Exception ignored) {}
                legacyRcc = null;
            }
            if (mediaButtonComponent != null) {
                try { audioManager.unregisterMediaButtonEventReceiver(mediaButtonComponent); } catch (Exception ignored) {}
            }
        }
        abandonAudioFocusCompat();
        if (defaultCoverFallback != null && !defaultCoverFallback.isRecycled()) {
            defaultCoverFallback.recycle();
            defaultCoverFallback = null;
        }
        if (historyStore != null) {
            try { historyStore.close(); } catch (Throwable ignored) {}
            historyStore = null;
        }
        super.onDestroy();
    }
}
