package com.lclsound.player;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

/**
 * Lightweight SQLite store for Recent Plays, Most Played, and detailed play history (Schema V2).
 * Records ONLY qualified listens (e.g. >= 30s or >= 50% of duration) in both summary and event tables,
 * preserving all legacy V1 rows during upgrade.
 */
public final class PlaybackHistoryStore extends SQLiteOpenHelper {
    private static final String DB_NAME = "lcl_play_history.db";
    private static final int DB_VERSION = 2;
    private static final String TABLE = "play_history";
    private static final String TABLE_EVENTS = "play_events";

    public static final int DEFAULT_LIMIT = 50;
    private static final int MAX_EVENTS = 10_000;

    public PlaybackHistoryStore(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                + "path TEXT PRIMARY KEY,"
                + "play_count INTEGER NOT NULL,"
                + "last_played_at INTEGER NOT NULL,"
                + "first_played_at INTEGER NOT NULL DEFAULT 0,"
                + "total_listened_ms INTEGER NOT NULL DEFAULT 0,"
                + "complete_count INTEGER NOT NULL DEFAULT 0,"
                + "skip_count INTEGER NOT NULL DEFAULT 0"
                + ")");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_EVENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "path TEXT NOT NULL,"
                + "played_at INTEGER NOT NULL,"
                + "listened_ms INTEGER NOT NULL,"
                + "duration_ms INTEGER NOT NULL,"
                + "completed INTEGER NOT NULL,"
                + "device_mode TEXT NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_play_events_played_at ON " + TABLE_EVENTS + "(played_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_play_events_path ON " + TABLE_EVENTS + "(path)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            try { db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN first_played_at INTEGER NOT NULL DEFAULT 0"); } catch (Throwable ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN total_listened_ms INTEGER NOT NULL DEFAULT 0"); } catch (Throwable ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN complete_count INTEGER NOT NULL DEFAULT 0"); } catch (Throwable ignored) {}
            try { db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN skip_count INTEGER NOT NULL DEFAULT 0"); } catch (Throwable ignored) {}
            try { db.execSQL("UPDATE " + TABLE + " SET first_played_at = last_played_at WHERE first_played_at = 0"); } catch (Throwable ignored) {}
        }
        onCreate(db);
    }

    /** Legacy overload kept for callers without duration/completion metrics. */
    public void recordListen(String path) {
        recordListen(path, 0L, 0, false);
    }

    /** Records a qualified listen inside :playback (summary + detailed play_events row). */
    public void recordListen(String path, long listenedMs, int durationMs, boolean completed) {
        if (path == null || path.isEmpty()) return;
        long now = System.currentTimeMillis();
        long safeListened = Math.max(0L, listenedMs);
        int safeDur = Math.max(0, durationMs);
        String deviceMode = BuildConfig.HAS_CAR_LITE_MODE ? "carLite" : "full";
        SQLiteDatabase db = null;
        Cursor c = null;
        boolean inTx = false;
        try {
            db = getWritableDatabase();
            db.beginTransactionNonExclusive();
            inTx = true;
            int count = 0;
            long firstAt = now;
            long totalMs = 0L;
            int completes = 0;
            int skips = 0;
            c = db.query(TABLE,
                    new String[]{"play_count", "first_played_at", "total_listened_ms", "complete_count", "skip_count"},
                    "path=?", new String[]{path}, null, null, null);
            if (c.moveToFirst()) {
                count = c.getInt(0);
                long oldFirst = c.getLong(1);
                if (oldFirst > 0L) firstAt = oldFirst;
                totalMs = Math.max(0L, c.getLong(2));
                completes = Math.max(0, c.getInt(3));
                skips = Math.max(0, c.getInt(4));
            }
            c.close();
            c = null;
            ContentValues cv = new ContentValues(7);
            cv.put("path", path);
            cv.put("play_count", count + 1);
            cv.put("last_played_at", now);
            cv.put("first_played_at", firstAt);
            cv.put("total_listened_ms", totalMs + safeListened);
            cv.put("complete_count", completes + (completed ? 1 : 0));
            cv.put("skip_count", skips);
            db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);

            ContentValues ev = new ContentValues(6);
            ev.put("path", path);
            ev.put("played_at", now);
            ev.put("listened_ms", safeListened);
            ev.put("duration_ms", safeDur);
            ev.put("completed", completed ? 1 : 0);
            ev.put("device_mode", deviceMode);
            db.insert(TABLE_EVENTS, null, ev);

            // Keep rolling cap of MAX_EVENTS rows so head-unit storage stays tiny.
            db.execSQL("DELETE FROM " + TABLE_EVENTS + " WHERE id NOT IN ("
                    + "SELECT id FROM " + TABLE_EVENTS + " ORDER BY id DESC LIMIT " + MAX_EVENTS + ")");
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
            if (db != null && inTx && db.inTransaction()) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Removes a track from both summary and detailed play_events history. */
    public void removePath(String path) {
        if (path == null || path.isEmpty()) return;
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE, "path=?", new String[]{path});
            db.delete(TABLE_EVENTS, "path=?", new String[]{path});
        } catch (Throwable ignored) {}
    }

    public ArrayList<String> getRecentPaths(int limit) {
        return queryPaths("last_played_at DESC", limit);
    }

    public ArrayList<String> getMostPlayedPaths(int limit) {
        return queryPaths("play_count DESC, last_played_at DESC", limit);
    }

    /** Query top played paths since a timestamp (ms epoch) for future recap cards. */
    public ArrayList<String> getTopPathsSince(long sinceMs, int limit) {
        ArrayList<String> out = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            int lim = limit > 0 ? limit : DEFAULT_LIMIT;
            c = db.rawQuery("SELECT path, COUNT(*) AS cnt FROM " + TABLE_EVENTS
                    + " WHERE played_at >= ? GROUP BY path ORDER BY cnt DESC, MAX(played_at) DESC LIMIT ?",
                    new String[]{String.valueOf(sinceMs), String.valueOf(lim)});
            while (c.moveToNext()) {
                String p = c.getString(0);
                if (p != null && !p.isEmpty()) out.add(p);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return out;
    }

    private ArrayList<String> queryPaths(String orderBy, int limit) {
        ArrayList<String> out = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            int lim = limit > 0 ? limit : DEFAULT_LIMIT;
            c = db.query(TABLE, new String[]{"path"}, null, null, null, null, orderBy, String.valueOf(lim));
            while (c.moveToNext()) {
                String p = c.getString(0);
                if (p != null && !p.isEmpty()) out.add(p);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return out;
    }
}
