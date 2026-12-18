/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3879
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

public class TTSEngineProtocolTest {
    private static void invoke(String method, Class<?>[] types, Object... args) throws Exception {
        Method target = TtsEngine.class.getDeclaredMethod(method, types);
        target.setAccessible(true);
        try {
            target.invoke(TtsEngine.INSTANCE, args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception) throw (Exception) cause;
            throw ex;
        }
    }

    @Test
    public void aTurnIncludesTimeWaitingForTheSocketAndEveryPreviousRead() throws Exception {
        assertEquals(5000, TtsEngine.timeoutMs(0, 5000));
        assertEquals(8000, TtsEngine.timeoutMs(5_000_000_000L, 8000));
        assertEquals(7999, TtsEngine.timeoutMs(5_001_000_000L, 8000));
        assertEquals(2500, TtsEngine.timeoutMs(10_500_000_000L, 5000));
        assertEquals(1, TtsEngine.timeoutMs(12_999_999_999L, 8000));
        for (long elapsed : new long[] {13_000_000_000L, 15_500_000_000L}) {
            assertThrows(java.net.SocketTimeoutException.class, () -> TtsEngine.timeoutMs(elapsed, 8000));
        }
    }

    @Test
    public void synthesisUsesTheSameTokenAndVersionAsVoiceDiscovery() {
        long now = 1_800_000_000_000L;
        String client = EdgeTtsConfig.TRUSTED_CLIENT_TOKEN;
        String path = TtsEngine.synthesisPath(now, "test-connection");
        assertTrue(path.startsWith("/consumer/speech/synthesize/readaloud/edge/v1?"));
        assertTrue(path.contains("?TrustedClientToken=" + client + "&"));
        assertTrue(path.contains("&ConnectionId=test-connection&"));
        assertTrue(path.contains("&Sec-MS-GEC=" + EdgeTtsV2Token.generate(now, client) + "&"));
        assertTrue(path.endsWith("&Sec-MS-GEC-Version=" + EdgeTtsConfig.SEC_MS_GEC_VERSION));
    }

    @Test
    public void acceptsValidUpgradeOnly() throws Exception {
        String valid = "HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\n\r\n";
        invoke("readHttpUpgrade", new Class<?>[]{java.io.InputStream.class},
                new ByteArrayInputStream(valid.getBytes(StandardCharsets.US_ASCII)));

        String rejected = "HTTP/1.1 403 Forbidden\r\nX-Error: 101\r\n\r\n";
        assertThrows(IOException.class, () -> invoke("readHttpUpgrade",
                new Class<?>[]{java.io.InputStream.class},
                new ByteArrayInputStream(rejected.getBytes(StandardCharsets.US_ASCII))));
    }

    @Test
    public void collectsAudioUntilTurnEnd() throws Exception {
        byte[] end = "Path:turn.end".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream frames = new ByteArrayOutputStream();
        frames.write(new byte[]{(byte) 0x82, 5, 0, 0, 11, 22, 33});
        frames.write(0x81);
        frames.write(end.length);
        frames.write(end);

        ByteArrayOutputStream audio = new ByteArrayOutputStream();
        invoke("collectAudio", new Class<?>[]{java.io.InputStream.class, ByteArrayOutputStream.class},
                new ByteArrayInputStream(frames.toByteArray()), audio);
        assertArrayEquals(new byte[]{11, 22, 33}, audio.toByteArray());
    }

    @Test
    public void rejectsUnexpectedCloseAndIncompleteStream() {
        Class<?>[] types = {java.io.InputStream.class, ByteArrayOutputStream.class};
        assertThrows(IOException.class, () -> invoke("collectAudio", types,
                new ByteArrayInputStream(new byte[]{(byte) 0x88, 0}), new ByteArrayOutputStream()));
        assertThrows(IOException.class, () -> invoke("collectAudio", types,
                new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()));
    }

    private byte[] collect(int... input) throws Exception {
        ByteArrayOutputStream wire = new ByteArrayOutputStream();
        for (int value : input) wire.write(value);
        byte[] end = "Path:turn.end".getBytes(StandardCharsets.UTF_8);
        wire.write(129);
        wire.write(end.length);
        wire.write(end);
        ByteArrayOutputStream audio = new ByteArrayOutputStream();
        invoke("collectAudio", new Class<?>[]{java.io.InputStream.class, ByteArrayOutputStream.class},
                new ByteArrayInputStream(wire.toByteArray()), audio);
        return audio.toByteArray();
    }

    @Test public void reassemblesHeaderAndLastWordEvenWithInterleavedPing() throws Exception {
        byte[] expected = {42, 43, 44};
        assertArrayEquals(expected, collect(2, 4, 0, 1, 51, 42, 137, 0, 128, 2, 43, 44));
        assertArrayEquals(expected, collect(2, 1, 0, 0, 2, 1, 51, 128, 3, 42, 43, 44));
        assertArrayEquals(expected, collect(130, 4, 0, 1, 51, 42, 130, 5, 0, 1, 51, 43, 44));
    }

    @Test public void rejectsLostFragments() {
        assertThrows(IOException.class, () -> collect(128, 2, 43, 44));
        assertThrows(IOException.class, () -> collect(2, 4, 0, 1, 51, 42));
        assertThrows(IOException.class, () -> collect(130, 3, 0, 2, 42));
    }

    @Test public void neverCacheTruncatedMp3() {
        byte[] bytes = new byte[288];
        for (int i : new int[]{0, 144}) {
            bytes[i] = (byte) 0xff;
            bytes[i + 1] = (byte) 0xf3;
            bytes[i + 2] = 0x64;
        }
        assertTrue(TtsEngine.completeEdgeClip(bytes));
        org.junit.Assert.assertFalse(TtsEngine.completeEdgeClip(new byte[0]));
        org.junit.Assert.assertFalse(TtsEngine.completeEdgeClip(java.util.Arrays.copyOf(bytes, 287)));
        bytes[144] = 0;
        org.junit.Assert.assertFalse(TtsEngine.completeEdgeClip(bytes));
    }
}
