package com.lclsound.player;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Multi-source online lyrics fetcher with strict duration + title/artist validation:
 * 1. NetEase Cloud Music (primary, best for CJK/ACG/Pop)
 * 2. Kugou Lyrics (secondary fallback)
 * 3. LRCLIB (optional international fallback with strict duration & title matching)
 */
public final class OnlineLyricsHelper {
    private static final int MAX_DURATION_DIFF_MS = 12_000;
    private static final int RELAXED_DURATION_DIFF_MS = 45_000;
    private static final int STRICT_DURATION_DIFF_MS = 8_000;
    private static final int MAX_CANDIDATE_FETCHES = 3;
    private static final int MAX_HTTP_RESPONSE_CHARS = 2 * 1024 * 1024;

    public static final class SearchResult {
        public final boolean success;
        public final String lyrics;
        public final String matchedTitle;
        public final String source;
        public final boolean savedToFile;
        public final String message;

        public SearchResult(boolean success, String lyrics, String matchedTitle,
                            String source, boolean savedToFile, String message) {
            this.success = success;
            this.lyrics = lyrics;
            this.matchedTitle = matchedTitle;
            this.source = source;
            this.savedToFile = savedToFile;
            this.message = message;
        }
    }

    private static final class LyricCandidate {
        final String content;
        final String title;
        final String source;
        final int matchScore;
        final boolean synced;
        final boolean wordTimed;

        LyricCandidate(String content, String title, String source) {
            this(content, title, source, 0, false, false);
        }

        LyricCandidate(String content, String title, String source, int matchScore, boolean synced, boolean wordTimed) {
            this.content = content;
            this.title = title;
            this.source = source;
            this.matchScore = matchScore;
            this.synced = synced;
            this.wordTimed = wordTimed;
        }
    }

    private static final String[] VERSION_KEYWORDS = {
            "live", "remix", "dj", "acoustic", "cover", "翻唱", "伴奏", "instrumental",
            "tvsize", "karaoke", "ktv", "demo", "现场", "現場", "纯音乐", "純音樂", "电音", "電音", "慢摇", "慢搖"
    };

    private OnlineLyricsHelper() {}

    public static String cleanTitle(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("\\([^)]*\\)|（[^）]*）|\\[[^\\]]*\\]|【[^】]*】", " ")
                .replaceAll("(?i)\\b(flac|320k|320kbps|hi-res|hires|mqa|wav|mp3|dsd|ape)\\b", " ")
                .replaceAll("(?i)\\s+(feat\\.|ft\\.)\\s+.*$", "")
                .replaceAll("^\\d+[.\\s_-]+", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String cleanArtist(String artist) {
        if (artist == null) return "";
        String a = artist.trim();
        if (a.isEmpty() || "未登錄演奏者".equals(a) || "<unknown>".equalsIgnoreCase(a)) {
            return "";
        }
        return a.replaceAll("\\([^)]*\\)|（[^）]*）", " ").replaceAll("\\s+", " ").trim();
    }

    public static SearchResult searchAndSave(String audioPath, String title, String artist, String customQuery) {
        return searchAndSave(audioPath, title, artist, 0, customQuery, true);
    }

    public static SearchResult searchAndSave(String audioPath, String title, String artist,
                                             int durationMs, String customQuery) {
        return searchAndSave(audioPath, title, artist, durationMs, customQuery, true);
    }

    public static SearchResult searchAndSave(String audioPath, String title, String artist,
                                             int durationMs, String customQuery, boolean enableLrcLib) {
        return searchAndSave(audioPath, title, artist, durationMs, customQuery, enableLrcLib, false);
    }

    public static SearchResult searchAndSave(String audioPath, String title, String artist,
                                             int durationMs, String customQuery, boolean enableLrcLib,
                                             boolean overwriteExisting) {
        String cleanedTitle = cleanTitle(title);
        String cleanedArtist = cleanArtist(artist);
        boolean hasCustom = customQuery != null && !customQuery.trim().isEmpty();
        String effectiveTitle = hasCustom ? cleanTitle(customQuery) : cleanedTitle;
        String query = hasCustom
                ? customQuery.trim()
                : buildQuery(cleanedTitle, cleanedArtist);

        if (query.isEmpty()) {
            return new SearchResult(false, "", "", "", false, "缺少有效識別 · 請手動檢索");
        }

        // Round 1: Strict duration (±12s) with original query (includes artist unless user entered custom query)
        LyricCandidate hit = searchAcrossTiers(query, effectiveTitle, cleanedArtist, durationMs,
                MAX_DURATION_DIFF_MS, false, enableLrcLib, hasCustom);

        // Round 1b: If custom query omitted artist (e.g. title-only "暗恋"), retry with artist appended
        String enrichedQuery = buildQuery(effectiveTitle, cleanedArtist);
        if (hit == null && hasCustom && !cleanedArtist.isEmpty()
                && !normalizeToken(query).contains(normalizeToken(cleanedArtist))) {
            hit = searchAcrossTiers(enrichedQuery, effectiveTitle, cleanedArtist, durationMs,
                    MAX_DURATION_DIFF_MS, false, enableLrcLib, false);
        }

        // Round 2: Traditional/Kanji form (e.g. 梦番地 -> 夢番地)
        if (hit == null) {
            String baseQ = (!cleanedArtist.isEmpty() && !normalizeToken(query).contains(normalizeToken(cleanedArtist)))
                    ? enrichedQuery : query;
            String tradQuery = toTraditionalForSearch(baseQ);
            String tradTitle = toTraditionalForSearch(effectiveTitle);
            if (!tradQuery.equals(query) || !tradTitle.equals(effectiveTitle)) {
                hit = searchAcrossTiers(tradQuery, tradTitle, cleanedArtist, durationMs,
                        MAX_DURATION_DIFF_MS, false, enableLrcLib, hasCustom);
            }
        }

        // Round 3: Relaxed duration (±45s) fallback for MV / intro-extended / live edits
        // Requires BOTH title AND artist match when artist is known to avoid wrong covers.
        if (hit == null && durationMs > 0 && !cleanedArtist.isEmpty()) {
            hit = searchAcrossTiers(enrichedQuery, effectiveTitle, cleanedArtist, durationMs,
                    RELAXED_DURATION_DIFF_MS, true, enableLrcLib, false);
            if (hit == null) {
                String tradEnriched = toTraditionalForSearch(enrichedQuery);
                String tradTitle = toTraditionalForSearch(effectiveTitle);
                if (!tradEnriched.equals(enrichedQuery) || !tradTitle.equals(effectiveTitle)) {
                    hit = searchAcrossTiers(tradEnriched, tradTitle, cleanedArtist, durationMs,
                            RELAXED_DURATION_DIFF_MS, true, enableLrcLib, false);
                }
            }
        }

        if (hit == null || hit.content == null || hit.content.trim().isEmpty()) {
            return new SearchResult(false, "", "", "", false, "MAGI 多源未命中（已含寬時長複檢）· 請調整關鍵詞");
        }

        java.util.List<LyricLine> checkParsed = LyricsParser.parseText(hit.content);
        if (checkParsed == null || checkParsed.isEmpty()) {
            return new SearchResult(false, "", "", "", false, "匹配內容無法解析為有效歌詞 · 請重試或調整關鍵詞");
        }
        String matchedName = (hit.title == null || hit.title.trim().isEmpty()) ? effectiveTitle : hit.title.trim();
        boolean saved = saveLrcNextToAudio(audioPath, hit.content, overwriteExisting);
        String msg = saved
                ? "已匹配 [" + hit.source + "]：" + matchedName + ".lrc"
                : "已匹配 [" + hit.source + "]：" + matchedName + "（已保留本地 .lrc／扇區唯讀 · 僅本次同調）";
        return new SearchResult(true, hit.content, matchedName, hit.source, saved, msg);
    }

    // Lyrics-only S<->T + common J-Pop Kanji pairs (keeps UI ZhConverter table minimal & untouched)
    private static final String LYRIC_SIMP =
            "梦恋泪樱风云爱叶声红苍华岁蓝银镜雾阳鸟龙剑战断灭响静残忆愿伤离归遥还终绝续语说话诗词书画见观觉闻听门开闭问间长电车东马鱼飞点齐齿忧怀温湿满浅灯烧热烟辉闪绘乐转传黑学气实杀无过这来里个时对国发经为现与说产费陈桦";
    private static final String LYRIC_TRAD =
            "夢戀淚櫻風雲愛葉聲紅蒼華歲藍銀鏡霧陽鳥龍劍戰斷滅響靜殘憶願傷離歸遙還終絕續語說話詩詞書畫見觀覺聞聽門開閉問間長電車東馬魚飛點齊齒憂懷溫濕滿淺燈燒熱煙輝閃繪樂轉傳黑學氣實殺無過這來裡個時對國發經為現與說產費陳樺";
    private static final String KANJI_VAR  = "涙桜葉絵楽転伝黒学気戦実歳";
    private static final String KANJI_SIMP = "泪樱叶绘乐转传黑学气战实岁";

    private static String toTraditionalForSearch(String s) {
        if (s == null || s.isEmpty()) return s;
        StringBuilder sb = null;
        int len = s.length();
        for (int i = 0; i < len; i++) {
            char ch = s.charAt(i);
            int idx = LYRIC_SIMP.indexOf(ch);
            if (idx >= 0 && idx < LYRIC_TRAD.length()) {
                if (sb == null) {
                    sb = new StringBuilder(len);
                    sb.append(s, 0, i);
                }
                sb.append(LYRIC_TRAD.charAt(idx));
            } else if (sb != null) {
                sb.append(ch);
            }
        }
        return sb != null ? sb.toString() : s;
    }

    private static String foldForCompare(String s) {
        if (s == null || s.isEmpty()) return "";
        String t = ZhConverter.toSimplified(s);
        StringBuilder sb = null;
        int len = t.length();
        for (int i = 0; i < len; i++) {
            char ch = t.charAt(i);
            char out = ch;
            int idx = LYRIC_TRAD.indexOf(ch);
            if (idx >= 0 && idx < LYRIC_SIMP.length()) {
                out = LYRIC_SIMP.charAt(idx);
            } else {
                int kIdx = KANJI_VAR.indexOf(ch);
                if (kIdx >= 0 && kIdx < KANJI_SIMP.length()) {
                    out = KANJI_SIMP.charAt(kIdx);
                }
            }
            if (out != ch) {
                if (sb == null) {
                    sb = new StringBuilder(len);
                    sb.append(t, 0, i);
                }
                sb.append(out);
            } else if (sb != null) {
                sb.append(ch);
            }
        }
        return sb != null ? sb.toString() : t;
    }

    private static LyricCandidate pickBetterCandidate(LyricCandidate current, LyricCandidate next) {
        if (next == null || next.content == null || next.content.trim().isEmpty()) return current;
        if (current == null) return next;
        if (next.synced != current.synced) return next.synced ? next : current;
        // Always prioritize word-by-word (karaoke) lyrics over line-level synced lyrics.
        if (next.wordTimed != current.wordTimed) return next.wordTimed ? next : current;
        return next.matchScore > current.matchScore ? next : current;
    }

    private static boolean isStrongWordTimedMatch(LyricCandidate c, int durationMs) {
        if (c == null || !c.synced || !c.wordTimed) return false;
        return durationMs > 0 ? c.matchScore >= 260 : c.matchScore >= 195;
    }

    private static LyricCandidate searchAcrossTiers(String query, String targetTitle, String cleanedArtist,
                                                    int durationMs, int maxDurationDiffMs,
                                                    boolean requireArtistMatch,
                                                    boolean enableLrcLib, boolean hasCustom) {
        LyricCandidate best = null;
        best = pickBetterCandidate(best, tryNetEase(query, targetTitle, cleanedArtist, durationMs, maxDurationDiffMs, requireArtistMatch));
        if (isStrongWordTimedMatch(best, durationMs)) return best;
        best = pickBetterCandidate(best, tryKugou(query, targetTitle, cleanedArtist, durationMs, maxDurationDiffMs, requireArtistMatch));
        if (isStrongWordTimedMatch(best, durationMs)) return best;
        best = pickBetterCandidate(best, tryQQMusic(query, targetTitle, cleanedArtist, durationMs, maxDurationDiffMs, requireArtistMatch));
        if (isStrongWordTimedMatch(best, durationMs)) return best;
        if (enableLrcLib && (best == null || !best.synced)) {
            best = pickBetterCandidate(best, tryLrcLib(targetTitle, cleanedArtist, durationMs, query, hasCustom, maxDurationDiffMs, requireArtistMatch));
        }
        return best;
    }

    public static String buildSearchQuery(String rawTitle, String rawArtist) {
        return buildQuery(cleanTitle(rawTitle), cleanArtist(rawArtist));
    }

    private static String buildQuery(String cleanedTitle, String cleanedArtist) {
        if (cleanedArtist.isEmpty()) return cleanedTitle;
        return (cleanedTitle + " " + cleanedArtist).trim();
    }

    private static String normalizeToken(String s) {
        if (s == null) return "";
        // Fold Traditional/Kanji variants to Simplified so e.g. 梦番地 matches 夢番地
        String folded = foldForCompare(s);
        return folded.toLowerCase().replaceAll("[\\s\\p{Punct}·・〜～!！?？'\"()（）\\[\\]【】]+", "");
    }

    private static boolean isTitleCompatible(String targetTitle, String candTitle) {
        String a = normalizeToken(cleanTitle(targetTitle));
        String b = normalizeToken(cleanTitle(candTitle));
        if (a.isEmpty() || b.isEmpty()) return false;
        if (a.equals(b) || a.contains(b) || b.contains(a)) return true;
        // Require at least 2-char prefix/substring overlap for longer titles
        int minLen = Math.min(a.length(), b.length());
        if (minLen >= 3) {
            int overlap = 0;
            for (int i = 0; i < minLen; i++) {
                if (a.charAt(i) == b.charAt(i)) overlap++;
                else break;
            }
            if (overlap >= Math.max(2, minLen / 2)) return true;
        }
        return false;
    }

    private static boolean isArtistCompatible(String targetArtist, String candArtist) {
        if (targetArtist == null || targetArtist.isEmpty()) return true;
        String a = normalizeToken(targetArtist);
        String b = normalizeToken(candArtist);
        if (a.isEmpty() || b.isEmpty()) return true;
        return a.contains(b) || b.contains(a);
    }

    private static boolean isDurationCompatible(int targetMs, long candMs, int maxDiffMs) {
        if (targetMs <= 0 || candMs <= 0) return true;
        return Math.abs(targetMs - candMs) <= maxDiffMs;
    }

    private static final class ScoredRef implements Comparable<ScoredRef> {
        final int score;
        final String id;
        final String key;
        final String name;

        ScoredRef(int score, String id, String key, String name) {
            this.score = score;
            this.id = id;
            this.key = key;
            this.name = name;
        }

        @Override
        public int compareTo(ScoredRef other) {
            return Integer.compare(other.score, this.score);
        }
    }

    private static int scoreCandidate(String targetTitle, String targetArtist, int targetDurationMs,
                                      String candTitle, String candArtist, long candDurationMs,
                                      boolean hasSynced, int maxDurationDiffMs, boolean requireArtistMatch) {
        int score = hasSynced ? 100 : 10;
        String nt = normalizeToken(targetTitle);
        String nc = normalizeToken(cleanTitle(candTitle));
        if (!nt.isEmpty() && nt.equals(nc)) score += 60;
        else if (isTitleCompatible(targetTitle, candTitle)) score += 30;
        else return -1;

        if (!targetArtist.isEmpty()) {
            if (isArtistCompatible(targetArtist, candArtist)) {
                score += 40;
            } else if (requireArtistMatch) {
                return -1;
            } else {
                score -= 30;
            }
        }
        // Penalize mismatched version tags (Live/Remix/DJ/伴奏/翻唱) so studio originals win.
        String rawT = targetTitle == null ? "" : targetTitle.toLowerCase();
        String rawC = candTitle == null ? "" : candTitle.toLowerCase();
        for (String kw : VERSION_KEYWORDS) {
            boolean inTarget = rawT.contains(kw);
            boolean inCand = rawC.contains(kw);
            if (inTarget != inCand) {
                score -= 60;
                break;
            }
        }
        if (targetDurationMs > 0 && candDurationMs > 0) {
            long diff = Math.abs(targetDurationMs - candDurationMs);
            if (diff <= 1500) score += 70;
            else if (diff <= 3000) score += 50;
            else if (diff <= 8000) score += 25;
            else if (diff <= MAX_DURATION_DIFF_MS) score += 5;
            else if (diff <= maxDurationDiffMs) score += 0;
            else return -1;
        }
        return score;
    }

    // --- Tier 1: NetEase Cloud Music ---
    private static LyricCandidate tryNetEase(String query, String targetTitle, String targetArtist,
                                             int durationMs, int maxDurationDiffMs, boolean requireArtistMatch) {
        try {
            String searchUrl = "https://music.163.com/api/search/get?s="
                    + URLEncoder.encode(query, "UTF-8") + "&type=1&limit=10&offset=0";
            String body = httpGet(searchUrl, "https://music.163.com/");
            if (body == null) return null;
            JSONObject root = new JSONObject(body);
            JSONObject result = root.optJSONObject("result");
            if (result == null) return null;
            JSONArray songs = result.optJSONArray("songs");
            if (songs == null || songs.length() == 0) return null;

            List<ScoredRef> refs = new ArrayList<>();
            for (int i = 0; i < songs.length(); i++) {
                JSONObject s = songs.optJSONObject(i);
                if (s == null) continue;
                long id = s.optLong("id", -1);
                if (id <= 0) continue;
                String name = s.optString("name", "");
                long dur = s.optLong("duration", 0);
                StringBuilder artistSb = new StringBuilder();
                JSONArray artists = s.optJSONArray("artists");
                if (artists != null) {
                    for (int a = 0; a < artists.length(); a++) {
                        JSONObject ao = artists.optJSONObject(a);
                        if (ao != null) artistSb.append(ao.optString("name", "")).append(' ');
                    }
                }
                int sc = scoreCandidate(targetTitle, targetArtist, durationMs, name, artistSb.toString(), dur,
                        true, maxDurationDiffMs, requireArtistMatch);
                if (sc >= 0) {
                    refs.add(new ScoredRef(sc, String.valueOf(id), "", name));
                }
            }
            Collections.sort(refs);
            LyricCandidate bestCand = null;
            for (int i = 0; i < Math.min(refs.size(), MAX_CANDIDATE_FETCHES); i++) {
                ScoredRef ref = refs.get(i);
                String lrcUrl = "https://music.163.com/api/song/lyric?os=pc&id=" + ref.id + "&lv=-1&kv=-1&tv=-1&yv=-1";
                String lrcBody = httpGet(lrcUrl, "https://music.163.com/");
                if (lrcBody == null) continue;
                JSONObject lrcRoot = new JSONObject(lrcBody);
                // Prefer word-by-word YRC converted to Enhanced LRC (<mm:ss.xx>word) when available.
                JSONObject yrcObj = lrcRoot.optJSONObject("yrc");
                if (yrcObj != null) {
                    String yrcRaw = yrcObj.optString("lyric", "");
                    String enhanced = LyricsParser.convertYrcToEnhancedLrc(yrcRaw);
                    LyricCandidate yrcCand = makeCandidate(enhanced, ref.name, "NetEase·逐字", ref.score + 40);
                    if (yrcCand != null) {
                        bestCand = pickBetterCandidate(bestCand, yrcCand);
                        if (yrcCand.wordTimed) return yrcCand;
                    }
                }
                JSONObject lrcObj = lrcRoot.optJSONObject("lrc");
                if (lrcObj == null) continue;
                String lyric = lrcObj.optString("lyric", "");
                LyricCandidate lrcCand = makeCandidate(lyric, ref.name, "NetEase", ref.score);
                if (lrcCand != null) {
                    bestCand = pickBetterCandidate(bestCand, lrcCand);
                }
            }
            return bestCand;
        } catch (Exception ignored) {
            return null;
        }
    }

    // --- Tier 2: Kugou Lyrics ---
    private static LyricCandidate tryKugou(String query, String targetTitle, String targetArtist,
                                           int durationMs, int maxDurationDiffMs, boolean requireArtistMatch) {
        try {
            // Omit &duration= filter during relaxed pass so MV/extended edits aren't excluded server-side
            String durParam = (durationMs > 0 && maxDurationDiffMs <= MAX_DURATION_DIFF_MS)
                    ? "&duration=" + durationMs : "";
            String searchUrl = "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword="
                    + URLEncoder.encode(query, "UTF-8") + durParam;
            String body = httpGet(searchUrl, null);
            if (body == null) return null;
            JSONObject root = new JSONObject(body);
            JSONArray candidates = root.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) return null;

            List<ScoredRef> refs = new ArrayList<>();
            for (int i = 0; i < Math.min(candidates.length(), 10); i++) {
                JSONObject cand = candidates.optJSONObject(i);
                if (cand == null) continue;
                String id = cand.optString("id", "");
                String accessKey = cand.optString("accesskey", "");
                if (id.isEmpty() || accessKey.isEmpty()) continue;
                String song = cand.optString("song", "");
                String singer = cand.optString("singer", "");
                long dur = cand.optLong("duration", 0);
                int sc = scoreCandidate(targetTitle, targetArtist, durationMs, song, singer, dur,
                        true, maxDurationDiffMs, requireArtistMatch);
                if (sc >= 0) {
                    refs.add(new ScoredRef(sc, id, accessKey, song));
                }
            }
            Collections.sort(refs);
            for (int i = 0; i < Math.min(refs.size(), MAX_CANDIDATE_FETCHES); i++) {
                ScoredRef ref = refs.get(i);
                String dlUrl = "https://lyrics.kugou.com/download?ver=1&client=pc&id="
                        + URLEncoder.encode(ref.id, "UTF-8")
                        + "&accesskey=" + URLEncoder.encode(ref.key, "UTF-8")
                        + "&fmt=lrc&charset=utf8";
                String dlBody = httpGet(dlUrl, null);
                if (dlBody == null) continue;
                JSONObject dlRoot = new JSONObject(dlBody);
                String b64 = dlRoot.optString("content", "");
                if (!isValidText(b64)) continue;
                byte[] decoded = Base64.decode(b64, Base64.DEFAULT);
                String content = new String(decoded, Charset.forName("UTF-8")).trim();
                LyricCandidate kgCand = makeCandidate(content, ref.name.isEmpty() ? targetTitle : ref.name, "Kugou", ref.score);
                if (kgCand != null) return kgCand;
            }
            return null;
        } catch (Exception ignored) {
            return null;
        }
    }

    // --- Tier 3: QQ Music ---
    private static LyricCandidate tryQQMusic(String query, String targetTitle, String targetArtist,
                                             int durationMs, int maxDurationDiffMs, boolean requireArtistMatch) {
        try {
            String searchUrl = "https://c.y.qq.com/soso/fcgi-bin/client_search_cp?p=1&n=10&w="
                    + URLEncoder.encode(query, "UTF-8") + "&format=json";
            String body = httpGet(searchUrl, "https://y.qq.com/");
            if (body == null || body.isEmpty()) return null;
            JSONObject root = new JSONObject(body);
            JSONObject data = root.optJSONObject("data");
            JSONObject songObj = data != null ? data.optJSONObject("song") : null;
            JSONArray list = songObj != null ? songObj.optJSONArray("list") : null;
            if (list == null || list.length() == 0) return null;

            List<ScoredRef> refs = new ArrayList<>();
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.optJSONObject(i);
                if (item == null) continue;
                String mid = item.optString("songmid", "");
                String name = item.optString("songname", "");
                if (mid.isEmpty() || name.isEmpty()) continue;
                long durMs = item.optLong("interval", 0L) * 1000L;
                StringBuilder singerSb = new StringBuilder();
                JSONArray singers = item.optJSONArray("singer");
                if (singers != null) {
                    for (int s = 0; s < singers.length(); s++) {
                        JSONObject so = singers.optJSONObject(s);
                        if (so != null) singerSb.append(so.optString("name", "")).append(' ');
                    }
                }
                int sc = scoreCandidate(targetTitle, targetArtist, durationMs, name, singerSb.toString(), durMs,
                        true, maxDurationDiffMs, requireArtistMatch);
                if (sc >= 0) {
                    refs.add(new ScoredRef(sc, mid, "", name));
                }
            }
            Collections.sort(refs);
            for (int i = 0; i < Math.min(refs.size(), MAX_CANDIDATE_FETCHES); i++) {
                ScoredRef ref = refs.get(i);
                String lrcUrl = "https://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid="
                        + URLEncoder.encode(ref.id, "UTF-8") + "&format=json&nobase64=1";
                String lrcBody = httpGet(lrcUrl, "https://y.qq.com/");
                if (lrcBody == null || lrcBody.isEmpty()) continue;
                JSONObject lrcRoot = new JSONObject(lrcBody);
                String lrc = lrcRoot.optString("lyric", "");
                if (lrc != null && !lrc.isEmpty()) {
                    lrc = decodeHtmlEntities(lrc);
                }
                LyricCandidate qqCand = makeCandidate(lrc, ref.name, "QQ音樂", ref.score);
                if (qqCand != null) return qqCand;
            }
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // --- Tier 4: LRCLIB ---
    private static LyricCandidate tryLrcLib(String targetTitle, String targetArtist,
                                            int durationMs, String query, boolean hasCustom,
                                            int maxDurationDiffMs, boolean requireArtistMatch) {
        try {
            if (!hasCustom && !targetTitle.isEmpty() && !targetArtist.isEmpty() && durationMs > 0
                    && maxDurationDiffMs <= MAX_DURATION_DIFF_MS) {
                int sec = Math.round(durationMs / 1000f);
                String exactUrl = "https://lrclib.net/api/get?track_name="
                        + URLEncoder.encode(targetTitle, "UTF-8")
                        + "&artist_name=" + URLEncoder.encode(targetArtist, "UTF-8")
                        + "&duration=" + sec;
                String body = httpGet(exactUrl, null);
                if (body != null) {
                    JSONObject obj = new JSONObject(body);
                    long durMs = Math.round(obj.optDouble("duration", 0) * 1000.0);
                    if (isDurationCompatible(durationMs, durMs, STRICT_DURATION_DIFF_MS)
                            && isTitleCompatible(targetTitle, obj.optString("trackName", targetTitle))) {
                        int exactScore = scoreCandidate(targetTitle, targetArtist, durationMs,
                                obj.optString("trackName", targetTitle),
                                obj.optString("artistName", targetArtist),
                                durMs, true, STRICT_DURATION_DIFF_MS, false);
                        LyricCandidate cand = extractLrcLibCandidate(obj, targetTitle, exactScore >= 0 ? exactScore : 210);
                        if (cand != null) return cand;
                    }
                }
            }

            LyricCandidate cand = queryLrcLibSearch(query, targetTitle, targetArtist, durationMs,
                    maxDurationDiffMs, requireArtistMatch);
            if (cand == null && !hasCustom && !targetTitle.equals(query) && !targetTitle.isEmpty() && durationMs > 0) {
                cand = queryLrcLibSearch(targetTitle, targetTitle, targetArtist, durationMs,
                        Math.min(maxDurationDiffMs, STRICT_DURATION_DIFF_MS), true);
            }
            return cand;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static LyricCandidate queryLrcLibSearch(String query, String targetTitle, String targetArtist,
                                                    int durationMs, int maxDurationDiffMs,
                                                    boolean requireArtistMatch) throws Exception {
        String body = httpGet("https://lrclib.net/api/search?q=" + URLEncoder.encode(query, "UTF-8"), null);
        if (body == null) return null;
        JSONArray arr = new JSONArray(body);
        if (arr.length() == 0) return null;

        JSONObject bestObj = null;
        int bestScore = -1;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj == null) continue;
            String synced = obj.optString("syncedLyrics", "");
            String plain = obj.optString("plainLyrics", "");
            boolean hasSynced = isValidText(synced);
            if (!hasSynced && !isValidText(plain)) continue;

            String candTitle = obj.optString("trackName", "");
            String candArtist = obj.optString("artistName", "");
            long candDurMs = Math.round(obj.optDouble("duration", 0) * 1000.0);

            if (!isDurationCompatible(durationMs, candDurMs, maxDurationDiffMs)) continue;
            if (!isTitleCompatible(targetTitle, candTitle)) continue;
            if (requireArtistMatch && !targetArtist.isEmpty() && !isArtistCompatible(targetArtist, candArtist)) continue;

            int sc = scoreCandidate(targetTitle, targetArtist, durationMs, candTitle, candArtist, candDurMs,
                    hasSynced, maxDurationDiffMs, requireArtistMatch);
            if (sc > bestScore) {
                bestScore = sc;
                bestObj = obj;
            }
        }
        if (bestObj == null || bestScore < 0) return null;
        return extractLrcLibCandidate(bestObj, targetTitle, bestScore);
    }

    private static LyricCandidate extractLrcLibCandidate(JSONObject obj, String fallbackTitle, int score) {
        String synced = obj.optString("syncedLyrics", "");
        LyricCandidate syncedCand = makeCandidate(synced, obj.optString("trackName", fallbackTitle), "LRCLIB", score);
        if (syncedCand != null) return syncedCand;
        String plain = obj.optString("plainLyrics", "");
        return makeCandidate(plain, obj.optString("trackName", fallbackTitle), "LRCLIB", Math.min(score, 60));
    }

    private static boolean isValidText(String s) {
        return s != null && !s.trim().isEmpty() && !"null".equalsIgnoreCase(s.trim());
    }

    private static LyricCandidate makeCandidate(String content, String title, String source, int score) {
        if (!isValidText(content)) return null;
        String trimmed = content.trim();
        List<LyricLine> parsed = LyricsParser.parseText(trimmed);
        if (parsed == null || parsed.isEmpty()) return null;
        boolean hasTimed = false;
        boolean hasWordTimed = false;
        for (int i = 0; i < parsed.size(); i++) {
            LyricLine line = parsed.get(i);
            if (line.timeMs >= 0L) hasTimed = true;
            if (line.hasWordTimings()) {
                hasWordTimed = true;
                break;
            }
        }
        return new LyricCandidate(trimmed, title, source, score, hasTimed, hasWordTimed);
    }

    /** Decodes common XML/HTML entities (including numeric &#...; / &#x...;) without collapsing LRC newlines. */
    static String decodeHtmlEntities(String input) {
        if (input == null || input.isEmpty()) return "";
        String normalized = input.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.indexOf('&') < 0) return normalized;
        StringBuilder sb = new StringBuilder(normalized.length());
        int len = normalized.length();
        for (int i = 0; i < len; ) {
            char ch = normalized.charAt(i);
            if (ch == '&') {
                int semi = normalized.indexOf(';', i + 1);
                if (semi > i + 1 && semi - i <= 12) {
                    String ent = normalized.substring(i + 1, semi);
                    String rep = null;
                    if ("apos".equals(ent)) rep = "'";
                    else if ("quot".equals(ent)) rep = "\"";
                    else if ("lt".equals(ent)) rep = "<";
                    else if ("gt".equals(ent)) rep = ">";
                    else if ("nbsp".equals(ent)) rep = " ";
                    else if ("amp".equals(ent)) rep = "&";
                    else if (ent.startsWith("#x") || ent.startsWith("#X")) {
                        try {
                            int cp = Integer.parseInt(ent.substring(2), 16);
                            if (cp > 0 && cp <= 0x10FFFF) rep = new String(Character.toChars(cp));
                        } catch (Exception ignored) {}
                    } else if (ent.startsWith("#")) {
                        try {
                            int cp = Integer.parseInt(ent.substring(1), 10);
                            if (cp > 0 && cp <= 0x10FFFF) rep = new String(Character.toChars(cp));
                        } catch (Exception ignored) {}
                    }
                    if (rep != null) {
                        sb.append(rep);
                        i = semi + 1;
                        continue;
                    }
                }
            }
            sb.append(ch);
            i++;
        }
        return sb.toString();
    }

    private static String httpGet(String urlStr, String referer) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 5.1.1; LCLSound/2.1) AppleWebKit/537.36");
            if (referer != null) {
                conn.setRequestProperty("Referer", referer);
            }
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), Charset.forName("UTF-8")));
            StringBuilder sb = new StringBuilder();
            char[] buffer = new char[8192];
            int count;
            while ((count = reader.read(buffer)) != -1) {
                if (sb.length() + count > MAX_HTTP_RESPONSE_CHARS) return null;
                sb.append(buffer, 0, count);
            }
            reader.close();
            return sb.toString();
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean saveLrcNextToAudio(String audioPath, String content, boolean overwriteExisting) {
        if (audioPath == null || audioPath.isEmpty()) return false;
        try {
            int dot = audioPath.lastIndexOf('.');
            int slash = audioPath.lastIndexOf(File.separatorChar);
            String base = dot > slash ? audioPath.substring(0, dot) : audioPath;
            File out = new File(base + ".lrc");
            if (!overwriteExisting && out.exists() && out.length() > 0L) return false;
            FileOutputStream fos = new FileOutputStream(out, false);
            fos.write(content.getBytes(Charset.forName("UTF-8")));
            fos.flush();
            fos.close();
            return out.isFile();
        } catch (Exception e) {
            return false;
        }
    }
}
