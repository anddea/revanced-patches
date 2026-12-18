/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.nio.ByteBuffer;
import java.util.BitSet;

/** Mono speech in one-second windows. The sink's PTS is the only clock. */
final class SpeechPcm {
    static final int RATE = 24000;
    final long second;
    final boolean synthesized;
    final short[] samples = new short[RATE];
    final boolean[] spoken = new boolean[RATE];
    private byte[] recovery;
    private BitSet pause;
    private BitSet compressed;
    PreparedSpeech ending;

    // Track changes across the synthesis, alignment and opening stages.
    // A second pass over the same samples could exceed the overall limit.
    void markCompressed(int begin, int end) {
        if (compressed == null) compressed = new BitSet();
        compressed.set(begin, end);
    }

    boolean compressed(int begin, int end) {
        if (compressed == null || begin >= end) return false;
        int at = compressed.nextSetBit(begin);
        return at >= 0 && at < end;
    }

    void reservePause(int from, int until) {
        if (pause == null) pause = new BitSet(1000);
        pause.set(from, until);
    }

    boolean reserved(int ms) {
        return pause != null && pause.get(ms);
    }

    SpeechPcm(long second) {
        this(second, false);
    }

    SpeechPcm(long second, boolean synthesized) {
        this.second = second;
        this.synthesized = synthesized;
    }

    void clearRecovery(int sample) {
        if (recovery != null) recovery[sample / 24] = 0;
    }

    SpeechPcm copy() {
        SpeechPcm copy = new SpeechPcm(second, synthesized);
        copy.ending = ending;
        System.arraycopy(samples, 0, copy.samples, 0, RATE);
        System.arraycopy(spoken, 0, copy.spoken, 0, RATE);
        if (recovery != null) copy.recovery = recovery.clone();
        if (pause != null) copy.pause = (BitSet) pause.clone();
        if (compressed != null) copy.compressed = (BitSet) compressed.clone();
        return copy;
    }

    SpeechPcm recoverOpening(int from, int to) {
        if (second != 0 || from < 0 || to <= from || to > 504) return this;
        int first = java.util.stream.IntStream.range(from, to)
                .filter(i -> spoken[i] && samples[i] != 0).findFirst().orElse(to);
        if (first == to) return this;

        // Prefer an exact pause. Never move a later phrase to make room.
        int gap = to - first;
        int limit = to + RATE / 8;
        // Keep the first packet hole out of an already fitted word.
        // Look for exact silence in the rest of this block before giving up.
        boolean fixedRate = compressed(first, limit);
        if (fixedRate) limit = RATE;
        int end = first;
        int quiet = 0;
        for (int i = first; i < limit; i++) {
            if (spoken[i] && samples[i] != 0) {
                quiet = 0;
                end = i + 1;
            } else if (++quiet >= gap) break;
        }
        if (quiet < gap) end = limit;
        int budget = Math.min(end - first, limit - to);
        if (fixedRate && budget < end - first) return recoverFittedOpening(first, to);
        short[] voice = new short[end - first];
        java.util.stream.IntStream.range(first, end).filter(i -> spoken[i])
                .forEach(i -> voice[i - first] = samples[i]);
        short[] fitted = fit(voice, budget);
        SpeechPcm adjusted = copy();
        if (fixedRate || budget < voice.length) adjusted.markCompressed(to, to + fitted.length);
        System.arraycopy(fitted, 0, adjusted.samples, to, fitted.length);
        java.util.Arrays.fill(adjusted.spoken, to, to + fitted.length, true);
        return adjusted;
    }

    // An Opus pre-skip may hide the beginning of a word which has
    // already been fitted. Move that prefix intact. Repay the gap
    // only within a continuous, uncompressed span of speech.
    private SpeechPcm recoverFittedOpening(int first, int to) {
        int gap = to - first;
        int window = RATE / 8;
        int natural = first;
        int zeros = 0;
        for (int i = first; i < RATE; i++) {
            if (!spoken[i] || reserved(i / 24)) return this;
            zeros = samples[i] == 0 ? zeros + 1 : 0;
            if (zeros >= RATE / 1000) return this;
            if (compressed.get(i)) natural = i + 1;
            int stop = i + 1;
            if (stop - natural < window + gap) continue;
            short[] fitted = fit(java.util.Arrays.copyOfRange(samples, natural, stop), window);
            SpeechPcm adjusted = copy();
            System.arraycopy(samples, first, adjusted.samples, to, natural - first);
            System.arraycopy(fitted, 0, adjusted.samples, natural + gap, window);
            adjusted.markCompressed(to, stop);
            return adjusted;
        }
        return this;
    }

    // Absolute reads and writes preserve the caller's position, limit and mark.
    // Linear interpolation also covers 44.1 kHz and buffers crossing a second.
    void mix(ByteBuffer pcm, long us, int rate, int channels, SpeechPcm next,
             float originalGain, float speechGain) {
        long position = us * RATE - second * RATE * 1000000L;
        for (int i = 0, p = pcm.position(); p < pcm.limit(); i++) {
            long scaled = position + (long) i * RATE * 1000000L / rate;
            int index = (int) (scaled / 1000000);
            SpeechPcm block = index < RATE ? this : next;
            if (index >= RATE) index -= RATE;
            if (!block.spoken[index]) {
                p += 2 * channels;
                continue;
            }
            float start = block.samples[index];
            float end = index + 1 < RATE ? block.samples[index + 1]
                    : next == null ? start : next.samples[0];
            float voice = (start + (end - start) * (scaled % 1000000) / 1000000f) * speechGain;
            float gain = originalGain;
            if (block.recovery != null && gain > 0 && gain < 1) {
                gain += (1 - gain) * (block.recovery[index / 24] / 100f);
            }
            for (int c = 0; c < channels; c++, p += 2) {
                int value = Math.round(pcm.getShort(p) * gain + voice);
                pcm.putShort(p, (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value)));
            }
        }
    }

    // A synthesized sentence can include a long near-silent pause with
    // low-level dither. Ease off ducking without deleting any voice samples.
    // Include both sides of the block so a seek produces the same ramp.
    void recoverDuringPauses(short[] clip, long offset) {
        final int minimum = RATE * 3 / 10;
        int start = (int) Math.max(0, -offset - minimum);
        int end = (int) Math.min(clip.length, RATE - offset + minimum);
        int first = start;
        long energy = 0;
        for (int i = start; i <= end; i++) {
            if (i < end && Math.abs((int) clip[i]) <= 32) {
                energy += clip[i] * clip[i];
                continue;
            }
            if (i - first >= minimum && energy <= (i - first) * 100L) {
                ramp((int) (offset + first), (int) (offset + i));
            }
            first = i + 1;
            energy = 0;
        }
    }

    private void ramp(int begin, int finish) {
        if (finish <= 0 || begin >= RATE) return;
        if (recovery == null) recovery = new byte[1000];
        // Protect consonants for 40 ms, then ramp over 100 ms.
        for (int j = Math.max(0, (begin + 23) / 24); j < Math.min(1000, finish / 24); j++) {
            int distance = Math.min(j * 24 - begin, finish - (j + 1) * 24) / 24;
            recovery[j] = (byte) Math.min(100, Math.max(0, distance - 40));
        }
    }

    /** Use the natural duration whenever it fits. Never move an earlier deadline. */
    static long earliestStart(long previousEnd, long start, long end, long duration) {
        if (duration <= 0 || start >= end || previousEnd < 0 || previousEnd >= start) return start;
        return Math.max(previousEnd, Math.min(start, end - duration));
    }

    // Keep 60 ms on either side of a digital pause. A single nonzero
    // sample, however quiet, separates runs. Leave both endpoints intact.
    static short[] compactPause(short[] input, int need) {
        final int side = 60 * 24;
        short[] output = null;
        int from = 0, written = 0;
        for (int i = 0; i < input.length && need > 0; ) {
            if (input[i] != 0) {
                i++;
                continue;
            }
            int begin = i;
            while (i < input.length && input[i] == 0) i++;
            if (begin == 0 || i == input.length) continue;
            int remove = Math.min(need, i - begin - 2 * side);
            if (remove <= 0) continue;
            if (output == null) output = new short[input.length];
            int keep = begin + side - from;
            System.arraycopy(input, from, output, written, keep);
            from += keep + remove;
            written += keep;
            need -= remove;
        }
        if (output == null) return input;
        System.arraycopy(input, from, output, written, input.length - from);
        return java.util.Arrays.copyOf(output, written + input.length - from);
    }

    // Keep trailing silence out of the duration budget. Only the last phrase
    // must change if its last sample would fall beyond the video boundary.
    static short[] finish(short[] input, int deadline, OriginalAudio original, long baseMs) {
        return finish(input, deadline, original, baseMs, null);
    }

    static short[] finish(short[] input, int deadline, OriginalAudio original, long baseMs, SpeechPcm[] blocks) {
        if (deadline <= 0 || deadline >= input.length) return input;
        int end = java.util.stream.IntStream.range(deadline, input.length)
                .filter(i -> input[i] != 0).max().orElse(-1) + 1;
        if (end == 0) return input;
        int start = 0, gap = 0;
        // A quiet interval can straddle the deadline. Take only the missing
        // time from exact silence and keep every earlier phrase unchanged.
        for (int i = end - 1; i >= 0; i--) {
            if (input[i] != 0) {
                gap = 0;
                continue;
            }
            gap++;
            if (i < deadline && gap >= RATE / 10) {
                start = i + gap;
                break;
            }
        }
        int lead = Math.max((end - start) / 2 - (deadline - start) / 2,
                minimumLength(end - start) - (deadline - start));
        int earliest = Math.max(0, start - lead);
        int dest = java.util.stream.IntStream.range(earliest, start)
                .filter(i -> input[i] != 0).max().orElse(earliest - 1) + 1;
        if (dest < start) {
            long quiet = original.silentFrom(baseMs + dest / 24, baseMs + (start + 23L) / 24);
            dest = Math.max(dest, (int) Math.min(start, (quiet - baseMs) * 24));
        }
        if (dest >= deadline) throw new IllegalArgumentException("No remaining presentation time");
        int budget = deadline - dest;
        short[] phrase = java.util.Arrays.copyOfRange(input, start, end);
        short[] fitted = fitDeadline(phrase, budget, (start - dest) + (deadline - start) / 2);
        if (blocks != null && dest < start) {
            long firstSample = baseMs * 24 + dest;
            long authored = baseMs * 24 + start;
            PreparedSpeech.Cue cue = new PreparedSpeech.Cue(authored, baseMs * 24 + deadline, phrase);
            PreparedSpeech guard = PreparedSpeech.ending(cue, firstSample, fitted);
            for (int i = dest / RATE; i <= (deadline - 1) / RATE; i++) blocks[i].ending = guard;
        }
        if (blocks != null && fitted.length < end - start) {
            for (int block = dest / RATE; block <= (deadline - 1) / RATE; block++) {
                int offset = block * RATE;
                blocks[block].markCompressed(Math.max(0, dest - offset), Math.min(RATE, deadline - offset));
            }
        }
        short[] out = java.util.Arrays.copyOf(input, input.length);
        System.arraycopy(fitted, 0, out, dest, fitted.length);
        java.util.Arrays.fill(out, deadline, out.length, (short) 0);
        return out;
    }

    // Neither the relative level nor the duration of a weak sound proves
    // it is padding. Only zero samples can be removed from either edge.
    static int synthesisStart(short[] input) {
        return java.util.stream.IntStream.range(0, input.length)
                .filter(i -> input[i] != 0).findFirst().orElse(input.length);
    }

    static int trailingPadding(short[] input) {
        return java.util.stream.IntStream.range(0, input.length)
                .filter(i -> input[input.length - i - 1] != 0).findFirst().orElse(input.length);
    }

    static final float MAX_RATE = 1.5f;

    static int minimumLength(int samples) {
        return samples - samples / 3;
    }

    static boolean canFit(int samples, int available) {
        return minimumLength(samples) <= available;
    }

    // A quiet lead can make the whole phrase fit at 1.5x even when the
    // second half alone needs more. Fit each half to its own deadline.
    // Never move the middle earlier to satisfy a per-pass rate limit.
    static short[] fitDeadline(short[] input, int count, int midpoint) {
        if (input.length <= count) return input;
        if (count < 2) throw new IllegalArgumentException("No room for both halves");
        int half = input.length / 2;
        // Neither half may collapse into a single sample. When the
        // midpoint itself lies beyond the media cut, fit uniformly.
        if (count < 4 || midpoint < 2 || midpoint > count - 2) return fitComplete(input, count);
        int split = Math.max(Math.max(2, count - (input.length - half)),
                Math.min(Math.min(count - 2, half), midpoint));
        short[] a = fitComplete(java.util.Arrays.copyOf(input, half), split);
        short[] b = fitComplete(java.util.Arrays.copyOfRange(input, half, input.length), count - split);
        short[] out = java.util.Arrays.copyOf(a, count);
        System.arraycopy(b, 0, out, split, b.length);
        return out;
    }

    private static short[] fitComplete(short[] input, int length) {
        while (!canFit(input.length, length)) {
            int next = minimumLength(input.length);
            if (next >= input.length) throw new IllegalArgumentException("No room for speech");
            input = fit(input, next);
        }
        return fit(input, length);
    }

    // Pin the natural midpoint to the source midpoint when both halves
    // can reach it without stretching or exceeding 3/2. Keep adjacent
    // samples on either side of the join, even inside a consonant.
    static short[] fitAtMidpoint(short[] input, int count, int midpoint) {
        if (input.length <= count) return input;
        int left = input.length / 2, right = input.length - left;
        int low = Math.max(minimumLength(left), count - right);
        int high = Math.min(left, count - minimumLength(right));
        if (low > high) return fit(input, count);
        int split = Math.max(low, Math.min(high, midpoint));
        short[] a = fit(java.util.Arrays.copyOf(input, left), split);
        short[] b = fit(java.util.Arrays.copyOfRange(input, left, input.length), count - split);
        short[] out = java.util.Arrays.copyOf(a, count);
        System.arraycopy(b, 0, out, split, b.length);
        return out;
    }

    // Pitch-preserving overlap-add. Match each splice to the existing waveform
    // near its absolute source position so that local phase choices never drift.
    static short[] fit(short[] input, int count) {
        if (count >= input.length) return input;
        if (!canFit(input.length, count))
            throw new IllegalArgumentException("Speech rate above 1.5x");
        int hop = Math.min(RATE / 80, count / 3);
        int removed = input.length - count;
        // At a splice the first incoming sample has zero weight. Keep
        // at least one shared sample and leave enough hops for the tail.
        while (hop >= 16 && ((count - 1) / hop - 1) * (hop - 1) < removed) hop--;
        short[] out = new short[count];
        if (hop < 16) {
            // The interval is shorter than a useful pitch period. Keep
            // both endpoints and include every interior sample once.
            out[0] = input[0];
            out[count - 1] = input[input.length - 1];
            int at = 1;
            for (int i = 1; i < count - 1; i++) {
                int until = 1 + i * (input.length - 2) / (count - 2);
                int sum = 0, n = until - at;
                while (at < until) sum += input[at++];
                out[i] = (short) (sum == 0 ? 0 : sum > 0 ? (sum + n - 1) / n : (sum - n + 1) / n);
            }
            return out;
        }
        int skipped = 0;
        System.arraycopy(input, 0, out, 0, hop * 2);
        for (int pos = hop; pos + hop < count; pos += hop) {
            int len = Math.min(2 * hop, count - pos);
            int center = (int) ((long) pos * (input.length - len) / (count - len));
            int remaining = (count - 1 - pos) / hop - 1;
            int low = pos + Math.max(skipped, removed - remaining * (hop - 1));
            int high = pos + Math.min(removed, skipped + hop - 1);
            center = Math.max(low, Math.min(high, center));
            int best = center;
            double score = -Double.MAX_VALUE;
            for (int src = Math.max(low, center - hop / 2);
                 src <= Math.min(high, center + hop / 2); src++) {
                double dot = 0, energy = 1;
                for (int j = 0; j < hop; j += 4) {
                    double v = input[src + j];
                    energy += v * v;
                    dot += out[pos + j] * v;
                }
                double quality = dot / Math.sqrt(energy);
                if (quality > score) {
                    score = quality;
                    best = src;
                }
            }
            skipped = best - pos;
            for (int j = 0; j < hop; j++) {
                int mix = out[pos + j] * (hop - j) + input[best + j] * j;
                int sample = mix / hop;
                out[pos + j] = (short) (sample == 0 ? Integer.signum(mix) : sample);
            }
            System.arraycopy(input, best + hop, out, pos + hop, len - hop);
        }
        return out;
    }
}
