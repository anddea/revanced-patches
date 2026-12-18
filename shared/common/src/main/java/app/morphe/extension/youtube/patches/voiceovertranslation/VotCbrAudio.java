/* SPDX-License-Identifier: GPL-3.0-only */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Android can seek via the coarse MP3 Info table and stamp the resulting frame
 * with the requested time. Expose only the constant bitrate frames so that the
 * extractor computes byte positions directly, including after a pause.
 */
final class VotCbrAudio implements Closeable {
    private static final int PREFIX = 64 * 1024;
    // Two 128 kbps seconds plus MP3 preroll, so a crossing buffer can
    // start without fetching the much larger sequential read-ahead.
    private static final int SEEK_BYTES = 40 * 1024;
    private static final int BLOCK = 256 * 1024;
    private static final Pattern RANGE = Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)");
    private static final int[] MPEG1 = {0,32,40,48,56,64,80,96,112,128,160,192,224,256,320,0};
    private static final int[] MPEG2 = {0,8,16,24,32,40,48,56,64,80,96,112,128,144,160,0};
    private static final int[] RATES = {44100, 48000, 32000};

    private static int word(byte[] data, int p) {
        return (data[p] << 24) | ((data[p + 1] & 255) << 16)
                | ((data[p + 2] & 255) << 8) | (data[p + 3] & 255);
    }

    static final class Layout {
        static final Layout UNKNOWN = new Layout(0, 0, 0);
        final int offset, delay, padding;

        private Layout(int offset, int delay, int padding) {
            this.offset = offset;
            this.delay = delay;
            this.padding = padding;
        }

        long playable(long samples) {
            return Math.max(0, samples - delay - padding);
        }
    }

    /** Keep the native path for VBR, unknown or inconsistent input. */
    static Layout parse(byte[] data, long length) {
        if (data.length < 10 || length < data.length) return Layout.UNKNOWN;
        int first = 0;
        if (data[0] == 'I' && data[1] == 'D' && data[2] == '3') {
            if (data[3] < 2 || data[3] > 4) return Layout.UNKNOWN;
            for (int i = 6; i < 10; i++) {
                if (data[i] < 0) return Layout.UNKNOWN;
                first = (first << 7) | data[i];
            }
            first += data[3] == 4 && (data[5] & 16) != 0 ? 20 : 10;
        }
        if (first > data.length - 4) return Layout.UNKNOWN;
        int header = word(data, first);
        int version = (header >>> 19) & 3;
        int rateIndex = (header >>> 10) & 3;
        // MPEG-1/2 Layer III without CRC. Do not infer CBR from a Xing header.
        if ((header & 0xffe70000) != 0xffe30000 || version < 2 || rateIndex == 3) return Layout.UNKNOWN;
        boolean mpeg1 = version == 3;
        int kbps = (mpeg1 ? MPEG1 : MPEG2)[(header >>> 12) & 15];
        if (kbps == 0) return Layout.UNKNOWN;
        int rate = RATES[rateIndex] / (mpeg1 ? 1 : 2);
        int numerator = (mpeg1 ? 144000 : 72000) * kbps;
        int frameSize = numerator / rate;
        int audio = first + frameSize + ((header >>> 9) & 1);
        boolean mono = ((header >>> 6) & 3) == 3;
        int info = first + 4 + (mpeg1 ? (mono ? 17 : 32) : (mono ? 9 : 17));
        if (audio > data.length || info + 116 > audio
                || word(data, info) != 0x496e666f || (word(data, info + 4) & 7) != 7) return Layout.UNKNOWN;

        long frames = word(data, info + 8) & 0xffffffffL;
        long bytes = word(data, info + 12) & 0xffffffffL;
        // A fractional frame size alternates padded and unpadded frames.
        if (length - first != bytes || frames < 8
                || Math.abs((length - audio) * rate - frames * numerator) >= rate) return Layout.UNKNOWN;
        int p = audio;
        for (int i = 0; i < 8; i++) {
            if (p > data.length - 4) return Layout.UNKNOWN;
            int next = word(data, p);
            if (((next ^ header) & 0xfffefc00) != 0) return Layout.UNKNOWN;
            p += frameSize + ((next >>> 9) & 1);
        }
        if (p > data.length) return Layout.UNKNOWN;

        // The seek table is discarded, but its optional encoder tag also
        // carries two 12-bit sample counts. MediaCodec already compensates
        // MP3 synthesis delay. Only trim what the encoder has added.
        int flags = word(data, info + 4);
        int tag = info + 116 + ((flags & 8) == 0 ? 0 : 4);
        if ((flags & ~15) == 0 && tag + 36 <= audio) {
            int name = word(data, tag);
            if (name == 0x4c617663 || name == 0x4c414d45) { // Lavc or LAME
                int trim = word(data, tag + 20);
                int delay = trim >>> 12 & 4095;
                int padding = trim & 4095;
                if (delay < 4095 && padding < 4095
                        && delay + padding < frames * (mpeg1 ? 1152 : 576)) {
                    return new Layout(audio, delay, padding);
                }
            }
        }
        return new Layout(audio, 0, 0);
    }

    static Layout parse(File file) throws IOException {
        long length = file.length();
        byte[] prefix = new byte[(int) Math.min(length, PREFIX)];
        try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
            in.readFully(prefix);
        }
        return parse(prefix, length);
    }

    interface Connection {
        HttpURLConnection open() throws IOException;
    }

    private final Connection connection;
    private volatile HttpURLConnection active;
    private volatile boolean closed;
    private long total;
    private Layout layout = Layout.UNKNOWN;
    private byte[] prefix;
    private Range current, previous;
    private volatile int loads;

    private static final class Range {
        final long start;
        final byte[] bytes;

        Range(long start, byte[] bytes) {
            this.start = start;
            this.bytes = bytes;
        }

        boolean contains(long position) {
            return position >= start && position < start + bytes.length;
        }
    }

    // Read on the main thread without taking the network reader's lock.
    boolean isLoading() {
        return active != null;
    }

    int rangeLoads() {
        return loads;
    }

    VotCbrAudio(Connection connection) {
        this.connection = connection;
    }

    boolean prepare() throws IOException {
        prefix = fetch(0, PREFIX);
        layout = parse(prefix, total);
        return layout.offset > 0;
    }

    Layout layout() {
        return layout;
    }

    long size() {
        return total - layout.offset;
    }

    private byte[] fetch(long start, int count) throws IOException {
        if (closed) throw new IOException("Closed");
        HttpURLConnection http = connection.open();
        active = http;
        try {
            if (closed) throw new IOException("Closed");
            http.setConnectTimeout(5000);
            http.setReadTimeout(8000);
            http.setRequestProperty("Accept-Encoding", "identity");
            long end = start + count - 1;
            http.setRequestProperty("Range", "bytes=" + start + "-" + end);
            if (http.getResponseCode() != HttpURLConnection.HTTP_PARTIAL) {
                throw new IOException("No byte range support");
            }
            String range = http.getHeaderField("Content-Range");
            Matcher m = RANGE.matcher(range == null ? "" : range);
            if (!m.matches()) throw new IOException("Missing byte range");
            long length = Long.parseLong(m.group(3));
            if (Long.parseLong(m.group(1)) != start || Long.parseLong(m.group(2)) != Math.min(end, length - 1)
                    || length <= start || (total != 0 && length != total)) {
                throw new IOException("Inconsistent byte range");
            }
            total = length;
            byte[] data = new byte[(int) Math.min(count, total - start)];
            try (DataInputStream in = new DataInputStream(http.getInputStream())) {
                in.readFully(data);
            }
            if (closed) throw new IOException("Closed");
            return data;
        } catch (NumberFormatException e) {
            throw new IOException("Invalid byte range", e);
        } finally {
            active = null;
            http.disconnect();
        }
    }

    int readAt(long position, byte[] bytes, int start, int count) throws IOException {
        return read(position, bytes, start, count, false);
    }

    int readFrames(long position, byte[] bytes, int start, int count) throws IOException {
        return read(position, bytes, start, count, true);
    }

    private synchronized int read(long position, byte[] bytes, int start, int count, boolean pcm) throws IOException {
        if (closed || position < 0) throw new IOException("Invalid read");
        if (count == 0) return 0;
        if (position >= size()) return -1;
        long pos = position + layout.offset;
        int wanted = (int) Math.min(count, total - pos);
        int copied = 0;
        while (copied < wanted) {
            byte[] data;
            int from;
            if (pos < prefix.length) {
                data = prefix;
                from = (int) pos;
            } else {
                Range range = current;
                if (range == null || !range.contains(pos)) {
                    if (previous != null && previous.contains(pos)) {
                        range = previous;
                    } else {
                        // On a discontinuity the decoder needs only the preroll and
                        // first second. Grow back to the regular range for prefetch.
                        boolean sequential = current != null && current.start + current.bytes.length == pos;
                        int size = pcm && !sequential ? Math.min(BLOCK, Math.max(SEEK_BYTES, wanted - copied)) : BLOCK;
                        range = new Range(pos, fetch(pos, size));
                        previous = current;
                        current = range;
                        loads++;
                    }
                }
                data = range.bytes;
                from = (int) (pos - range.start);
            }
            int n = Math.min(wanted - copied, data.length - from);
            if (n <= 0) throw new IOException("No progress reading byte range");
            System.arraycopy(data, from, bytes, start + copied, n);
            pos += n;
            copied += n;
        }
        return copied;
    }

    @Override
    public void close() {
        closed = true;
        HttpURLConnection http = active;
        if (http != null) http.disconnect();
    }
}
