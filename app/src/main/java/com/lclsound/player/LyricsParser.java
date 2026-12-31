package com.lclsound.player;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads offline sidecar lyrics. Preferred format: same-name .lrc file.
 * Supports [mm:ss.xx], [mm:ss.xxx], multiple timestamps on one line,
 * [offset:+/-milliseconds], enhanced LRC word tags (<mm:ss.xx>word),
 * and NetEase YRC word timing lines ([start,dur](wStart,wDur,0)word).
 */
public final class LyricsParser {
    private static final Pattern TIME =
            Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]");
    private static final Pattern OFFSET =
            Pattern.compile("\\[offset:([+-]?\\d+)\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern WORD_TAG =
            Pattern.compile("<(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?>");
    private static final Pattern YRC_LINE =
            Pattern.compile("^\\[(\\d+),(\\d+)\\](.*)$");
    private static final Pattern YRC_WORD =
            Pattern.compile("\\((\\d+),(\\d+),\\d+\\)([^\\(]*)");

    private LyricsParser() {}

    public static File findLyrics(File audio) {
        if (audio == null) return null;
        String path = audio.getAbsolutePath();
        int dot = path.lastIndexOf('.');
        String base = dot > path.lastIndexOf(File.separator)
                ? path.substring(0, dot) : path;
        String[] suffixes = {".lrc", ".LRC", ".txt", ".TXT"};
        for (String suffix : suffixes) {
            File candidate = new File(base + suffix);
            if (candidate.isFile() && candidate.canRead()) return candidate;
        }
        return null;
    }

    public static List<LyricLine> parse(File file) {
        if (file == null || !file.isFile()) return Collections.emptyList();
        List<String> raw = readLinesAutoCharset(file);
        return raw == null ? Collections.emptyList() : parseLines(raw);
    }

    /** Parses an in-memory LRC/YRC/plain-text response without temporary file I/O. */
    public static List<LyricLine> parseText(String text) {
        if (text == null || text.length() > 2 * 1024 * 1024) return Collections.emptyList();
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1);
        String[] arr = text.split("\r?\n");
        List<String> raw = new ArrayList<>(arr.length);
        Collections.addAll(raw, arr);
        return parseLines(raw);
    }

    /** Converts NetEase YRC lines into Enhanced LRC ([mm:ss.xx]<mm:ss.xx>word) so standard .lrc files retain word timing. */
    public static String convertYrcToEnhancedLrc(String yrcText) {
        if (yrcText == null || yrcText.trim().isEmpty()) return "";
        String[] lines = yrcText.split("\r?\n");
        StringBuilder out = new StringBuilder();
        int converted = 0;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("{")) continue;
            Matcher lm = YRC_LINE.matcher(line);
            if (!lm.matches()) continue;
            long lineStart = parseLongSafe(lm.group(1), -1L);
            String body = lm.group(3);
            if (lineStart < 0 || body == null) continue;
            Matcher wm = YRC_WORD.matcher(body);
            StringBuilder lb = new StringBuilder();
            lb.append(formatStamp(lineStart, '[', ']'));
            int wc = 0;
            while (wm.find()) {
                long ws = parseLongSafe(wm.group(1), lineStart);
                String word = wm.group(3);
                if (word == null || word.isEmpty()) continue;
                lb.append(formatStamp(ws, '<', '>')).append(word);
                wc++;
            }
            if (wc > 0) {
                out.append(lb).append('\n');
                converted++;
            }
        }
        return converted > 0 ? out.toString().trim() : "";
    }

    private static String formatStamp(long ms, char open, char close) {
        long clamped = Math.max(0L, ms);
        long min = clamped / 60000L;
        long sec = (clamped / 1000L) % 60L;
        long cs = (clamped % 1000L) / 10L;
        return String.format(java.util.Locale.US, "%c%02d:%02d.%02d%c", open, min, sec, cs, close);
    }

    private static long parseLongSafe(String s, long fallback) {
        try { return Long.parseLong(s); } catch (Exception e) { return fallback; }
    }

    private static long parseMillisGroup(String minStr, String secStr, String fracStr) {
        int minutes = Integer.parseInt(minStr);
        int seconds = Integer.parseInt(secStr);
        int millis = 0;
        if (fracStr != null) {
            if (fracStr.length() == 1) millis = Integer.parseInt(fracStr) * 100;
            else if (fracStr.length() == 2) millis = Integer.parseInt(fracStr) * 10;
            else millis = Integer.parseInt(fracStr);
        }
        return minutes * 60000L + seconds * 1000L + millis;
    }

    private static LyricLine parseEnhancedBody(long lineTimeMs, String rawBody, long offset) {
        Matcher wm = WORD_TAG.matcher(rawBody);
        if (!wm.find()) {
            return new LyricLine(Math.max(0L, lineTimeMs), rawBody.trim());
        }
        wm.reset();
        StringBuilder plain = new StringBuilder();
        List<Long> wTimes = new ArrayList<>();
        List<Integer> wEnds = new ArrayList<>();
        int lastEnd = 0;
        long curWordMs = -1L;
        while (wm.find()) {
            String chunk = rawBody.substring(lastEnd, wm.start());
            if (!chunk.isEmpty()) {
                plain.append(chunk);
                if (curWordMs >= 0L) {
                    wTimes.add(Math.max(0L, curWordMs));
                    wEnds.add(plain.length());
                }
            }
            curWordMs = parseMillisGroup(wm.group(1), wm.group(2), wm.group(3)) + offset;
            lastEnd = wm.end();
        }
        String tail = rawBody.substring(lastEnd);
        if (!tail.isEmpty()) {
            plain.append(tail);
            if (curWordMs >= 0L) {
                wTimes.add(Math.max(0L, curWordMs));
                wEnds.add(plain.length());
            }
        }
        String text = plain.toString().trim();
        if (wTimes.isEmpty() || text.isEmpty()) {
            return new LyricLine(Math.max(0L, lineTimeMs), text);
        }
        long[] timesArr = new long[wTimes.size()];
        int[] endsArr = new int[wEnds.size()];
        for (int i = 0; i < wTimes.size(); i++) {
            timesArr[i] = wTimes.get(i);
            endsArr[i] = Math.min(text.length(), wEnds.get(i));
        }
        return new LyricLine(Math.max(0L, lineTimeMs), text, timesArr, endsArr);
    }

    private static List<LyricLine> parseLines(List<String> raw) {
        long offset = 0L;
        for (String line : raw) {
            Matcher m = OFFSET.matcher(line.trim());
            if (m.find()) {
                try { offset = Long.parseLong(m.group(1)); }
                catch (NumberFormatException ignored) {}
            }
        }

        List<LyricLine> result = new ArrayList<>();
        for (String source : raw) {
            String line = source.trim();
            if (line.length() == 0 || line.startsWith("[ar:")
                    || line.startsWith("[ti:") || line.startsWith("[al:")
                    || line.startsWith("[by:") || line.startsWith("[re:")
                    || line.startsWith("[ve:") || line.toLowerCase().startsWith("[offset:")) {
                continue;
            }
            Matcher yrcM = YRC_LINE.matcher(line);
            if (yrcM.matches()) {
                long lineStart = parseLongSafe(yrcM.group(1), -1L);
                String body = yrcM.group(3);
                if (lineStart >= 0 && body != null) {
                    Matcher wm = YRC_WORD.matcher(body);
                    StringBuilder plain = new StringBuilder();
                    List<Long> wTimes = new ArrayList<>();
                    List<Integer> wEnds = new ArrayList<>();
                    while (wm.find()) {
                        long ws = parseLongSafe(wm.group(1), lineStart) + offset;
                        String word = wm.group(3);
                        if (word == null || word.isEmpty()) continue;
                        plain.append(word);
                        wTimes.add(Math.max(0L, ws));
                        wEnds.add(plain.length());
                    }
                    if (!wTimes.isEmpty()) {
                        long[] timesArr = new long[wTimes.size()];
                        int[] endsArr = new int[wEnds.size()];
                        for (int i = 0; i < wTimes.size(); i++) {
                            timesArr[i] = wTimes.get(i);
                            endsArr[i] = wEnds.get(i);
                        }
                        result.add(new LyricLine(Math.max(0L, lineStart + offset), plain.toString().trim(), timesArr, endsArr));
                        continue;
                    }
                }
            }
            Matcher matcher = TIME.matcher(line);
            List<Long> stamps = new ArrayList<>();
            while (matcher.find()) {
                stamps.add(parseMillisGroup(matcher.group(1), matcher.group(2), matcher.group(3)) + offset);
            }
            String lyricText = matcher.reset().replaceAll("").trim();
            if (!stamps.isEmpty()) {
                for (Long stamp : stamps) {
                    result.add(parseEnhancedBody(stamp, lyricText, offset));
                }
            } else if (!lyricText.isEmpty()) {
                // Untimed/plain text: preserve line order with a sentinel.
                result.add(new LyricLine(-1L, lyricText));
            }
        }
        Collections.sort(result, new Comparator<LyricLine>() {
            @Override public int compare(LyricLine a, LyricLine b) {
                if (a.timeMs < 0 && b.timeMs < 0) return 0;
                if (a.timeMs < 0) return 1;
                if (b.timeMs < 0) return -1;
                return Long.compare(a.timeMs, b.timeMs);
            }
        });
        return result;
    }

    private static final long MAX_LYRIC_BYTES = 2L * 1024L * 1024L;

    private static List<String> readLinesAutoCharset(File file) {
        if (file == null || file.length() > MAX_LYRIC_BYTES) return null;
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream((int) Math.min(file.length(), 65536L));
            byte[] buf = new byte[8192];
            long total = 0L;
            int r;
            while ((r = fis.read(buf)) > 0) {
                total += r;
                if (total > MAX_LYRIC_BYTES) return null;
                bos.write(buf, 0, r);
            }
            byte[] bytes = bos.toByteArray();
            String text;
            try {
                java.nio.charset.CharsetDecoder dec = Charset.forName("UTF-8").newDecoder()
                        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT);
                text = dec.decode(java.nio.ByteBuffer.wrap(bytes)).toString();
            } catch (java.nio.charset.CharacterCodingException ex) {
                text = new String(bytes, Charset.forName("GB18030"));
            }
            if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1);
            String[] arr = text.split("\r?\n");
            List<String> lines = new ArrayList<>(arr.length);
            Collections.addAll(lines, arr);
            return lines;
        } catch (Exception e) {
            return null;
        } finally {
            if (fis != null) try { fis.close(); } catch (Exception ignored) {}
        }
    }

    public static int activeIndex(List<LyricLine> lines, long positionMs) {
        if (lines == null || lines.isEmpty()) return -1;
        int active = -1;
        for (int i = 0; i < lines.size(); i++) {
            long t = lines.get(i).timeMs;
            if (t < 0) continue;
            if (t <= positionMs) active = i;
            else break;
        }
        return active;
    }
}
