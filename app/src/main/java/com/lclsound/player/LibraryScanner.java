package com.lclsound.player;

import android.media.MediaMetadataRetriever;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class LibraryScanner {
    private static final String[] EXT = {".mp3", ".flac", ".wav", ".m4a", ".aac", ".ogg"};
    private static final int MAX_DEPTH = 12;
    private static final int MAX_TRACKS = 3000;
    private static final long PROGRESS_THROTTLE_MS = 120L; // 100-150ms UI-safe throttle for API 22
    public static final long MIN_DURATION_MS = 120_000L; // 2 minutes

    private LibraryScanner() {}

    public static List<BrowserItem> getStorageRoots() {
        List<BrowserItem> roots = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        File primary = Environment.getExternalStorageDirectory();
        if (primary != null && primary.isDirectory() && primary.canRead()) {
            seen.add(primary.getAbsolutePath());
            roots.add(BrowserItem.folder(primary, "內部儲存 (" + primary.getName() + ")"));
        }

        File storage = new File("/storage");
        File[] children = storage.listFiles();
        if (children != null) {
            for (File f : children) {
                if (f.isDirectory() && f.canRead()
                        && !"emulated".equalsIgnoreCase(f.getName())
                        && !"self".equalsIgnoreCase(f.getName())
                        && !seen.contains(f.getAbsolutePath())) {
                    seen.add(f.getAbsolutePath());
                    roots.add(BrowserItem.folder(f, "外接儲存 / USB (" + f.getName() + ")"));
                }
            }
        }
        return roots;
    }

    /**
     * Fast directory listing for folder navigation and instant auto-resume (no MediaMetadataRetriever blocking).
     */
    public static List<BrowserItem> listFolder(File dir) {
        if (dir == null || !dir.isDirectory() || !dir.canRead()) {
            return Collections.emptyList();
        }
        File[] entries = dir.listFiles();
        if (entries == null) return Collections.emptyList();

        List<BrowserItem> folders = new ArrayList<>();
        List<BrowserItem> tracks = new ArrayList<>();

        for (File f : entries) {
            String name = f.getName();
            String lower = name.toLowerCase(Locale.ROOT);
            if (name.startsWith(".") || "android".equals(lower) || "lost.dir".equals(lower)) {
                continue;
            }
            if (f.isDirectory() && f.canRead()) {
                folders.add(BrowserItem.folder(f, name));
            } else if (f.isFile() && f.canRead() && isAudio(name)) {
                tracks.add(BrowserItem.track(f, new Track(f.getAbsolutePath(), stripExt(name))));
            }
        }

        Comparator<BrowserItem> byName = new Comparator<BrowserItem>() {
            @Override public int compare(BrowserItem a, BrowserItem b) {
                return a.displayName.compareToIgnoreCase(b.displayName);
            }
        };
        Collections.sort(folders, byName);
        Collections.sort(tracks, byName);

        List<BrowserItem> result = new ArrayList<>(folders.size() + tracks.size());
        result.addAll(folders);
        result.addAll(tracks);
        return result;
    }

    /**
     * Recursively scans a folder (or all storage roots if dir == null) for audio files >= 2 minutes.
     * Must be called on a background thread.
     */
    public static List<BrowserItem> scanSongs(File dir) {
        return scanSongs(dir, MIN_DURATION_MS);
    }

    public interface ScanProgressListener {
        void onProgress(int foundCount, String dirName);
    }

    public interface ScanCancelCheck {
        boolean isCancelled();
    }

    public static List<BrowserItem> scanSongs(File dir, long minDurationMs) {
        return scanSongs(dir, minDurationMs, null, null);
    }

    public static List<BrowserItem> scanSongs(File dir, long minDurationMs, ScanProgressListener listener) {
        return scanSongs(dir, minDurationMs, listener, null);
    }

    public static List<BrowserItem> scanSongs(File dir, long minDurationMs,
                                              ScanProgressListener listener,
                                              ScanCancelCheck cancelCheck) {
        return scanSongs(dir, minDurationMs, listener, cancelCheck, null, null);
    }

    public static List<BrowserItem> scanSongs(File dir, long minDurationMs,
                                              ScanProgressListener listener,
                                              ScanCancelCheck cancelCheck,
                                              ScanCacheStore cacheStore,
                                              ScanCacheStore.ScanStats statsOut) {
        long startElapsed = android.os.SystemClock.elapsedRealtime();
        ScanCacheStore.ScanStats stats = statsOut != null ? statsOut : new ScanCacheStore.ScanStats();
        stats.complete = false;
        stats.traversalComplete = true;
        java.util.Map<String, ScanCacheStore.CacheEntry> cache =
                cacheStore != null ? cacheStore.loadAll() : java.util.Collections.emptyMap();
        List<ScanCacheStore.CacheEntry> dirtyEntries = cacheStore != null ? new ArrayList<>() : null;
        Set<String> visitedDirs = new HashSet<>();
        Set<String> seenAudioPaths = cacheStore != null ? new HashSet<>() : null;
        List<String> scannedRoots = new ArrayList<>();
        boolean globalScan = (dir == null);

        List<BrowserItem> found = new ArrayList<>();
        long[] lastNotify = new long[]{0L};
        String[] lastDir = new String[]{dir != null ? dir.getName() : "全部儲存"};
        if (dir != null) {
            scannedRoots.add(dir.getAbsolutePath());
            walk(dir, found, 0, minDurationMs, listener, lastNotify, lastDir, cancelCheck,
                    cache, dirtyEntries, stats, globalScan, visitedDirs, seenAudioPaths);
        } else {
            for (BrowserItem root : getStorageRoots()) {
                if (cancelCheck != null && cancelCheck.isCancelled()) break;
                if (root.file != null) {
                    scannedRoots.add(root.file.getAbsolutePath());
                    walk(root.file, found, 0, minDurationMs, listener, lastNotify, lastDir, cancelCheck,
                            cache, dirtyEntries, stats, true, visitedDirs, seenAudioPaths);
                }
            }
        }
        boolean cancelled = (cancelCheck != null && cancelCheck.isCancelled());
        boolean hitTrackCap = found.size() >= MAX_TRACKS;
        stats.complete = !cancelled && stats.traversalComplete && !hitTrackCap;
        if (cacheStore != null && dirtyEntries != null && !dirtyEntries.isEmpty()) {
            cacheStore.upsertBatch(dirtyEntries);
        }
        if (cacheStore != null && stats.complete && seenAudioPaths != null) {
            cacheStore.pruneStaleInRoots(scannedRoots, seenAudioPaths);
        }
        stats.elapsedMs = Math.max(0L, android.os.SystemClock.elapsedRealtime() - startElapsed);
        if (cancelled) {
            return found;
        }
        Collections.sort(found, new Comparator<BrowserItem>() {
            @Override public int compare(BrowserItem a, BrowserItem b) {
                return a.displayName.compareToIgnoreCase(b.displayName);
            }
        });
        if (listener != null) {
            // Mandatory final callback guarantees UI ends on the exact final count.
            listener.onProgress(found.size(), lastDir[0]);
        }
        return found;
    }

    private static void notifyProgressIfDue(ScanProgressListener listener, long[] lastNotify,
                                            int count, String dirName) {
        if (listener == null) return;
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastNotify[0] >= PROGRESS_THROTTLE_MS) {
            lastNotify[0] = now;
            listener.onProgress(count, dirName);
        }
    }

    private static boolean shouldSkipDir(String lowerName, boolean globalScan) {
        if (lowerName.startsWith(".")
                || "android".equals(lowerName)
                || "lost.dir".equals(lowerName)
                || "dcim".equals(lowerName)
                || "pictures".equals(lowerName)
                || "movies".equals(lowerName)
                || "cache".equals(lowerName)
                || "caches".equals(lowerName)
                || "thumbnails".equals(lowerName)
                || "tencent".equals(lowerName)
                || "ringtones".equals(lowerName)
                || "notifications".equals(lowerName)
                || "alarms".equals(lowerName)
                || "backups".equals(lowerName)
                || "logs".equals(lowerName)) {
            return true;
        }
        if (!globalScan) return false;
        // Global scan only: filter common recording, messaging, office, nav, and head-unit noise dirs.
        return "recordings".equals(lowerName)
                || "recording".equals(lowerName)
                || "record".equals(lowerName)
                || "voicerecorder".equals(lowerName)
                || "soundrecorder".equals(lowerName)
                || "sound_recorder".equals(lowerName)
                || "callrecord".equals(lowerName)
                || "call_rec".equals(lowerName)
                || "weixin".equals(lowerName)
                || "micromsg".equals(lowerName)
                || "telegram".equals(lowerName)
                || "whatsapp".equals(lowerName)
                || "qq".equals(lowerName)
                || "dingtalk".equals(lowerName)
                || "feishu".equals(lowerName)
                || "lark".equals(lowerName)
                || "autonavi".equals(lowerName)
                || "baidumap".equals(lowerName)
                || "bdnav".equals(lowerName)
                || "dvr".equals(lowerName)
                || "carrecorder".equals(lowerName)
                || "syu".equals(lowerName)
                || "fyt".equals(lowerName)
                || "podcasts".equals(lowerName)
                || "audiobooks".equals(lowerName);
    }

    private static int getDirPriority(String lowerName) {
        if ("music".equals(lowerName)
                || "cloudmusic".equals(lowerName)
                || "qqmusic".equals(lowerName)
                || "kugou".equals(lowerName)
                || "kuwomusic".equals(lowerName)) {
            return 0;
        }
        if ("download".equals(lowerName) || "downloads".equals(lowerName)) {
            return 1;
        }
        return 2;
    }

    private static String extractFormatExt(String name) {
        int dot = name != null ? name.lastIndexOf('.') : -1;
        if (dot >= 0 && dot < name.length() - 1) {
            return name.substring(dot + 1).toUpperCase(Locale.ROOT);
        }
        return "AUDIO";
    }

    private static void walk(File dir, List<BrowserItem> out, int depth, long minDurationMs,
                             ScanProgressListener listener, long[] lastNotify,
                             String[] lastDir, ScanCancelCheck cancelCheck,
                             java.util.Map<String, ScanCacheStore.CacheEntry> cache,
                             List<ScanCacheStore.CacheEntry> dirtyEntries,
                             ScanCacheStore.ScanStats stats,
                             boolean globalScan,
                             Set<String> visitedDirs,
                             Set<String> seenAudioPaths) {
        if (cancelCheck != null && cancelCheck.isCancelled()) return;
        if (dir == null) {
            stats.traversalComplete = false;
            return;
        }
        if (depth > MAX_DEPTH || out.size() >= MAX_TRACKS) {
            stats.traversalComplete = false;
            return;
        }
        String rawName = dir.getName();
        String name = rawName.toLowerCase(Locale.ROOT);
        // Intentional exclusions are not scan failures and must not block cache pruning.
        if (depth > 0 && shouldSkipDir(name, globalScan)) return;
        if (globalScan && depth > 0 && new File(dir, ".nomedia").exists()) return;
        if (!dir.canRead()) {
            stats.traversalComplete = false;
            return;
        }

        String canonical;
        try {
            canonical = dir.getCanonicalPath();
        } catch (Throwable ignored) {
            canonical = dir.getAbsolutePath();
        }
        if (!visitedDirs.add(canonical)) return;

        lastDir[0] = rawName;
        notifyProgressIfDue(listener, lastNotify, out.size(), rawName);

        File[] entries = dir.listFiles();
        if (entries == null) {
            stats.traversalComplete = false;
            return;
        }

        List<File> subDirs = new ArrayList<>();
        List<File> audioFiles = new ArrayList<>();
        for (File f : entries) {
            if (f.isDirectory()) {
                subDirs.add(f);
            } else if (f.isFile() && isAudio(f.getName())) {
                if (f.canRead()) {
                    audioFiles.add(f);
                } else {
                    stats.traversalComplete = false;
                }
            }
        }

        if (globalScan && depth == 0 && subDirs.size() > 1) {
            Collections.sort(subDirs, new Comparator<File>() {
                @Override public int compare(File a, File b) {
                    int pa = getDirPriority(a.getName().toLowerCase(Locale.ROOT));
                    int pb = getDirPriority(b.getName().toLowerCase(Locale.ROOT));
                    if (pa != pb) return Integer.compare(pa, pb);
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
        }

        for (File f : audioFiles) {
            if (cancelCheck != null && cancelCheck.isCancelled()) return;
            if (out.size() >= MAX_TRACKS) return;
            stats.totalSeen++;
            String absPath = f.getAbsolutePath();
            if (seenAudioPaths != null) seenAudioPaths.add(absPath);
            if (minDurationMs > 0 && f.length() < 150_000L) continue;
            long fSize = f.length();
            long fMtime = f.lastModified();
            String fallbackTitle = stripExt(f.getName());
            ScanCacheStore.CacheEntry cached = cache.get(absPath);

            long durMs;
            String title;
            String artist;
            String album;
            // Negative caching: reuse cached 0ms failures when file size & mtime haven't changed.
            if (cached != null && cached.matchesFile(fSize, fMtime)) {
                stats.cacheHits++;
                durMs = cached.durationMs;
                title = cached.title.isEmpty() ? fallbackTitle : cached.title;
                artist = cached.artist;
                album = cached.album;
            } else {
                if (cached != null) stats.invalidated++;
                stats.cacheMisses++;
                stats.metadataReads++;
                ScanCacheStore.CacheEntry fresh = readMetadataEntry(f, absPath, fSize, fMtime, fallbackTitle);
                durMs = fresh.durationMs;
                title = fresh.title.isEmpty() ? fallbackTitle : fresh.title;
                artist = fresh.artist;
                album = fresh.album;
                if (dirtyEntries != null) {
                    dirtyEntries.add(fresh);
                }
            }
            if (minDurationMs <= 0 || durMs >= minDurationMs) {
                out.add(BrowserItem.track(f, new Track(absPath, title, artist, album, (int) durMs)));
                notifyProgressIfDue(listener, lastNotify, out.size(), rawName);
            }
        }

        for (File sub : subDirs) {
            if (cancelCheck != null && cancelCheck.isCancelled()) return;
            if (out.size() >= MAX_TRACKS) return;
            walk(sub, out, depth + 1, minDurationMs, listener, lastNotify, lastDir, cancelCheck,
                    cache, dirtyEntries, stats, globalScan, visitedDirs, seenAudioPaths);
        }
    }

    private static ScanCacheStore.CacheEntry readMetadataEntry(File file, String absPath,
                                                               long fileSize, long lastModified,
                                                               String fallbackTitle) {
        long durMs = 0L;
        String title = fallbackTitle;
        String artist = "";
        String album = "";
        String fmt = extractFormatExt(file.getName());
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(absPath);
            String dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (dur != null && !dur.trim().isEmpty()) {
                durMs = Long.parseLong(dur.trim());
            }
            String t = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            if (t != null && !t.trim().isEmpty()) title = t.trim();
            String a = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            if (a != null && !a.trim().isEmpty()) artist = a.trim();
            String al = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);
            if (al != null && !al.trim().isEmpty()) album = al.trim();
        } catch (Throwable ignored) {
            // Keep safe fallback title and 0 duration.
        } finally {
            try { mmr.release(); } catch (Throwable ignored) {}
        }
        return new ScanCacheStore.CacheEntry(absPath, fileSize, lastModified, durMs, title, artist, album, fmt);
    }

    public static boolean isAudio(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        for (String ext : EXT) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    public static String stripExt(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
