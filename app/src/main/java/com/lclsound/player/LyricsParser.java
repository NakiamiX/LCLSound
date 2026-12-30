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
 * and [offset:+/-milliseconds]. Plain text is displayed as untimed lyrics.
 */
public final class LyricsParser {
    private static final Pattern TIME =
            Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\]");
    private static final Pattern OFFSET =
            Pattern.compile("\\[offset:([+-]?\\d+)\\]", Pattern.CASE_INSENSITIVE);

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

    /** Parses an in-memory LRC/plain-text response without temporary file I/O. */
    public static List<LyricLine> parseText(String text) {
        if (text == null || text.length() > 2 * 1024 * 1024) return Collections.emptyList();
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1);
        String[] arr = text.split("\r?\n");
        List<String> raw = new ArrayList<>(arr.length);
        Collections.addAll(raw, arr);
        return parseLines(raw);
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
            Matcher matcher = TIME.matcher(line);
            List<Long> stamps = new ArrayList<>();
            int end = 0;
            while (matcher.find()) {
                int minutes = Integer.parseInt(matcher.group(1));
                int seconds = Integer.parseInt(matcher.group(2));
                String fraction = matcher.group(3);
                int millis = 0;
                if (fraction != null) {
                    if (fraction.length() == 1) millis = Integer.parseInt(fraction) * 100;
                    else if (fraction.length() == 2) millis = Integer.parseInt(fraction) * 10;
                    else millis = Integer.parseInt(fraction);
                }
                stamps.add(minutes * 60000L + seconds * 1000L + millis + offset);
                end = matcher.end();
            }
            String lyricText = matcher.reset().replaceAll("").trim();
            if (!stamps.isEmpty()) {
                for (Long stamp : stamps) {
                    result.add(new LyricLine(Math.max(0L, stamp), lyricText));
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
