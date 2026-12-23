package com.lclsound.player;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

/**
 * Authoritative cross-process persistent SQLite store for MAGI RANDOM ARCHIVE.
 * - Uses BEGIN IMMEDIATE transactions so MainActivity and :playback never dual-roll.
 * - Stores the authoritative cover_display_mode in cover_config (avoids MODE_PRIVATE staleness).
 * - Stores ONLY lightweight identifiers (never Bitmaps).
 * - Invalidates roll records when file_size/last_modified or cover_display_mode changes.
 * - Reserves Priority-1 manual_locked + manual_cover_uri for future manual cover selection.
 * - Auto-prunes oldest non-locked entries beyond MAX_ENTRIES.
 */
public final class CoverRollStore extends SQLiteOpenHelper {
    private static final String DB_NAME = "lcl_cover_roll.db";
    private static final int DB_VERSION = 2;
    private static final String TABLE = "cover_rolls";
    private static final String CONFIG_TABLE = "cover_config";
    private static final String TAG = "CoverRollStore";
    private static final String KEY_COVER_MODE = "cover_display_mode";
    private static final String KEY_LAST_PRESET_IDX = "last_default_cover_idx";
    private static final int MAX_ENTRIES = 1500;

    public interface DecisionMaker {
        /** Return >= 0 for preset cover index, or -1 to keep original cover. */
        int decide(int mode, int lastUsedPresetIdx);
    }

    public static final class RollRecord {
        public final String path;
        public final long fileSize;
        public final long lastModified;
        public final int mode;
        public final boolean hitPreset;
        public final int presetIdx;
        public final String presetResName;
        public final String category;
        public final boolean manualLocked;
        public final String manualCoverUri;
        public final long updatedAt;

        public RollRecord(String path, long fileSize, long lastModified, int mode,
                          boolean hitPreset, int presetIdx, String presetResName,
                          String category, boolean manualLocked, String manualCoverUri, long updatedAt) {
            this.path = path;
            this.fileSize = fileSize;
            this.lastModified = lastModified;
            this.mode = mode;
            this.hitPreset = hitPreset;
            this.presetIdx = presetIdx;
            this.presetResName = presetResName;
            this.category = category;
            this.manualLocked = manualLocked;
            this.manualCoverUri = manualCoverUri == null ? "" : manualCoverUri;
            this.updatedAt = updatedAt;
        }
    }

    private static volatile CoverRollStore sInstance;

    public static CoverRollStore getInstance(Context ctx) {
        if (ctx == null) return null;
        if (sInstance == null) {
            synchronized (CoverRollStore.class) {
                if (sInstance == null) {
                    sInstance = new CoverRollStore(ctx.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    private CoverRollStore(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        try {
            db.enableWriteAheadLogging();
        } catch (Throwable t) {
            Log.w(TAG, "enableWriteAheadLogging failed; falling back to default journal mode", t);
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                + "path TEXT PRIMARY KEY,"
                + "file_size INTEGER NOT NULL,"
                + "last_modified INTEGER NOT NULL,"
                + "mode INTEGER NOT NULL,"
                + "hit_preset INTEGER NOT NULL,"
                + "preset_idx INTEGER NOT NULL,"
                + "preset_res_name TEXT,"
                + "category TEXT,"
                + "manual_locked INTEGER NOT NULL DEFAULT 0,"
                + "manual_cover_uri TEXT,"
                + "updated_at INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cover_rolls_updated ON " + TABLE + "(updated_at)");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + CONFIG_TABLE + " ("
                + "k TEXT PRIMARY KEY,"
                + "v INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN manual_cover_uri TEXT");
            } catch (Throwable ignored) {}
            db.execSQL("CREATE TABLE IF NOT EXISTS " + CONFIG_TABLE + " ("
                    + "k TEXT PRIMARY KEY,"
                    + "v INTEGER NOT NULL"
                    + ")");
        }
    }

    /** Generic cross-process authoritative read from cover_config (no DB_VERSION bump). */
    public synchronized int getConfigInt(String key, int defaultValue) {
        if (key == null || key.isEmpty()) return defaultValue;
        try {
            return getConfigIntLocked(getReadableDatabase(), key, defaultValue);
        } catch (Throwable t) {
            Log.w(TAG, "getConfigInt failed for " + key, t);
            return defaultValue;
        }
    }

    /** Generic cross-process authoritative write to cover_config (no DB_VERSION bump). */
    public synchronized void setConfigInt(String key, int value) {
        if (key == null || key.isEmpty()) return;
        try {
            setConfigIntLocked(getWritableDatabase(), key, value);
        } catch (Throwable t) {
            Log.w(TAG, "setConfigInt failed for " + key, t);
        }
    }

    /** Cross-process authoritative read for cover display mode. */
    public synchronized int getCoverDisplayMode(int defaultMode) {
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(CONFIG_TABLE, new String[]{"v"}, "k=?", new String[]{KEY_COVER_MODE}, null, null, null);
            if (c != null && c.moveToFirst()) {
                return c.getInt(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return defaultMode;
    }

    /** Cross-process authoritative write for cover display mode. */
    public synchronized void setCoverDisplayMode(int mode) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("k", KEY_COVER_MODE);
            cv.put("v", mode);
            db.insertWithOnConflict(CONFIG_TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Throwable ignored) {}
    }

    private static int getConfigIntLocked(SQLiteDatabase db, String key, int defaultValue) {
        Cursor c = null;
        try {
            c = db.query(CONFIG_TABLE, new String[]{"v"}, "k=?", new String[]{key}, null, null, null);
            if (c != null && c.moveToFirst()) {
                return c.getInt(0);
            }
        } catch (Throwable t) {
            Log.w(TAG, "getConfigIntLocked failed for " + key, t);
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return defaultValue;
    }

    private static void setConfigIntLocked(SQLiteDatabase db, String key, int value) {
        ContentValues cv = new ContentValues();
        cv.put("k", key);
        cv.put("v", value);
        db.insertWithOnConflict(CONFIG_TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized RollRecord get(String path) {
        if (path == null || path.isEmpty()) return null;
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            return queryRecord(db, path);
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    private static RollRecord queryRecord(SQLiteDatabase db, String path) {
        Cursor c = null;
        try {
            c = db.query(TABLE, null, "path=?", new String[]{path}, null, null, null);
            if (c != null && c.moveToFirst()) {
                int uriCol = c.getColumnIndex("manual_cover_uri");
                return new RollRecord(
                        c.getString(c.getColumnIndexOrThrow("path")),
                        c.getLong(c.getColumnIndexOrThrow("file_size")),
                        c.getLong(c.getColumnIndexOrThrow("last_modified")),
                        c.getInt(c.getColumnIndexOrThrow("mode")),
                        c.getInt(c.getColumnIndexOrThrow("hit_preset")) != 0,
                        c.getInt(c.getColumnIndexOrThrow("preset_idx")),
                        c.getString(c.getColumnIndexOrThrow("preset_res_name")),
                        c.getString(c.getColumnIndexOrThrow("category")),
                        c.getInt(c.getColumnIndexOrThrow("manual_locked")) != 0,
                        uriCol >= 0 ? c.getString(uriCol) : "",
                        c.getLong(c.getColumnIndexOrThrow("updated_at"))
                );
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

    public static boolean isRecordValidFor(RollRecord rec, long fileSize, long lastModified, int mode) {
        if (rec == null) return false;
        // A user-locked cover belongs to the path and outranks automatic file/mode roll invalidation.
        if (rec.manualLocked) return true;
        if (rec.fileSize != fileSize || rec.lastModified != lastModified) return false;
        return rec.mode == mode;
    }

    /**
     * Atomic cross-process read-validate-decide-write inside a single SQLite BEGIN IMMEDIATE transaction.
     * Guarantees MainActivity and :playback NEVER dual-roll different results for the same track.
     */
    public synchronized RollRecord getOrCreateDecision(String path, long fileSize, long lastModified,
                                                       int mode, int maxPoolSize, DecisionMaker maker) {
        if (path == null || path.isEmpty()) return null;
        SQLiteDatabase db = null;
        boolean inTx = false;
        try {
            db = getWritableDatabase();
            db.beginTransactionNonExclusive(); // BEGIN IMMEDIATE (API 11+): serializes writers without blocking readers
            inTx = true;
            RollRecord existing = queryRecord(db, path);
            if (isRecordValidFor(existing, fileSize, lastModified, mode)) {
                if (!existing.hitPreset || (existing.presetIdx >= 0 && existing.presetIdx < maxPoolSize)) {
                    db.setTransactionSuccessful();
                    return existing;
                }
            }
            int fallbackLastIdx = (existing != null && existing.hitPreset) ? existing.presetIdx : -1;
            int lastIdx = getConfigIntLocked(db, KEY_LAST_PRESET_IDX, fallbackLastIdx);
            int decidedIdx = (maker != null) ? maker.decide(mode, lastIdx) : -1;
            boolean hit = decidedIdx >= 0 && decidedIdx < maxPoolSize;
            int safeIdx = hit ? decidedIdx : -1;
            RollRecord fresh = new RollRecord(
                    path, fileSize, lastModified, mode,
                    hit, safeIdx,
                    hit ? MetadataHelper.getCoverResName(safeIdx) : "",
                    hit ? MetadataHelper.getCoverCategory(safeIdx) : "",
                    false, "", System.currentTimeMillis()
            );
            upsert(db, fresh);
            if (hit) {
                setConfigIntLocked(db, KEY_LAST_PRESET_IDX, safeIdx);
            }
            pruneIfNeeded(db);
            db.setTransactionSuccessful();
            return fresh;
        } catch (Throwable t) {
            Log.w(TAG, "getOrCreateDecision failed for " + path, t);
            return null;
        } finally {
            if (db != null && inTx) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    public synchronized boolean saveIfNotLocked(RollRecord rec) {
        if (rec == null || rec.path == null || rec.path.isEmpty()) return false;
        SQLiteDatabase db = null;
        boolean inTx = false;
        try {
            db = getWritableDatabase();
            db.beginTransactionNonExclusive(); // BEGIN IMMEDIATE (API 11+)
            inTx = true;
            RollRecord existing = queryRecord(db, rec.path);
            if (existing != null && existing.manualLocked) {
                db.setTransactionSuccessful();
                return false;
            }
            upsert(db, rec);
            pruneIfNeeded(db);
            db.setTransactionSuccessful();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "saveIfNotLocked failed for " + rec.path, t);
            return false;
        } finally {
            if (db != null && inTx) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Priority-1 user-locked manual cover (persisted as URI string, never Bitmap). */
    public synchronized boolean setManualCover(String path, String uri) {
        if (path == null || path.isEmpty() || uri == null || uri.isEmpty()) return false;
        SQLiteDatabase db = null;
        boolean inTx = false;
        try {
            db = getWritableDatabase();
            db.beginTransactionNonExclusive();
            inTx = true;
            RollRecord existing = queryRecord(db, path);
            long fileSize = existing != null ? existing.fileSize : 0L;
            long lastMod = existing != null ? existing.lastModified : 0L;
            int mode = existing != null ? existing.mode : 0;
            boolean hit = existing != null && existing.hitPreset;
            int presetIdx = existing != null ? existing.presetIdx : -1;
            String presetRes = existing != null ? existing.presetResName : "";
            String cat = existing != null ? existing.category : "";
            RollRecord rec = new RollRecord(path, fileSize, lastMod, mode,
                    hit, presetIdx, presetRes, cat, true, uri, System.currentTimeMillis());
            upsert(db, rec);
            db.setTransactionSuccessful();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "setManualCover failed for " + path, t);
            return false;
        } finally {
            if (db != null && inTx) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Remove Priority-1 manual cover lock so automatic cover rules apply again. */
    public synchronized boolean clearManualCover(String path) {
        if (path == null || path.isEmpty()) return false;
        SQLiteDatabase db = null;
        boolean inTx = false;
        try {
            db = getWritableDatabase();
            db.beginTransactionNonExclusive();
            inTx = true;
            db.delete(TABLE, "path=? AND manual_locked=1", new String[]{path});
            db.setTransactionSuccessful();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "clearManualCover failed for " + path, t);
            return false;
        } finally {
            if (db != null && inTx) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    private static void upsert(SQLiteDatabase db, RollRecord rec) {
        ContentValues cv = new ContentValues();
        cv.put("path", rec.path);
        cv.put("file_size", rec.fileSize);
        cv.put("last_modified", rec.lastModified);
        cv.put("mode", rec.mode);
        cv.put("hit_preset", rec.hitPreset ? 1 : 0);
        cv.put("preset_idx", rec.presetIdx);
        cv.put("preset_res_name", rec.presetResName == null ? "" : rec.presetResName);
        cv.put("category", rec.category == null ? "" : rec.category);
        cv.put("manual_locked", rec.manualLocked ? 1 : 0);
        cv.put("manual_cover_uri", rec.manualCoverUri == null ? "" : rec.manualCoverUri);
        cv.put("updated_at", rec.updatedAt);
        db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private void pruneIfNeeded(SQLiteDatabase db) {
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE, null);
            if (c != null && c.moveToFirst()) {
                int count = c.getInt(0);
                if (count > MAX_ENTRIES) {
                    int toDelete = count - MAX_ENTRIES;
                    db.execSQL("DELETE FROM " + TABLE + " WHERE path IN ("
                            + "SELECT path FROM " + TABLE
                            + " WHERE manual_locked = 0"
                            + " ORDER BY updated_at ASC LIMIT " + toDelete + ")");
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Throwable ignored) {}
        }
    }
}
