package com.lclsound.player;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Offline, read-only local archive reader and integrity verifier for
 * DEAD SEA SCROLLS 2.0 (MAGI Archive). Completely decoupled from PlayerService.
 */
public final class MagiArchiveStore {
    public static final String ASSET_PATH = "magi_archive.json";

    public static final class VersionEntry {
        public final String version;
        public final int versionCode;
        public final String date;
        public final String status;
        public final String title;
        public final List<String> items;
        public final String contributor;

        VersionEntry(String version, int versionCode, String date, String status,
                     String title, List<String> items, String contributor) {
            this.version = version;
            this.versionCode = versionCode;
            this.date = date;
            this.status = status;
            this.title = title;
            this.items = items;
            this.contributor = contributor;
        }
    }

    public static final class FixEntry {
        public final String id;
        public final String version;
        public final String status;
        public final String title;
        public final String detail;

        FixEntry(String id, String version, String status, String title, String detail) {
            this.id = id;
            this.version = version;
            this.status = status;
            this.title = title;
            this.detail = detail;
        }
    }

    public static final class TimelineEntry {
        public final String era;
        public final String actor;
        public final String summary;
        public final String decision;

        TimelineEntry(String era, String actor, String summary, String decision) {
            this.era = era;
            this.actor = actor;
            this.summary = summary;
            this.decision = decision;
        }
    }

    public static final class NarrativeWork {
        public final String code;
        public final String title;
        public final int storyIndex;
        public final String writer;
        public final String status;
        public NarrativeWork(String code, String title, int storyIndex, String writer, String status) {
            this.code = code;
            this.title = title;
            this.storyIndex = storyIndex;
            this.writer = writer;
            this.status = status;
        }
    }

    public static final class NarrativeContributor {
        public final String name;
        public final String role;
        public final boolean specialGuest;
        public final String badge;
        public final String note;
        public final List<String> points;
        public NarrativeContributor(String name, String role, boolean specialGuest,
                                    String badge, String note, List<String> points) {
            this.name = name;
            this.role = role;
            this.specialGuest = specialGuest;
            this.badge = badge;
            this.note = note;
            this.points = points;
        }
    }

    public static final class StatusCheck {
        public final String label;
        public final String state;

        StatusCheck(String label, String state) {
            this.label = label;
            this.state = state;
        }
    }

    public static final class ArchiveData {
        public final String displayTitle;
        public final String currentVersion;
        public final int currentVersionCode;
        public final int expectedVersions;
        public final int expectedFixes;
        public final int expectedTimeline;
        public final List<String> anchorVersions;
        public final String expectedCrc32;
        public final List<VersionEntry> versions;
        public final List<FixEntry> fixes;
        public final List<TimelineEntry> timeline;
        public final String targetDevice;
        public final List<StatusCheck> buildChecks;
        public final List<String> knownIssues;
        public final List<String> todos;
        public final List<NarrativeWork> narrativeWorks;
        public final List<NarrativeContributor> narrativeContributors;
        public final String narrativeCreditLine;

        ArchiveData(String displayTitle, String currentVersion, int currentVersionCode,
                    int expectedVersions, int expectedFixes, int expectedTimeline,
                    List<String> anchorVersions, String expectedCrc32,
                    List<VersionEntry> versions, List<FixEntry> fixes,
                    List<TimelineEntry> timeline, String targetDevice,
                    List<StatusCheck> buildChecks, List<String> knownIssues, List<String> todos,
                    List<NarrativeWork> narrativeWorks, List<NarrativeContributor> narrativeContributors,
                    String narrativeCreditLine) {
            this.displayTitle = displayTitle;
            this.currentVersion = currentVersion;
            this.currentVersionCode = currentVersionCode;
            this.expectedVersions = expectedVersions;
            this.expectedFixes = expectedFixes;
            this.expectedTimeline = expectedTimeline;
            this.anchorVersions = anchorVersions;
            this.expectedCrc32 = expectedCrc32;
            this.versions = versions;
            this.fixes = fixes;
            this.timeline = timeline;
            this.targetDevice = targetDevice;
            this.buildChecks = buildChecks;
            this.knownIssues = knownIssues;
            this.todos = todos;
            this.narrativeWorks = narrativeWorks;
            this.narrativeContributors = narrativeContributors;
            this.narrativeCreditLine = narrativeCreditLine;
        }
    }

    public static final class IntegrityReport {
        public final boolean ok;
        public final String computedCrc32;
        public final String summary;

        IntegrityReport(boolean ok, String computedCrc32, String summary) {
            this.ok = ok;
            this.computedCrc32 = computedCrc32;
            this.summary = summary;
        }
    }

    private static java.lang.ref.SoftReference<ArchiveData> cachedArchiveRef;

    private MagiArchiveStore() {}

    public static ArchiveData load(Context ctx) {
        if (ctx == null) return null;
        ArchiveData cached = cachedArchiveRef != null ? cachedArchiveRef.get() : null;
        if (cached != null) return cached;
        InputStream is = null;
        try {
            is = ctx.getAssets().open(ASSET_PATH);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int len;
            while ((len = is.read(buf)) != -1) {
                bos.write(buf, 0, len);
            }
            String jsonStr = new String(bos.toByteArray(), "UTF-8");
            ArchiveData parsed = parse(jsonStr);
            if (parsed != null) cachedArchiveRef = new java.lang.ref.SoftReference<>(parsed);
            return parsed;
        } catch (Exception e) {
            PlaybackPrefs.appendLifecycleLog(ctx, "MagiArchive",
                    "load failed err=" + e.getClass().getSimpleName() + " msg=" + e.getMessage());
            return null;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Exception ignored) {}
            }
        }
    }

    private static ArchiveData parse(String raw) throws Exception {
        JSONObject root = new JSONObject(raw);
        String displayTitle = root.optString("displayTitle", "死海文書 // DEAD SEA SCROLLS 2.0");
        String currentVersion = root.optString("currentVersion", "");
        int currentVersionCode = root.optInt("currentVersionCode", 0);

        JSONObject integ = root.optJSONObject("integrity");
        int expV = integ != null ? integ.optInt("expectedVersions", 0) : 0;
        int expF = integ != null ? integ.optInt("expectedFixes", 0) : 0;
        int expT = integ != null ? integ.optInt("expectedTimeline", 0) : 0;
        String expCrc = integ != null ? integ.optString("crc32", "") : "";
        List<String> anchors = toStringList(integ != null ? integ.optJSONArray("anchorVersions") : null);

        List<VersionEntry> versions = new ArrayList<>();
        JSONArray vArr = root.optJSONArray("versions");
        if (vArr != null) {
            for (int i = 0; i < vArr.length(); i++) {
                JSONObject o = vArr.optJSONObject(i);
                if (o == null) continue;
                versions.add(new VersionEntry(
                        o.optString("version", ""),
                        o.optInt("versionCode", 0),
                        o.optString("date", ""),
                        o.optString("status", ""),
                        o.optString("title", ""),
                        toStringList(o.optJSONArray("items")),
                        o.optString("contributor", "")
                ));
            }
        }

        List<FixEntry> fixes = new ArrayList<>();
        JSONArray fArr = root.optJSONArray("fixes");
        if (fArr != null) {
            for (int i = 0; i < fArr.length(); i++) {
                JSONObject o = fArr.optJSONObject(i);
                if (o == null) continue;
                fixes.add(new FixEntry(
                        o.optString("id", ""),
                        o.optString("version", ""),
                        o.optString("status", ""),
                        o.optString("title", ""),
                        o.optString("detail", "")
                ));
            }
        }

        List<TimelineEntry> timeline = new ArrayList<>();
        JSONArray tArr = root.optJSONArray("timeline");
        if (tArr != null) {
            for (int i = 0; i < tArr.length(); i++) {
                JSONObject o = tArr.optJSONObject(i);
                if (o == null) continue;
                timeline.add(new TimelineEntry(
                        o.optString("era", ""),
                        o.optString("actor", ""),
                        o.optString("summary", ""),
                        o.optString("decision", "")
                ));
            }
        }

        JSONObject ss = root.optJSONObject("systemStatus");
        String targetDev = ss != null ? ss.optString("targetDevice", "") : "";
        List<StatusCheck> checks = new ArrayList<>();
        if (ss != null) {
            JSONArray cArr = ss.optJSONArray("buildChecks");
            if (cArr != null) {
                for (int i = 0; i < cArr.length(); i++) {
                    JSONObject o = cArr.optJSONObject(i);
                    if (o == null) continue;
                    checks.add(new StatusCheck(o.optString("label", ""), o.optString("state", "")));
                }
            }
        }
        List<String> knownIssues = toStringList(ss != null ? ss.optJSONArray("knownIssues") : null);
        List<String> todos = toStringList(ss != null ? ss.optJSONArray("todos") : null);

        List<NarrativeWork> nWorks = new ArrayList<>();
        List<NarrativeContributor> nContribs = new ArrayList<>();
        String nCredit = "NARRATIVE ARCHIVE — WRITTEN BY CHATGPT · 白龍娘";
        JSONObject na = root.optJSONObject("narrativeArchive");
        if (na != null) {
            nCredit = na.optString("creditLine", nCredit);
            JSONArray nwArr = na.optJSONArray("works");
            if (nwArr != null) {
                for (int i = 0; i < nwArr.length(); i++) {
                    JSONObject o = nwArr.optJSONObject(i);
                    if (o == null) continue;
                    nWorks.add(new NarrativeWork(
                            o.optString("code", ""),
                            o.optString("title", ""),
                            o.optInt("storyIndex", i + 1),
                            o.optString("writer", "ChatGPT · 白龍娘"),
                            o.optString("status", "已定稿")));
                }
            }
            JSONArray ncArr = na.optJSONArray("contributors");
            if (ncArr != null) {
                for (int i = 0; i < ncArr.length(); i++) {
                    JSONObject o = ncArr.optJSONObject(i);
                    if (o == null) continue;
                    nContribs.add(new NarrativeContributor(
                            o.optString("name", ""),
                            o.optString("role", ""),
                            o.optBoolean("specialGuest", false),
                            o.optString("badge", ""),
                            o.optString("note", ""),
                            toStringList(o.optJSONArray("points"))));
                }
            }
        }
        return new ArchiveData(displayTitle, currentVersion, currentVersionCode,
                expV, expF, expT, anchors, expCrc, versions, fixes, timeline,
                targetDev, checks, knownIssues, todos,
                nWorks, nContribs, nCredit);
    }

    public static IntegrityReport verifyIntegrity(ArchiveData data) {
        if (data == null) {
            return new IntegrityReport(false, "00000000", "校驗異常 · 無法讀取本地檔案");
        }
        Set<String> presentVersions = new HashSet<>();
        StringBuilder canonSb = new StringBuilder(4096);
        canonSb.append("MAGI_ARCHIVE_V3|")
                .append(norm(data.currentVersion)).append('|')
                .append(data.currentVersionCode).append('|')
                .append(data.versions.size()).append('|')
                .append(data.fixes.size()).append('|')
                .append(data.timeline.size()).append('|');
        for (VersionEntry v : data.versions) {
            presentVersions.add(v.version);
            canonSb.append("V:").append(norm(v.version)).append('|')
                    .append(v.versionCode).append('|')
                    .append(norm(v.date)).append('|')
                    .append(norm(v.status)).append('|')
                    .append(norm(v.title)).append('|')
                    .append(norm(v.contributor)).append('|');
            if (v.items != null) {
                for (String it : v.items) {
                    canonSb.append(norm(it)).append(';');
                }
            }
            canonSb.append('\n');
        }
        for (FixEntry fx : data.fixes) {
            canonSb.append("F:").append(norm(fx.id)).append('|')
                    .append(norm(fx.version)).append('|')
                    .append(norm(fx.status)).append('|')
                    .append(norm(fx.title)).append('|')
                    .append(norm(fx.detail)).append('\n');
        }
        for (TimelineEntry tl : data.timeline) {
            canonSb.append("T:").append(norm(tl.era)).append('|')
                    .append(norm(tl.actor)).append('|')
                    .append(norm(tl.summary)).append('|')
                    .append(norm(tl.decision)).append('\n');
        }
        canonSb.append("S:").append(norm(data.targetDevice)).append('|');
        for (StatusCheck sc : data.buildChecks) {
            canonSb.append(norm(sc.label)).append('=').append(norm(sc.state)).append(';');
        }
        canonSb.append('|');
        for (String ki : data.knownIssues) {
            canonSb.append(norm(ki)).append(';');
        }
        canonSb.append('|');
        for (String td : data.todos) {
            canonSb.append(norm(td)).append(';');
        }
        String canon = canonSb.toString();

        CRC32 crc = new CRC32();
        try {
            crc.update(canon.getBytes("UTF-8"));
        } catch (Exception ignored) {
            crc.update(canon.getBytes());
        }
        String computed = String.format(Locale.US, "%08X", crc.getValue() & 0xFFFFFFFFL);

        boolean countOk = data.versions.size() >= data.expectedVersions
                && data.fixes.size() >= data.expectedFixes
                && data.timeline.size() >= data.expectedTimeline;
        boolean anchorsOk = true;
        String missingAnchor = "";
        for (String a : data.anchorVersions) {
            if (!presentVersions.contains(a)) {
                anchorsOk = false;
                missingAnchor = a;
                break;
            }
        }
        boolean crcOk = data.expectedCrc32.isEmpty() || data.expectedCrc32.equalsIgnoreCase(computed);

        boolean ok = countOk && anchorsOk && crcOk;
        String summary;
        if (ok) {
            summary = "校驗通過 · 版本 " + data.versions.size()
                    + " / 修復 " + data.fixes.size()
                    + " / 歷程 " + data.timeline.size()
                    + " · CRC32 " + computed;
        } else if (!anchorsOk) {
            summary = "校驗警告 · 缺失關鍵歷史錨點：" + missingAnchor;
        } else if (!countOk) {
            summary = "校驗警告 · 記錄數少於基線（V:" + data.versions.size() + "/" + data.expectedVersions + "）";
        } else {
            summary = "校驗警告 · CRC32 不一致（預期 " + data.expectedCrc32 + " / 實際 " + computed + "）";
        }
        return new IntegrityReport(ok, computed, summary);
    }

    private static List<String> toStringList(JSONArray arr) {
        List<String> out = new ArrayList<>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            String s = arr.optString(i, "");
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static final String ARCHIVE_PREFS_NAME = "magi_archive_prefs";
    private static final String KEY_EPILOGUE_UNLOCKED = "epilogue_unlocked";
    private static final String KEY_LOG02_UNLOCKED = "log02_unlocked";
    private static final String KEY_EPILOGUE02_UNLOCKED = "epilogue02_unlocked";
    private static final String KEY_LOG03_UNLOCKED = "log03_unlocked";
    private static final String KEY_LOG04_UNLOCKED = "log04_unlocked";
    private static final String KEY_LOG05_UNLOCKED = "log05_unlocked";
    private static final String KEY_LOG06_UNLOCKED = "log06_unlocked";
    private static final String KEY_EXTRA01_UNLOCKED = "extra01_unlocked";
    private static final String KEY_LOG07_UNLOCKED = "log07_unlocked";
    private static final String KEY_LOG08_UNLOCKED = "log08_unlocked";
    private static final String KEY_LOG09_UNLOCKED = "log09_unlocked";
    private static final String KEY_SPECIAL120_UNLOCKED = "special120_unlocked";

    private static SharedPreferences archivePrefs(Context ctx) {
        return ctx.getSharedPreferences(ARCHIVE_PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEpilogueUnlocked(Context ctx) {
        if (ctx == null) return false;
        SharedPreferences p = archivePrefs(ctx);
        if (p.contains(KEY_EPILOGUE_UNLOCKED)) {
            return p.getBoolean(KEY_EPILOGUE_UNLOCKED, false);
        }
        // One-time silent migration from legacy PlaybackPrefs key
        boolean legacy = PlaybackPrefs.isEpilogueUnlocked(ctx);
        if (legacy) {
            p.edit().putBoolean(KEY_EPILOGUE_UNLOCKED, true).commit();
        }
        return legacy;
    }

    public static void setEpilogueUnlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_EPILOGUE_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog02Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG02_UNLOCKED, false);
    }

    public static void setLog02Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG02_UNLOCKED, unlocked).commit();
    }

    public static boolean isEpilogue02Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_EPILOGUE02_UNLOCKED, false);
    }

    public static void setEpilogue02Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_EPILOGUE02_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog03Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG03_UNLOCKED, false);
    }

    public static void setLog03Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG03_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog04Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG04_UNLOCKED, false);
    }

    public static void setLog04Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG04_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog05Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG05_UNLOCKED, false);
    }

    public static void setLog05Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG05_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog06Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG06_UNLOCKED, false);
    }

    public static void setLog06Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG06_UNLOCKED, unlocked).commit();
    }

    public static boolean isExtra01Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_EXTRA01_UNLOCKED, false);
    }

    public static void setExtra01Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_EXTRA01_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog07Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG07_UNLOCKED, false);
    }

    public static void setLog07Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG07_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog08Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG08_UNLOCKED, false);
    }

    public static void setLog08Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG08_UNLOCKED, unlocked).commit();
    }

    public static boolean isLog09Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_LOG09_UNLOCKED, false);
    }

    public static void setLog09Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_LOG09_UNLOCKED, unlocked).commit();
    }

    public static boolean isSpecial120Unlocked(Context ctx) {
        if (ctx == null) return false;
        return archivePrefs(ctx).getBoolean(KEY_SPECIAL120_UNLOCKED, false);
    }

    public static void setSpecial120Unlocked(Context ctx, boolean unlocked) {
        if (ctx == null) return;
        archivePrefs(ctx).edit().putBoolean(KEY_SPECIAL120_UNLOCKED, unlocked).commit();
    }

    private static String norm(String s) {
        return s == null ? "" : s;
    }
}
