/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;
import java.util.LinkedHashMap;

/** A session-local map of verified quiet in the original, before any gain is applied. */
final class OriginalAudio {
    // Both channels must be close to the noise floor. A brief transient on
    // either channel vetoes an otherwise low mean square level.
    private static final int PEAK = 96;
    private static final int RMS = 32;
    private static final int PAGE = 1000;
    private static final int MAX_PAGES = 600;
    static final short UNKNOWN = 0, QUIET = 1, LOW = 2, TRANSIENT = 3, ACTIVE = 4;
    static final short STRONG = 64;
    static final int CORE = 128;

    // Independent evidence of an onset over a stereo background. These
    // bits never authorize borrowing time or change either channel's veto.
    static final int CENTER = 1 << 11, SIDE_ONLY = 1 << 12;

    // A correlated rise below the normal center threshold is only
    // onset evidence. Keep it out of the activity and pause masks.
    private static final int FAINT = 1 << 13;
    private static final int SILENT = 1 << 14;
    private static final int FLAGS = SILENT | FAINT;
    private static final class Page {
        final BitSet silent = new BitSet(PAGE);
        final BitSet faint = new BitSet(PAGE);
        final BitSet quiet = new BitSet(PAGE);
        final BitSet bounded = new BitSet(PAGE);
        final short[] level = new short[PAGE];
    }

    private final LinkedHashMap<Long, Page> pages = new LinkedHashMap<>(16, .75f, true);

    // Only decoder activity, never a copy of the user's audio. The weak
    // buffer identity ties an observation to the sink that actually plays it.
    private record Packet(WeakReference<ByteBuffer> data, int position, long ms, short[] activity) {
        long end() {
            return ms + activity.length;
        }

        boolean matches(ByteBuffer input) {
            return data.get() == input && position == input.position()
                    && input.remaining() == activity.length * 48 * 4
                    && input.order() == ByteOrder.LITTLE_ENDIAN;
        }
    }
    private final ArrayDeque<Packet> queue = new ArrayDeque<>();
    private WeakReference<Object> decoder = new WeakReference<>(null);
    private long previewFrom, previewEnd;

    synchronized void decoded(Object owner, ByteBuffer pcm, long us, boolean reset) {
        if (reset || owner == null || decoder.get() != owner) envelope.clear();
        if (owner != null) envelope.append(pcm, us);
        decoderEnd = 0;
        // A short last buffer still contains audio. If its exact duration
        // cannot be represented, never report the previous buffer as EOS.
        boolean unsupported = owner == null || pcm == null || us < 0 || us % 1000 != 0
                || pcm.remaining() == 0 || pcm.remaining() > 3840 || pcm.remaining() % (48 * 4) != 0
                || pcm.order() != ByteOrder.LITTLE_ENDIAN;
        Packet previous = queue.peekLast();
        if (unsupported || reset || decoder.get() != owner
                || (previous != null && (previous.activity.length != 20 || previous.end() != us / 1000))) {
            discardPreview();
            queue.clear();
            decoder = new WeakReference<>(owner);
        }
        if (unsupported) return;
        short[] levels = new short[pcm.remaining() / (48 * 4)];
        for (int i = 0; i < levels.length; i++) levels[i] = classify(pcm, 4, i * 48, (i + 1) * 48);
        if (queue.size() >= 104) queue.removeFirst();
        queue.addLast(new Packet(new WeakReference<>(pcm), pcm.position(), us / 1000, levels));
    }

    // The caller has exclusive access to the unpublished staging queue.
    // Only move unconfirmed packets. Never inherit a previous quiet map.
    synchronized void takeOpening(OriginalAudio staged) {
        if (!queue.isEmpty() || decoder.get() != null || !pages.isEmpty()) return;
        envelope = staged.envelope;
        staged.envelope = new Envelope();
        decoder = staged.decoder;
        queue.addAll(staged.queue);
        decoderEnd = staged.decoderEnd;
    }

    private void discardPreview() {
        if (previewFrom >= previewEnd) {
            previewFrom = previewEnd = 0;
            return;
        }
        java.util.stream.LongStream.rangeClosed(previewFrom / PAGE, (previewEnd - 1) / PAGE).forEach(number -> {
            Page p = pages.get(number);
            if (p == null) return;
            int start = (int) Math.max(0, previewFrom - number * PAGE);
            int stop = (int) Math.min(PAGE, previewEnd - number * PAGE);
            Arrays.fill(p.level, start, stop, UNKNOWN);
            p.quiet.clear(start, stop);
            p.silent.clear(start, stop);
        });
        previewFrom = previewEnd = 0;
    }

    private Page page(long number) {
        Page p = pages.get(number);
        if (p == null) {
            if (pages.size() >= MAX_PAGES) pages.remove(pages.keySet().iterator().next());
            pages.put(number, p = new Page());
        }
        return p;
    }

    // Before the first write there may be no AudioTrack. Only infer a
    // duration if the decoder has already supplied the next timestamp.
    synchronized boolean isTwentyMsPacket(ByteBuffer input, long us) {
        if (input.remaining() != 3840 || us % 1000 != 0) return false;
        for (Packet packet : queue) {
            if (packet.ms < us / 1000) continue;
            return packet.ms == us / 1000 && packet.matches(input) && packet != queue.getLast();
        }
        return false;
    }

    private void confirm(ByteBuffer input, long us, int rate, int channels) {
        long ms = us / 1000;
        if (!queue.isEmpty() && queue.getFirst().ms < ms) queue.removeIf(p -> p.ms < ms);
        if (rate != 48000 || channels != 2 || us % 1000 != 0 || queue.isEmpty()
                || queue.getFirst().ms != ms || !queue.getFirst().matches(input)) {
            discardPreview();
            return;
        }
        if (previewFrom != ms) discardPreview();
        previewFrom = queue.removeFirst().end();
        previewEnd = Math.max(previewEnd, previewFrom);
        for (Packet packet : queue) {
            // Short decoder buffers can also come from a fragmented
            // stream. Only preview one after the decoder signals EOS.
            if (packet.activity.length != 20 && decoderEnd == 0) break;
            if (packet.ms < previewEnd) continue;
            if (packet.ms != previewEnd) break;
            Page p = page(packet.ms / PAGE);
            for (int i = 0; i < packet.activity.length; i++, previewEnd++) {
                int index = (int) (previewEnd % PAGE);
                if (index == 0 && i > 0) p = page(previewEnd / PAGE);
                short value = packet.activity[i];
                p.faint.set(index, (value & FAINT) != 0);
                p.level[index] = (short) (value & ~FLAGS);
                p.silent.set(index, (value & SILENT) != 0);
                p.quiet.set(index, (value & ~FLAGS) == QUIET);
                p.bounded.clear(index);
            }
        }
    }

    // The sink may split a millisecond between several writes. Retain at
    // most 47 stereo frames, only across consecutive 48 kHz timestamps.
    private final ByteBuffer partial = ByteBuffer.allocate(48 * 4).order(ByteOrder.LITTLE_ENDIAN);
    private long partialMs;

    // Analyze complete milliseconds only. Reuse the renderer buffer by absolute
    // index. Never average channels before taking the peak or measuring power.
    synchronized void observe(ByteBuffer input, long us, int rate, int channels) {
        envelope.confirm(input, us, rate, channels);
        confirm(input, us, rate, channels);
        int stride = 2 * channels;
        int frames = input.remaining() / stride;
        boolean stereo = rate == 48000 && stride == 4 && frames > 0
                && input.remaining() % 4 == 0 && input.order() == ByteOrder.LITTLE_ENDIAN;
        if (stereo && partial.position() != 0
                && Math.abs((us - partialMs * 1000) * 48 - partial.position() / 4 * 1000L) < 48) {
            int bytes = Math.min(partial.remaining(), input.remaining());
            partial.put(input.duplicate().limit(input.position() + bytes));
            if (partial.hasRemaining()) {
                checkFragment(partialMs, input, stride, us, rate, 0, frames);
                return;
            }
            partial.flip();
            store(partialMs, partial, 4, 0, 48);
            input = input.duplicate().position(input.position() + bytes).order(ByteOrder.LITTLE_ENDIAN);
            us = (partialMs + 1) * 1000;
            frames -= bytes / 4;
        }
        partial.clear();
        long first = (us + 999) / 1000;
        long end = (us + frames * 1000000L / rate) / 1000;
        // A partial replay can contradict an earlier full observation.
        // Include a frame straddling either boundary in both checks.
        if (frames != 0 && us % 1000 != 0) {
            int prefix = (int) (((first * 1000 - us) * rate + 999999) / 1000000);
            checkFragment(us / 1000, input, stride, us, rate, 0, Math.min(frames, prefix));
        }
        int tail = (int) Math.max(0, (end * 1000 - us) * rate / 1000000);
        if (tail < frames) checkFragment(end, input, stride, us, rate, tail, frames);
        if (stereo && us % 1000 == 0 && tail < frames) {
            partialMs = end;
            partial.put(input.duplicate().position(input.position() + tail * stride));
        }
        for (long ms = first; ms < end; ms++) {
            int a = (int) ((rate * (ms * 1000 - us)) / 1000000);
            int b = (int) ((rate * (ms * 1000 + 1000 - us) + 999999) / 1000000);
            store(ms, input, stride, a, b);
        }
    }

    private void store(long ms, ByteBuffer input, int stride, int a, int b) {
        Page flags = page(ms / PAGE);
        int index = (int) (ms % PAGE);
        short value = b <= input.remaining() / stride ? classify(input, stride, a, b) : UNKNOWN;
        flags.faint.set(index, (value & FAINT) != 0);
        flags.level[index] = (short) (value & ~FLAGS);
        flags.silent.set(index, (value & SILENT) != 0);
        flags.quiet.set(index, (value & ~FLAGS) == QUIET);
        flags.bounded.set(index, (value & ~FLAGS) == QUIET && within(input, stride, a, b, RMS));
    }

    private static boolean within(ByteBuffer input, int stride, int first, int end, int bound) {
        int offset = input.position();
        for (int i = first * stride / 2; i < end * stride / 2; i++) {
            if (Math.abs(input.getShort(offset + 2 * i)) > bound) return false;
        }
        return true;
    }

    private static boolean overlapsActivity(short level, long from, long to, int rate) {
        for (int part = 0; part < 4; part++) {
            if ((level & (ACTIVE << part)) == 0) continue;
            if (from < (part + 1) * 250L * rate && to > part * 250L * rate) return true;
        }
        return false;
    }

    // Replacing part of a quiet bin with zeros cannot raise its energy.
    // Otherwise require both old and new samples to be individually quiet.
    private void checkFragment(long ms, ByteBuffer input, int stride, long us, int rate, int first, int end) {
        Page page = pages.get(ms / PAGE);
        if (page == null) return;
        int index = (int) (ms % PAGE);
        if (page.silent.get(index) && !within(input, stride, first, end, 0)) page.silent.clear(index);
        if (page.quiet.get(index)) {
            int bound = page.bounded.get(index) ? RMS : 0;
            if (within(input, stride, first, end, bound)) return;
        } else {
            short previous = page.level[index];
            // Only reconsider activity in quarters the new audio touches.
            // A prefix cannot contradict a later attack. Do not divide a
            // fragment into quarters unless it has at least four frames.
            long offset = (us - ms * 1000) * rate;
            if (previous >= ACTIVE && !overlapsActivity(previous, offset + first * 1000000L,
                    offset + end * 1000000L, rate)) return;
            if (end - first >= 4 && classify(input, stride, first, end)
                    == (previous | (page.faint.get(index) ? FAINT : 0))) return;
        }
        page.level[index] = UNKNOWN;
        page.quiet.clear(index);
    }

    private static short classify(ByteBuffer input, int stride, int a, int b) {
        // Quarter-millisecond activity bins distinguish a soft release
        // from isolated clicks. The quiet veto still spans both channels.
        int mask = 0;
        long left = 0, right = 0, cross = 0, adjacent = 0;
        int previous = 0;
        boolean peak = false;
        for (int part = 0; part < 4; part++) {
            int begin = a + (b - a) * part / 4;
            int end = a + (b - a) * (part + 1) / 4;
            long l = 0, r = 0;
            for (int i = begin; i < end; i++) {
                int pos = input.position() + i * stride;
                int x = input.getShort(pos);
                int y = stride == 4 ? input.getShort(pos + 2) : x;
                if (Math.abs(x) > PEAK || Math.abs(y) > PEAK) peak = true;
                cross += x * y;
                adjacent += (long) previous * (x + y);
                previous = x + y;
                l += x * x;
                r += y * y;
            }
            left += l;
            right += r;
            if (Math.max(l, r) >= 10000L * (end - begin)) mask |= ACTIVE << part;
            if (Math.max(l, r) >= 25600L * (end - begin)) mask |= CORE << part;
            if (Math.max(l, r) >= 90000L * (end - begin)) mask |= STRONG;
        }
        if (left == 0 && right == 0 && b > a) return QUIET | SILENT;
        if (!peak && Math.max(left, right) <= RMS * RMS * (b - a)) return QUIET;
        if (stride == 4 && mask != 0) {
            long power = left + right;
            if (power + 2 * cross < 40000L * (b - a)) mask |= SIDE_ONLY;
            else if (6 * cross >= power) mask |= CENTER;
            // Weak center energy over diffuse stereo noise must also
            // persist across samples. A single peak is not enough.
            else if (10 * cross > power && 4 * adjacent > power + 2 * cross) mask |= FAINT;
        }
        if (mask != 0) return (short) mask;
        short level = peak ? TRANSIENT : LOW;
        return stride == 4 && cross * 5 > left + right ? (short) (level | FAINT) : level;
    }

    synchronized boolean faint(long ms) {
        Page p = pages.get(ms / PAGE);
        int index = (int) (ms % PAGE);
        return p != null && p.level[index] > QUIET && p.faint.get(index);
    }

    // A sink can deliver a different view of a queued buffer. Its
    // identity is unconfirmed, so this data can only veto an advance.
    // Require a full matching activity packet at the current timestamp.
    // Never read a released decoder buffer or update the quiet map.
    synchronized void possibleAttacks(long base, short[] known, short[] veto, int limit) {
        System.arraycopy(known, 0, veto, 0, limit);
        Packet head = queue.peekFirst();
        if (head == null || head.ms < base || head.end() > base + limit) return;
        int first = (int) (head.ms - base);
        for (int i = 0; i < head.activity.length; i++) {
            if (known[first + i] != (head.activity[i] & ~FLAGS)) return;
        }
        long expected = head.ms;
        for (Packet packet : queue) {
            if (packet.ms != expected || packet.ms >= base + limit) break;
            int offset = (int) (packet.ms - base);
            int count = Math.min(limit - offset, packet.activity.length);
            for (int i = 0; i < count; i++) {
                if (veto[offset + i] == UNKNOWN) veto[offset + i] = (short) (packet.activity[i] & ~FLAGS);
            }
            expected = packet.end();
        }
    }

    // Snapshot only the classification. Never retain original PCM.
    synchronized boolean observed(long second) {
        return pages.containsKey(second);
    }

    synchronized void levels(long first, short[] out) {
        // Both renderer windows start at whole seconds.
        for (int base = 0; base < out.length; base += PAGE) {
            int count = Math.min(PAGE, out.length - base);
            Page page = pages.get((first + base) / PAGE);
            if (page == null) Arrays.fill(out, base, base + count, UNKNOWN);
            else System.arraycopy(page.level, 0, out, base, count);
        }
    }

    // Only a continuous observed prefix is available for the end of a
    // sentence. Never jump over a transient or an unobserved millisecond.
    synchronized long quietUntil(long start, long upper) {
        if (start < 0 || upper <= start) return start;
        for (long page = start / PAGE; page <= (upper - 1) / PAGE; page++) {
            long base = page * PAGE;
            Page known = pages.get(page);
            if (known == null) return Math.max(start, base);
            int stop = known.quiet.nextClearBit((int) Math.max(0, start - base));
            if (stop < PAGE) return Math.min(upper, base + stop);
        }
        return upper;
    }

    // Return the longest continuous, observed quiet suffix. An unknown page
    // or millisecond is a hard boundary, including after a cold seek.
    synchronized long earliest(long lower, long start) {
        if (lower < 0 || lower >= start) return start;
        for (long page = (start - 1) / PAGE; page >= lower / PAGE; page--) {
            long base = page * PAGE;
            Page known = pages.get(page);
            int high = (int) Math.min(PAGE, start - base);
            if (known == null) return base + high;
            int block = known.quiet.previousClearBit(high - 1);
            if (block >= 0) return Math.max(lower, base + block + 1);
        }
        return lower;
    }

    // A low level, stereo cancellation or an unobserved packet can hide
    // speech. Only a contiguous run of observed zeroes can fund a lead.
    synchronized long silentFrom(long lower, long until) {
        if (lower < 0 || lower >= until) return until;
        long ms = until;
        while (ms > lower) {
            long number = (ms - 1) / PAGE;
            Page known = pages.get(number);
            if (known == null) break;
            int last = known.silent.previousClearBit((int) ((ms - 1) % PAGE));
            ms = Math.max(lower, number * PAGE + last + 1);
            if (last >= 0) break;
        }
        return ms;
    }

    // A separate power envelope can span fractional packets. It never
    // authorizes a pause, a decoder end or an earlier-than-source attack.
    private static final class Envelope {
        private record Part(WeakReference<ByteBuffer> data, int offset, int size, long us) {}
        private final ArrayDeque<Part> parts = new ArrayDeque<>();
        private final float[] energy = new float[2000];
        private long nextFrame, firstMs, anchor = -1, sum;

        void clear() {
            parts.clear();
            nextFrame = sum = 0;
            anchor = -1;
        }

        void append(ByteBuffer pcm, long us) {
            if (us < 0 || pcm == null || pcm.order() != ByteOrder.LITTLE_ENDIAN
                    || !pcm.hasRemaining() || pcm.remaining() > 3840 || pcm.remaining() % 4 != 0) {
                clear();
                return;
            }
            long frame = (us * 48 + 500) / 1000;
            if (frame != nextFrame || parts.isEmpty()) {
                clear();
                nextFrame = frame;
                firstMs = (frame + 47) / 48;
            }
            if (parts.size() == 512) parts.removeFirst();
            parts.addLast(new Part(new WeakReference<>(pcm), pcm.position(), pcm.remaining(), us));
            for (int i = pcm.position(); i < pcm.limit(); i += 4) {
                sum += pcm.getShort(i) * pcm.getShort(i + 2);
                if (++nextFrame % 48 == 0) {
                    energy[(int) ((nextFrame / 48 - 1) % energy.length)] = sum / 48f;
                    sum = 0;
                }
            }
        }

        void confirm(ByteBuffer input, long us, int rate, int channels) {
            anchor = -1;
            while (!parts.isEmpty() && parts.getFirst().us < us) parts.removeFirst();
            Part part = parts.peekFirst();
            if (rate == 48000 && channels == 2 && part != null && part.us == us
                    && part.data.get() == input && part.offset == input.position()
                    && part.size == input.remaining() && input.order() == ByteOrder.LITTLE_ENDIAN) {
                anchor = us;
            }
        }
    }

    private Envelope envelope = new Envelope();

    synchronized boolean envelope(long ms, float[] into, int length) {
        Envelope e = envelope;
        if (e.anchor < 0 || ms != (e.anchor + 999) / 1000 || ms < e.firstMs
                || ms + length > e.nextFrame / 48 || e.nextFrame / 48 - ms > e.energy.length) return false;
        for (int i = 0; i < length; i++) into[i] = e.energy[(int) ((ms + i) % e.energy.length)];
        return true;
    }

    private long decoderEnd;

    synchronized void finished(Object owner) {
        if (decoder.get() == owner && !queue.isEmpty()) decoderEnd = queue.getLast().end();
    }

    // A matched terminal packet can precede the container duration.
    // Never lengthen the media timeline or infer EOS from a short write.
    synchronized long speechDeadline(long duration) {
        long end = confirmedEnd();
        return end > 0 && end < duration && duration - end <= 250 ? end : duration;
    }

    // An unplayed ending can be committed before EOS reaches the queue.
    // Reserve the last complete packet on a stable decoder timeline.
    // A partial packet or a confirmed end takes precedence. This is only
    // a budget for scheduling, never evidence that the decoder stopped.
    synchronized long planningDeadline(long duration) {
        if (decoderEnd != 0 || queue.size() < 2) return speechDeadline(duration);
        Packet last = queue.getLast();
        long available = duration - last.end();
        if (last.activity.length != 20 || available <= 0) return duration;
        // decoded() starts a fresh queue on a gap, reset or decoder change.
        return duration - available % last.activity.length;
    }

    synchronized long confirmedEnd() {
        return decoderEnd == previewEnd ? decoderEnd : 0;
    }
}
