package com.lclsound.player;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

/**
 * Lightweight SQLite store for Recent Plays and Most Played lists.
 * Records ONLY qualified listens (e.g. >= 30s or >= 50% of duration), never instant skips.
 */
public final class PlaybackHistoryStore extends SQLiteOpenHelper {
    private static final String DB_NAME = "lcl_play_history.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "play_history";

    public static final int DEFAULT_LIMIT = 50;

    public PlaybackHistoryStore(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                + "path TEXT PRIMARY KEY,"
                + "play_count INTEGER NOT NULL,"
                + "last_played_at INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Preserve qualified-listen history. Add future columns with explicit ALTER TABLE migrations.
        onCreate(db);
    }

    /** Records a qualified listen inside :playback (increments play_count and updates timestamp). */
    public void recordListen(String path) {
        if (path == null || path.isEmpty()) return;
        SQLiteDatabase db = null;
        Cursor c = null;
        boolean inTx = false;
        try {
            db = getWritableDatabase();
            db.beginTransactionNonExclusive();
            inTx = true;
            int count = 0;
            c = db.query(TABLE, new String[]{"play_count"}, "path=?", new String[]{path}, null, null, null);
            if (c.moveToFirst()) count = c.getInt(0);
            c.close();
            c = null;
            ContentValues cv = new ContentValues(3);
            cv.put("path", path);
            cv.put("play_count", count + 1);
            cv.put("last_played_at", System.currentTimeMillis());
            db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
            // Never disrupt playback on storage errors; the transaction prevents lost increments.
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
            if (db != null && inTx && db.inTransaction()) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    public ArrayList<String> getRecentPaths(int limit) {
        return queryPaths("last_played_at DESC", limit);
    }

    public ArrayList<String> getMostPlayedPaths(int limit) {
        return queryPaths("play_count DESC, last_played_at DESC", limit);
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
