package com.lclsound.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public final class PlaybackPrefs {
    private static final String PREF_NAME = "lclsound_prefs";
    private static final String UI_PREF_NAME = "lclsound_ui_prefs";
    private static final String KEY_UI_LAST_PATH = "ui_last_path";
    private static final String KEY_LAST_PATH = "last_path";
    private static final String KEY_LAST_TITLE = "last_title";
    private static final String KEY_LAST_ARTIST = "last_artist";
    private static final String KEY_LAST_ALBUM = "last_album";
    private static final String KEY_LAST_DURATION_MS = "last_duration_ms";
    private static final String KEY_LAST_PLAYING = "last_playing";
    private static final String KEY_LAST_POS = "last_pos_ms";
    private static final String KEY_PLAY_MODE = "play_mode";
    private static final String KEY_LAST_FOLDER = "last_folder";
    private static final String KEY_QUEUE_JSON = "saved_queue_json";
    private static final String KEY_FAVORITES_JSON = "saved_favorites_json";
    private static final String KEY_QUEUE_INDEX = "saved_queue_index";
    private static final String KEY_ACTIVE_QUEUE_SOURCE = "active_queue_source";
    private static final String KEY_ACTIVE_QUEUE_JSON = "active_queue_json";
    private static final String KEY_ACTIVE_QUEUE_INDEX = "active_queue_index";
    private static final String KEY_MIN_DUR_MS = "min_duration_ms";
    private static final String KEY_AUTO_RESUME = "auto_resume_enabled";
    private static final String KEY_CAR_LITE_MODE = "car_lite_mode_enabled";
    private static final String KEY_CAR_LITE_PREV_ANIM = "car_lite_prev_anim";
    private static final String KEY_CAR_LITE_PREV_BLUR = "car_lite_prev_blur";
    private static final String KEY_CAR_LITE_PREV_STRIPES = "car_lite_prev_stripes";
    private static final String KEY_CAR_LITE_PREV_AT_AUTO = "car_lite_prev_at_auto";
    private static final String KEY_CAR_LITE_HAS_SNAPSHOT = "car_lite_has_snapshot";
    private static final String KEY_LYRIC_SIZE = "lyric_size_level";
    private static final String KEY_AUTO_LYRICS = "auto_online_lyrics";
    private static final String KEY_ANIMATIONS = "animations_enabled";
    private static final String KEY_COMBAT_MODE = "combat_mode_enabled";
    private static final String KEY_EMERGENCY_STRIPES = "emergency_stripes_enabled";
    private static final String KEY_ORIENTATION_MODE = "orientation_mode";
    private static final String KEY_SIMPLIFIED_CHINESE = "simplified_chinese";
    private static final String KEY_SHOW_STATUS_BAR = "show_status_bar";
    private static final String KEY_SHOW_LYRIC_STATUS = "show_lyric_status";
    private static final String KEY_UI_THEME = "ui_theme";
    private static final String KEY_VISUAL_PRESET = "visual_preset";
    private static final String KEY_LIFECYCLE_LOG = "lifecycle_log_enabled";
    private static final String KEY_USER_PAUSED = "user_paused";
    public static final long MAX_LOG_BYTES = 32L * 1024L;

    private PlaybackPrefs() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static SharedPreferences uiPrefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(UI_PREF_NAME, Context.MODE_PRIVATE);
    }

    /** Cross-process authoritative int config via cover_config with one-time legacy migration. */
    private static int getSharedConfigInt(Context ctx, String key, int defaultValue, int minVal, int maxVal) {
        if (ctx == null) return defaultValue;
        int legacy = prefs(ctx).getInt(key, defaultValue);
        int safeLegacy = Math.max(minVal, Math.min(maxVal, legacy));
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            int val = store.getConfigInt(key, -1);
            if (val < 0) {
                store.setConfigInt(key, safeLegacy);
                return safeLegacy;
            }
            return Math.max(minVal, Math.min(maxVal, val));
        }
        return safeLegacy;
    }

    private static void setSharedConfigInt(Context ctx, String key, int value, int minVal, int maxVal) {
        if (ctx == null) return;
        int safe = Math.max(minVal, Math.min(maxVal, value));
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) store.setConfigInt(key, safe);
    }

    /** Cross-process authoritative boolean config via cover_config (0/1, sentinel -1). */
    private static boolean getSharedConfigBool(Context ctx, String key, boolean defaultValue) {
        if (ctx == null) return defaultValue;
        boolean legacy = prefs(ctx).getBoolean(key, defaultValue);
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            int val = store.getConfigInt(key, -1);
            if (val < 0) {
                store.setConfigInt(key, legacy ? 1 : 0);
                return legacy;
            }
            return val != 0;
        }
        return legacy;
    }

    private static void setSharedConfigBool(Context ctx, String key, boolean value) {
        if (ctx == null) return;
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) store.setConfigInt(key, value ? 1 : 0);
    }

    public static void savePlayback(Context ctx, String path, int posMs) {
        if (ctx == null) return;
        prefs(ctx).edit()
                .putString(KEY_LAST_PATH, path == null ? "" : path)
                .putInt(KEY_LAST_POS, Math.max(0, posMs))
                .apply();
    }

    public static void savePlaybackSync(Context ctx, String path, int posMs) {
        if (ctx == null) return;
        prefs(ctx).edit()
                .putString(KEY_LAST_PATH, path == null ? "" : path)
                .putInt(KEY_LAST_POS, Math.max(0, posMs))
                .commit();
    }

    public static void saveQueue(Context ctx, List<String> paths, int index) {
        if (ctx == null) return;
        JSONArray arr = new JSONArray();
        if (paths != null) {
            for (String p : paths) {
                if (p != null && !p.isEmpty()) arr.put(p);
            }
        }
        prefs(ctx).edit()
                .putString(KEY_QUEUE_JSON, arr.toString())
                .putInt(KEY_QUEUE_INDEX, Math.max(0, index))
                .apply();
    }

    public static ArrayList<String> getSavedQueue(Context ctx) {
        ArrayList<String> list = new ArrayList<>();
        if (ctx == null) return list;
        String raw = prefs(ctx).getString(KEY_QUEUE_JSON, "");
        if (raw == null || raw.isEmpty()) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String p = arr.optString(i, "");
                if (!p.isEmpty()) list.add(p);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static int getSavedQueueIndex(Context ctx) {
        return prefs(ctx).getInt(KEY_QUEUE_INDEX, 0);
    }

    public static void saveActiveTempQueue(Context ctx, String source, List<String> paths, int index) {
        if (ctx == null) return;
        String src = (source == null || source.trim().isEmpty()) ? "temp" : source.trim();
        JSONArray arr = new JSONArray();
        if (paths != null) {
            for (String p : paths) {
                if (p != null && !p.isEmpty()) arr.put(p);
            }
        }
        prefs(ctx).edit()
                .putString(KEY_ACTIVE_QUEUE_SOURCE, src)
                .putString(KEY_ACTIVE_QUEUE_JSON, arr.toString())
                .putInt(KEY_ACTIVE_QUEUE_INDEX, Math.max(0, index))
                .commit();
    }

    public static void clearActiveTempQueue(Context ctx) {
        if (ctx == null) return;
        prefs(ctx).edit()
                .putString(KEY_ACTIVE_QUEUE_SOURCE, "main")
                .remove(KEY_ACTIVE_QUEUE_JSON)
                .remove(KEY_ACTIVE_QUEUE_INDEX)
                .commit();
    }

    public static String getActiveQueueSource(Context ctx) {
        if (ctx == null) return "main";
        String s = prefs(ctx).getString(KEY_ACTIVE_QUEUE_SOURCE, "main");
        return (s == null || s.trim().isEmpty()) ? "main" : s.trim();
    }

    public static ArrayList<String> getActiveTempQueue(Context ctx) {
        ArrayList<String> list = new ArrayList<>();
        if (ctx == null) return list;
        String raw = prefs(ctx).getString(KEY_ACTIVE_QUEUE_JSON, "");
        if (raw == null || raw.isEmpty()) return list;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String p = arr.optString(i, "");
                if (!p.isEmpty()) list.add(p);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static int getActiveTempQueueIndex(Context ctx) {
        return prefs(ctx).getInt(KEY_ACTIVE_QUEUE_INDEX, 0);
    }

    public static ArrayList<String> getFavorites(Context ctx) {
        ArrayList<String> out = new ArrayList<>();
        String raw = prefs(ctx).getString(KEY_FAVORITES_JSON, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String p = arr.optString(i, "");
                if (!p.isEmpty() && !out.contains(p)) out.add(p);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void saveFavorites(Context ctx, List<String> paths) {
        JSONArray arr = new JSONArray();
        if (paths != null) {
            for (String p : paths) {
                if (p != null && !p.isEmpty()) arr.put(p);
            }
        }
        prefs(ctx).edit().putString(KEY_FAVORITES_JSON, arr.toString()).apply();
    }

    public static boolean isFavorite(Context ctx, String path) {
        if (path == null || path.isEmpty()) return false;
        return getFavorites(ctx).contains(path);
    }

    public static boolean toggleFavorite(Context ctx, String path) {
        if (path == null || path.isEmpty()) return false;
        ArrayList<String> favs = getFavorites(ctx);
        boolean added;
        if (favs.contains(path)) {
            favs.remove(path);
            added = false;
        } else {
            favs.add(0, path);
            added = true;
        }
        saveFavorites(ctx, favs);
        return added;
    }

    public static void clearFavorites(Context ctx) {
        if (ctx == null) return;
        prefs(ctx).edit().remove(KEY_FAVORITES_JSON).commit();
    }

    public static void savePlayMode(Context ctx, int mode) {
        if (ctx == null) return;
        prefs(ctx).edit().putInt(KEY_PLAY_MODE, mode).apply();
    }

    public static void saveLastFolder(Context ctx, String folderPath) {
        if (ctx == null) return;
        uiPrefs(ctx).edit().putString(KEY_LAST_FOLDER, folderPath == null ? "" : folderPath).apply();
    }

    public static String getLastPath(Context ctx) {
        return prefs(ctx).getString(KEY_LAST_PATH, "");
    }

    public static int getLastPosition(Context ctx) {
        return prefs(ctx).getInt(KEY_LAST_POS, 0);
    }

    public static String getLastTrackPathForUi(Context ctx) {
        if (ctx == null) return "";
        String uiPath = uiPrefs(ctx).getString(KEY_UI_LAST_PATH, "");
        if (uiPath != null && !uiPath.isEmpty()) return uiPath;
        return prefs(ctx).getString(KEY_LAST_PATH, "");
    }

    public static void saveLastTrackMeta(Context ctx, String path, String title, String artist, String album, int durationMs) {
        if (ctx == null || path == null || path.isEmpty()) return;
        uiPrefs(ctx).edit()
                .putString(KEY_UI_LAST_PATH, path)
                .putString(KEY_LAST_TITLE, title == null ? "" : title)
                .putString(KEY_LAST_ARTIST, artist == null ? "" : artist)
                .putString(KEY_LAST_ALBUM, album == null ? "" : album)
                .putInt(KEY_LAST_DURATION_MS, Math.max(0, durationMs))
                .apply();
    }

    public static String getLastTitle(Context ctx) {
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_TITLE)) return up.getString(KEY_LAST_TITLE, "");
        return prefs(ctx).getString(KEY_LAST_TITLE, "");
    }

    public static String getLastArtist(Context ctx) {
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_ARTIST)) return up.getString(KEY_LAST_ARTIST, "");
        return prefs(ctx).getString(KEY_LAST_ARTIST, "");
    }

    public static String getLastAlbum(Context ctx) {
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_ALBUM)) return up.getString(KEY_LAST_ALBUM, "");
        return prefs(ctx).getString(KEY_LAST_ALBUM, "");
    }

    public static int getLastDurationMs(Context ctx) {
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_DURATION_MS)) return up.getInt(KEY_LAST_DURATION_MS, 0);
        return prefs(ctx).getInt(KEY_LAST_DURATION_MS, 0);
    }

    public static void setLastPlaying(Context ctx, boolean playing) {
        if (ctx == null) return;
        uiPrefs(ctx).edit().putBoolean(KEY_LAST_PLAYING, playing).apply();
    }

    public static boolean getLastPlaying(Context ctx) {
        if (ctx == null) return false;
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_PLAYING)) return up.getBoolean(KEY_LAST_PLAYING, false);
        return prefs(ctx).getBoolean(KEY_LAST_PLAYING, false);
    }

    public static int getPlayMode(Context ctx) {
        return prefs(ctx).getInt(KEY_PLAY_MODE, 0);
    }

    public static String getLastFolder(Context ctx) {
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_FOLDER)) return up.getString(KEY_LAST_FOLDER, "");
        return prefs(ctx).getString(KEY_LAST_FOLDER, "");
    }

    public static long getMinDurationMs(Context ctx) {
        if (ctx == null) return LibraryScanner.MIN_DURATION_MS;
        long legacy = prefs(ctx).getLong(KEY_MIN_DUR_MS, LibraryScanner.MIN_DURATION_MS);
        int safeLegacy = (int) Math.max(0L, Math.min((long) Integer.MAX_VALUE, legacy));
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            int val = store.getConfigInt(KEY_MIN_DUR_MS, -1);
            if (val < 0) {
                store.setConfigInt(KEY_MIN_DUR_MS, safeLegacy);
                return safeLegacy;
            }
            return val;
        }
        return safeLegacy;
    }

    public static void setMinDurationMs(Context ctx, long ms) {
        if (ctx == null) return;
        int safe = (int) Math.max(0L, Math.min((long) Integer.MAX_VALUE, ms));
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) store.setConfigInt(KEY_MIN_DUR_MS, safe);
    }

    public static boolean isAutoResume(Context ctx) {
        return getSharedConfigBool(ctx, KEY_AUTO_RESUME, true);
    }

    private static final String KEY_WAKE_BRING_TO_FRONT = "wake_bring_to_front";
    private static final String KEY_UI_IN_FOREGROUND = "ui_in_foreground";
    private static final String KEY_UI_LAST_PAUSE_ELAPSED = "ui_last_pause_elapsed_ms";

    public static boolean isUiInForeground(Context ctx) {
        return getSharedConfigBool(ctx, KEY_UI_IN_FOREGROUND, false);
    }

    public static void setUiInForeground(Context ctx, boolean inForeground) {
        setSharedConfigBool(ctx, KEY_UI_IN_FOREGROUND, inForeground);
        if (!inForeground) {
            setSharedConfigInt(ctx, KEY_UI_LAST_PAUSE_ELAPSED, (int) (android.os.SystemClock.elapsedRealtime() / 1000L), 0, Integer.MAX_VALUE);
        }
    }

    /** Clears persisted UI foreground markers across cold boots so elapsedRealtime never wraps stale. */
    public static void clearUiForegroundSnapshot(Context ctx) {
        setSharedConfigBool(ctx, KEY_UI_IN_FOREGROUND, false);
        setSharedConfigInt(ctx, KEY_UI_LAST_PAUSE_ELAPSED, -1, -1, Integer.MAX_VALUE);
    }

    /** True if UI is currently foreground or left foreground within the last maxSeconds (e.g. reverse camera). */
    public static boolean wasUiRecentlyForeground(Context ctx, int maxSeconds) {
        if (isUiInForeground(ctx)) return true;
        int lastSec = getSharedConfigInt(ctx, KEY_UI_LAST_PAUSE_ELAPSED, -1, -1, Integer.MAX_VALUE);
        if (lastSec < 0) return false;
        int nowSec = (int) (android.os.SystemClock.elapsedRealtime() / 1000L);
        int diff = nowSec - lastSec;
        return diff >= 0 && diff <= maxSeconds;
    }

    public static void setAutoResume(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_AUTO_RESUME, enabled);
    }

    /** Independent wake-to-front option (carLite flavor only; defaults ON when Car Lite is enabled, OFF otherwise). */
    public static boolean isWakeBringToFront(Context ctx) {
        if (!BuildConfig.HAS_CAR_LITE_MODE) return false;
        return getSharedConfigBool(ctx, KEY_WAKE_BRING_TO_FRONT, isCarLiteMode(ctx));
    }

    public static void setWakeBringToFront(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_WAKE_BRING_TO_FRONT, enabled);
    }

    public static boolean isCarLiteMode(Context ctx) {
        if (!BuildConfig.HAS_CAR_LITE_MODE) return false;
        return getSharedConfigBool(ctx, KEY_CAR_LITE_MODE, true);
    }

    public static void updateCarLiteSnapshotAnimIfActive(Context ctx, boolean anim) {
        if (isCarLiteMode(ctx) && getSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, false)) {
            setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_ANIM, anim);
        }
    }

    public static void updateCarLiteSnapshotBlurIfActive(Context ctx, boolean blur) {
        if (isCarLiteMode(ctx) && getSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, false)) {
            setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_BLUR, blur);
        }
    }

    public static void updateCarLiteSnapshotStripesIfActive(Context ctx, boolean stripes) {
        if (isCarLiteMode(ctx) && getSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, false)) {
            setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_STRIPES, stripes);
        }
    }

    public static void updateCarLiteSnapshotAtAutoIfActive(Context ctx, boolean atAuto) {
        if (isCarLiteMode(ctx) && getSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, false)) {
            setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_AT_AUTO, atAuto);
        }
    }

    public static void setCarLiteMode(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_CAR_LITE_MODE, enabled);
    }

    public static void saveCarLiteSnapshot(Context ctx, boolean anim, boolean blur, boolean stripes, boolean atAuto) {
        setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_ANIM, anim);
        setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_BLUR, blur);
        setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_STRIPES, stripes);
        setSharedConfigBool(ctx, KEY_CAR_LITE_PREV_AT_AUTO, atAuto);
        setSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, true);
    }

    public static boolean[] consumeCarLiteSnapshot(Context ctx) {
        if (!getSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, false)) {
            return null;
        }
        boolean[] snap = new boolean[] {
            getSharedConfigBool(ctx, KEY_CAR_LITE_PREV_ANIM, true),
            getSharedConfigBool(ctx, KEY_CAR_LITE_PREV_BLUR, true),
            getSharedConfigBool(ctx, KEY_CAR_LITE_PREV_STRIPES, true),
            getSharedConfigBool(ctx, KEY_CAR_LITE_PREV_AT_AUTO, false)
        };
        setSharedConfigBool(ctx, KEY_CAR_LITE_HAS_SNAPSHOT, false);
        return snap;
    }

    public static int getLyricSizeLevel(Context ctx) {
        return getSharedConfigInt(ctx, KEY_LYRIC_SIZE, 0, 0, 2);
    }

    public static void setLyricSizeLevel(Context ctx, int level) {
        setSharedConfigInt(ctx, KEY_LYRIC_SIZE, level, 0, 2);
    }

    public static boolean isAutoOnlineLyrics(Context ctx) {
        return getSharedConfigBool(ctx, KEY_AUTO_LYRICS, true);
    }

    public static void setAutoOnlineLyrics(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_AUTO_LYRICS, enabled);
    }

    public static boolean isAnimationsEnabled(Context ctx) {
        return getSharedConfigBool(ctx, KEY_ANIMATIONS, true);
    }

    public static void setAnimationsEnabled(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_ANIMATIONS, enabled);
    }

    public static boolean isCombatMode(Context ctx) {
        return getSharedConfigBool(ctx, KEY_COMBAT_MODE, false);
    }

    public static void setCombatMode(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_COMBAT_MODE, enabled);
    }

    public static boolean isEmergencyStripes(Context ctx) {
        return getSharedConfigBool(ctx, KEY_EMERGENCY_STRIPES, false);
    }

    public static void setEmergencyStripes(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_EMERGENCY_STRIPES, enabled);
    }

    public static int getOrientationMode(Context ctx) {
        if (ctx == null) return 0;
        int legacy = prefs(ctx).getInt(KEY_ORIENTATION_MODE, 0);
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            int val = store.getConfigInt(KEY_ORIENTATION_MODE, -1);
            if (val < 0) {
                // One-time seamless migration from legacy SharedPreferences
                store.setConfigInt(KEY_ORIENTATION_MODE, Math.max(0, Math.min(2, legacy)));
                return Math.max(0, Math.min(2, legacy));
            }
            return Math.max(0, Math.min(2, val));
        }
        return Math.max(0, Math.min(2, legacy));
    }

    public static void setOrientationMode(Context ctx, int mode) {
        if (ctx == null) return;
        int safe = Math.max(0, Math.min(2, mode));
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) store.setConfigInt(KEY_ORIENTATION_MODE, safe);
    }

    public static boolean isSimplifiedChinese(Context ctx) {
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            return store.getConfigInt(KEY_SIMPLIFIED_CHINESE, 0) == 1;
        }
        return false;
    }

    public static void setSimplifiedChinese(Context ctx, boolean enabled) {
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            store.setConfigInt(KEY_SIMPLIFIED_CHINESE, enabled ? 1 : 0);
        }
    }

    public static boolean isShowStatusBar(Context ctx) {
        return getSharedConfigBool(ctx, KEY_SHOW_STATUS_BAR, true);
    }

    public static void setShowStatusBar(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_SHOW_STATUS_BAR, enabled);
    }

    public static boolean isShowLyricStatus(Context ctx) {
        return getSharedConfigBool(ctx, KEY_SHOW_LYRIC_STATUS, true);
    }

    public static void setShowLyricStatus(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_SHOW_LYRIC_STATUS, enabled);
    }

    public static int getUiTheme(Context ctx) {
        return getSharedConfigInt(ctx, KEY_UI_THEME, 0, 0, 2);
    }

    public static void setUiTheme(Context ctx, int theme) {
        setSharedConfigInt(ctx, KEY_UI_THEME, theme, 0, 2);
    }

    /** V210 curated scene preset: -1=custom, 0=Night Drive, 1=Immersive Disc, 2=OLED Minimal. */
    public static int getVisualPreset(Context ctx) {
        return getSharedConfigInt(ctx, KEY_VISUAL_PRESET, 1, -1, 2);
    }

    public static void setVisualPreset(Context ctx, int preset) {
        setSharedConfigInt(ctx, KEY_VISUAL_PRESET, preset, -1, 2);
    }

    public static boolean isLifecycleLogEnabled(Context ctx) {
        if (ctx == null) return false;
        boolean legacy = prefs(ctx).getBoolean(KEY_LIFECYCLE_LOG, false);
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) {
            int val = store.getConfigInt(KEY_LIFECYCLE_LOG, -1);
            if (val < 0) {
                // One-time seamless migration from legacy SharedPreferences
                store.setConfigInt(KEY_LIFECYCLE_LOG, legacy ? 1 : 0);
                return legacy;
            }
            return val != 0;
        }
        return legacy;
    }

    public static void setLifecycleLogEnabled(Context ctx, boolean enabled) {
        if (ctx == null) return;
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) store.setConfigInt(KEY_LIFECYCLE_LOG, enabled ? 1 : 0);
    }

    /** User pause is read by the UI process and :playback/receiver processes; SQLite is authoritative. */
    public static boolean isUserPaused(Context ctx) {
        return getSharedConfigBool(ctx, KEY_USER_PAUSED, false);
    }

    public static void setUserPaused(Context ctx, boolean paused) {
        setSharedConfigBool(ctx, KEY_USER_PAUSED, paused);
    }

    public static boolean isPathUnderMount(String filePath, String mountPath) {
        if (filePath == null || filePath.isEmpty() || mountPath == null || mountPath.isEmpty()) {
            return false;
        }
        String normMount = mountPath.endsWith("/") && mountPath.length() > 1
                ? mountPath.substring(0, mountPath.length() - 1) : mountPath;
        return filePath.equals(normMount) || filePath.startsWith(normMount + "/");
    }

    public static void appendLifecycleLog(Context ctx, String tag, String msg) {
        String safeTag = (tag == null || tag.isEmpty()) ? "LCLSound" : tag;
        String line = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(new Date())
                + " [pid=" + Process.myPid() + "] [" + safeTag + "] " + msg;
        Log.i(safeTag, line);
        if (ctx == null || !isLifecycleLogEnabled(ctx)) return;
        try {
            File dir = ctx.getExternalFilesDir(null);
            if (dir == null) dir = ctx.getFilesDir();
            if (dir == null) return;
            File logFile = new File(dir, "lifecycle.log");
            boolean append = !logFile.exists() || logFile.length() < MAX_LOG_BYTES;
            FileWriter fw = new FileWriter(logFile, append);
            try {
                fw.write(line + "\n");
            } finally {
                fw.close();
            }
        } catch (Exception e) {
            Log.w(safeTag, "lifecycle.log write failed: " + e.getClass().getSimpleName());
        }
    }

    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String OFFSET_PREFS_NAME = "lclsound_lyric_offsets";
    public static final int MAX_LYRIC_OFFSET_MS = 120_000;

    public static int getLyricOffsetMs(Context ctx, String path) {
        if (ctx == null || path == null || path.isEmpty()) return 0;
        return ctx.getSharedPreferences(OFFSET_PREFS_NAME, Context.MODE_PRIVATE)
                .getInt("o_" + path, 0);
    }

    public static void setLyricOffsetMs(Context ctx, String path, int offsetMs) {
        if (ctx == null || path == null || path.isEmpty()) return;
        int clamped = Math.max(-MAX_LYRIC_OFFSET_MS, Math.min(MAX_LYRIC_OFFSET_MS, offsetMs));
        SharedPreferences.Editor ed = ctx.getSharedPreferences(OFFSET_PREFS_NAME, Context.MODE_PRIVATE).edit();
        if (clamped == 0) {
            ed.remove("o_" + path);
        } else {
            ed.putInt("o_" + path, clamped);
        }
        ed.apply();
    }

    private static final String BLACKLIST_PREFS_NAME = "lclsound_lyric_blacklist";

    public static boolean isLyricAutoSearchBlocked(Context ctx, String path) {
        if (ctx == null || path == null || path.isEmpty()) return false;
        return ctx.getSharedPreferences(BLACKLIST_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean("b_" + path, false);
    }

    public static void setLyricAutoSearchBlocked(Context ctx, String path, boolean blocked) {
        if (ctx == null || path == null || path.isEmpty()) return;
        SharedPreferences.Editor ed = ctx.getSharedPreferences(BLACKLIST_PREFS_NAME, Context.MODE_PRIVATE).edit();
        if (blocked) {
            ed.putBoolean("b_" + path, true);
        } else {
            ed.remove("b_" + path);
        }
        ed.apply();
    }

    public static boolean isNightMode(Context ctx) {
        return getSharedConfigBool(ctx, KEY_NIGHT_MODE, false);
    }

    public static void setNightMode(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_NIGHT_MODE, enabled);
    }

    private static final String KEY_AMBIENT_BLUR = "ambient_blur_enabled";

    public static boolean isAmbientBlurEnabled(Context ctx) {
        return getSharedConfigBool(ctx, KEY_AMBIENT_BLUR, true);
    }

    public static void setAmbientBlurEnabled(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_AMBIENT_BLUR, enabled);
    }

    private static final String KEY_AMBIENT_STYLE = "ambient_backdrop_style";

    /** Backdrop visual style: 0=柔光模糊, 1=流光極光 (default), 2=戰術網格. Available in both full and carLite flavors. */
    public static int getAmbientStyle(Context ctx) {
        return getSharedConfigInt(ctx, KEY_AMBIENT_STYLE, 1, 0, 2);
    }

    public static void setAmbientStyle(Context ctx, int style) {
        setSharedConfigInt(ctx, KEY_AMBIENT_STYLE, style, 0, 2);
    }

    private static final String KEY_RING_STYLE = "disc_ring_style";
    public static final int RING_STYLE_CLASSIC = 0;
    public static final int RING_STYLE_LIQUID_GLASS = 1;
    public static final int RING_STYLE_FLOATING_HALO = 2;
    public static final int RING_STYLE_CERAMIC = 3;

    /** V311 Less is More: ring material locked to 懸浮光暈 (RING_STYLE_FLOATING_HALO = 2). */
    public static int getRingStyle(Context ctx) {
        return RING_STYLE_FLOATING_HALO;
    }

    public static void setRingStyle(Context ctx, int style) {
        setSharedConfigInt(ctx, KEY_RING_STYLE, RING_STYLE_FLOATING_HALO, 0, 3);
    }

    private static final String KEY_AT_AUTO_DEPLOY = "at_field_auto_deploy";

    /** V313: Track-switch AT Field auto-deploy removed. */
    public static boolean isAtFieldAutoDeployEnabled(Context ctx) {
        return false;
    }

    public static void setAtFieldAutoDeployEnabled(Context ctx, boolean enabled) {
        // Removed in V313 — no-op
    }

    public static final int AT_FIELD_STYLE_ABSOLUTE_BARRIER = 0;
    public static final int AT_FIELD_STYLE_CLASSIC = 1;
    public static final int AT_FIELD_STYLE_BREACH = 2;
    private static final String KEY_AT_FIELD_STYLE = "at_field_style";

    /** V311 Less is More: AT Field style bound to EVA unit theme (01=絕對屏障, 02=撕裂突破, 00=經典力場). */
    public static int atFieldStyleForTheme(int themeId) {
        if (themeId == EvaThemeViews.THEME_UNIT_01) return AT_FIELD_STYLE_ABSOLUTE_BARRIER;
        if (themeId == EvaThemeViews.THEME_UNIT_02) return AT_FIELD_STYLE_BREACH;
        return AT_FIELD_STYLE_CLASSIC;
    }

    public static int getAtFieldStyle(Context ctx) {
        return atFieldStyleForTheme(getUiTheme(ctx));
    }

    public static void setAtFieldStyle(Context ctx, int style) {
        setSharedConfigInt(ctx, KEY_AT_FIELD_STYLE, style, 0, 2);
    }

    private static final String KEY_SEEKBAR_STYLE = "seekbar_style";

    /** V311 Less is More: seek bar style locked to 懸浮軌 (0). */
    public static int getSeekBarStyle(Context ctx) {
        return 0;
    }

    public static void setSeekBarStyle(Context ctx, int style) {
        setSharedConfigInt(ctx, KEY_SEEKBAR_STYLE, 0, 0, 3);
    }

    private static final String KEY_LAST_VER_CODE = "last_seen_ver_code";
    private static final String KEY_LAST_VER_NAME = "last_seen_ver_name";

    public static int getLastSeenVersionCode(Context ctx) {
        if (ctx == null) return 0;
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_VER_CODE)) return up.getInt(KEY_LAST_VER_CODE, 0);
        return prefs(ctx).getInt(KEY_LAST_VER_CODE, 0);
    }

    public static String getLastSeenVersionName(Context ctx) {
        if (ctx == null) return "";
        SharedPreferences up = uiPrefs(ctx);
        if (up.contains(KEY_LAST_VER_NAME)) return up.getString(KEY_LAST_VER_NAME, "");
        return prefs(ctx).getString(KEY_LAST_VER_NAME, "");
    }

    public static void saveLastSeenVersion(Context ctx, int code, String name) {
        if (ctx == null) return;
        uiPrefs(ctx).edit()
                .putInt(KEY_LAST_VER_CODE, code)
                .putString(KEY_LAST_VER_NAME, name == null ? "" : name)
                .apply();
    }

    private static final String KEY_DSS_EPILOGUE_UNLOCKED = "dss_epilogue_unlocked";

    public static boolean isEpilogueUnlocked(Context ctx) {
        if (ctx == null) return false;
        return prefs(ctx).getBoolean(KEY_DSS_EPILOGUE_UNLOCKED, false);
    }

    public static void setEpilogueUnlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        prefs(ctx).edit().putBoolean(KEY_DSS_EPILOGUE_UNLOCKED, unlocked).commit();
    }

    // MAGI RANDOM ARCHIVE｜隨機檔案映像 (3-mode: 0=原始優先, 1=三機彩蛋 20% 預設, 2=NERV 強制)
    public static final int COVER_MODE_ORIGINAL = 0;
    public static final int COVER_MODE_EGG = 1;
    public static final int COVER_MODE_FORCE_NERV = 2;
    private static final String KEY_COVER_DISPLAY_MODE = "cover_display_mode";

    public static int getCoverDisplayMode(Context ctx) {
        if (ctx == null) return COVER_MODE_EGG;
        int fallback = prefs(ctx).getInt(KEY_COVER_DISPLAY_MODE, COVER_MODE_EGG);
        if (fallback < COVER_MODE_ORIGINAL || fallback > COVER_MODE_FORCE_NERV) fallback = COVER_MODE_EGG;
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        int m = store != null ? store.getCoverDisplayMode(fallback) : fallback;
        if (m < COVER_MODE_ORIGINAL || m > COVER_MODE_FORCE_NERV) return COVER_MODE_EGG;
        return m;
    }

    public static void setCoverDisplayMode(Context ctx, int mode) {
        if (ctx == null) return;
        int safe = Math.max(COVER_MODE_ORIGINAL, Math.min(COVER_MODE_FORCE_NERV, mode));
        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null) store.setCoverDisplayMode(safe);
    }

    // === V250 Audio Engine 1.0 (cross-process safe via shared SQLite config) ===
    private static final String KEY_LOUDNESS_NORM_ENABLED = "audio_loudness_norm_enabled";
    private static final String KEY_GAPLESS_ENABLED = "audio_gapless_enabled";
    private static final String KEY_CROSSFADE_SECONDS = "audio_crossfade_seconds";

    public static boolean isLoudnessNormEnabled(Context ctx) {
        return getSharedConfigBool(ctx, KEY_LOUDNESS_NORM_ENABLED, true);
    }

    public static void setLoudnessNormEnabled(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_LOUDNESS_NORM_ENABLED, enabled);
    }

    public static boolean isGaplessEnabled(Context ctx) {
        return getSharedConfigBool(ctx, KEY_GAPLESS_ENABLED, true);
    }

    public static void setGaplessEnabled(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_GAPLESS_ENABLED, enabled);
    }

    public static int getCrossfadeSeconds(Context ctx) {
        return getSharedConfigInt(ctx, KEY_CROSSFADE_SECONDS, 0, 0, 10);
    }

    public static void setCrossfadeSeconds(Context ctx, int seconds) {
        setSharedConfigInt(ctx, KEY_CROSSFADE_SECONDS, seconds, 0, 10);
    }

    // === V251 Audio Engine 1.1: Native 5-band EQ & ISO 226:2023 Loudness Compensation ===
    private static final String KEY_EQ_PRESET = "audio_eq_preset";
    private static final String KEY_ISO226_LOUDNESS = "audio_iso226_loudness_enabled";

    public static int getEqPreset(Context ctx) {
        return getSharedConfigInt(ctx, KEY_EQ_PRESET, 0, 0, 4);
    }

    public static void setEqPreset(Context ctx, int preset) {
        setSharedConfigInt(ctx, KEY_EQ_PRESET, preset, 0, 4);
    }

    public static boolean isIso226LoudnessEnabled(Context ctx) {
        return getSharedConfigBool(ctx, KEY_ISO226_LOUDNESS, false);
    }

    public static void setIso226LoudnessEnabled(Context ctx, boolean enabled) {
        setSharedConfigBool(ctx, KEY_ISO226_LOUDNESS, enabled);
    }

    private static final String KEY_IMMERSIVE_MUSIC_MODE = "immersive_music_mode";
    private static final String KEY_RIGHT_PANEL_PAGE = "right_panel_page";

    public static boolean isImmersiveMusicMode(Context ctx) {
        return prefs(ctx).getBoolean(KEY_IMMERSIVE_MUSIC_MODE, false);
    }

    public static void setImmersiveMusicMode(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_IMMERSIVE_MUSIC_MODE, enabled).apply();
    }

    public static int getRightPanelPage(Context ctx) {
        int v = prefs(ctx).getInt(KEY_RIGHT_PANEL_PAGE, 0);
        return (v == 1) ? 1 : 0;
    }

    public static void setRightPanelPage(Context ctx, int page) {
        prefs(ctx).edit().putInt(KEY_RIGHT_PANEL_PAGE, page == 1 ? 1 : 0).apply();
    }

    private static final String KEY_LIST_SWITCH_ANIM = "inline_list_switch_anim";

    /** 0=A(雷達鎖定), 1=B(能量橫掃), 2=C(終端微彈), 3=A+B(雙重鎖定) */
    public static int getInlineListSwitchAnim(Context ctx) {
        int v = prefs(ctx).getInt(KEY_LIST_SWITCH_ANIM, 0);
        return (v >= 0 && v <= 3) ? v : 0;
    }

    public static void setInlineListSwitchAnim(Context ctx, int mode) {
        int m = (mode >= 0 && mode <= 3) ? mode : 0;
        prefs(ctx).edit().putInt(KEY_LIST_SWITCH_ANIM, m).apply();
    }

    private static final String KEY_DISC_SWIPE_ANIM = "disc_swipe_anim";

    /** 0=粒子消散, 1=絲滑滾走 */
    public static int getDiscSwipeAnim(Context ctx) {
        int v = prefs(ctx).getInt(KEY_DISC_SWIPE_ANIM, 0);
        return (v == 1) ? 1 : 0;
    }

    public static void setDiscSwipeAnim(Context ctx, int mode) {
        prefs(ctx).edit().putInt(KEY_DISC_SWIPE_ANIM, mode == 1 ? 1 : 0).apply();
    }

    private static final String KEY_USER_EFFECT_OVERRIDES = "user_effect_overrides";

    public static boolean isEffectCustomized(Context ctx, String effectKey) {
        if (effectKey == null || effectKey.isEmpty()) return false;
        String raw = prefs(ctx).getString(KEY_USER_EFFECT_OVERRIDES, "");
        if (raw == null || raw.isEmpty()) return false;
        String[] parts = raw.split(",");
        for (String p : parts) {
            if (effectKey.equals(p)) return true;
        }
        return false;
    }

    public static void markEffectCustomized(Context ctx, String effectKey) {
        if (effectKey == null || effectKey.isEmpty()) return;
        if (isEffectCustomized(ctx, effectKey)) return;
        String raw = prefs(ctx).getString(KEY_USER_EFFECT_OVERRIDES, "");
        String next = (raw == null || raw.isEmpty()) ? effectKey : (raw + "," + effectKey);
        prefs(ctx).edit().putString(KEY_USER_EFFECT_OVERRIDES, next).apply();
    }
}
