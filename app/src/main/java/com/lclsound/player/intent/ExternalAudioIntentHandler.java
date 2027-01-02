package com.lclsound.player.intent;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import com.lclsound.player.PlayerService;
import com.lclsound.player.ZhConverter;
import com.lclsound.player.bridge.PlayerCommandBridge;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;

/**
 * Handles external ACTION_VIEW audio intents (file:// and content:// URIs),
 * including bounded async caching for scoped/FileProvider streams on Android 10+.
 */
public final class ExternalAudioIntentHandler {
    private static final long MAX_EXTERNAL_AUDIO_BYTES = 120L * 1024L * 1024L;
    private static final int MAX_CACHED_TEMP_FILES = 2;

    public interface Host {
        Context getContext();
        PlayerCommandBridge bridge();
        ExecutorService ioExecutor();
        boolean isDestroyed();
        void runOnUiThread(Runnable r);
        void showToast(String message);
    }

    private final Host host;

    public ExternalAudioIntentHandler(Host host) {
        this.host = host;
    }

    public boolean handle(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return false;
        final Uri uri = intent.getData();
        if (uri == null) return false;
        String scheme = uri.getScheme();
        if ("file".equalsIgnoreCase(scheme)) {
            playExternalResolvedPath(uri.getPath());
            return true;
        }
        if ("content".equalsIgnoreCase(scheme)) {
            ExecutorService io = host.ioExecutor();
            if (io != null && !io.isShutdown()) {
                io.submit(() -> {
                    final String resolved = resolveContentAudioUriPath(uri);
                    host.runOnUiThread(() -> {
                        if (!host.isDestroyed()) playExternalResolvedPath(resolved);
                    });
                });
            }
            return true;
        }
        host.showToast(ZhConverter.tr("音訊信號路徑失效"));
        return false;
    }

    public void playExternalResolvedPath(String resolvedPath) {
        if (resolvedPath == null || resolvedPath.isEmpty()) {
            host.showToast(ZhConverter.tr("音訊信號路徑失效"));
            return;
        }
        File f = new File(resolvedPath);
        if (!f.isFile() || !f.canRead()) {
            host.showToast(ZhConverter.tr("音訊檔案無法存取"));
            return;
        }
        ArrayList<String> single = new ArrayList<>();
        single.add(f.getAbsolutePath());
        Intent pl = new Intent(host.getContext(), PlayerService.class);
        pl.setAction(PlayerService.ACTION_PLAY);
        pl.putStringArrayListExtra("paths", single);
        pl.putExtra("index", 0);
        host.bridge().sendPlayerCmd(pl);
    }

    private String resolveContentAudioUriPath(Uri uri) {
        if (uri == null) return null;
        Context ctx = host.getContext();
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(uri,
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
        InputStream in = null;
        FileOutputStream out = null;
        File tmp = null;
        try {
            in = ctx.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            String mime = ctx.getContentResolver().getType(uri);
            String ext = guessExtensionForMime(mime);
            File dir = new File(ctx.getCacheDir(), "ext_audio");
            if (!dir.exists()) dir.mkdirs();
            pruneOldTempFiles(dir, MAX_CACHED_TEMP_FILES);
            tmp = new File(dir, "ext_" + System.currentTimeMillis() + ext);
            out = new FileOutputStream(tmp, false);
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

    /** Pure MIME-to-extension mapper for JVM unit testing. */
    public static String guessExtensionForMime(String mime) {
        if (mime == null) return ".mp3";
        if (mime.contains("flac")) return ".flac";
        if (mime.contains("wav")) return ".wav";
        if (mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac")) return ".m4a";
        if (mime.contains("ogg")) return ".ogg";
        return ".mp3";
    }

    /** Deletes oldest temp files when count exceeds maxKeep (pure File helper for JVM testing). */
    public static void pruneOldTempFiles(File dir, int maxKeep) {
        if (dir == null || !dir.isDirectory()) return;
        File[] existing = dir.listFiles();
        if (existing == null || existing.length <= maxKeep) return;
        Arrays.sort(existing, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        for (int i = 0; i < existing.length - maxKeep; i++) {
            if (existing[i].isFile()) existing[i].delete();
        }
    }
}
