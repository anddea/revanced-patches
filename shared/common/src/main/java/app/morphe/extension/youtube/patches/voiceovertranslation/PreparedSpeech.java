/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/** An unplayed group of consecutive, already decoded cues. All times are 24 kHz samples. */
final class PreparedSpeech implements TranslationMixer.Source {
    // The optional observed pause is time available after the source
    // phrase. It must not move the source midpoint or the next cue.
    record Cue(long start, long end, short[] samples, long pauseEnd, long earliest) {
        Cue(long start, long end, short[] samples, long pauseEnd) {
            this(start, end, samples, pauseEnd, 0);
        }

        Cue(long start, long end, short[] samples) {
            this(start, end, samples, end);
        }
    }
    record Slot(long start, int length) {}
    record Plan(Slot[] slots, long missing) {}
    private record Line(long cue, long start, short[] samples, boolean fitted) {}
    private final List<Cue> inputs;
    private final long cutoff;
    private final Line[] lines;
    private final boolean synthesized;

    private PreparedSpeech(List<Cue> inputs, long cutoff, Line[] lines, boolean synthesized) {
        this.inputs = inputs;
        this.cutoff = cutoff;
        this.lines = lines;
        this.synthesized = synthesized;
    }

    // Reserve room for each subsequent line before committing any part of
    // its predecessor. Moving an already delivered sample is impossible.
    // This input group must exclude all unverified or occupied lead time.
    static Plan plan(List<Cue> group, long firstAvailable, long cutoff) {
        if (firstAvailable < 0 || cutoff <= firstAvailable) throw new IllegalArgumentException();
        // Compute the earliest end of each unplayed prefix at natural
        // speed. Never charge the following cue for an unused subtitle tail.
        long[] free = new long[group.size()];
        long next = firstAvailable;
        for (int i = 0; i < group.size(); i++) {
            Cue cue = group.get(i);
            if (cue.earliest < 0 || cue.earliest > cue.start || cue.start < 0 || cue.end <= cue.start || cue.pauseEnd < cue.end || cue.pauseEnd > cutoff
                    || cue.samples.length == 0 || (i > 0 && group.get(i - 1).pauseEnd > cue.start)) {
                throw new IllegalArgumentException();
            }
            free[i] = next;
            next = Math.max(cue.end - SpeechPcm.RATE,
                    next + Math.min(cue.samples.length, Math.max(0, cue.pauseEnd - next)));
        }

        // Work backwards, leaving the last line flush with its deadline
        // whenever it would otherwise overrun. An earlier line can spend
        // its own spare time only to make room for a later one.
        long boundary = cutoff;
        Slot[] slots = new Slot[group.size()];
        for (int i = group.size() - 1; i >= 0; i--) {
            Cue cue = group.get(i);
            long end = Math.min(cue.pauseEnd, boundary);
            int count = cue.samples.length;
            long natural = Math.max(free[i], end - count);
            long latest = end - SpeechPcm.minimumLength(count);
            long start = Math.min(cue.start, Math.min(natural, latest));
            // A long previous subtitle or a short previous translation
            // says nothing about speech immediately before this cue.
            long floor = Math.max(firstAvailable, cue.earliest);
            if (latest < floor) return new Plan(new Slot[0], floor - latest);
            start = Math.max(floor, start);
            int length = (int) Math.min(count, end - start);
            if (cue.end - (start + length) > SpeechPcm.RATE) return new Plan(new Slot[0], 0);
            slots[i] = new Slot(start, length);
            boundary = start;
        }
        balance(group, slots);
        return new Plan(slots, 0);
    }

    // When adjacent voices both need compression, avoid forcing just
    // the last one to 1.5x. Keep the outer boundaries and natural voices
    // fixed. Maximize the smallest retained fraction of any such voice.
    private static void balance(List<Cue> group, Slot[] slots) {
        for (int last = slots.length - 1; last > 0; ) {
            if (slots[last].length == group.get(last).samples.length) {
                last--;
                continue;
            }
            int first = last;
            while (first > 0 && slots[first - 1].length < group.get(first - 1).samples.length
                    && slots[first - 1].start + slots[first - 1].length == slots[first].start) first--;
            if (first < last) {
                long finish = slots[last].start + slots[last].length;
                long[] starts = new long[last - first + 1];
                // Fixed-point fractions, with exact integer sample rounding.
                long unit = 1L << 32;
                long low = 2 * unit / 3, high = unit;
                while (low + 1 < high) {
                    long fraction = (low + high) / 2;
                    long end = finish;
                    boolean fits = true;
                    for (int i = last; i >= first; i--) {
                        Cue cue = group.get(i);
                        long required = (cue.samples.length * fraction + unit - 1) / unit;
                        if (end - required < cue.earliest || cue.end - end > SpeechPcm.RATE || (i == first && end - required < slots[i].start)) {
                            fits = false;
                            break;
                        }
                        end = Math.min(slots[i].start, end - required);
                        starts[i - first] = end;
                    }
                    if (!fits) {
                        high = fraction;
                        continue;
                    }
                    low = fraction;
                    for (int i = last; i >= first; i--) {
                        long start = starts[i - first];
                        long stop = i == last ? finish : starts[i + 1 - first];
                        slots[i] = new Slot(start, (int) (stop - start));
                    }
                }
            }
            last = first - 1;
        }
    }

    // Only a split constrained by its right half can move closer to the
    // cue midpoint when more samples become available. Ignore whole-line
    // fits and integer lengths that do not admit two independent fits.
    private static int middleRoom(Cue cue, Slot slot) {
        int left = cue.samples.length / 2;
        int used = slot.length - SpeechPcm.minimumLength(cue.samples.length - left);
        if (slot.length >= cue.samples.length || used < SpeechPcm.minimumLength(left)) return -1;
        long target = cue.start + (cue.end - cue.start) / 2;
        return (int) (Math.min(left, target - slot.start) - used);
    }

    // After spending proven silence, move only a shared boundary between
    // two already compressed voices. Keep the second middle and both
    // outer edges. Its first half may run at most at its old whole-line
    // rate. Neither voice needs a faster peak or an earlier start.
    static void center(List<Cue> group, Slot[] slots) {
        Slot[] original = slots.clone();
        for (int i = slots.length - 1; i > 0; i--) {
            Slot a = slots[i - 1], b = slots[i];
            if (a.start + a.length != b.start) continue;
            Cue before = group.get(i - 1), after = group.get(i);
            int room = middleRoom(before, a);
            if (room <= 0 || middleRoom(after, b) < 0) continue;
            int count = after.samples.length;
            int left = count / 2;
            long keep = ((long) left * original[i].length + count - 1) / count;
            long spare = b.length - SpeechPcm.minimumLength(count - left) - keep;
            int move = (int) Math.min(room, Math.min(spare, before.pauseEnd - b.start));
            if (move <= 0) continue;
            slots[i - 1] = new Slot(a.start, a.length + move);
            slots[i] = new Slot(b.start + move, b.length - move);
        }
    }

    private static int compression(List<Cue> group, Plan plan, int from) {
        int count = 0;
        for (int i = from; i < group.size(); i++) {
            count += group.get(i).samples.length - plan.slots[i].length;
        }
        return count;
    }

    // An earlier bottleneck can make the first estimate too pessimistic.
    // Give unused time back to this pause without moving either neighbour.
    private static short[] restorePause(Cue source, Cue selected, Slot[] slots, int index) {
        Slot slot = slots[index];
        if (source.samples == selected.samples || slot.length < selected.samples.length) {
            return selected.samples;
        }
        long end = source.pauseEnd;
        if (index + 1 < slots.length) end = Math.min(end, slots[index + 1].start);
        int keep = (int) Math.min(source.samples.length, end - slot.start);
        return SpeechPcm.compactPause(source.samples, source.samples.length - keep);
    }

    static PreparedSpeech prepare(List<Cue> group, long firstAvailable, long cutoff,
                                  boolean synthesized, BooleanSupplier obsolete) {
        List<Cue> inputs = List.copyOf(group);
        List<Cue> snapshot = inputs;
        if (snapshot.isEmpty() || obsolete.getAsBoolean()) return null;
        Plan plan = plan(snapshot, firstAvailable, cutoff);
        // Only shorten exact interior zero runs, never a weak consonant.
        // Recompute reservations after each change so no gap is spent twice.
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            if (obsolete.getAsBoolean()) return null;
            Cue cue = snapshot.get(i);
            boolean feasible = plan.slots.length == snapshot.size();
            // A pause in the preceding voice can free its tail too.
            int need = feasible ? compression(snapshot, plan, i)
                    : (int) Math.min(cue.samples.length, plan.missing + (plan.missing + 1) / 2);
            if (need <= 0) continue;
            short[] compact = SpeechPcm.compactPause(cue.samples, need);
            if (compact == cue.samples) continue;
            var revised = new java.util.ArrayList<>(snapshot);
            revised.set(i, new Cue(cue.start, cue.end, compact, cue.pauseEnd, cue.earliest));
            Plan attempt = plan(revised, firstAvailable, cutoff);
            boolean improved = attempt.slots.length == snapshot.size()
                    ? !feasible || compression(revised, attempt, 0) < compression(snapshot, plan, 0)
                    : !feasible && attempt.missing > 0 && attempt.missing < plan.missing;
            if (improved) {
                snapshot = revised;
                plan = attempt;
                // The first pass can merely make the 3/2 bound reachable.
                // Once that happens, revisit the whole group for any
                // further exact gaps before deciding how much to speed up.
                if (!feasible && attempt.slots.length == snapshot.size()) i = snapshot.size();
            }
        }
        if (plan.slots.length != snapshot.size()) {
            // A late seek can remove the entire usable lead. Preserve the
            // original cue boundaries instead of dropping the whole group.
            Slot[] slots = new Slot[snapshot.size()];
            for (int i = 0; i < slots.length; i++) {
                Cue cue = snapshot.get(i);
                if (firstAvailable > cue.start || cue.pauseEnd - cue.start < 2) return null;
                slots[i] = new Slot(cue.start, (int) Math.min(cue.samples.length, cue.pauseEnd - cue.start));
            }
            plan = new Plan(slots, 0);
        }
        center(snapshot, plan.slots);
        Line[] lines = new Line[snapshot.size()];
        for (int i = 0; i < lines.length; i++) {
            if (obsolete.getAsBoolean()) return null;
            Cue cue = snapshot.get(i);
            Slot slot = plan.slots[i];
            short[] source = restorePause(inputs.get(i), cue, plan.slots, i);
            int length = source == cue.samples ? slot.length : source.length;
            long distance = cue.start + (cue.end - cue.start) / 2 - slot.start;
            int midpoint = (int) Math.min(distance, length);
            short[] pcm = SpeechPcm.fitDeadline(source, length, midpoint);
            boolean fitted = pcm.length < source.length;
            lines[i] = new Line(cue.start, slot.start, fitted ? pcm : pcm.clone(), fitted);
        }
        return obsolete.getAsBoolean() ? null : new PreparedSpeech(inputs, cutoff, lines, synthesized);
    }

    // Yandex already fitted the last phrase. Keep its uncompressed
    // input for a seek, without fitting or copying the rendered voice again.
    static PreparedSpeech ending(Cue source, long first, short[] output) {
        Line line = new Line(source.start, first, output, output.length < source.samples.length);
        return new PreparedSpeech(List.of(source), source.end, new Line[]{line}, false);
    }

    @Override public SpeechPcm load(long second) {
        SpeechPcm block = new SpeechPcm(second, synthesized);
        fill(block);
        return block;
    }

    // Only the not-yet-started lines may be re-planned on a cold cut.
    // The old, already fitted PCM is never used as synthesis input.
    SpeechPcm[] atEntry(long sample, BooleanSupplier stale) {
        for (int i = 0; i < lines.length; i++) {
            Line line = lines[i];
            if (sample <= line.start || sample > line.cue) continue;
            long second = sample / SpeechPcm.RATE;
            long count = (cutoff - 1) / SpeechPcm.RATE + 1 - second;
            if (count > 21 || count <= 0 || sample >= cutoff || line.cue >= cutoff) break;
            PreparedSpeech next = prepare(inputs.subList(i, inputs.size()), sample, cutoff, synthesized, stale);
            if (next == null) break;
            SpeechPcm[] result = new SpeechPcm[(int) count];
            for (int j = 0; j < result.length; j++) {
                if (stale.getAsBoolean()) return new SpeechPcm[0];
                result[j] = next.load(second + j);
            }
            return result;
        }
        return new SpeechPcm[0];
    }

    boolean missedLead(long firstSample) {
        for (Line line : lines) {
            if (firstSample > line.start && firstSample <= line.cue) return true;
        }
        return false;
    }

    void fill(SpeechPcm block) {
        block.ending = this;
        long second = block.second;
        long from = Math.multiplyExact(second, SpeechPcm.RATE);
        long until = Math.addExact(from, SpeechPcm.RATE);
        for (Line line : lines) {
            if (line.start >= until) break;
            long end = Math.min(line.start + line.samples.length, until);
            long start = Math.max(from, line.start);
            if (end <= start) continue;
            int dest = (int) (start - from);
            int limit = (int) (end - from);
            System.arraycopy(line.samples, (int) (start - line.start), block.samples, dest, limit - dest);
            Arrays.fill(block.spoken, dest, limit, true);
            if (line.fitted) block.markCompressed(dest, limit);
            if (synthesized) block.recoverDuringPauses(line.samples, line.start - from);
        }
    }

    @Override public void close() {}
}
