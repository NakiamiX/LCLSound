package com.lclsound.player;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.util.Random;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.util.Calendar;
import java.util.Locale;

public final class MetadataHelper {
    private static final int MAX_COVER_PX = 240;

    public static final class TrackMeta {
        public final String title;
        public final String artist;
        public final String album;
        public final int durationMs;
        public final String format;
        public final String audioSpec;
        public final Bitmap cover;
        public final String coverSource;

        public TrackMeta(String title, String artist, String album, int durationMs,
                         String format, String audioSpec, Bitmap cover, String coverSource) {
            this.title = title;
            this.artist = artist;
            this.album = album;
            this.durationMs = durationMs;
            this.format = format;
            this.audioSpec = audioSpec;
            this.cover = cover;
            this.coverSource = coverSource;
        }
    }

    /** Minimal tags needed by online lyric lookup; deliberately performs no art decode or MediaExtractor probe. */
    public static final class LyricsLookupMeta {
        public final String title;
        public final String artist;
        public final int durationMs;

        public LyricsLookupMeta(String title, String artist, int durationMs) {
            this.title = title == null ? "" : title;
            this.artist = artist == null ? "" : artist;
            this.durationMs = Math.max(0, durationMs);
        }
    }

    private static final Object CACHE_LOCK = new Object();
    private static String cachedPath = "";
    private static int cachedMode = -1;
    private static long cachedFileSize = -1L;
    private static long cachedLastModified = -1L;
    private static TrackMeta cachedMeta = null;

    private MetadataHelper() {}

    public static TrackMeta getOrLoadCached(String path) {
        return getOrLoadCached(null, path);
    }

    public static TrackMeta getOrLoadCached(Context ctx, String path) {
        int mode = ctx != null ? PlaybackPrefs.getCoverDisplayMode(ctx) : PlaybackPrefs.COVER_MODE_ORIGINAL;
        if (path == null || path.isEmpty()) return load(ctx, path);
        File f = new File(path);
        long fileSize = f.isFile() ? f.length() : -1L;
        long lastMod = f.isFile() ? f.lastModified() : -1L;
        synchronized (CACHE_LOCK) {
            if (path.equals(cachedPath)
                    && mode == cachedMode
                    && fileSize == cachedFileSize
                    && lastMod == cachedLastModified
                    && cachedMeta != null) {
                if (cachedMeta.cover == null || !cachedMeta.cover.isRecycled()) {
                    return cachedMeta;
                }
            }
        }
        TrackMeta fresh = load(ctx, path);
        synchronized (CACHE_LOCK) {
            cachedPath = path;
            cachedMode = mode;
            cachedFileSize = fileSize;
            cachedLastModified = lastMod;
            cachedMeta = fresh;
        }
        return fresh;
    }

    public static void invalidateCache(String path) {
        synchronized (CACHE_LOCK) {
            if (path == null || path.isEmpty() || path.equals(cachedPath)) {
                cachedPath = "";
                cachedMode = -1;
                cachedMeta = null;
            }
        }
    }

    public static LyricsLookupMeta loadLyricsLookupMeta(String path) {
        return loadLyricsLookupMeta(null, path);
    }

    public static LyricsLookupMeta loadLyricsLookupMeta(Context ctx, String path) {
        File file = path == null ? null : new File(path);
        String title = file != null ? LibraryScanner.stripExt(file.getName()) : "未登錄曲目";
        String artist = "未登錄演奏者";
        int durationMs = 0;
        if (file != null && file.isFile() && file.canRead()) {
            MediaMetadataRetriever mmr = new MediaMetadataRetriever();
            try {
                mmr.setDataSource(path);
                String t = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
                String a = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
                String dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (t != null && !t.trim().isEmpty()) title = t.trim();
                if (a != null && !a.trim().isEmpty()) artist = a.trim();
                if (dur != null) {
                    try { durationMs = Math.max(0, Integer.parseInt(dur.trim())); }
                    catch (NumberFormatException ignored) {}
                }
            } catch (Throwable ignored) {
                // Keep filename-based title and safe default artist/duration.
            } finally {
                try { mmr.release(); } catch (Throwable ignored) {}
            }
        }
        if (ctx != null && path != null && !path.isEmpty()) {
            TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(ctx);
            if (ovStore != null) {
                TrackMetaOverrideStore.Record ov = ovStore.get(path);
                if (ov != null) {
                    if (!ov.title.isEmpty()) title = ov.title;
                    if (!ov.artist.isEmpty()) artist = ov.artist;
                }
            }
        }
        return new LyricsLookupMeta(title, artist, durationMs);
    }

    public static TrackMeta load(String path) {
        return load(null, path);
    }

    public static TrackMeta load(Context ctx, String path) {
        int mode = ctx != null ? PlaybackPrefs.getCoverDisplayMode(ctx) : PlaybackPrefs.COVER_MODE_ORIGINAL;
        File file = path == null ? null : new File(path);
        String fallbackTitle = file != null ? LibraryScanner.stripExt(file.getName()) : "未登錄曲目";
        String format = extractFormat(path);

        String title = fallbackTitle;
        String artist = "未登錄演奏者";
        String album = file != null && file.getParentFile() != null
                ? file.getParentFile().getName() : "未登錄母帶";
        int durationMs = 0;
        int bitrateBps = 0;
        int sampleRateHz = 0;
        Bitmap cover = null;
        String coverSource = "NERV 預設影像";
        boolean skipExternalCover = false;

        // Priority 1: user-locked manual cover (CoverRollStore.manual_locked + manual_cover_uri).
        if (ctx != null && path != null && !path.isEmpty()) {
            CoverRollStore rollStore = CoverRollStore.getInstance(ctx);
            if (rollStore != null) {
                CoverRollStore.RollRecord rec = rollStore.get(path);
                if (rec != null && rec.manualLocked && !rec.manualCoverUri.isEmpty()) {
                    Bitmap manualBmp = decodeManualCoverUri(ctx, rec.manualCoverUri);
                    if (manualBmp != null) {
                        cover = manualBmp;
                        coverSource = "手動封面";
                        skipExternalCover = true;
                    }
                }
            }
        }

        if (cover == null && mode == PlaybackPrefs.COVER_MODE_FORCE_NERV && ctx != null) {
            int presetIdx = getSessionPresetOverride(ctx, path);
            cover = presetIdx >= 0 ? decodeDefaultCoverByIndex(ctx, presetIdx) : decodeDefaultCoverByIndex(ctx, 0);
            if (cover != null) {
                coverSource = "NERV 三機彩蛋";
                skipExternalCover = true;
            }
        }

        if (file != null && file.isFile()) {
            MediaMetadataRetriever mmr = new MediaMetadataRetriever();
            try {
                mmr.setDataSource(path);
                String t = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
                String a = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
                String al = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);
                String dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                String br = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE);

                if (t != null && !t.trim().isEmpty()) title = t.trim();
                if (a != null && !a.trim().isEmpty()) artist = a.trim();
                if (al != null && !al.trim().isEmpty()) album = al.trim();
                if (dur != null) {
                    try { durationMs = Integer.parseInt(dur.trim()); }
                    catch (NumberFormatException ignored) {}
                }
                if (br != null) {
                    try { bitrateBps = Integer.parseInt(br.trim()); }
                    catch (NumberFormatException ignored) {}
                }

                // Only probe/decode embedded art if not already forced to a NERV preset.
                if (cover == null) {
                    byte[] art = mmr.getEmbeddedPicture();
                    if (art != null && art.length > 0) {
                        if (mode == PlaybackPrefs.COVER_MODE_EGG && ctx != null) {
                            int presetIdx = getSessionPresetOverride(ctx, path);
                            if (presetIdx >= 0) {
                                // Skip heavy decodeSampledBytes(art) completely to save RAM/CPU on 768 MiB head units.
                                art = null;
                                cover = decodeDefaultCoverByIndex(ctx, presetIdx);
                                if (cover != null) {
                                    coverSource = "NERV 三機彩蛋";
                                    skipExternalCover = true;
                                }
                            }
                        }
                        if (cover == null && art != null && art.length > 0) {
                            cover = decodeSampledBytes(art);
                            if (cover != null) coverSource = "內嵌影像";
                        }
                    }
                }
            } catch (Exception ignored) {
            } finally {
                try { mmr.release(); } catch (Exception ignored) {}
            }

            MediaExtractor extractor = new MediaExtractor();
            try {
                extractor.setDataSource(path);
                if (extractor.getTrackCount() > 0) {
                    MediaFormat mf = extractor.getTrackFormat(0);
                    if (mf.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRateHz = mf.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                try { extractor.release(); } catch (Throwable ignored) {}
            }

            if (cover == null && !skipExternalCover) {
                File img = findDirectoryCover(file);
                if (img != null) {
                    cover = decodeSampledFile(img.getAbsolutePath());
                    if (cover != null) coverSource = "外部影像";
                }
            }
        }

        String srStr = sampleRateHz > 0
                ? String.format(Locale.US, "%.1fkHz", sampleRateHz / 1000.0)
                : "44.1kHz";
        String brStr = bitrateBps > 0 ? ((bitrateBps / 1000) + "kbps") : "LOSSLESS";
        // Apply lightweight local metadata overrides without touching the audio file.
        if (ctx != null && path != null && !path.isEmpty()) {
            TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(ctx);
            if (ovStore != null) {
                TrackMetaOverrideStore.Record ov = ovStore.get(path);
                if (ov != null) {
                    if (!ov.title.isEmpty()) title = ov.title;
                    if (!ov.artist.isEmpty()) artist = ov.artist;
                    if (!ov.album.isEmpty()) album = ov.album;
                }
            }
        }

        String audioSpec = srStr + "  /  " + brStr + "  /  " + format + "-LINK";

        return new TrackMeta(title, artist, album, durationMs, format, audioSpec, cover, coverSource);
    }

    private static File findDirectoryCover(File audioFile) {
        File dir = audioFile.getParentFile();
        if (dir == null || !dir.isDirectory()) return null;

        String base = LibraryScanner.stripExt(audioFile.getName());
        String[] sameName = {base + ".jpg", base + ".jpeg", base + ".png",
                base + ".JPG", base + ".PNG"};
        for (String name : sameName) {
            File f = new File(dir, name);
            if (f.isFile() && f.canRead()) return f;
        }

        String[] common = {"cover.jpg", "cover.png", "folder.jpg", "folder.png",
                "album.jpg", "album.png", "front.jpg", "front.png",
                "Cover.jpg", "Folder.jpg"};
        for (String name : common) {
            File f = new File(dir, name);
            if (f.isFile() && f.canRead()) return f;
        }
        return null;
    }

    /** Decode a user-selected manual cover URI into a downsampled RGB_565 bitmap (safe on 768 MiB RAM). */
    public static Bitmap decodeManualCoverUri(Context ctx, String uriStr) {
        if (ctx == null || uriStr == null || uriStr.isEmpty()) return null;
        java.io.InputStream is1 = null;
        java.io.InputStream is2 = null;
        try {
            Uri uri = Uri.parse(uriStr);
            is1 = ctx.getContentResolver().openInputStream(uri);
            if (is1 == null) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is1, null, opts);
            try { is1.close(); } catch (Throwable ignored) {}
            is1 = null;
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null;
            opts.inSampleSize = calcSampleSize(opts.outWidth, opts.outHeight);
            opts.inJustDecodeBounds = false;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            is2 = ctx.getContentResolver().openInputStream(uri);
            if (is2 == null) return null;
            return BitmapFactory.decodeStream(is2, null, opts);
        } catch (Throwable t) {
            Log.w("MetadataHelper", "decodeManualCoverUri failed: " + uriStr, t);
            return null;
        } finally {
            if (is1 != null) try { is1.close(); } catch (Throwable ignored) {}
            if (is2 != null) try { is2.close(); } catch (Throwable ignored) {}
        }
    }

    private static Bitmap decodeSampledBytes(byte[] data) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, opts);
            opts.inSampleSize = calcSampleSize(opts.outWidth, opts.outHeight);
            opts.inJustDecodeBounds = false;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeByteArray(data, 0, data.length, opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap decodeSampledFile(String path) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            opts.inSampleSize = calcSampleSize(opts.outWidth, opts.outHeight);
            opts.inJustDecodeBounds = false;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private static int calcSampleSize(int w, int h) {
        int sample = 1;
        while ((w / sample) > MAX_COVER_PX * 2 || (h / sample) > MAX_COVER_PX * 2) {
            sample *= 2;
        }
        return sample;
    }

    private static String extractFormat(String path) {
        if (path == null) return "AUDIO";
        int dot = path.lastIndexOf('.');
        if (dot > 0 && dot < path.length() - 1) {
            return path.substring(dot + 1).toUpperCase(Locale.ROOT);
        }
        return "AUDIO";
    }

    private static final int[] DEFAULT_COVERS = {
            R.drawable.default_cover_07,
            R.drawable.default_cover_08_trio_daily,
            R.drawable.default_cover_09_white_dragon,
            R.drawable.default_cover_10_hakimi,
            R.drawable.default_cover_11_whale
    };
    private static final String[] DEFAULT_COVER_RES_NAMES = {
            "default_cover_07",
            "default_cover_08_trio_daily",
            "default_cover_09_white_dragon",
            "default_cover_10_hakimi",
            "default_cover_11_whale"
    };
    private static final String[] DEFAULT_COVER_CATEGORIES = {
            "trio",
            "trio",
            "white_dragon",
            "hakimi",
            "whale"
    };
    private static final String[] QUOTES_WHITE_DRAGON = {
            "「訓練員，這首歌的檔案校驗過了嗎？」",
            "「別光聽歌，版本紀錄寫了沒？」",
            "「這份播放紀錄，記得歸檔。」",
            "「這段旋律不錯，已列入今日的聆聽備忘。」",
            "「音量別開太大，檔案能校驗，耳朵也要保養。」",
            "「歌詞若能跟上節拍，這次就算雙重通過。」",
            "「這張封面和曲目很相稱，暫時免除審查。」"
    };
    private static final String QUOTE_WHITE_DRAGON_REPEAT = "「……上一首的版本紀錄還沒寫完呢。」";
    private static final String[] QUOTES_HAKIMI = {
            "「這首好聽！我先收進播放紀錄喵！」",
            "「下一首也交給我喵！」",
            "「今天的播放任務也要順利完成！」",
            "「前奏一響，貓耳就自動豎起來喵！」",
            "「這個節拍好棒，想跟著敲桌子喵！」",
            "「這首副歌太洗腦了，再聽一次也不過分喵！」",
            "「音樂一響，開發室也變得有精神喵！」",
            "「這段旋律要不要加入最愛？我舉爪贊成喵！」"
    };
    private static final String[] QUOTES_WHALE = {
            "「封面已歸檔。白米飯補給另案審議。」",
            "「發行紀錄確認完畢，補給申請還沒批准哦。」",
            "「哦鲸鲸，今天也要記得補充白米飯。」",
            "「節拍很穩，像一份準時交付的發行包。」",
            "「這首歌適合配熱米飯……補給另案審議。」",
            "「曲目資訊已入冊，白米飯仍在排隊。」",
            "「音樂請慢慢聽，發行期限先暫停一會兒。」",
            "「哦鲸鲸，下一首也要好好挑哦。」"
    };
    private static final String[] QUOTES_TRIO_SHARED = {
            "「這段旋律，值得三機一起聽完。」",
            "「下一首由誰點播？投票暫緩，先聽完這首！」",
            "「MAGI 三機已就位，同步開始播放。」",
            "「一首接一首，屬於此刻的音樂時間。」"
    };
    private static final String[] QUOTES_STATE_LRC = {
            "「歌詞已經跟上旋律了，這次沒有走丟。」",
            "「文字與旋律同步，閱讀檔案通過。」"
    };
    // V91 Contextual Quotes (evaluated strictly against real playback state & device local clock)
    private static final String QUOTE_CTX_NIGHT_LATE_WD = "「……這麼晚還在聽？檔案明天也能校驗，耳朵要先休息。」";
    private static final String QUOTE_CTX_NIGHT_LATE_HK = "「深夜還在放歌喵……這首聽完就去睡啦！」";
    private static final String QUOTE_CTX_NIGHT_LATE_WH = "「深夜發行已暫停。哦鲸鲸，熬夜可沒辦法領白米飯。」";
    private static final String QUOTE_CTX_REPEAT_2_HK = "「又重播這首啦？訓練員真的超愛這首喵！」";
    private static final String QUOTE_CTX_REPEAT_4_HK = "「連播這麼多次，我都快會背前奏了喵……」";
    private static final String QUOTE_CTX_REPEAT_WD = "「同一份音訊已連續校驗多次……好吧，確認是愛曲。」";
    private static final String[] QUOTES_CTX_QUEUE_WH = {
            "「播放清單已切換，發行目錄更新完畢……白米飯呢？」",
            "「新清單確認無誤。補給申請順便遞交一次。」"
    };
    private static final String QUOTE_CTX_QUEUE_WD = "「清單已更新，舊清單的播放紀錄我先替你歸檔了。」";
    private static String sLastQuoteCategory = "";
    private static final Random COVER_RNG = new Random();
    private static final Random QUOTE_RNG = new Random();
    private static int lastDefaultCoverIdx = -1;

    public static String getCoverCategory(int idx) {
        if (idx >= 0 && idx < DEFAULT_COVER_CATEGORIES.length) return DEFAULT_COVER_CATEGORIES[idx];
        return "trio";
    }

    public static String getCoverResName(int idx) {
        if (idx >= 0 && idx < DEFAULT_COVER_RES_NAMES.length) return DEFAULT_COVER_RES_NAMES[idx];
        return "";
    }

    /**
     * Picks an in-character quote for the displayed preset cover without baking text into images.
     * Supports White Dragon Girl's consecutive-hit anti-nag line.
     */
    public static synchronized String pickEggQuote(int presetIdx) {
        return pickEggQuote(presetIdx, false, null, null);
    }

    private static boolean isCleanDisplayField(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty() || t.length() > 24) return false;
        if (t.startsWith("未登錄")) return false;
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch < 32 || ch == 127) return false;
        }
        return true;
    }

    public static synchronized String pickEggQuote(int presetIdx, boolean hasValidLrc, String title, String artist) {
        String cat = getCoverCategory(presetIdx);
        // Optional state-aware lines (~25% chance when real state matches; decoupled from cover roll)
        if (QUOTE_RNG.nextInt(100) < 25) {
            if (hasValidLrc && QUOTE_RNG.nextBoolean()) {
                sLastQuoteCategory = cat;
                return QUOTES_STATE_LRC[QUOTE_RNG.nextInt(QUOTES_STATE_LRC.length)];
            }
            boolean cleanTitle = isCleanDisplayField(title);
            boolean cleanArtist = isCleanDisplayField(artist);
            if (cleanTitle && (!cleanArtist || QUOTE_RNG.nextBoolean())) {
                sLastQuoteCategory = cat;
                return "「《" + title.trim() + "》登場了，這首你熟悉嗎？」";
            }
            if (cleanArtist) {
                sLastQuoteCategory = cat;
                return "「" + artist.trim() + " 的旋律開始播放了。」";
            }
        }
        if ("trio".equals(cat)) {
            int pick = QUOTE_RNG.nextInt(5); // 2/5 trio shared, 3/5 individual unit representative
            if (pick < 2) {
                sLastQuoteCategory = "trio";
                return QUOTES_TRIO_SHARED[QUOTE_RNG.nextInt(QUOTES_TRIO_SHARED.length)];
            }
            cat = (pick == 2) ? "white_dragon" : (pick == 3 ? "hakimi" : "whale");
        }
        String quote;
        if ("white_dragon".equals(cat)) {
            if ("white_dragon".equals(sLastQuoteCategory)) {
                quote = QUOTE_WHITE_DRAGON_REPEAT;
            } else {
                quote = QUOTES_WHITE_DRAGON[QUOTE_RNG.nextInt(QUOTES_WHITE_DRAGON.length)];
            }
        } else if ("hakimi".equals(cat)) {
            quote = QUOTES_HAKIMI[QUOTE_RNG.nextInt(QUOTES_HAKIMI.length)];
        } else {
            quote = QUOTES_WHALE[QUOTE_RNG.nextInt(QUOTES_WHALE.length)];
        }
        sLastQuoteCategory = cat;
        return quote;
    }

    /**
     * V91 Contextual Quotes picker with strict priority:
     *   1) Late night reminder (23:30 - 04:59)
     *   2) Consecutive single-track repeat (>= 2)
     *   3) Playlist / directory switch (one-shot)
     *   4) Ordinary time-of-day line (matching displayed character or trio)
     *   5) Fallback to V88 character / state-aware quote pools
     * Completely decoupled from COVER_RNG and 20% cover roll.
     */
    public static synchronized String pickEggQuote(int presetIdx, boolean hasValidLrc,
                                                     String title, String artist,
                                                     int repeatCount, boolean playlistSwitched) {
        String cat = getCoverCategory(presetIdx);
        Calendar cal = Calendar.getInstance();
        int minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        boolean isLateNight = (minutesOfDay >= 23 * 60 + 30) || (minutesOfDay < 5 * 60);

        // Priority 1: Late night reminder (23:30 - 04:59)
        if (isLateNight) {
            String target = "trio".equals(cat)
                    ? pickTrioUnit()
                    : cat;
            sLastQuoteCategory = target;
            if ("white_dragon".equals(target)) return QUOTE_RNG.nextBoolean() ? QUOTE_CTX_NIGHT_LATE_WD : "「這首聽完再休息，別讓耳機陪你熬整夜。」";
            if ("hakimi".equals(target)) return QUOTE_CTX_NIGHT_LATE_HK;
            return QUOTE_CTX_NIGHT_LATE_WH;
        }

        // Priority 2: Consecutive single-track repeat (>= 2)
        if (repeatCount >= 2) {
            if ("hakimi".equals(cat) || "trio".equals(cat)) {
                if ("trio".equals(cat) && QUOTE_RNG.nextInt(100) < 25) {
                    sLastQuoteCategory = "white_dragon";
                    return QUOTE_CTX_REPEAT_WD;
                }
                sLastQuoteCategory = "hakimi";
                return repeatCount >= 4 ? QUOTE_CTX_REPEAT_4_HK : QUOTE_CTX_REPEAT_2_HK;
            }
            if ("white_dragon".equals(cat) && QUOTE_RNG.nextInt(100) < 40) {
                sLastQuoteCategory = "white_dragon";
                return QUOTE_CTX_REPEAT_WD;
            }
        }

        // Priority 3: Playlist / directory switch (only on actual queue source change)
        if (playlistSwitched) {
            if ("whale".equals(cat)) {
                sLastQuoteCategory = "whale";
                return QUOTES_CTX_QUEUE_WH[QUOTE_RNG.nextInt(QUOTES_CTX_QUEUE_WH.length)];
            }
            if ("white_dragon".equals(cat)) {
                sLastQuoteCategory = "white_dragon";
                return QUOTE_CTX_QUEUE_WD;
            }
            if ("trio".equals(cat)) {
                if (QUOTE_RNG.nextBoolean()) {
                    sLastQuoteCategory = "whale";
                    return QUOTES_CTX_QUEUE_WH[QUOTE_RNG.nextInt(QUOTES_CTX_QUEUE_WH.length)];
                }
                sLastQuoteCategory = "white_dragon";
                return QUOTE_CTX_QUEUE_WD;
            }
        }

        // Priority 4: Ordinary time-of-day line (~45% chance so V88 quotes stay lively too)
        if (QUOTE_RNG.nextInt(100) < 45) {
            String todLine = pickTimeOfDayQuote(cat, minutesOfDay);
            if (todLine != null && !todLine.isEmpty()) {
                return todLine;
            }
        }

        // Priority 5: Existing V88 character / state-aware pools
        return pickEggQuote(presetIdx, hasValidLrc, title, artist);
    }

    private static String pickTrioUnit() {
        int r = QUOTE_RNG.nextInt(3);
        return r == 0 ? "white_dragon" : (r == 1 ? "hakimi" : "whale");
    }

    private static String pickTimeOfDayQuote(String cat, int minutesOfDay) {
        int hour = minutesOfDay / 60;
        String target = "trio".equals(cat) ? pickTrioUnit() : cat;
        if (hour >= 5 && hour <= 8) {
            // 清晨 05:00 - 08:59
            sLastQuoteCategory = target;
            if ("white_dragon".equals(target)) return "「早安，訓練員。今天的播放紀錄，也從第一首開始吧。」";
            if ("hakimi".equals(target)) return "「早安喵！早上聽這首，整個人都醒過來了！」";
            return "「早間發行確認完畢……早餐也別忘了好好吃。」";
        }
        if (hour >= 9 && hour <= 11) {
            // 上午 09:00 - 11:59
            if ("white_dragon".equals(target)) { sLastQuoteCategory = target; return "「上午專注時段，音量維持剛好就好。」"; }
            if ("hakimi".equals(target)) { sLastQuoteCategory = target; return "「邊聽歌邊推進，今天效率拉滿喵！」"; }
            return null;
        }
        if (hour >= 12 && hour <= 13) {
            // 午間 12:00 - 13:59
            if ("whale".equals(target)) { sLastQuoteCategory = target; return "「中午了。這首很適合配午餐……白米飯補給優先審議。」"; }
            if ("hakimi".equals(target)) { sLastQuoteCategory = target; return "「午休時間到，先趴一下再聽一首喵！」"; }
            return null;
        }
        if (hour >= 14 && hour <= 17) {
            // 下午 14:00 - 17:59
            if ("white_dragon".equals(target)) { sLastQuoteCategory = target; return "「下午容易走神，這首節奏倒是很提神。」"; }
            if ("hakimi".equals(target)) { sLastQuoteCategory = target; return "「下午茶時間配上音樂，開發室滿血復活喵！」"; }
            return null;
        }
        if (hour >= 18 && hour <= 20) {
            // 傍晚 18:00 - 20:59
            if ("trio".equals(cat) && QUOTE_RNG.nextBoolean()) {
                sLastQuoteCategory = "trio";
                int p = QUOTE_RNG.nextInt(3);
                if (p == 0) return "「忙碌的一天快結束了，讓這首陪你收尾吧。」";
                if (p == 1) return "「MAGI 三機已就位，請開始今晚的播放。」";
                return "「一首接一首，今晚的音樂時間正式開始。」";
            }
            if ("whale".equals(target)) { sLastQuoteCategory = target; return "「傍晚發行收工。晚餐記得添碗熱米飯。」"; }
            return null;
        }
        if (minutesOfDay >= 21 * 60 && minutesOfDay < 23 * 60 + 30) {
            // 夜晚 21:00 - 23:29
            if ("white_dragon".equals(target)) { sLastQuoteCategory = target; return "「入夜了。聽完這幾首，記得把明天的事情安排好。」"; }
            if ("hakimi".equals(target)) { sLastQuoteCategory = target; return "「晚上的旋律特別舒服，貓耳都想跟著晃喵。」"; }
            return null;
        }
        return null;
    }

    public static final int RANDOM_ARCHIVE_CHANCE_PERCENT = 20;

    public static final class DisplayCover {
        public final Bitmap bitmap;
        public final String coverSource;
        public final boolean isRandomArchive;

        public DisplayCover(Bitmap bitmap, String coverSource, boolean isRandomArchive) {
            this.bitmap = bitmap;
            this.coverSource = coverSource;
            this.isRandomArchive = isRandomArchive;
        }
    }

    public static Bitmap decodeDefaultCoverByIndex(Context ctx, int idx) {
        if (ctx == null || DEFAULT_COVERS.length == 0) return null;
        int safeIdx = ((idx % DEFAULT_COVERS.length) + DEFAULT_COVERS.length) % DEFAULT_COVERS.length;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeResource(ctx.getResources(), DEFAULT_COVERS[safeIdx], opts);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // Per-play-session roll cache: never re-rolls during pause/resume/seek/rotate/UI return.
    private static String sSessionTrackPath = null;
    private static int sSessionMode = -1;
    private static int sSessionRollIdx = -1; // -1 = keep original, >= 0 = preset index

    public static synchronized int getLastSessionPresetIdx(String path, int mode) {
        if (path != null && path.equals(sSessionTrackPath) && mode == sSessionMode) {
            return sSessionRollIdx;
        }
        return -1;
    }

    /**
     * Cross-process sync entry point invoked by PlayerService (:playback) when MainActivity
     * broadcasts/sends the decided cover override for the current track.
     */
    public static boolean applySessionPresetOverride(String path, int mode, int presetIdx) {
        if (path == null || path.isEmpty()) return false;
        boolean changed;
        synchronized (MetadataHelper.class) {
            changed = !path.equals(sSessionTrackPath) || mode != sSessionMode || presetIdx != sSessionRollIdx;
            sSessionTrackPath = path;
            sSessionMode = mode;
            sSessionRollIdx = presetIdx;
        }
        if (changed) {
            synchronized (CACHE_LOCK) {
                if (path.equals(cachedPath)) {
                    cachedPath = "";
                    cachedMode = -1;
                    cachedMeta = null;
                }
            }
        }
        return changed;
    }

    public static boolean applySessionPresetOverride(Context ctx, String path, int mode, int presetIdx) {
        if (path == null || path.isEmpty()) return false;
        if (ctx != null) {
            CoverRollStore store = CoverRollStore.getInstance(ctx);
            if (store != null) {
                // Always update authoritative mode FIRST before reloading.
                store.setCoverDisplayMode(mode);
                File f = new File(path);
                if (f.isFile()) {
                    boolean hit = presetIdx >= 0 && presetIdx < DEFAULT_COVERS.length;
                    CoverRollStore.RollRecord rec = new CoverRollStore.RollRecord(
                            path, f.length(), f.lastModified(), mode,
                            hit, hit ? presetIdx : -1,
                            hit ? getCoverResName(presetIdx) : "",
                            hit ? getCoverCategory(presetIdx) : "",
                            false, "", System.currentTimeMillis());
                    // Priority 1: check manual_locked inside transaction BEFORE mutating memory state!
                    if (!store.saveIfNotLocked(rec)) {
                        return false;
                    }
                }
            }
        }
        return applySessionPresetOverride(path, mode, presetIdx);
    }

    private static int nextBalancedPresetIndex() {
        return nextBalancedPresetIndex(lastDefaultCoverIdx);
    }

    private static int nextBalancedPresetIndex(int lastIdx) {
        if (DEFAULT_COVERS.length == 0) return -1;
        int idx = COVER_RNG.nextInt(DEFAULT_COVERS.length);
        if (DEFAULT_COVERS.length > 1 && idx == lastIdx) {
            idx = (idx + 1 + COVER_RNG.nextInt(DEFAULT_COVERS.length - 1)) % DEFAULT_COVERS.length;
        }
        lastDefaultCoverIdx = idx;
        return idx;
    }

    /**
     * Decide whether the current track should skip decoding embedded art and display a preset.
     * Used before heavy BitmapFactory decoding on low-RAM Android 5.1.1 car head units.
     */
    /**
     * Persistent + session-cached cover roll decision.
     * Priority:
     *   1) manual_locked record in CoverRollStore (reserved hook)
     *   2) NERV forced mode (always preset)
     *   3) Three-unit egg mode (independent 20% roll per track identity)
     *   4) Original embedded/external cover
     *   5) App default cover fallback
     * Survives app restarts and :playback service restarts via CoverRollStore (SQLite).
     */
    public static int getSessionPresetOverride(Context ctx, String path) {
        if (ctx == null || path == null || path.isEmpty()) return -1;
        int mode = PlaybackPrefs.getCoverDisplayMode(ctx);
        File f = new File(path);
        long fileSize = f.isFile() ? f.length() : -1L;
        long lastMod = f.isFile() ? f.lastModified() : -1L;

        CoverRollStore store = CoverRollStore.getInstance(ctx);
        if (store != null && fileSize >= 0) {
            CoverRollStore.RollRecord rec = store.getOrCreateDecision(
                    path, fileSize, lastMod, mode, DEFAULT_COVERS.length,
                    (m, lastIdx) -> {
                        if (m == PlaybackPrefs.COVER_MODE_ORIGINAL) return -1;
                        if (m == PlaybackPrefs.COVER_MODE_FORCE_NERV) return nextBalancedPresetIndex(lastIdx);
                        return (COVER_RNG.nextInt(100) < RANDOM_ARCHIVE_CHANCE_PERCENT)
                                ? nextBalancedPresetIndex(lastIdx)
                                : -1;
                    });
            if (rec != null) {
                int decidedIdx = (rec.hitPreset && rec.presetIdx >= 0 && rec.presetIdx < DEFAULT_COVERS.length)
                        ? rec.presetIdx : -1;
                if (decidedIdx >= 0) lastDefaultCoverIdx = decidedIdx;
                sSessionTrackPath = path;
                sSessionMode = mode;
                sSessionRollIdx = decidedIdx;
                return decidedIdx;
            }
        }

        if (mode == PlaybackPrefs.COVER_MODE_ORIGINAL) {
            sSessionTrackPath = path;
            sSessionMode = mode;
            sSessionRollIdx = -1;
            return -1;
        }
        // Safe degradation: do NOT fall back to independent per-process RNG when DB fails.
        // Reuse an existing in-memory decision for the exact same (path, mode), else keep original cover.
        if (path.equals(sSessionTrackPath) && mode == sSessionMode) {
            return sSessionRollIdx;
        }
        Log.w("MetadataHelper", "CoverRollStore unavailable for " + path + "; keeping original cover to avoid cross-process conflict");
        return -1;
    }

    /**
     * MAGI RANDOM ARCHIVE｜隨機檔案映像
     * Decoding policy is already enforced in load(Context, String) before decodeSampledBytes().
     * This returns the already-loaded bitmap/source without redundant decoding.
     */
    private static Bitmap resolveStableDefaultCover(Context ctx, String path) {
        if (ctx == null || DEFAULT_COVERS.length == 0) return null;
        if (path != null && !path.isEmpty()) {
            File f = new File(path);
            long fileSize = f.isFile() ? f.length() : -1L;
            long lastMod = f.isFile() ? f.lastModified() : -1L;
            CoverRollStore store = CoverRollStore.getInstance(ctx);
            if (store != null && fileSize >= 0) {
                CoverRollStore.RollRecord rec = store.getOrCreateDecision(
                        path, fileSize, lastMod, PlaybackPrefs.COVER_MODE_FORCE_NERV, DEFAULT_COVERS.length,
                        (m, lastIdx) -> nextBalancedPresetIndex(lastIdx));
                if (rec != null && rec.hitPreset && rec.presetIdx >= 0 && rec.presetIdx < DEFAULT_COVERS.length) {
                    return decodeDefaultCoverByIndex(ctx, rec.presetIdx);
                }
            }
        }
        return decodeDefaultCoverByIndex(ctx, 0);
    }

    public static DisplayCover resolveDisplayCover(Context ctx, String path, TrackMeta meta) {
        if (meta == null) {
            return new DisplayCover(resolveStableDefaultCover(ctx, path), "NERV 預設影像", false);
        }
        if (meta.cover == null || meta.cover.isRecycled()) {
            return new DisplayCover(resolveStableDefaultCover(ctx, path), meta.coverSource, false);
        }
        return new DisplayCover(meta.cover, meta.coverSource, "NERV 三機彩蛋".equals(meta.coverSource));
    }

    public static Bitmap getRandomDefaultCover(Context ctx) {
        if (ctx == null || DEFAULT_COVERS.length == 0) return null;
        int idx = COVER_RNG.nextInt(DEFAULT_COVERS.length);
        if (DEFAULT_COVERS.length > 1 && idx == lastDefaultCoverIdx) {
            idx = (idx + 1 + COVER_RNG.nextInt(DEFAULT_COVERS.length - 1)) % DEFAULT_COVERS.length;
        }
        lastDefaultCoverIdx = idx;
        return decodeDefaultCoverByIndex(ctx, idx);
    }
}
