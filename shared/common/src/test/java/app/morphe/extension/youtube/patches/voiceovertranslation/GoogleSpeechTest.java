/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.junit.Test;

public class GoogleSpeechTest {
    private static byte[] wave(int rate, int channels, int bits, short... samples) {
        ByteBuffer b = ByteBuffer.allocate(44 + samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x46464952).putInt(b.capacity() - 8).putInt(0x45564157);
        b.putInt(0x20746d66).putInt(16).putShort((short) 1).putShort((short) channels);
        b.putInt(rate).putInt(rate * channels * 2).putShort((short) (channels * 2)).putShort((short) bits);
        b.putInt(0x61746164).putInt(samples.length * 2);
        for (short sample : samples) b.putShort(sample);
        return b.array();
    }

    @Test public void systemVoicePreservesEndpointsAndChannels() throws Exception {
        short[] mono = {17, -3, 0, -30800};
        assertArrayEquals(mono, GoogleSpeech.wave(wave(24000, 1, 16, mono)));
        assertArrayEquals(new short[]{17, 17, -3, -3, 0, 0, -30800, -30800},
                GoogleSpeech.wave(wave(12000, 1, 16, mono)));
        short[] stereo = {100, -10, -32000, -31000, 31500, 30500};
        assertArrayEquals(new short[]{45, -31500, 31000},
                GoogleSpeech.wave(wave(24000, 2, 16, stereo)));
    }

    @Test public void rejectTruncatedOrUnsupportedSystemVoice() {
        byte[] pcm = wave(24000, 1, 16, (short) 12);
        assertThrows(IOException.class, () -> GoogleSpeech.wave(Arrays.copyOf(pcm, pcm.length - 1)));
        assertThrows(IOException.class, () -> GoogleSpeech.wave(wave(24000, 1, 8)));
        assertThrows(IOException.class, () -> GoogleSpeech.wave(wave(24000, 3, 16)));
        assertThrows(IOException.class, () -> GoogleSpeech.wave(wave(0, 1, 16)));
    }

    @Test public void resamplingAcceptsTheBoundaryRatesAndPaddedMetadata() throws Exception {
        assertArrayEquals(new short[]{9, 9, 9, -7, -7, -7},
                GoogleSpeech.wave(wave(8000, 1, 16, (short) 9, (short) -7)));
        short[] data = {8, 6, 4, 2, -2, -4, -6, -8};
        assertArrayEquals(new short[]{8, -2}, GoogleSpeech.wave(wave(96000, 1, 16, data)));
        byte[] pcm = wave(24000, 1, 16, data);
        ByteBuffer extended = ByteBuffer.allocate(pcm.length + 10).order(ByteOrder.LITTLE_ENDIAN);
        extended.put(pcm, 0, 36).putInt(0x4b4e554a).putInt(1).put((byte) 99).put((byte) 0)
                .put(pcm, 36, pcm.length - 36).putInt(4, extended.capacity() - 8);
        assertArrayEquals(data, GoogleSpeech.wave(extended.array()));
        assertArrayEquals(new short[0], GoogleSpeech.wave(wave(24000, 1, 16)));
    }

    @Test public void invalidHeadersMustNeverBecomeVoiceData() {
        for (int[] field : new int[][]{{0, 0}, {8, 0}, {12, 0}, {16, 15}, {16, -1},
                {20, 65539}, {24, 7999}, {24, 96001}, {36, 0}, {40, -1}, {40, 3}}) {
            byte[] pcm = wave(24000, 1, 16, (short) 10);
            ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).putInt(field[0], field[1]);
            assertThrows(IOException.class, () -> GoogleSpeech.wave(pcm));
        }
        assertThrows(IOException.class, () -> GoogleSpeech.wave(new byte[0]));
        assertThrows(IOException.class, () -> GoogleSpeech.wave(wave(8000, 1, 16, new short[960001])));
    }

    @Test public void neverTruncateTheLastPartialStereoFrame() {
        assertThrows(IOException.class, () -> GoogleSpeech.wave(wave(24000, 2, 16, (short) 30)));
        byte[] odd = wave(24000, 1, 16, (short) 12);
        ByteBuffer.wrap(odd).order(ByteOrder.LITTLE_ENDIAN).putInt(40, 1);
        assertThrows(IOException.class, () -> GoogleSpeech.wave(odd));
    }
}
