/* SPDX-License-Identifier: GPL-3.0-only */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.*;

public class VotCbrAudioTest {
    private static final int FIRST = 45;
    private static final int FRAME = 384;
    private static final int AUDIO = FIRST + FRAME;
    private static final int INFO = FIRST + 13;

    private static byte[] track(int frames) {
        byte[] data = new byte[AUDIO + frames * FRAME];
        ByteBuffer b = ByteBuffer.wrap(data);
        new Random(17).nextBytes(data);
        Arrays.fill(data, 0, FIRST, (byte) 0);
        b.putInt(0, 0x49443304);
        data[9] = 35;
        for (int p = FIRST; p < data.length; p += FRAME) b.putInt(p, 0xfff3c4c0);
        b.position(INFO);
        b.putInt(0x496e666f).putInt(15).putInt(frames).putInt(data.length - FIRST);
        return data;
    }

    private static int payloadOffset(byte[] data, long length) {
        return VotCbrAudio.parse(data, length).offset;
    }

    private static void tag(byte[] data, int flags, int encoder, int delay, int padding) {
        int at = INFO + (flags == 7 ? 116 : 120);
        ByteBuffer.wrap(data).putInt(INFO + 4, flags).putInt(at, encoder)
                .putInt(at + 20, 0xb4000000 | (delay << 12) | padding);
    }

    @Test public void keepsEncoderTimingForStreamingAndLocalCopies() throws IOException {
        Ranges server = new Ranges();
        tag(server.data, 15, 0x4c617663, 576, 803);
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            VotCbrAudio.Layout layout = audio.layout();
            assertEquals(AUDIO, layout.offset);
            assertEquals(576, layout.delay);
            assertEquals(803, layout.padding);
            assertEquals(88909981L, layout.playable(88911360L));
            assertEquals(0, layout.playable(100));
            assertEquals(2500L * FRAME, audio.size());
            byte[] header = new byte[4];
            assertEquals(4, audio.readFrames(0, header, 0, header.length));
            assertEquals(0xfff3c4c0, ByteBuffer.wrap(header).getInt());
        }
        File file = File.createTempFile("vot-trim", ".mp3");
        try {
            Files.write(file.toPath(), server.data);
            VotCbrAudio.Layout local = VotCbrAudio.parse(file);
            assertEquals(AUDIO, local.offset);
            assertEquals(576, local.delay);
            assertEquals(803, local.padding);
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test public void readsTheOptionalQualityFieldAndBothPackedSampleCounts() {
        byte[] data = track(16);
        tag(data, 7, 0x4c414d45, 673, 4094);
        VotCbrAudio.Layout layout = VotCbrAudio.parse(data, data.length);
        assertEquals(673, layout.delay);
        assertEquals(4094, layout.padding);
        assertEquals(4449, layout.playable(9216));
        tag(data, 15, 0x4c617663, 4094, 0);
        assertEquals(4094, VotCbrAudio.parse(data, data.length).delay);
    }

    @Test public void keepsUntrustedTagsOutOfTheAudioTimeline() {
        byte[] data = track(8);
        for (int[] params : new int[][] {
                {15, 0x41424344, 576, 803}, {31, 0x4c414d45, 100, 300},
                {15, 0x4c617663, 4095, 1}, {15, 0x4c617663, 1, 4095},
                {15, 0x4c617663, 2304, 2304}, {15, 0x4c617663, 3000, 2000}
        }) {
            tag(data, params[0], params[1], params[2], params[3]);
            VotCbrAudio.Layout layout = VotCbrAudio.parse(data, data.length);
            assertEquals(AUDIO, layout.offset);
            assertEquals(0, layout.delay);
            assertEquals(0, layout.padding);
            assertEquals(4608, layout.playable(4608));
        }
        tag(data, 15, 0x4c617663, 0, 127);
        assertEquals(127, VotCbrAudio.parse(data, data.length).padding);
        tag(data, 15, 0x4c617663, 2303, 2304);
        assertEquals(1, VotCbrAudio.parse(data, data.length).playable(4608));
        assertSame(VotCbrAudio.Layout.UNKNOWN, VotCbrAudio.parse(data, data.length - 1));
    }

    @Test public void trimMustFitInsideTheMetadataFrame() {
        byte[] data = new byte[9 * 144];
        ByteBuffer b = ByteBuffer.wrap(data);
        for (int p = 0; p < data.length; p += 144) b.putInt(p, 0xfff364c0);
        b.position(13);
        b.putInt(0x496e666f).putInt(15).putInt(8).putInt(data.length);
        b.putInt(133, 0x4c617663).putInt(153, 0x240345);
        VotCbrAudio.Layout layout = VotCbrAudio.parse(data, data.length);
        assertEquals(144, layout.offset);
        assertEquals(0, layout.delay);
        assertEquals(0, layout.padding);
    }

    @Test public void mpegOneTrimUsesTheLongerFrameDuration() {
        byte[] data = new byte[9 * 384];
        ByteBuffer b = ByteBuffer.wrap(data);
        for (int i = 0; i < data.length; i += 384) b.putInt(i, 0xfffb9400);
        b.position(36);
        b.putInt(0x496e666f).putInt(7).putInt(8).putInt(data.length);
        b.putInt(152, 0x4c414d45).putInt(172, 2500 << 12 | 2300);
        VotCbrAudio.Layout layout = VotCbrAudio.parse(data, data.length);
        assertEquals(384, layout.offset);
        assertEquals(2500, layout.delay);
        assertEquals(2300, layout.padding);
    }

    @Test public void removesInfoWithoutRemovingAudio() throws IOException {
        byte[] data = track(8);
        assertEquals(AUDIO, payloadOffset(data, data.length));
        byte[] bare = Arrays.copyOfRange(data, FIRST, data.length);
        assertEquals(FRAME, payloadOffset(bare, bare.length));
        assertEquals(0, payloadOffset(data, data.length - 1));
        assertEquals(0, payloadOffset(data, data.length + 1));
        File file = File.createTempFile("vot-offset", ".mp3");
        try {
            Files.write(file.toPath(), data);
            assertEquals(AUDIO, VotCbrAudio.parse(file).offset);
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test public void rejectsXingVariableBitrateAndBrokenHeaders() {
        byte[] data = track(20);
        for (int[] v : new int[][] {
                {INFO, 0x58696e67}, {INFO+4, 3}, {INFO+8, 21}, {INFO+12, 100},
                {FIRST, 0xfff300c0}, {FIRST, 0xfff3ccc0}, {FIRST, 0xfff2c4c0},
                {FIRST, 0xffebc4c0}, {FIRST, 0xfff5c4c0}, {FIRST, 0xffe3c4c0},
                {AUDIO + 7 * FRAME, 0xfff3a4c0}, {6, 0x80000000}, {6, 0x7f7f7f7f}
        }) {
            byte[] broken = data.clone();
            ByteBuffer.wrap(broken).putInt(v[0], v[1]);
            assertEquals(Integer.toHexString(v[1]), 0, payloadOffset(broken, data.length));
        }
        for (int n : new int[]{0, 9, 10, FIRST, FIRST + 3, AUDIO, AUDIO + 7 * FRAME}) {
            assertEquals(0, payloadOffset(Arrays.copyOf(data, n), data.length));
        }
    }

    @Test public void supportsFractionalFrames() {
        int count = 1000;
        int first = 417;
        int length = first + (int) (count * 72000L * 128 / 22050);
        byte[] data = new byte[65536];
        ByteBuffer b = ByteBuffer.wrap(data);
        b.putInt(0, 0xfff3c0c0);
        b.position(13);
        b.putInt(0x496e666f).putInt(7).putInt(count).putInt(length);
        for (int i = 0; i < 8; i++) {
            int p = first + i * 72000 * 128 / 22050;
            boolean padded = first + (i + 1) * 72000 * 128 / 22050 > p + 417;
            b.putInt(p, padded ? 0xfff3c2c0 : 0xfff3c0c0);
        }
        assertEquals(first, payloadOffset(data, length));
    }

    @Test public void rejectsMalformedTagsAndInconsistentCounts() throws IOException {
        byte[] data = track(12);
        for (int v : new int[]{1, 5}) {
            data[3] = (byte) v;
            assertEquals(0, payloadOffset(data, data.length));
        }
        data[3] = 4;
        data[5] = 16;
        data[9] = 25;
        assertEquals(AUDIO, payloadOffset(data, data.length));
        for (int n : new int[]{7, 0, -1}) {
            ByteBuffer.wrap(data).putInt(INFO + 8, n);
            assertEquals(0, payloadOffset(data, data.length));
        }
        Ranges server = new Ranges();
        server.data[INFO] = 'X';
        VotCbrAudio reader = new VotCbrAudio(server);
        assertFalse(reader.prepare());
        reader.close();
        assertThrows(IOException.class, reader::prepare);
    }

    @Test public void recognizesMpegOneStereoAndMonoWithoutTags() {
        for (int channels : new int[]{0, 0xc0}) {
            byte[] data = new byte[9 * 384];
            ByteBuffer b = ByteBuffer.wrap(data);
            for (int i = 0; i < data.length; i += 384) b.putInt(i, 0xfffb9400 | channels);
            b.position(channels == 0 ? 36 : 21);
            b.putInt(0x496e666f).putInt(7).putInt(8).putInt(data.length);
            assertEquals(384, payloadOffset(data, data.length));
        }
    }

    @Test public void supportsMpegTwoStereoAndRejectsTruncatedLastFrame() {
        byte[] source = track(8);
        int info = FIRST + 21;
        System.arraycopy(source, INFO, source, info, 116);
        for (int p = FIRST; p < source.length; p += FRAME) source[p + 3] = 0;
        assertEquals(AUDIO, payloadOffset(source, source.length));
        assertEquals(0, payloadOffset(Arrays.copyOf(source, source.length - 1), source.length));
    }

    @Test public void cancelsDuringConnectionSetup() {
        Ranges server = new Ranges();
        VotCbrAudio[] ref = new VotCbrAudio[1];
        ref[0] = new VotCbrAudio(() -> {
            ref[0].close();
            return server.open();
        });
        assertThrows(IOException.class, ref[0]::prepare);
        assertEquals(1, server.disconnected);
        assertEquals(0, server.requested);
    }

    private static final class Ranges implements VotCbrAudio.Connection {
        final byte[] data = track(2500);
        int opened, disconnected, requested;
        int status = 206;
        String override;
        boolean truncate, missing;
        Runnable onRead;

        @Override public HttpURLConnection open() {
            opened++;
            return new HttpURLConnection(null) {
                int start, end;
                @Override public void connect() {}
                @Override public void disconnect() { disconnected++; }
                @Override public boolean usingProxy() { return false; }
                @Override public int getResponseCode() {
                    assertEquals(5000, getConnectTimeout());
                    assertEquals(8000, getReadTimeout());
                    assertEquals("identity", getRequestProperty("Accept-Encoding"));
                    String[] range = getRequestProperty("Range").substring(6).split("-");
                    start = Integer.parseInt(range[0]);
                    end = Math.min(data.length - 1, Integer.parseInt(range[1]));
                    requested = end - start + 1;
                    return status;
                }
                @Override public String getHeaderField(String key) {
                    assertEquals("Content-Range", key);
                    if (missing) return null;
                    return override != null ? override : "bytes " + start + "-" + end + "/" + data.length;
                }
                @Override public InputStream getInputStream() {
                    if (onRead != null) onRead.run();
                    return new ByteArrayInputStream(data, start, end - start + (truncate ? 0 : 1));
                }
            };
        }
    }

    @Test public void decoderSeeksUseSmallFirstRangesAndSequentialPrefetch() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            int pos = 75000;
            for (int n : new int[]{0, 16000, 40960, 0, 350000}) {
                byte[] bytes = new byte[24000];
                assertEquals(bytes.length, audio.readFrames(pos + n, bytes, 0, bytes.length));
                assertArrayEquals(Arrays.copyOfRange(server.data, AUDIO + pos + n,
                        AUDIO + pos + n + bytes.length), bytes);
                if (n == 40960) assertEquals(256 * 1024, server.requested);
                if (n == 350000 || audio.rangeLoads() == 1) assertEquals(40 * 1024, server.requested);
            }
            assertEquals(3, audio.rangeLoads());
        }
    }

    @Test public void coldSeekReadsFromTheTargetAndKeepsThePreviousWindow() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            assertEquals(0, audio.rangeLoads());
            byte[] out = new byte[2048];
            assertFalse(audio.isLoading());
            server.onRead = () -> assertTrue(audio.isLoading());
            int pos = 326900;
            assertEquals(out.length, audio.readAt(pos, out, 0, out.length));
            assertEquals(256 * 1024, server.requested);
            assertEquals(1, audio.rangeLoads());
            assertArrayEquals(Arrays.copyOfRange(server.data, AUDIO + pos, AUDIO + pos + out.length), out);
            audio.readAt(pos + 6000, out, 0, out.length);
            audio.readAt(pos + 65536, out, 0, out.length);
            assertEquals(1, audio.rangeLoads());
            audio.readAt(pos + 256 * 1024, out, 0, out.length);
            assertEquals(256 * 1024, server.requested);
            assertEquals(2, audio.rangeLoads());
            audio.readAt(pos, out, 0, out.length);
            assertArrayEquals(Arrays.copyOfRange(server.data, AUDIO + pos, AUDIO + pos + out.length), out);
            assertEquals(2, audio.rangeLoads());
            assertEquals(3, server.opened);
            assertFalse(audio.isLoading());
        }
    }

    @Test public void failedRangeDoesNotDiscardTheBufferedWindowOrReportProgress() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            byte[] out = new byte[100];
            audio.readAt(234000, out, 0, 100);
            server.status = 500;
            assertThrows(IOException.class, () -> audio.readAt(595000, out, 0, 100));
            assertEquals(100, audio.readAt(234001, out, 0, 100));
            assertEquals(1, audio.rangeLoads());
        }
    }

    @Test public void randomAccessMatchesActualPacketsAcrossBoundaries() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            int size = server.data.length - AUDIO;
            assertEquals(size, audio.size());
            byte[] out = new byte[3076];
            for (int p : new int[]{0, FRAME, 65000, 65000, 327000, size - 200, 178321, 42}) {
                int n = Math.min(3072, size - p);
                assertEquals(n, audio.readAt(p, out, 2, 3072));
                assertArrayEquals(Arrays.copyOfRange(server.data, AUDIO + p, AUDIO + p + n),
                        Arrays.copyOfRange(out, 2, n + 2));
            }
            assertEquals(-1, audio.readAt(size, out, 0, 1));
            assertEquals(0, audio.readAt(0, out, 0, 0));
            assertThrows(IOException.class, () -> audio.readAt(-1, out, 0, 1));
            assertEquals(5, server.opened);
            assertEquals(server.opened, server.disconnected);
        }
    }

    @Test public void failsClosedOnInvalidRangeOrShortResponse() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            server.status = 200;
            assertThrows(IOException.class, audio::prepare);
            server.status = 206;
            server.missing = true;
            assertThrows(IOException.class, audio::prepare);
            server.missing = false;
            for (String bad : new String[]{"", "bytes 1-65535/90000", "bytes 0-20/60000",
                    "bytes 0-65535/99999999999999999999"}) {
                server.override = bad;
                assertThrows(IOException.class, audio::prepare);
            }
            server.override = null;
            server.truncate = true;
            assertThrows(IOException.class, audio::prepare);
            assertEquals(server.opened, server.disconnected);
        }
    }

    @Test public void refusesToSpliceAChangedFile() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            server.override = "bytes 65536-327679/750000";
            assertThrows(IOException.class, () -> audio.readAt(100000, new byte[32], 0, 32));
        }
    }

    @Test public void closeInterruptsAnOutstandingRead() throws IOException {
        Ranges server = new Ranges();
        VotCbrAudio audio = new VotCbrAudio(server);
        assertTrue(audio.prepare());
        server.onRead = () -> {
            audio.close();
            assertEquals(2, server.disconnected);
        };
        assertThrows(IOException.class, () -> audio.readAt(100000, new byte[32], 0, 32));
        assertThrows(IOException.class, () -> audio.readAt(0, new byte[32], 0, 32));
        assertEquals(2, server.opened);
    }

    @Test public void exactLengthTagsKeepTheFirstPacketAtTheCorrectOffset() {
        byte[] raw = track(8);
        for (int version : new int[]{2, 3, 4}) {
            for (int payload : new int[]{0, 128, 16383, 16385}) {
                int first = payload + 10;
                byte[] bytes = new byte[first + raw.length - FIRST];
                System.arraycopy(raw, FIRST, bytes, first, raw.length - FIRST);
                ByteBuffer.wrap(bytes).putInt(0x49443300 | version);
                bytes[5] = (byte) (version == 4 ? 1 : 16);
                for (int j = 0; j < 4; j++) bytes[9 - j] = (byte) ((payload >> (j * 7)) & 127);
                assertEquals(first + FRAME, payloadOffset(bytes, bytes.length));
            }
        }
        for (int i = 0; i < 3; i++) {
            byte[] data = track(8);
            data[i] ^= 1;
            assertEquals(0, payloadOffset(data, data.length));
        }
        assertEquals(0, payloadOffset(raw, raw.length - 1));
        assertEquals(0, payloadOffset(Arrays.copyOf(raw, FIRST + 3), raw.length));
        assertEquals(0, payloadOffset(Arrays.copyOf(raw, AUDIO + 7 * FRAME + 3), raw.length));
        byte[] shortTag = Arrays.copyOf(raw, 10);
        shortTag[9] = 0;
        assertEquals(0, payloadOffset(shortTag, raw.length));
    }

    @Test public void framesMayVaryInPaddingAndEmphasisButNotInBitrate() {
        byte[] raw = track(8);
        byte[] padded = new byte[raw.length + 1];
        System.arraycopy(raw, 0, padded, 0, AUDIO);
        System.arraycopy(raw, AUDIO, padded, AUDIO + 1, raw.length - AUDIO);
        padded[FIRST + 2] |= 2;
        padded[FIRST + 3] |= 1;
        ByteBuffer.wrap(padded).putInt(INFO + 12, padded.length - FIRST);
        assertEquals(AUDIO + 1, payloadOffset(padded, padded.length));
        assertEquals(0, payloadOffset(Arrays.copyOf(padded, AUDIO), padded.length));
        byte[] invalid = track(8);
        invalid[FIRST + 2] = 4;
        assertEquals(0, payloadOffset(invalid, invalid.length));
        Arrays.fill(invalid, (byte) 0);
        assertEquals(0, payloadOffset(invalid, invalid.length));
    }

    @Test public void largeTracksValidateLengthsWithoutLoadingTheWholeFile() {
        int frames = 12345;
        int length = (frames + 1) * 384;
        byte[] data = new byte[9 * 384];
        ByteBuffer b = ByteBuffer.wrap(data);
        for (int i = 0; i < data.length; i += 384) b.putInt(i, 0xfffb9400);
        b.position(36);
        b.putInt(0x496e666f).putInt(7).putInt(frames).putInt(length);
        assertEquals(384, payloadOffset(data, length));
        b.putInt(48, length - 1);
        assertEquals(0, payloadOffset(data, length));
    }

    @Test public void coldSeekRequestsOnlyTheMissingSuffixAndCapsTheRange() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertEquals(0, audio.size());
            assertEquals(0, audio.layout().offset);
            assertTrue(audio.prepare());
            assertEquals(65536, server.requested);
            byte[] pcm = new byte[300000];
            assertEquals(62000, audio.readFrames(65536 - AUDIO - 1500, pcm, 0, 62000));
            assertEquals(60500, server.requested);
            assertEquals(pcm.length, audio.readFrames(200000, pcm, 0, pcm.length));
            assertEquals(262144, server.requested);
            assertThrows(IOException.class, () -> audio.readAt(-1, pcm, 0, 0));
        }
        int before = server.opened;
        VotCbrAudio closed = new VotCbrAudio(server);
        closed.close();
        assertThrows(IOException.class, closed::prepare);
        assertEquals(before, server.opened);
    }

    @Test public void invalidRangeBoundsMustFailBeforeTheFirstByteIsRead() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            byte[] buf = new byte[1];
            server.onRead = () -> fail("Do not read the body of a mismatched range");
            int from = 200000;
            int to = from + 40959;
            for (String header : new String[]{
                    "bytes " + (from + 1) + "-" + to + "/" + server.data.length,
                    "bytes " + from + "-" + (to - 1) + "/" + server.data.length}) {
                server.override = header;
                assertThrows(IOException.class, () -> audio.readFrames(from - AUDIO, buf, 0, 1));
                assertEquals(0, audio.rangeLoads());
                assertFalse(audio.isLoading());
            }
            assertEquals(0, audio.readAt(audio.size(), buf, 0, 0));
            assertEquals(-1, audio.readAt(audio.size(), buf, 0, 1));
            server.override = null;
            server.onRead = null;
            buf[0] = 0;
            assertEquals(1, audio.readFrames(from - AUDIO, buf, 0, 1));
            assertEquals(server.data[from], buf[0]);
        }
    }

    @Test public void shortFileMustContainEightFramesEvenWithAnAccurateInfoCount() {
        for (int count = 1; count <= 8; count++) {
            byte[] data = track(count);
            assertEquals(count == 8 ? AUDIO : 0, payloadOffset(data, data.length));
        }
        byte[] data = track(8);
        ByteBuffer b = ByteBuffer.wrap(data);
        b.putInt(INFO + 12, data.length - FIRST + 1);
        assertEquals(0, payloadOffset(data, data.length + 1));
        b.putInt(INFO + 12, data.length - FIRST);
        assertEquals(0, payloadOffset(Arrays.copyOf(data, AUDIO + 7 * FRAME + 3), data.length));
    }

    @Test public void everyLegalLayerThreeProfileHonoursItsOwnMetadataBudget() {
        for (int version : new int[]{2,3}) {
            int[] rates = {44100, 48000, 32000};
            int[] bitrates = version == 3
                    ? new int[]{32,40,48,56,64,80,96,112,128,160,192,224,256,320}
                    : new int[]{8,16,24,32,40,48,56,64,80,96,112,128,144,160};
            for (int j = 0; j < rates.length; j++) {
                for (int k = 0; k < bitrates.length; k++) {
                    double bytes = bitrates[k] * 144000.0 / rates[j];
                    for (boolean mono : new boolean[]{true, false}) {
                        int info = 4 + (version == 3 ? (mono ? 17 : 32) : (mono ? 9 : 17));
                        for (int pad = 0; pad <= 1; pad++) {
                            int frame = (int)bytes + pad;
                            if (frame < info + 16) continue;
                            int length = frame + (int)(8 * bytes);
                            ByteBuffer wire = ByteBuffer.allocate(length);
                            int header = 0xffe30000 | version << 19 | (k + 1) << 12 | j << 10 | (mono ? 192 : 0);
                            wire.putInt(0, header | pad << 9);
                            wire.position(info);
                            wire.putInt(0x496e666f).putInt(7).putInt(8).putInt(length);
                            for (int i = 0; i < 8; i++) {
                                int offset = (int)(i * bytes);
                                int size = (int)((i + 1) * bytes) - offset;
                                wire.putInt(frame + offset, header | (size - (int)bytes) << 9);
                            }
                            assertEquals(frame < info + 116 ? 0 : frame, payloadOffset(wire.array(), length));
                            assertEquals(0, payloadOffset(Arrays.copyOf(wire.array(), frame - 1), length));
                        }
                    }
                }
            }
        }
    }

    @Test public void highId3LengthBitsMustNotExposeAnEmbeddedFalseSync() {
        byte[] raw = track(8);
        raw[6] = 1;
        assertEquals(0, payloadOffset(raw, raw.length));
        byte[] noTag = Arrays.copyOfRange(raw, FIRST, raw.length);
        ByteBuffer.wrap(noTag).putInt(0, 0xfff304c0);
        assertEquals(0, payloadOffset(noTag, 0));
        byte[] tiny = new byte[9];
        assertEquals(0, payloadOffset(tiny, 9));
    }

    @Test public void readAtUsesTheFullBlockEvenOnAnUncachedShortRead() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            assertEquals(1, audio.readAt(75000, new byte[1], 0, 1));
            assertEquals(262144, server.requested);
            int from = 550000;
            assertEquals(1, audio.readFrames(from, new byte[1], 0, 1));
            assertEquals(40960, server.requested);
            assertEquals(1, audio.readFrames(from + 40960, new byte[1], 0, 1));
            assertEquals(262144, server.requested);
        }
    }

    @Test public void mpegOneCanEndTheTrimTagAtTheVeryLastByteOfTheInfoFrame() {
        // 64 kbps at 48 kHz has a 192-byte frame. For stereo with the
        // optional quality word the encoder tag occupies bytes 156..191.
        ByteBuffer b = ByteBuffer.allocate(192 * 9);
        for (int i = 0; i < 9; i++) b.putInt(192 * i, 0xfffb5400);
        b.position(36);
        b.putInt(0x496e666f).putInt(15).putInt(8).putInt(b.capacity());
        b.putInt(156, 0x4c414d45).putInt(176, 123 << 12 | 53);
        VotCbrAudio.Layout layout = VotCbrAudio.parse(b.array(), b.capacity());
        assertEquals(192, layout.offset);
        assertEquals(123, layout.delay);
        assertEquals(53, layout.padding);
    }

    @Test public void declaredBytesCannotBeLessThanThePrefixOrUseAReservedMpegVersion() {
        byte[] raw = track(8);
        assertEquals(0, payloadOffset(Arrays.copyOf(raw, raw.length + 1), raw.length));
        for (int i = FIRST; i < raw.length; i += FRAME) raw[i + 1] = (byte) 0xe3;
        assertEquals(0, payloadOffset(raw, raw.length));
    }

    @Test public void localParsingIsBoundedByTheSamePrefixAsRemoteStreaming() throws IOException {
        int first = 65537 - 9 * FRAME;
        byte[] raw = track(8);
        byte[] wire = new byte[65537];
        ByteBuffer.wrap(wire).putInt(0x49443304);
        for (int i = 0; i < 4; i++) wire[9-i] = (byte)(((first-10) >>> (i*7)) & 127);
        System.arraycopy(raw,FIRST,wire,first,raw.length-FIRST);
        assertEquals(first + FRAME, payloadOffset(wire,wire.length));
        java.nio.file.Path p = Files.createTempFile("vot-bounded-prefix", ".mp3");
        try {
            Files.write(p,wire);
            assertEquals(0,VotCbrAudio.parse(p.toFile()).offset);
        } finally {
            Files.deleteIfExists(p);
        }
    }

    @Test public void capTheFirstLargeSeekEvenWhenTheDecoderWantsOneExtraByte() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            byte[] data = new byte[262145];
            assertEquals(data.length, audio.readFrames(150000,data,0,data.length));
            assertEquals(2,audio.rangeLoads());
            assertArrayEquals(Arrays.copyOfRange(server.data,AUDIO+150000,AUDIO+150000+data.length),data);
        }
    }

    @Test public void aChangedTotalCannotPassAsTheLastByteOfTheOriginalFile() throws IOException {
        Ranges server = new Ranges();
        try (VotCbrAudio audio = new VotCbrAudio(server)) {
            assertTrue(audio.prepare());
            server.override = "bytes 200000-240959/" + (server.data.length+1);
            server.onRead = () -> fail("Changed total reached the body");
            assertThrows(IOException.class, () -> audio.readFrames(200000-AUDIO,new byte[1],0,1));
        }
    }


    @Test public void aTruncatedFirstFrameCannotExposeTheInfoFields() {
        byte[] raw = track(8);
        for (int n = FIRST + 4; n <= AUDIO; n++)
            assertEquals(0, payloadOffset(Arrays.copyOf(raw,n),raw.length));
    }
}
