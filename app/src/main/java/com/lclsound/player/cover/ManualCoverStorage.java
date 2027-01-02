package com.lclsound.player.cover;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Manages private app-internal storage for user-selected manual locked cover images,
 * including size bounds checking, atomic temp-file rename, and LRU cache pruning.
 */
public final class ManualCoverStorage {
    private static final String DIR_NAME = "manual_covers";
    private static final long MAX_SINGLE_BYTES = 8L * 1024L * 1024L;
    private static final long MAX_CACHE_BYTES = 48L * 1024L * 1024L;
    private static final long STALE_TMP_MS = 10L * 60L * 1000L;

    private ManualCoverStorage() {}

    public static void cleanup(Context ctx, String trackPath) {
        if (ctx == null || trackPath == null || trackPath.isEmpty()) return;
        try {
            File dir = new File(ctx.getFilesDir(), DIR_NAME);
            String key = Integer.toHexString(trackPath.hashCode());
            File img = new File(dir, "cover_" + key + ".img");
            File tmp = new File(dir, "cover_" + key + ".tmp");
            if (img.exists()) img.delete();
            if (tmp.exists()) tmp.delete();
        } catch (Throwable ignored) {}
    }

    public static String copyToPrivateStorage(Context ctx, String trackPath, Uri srcUri) {
        if (ctx == null || srcUri == null || trackPath == null || trackPath.isEmpty()) return null;
        InputStream in = null;
        FileOutputStream out = null;
        File tmp = null;
        try {
            File dir = new File(ctx.getFilesDir(), DIR_NAME);
            if (!dir.exists() && !dir.mkdirs()) return null;
            String key = Integer.toHexString(trackPath.hashCode());
            File dst = new File(dir, "cover_" + key + ".img");
            tmp = new File(dir, "cover_" + key + ".tmp");
            if (tmp.exists()) tmp.delete();
            in = ctx.getContentResolver().openInputStream(srcUri);
            if (in == null) return null;
            out = new FileOutputStream(tmp, false);
            byte[] buf = new byte[8192];
            int n;
            long total = 0L;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > MAX_SINGLE_BYTES) {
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
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getAbsolutePath(), bounds);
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
            pruneCache(dir, dst, MAX_CACHE_BYTES);
            return Uri.fromFile(dst).toString();
        } catch (Throwable ignored) {
            if (tmp != null && tmp.exists()) tmp.delete();
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (out != null) out.close(); } catch (Throwable ignored) {}
        }
    }

    public static void pruneCache(File dir, File keepFile, long maxTotalBytes) {
        try {
            File[] files = dir.listFiles();
            if (files == null || files.length == 0) return;
            long total = 0L;
            List<File> imgs = new ArrayList<>();
            for (File f : files) {
                if (f != null && f.isFile()) {
                    if (f.getName().endsWith(".tmp")) {
                        if (System.currentTimeMillis() - f.lastModified() > STALE_TMP_MS) f.delete();
                        continue;
                    }
                    total += f.length();
                    if (keepFile == null || !f.getAbsolutePath().equals(keepFile.getAbsolutePath())) {
                        imgs.add(f);
                    }
                }
            }
            if (total <= maxTotalBytes) return;
            Collections.sort(imgs, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return Long.compare(a.lastModified(), b.lastModified());
                }
            });
            for (File old : imgs) {
                if (total <= maxTotalBytes) break;
                long len = old.length();
                if (old.delete()) total -= len;
            }
        } catch (Throwable ignored) {}
    }
}
