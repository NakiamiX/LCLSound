package com.lclsound.player.audio;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Lightweight, zero-dependency header reader for ReplayGain & R128 tags (V250).
 * Supports MP3 ID3v2 TXXX, FLAC Vorbis Comment, and OGG Vorbis/Opus Comment blocks.
 * Reads bounded header slices only (< 1ms per track, safe for API 22 / low-RAM head units).
 */
public final class ReplayGainTagReader {

    private static final int MAX_HEADER_BYTES = 256 * 1024;
    private static final int MAX_COMMENT_BLOCK_BYTES = 128 * 1024;
    private static final Charset ISO_8859_1 = Charset.forName("ISO-8859-1");

    private ReplayGainTagReader() {}

    public static ReplayGainParser.GainResult readTrackGain(String path) {
        if (path == null || path.isEmpty()) return ReplayGainParser.GainResult.identity();
        File file = new File(path);
        if (!file.isFile() || !file.canRead()) return ReplayGainParser.GainResult.identity();

        String lower = path.toLowerCase(Locale.ROOT);
        TagHolder holder = new TagHolder();
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            if (lower.endsWith(".mp3")) {
                readId3v2(raf, holder);
            } else if (lower.endsWith(".flac")) {
                readFlacVorbisComments(raf, holder);
            } else if (lower.endsWith(".ogg") || lower.endsWith(".opus")) {
                readOggVorbisComments(raf, holder);
            }
        } catch (IOException | RuntimeException ignored) {
            return ReplayGainParser.GainResult.identity();
        }

        float gainDb = !Float.isNaN(holder.rgTrackGain) ? holder.rgTrackGain
                : !Float.isNaN(holder.r128TrackGain) ? holder.r128TrackGain
                : holder.rgAlbumGain;
        if (Float.isNaN(gainDb)) return ReplayGainParser.GainResult.identity();
        return ReplayGainParser.computeGain(gainDb, holder.peak, ReplayGainParser.DEFAULT_PREAMP_DB);
    }

    private static final class TagHolder {
        float rgTrackGain = Float.NaN;
        float rgAlbumGain = Float.NaN;
        float r128TrackGain = Float.NaN;
        float peak = 1.0f;

        void acceptPair(String key, String value) {
            if (key == null || value == null) return;
            String k = key.trim().toUpperCase(Locale.ROOT);
            if ("REPLAYGAIN_TRACK_GAIN".equals(k)) {
                float v = ReplayGainParser.parseGainDb(value);
                if (!Float.isNaN(v)) rgTrackGain = v;
            } else if ("REPLAYGAIN_ALBUM_GAIN".equals(k)) {
                float v = ReplayGainParser.parseGainDb(value);
                if (!Float.isNaN(v)) rgAlbumGain = v;
            } else if ("R128_TRACK_GAIN".equals(k)) {
                float v = ReplayGainParser.parseR128GainDb(value);
                if (!Float.isNaN(v)) r128TrackGain = v;
            } else if ("REPLAYGAIN_TRACK_PEAK".equals(k)) {
                peak = ReplayGainParser.parsePeak(value);
            }
        }
    }

    private static void readId3v2(RandomAccessFile raf, TagHolder holder) throws IOException {
        if (raf.length() < 10) return;
        byte[] header = new byte[10];
        raf.readFully(header);
        if (header[0] != 'I' || header[1] != 'D' || header[2] != '3') return;
        int major = header[3] & 0xFF;
        if (major < 3 || major > 4) return;
        int tagSize = synchsafeInt(header, 6);
        int readLen = Math.min(tagSize, MAX_HEADER_BYTES);
        if (readLen <= 10) return;

        byte[] data = new byte[readLen];
        raf.readFully(data);
        int pos = 0;
        while (pos + 10 <= data.length) {
            if (data[pos] == 0) break;
            String id = new String(data, pos, 4, ISO_8859_1);
            int frameSize = (major == 4) ? synchsafeInt(data, pos + 4) : bigEndianInt(data, pos + 4);
            pos += 10;
            if (frameSize <= 0 || pos + frameSize > data.length) break;
            if ("TXXX".equals(id) && frameSize > 2) {
                parseId3Txxx(data, pos, frameSize, holder);
            }
            pos += frameSize;
        }
    }

    private static void parseId3Txxx(byte[] data, int offset, int len, TagHolder holder) {
        int enc = data[offset] & 0xFF;
        int start = offset + 1;
        int end = offset + len;
        if (enc == 0 || enc == 3) {
            Charset cs = (enc == 3) ? StandardCharsets.UTF_8 : ISO_8859_1;
            int sep = -1;
            for (int i = start; i < end; i++) {
                if (data[i] == 0) {
                    sep = i;
                    break;
                }
            }
            if (sep > start && sep + 1 < end) {
                String k = new String(data, start, sep - start, cs);
                int valEnd = end;
                while (valEnd > sep + 1 && data[valEnd - 1] == 0) valEnd--;
                String v = new String(data, sep + 1, valEnd - (sep + 1), cs);
                holder.acceptPair(k, v);
            }
        } else if (enc == 1 || enc == 2) {
            Charset cs = (enc == 1) ? StandardCharsets.UTF_16 : StandardCharsets.UTF_16BE;
            int sep = -1;
            for (int i = start; i + 1 < end; i += 2) {
                if (data[i] == 0 && data[i + 1] == 0) {
                    sep = i;
                    break;
                }
            }
            if (sep > start && sep + 2 < end) {
                String k = new String(data, start, sep - start, cs);
                String v = new String(data, sep + 2, end - (sep + 2), cs);
                holder.acceptPair(k, v);
            }
        }
    }

    private static void readFlacVorbisComments(RandomAccessFile raf, TagHolder holder) throws IOException {
        if (raf.length() < 8) return;
        byte[] magic = new byte[4];
        raf.readFully(magic);
        if (magic[0] != 'f' || magic[1] != 'L' || magic[2] != 'a' || magic[3] != 'C') return;
        boolean last = false;
        int blocks = 0;
        while (!last && blocks < 16 && raf.getFilePointer() + 4 <= raf.length()) {
            int hdr = raf.readUnsignedByte();
            last = (hdr & 0x80) != 0;
            int type = hdr & 0x7F;
            int len = (raf.readUnsignedByte() << 16) | (raf.readUnsignedByte() << 8) | raf.readUnsignedByte();
            if (len < 0) break;
            if (type == 4 && len <= MAX_COMMENT_BLOCK_BYTES) {
                byte[] block = new byte[len];
                raf.readFully(block);
                parseVorbisCommentBlock(block, 0, block.length, holder);
                return;
            }
            raf.seek(raf.getFilePointer() + len);
            blocks++;
        }
    }

    private static void readOggVorbisComments(RandomAccessFile raf, TagHolder holder) throws IOException {
        int readLen = (int) Math.min(raf.length(), MAX_HEADER_BYTES);
        if (readLen < 64) return;
        byte[] buf = new byte[readLen];
        raf.readFully(buf);
        // Locate "OpusTags" or "\x03vorbis" comment header.
        int opusIdx = indexOfAscii(buf, "OpusTags");
        if (opusIdx >= 0 && opusIdx + 8 < buf.length) {
            parseVorbisCommentBlock(buf, opusIdx + 8, buf.length - (opusIdx + 8), holder);
            return;
        }
        byte[] vorbisSig = new byte[]{3, 'v', 'o', 'r', 'b', 'i', 's'};
        int vIdx = indexOfBytes(buf, vorbisSig);
        if (vIdx >= 0 && vIdx + 7 < buf.length) {
            parseVorbisCommentBlock(buf, vIdx + 7, buf.length - (vIdx + 7), holder);
        }
    }

    private static void parseVorbisCommentBlock(byte[] data, int offset, int len, TagHolder holder) {
        int end = offset + len;
        int pos = offset;
        if (pos + 4 > end) return;
        int vendorLen = littleEndianInt(data, pos);
        pos += 4;
        if (vendorLen < 0 || pos + vendorLen + 4 > end) return;
        pos += vendorLen;
        int count = littleEndianInt(data, pos);
        pos += 4;
        int maxCount = Math.min(Math.max(0, count), 512);
        for (int i = 0; i < maxCount && pos + 4 <= end; i++) {
            int entryLen = littleEndianInt(data, pos);
            pos += 4;
            if (entryLen <= 0 || pos + entryLen > end) break;
            String entry = new String(data, pos, entryLen, StandardCharsets.UTF_8);
            int eq = entry.indexOf('=');
            if (eq > 0 && eq + 1 < entry.length()) {
                holder.acceptPair(entry.substring(0, eq), entry.substring(eq + 1));
            }
            pos += entryLen;
        }
    }

    private static int synchsafeInt(byte[] b, int off) {
        return ((b[off] & 0x7F) << 21)
                | ((b[off + 1] & 0x7F) << 14)
                | ((b[off + 2] & 0x7F) << 7)
                | (b[off + 3] & 0x7F);
    }

    private static int bigEndianInt(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24)
                | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8)
                | (b[off + 3] & 0xFF);
    }

    private static int littleEndianInt(byte[] b, int off) {
        return (b[off] & 0xFF)
                | ((b[off + 1] & 0xFF) << 8)
                | ((b[off + 2] & 0xFF) << 16)
                | ((b[off + 3] & 0xFF) << 24);
    }

    private static int indexOfAscii(byte[] haystack, String needle) {
        byte[] nb = needle.getBytes(ISO_8859_1);
        return indexOfBytes(haystack, nb);
    }

    private static int indexOfBytes(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
