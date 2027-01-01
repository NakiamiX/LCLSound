package com.lclsound.player;

import com.lclsound.player.update.UpdateFlavorGuard;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * Lightweight zero-dependency GitHub Releases updater for LCL Sound.
 * - Matches full vs carLite APK asset automatically via BuildConfig.HAS_CAR_LITE_MODE.
 * - Supports 24h throttled silent auto-checks (gated on PlaybackPrefs.isAutoOnlineLyrics).
 * - Supports foreground progress callback + background Notification download progress.
 * - Launches system installer using UpdateApkProvider (API 24+) or file:// (API 22-23).
 */
public final class AppUpdateManager {
    private static final String RELEASES_API = "https://api.github.com/repos/NakiamiX/LCLSound/releases/latest";
    private static final String PREF_NAME = "lcl_update_prefs";
    private static final String KEY_LAST_CHECK_MS = "last_check_ms";
    private static final long AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;
    private static final String NOTIF_CHANNEL_ID = "lcl_update_channel";
    private static final int NOTIF_ID = 9337;
    private static final String UPDATE_DIR = "updates";
    private static final long MAX_APK_BYTES = 80L * 1024L * 1024L;
    private static final int MAX_RELEASE_JSON_CHARS = 2 * 1024 * 1024;
    private static final String EXPECTED_CERT_SHA256 = "C9C61071EB86F8D3BF6087319088E88A3D37A389E1DC4472D6A5D02317197F0B";
    private static final String USER_AGENT = "LCLSound-Updater/" + BuildConfig.VERSION_NAME;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean checking = false;
    private static volatile boolean downloading = false;
    private static volatile boolean cancelRequested = false;
    private static volatile SSLSocketFactory cachedCompatSslFactory = null;
    private static volatile boolean compatSslAttempted = false;
    private static volatile String compatSslStatus = "uninitialized";

    /**
     * On legacy Android 5.1.1 (API 22) devices missing newer public CA roots,
     * loads optional bundled public root certificates from res/raw/lcl_extra_roots(.pem)
     * and validates via a composite TrustManager (system default first, then bundled roots).
     * Never disables certificate verification.
     */
    private static void applyCompatSsl(HttpURLConnection conn, Context appCtx) {
        if (!(conn instanceof HttpsURLConnection) || appCtx == null) return;
        if (Build.VERSION.SDK_INT >= 26) return;
        SSLSocketFactory factory = getCompatSslFactory(appCtx);
        if (factory != null) {
            ((HttpsURLConnection) conn).setSSLSocketFactory(factory);
        }
    }

    private static synchronized SSLSocketFactory getCompatSslFactory(Context appCtx) {
        if (compatSslAttempted) return cachedCompatSslFactory;
        compatSslAttempted = true;
        try {
            int rawId = R.raw.lcl_extra_roots;
            TrustManagerFactory sysTmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            sysTmf.init((KeyStore) null);
            final X509TrustManager sysTm = findX509TrustManager(sysTmf.getTrustManagers());
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            KeyStore extraKs = KeyStore.getInstance(KeyStore.getDefaultType());
            extraKs.load(null, null);
            int idx = 0;
            InputStream is = appCtx.getResources().openRawResource(rawId);
            StringBuilder pemBuf = new StringBuilder();
            try {
                BufferedReader pemReader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
                String pemLine;
                while ((pemLine = pemReader.readLine()) != null) {
                    pemBuf.append(pemLine).append('\n');
                }
            } finally {
                try { is.close(); } catch (Exception ignored) {}
            }
            // Parse each PEM block independently so API 22 Conscrypt never drops subsequent roots.
            final String beginMark = "-----BEGIN CERTIFICATE-----";
            final String endMark = "-----END CERTIFICATE-----";
            String pemAll = pemBuf.toString();
            int searchPos = 0;
            int failedBlocks = 0;
            while (true) {
                int start = pemAll.indexOf(beginMark, searchPos);
                if (start < 0) break;
                int end = pemAll.indexOf(endMark, start);
                if (end < 0) break;
                String block = pemAll.substring(start, end + endMark.length()) + "\n";
                searchPos = end + endMark.length();
                try {
                    Certificate c = cf.generateCertificate(new java.io.ByteArrayInputStream(block.getBytes("UTF-8")));
                    extraKs.setCertificateEntry("lcl_root_" + (idx++), c);
                } catch (Throwable blockErr) {
                    failedBlocks++;
                }
            }
            if (idx == 0) {
                compatSslStatus = "empty(failed=" + failedBlocks + ")";
                return null;
            }
            TrustManagerFactory extraTmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            extraTmf.init(extraKs);
            final X509TrustManager extraTm = findX509TrustManager(extraTmf.getTrustManagers());
            if (extraTm == null) return null;
            X509TrustManager composite = new X509TrustManager() {
                @Override public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                    if (sysTm != null) sysTm.checkClientTrusted(chain, authType);
                    else extraTm.checkClientTrusted(chain, authType);
                }
                @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                    if (sysTm != null) {
                        try {
                            sysTm.checkServerTrusted(chain, authType);
                            return;
                        } catch (CertificateException ignored) {
                            // Fallback to bundled public CA roots for legacy API 22 trust stores.
                        }
                    }
                    extraTm.checkServerTrusted(chain, authType);
                }
                @Override public X509Certificate[] getAcceptedIssuers() {
                    X509Certificate[] a = sysTm != null ? sysTm.getAcceptedIssuers() : new X509Certificate[0];
                    X509Certificate[] b = extraTm.getAcceptedIssuers();
                    X509Certificate[] out = new X509Certificate[a.length + b.length];
                    System.arraycopy(a, 0, out, 0, a.length);
                    System.arraycopy(b, 0, out, a.length, b.length);
                    return out;
                }
            };
            SSLContext sc = SSLContext.getInstance("TLSv1.2");
            sc.init(null, new TrustManager[]{composite}, null);
            cachedCompatSslFactory = new Tls12CompatSocketFactory(sc.getSocketFactory());
            compatSslStatus = "ok:" + idx + ",tls12" + (failedBlocks > 0 ? ",fail=" + failedBlocks : "");
        } catch (Throwable sslErr) {
            cachedCompatSslFactory = null;
            compatSslStatus = "err:" + sslErr.getClass().getSimpleName()
                    + (sslErr.getMessage() != null ? ":" + sslErr.getMessage() : "");
        }
        return cachedCompatSslFactory;
    }

    private static String appendClockSkewHintIfNeeded(Throwable err, String msg) {
        String lower = msg == null ? "" : msg.toLowerCase(Locale.US);
        boolean certTimeErr = lower.contains("not yet valid")
                || lower.contains("expired")
                || lower.contains("current time")
                || err instanceof java.security.cert.CertificateExpiredException
                || err instanceof java.security.cert.CertificateNotYetValidException;
        if (!certTimeErr && err != null && err.getCause() != null) {
            Throwable c = err.getCause();
            String cl = c.getMessage() == null ? "" : c.getMessage().toLowerCase(Locale.US);
            certTimeErr = cl.contains("not yet valid")
                    || cl.contains("expired")
                    || c instanceof java.security.cert.CertificateExpiredException
                    || c instanceof java.security.cert.CertificateNotYetValidException;
        }
        int year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        if (certTimeErr || (year < 2025 && (lower.contains("ssl") || lower.contains("cert") || lower.contains("trust")))) {
            return msg + "（系統時間可能未同步，請等待 GPS／網路對時後重試）";
        }
        return msg;
    }

    private static X509TrustManager findX509TrustManager(TrustManager[] tms) {
        if (tms == null) return null;
        for (TrustManager tm : tms) {
            if (tm instanceof X509TrustManager) return (X509TrustManager) tm;
        }
        return null;
    }

    /**
     * Ensures TLSv1.2 is explicitly enabled on sockets created by Android 5.1.1 (API 22)
     * Conscrypt while delegating SNI and hostname verification directly to the platform factory.
     */
    private static final class Tls12CompatSocketFactory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;

        Tls12CompatSocketFactory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        private java.net.Socket patch(java.net.Socket s) {
            if (s instanceof javax.net.ssl.SSLSocket) {
                try {
                    javax.net.ssl.SSLSocket ssl = (javax.net.ssl.SSLSocket) s;
                    String[] supported = ssl.getSupportedProtocols();
                    if (supported != null) {
                        java.util.List<String> enabled = new java.util.ArrayList<String>();
                        for (String proto : supported) {
                            if ("TLSv1.2".equals(proto) || "TLSv1.1".equals(proto) || "TLSv1".equals(proto)) {
                                enabled.add(proto);
                            }
                        }
                        if (!enabled.isEmpty()) {
                            ssl.setEnabledProtocols(enabled.toArray(new String[0]));
                        }
                    }
                } catch (Throwable ignored) {}
            }
            return s;
        }

        @Override public String[] getDefaultCipherSuites() { return delegate.getDefaultCipherSuites(); }
        @Override public String[] getSupportedCipherSuites() { return delegate.getSupportedCipherSuites(); }
        @Override public java.net.Socket createSocket(java.net.Socket s, String host, int port, boolean autoClose) throws java.io.IOException {
            return patch(delegate.createSocket(s, host, port, autoClose));
        }
        @Override public java.net.Socket createSocket(String host, int port) throws java.io.IOException {
            return patch(delegate.createSocket(host, port));
        }
        @Override public java.net.Socket createSocket(String host, int port, java.net.InetAddress localHost, int localPort) throws java.io.IOException {
            return patch(delegate.createSocket(host, port, localHost, localPort));
        }
        @Override public java.net.Socket createSocket(java.net.InetAddress host, int port) throws java.io.IOException {
            return patch(delegate.createSocket(host, port));
        }
        @Override public java.net.Socket createSocket(java.net.InetAddress address, int port, java.net.InetAddress localAddress, int localPort) throws java.io.IOException {
            return patch(delegate.createSocket(address, port, localAddress, localPort));
        }
    }

    public static final class UpdateInfo {
        public final String tagName;
        public final String versionName;
        public final String htmlUrl;
        public final String apkUrl;
        public final String apkName;
        public final long apkSizeBytes;
        public final String releaseNotes;

        public UpdateInfo(String tagName, String versionName, String htmlUrl,
                          String apkUrl, String apkName, long apkSizeBytes, String releaseNotes) {
            this.tagName = tagName;
            this.versionName = versionName;
            this.htmlUrl = htmlUrl;
            this.apkUrl = apkUrl;
            this.apkName = apkName;
            this.apkSizeBytes = apkSizeBytes;
            this.releaseNotes = releaseNotes;
        }
    }

    public interface CheckCallback {
        void onUpdateAvailable(UpdateInfo info);
        void onNoUpdate(String currentVersion);
        void onError(String message);
    }

    public interface DownloadCallback {
        void onProgress(int percent, long downloadedBytes, long totalBytes);
        void onCompleted(File apkFile);
        void onCancelled();
        void onError(String message);
    }

    public static boolean isDownloading() {
        return downloading;
    }

    public static void cancelDownload() {
        cancelRequested = true;
    }

    public static String normalizeVersion(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1).trim();
        return s;
    }

    /** Returns > 0 if remote > local, 0 if equal, < 0 if remote < local. */
    public static int compareVersions(String remoteRaw, String localRaw) {
        String r = normalizeVersion(remoteRaw);
        String l = normalizeVersion(localRaw);
        if (r.equals(l)) return 0;
        String[] rp = r.split("[^0-9]+");
        String[] lp = l.split("[^0-9]+");
        int n = Math.max(rp.length, lp.length);
        for (int i = 0; i < n; i++) {
            int rv = 0, lv = 0;
            if (i < rp.length && !rp[i].isEmpty()) {
                try { rv = Integer.parseInt(rp[i]); } catch (NumberFormatException ignored) {}
            }
            if (i < lp.length && !lp[i].isEmpty()) {
                try { lv = Integer.parseInt(lp[i]); } catch (NumberFormatException ignored) {}
            }
            if (rv != lv) return Integer.compare(rv, lv);
        }
        return 0;
    }

    public static String formatBytes(long bytes) {
        if (bytes <= 0L) return "0 MB";
        return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f));
    }

    public static void checkForUpdates(final Context ctx, final boolean manual, final CheckCallback cb) {
        if (ctx == null) return;
        final Context appCtx = ctx.getApplicationContext();
        final SharedPreferences sp = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        if (!manual) {
            if (!PlaybackPrefs.isAutoOnlineLyrics(appCtx)) return;
            long last = sp.getLong(KEY_LAST_CHECK_MS, 0L);
            if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return;
        }
        synchronized (AppUpdateManager.class) {
            if (checking) return;
            checking = true;
        }
        Thread t = new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(RELEASES_API);
                conn = (HttpURLConnection) url.openConnection();
                applyCompatSsl(conn, appCtx);
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setUseCaches(false);
                conn.setRequestProperty("Connection", "close");
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", USER_AGENT);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    throw new RuntimeException("HTTP " + code);
                }
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    if (sb.length() + line.length() > MAX_RELEASE_JSON_CHARS) {
                        throw new SecurityException("Release metadata exceeds size limit");
                    }
                    sb.append(line);
                }
                br.close();

                JSONObject json = new JSONObject(sb.toString());
                String tag = json.optString("tag_name", "").trim();
                String ver = normalizeVersion(tag);
                String htmlUrl = json.optString("html_url", "https://github.com/NakiamiX/LCLSound/releases").trim();
                String body = json.optString("body", "").trim();
                if (body.length() > 4000) body = body.substring(0, 4000) + "...";

                sp.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply();

                String curVer = BuildConfig.VERSION_NAME;
                if (ver.isEmpty() || compareVersions(ver, curVer) <= 0) {
                    if (cb != null) MAIN.post(() -> cb.onNoUpdate(curVer));
                    return;
                }

                JSONArray assets = json.optJSONArray("assets");
                String matchedUrl = "";
                String matchedName = "";
                long matchedSize = 0L;
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a == null) continue;
                        String name = a.optString("name", "").trim();
                        String dl = a.optString("browser_download_url", "").trim();
                        long sz = a.optLong("size", 0L);
                        if (dl.isEmpty()) continue;
                        if (UpdateFlavorGuard.matchesCurrentFlavor(name, BuildConfig.HAS_CAR_LITE_MODE)) {
                            matchedUrl = dl; matchedName = name; matchedSize = sz;
                            break;
                        }
                    }
                }
                if (matchedUrl.isEmpty()) {
                    throw new SecurityException("Release has no APK explicitly matching this edition; cross-edition install blocked");
                }
                final UpdateInfo info = new UpdateInfo(tag, ver, htmlUrl, matchedUrl, matchedName, matchedSize, body);
                if (cb != null) MAIN.post(() -> cb.onUpdateAvailable(info));
            } catch (Throwable e) {
                if (cb != null) {
                    String baseMsg = e.getMessage() != null ? e.getMessage() : "Network error";
                    if (Build.VERSION.SDK_INT < 26 && baseMsg.contains("Trust anchor")) {
                        baseMsg = baseMsg + " [CA:" + compatSslStatus + "]";
                    }
                    baseMsg = appendClockSkewHintIfNeeded(e, baseMsg);
                    final String msg = baseMsg;
                    MAIN.post(() -> cb.onError(msg));
                }
            } finally {
                if (conn != null) conn.disconnect();
                synchronized (AppUpdateManager.class) { checking = false; }
            }
        }, "lcl-app-updater");
        t.setDaemon(true);
        t.start();
    }

    public static void startDownload(final Context ctx, final UpdateInfo info,
                                     final boolean backgroundNotif, final DownloadCallback cb) {
        if (ctx == null || info == null || info.apkUrl == null || info.apkUrl.isEmpty()) {
            if (cb != null) cb.onError("Missing APK URL");
            return;
        }
        synchronized (AppUpdateManager.class) {
            if (downloading) {
                if (cb != null) MAIN.post(() -> cb.onError("An update download is already in progress"));
                return;
            }
            downloading = true;
            cancelRequested = false;
        }
        final Context appCtx = ctx.getApplicationContext();

        Thread t = new Thread(() -> {
            HttpURLConnection conn = null;
            FileOutputStream fos = null;
            File partFile = null;
            try {
                File dir = getUpdateDir(appCtx);
                if (!dir.exists()) dir.mkdirs();
                // Clean old cached APKs
                File[] old = dir.listFiles();
                if (old != null) {
                    for (File f : old) {
                        if (f.isFile() && (f.getName().endsWith(".apk") || f.getName().endsWith(".part"))) {
                            f.delete();
                        }
                    }
                }
                String safeName = (info.apkName != null && info.apkName.endsWith(".apk"))
                        ? info.apkName.replaceAll("[^a-zA-Z0-9._-]", "_")
                        : ("LCLSound_" + info.versionName + ".apk");
                final File finalFile = new File(dir, safeName);
                partFile = new File(dir, safeName + ".part");

                URL currentUrl = new URL(info.apkUrl);
                int code = -1;
                int hopIdx = 0;
                try {
                    for (int hop = 0; hop < 6; hop++) {
                        hopIdx = hop;
                        if (!"https".equalsIgnoreCase(currentUrl.getProtocol())) {
                            throw new SecurityException("Blocked non-HTTPS update URL: " + currentUrl.getHost());
                        }
                        int maxAttempts = 2;
                        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                            if (conn != null) { conn.disconnect(); conn = null; }
                            conn = (HttpURLConnection) currentUrl.openConnection();
                            applyCompatSsl(conn, appCtx);
                            conn.setInstanceFollowRedirects(false);
                            conn.setUseCaches(false);
                            conn.setConnectTimeout(30000);
                            conn.setReadTimeout(45000);
                            conn.setRequestProperty("Connection", "close");
                            conn.setRequestProperty("User-Agent", USER_AGENT);
                            conn.setRequestProperty("Accept", "application/octet-stream, */*");
                            try {
                                code = conn.getResponseCode();
                                break;
                            } catch (java.io.IOException ioEx) {
                                String ioMsg = ioEx.getMessage() != null ? ioEx.getMessage() : "";
                                boolean transientSslOrTimeout = (ioEx instanceof javax.net.ssl.SSLHandshakeException)
                                        || (ioEx instanceof java.net.SocketTimeoutException)
                                        || ioMsg.toLowerCase(Locale.US).contains("timed out");
                                if (attempt < maxAttempts && transientSslOrTimeout && !cancelRequested) {
                                    continue;
                                }
                                throw ioEx;
                            }
                        }
                        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                            String loc = conn.getHeaderField("Location");
                            if (loc == null || loc.trim().isEmpty()) break;
                            currentUrl = new URL(currentUrl, loc.trim());
                            continue;
                        }
                        break;
                    }
                } catch (Throwable hopErr) {
                    String host = currentUrl != null ? currentUrl.getHost() : "?";
                    String rawMsg = hopErr.getMessage() != null ? hopErr.getMessage() : hopErr.getClass().getSimpleName();
                    String suffix = " [" + host + " #" + hopIdx + "]";
                    if (Build.VERSION.SDK_INT < 26 && (rawMsg.contains("Trust anchor") || rawMsg.toLowerCase(Locale.US).contains("ssl"))) {
                        suffix = suffix + " [CA:" + compatSslStatus + "]";
                    }
                    throw new java.io.IOException(appendClockSkewHintIfNeeded(hopErr, rawMsg + suffix), hopErr);
                }
                if (code < 200 || code >= 300) {
                    throw new RuntimeException("HTTP " + code + " (" + currentUrl.getHost() + ")");
                }
                long total = conn.getContentLength();
                if (total <= 0L) total = info.apkSizeBytes;
                if (total > MAX_APK_BYTES) {
                    throw new SecurityException("APK exceeds max size limit (80 MB)");
                }

                InputStream is = conn.getInputStream();
                fos = new FileOutputStream(partFile);
                byte[] buf = new byte[16384];
                long got = 0L;
                int lastPct = -1;
                long lastNotifyMs = 0L;
                int read;
                while ((read = is.read(buf)) != -1) {
                    if (cancelRequested) {
                        throw new InterruptedException("cancelled");
                    }
                    got += read;
                    if (got > MAX_APK_BYTES) {
                        throw new SecurityException("APK download exceeded 80 MB limit");
                    }
                    fos.write(buf, 0, read);
                    int pct = total > 0L ? (int) Math.min(100L, (got * 100L) / total) : -1;
                    long now = System.currentTimeMillis();
                    if (pct != lastPct || now - lastNotifyMs >= 250L) {
                        lastPct = pct;
                        lastNotifyMs = now;
                        final int fpct = Math.max(0, pct);
                        final long fgot = got;
                        final long ftot = total;
                        if (backgroundNotif) {
                            postProgressNotification(appCtx, info.versionName, fpct, fgot, ftot);
                        }
                        if (cb != null) MAIN.post(() -> cb.onProgress(fpct, fgot, ftot));
                    }
                }
                fos.flush();
                fos.close();
                fos = null;
                is.close();

                if (!partFile.renameTo(finalFile)) {
                    throw new RuntimeException("Rename failed");
                }
                verifyDownloadedApk(appCtx, finalFile);
                if (Build.VERSION.SDK_INT < 24) {
                    ensureLegacyReadable(finalFile);
                }
                if (backgroundNotif) {
                    postInstallReadyNotification(appCtx, info.versionName, finalFile);
                }
                if (cb != null) MAIN.post(() -> cb.onCompleted(finalFile));
            } catch (InterruptedException ie) {
                if (partFile != null && partFile.exists()) partFile.delete();
                clearNotification(appCtx);
                if (cb != null) MAIN.post(cb::onCancelled);
            } catch (Throwable e) {
                if (partFile != null && partFile.exists()) partFile.delete();
                clearNotification(appCtx);
                final String msg = e.getMessage() != null ? e.getMessage() : "Download error";
                if (cb != null) MAIN.post(() -> cb.onError(msg));
            } finally {
                try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
                if (conn != null) conn.disconnect();
                synchronized (AppUpdateManager.class) { downloading = false; }
            }
        }, "lcl-app-updater-dl");
        t.setDaemon(true);
        t.start();
    }

    private static File getUpdateDir(Context appCtx) {
        if (Build.VERSION.SDK_INT < 24) {
            try {
                File ext = appCtx.getExternalCacheDir();
                if (ext != null && (ext.exists() || ext.mkdirs()) && ext.canWrite()) {
                    return new File(ext, UPDATE_DIR);
                }
            } catch (Throwable ignored) {}
        }
        return new File(appCtx.getCacheDir(), UPDATE_DIR);
    }

    private static void ensureLegacyReadable(File apkFile) {
        if (apkFile == null) return;
        try {
            File parent = apkFile.getParentFile();
            if (parent != null) {
                parent.setExecutable(true, false);
                parent.setReadable(true, false);
            }
            apkFile.setReadable(true, false);
        } catch (Throwable ignored) {}
    }

    public static Intent buildInstallIntent(Context ctx, File apkFile) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri;
        if (Build.VERSION.SDK_INT >= 24) {
            uri = UpdateApkProvider.getUriForApk(ctx, apkFile);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            ensureLegacyReadable(apkFile);
            uri = Uri.fromFile(apkFile);
        }
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    public static boolean launchInstaller(Context ctx, File apkFile) {
        if (ctx == null || apkFile == null || !apkFile.isFile()) return false;
        try {
            ctx.startActivity(buildInstallIntent(ctx, apkFile));
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static NotificationManager ensureChannel(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    NOTIF_CHANNEL_ID, "LCL Sound Update", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        return nm;
    }

    private static void postProgressNotification(Context ctx, String ver, int pct, long got, long total) {
        NotificationManager nm = ensureChannel(ctx);
        if (nm == null) return;
        try {
            Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                    ? new Notification.Builder(ctx, NOTIF_CHANNEL_ID)
                    : new Notification.Builder(ctx);
            b.setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(ZhConverter.tr("LCL Sound 下載更新 v" + ver))
                    .setContentText(pct + "% · " + formatBytes(got) + (total > 0 ? " / " + formatBytes(total) : ""))
                    .setOngoing(true)
                    .setProgress(100, pct, total <= 0);
            nm.notify(NOTIF_ID, b.build());
        } catch (Throwable ignored) {}
    }

    private static void postInstallReadyNotification(Context ctx, String ver, File apkFile) {
        NotificationManager nm = ensureChannel(ctx);
        if (nm == null) return;
        try {
            Intent installIntent = buildInstallIntent(ctx, apkFile);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
            PendingIntent pi = PendingIntent.getActivity(ctx, 0, installIntent, flags);
            Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                    ? new Notification.Builder(ctx, NOTIF_CHANNEL_ID)
                    : new Notification.Builder(ctx);
            b.setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(ZhConverter.tr("LCL Sound v" + ver + " 下載完成"))
                    .setContentText(ZhConverter.tr("點擊安裝更新（覆蓋安裝保留所有設定）"))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(NOTIF_ID, b.build());
        } catch (Throwable ignored) {}
    }

    public static void clearNotification(Context ctx) {
        if (ctx == null) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            try { nm.cancel(NOTIF_ID); } catch (Throwable ignored) {}
        }
    }

    private static void verifyDownloadedApk(Context ctx, File apkFile) {
        if (apkFile == null || !apkFile.isFile()) {
            throw new SecurityException("APK file missing");
        }
        try {
            android.content.pm.PackageManager pm = ctx.getPackageManager();
            int flags = Build.VERSION.SDK_INT >= 28
                    ? android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
                    : android.content.pm.PackageManager.GET_SIGNATURES;
            android.content.pm.PackageInfo pi = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), flags);
            if (pi == null) {
                throw new SecurityException("Invalid APK package");
            }
            if (!ctx.getPackageName().equals(pi.packageName)) {
                throw new SecurityException("Package name mismatch: " + pi.packageName);
            }
            int apkVerCode = Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
            if (apkVerCode <= BuildConfig.VERSION_CODE) {
                throw new SecurityException("APK versionCode rollback blocked: " + apkVerCode);
            }
            byte[] certBytes = null;
            if (Build.VERSION.SDK_INT >= 28 && pi.signingInfo != null) {
                android.content.pm.Signature[] sigs = pi.signingInfo.hasMultipleSigners()
                        ? pi.signingInfo.getApkContentsSigners()
                        : pi.signingInfo.getSigningCertificateHistory();
                if (sigs != null && sigs.length > 0) certBytes = sigs[0].toByteArray();
            } else if (pi.signatures != null && pi.signatures.length > 0) {
                certBytes = pi.signatures[0].toByteArray();
            }
            if (certBytes == null) {
                throw new SecurityException("Missing APK signature");
            }
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(certBytes);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) hex.append(String.format(Locale.US, "%02X", b & 0xFF));
            if (!EXPECTED_CERT_SHA256.equals(hex.toString())) {
                throw new SecurityException("APK signing certificate mismatch");
            }
        } catch (SecurityException se) {
            apkFile.delete();
            throw se;
        } catch (Throwable t) {
            apkFile.delete();
            throw new SecurityException("APK verification failed: " + t.getMessage());
        }
    }
}
