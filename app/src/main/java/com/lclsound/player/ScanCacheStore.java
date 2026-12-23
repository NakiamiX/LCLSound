package com.lclsound.player;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight SQLite persistent metadata index for fast warm re-scans and rich search.
 * Compatible with Android 5.1.1 (API 22) and zero external dependencies.
 */
public final class ScanCacheStore extends SQLiteOpenHelper {
    private static final String DB_NAME = "lcl_scan_cache.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "track_index";

    /** FAT32/USB drives can have 2-second timestamp granularity. */
    private static final long MTIME_TOLERANCE_MS = 2000L;

    public static final class CacheEntry {
        public final String path;
        public final long fileSize;
        public final long lastModified;
        public final long durationMs;
        public final String title;
        public final String artist;
        public final String album;
        public final String format;

        public CacheEntry(String path, long fileSize, long lastModified, long durationMs,
                          String title, String artist, String album, String format) {
            this.path = path == null ? "" : path;
            this.fileSize = fileSize;
            this.lastModified = lastModified;
            this.durationMs = Math.max(0L, durationMs);
            this.title = title == null ? "" : title;
            this.artist = artist == null ? "" : artist;
            this.album = album == null ? "" : album;
            this.format = format == null ? "" : format;
        }

        public boolean matchesFile(long size, long mtime) {
            return this.fileSize == size && Math.abs(this.lastModified - mtime) <= MTIME_TOLERANCE_MS;
        }
    }

    public static final class ScanStats {
        public long elapsedMs = 0L;
        public int totalSeen = 0;
        public int cacheHits = 0;
        public int cacheMisses = 0;
        public int metadataReads = 0;
        public int invalidated = 0;
        public boolean complete = false;
        // False whenever the traversal skipped data due to unreadable paths, depth or result caps.
        public boolean traversalComplete = true;

        public int hitRatePercent() {
            int denom = cacheHits + cacheMisses;
            if (denom <= 0) return 0;
            return Math.round((cacheHits * 100f) / denom);
        }
    }

    public ScanCacheStore(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                + "path TEXT PRIMARY KEY,"
                + "file_size INTEGER NOT NULL,"
                + "last_modified INTEGER NOT NULL,"
                + "duration_ms INTEGER NOT NULL,"
                + "title TEXT,"
                + "artist TEXT,"
                + "album TEXT,"
                + "format TEXT,"
                + "updated_at INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Never discard the user's cached library index during an upgrade.
        // Future schema changes must be implemented as explicit additive migrations.
        onCreate(db);
    }

    /** Loads all cached entries keyed by absolute file path. Never throws. */
    public Map<String, CacheEntry> loadAll() {
        Map<String, CacheEntry> map = new HashMap<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(TABLE,
                    new String[]{"path", "file_size", "last_modified", "duration_ms",
                            "title", "artist", "album", "format"},
                    null, null, null, null, null);
            while (c.moveToNext()) {
                String path = c.getString(0);
                if (path == null || path.isEmpty()) continue;
                map.put(path, new CacheEntry(
                        path,
                        c.getLong(1),
                        c.getLong(2),
                        c.getLong(3),
                        c.getString(4),
                        c.getString(5),
                        c.getString(6),
                        c.getString(7)
                ));
            }
        } catch (Throwable ignored) {
            // Fall back safely to uncached scanning if DB is locked or unavailable.
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return map;
    }

    /** Batch-upserts updated entries inside a single transaction for speed on slow flash storage. */
    public void upsertBatch(List<CacheEntry> entries) {
        if (entries == null || entries.isEmpty()) return;
        SQLiteDatabase db = null;
        long now = System.currentTimeMillis();
        try {
            db = getWritableDatabase();
            db.beginTransaction();
            ContentValues cv = new ContentValues(9);
            for (CacheEntry e : entries) {
                if (e == null || e.path.isEmpty()) continue;
                cv.clear();
                cv.put("path", e.path);
                cv.put("file_size", e.fileSize);
                cv.put("last_modified", e.lastModified);
                cv.put("duration_ms", e.durationMs);
                cv.put("title", e.title);
                cv.put("artist", e.artist);
                cv.put("album", e.album);
                cv.put("format", e.format);
                cv.put("updated_at", now);
                db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
            // Best-effort cache persistence; never abort playback or scanning.
        } finally {
            if (db != null && db.inTransaction()) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }

    /**
     * Removes cached rows under the given actually-scanned roots that were not seen
     * during a complete, non-truncated scan. Safe for removable USB drives.
     */
    public int pruneStaleInRoots(java.util.Collection<String> scannedRoots, java.util.Set<String> seenPaths) {
        if (scannedRoots == null || scannedRoots.isEmpty()) return 0;
        java.util.List<String> toDelete = new java.util.ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(TABLE, new String[]{"path"}, null, null, null, null, null);
            while (c.moveToNext()) {
                String path = c.getString(0);
                if (path == null || path.isEmpty()) continue;
                if (seenPaths != null && seenPaths.contains(path)) continue;
                for (String root : scannedRoots) {
                    if (root != null && !root.isEmpty()
                            && (path.startsWith(root + "/") || path.equals(root))) {
                        toDelete.add(path);
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
            return 0;
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        if (toDelete.isEmpty()) return 0;
        SQLiteDatabase db = null;
        try {
            db = getWritableDatabase();
            db.beginTransaction();
            for (String path : toDelete) {
                db.delete(TABLE, "path = ?", new String[]{path});
            }
            db.setTransactionSuccessful();
            return toDelete.size();
        } catch (Throwable ignored) {
            return 0;
        } finally {
            if (db != null && db.inTransaction()) {
                try { db.endTransaction(); } catch (Throwable ignored) {}
            }
        }
    }
}
