/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import android.media.MediaCodec;
import android.media.MediaFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/** Random access to the verified CBR stream, with MP3 bit-reservoir preroll. */
final class YandexSpeech implements TranslationMixer.Source {
    interface Input {
        int read(long offset, byte[] bytes, int start, int length) throws IOException;
    }

    private final Input input;
    private final long size;
    private final VotCbrAudio.Layout layout;
    private long playable;
    private MediaCodec codec;
    private java.util.function.LongSupplier duration;
    private SpeechPcm[] ending;
    private long endingAt, endingDeadline, endingDuration;
    private long nextWindow = -1;

    YandexSpeech until(java.util.function.LongSupplier duration) {
        this.duration = duration;
        return this;
    }
    private int rate, channels, samples, numerator, header;

    YandexSpeech(Input input, long size) {
        this(input, size, VotCbrAudio.Layout.UNKNOWN);
    }

    YandexSpeech(Input input, long size, VotCbrAudio.Layout layout) {
        this.layout = layout;
        this.input = input;
        this.size = size;
    }

    private final OriginalAudio original = new OriginalAudio();

    @Override public OriginalAudio originalAudio() { return original; }

    @Override public void close() {
        if (codec != null) codec.release();
    }

    private static int word(byte[] bytes, int at) {
        return (bytes[at] & 255) << 24 | (bytes[at + 1] & 255) << 16
                | (bytes[at + 2] & 255) << 8 | (bytes[at + 3] & 255);
    }

    private void open() throws IOException {
        byte[] prefix = new byte[4];
        if (input.read(0, prefix, 0, 4) != 4) throw new IOException("Missing MP3 header");
        header = word(prefix, 0);
        boolean mpeg1 = (header >>> 19 & 3) == 3;
        int index = header >>> 10 & 3;
        if ((header & 0xfff60000) != 0xfff20000 || index == 3) throw new IOException("Not MP3");
        rate = new int[]{44100, 48000, 32000}[index] / (mpeg1 ? 1 : 2);
        channels = (header >>> 6 & 3) == 3 ? 1 : 2;
        samples = mpeg1 ? 1152 : 576;
        int kbps = (mpeg1 ? new int[]{0,32,40,48,56,64,80,96,112,128,160,192,224,256,320,0}
                : new int[]{0,8,16,24,32,40,48,56,64,80,96,112,128,144,160,0})[header >>> 12 & 15];
        if (kbps == 0) throw new IOException("Unknown MP3 bitrate");
        numerator = (mpeg1 ? 144000 : 72000) * kbps;
        long frames = (size * rate + numerator / 2) / numerator;
        playable = layout.playable(frames * samples);
        codec = MediaCodec.createDecoderByType("audio/mpeg");
        codec.configure(MediaFormat.createAudioFormat("audio/mpeg", rate, channels), null, null, 0);
        codec.start();
    }

    @Override public SpeechPcm load(long second) throws IOException {
        if (codec == null) open();
        if (duration != null) {
            long declared = duration.getAsLong();
            long end = original.speechDeadline(declared);
            // A terminal packet may arrive after earlier windows left the
            // worker. Do not recompress a cached group or change its origin.
            if (ending != null && endingDuration == declared) end = endingDeadline;
            long lengthMs = (playable * 1000 + rate - 1) / rate;
            // On continuous playback a decoder cutoff can become known
            // while earlier windows are already in the sink. Only fit the
            // remaining natural samples. A seek has no such continuity.
            boolean late = end < declared && ending == null
                    && second > endingStart(end, lengthMs - end);
            if (late && nextWindow != second) end = declared;
            // Each extra second requires two seconds of unplayed material
            // at 1.5x. Retain the existing bound on MP3 overhang.
            long overhang = lengthMs - end;
            if (end > 0 && overhang > 0 && overhang <= 10000
                    && second >= endingStart(end, overhang) && second < (end + 999) / 1000) {
                if (ending == null || endingDeadline != end) {
                    long first = late && end < declared ? second : endingStart(end, overhang);
                    fitEnding(first, end, lengthMs);
                    endingDuration = declared;
                }
                int slot = (int) (second - endingAt);
                if (slot >= 0 && slot < ending.length) return ending[slot];
            }
        }
        SpeechPcm result = decode(second);
        nextWindow = second + 1;
        return result;
    }

    private static long endingStart(long end, long overhang) {
        return Math.max(0, (end - Math.max(3000, 2 * overhang)) / 1000);
    }

    private void fitEnding(long endingAt, long end, long length) throws IOException {
        int count = (int) ((length + 999) / 1000 - endingAt);
        short[] raw = new short[count * SpeechPcm.RATE];
        SpeechPcm[] chunks = new SpeechPcm[count];
        for (int i = 0; i < count; i++) {
            SpeechPcm chunk = decode(endingAt + i);
            chunks[i] = chunk;
            System.arraycopy(chunk.samples, 0, raw, i * SpeechPcm.RATE, SpeechPcm.RATE);
        }
        short[] fitted = SpeechPcm.finish(raw, (int) ((end - endingAt * 1000) * 24),
                original, endingAt * 1000, chunks);
        if (fitted != raw) {
            for (int i = 0; i < count; i++)
                System.arraycopy(fitted, i * SpeechPcm.RATE, chunks[i].samples, 0, SpeechPcm.RATE);
        }
        // A failed request superseded by a seek must not leave a partial cache.
        this.endingAt = endingAt;
        endingDeadline = end;
        ending = chunks;
    }

    private SpeechPcm decode(long second) throws IOException {
        SpeechPcm output = new SpeechPcm(second);
        long remaining = playable - second * rate;
        if (remaining <= 0) return output;
        // The offset belongs to the whole file, including a random seek.
        // Apply it to the absolute sample address exactly once.
        long target = second * rate + layout.delay;
        long frame = Math.max(0, target / samples - 12);
        long approx = frame * numerator / rate;
        long offset = Math.max(0, approx - 2);
        if (offset >= size) return output;
        byte[] encoded = new byte[(int) Math.min(size - offset, ((rate / samples + 20L) * numerator / rate) + 8)];
        int length = input.read(offset, encoded, 0, encoded.length);
        int pos = 0;
        while (pos + 4 <= length && ((word(encoded, pos) ^ header) & 0xfffefc00) != 0) pos++;
        if (pos + 4 > length || Math.abs(offset + pos - approx) > 2) throw new IOException("CBR offset mismatch");
        codec.flush();
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean eos = false;
        long cursor = frame * samples;
        short[] mono = new short[rate + 1];
        long deadline = System.nanoTime() + 2500000000L;
        while (cursor < target + mono.length) {
            if (System.nanoTime() > deadline || Thread.currentThread().isInterrupted()) throw new IOException("MP3 decode timeout");
            int id = eos ? -1 : codec.dequeueInputBuffer(1000);
            if (id >= 0) {
                int count = 0;
                if (pos + 4 <= length) {
                    int h = word(encoded, pos);
                    if (((h ^ header) & 0xfffefc00) != 0) throw new IOException("MP3 format changed");
                    count = numerator / rate + (h >>> 9 & 1);
                }
                eos = count == 0 || pos + count > length;
                if (!eos) codec.getInputBuffer(id).put(encoded, pos, count);
                codec.queueInputBuffer(id, 0, eos ? 0 : count, frame * samples * 1000000 / rate,
                        eos ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                pos += count;
                frame++;
            }
            id = codec.dequeueOutputBuffer(info, 1000);
            if (id == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                MediaFormat fmt = codec.getOutputFormat();
                if (fmt.getInteger("sample-rate") != rate || fmt.getInteger("channel-count") != channels
                        || (fmt.containsKey("pcm-encoding") && fmt.getInteger("pcm-encoding") != 2))
                    throw new IOException("Unexpected PCM format");
            }
            if (id < 0) continue;
            try {
                if (info.size > 0) {
                    long stamp = (info.presentationTimeUs * rate + 500000) / 1000000;
                    if (cursor <= target && stamp <= target) cursor = stamp;
                    if (Math.abs(stamp - cursor) > 1) throw new IOException("Discontinuous MP3 timestamps");
                    ByteBuffer block = codec.getOutputBuffer(id).order(ByteOrder.LITTLE_ENDIAN);
                    for (int p = info.offset; p < info.offset + info.size; p += 2 * channels, cursor++) {
                        if (cursor < target || cursor >= target + mono.length) continue;
                        int v = block.getShort(p);
                        if (channels == 2) v = (v + block.getShort(p + 2)) / 2;
                        mono[(int) (cursor - target)] = (short) v;
                    }
                }
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
            } finally {
                codec.releaseOutputBuffer(id, false);
            }
        }
        int count = (int) Math.max(0, Math.min(SpeechPcm.RATE,
                Math.min(remaining, cursor - target) * SpeechPcm.RATE / rate));
        for (int i = 0; i < count; i++) {
            int p = i * rate / SpeechPcm.RATE;
            int frac = i * rate % SpeechPcm.RATE;
            output.samples[i] = (short) (mono[p] + (mono[p + 1] - mono[p]) * (long) frac / SpeechPcm.RATE);
        }
        Arrays.fill(output.spoken, 0, count, true);
        return output;
    }
}
