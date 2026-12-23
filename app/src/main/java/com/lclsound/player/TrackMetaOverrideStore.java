package com.lclsound.player;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Lightweight cross-process SQLite store for user-edited local track metadata overrides.
 * - Never modifies original audio files (safe on Android 15 Scoped Storage & read-only USB drives).
 * - Stores only optional title/artist/album strings keyed by track path.
 * - Used by MetadataHelper.load(), loadLyricsLookupMeta(), and playlist display.
 */
public final class TrackMetaOverrideStore extends SQLiteOpenHelper {
    private static final String DB_NAME = "lcl_track_overrides.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "track_overrides";
    private static final String TAG = "TrackMetaOverride";

    private static final Pattern VIDEO_BRACKET_RE = Pattern.compile(
            "(?i)(\\[[^\\]]*(official|mv|pv|lyric|audio|live|hd|4k|1080p|720p|60fps|flac|mp3|hi-?res|ver\\.?|full|short|cover|sub|cc)[^\\]]*\\]"
                    + "|【[^】]*(official|官方|完整版|高清|無損|无损|4k|1080p|60fps|mv|pv|歌詞|歌词|純享|纯享|現場|现场|翻唱|試聽|试听|伴奏|動態|动态)[^】]*】"
                    + "|\\([^)]*(official|mv|pv|lyric|audio|hd|4k|1080p|720p|60fps|ver\\.?|full\\s*ver)[^)]*\\)"
                    + "|（[^）]*(official|官方|完整版|高清|無損|无损|4k|1080p|60fps|mv|pv|歌詞|歌词|純享|纯享|現場|现场)[^）]*）"
                    + "|\\bBV[0-9A-Za-z]{8,12}\\b"
                    + "|\\bav\\d{5,12}\\b"
                    + "|\\b(?:4k|1080p|720p|60fps|hi-?res|flac|mp3|aac|m4a)\\b)");
    private static final Pattern MULTI_SPACE_RE = Pattern.compile("\\s{2,}");
    private static final Pattern EDGE_PUNCT_RE = Pattern.compile("^[\\s_\\-–—·•]+|[\\s_\\-–—·•]+$");

    public static final class Record {
        public final String path;
        public final String title;
        public final String artist;
        public final String album;
        public final long updatedAt;

        public Record(String path, String title, String artist, String album, long updatedAt) {
            this.path = path == null ? "" : path;
            this.title = title == null ? "" : title.trim();
            this.artist = artist == null ? "" : artist.trim();
            this.album = album == null ? "" : album.trim();
            this.updatedAt = updatedAt;
        }

        public boolean hasAny() {
            return !title.isEmpty() || !artist.isEmpty() || !album.isEmpty();
        }
    }

    private static volatile TrackMetaOverrideStore sInstance;

    public static TrackMetaOverrideStore getInstance(Context ctx) {
        if (ctx == null) return null;
        if (sInstance == null) {
            synchronized (TrackMetaOverrideStore.class) {
                if (sInstance == null) {
                    sInstance = new TrackMetaOverrideStore(ctx.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    private TrackMetaOverrideStore(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        try {
            db.enableWriteAheadLogging();
        } catch (Throwable t) {
            Log.w(TAG, "enableWriteAheadLogging failed; using default journal mode", t);
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                + "path TEXT PRIMARY KEY,"
                + "title TEXT,"
                + "artist TEXT,"
                + "album TEXT,"
                + "updated_at INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Non-destructive future migrations only.
    }

    public synchronized Record get(String path) {
        if (path == null || path.isEmpty()) return null;
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(TABLE, new String[]{"path", "title", "artist", "album", "updated_at"},
                    "path=?", new String[]{path}, null, null, null);
            if (c != null && c.moveToFirst()) {
                return new Record(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4));
            }
        } catch (Throwable t) {
            Log.w(TAG, "get failed for " + path, t);
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    public synchronized Map<String, Record> getAllMap() {
        Map<String, Record> map = new HashMap<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(TABLE, new String[]{"path", "title", "artist", "album", "updated_at"},
                    null, null, null, null, null);
            while (c != null && c.moveToNext()) {
                Record r = new Record(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4));
                if (!r.path.isEmpty() && r.hasAny()) {
                    map.put(r.path, r);
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "getAllMap failed", t);
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return map;
    }

    public synchronized boolean save(String path, String title, String artist, String album) {
        if (path == null || path.isEmpty()) return false;
        String t = title == null ? "" : title.trim();
        String a = artist == null ? "" : artist.trim();
        String al = album == null ? "" : album.trim();
        if (t.isEmpty() && a.isEmpty() && al.isEmpty()) {
            return delete(path);
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("path", path);
            cv.put("title", t);
            cv.put("artist", a);
            cv.put("album", al);
            cv.put("updated_at", System.currentTimeMillis());
            long rowId = db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            return rowId != -1L;
        } catch (Throwable ex) {
            Log.w(TAG, "save failed for " + path, ex);
            return false;
        }
    }

    public synchronized boolean delete(String path) {
        if (path == null || path.isEmpty()) return false;
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE, "path=?", new String[]{path});
            return true;
        } catch (Throwable ex) {
            Log.w(TAG, "delete failed for " + path, ex);
            return false;
        }
    }

    /** Strip common video-site junk tags (BV/av IDs, [Official MV], 【4K】, codec/res tags). */
    public static String cleanVideoTitle(String raw) {
        if (raw == null) return "";
        String s = raw.replace('_', ' ');
        s = VIDEO_BRACKET_RE.matcher(s).replaceAll(" ");
        s = MULTI_SPACE_RE.matcher(s).replaceAll(" ");
        s = EDGE_PUNCT_RE.matcher(s).replaceAll("");
        return s.trim().isEmpty() ? raw.trim() : s.trim();
    }

    /** Split "Artist - Title" (or en/em/fullwidth dash) into [artist, title], or null if unmatched. */
    public static String[] splitArtistTitle(String raw) {
        if (raw == null) return null;
        String[] seps = {" - ", " – ", " — ", "－"};
        for (String sep : seps) {
            int idx = raw.indexOf(sep);
            if (idx > 0 && idx + sep.length() < raw.length()) {
                String left = raw.substring(0, idx).trim();
                String right = raw.substring(idx + sep.length()).trim();
                if (!left.isEmpty() && !right.isEmpty()) {
                    return new String[]{left, right};
                }
            }
        }
        return null;
    }
}
