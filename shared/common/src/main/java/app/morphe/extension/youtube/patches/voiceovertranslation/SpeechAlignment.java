/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static app.morphe.extension.youtube.patches.voiceovertranslation.OriginalAudio.ACTIVE;
import static app.morphe.extension.youtube.patches.voiceovertranslation.OriginalAudio.LOW;
import static app.morphe.extension.youtube.patches.voiceovertranslation.OriginalAudio.QUIET;
import static app.morphe.extension.youtube.patches.voiceovertranslation.OriginalAudio.UNKNOWN;

/**
 * Match isolated sound groups on the renderer timeline. No caption clock,
 * global offset or accumulated correction. Unobserved input is not silence.
 */
final class SpeechAlignment {
    private static final int GAP = 160;
    // At the media boundary no previous line can bleed into the pair.
    // A brief break between the first two words can be enough.
    private static final int OPENING_GAP = 90;
    private static final int SEARCH = 600;
    private static final int HEAD = 5, TAIL = 12;
    // Millisecond bins can differ by nearly a millisecond in either
    // direction. Leave that margin inside the 25 ms upper bound.
    private static final int MAX_LAG = 25 - 1;
    private static final int ROUNDING = 1;
    private static final int EARLY_END = 1000;
    private static final int SAMPLES = SpeechPcm.RATE / 1000;
    private final short[] original = new short[3000];
    private final short[] veto = new short[2000];
    private OriginalAudio observations;
    private final short[] dub = new short[3000];
    private SpeechPcm raw, next, output, following;
    private SpeechPcm terminal, terminalOutput;
    private long lastUs = -1, editedFrom = -1, editedThrough = -1;
    private int quietSuffix;
    private int openingGapStart, openingGapEnd;
    private boolean firstPacket, afterSeek;
    private record Fit(SpeechPcm a, SpeechPcm b, int start, int end, int length, int midpoint, short[] samples) {}
    private volatile List<Fit> prepared = List.of();
    private final List<Fit> planning;

    SpeechAlignment() { this(null); }

    private SpeechAlignment(List<Fit> planning) { this.planning = planning; }

    // The decoder thread can do the pitch-preserving search ahead of a
    // replay. Never share the renderer state or wait for it to accept a plan.
    void prefetch(OriginalAudio audio, SpeechPcm a, SpeechPcm b) {
        if (a == null || b == null || b.second != a.second + 1 || !audio.observed(a.second)) {
            prepared = List.of();
            return;
        }
        List<Fit> fits = new ArrayList<>();
        SpeechAlignment scan = new SpeechAlignment(fits);
        scan.prepare(audio, a, b, a.second * 1000000L, SpeechPcm.RATE, SpeechPcm.RATE);
        prepared = List.copyOf(fits);
    }

    // Validate the raw objects and the new acoustic boundaries again at
    // presentation time. The same timestamp may have different content.
    short[] cachedFit(SpeechPcm a, SpeechPcm b, int start, int end, int length, int midpoint) {
        for (Fit fit : prepared) {
            if (fit.a == a && fit.b == b && fit.start == start && fit.end == end
                    && fit.length == length && fit.midpoint == midpoint) return fit.samples;
        }
        return null;
    }

    SpeechPcm first() { return output; }
    SpeechPcm second() { return following; }

    void prepare(OriginalAudio audio, SpeechPcm a, SpeechPcm b, long us, int frames, int rate) {
        if (b != null && b.second != a.second + 1) b = null;
        long base = a.second * 1000;
        boolean jump = lastUs < 0 || Math.abs(us - lastUs) > 1000;
        if (jump) {
            // Opus may present a short first packet and skip the priming
            // interval. Only the sink can confirm the missing PTS span.
            boolean priming = firstPacket && lastUs > 0 && lastUs < 20000
                    && us > lastUs && us - lastUs <= 10000;
            openingGapStart = priming ? (int) (lastUs / 1000) : 0;
            openingGapEnd = priming ? (int) ((us + 999) / 1000) : 0;
        }
        firstPacket = us == 0;
        lastUs = us + frames * 1000000L / rate;
        // A seek into an already edited second must not resurrect the
        // unedited suffix. Only reuse the very same decoded objects.
        if (jump && us / 1000 >= editedFrom && us / 1000 < editedThrough
                && (a == next || (a == raw && b == next))) jump = false;
        afterSeek = jump;
        if (jump) {
            raw = next = terminal = terminalOutput = null;
            editedFrom = editedThrough = -1;
        }
        if (raw != a) {
            quietSuffix = 0;
            if (raw != null && raw.second + 1 == a.second) {
                audio.levels(raw.second * 1000, original);
                while (quietSuffix < GAP && original[999 - quietSuffix] == QUIET
                        && dub[999 - quietSuffix] == QUIET) quietSuffix++;
            }
            output = a == next ? following : a;
            if (a == next) System.arraycopy(dub, 1000, dub, 0, 1000);
            else classify(a, 0);
            raw = a;
            next = following = null;
        }
        if (next != b) {
            next = b;
            following = b == terminal ? terminalOutput : b;
            if (b != null) classify(b, 1000);
        }
        int limit = b == null ? 1000 : 2000;
        int start = (int) ((us + 999) / 1000 - base);
        // A fractional boundary belongs to the buffer containing its
        // first sample. Never use a stale partial bin just after a jump.
        int stop = (int) Math.min(limit, (lastUs + 999) / 1000 - base);
        if (jump && lastUs / 1000 <= base + start) return;
        if (start >= stop || base + stop <= editedThrough) return;
        audio.levels(base, original);
        observations = audio;
        if (planning == null && start >= 0 && base + start >= editedThrough) {
            alignEnvelope(start, base);
        }
        // Decide before handing the attack to the sink. On replay we
        // can also rebuild an edit which began earlier in this window.
        int low = base == 0 ? HEAD : Math.max(HEAD, GAP - quietSuffix);
        if (!jump) low = Math.max(low, start + HEAD - MAX_LAG);
        int high = Math.min(limit - GAP, stop + HEAD);
        for (int i = low; i < high; i++) {
            if (base + i - HEAD < editedThrough) continue;
            if (i >= GAP && i < stop && original[i] > QUIET
                    && original[i - 1] != UNKNOWN
                    && (alignNearbyCue(i, start, limit, base)
                    || correctDelayed(i, start, stop, limit, base))) {
                i = (int) (editedThrough - base) - 1;
                continue;
            }
            if ((dub[i] < ACTIVE && original[i] < ACTIVE)
                    || dub[i - 1] >= ACTIVE || original[i - 1] >= ACTIVE) continue;
            // A sustained attack above a low bed can identify a late dub.
            // It cannot justify speaking before the original or filling a gap.
            if (!separated(i) && !isolatedAttack(i, stop)) continue;
            int speech = onset(original, i, limit);
            int translation = onset(dub, i, limit);
            if (speech < 0 || translation < 0 || Math.min(speech, translation) != i) continue;
            boolean opening = base == 0 && i < GAP;
            int gap = opening ? OPENING_GAP : cueGap(translation, limit);
            // Measure the whole word, including a continuous weak consonant.
            // A detached breath must remain on its own timeline.
            int vowel = translation;
            int soft = translation - speech > ROUNDING ? softStart(opening ? 0 : speech, translation) : translation;
            if (soft < translation && splitAttack(soft, translation)) continue;
            int end = release(ending(dub, translation, limit, gap, soft), limit);
            if (end <= 0 || end + TAIL <= start) continue;
            int deadline = ending(original, speech, limit, gap);
            if (deadline == 0) continue;
            if (opening) {
                int first = 0;
                while (first < translation * SAMPLES && sample(first) == 0) first++;
                // Only reject a noisy prefix for an isolated pair with an
                // observed end. Continuous sound can mask an earlier word.
                translation = deadline > 0 && first / SAMPLES <= speech
                        ? soft : first / SAMPLES;
                if (translation - speech <= ROUNDING || !safeMargin(speech, translation, speech)) continue;
            } else if (translation - speech > ROUNDING) {
                // The vowel can be late while the consonant is already
                // playing. Include its full attack before deciding to move.
                translation = soft;
                if (translation < speech) continue;
            }
            if (laterAttackMatchesCue(speech, translation)) continue;
            int target = speech;
            int length = end - translation;
            int midpoint = length * SAMPLES / 2;
            if (deadline < 0) {
                // If a phrase continues past the known window, correct
                // the delayed attack only. Never predict the next pause.
                if (translation - speech <= ROUNDING || speech >= stop
                        || !(clearAttack(speech, stop) || isolatedAttack(speech, stop))
                        || (!attack(dub, translation, limit)
                        && (vowel - translation > MAX_LAG || !attack(dub, vowel, limit)))) continue;
                // An attack may straddle two renderer buffers. Move the
                // whole unplayed clip, never a suffix of a consonant.
                target = Math.max(speech, start + HEAD);
                if (target >= translation || target - speech > MAX_LAG) continue;
            } else {
                // Weak decay can trip the onset detector immediately
                // after the rolling window closes. Only use a confirmed
                // release for the overlap guard. Keep the earlier deadline.
                int release = opening ? Math.max(deadline, release(original, deadline, limit)) : deadline;
                if (!onePair(speech, release, translation, end, limit)) continue;
                // A synthesizer may have deliberately used part of a
                // pause to avoid overspeed. Do not compress that time a
                // second time. The entire interval must still be quiet.
                boolean aligned = vowel > translation && end > deadline
                        && end - deadline == vowel - speech
                        && pairedAttack(speech, vowel - translation, start, base);
                if (aligned) target = speech - (vowel - translation);
                else if (end > deadline && reservedPause(deadline, end)) deadline = end;
                else if (end > deadline && audio.confirmedEnd() > 0)
                    deadline = pairedDeadline(speech, deadline, translation, vowel, end);
                if (translation >= speech && translation - speech <= ROUNDING && end <= deadline) continue;
                if (!aligned && length > deadline - speech) {
                    // A lead is justified only by the time it saves. Stop
                    // at any non-quiet millisecond or other translated line.
                    int excess = length - (deadline - speech);
                    int needed = Math.max((excess + 1) / 2,
                            SpeechPcm.minimumLength(length) - (deadline - speech));
                    int bound = Math.max(Math.max(start, (int) Math.max(0, editedThrough - base)) + HEAD,
                            speech - needed);
                    target = (int) (audio.silentFrom(base + bound, base + target) - base);
                }
                // If a short line needs to move, keep its natural rate
                // and aim for the actual onset. Never fill a pause by
                // delaying the attack or stretching the word.
                if (target < translation && (!opening || target < speech)) {
                    while (target < speech + HEAD && !safeMargin(target, translation, speech)) target++;
                }
                int budget = deadline - target;
                if (budget < 100 || !SpeechPcm.canFit(length * SAMPLES, budget * SAMPLES)
                        || length + EARLY_END < budget) continue;
                midpoint = (speech + deadline - 2 * target) * SAMPLES / 2;
                length = Math.min(length, budget);
            }
            // Retain a small lead-in to avoid cutting unvoiced sounds. Do
            // not move this margin into an effect or unknown audio either.
            if (target < translation && (!opening || target < speech) && !safeMargin(target, translation, speech)) {
                // A soft attack may start before the energy threshold.
                // Align that sample with speech instead of dropping it.
                if (deadline >= 0 || !safeMargin(target + 1, translation, speech)) continue;
                target++;
            }
            int from = Math.min(target, translation) - HEAD;
            if ((!jump || opening) && from < start) continue;
            int to = Math.max(end, target + length) + TAIL;
            if (to > limit || from < 0 || (!jump && from >= stop)) continue;
            // Move a connected, quiet release with its word. A later attack
            // or an unknown continuation cannot be used as spare room.
            if (end + TAIL < limit && !silent(end + TAIL, end + TAIL + 1)) {
                if (target + length >= end) continue;
                int last = intactRelease(end, limit);
                if (last == 0) continue;
                to = last;
            }
            if (apply(from, to, translation, end, target, length, midpoint)) {
                editedFrom = base + from;
                editedThrough = base + to;
                i = to - 1;
            }
        }
    }

    // A delayed copy (for example a retained original passage) can have a
    // different gain and diffuse stereo noise. Require a unique power match
    // over the entire isolated word. Do not infer a match from peaks alone.
    private final float[] sourcePower = new float[1000];
    private final float[] voicePower = new float[1000];

    private void alignEnvelope(int start, long base) {
        if (start >= 1000 || output != raw || raw.ending != null
                || raw.compressed(start * SAMPLES, SpeechPcm.RATE)) return;
        if (!observations.envelope(base + start, sourcePower, 1)) return;
        int first = start;
        while (first < 1000 && silent(first, first + 1)) first++;
        if (first == 1000 || first - start > SEARCH || first < HEAD || !silent(first - HEAD, first)) return;
        int end = first, gap = 0;
        int limit = next == null ? 1000 : 1000 + OPENING_GAP;
        while (end < limit && gap < OPENING_GAP) {
            gap = silent(end, end + 1) ? gap + 1 : 0;
            end++;
        }
        if (gap < OPENING_GAP) return;
        end -= gap;
        int length = end - first;
        if (end > 1000 || length < OPENING_GAP || !observations.envelope(base + start, sourcePower, end - start)) return;
        double norm = 0, total = 0;
        int active = 0;
        for (int j = 0; j < length; j++) {
            long power = 0;
            for (int k = 0; k < SAMPLES; k++) {
                int x = sample((first + j) * SAMPLES + k);
                power += x * x;
            }
            float value = power / (float) SAMPLES;
            voicePower[j] = value;
            total += value;
            norm += (double) value * value;
            if (value > 90000) active++;
        }
        if (active < 32 || total * total > 0.8 * length * norm) return;
        int target = -1;
        for (int offset = 0; offset <= first - start; offset++) {
            double dot = 0, scale = 0;
            for (int j = 0; j < length; j++) {
                double value = sourcePower[offset + j];
                dot += value * voicePower[j];
                scale += value * value;
            }
            if (dot > 0 && dot * dot >= 0.998 * norm * scale) {
                if (target >= 0) return;
                target = start + offset;
            }
        }
        if (target < 0) return;
        if (target < first) {
            short[] data = new short[length * SAMPLES];
            for (int i = 0; i < data.length; i++) data[i] = sample(first * SAMPLES + i);
            write(target, end, target * SAMPLES, data);
        }
        editedFrom = base + target;
        editedThrough = base + end;
    }


    // Equal delays at the vowel and at release allow a whole-word
    // shift at natural speed. Only include the soft attack if both
    // tracks have a rising edge and the whole margin is still writable.
    private boolean pairedAttack(int speech, int prefix, int start, long base) {
        int at = speech - prefix;
        if (prefix <= HEAD || prefix > MAX_LAG || at - HEAD < start
                || base + at - HEAD < editedThrough) return false;
        for (int i = at - HEAD; i < at; i++) {
            if (original[i] != QUIET) return false;
        }
        for (int i = at; i < speech; i++) {
            if (original[i] == UNKNOWN || original[i] >= ACTIVE
                    || (i >= at + HEAD && original[i] == QUIET)) return false;
        }
        return true;
    }

    // A short stereo effect can satisfy softRise on its own. Do not
    // pull a word onto it if the background returned before a separate
    // attack. Use the vowel for this check even with a quiet lead-in.
    private boolean detachedRise(int at, int vowel, long base) {
        if (vowel - at <= MAX_LAG) return false;
        int limit = Math.min(vowel + 16, veto.length);
        observations.possibleAttacks(base, original, veto, limit);
        int gap = 0;
        for (int i = at + 1; i <= vowel; i++) {
            if (veto[i] < ACTIVE) {
                gap = veto[i] == UNKNOWN || observations.faint(base + i) ? 0 : gap + 1;
                continue;
            }
            if (gap >= TAIL && (veto[i] & OriginalAudio.SIDE_ONLY) == 0
                    && attack(veto, i, limit)) return true;
            gap = 0;
        }
        return false;
    }

    // A separate effect before a synthesized line is not a reason
    // to speak early when a later attack already fits its scheduled cue.
    private boolean laterAttackMatchesCue(int start, int voice) {
        if (!raw.synthesized || voice - start <= MAX_LAG || observations == null) return false;
        int cue = start * SAMPLES;
        while (cue < voice * SAMPLES && !spoken(cue)) cue++;
        if (spoken(cue - 1)) return false;
        int scheduled = cue / SAMPLES;
        int limit = Math.min(scheduled + 16, veto.length);
        observations.possibleAttacks(raw.second * 1000, original, veto, limit);
        int gap = 0;
        for (int i = start; i <= scheduled; i++) {
            short value = veto[i];
            // A seek may leave a hole before an already observed cue.
            // Never bridge it, but still let a later, independent attack
            // veto a move onto an earlier sound effect.
            if (value == UNKNOWN) {
                gap = 0;
                continue;
            }
            if (value < ACTIVE || (value & OriginalAudio.SIDE_ONLY) != 0) {
                gap++;
                continue;
            }
            if (gap >= TAIL && scheduled - i <= MAX_LAG && attack(veto, i, limit)) return true;
            gap = 0;
        }
        return false;
    }

    // A second cue can follow a shorter pause. Require a preceding
    // voiced group and a complete digital gap on the edited timeline.
    private int priorGap(int at) {
        int active = 0;
        for (int ms = Math.max(0, at - 2 * GAP); ms < at - OPENING_GAP; ms++) {
            if (dub[ms] >= ACTIVE) active++;
        }
        if (active < 80) return GAP;
        for (int ms = at - GAP; ms < at - OPENING_GAP; ms++) {
            if (original[ms] == UNKNOWN || dub[ms] == UNKNOWN) return GAP;
        }
        for (int ms = at - OPENING_GAP; ms < at; ms++) {
            SpeechPcm block = ms < 1000 ? output : following;
            if (block == null) return GAP;
            int first = ms % 1000 * SAMPLES;
            for (int i = first; i < first + SAMPLES; i++) {
                if (block.samples[i] != 0) return GAP;
            }
        }
        return OPENING_GAP;
    }

    // Adjacent synthesized lines with a genuine unassigned interval
    // must not inherit each other's correction, even if the energy
    // detector would otherwise merge them into a single utterance.
    private int cueGap(int voice, int limit) {
        if (!raw.synthesized) return GAP;
        int end = ending(dub, voice, limit, OPENING_GAP);
        if (end <= voice) return GAP;
        int next = onset(dub, end + OPENING_GAP, limit);
        if (next < 0 || next - end >= GAP) return GAP;
        int unassigned = 0;
        for (int i = end * SAMPLES; i < next * SAMPLES; i++) {
            unassigned = spoken(i) ? 0 : unassigned + 1;
            if (unassigned >= OPENING_GAP * SAMPLES) return OPENING_GAP;
        }
        return GAP;
    }

    // A quiet consonant over a low bed can briefly have little
    // stereo correlation before the vowel. Require the full preceding
    // window and a continuous center attack, never just one peak.
    private boolean risingOverLow(int at, int stop) {
        if (at < GAP || at + 8 > stop || (original[at] & OriginalAudio.CENTER) == 0
                || (original[at - 1] & OriginalAudio.CENTER) != 0) return false;
        for (int i = at; i < at + 8; i++) {
            if ((original[i] & OriginalAudio.CENTER) == 0) return false;
        }
        int run = 0;
        int side = 0;
        boolean rise = false;
        for (int i = at - GAP; i < at; i++) {
            if (original[i] == UNKNOWN) return false;
            if (original[i] > LOW) {
                if (at - i > MAX_LAG) return false;
                rise = true;
            }
            run = (original[i] & OriginalAudio.CENTER) == 0 ? 0 : run + 1;
            side = (original[i] & OriginalAudio.SIDE_ONLY) == 0 ? 0 : side + 1;
            if (run >= 4 || side >= 8) return false;
        }
        return rise;
    }

    // A weak onset must rise above an observed low bed in both channels.
    // A single click or a gap in the observation cannot establish a rise.
    private boolean softRise(int at, int stop, long base) {
        if (at < GAP || observations == null || original[at] >= ACTIVE || !observations.faint(base + at)
                || observations.faint(base + at - 1) || at + 8 > stop) return false;
        int correlated = 0;
        int peaks = 0;
        for (int i = at; i < at + 8; i++) {
            if (original[i] <= QUIET) return false;
            if (original[i] > LOW) peaks++;
            if (observations.faint(base + i) || (original[i] & OriginalAudio.CENTER) != 0) correlated++;
        }
        if (correlated < 6 || peaks < 6) return false;
        int bed = 0;
        for (int i = at - GAP; i < at; i++) {
            if (original[i] == UNKNOWN || original[i] >= ACTIVE) return false;
            if (original[i] == LOW && !observations.faint(base + i)) bed++;
        }
        return bed >= GAP - TAIL;
    }

    // A low-amplitude stereo rise can precede the vowel. Require
    // both kinds of evidence in order, and reject competing clusters.
    // These observations never grant quiet or change a deadline.
    private boolean diffuseRise(int at, long base) {
        if (observations == null || !observations.faint(base + at)
                || !observations.faint(base + at + 1)) return false;
        int strong = 0, connected = 0;
        for (int i = at; i < at + 8; i++) {
            int level = original[i];
            if (level < ACTIVE || (level & OriginalAudio.SIDE_ONLY) != 0) return false;
            if ((level & OriginalAudio.CENTER) != 0) {
                strong++;
                connected++;
            } else if (observations.faint(base + i)) connected++;
        }
        if (strong < 4 || connected < 7) return false;
        int prior = -GAP, previous = -GAP, sides = 0;
        for (int i = at - GAP; i < at; i++) {
            int level = original[i];
            if (level < ACTIVE) return false;
            sides = (level & OriginalAudio.SIDE_ONLY) == 0 ? 0 : sides + 1;
            if (sides >= 4) return false;
            if ((level & OriginalAudio.CENTER) == 0) continue;
            if (i - prior < 8 || at - i < 8) return false;
            prior = previous;
            previous = i;
        }
        return true;
    }

    // Neither a low bed nor diffuse stereo activity grants an early
    // start. Move only an intact, unplayed line towards an observed rise.
    // A nearby effect need not hide an entire synthesized cue. Require
    // matching delays at both ends using observed audio only. Shift a
    // complete, isolated line without changing its rate or touching a
    // previously emitted frame.
    private boolean alignNearbyCue(int at, int start, int limit, long base) {
        if (!raw.synthesized || at < start || original[at] < ACTIVE
                || (original[at] & OriginalAudio.CENTER) == 0 || dub[at] != QUIET) return false;
        for (int i = at - TAIL; i < at; i++) {
            if (original[i] == UNKNOWN || original[i] >= ACTIVE) return false;
        }
        boolean earlier = false;
        for (int i = at - GAP; i < at - TAIL; i++) {
            if (original[i] >= ACTIVE && attack(original, i, at - TAIL)) {
                earlier = true;
                break;
            }
        }
        if (!earlier) return false;
        int cue = at;
        while (cue <= at + MAX_LAG && !spoken(cue * SAMPLES)) cue++;
        int delay = cue - at;
        if (delay <= ROUNDING || delay > MAX_LAG || spoken(cue * SAMPLES - 1)
                || !silent(at, cue) || dub[cue] < ACTIVE || !attack(dub, cue, limit)
                || !attack(original, at, limit)) return false;
        int end = ending(dub, cue, limit, OPENING_GAP);
        if (end <= cue || end + GAP > limit || spoken(end * SAMPLES)
                || ending(original, at, limit, OPENING_GAP) != end - delay
                || !silent(end, end + GAP)) return false;
        for (int ms = at; ms < cue; ms++) {
            SpeechPcm block = ms < 1000 ? raw : next;
            if (block.reserved(ms % 1000)) return false;
        }
        for (int i = at * SAMPLES; i < cue * SAMPLES; i++) {
            if (spoken(i)) return false;
        }
        for (int i = cue * SAMPLES; i < end * SAMPLES; i++) {
            if (!spoken(i)) return false;
        }
        // A partial first millisecond can contain the actual attack.
        // Round toward the later side instead of starting before it.
        int target = at + ROUNDING;
        short[] data = new short[(end - cue) * SAMPLES];
        for (int i = 0; i < data.length; i++) data[i] = sample(cue * SAMPLES + i);
        write(target, end, target * SAMPLES, data);
        editedFrom = base + target;
        editedThrough = base + end;
        return true;
    }

    private boolean correctDelayed(int at, int start, int stop, int limit, long base) {
        if (at < GAP || at + 8 > stop || dub[at] != QUIET) return false;
        boolean soft = original[at] < ACTIVE ? softRise(at, stop, base) : diffuseRise(at, base);
        if (!soft && original[at] < ACTIVE) return false;
        boolean rise = soft || risingOverLow(at, stop);
        boolean low = rise || original[at - 1] < ACTIVE;
        boolean side = !rise && (original[at - 1] & OriginalAudio.SIDE_ONLY) != 0;
        int bit = side ? OriginalAudio.SIDE_ONLY : OriginalAudio.CENTER;
        if (!soft && (((original[at] & bit) != 0) == side
                || (!rise && ((original[at - 1] & bit) != 0) != side))) return false;
        int margin = ROUNDING;
        for (int i = at; !soft && i < at + 8; i++) {
            if (original[i] < ACTIVE) return false;
            if (((original[i] & bit) != 0) == side) {
                // Accept a compact cluster without waiting for another
                // packet. Otherwise require a longer observed rise.
                if (low || side) return false;
                int centered = 0;
                for (int ms = at; ms < at + 8; ms++) {
                    if (original[ms] < ACTIVE || (original[ms] & OriginalAudio.SIDE_ONLY) != 0) return false;
                    if ((original[ms] & bit) != 0) centered++;
                }
                if (centered >= 6) break;
                if (at + 16 > limit) return false;
                for (int ms = at + 8; ms < at + 16; ms++) {
                    if (original[ms] < ACTIVE || (original[ms] & OriginalAudio.SIDE_ONLY) != 0) return false;
                    if ((original[ms] & bit) != 0) centered++;
                }
                if (centered < 8) return false;
                margin = 8;
                break;
            }
        }
        int gap = priorGap(at);
        int background = 0;
        int prior = -GAP, previous = -GAP;
        for (int i = at - gap; i < at; i++) {
            if (original[i] == UNKNOWN) return false;
            if (dub[i] != QUIET && !clearedByPriorEdit(base, i)) return false;
            if (rise) continue;
            if (low ? original[i] >= ACTIVE : original[i] < ACTIVE) return false;
            if (low ? original[i] <= LOW : ((original[i] & bit) != 0) == side) {
                background++;
            } else if (!low && !side) {
                // Isolated center coincidences in a diffuse bed are
                // different from a cluster within one attack window.
                if (i - prior < 8) return false;
                prior = previous;
                previous = i;
            }
        }
        if (!rise && (low || side) && background < gap - 2) return false;
        int voice = onset(dub, at, limit);
        if (voice < 0) return false;
        int end = release(ending(dub, voice, limit, cueGap(voice, limit)), limit);
        if (end <= voice || end + GAP > limit) return false;
        int last = intactRelease(end, limit);
        if (last == 0 || (original[at - 1] == QUIET && last == end + TAIL)) return false;
        int first = at;
        while (first < voice && silent(first, first + 1)) first++;
        if (original[at] < ACTIVE && detachedRise(at, voice, base)) return false;
        if (laterAttackMatchesCue(at, first)) return false;
        int target = Math.max(start, at + margin);
        if (first <= target || target - at > MAX_LAG || target >= stop) return false;
        int count = (last - first) * SAMPLES;
        short[] data = new short[count];
        for (int i = 0; i < count; i++) data[i] = sample(first * SAMPLES + i);
        write(target, last, target * SAMPLES, data);
        editedFrom = base + target;
        editedThrough = base + last;
        return true;
    }

    // A prior edit can vacate a part of this pause. Only consult the
    // edited output in its known span, and require exact digital silence.
    private boolean clearedByPriorEdit(long base, int ms) {
        if (base + ms < editedFrom || base + ms >= editedThrough) return false;
        SpeechPcm block = ms < 1000 ? output : following;
        if (block == null || block == (ms < 1000 ? raw : next)) return false;
        int first = (ms % 1000) * SAMPLES;
        for (int at = first; at < first + SAMPLES; at++) {
            if (block.samples[at] != 0) return false;
        }
        return true;
    }

    // Require an observed digital gap after the last weak sample.
    // A distinct following word must have its own observed pause.
    private int intactRelease(int end, int limit) {
        int last = end;
        int connected = end * SAMPLES;
        for (int ms = end; ms < limit; ms++) {
            if (!silent(ms, ms + 1)) {
                if (ms - last >= TAIL) {
                    // With less than a full pause, only separate another
                    // sustained word. A short sound can still belong to
                    // this release. Never move a suffix independently.
                    if (ms - last < OPENING_GAP || ms + GAP > limit) return 0;
                    int required = GAP;
                    if (raw.synthesized) {
                        int i = ms * SAMPLES;
                        while (i > last * SAMPLES && !spoken(i - 1)) i--;
                        if (ms * SAMPLES - i >= OPENING_GAP * SAMPLES) required = OPENING_GAP;
                    }
                    for (int i = ms; i < ms + required; i++) {
                        if (dub[i] < ACTIVE) return 0;
                    }
                    return Math.max(end + TAIL, last);
                }
                if (dub[ms] >= ACTIVE) {
                    // Keep short peaks in a continuous weak release. A
                    // second attack or even one intervening digital zero
                    // makes ownership uncertain. Leave both sounds alone.
                    if (attack(dub, ms, limit)) return 0;
                    int stop = (ms + 1) * SAMPLES;
                    while (stop > ms * SAMPLES && sample(stop - 1) == 0) stop--;
                    while (connected < stop) {
                        if (sample(connected++) == 0) return 0;
                    }
                }
                last = ms + 1;
            }
            if (ms + 1 - last == GAP) return Math.max(end + TAIL, last);
        }
        return 0;
    }

    private void classify(SpeechPcm block, int offset) {
        for (int ms = 0; ms < 1000; ms++) {
            int mask = 0, peak = 0;
            long total = 0;
            for (int part = 0; part < 4; part++) {
                long power = 0;
                int begin = ms * SAMPLES + part * (SAMPLES / 4);
                for (int i = begin; i < begin + SAMPLES / 4; i++) {
                    int x = block.spoken[i] ? block.samples[i] : 0;
                    power += x * x;
                    peak = Math.max(peak, Math.abs(x));
                }
                total += power;
                if (power >= 10000L * (SAMPLES / 4)) mask |= ACTIVE << part;
                if (power >= 25600L * (SAMPLES / 4)) mask |= OriginalAudio.CORE << part;
            }
            dub[offset + ms] = mask != 0 ? (short) mask
                    : total <= 1024L * SAMPLES && peak <= 96 ? QUIET : LOW;
        }
    }

    // MP3 encoder noise can start in the first sample of a silent lead-in.
    // Preserve sustained weak consonants. Even below half the quiet
    // threshold a rise in AC power over the local floor may be speech.
    // A DC offset alone is not such a rise.
    private int softStart(int from, int onset) {
        int weak = 0;
        long floor = 0;
        for (int ms = from; ms < onset; ms++) {
            if (dub[ms] != QUIET) return ms - weak;
            long power = 0, sum = 0;
            for (int i = 0; i < SAMPLES; i++) {
                int value = sample(ms * SAMPLES + i);
                power += value * value;
                sum += value;
            }
            if (ms - from < HEAD) floor += power;
            long ac = power * SAMPLES - sum * sum;
            boolean rise = ms - from >= HEAD && ac * HEAD > 4 * floor * SAMPLES;
            weak = power > 16L * 16 * SAMPLES || rise ? weak + 1 : 0;
            if (weak == HEAD) return ms + 1 - weak;
        }
        return onset - weak;
    }

    // A breath followed by a closed gap can belong to another word.
    // Do not pull it along or overwrite it with a later vowel.
    private boolean splitAttack(int first, int vowel) {
        int zeros = 0;
        for (int i = first * SAMPLES; i < vowel * SAMPLES; i++) {
            zeros = sample(i) == 0 ? zeros + 1 : 0;
            if (zeros == HEAD * SAMPLES) return true;
        }
        return false;
    }

    private boolean safeMargin(int target, int source, int speech) {
        for (int i = 1; i <= HEAD; i++) {
            if (target - i >= speech || original[target - i] == QUIET) continue;
            // Quiet encoder noise before the first consonant is not an
            // early syllable. Never move it over an impulse or music.
            if (original[target - i] != LOW || dub[source - i] != QUIET) return false;
        }
        return true;
    }

    private boolean separated(int at) {
        int common = Math.max(0, GAP - at);
        for (int i = Math.max(0, at - GAP); i < at; i++) {
            // The missing priming samples are outside the edit. Do
            // not count them as quiet or overwrite any recorded sound.
            if (raw.second == 0 && i >= openingGapStart && i < openingGapEnd
                    && original[i] == UNKNOWN && dub[i] == QUIET) continue;
            if (original[i] == UNKNOWN || dub[i] == UNKNOWN
                    || (original[i] >= ACTIVE && attack(original, i, at))
                    || (dub[i] >= ACTIVE && !clearedByPriorEdit(raw.second * 1000, i)
                    && attack(dub, i, at))) return false;
            if (original[i] == QUIET && dub[i] == QUIET) common++;
        }
        return common >= 40;
    }

    private static int onset(short[] levels, int from, int limit) {
        for (int i = from; i < Math.min(from + SEARCH, limit); i++) {
            if (levels[i] == UNKNOWN) break;
            if (levels[i] >= ACTIVE && attack(levels, i, limit)) return i;
        }
        return -1;
    }

    private static boolean attack(short[] values, int start, int limit) {
        int count = 0;
        for (int i = start; i < Math.min(start + 16, limit); i++) {
            if (values[i] == UNKNOWN) break;
            count += activeBins(values[i]);
        }
        return count >= 20;
    }

    // A sibilant can consist of short bursts too sparse for the rolling
    // vowel detector. Include those bursts in the time budget, never in
    // the trailing margin. Reject a release buried in ongoing sound.
    private int release(int end, int limit) {
        return release(dub, end, limit);
    }

    private static int release(short[] values, int end, int limit) {
        if (end <= 0) return end;
        int last = end;
        for (int ms = end; ms < Math.min(limit, end + 64); ms++) {
            if (values[ms] == UNKNOWN) return 0;
            if (values[ms] >= ACTIVE) last = ms + 1;
            if (ms + 1 - last >= TAIL) return last;
        }
        return 0;
    }

    private static int activeBins(short value) {
        return Integer.bitCount((value >> 2) & 15);
    }

    // With no known release, require a sustained onset above background
    // noise. A single peak inside a quieter sound is insufficient.
    private boolean clearAttack(int start, int stop) {
        int strong = 0;
        for (int i = start; i < Math.min(start + 16, stop); i++) {
            if (original[i] == UNKNOWN) break;
            if ((original[i] & OriginalAudio.STRONG) != 0) strong++;
        }
        return strong >= 4 && attack(original, start, stop);
    }

    // With no preview, a weak but uninterrupted onset is usable only
    // after a complete quiet gap in both signals. Never predict a release.
    private boolean isolatedAttack(int start, int stop) {
        if (start < GAP || start + 16 > stop) return false;
        for (int ms = start - GAP; ms < start; ms++) {
            if (original[ms] == UNKNOWN || original[ms] > LOW || dub[ms] != QUIET) return false;
        }
        // The first bin can straddle the attack. The remaining bins
        // must contain sustained activity without gaps.
        if (activeBins(original[start]) == 0) return false;
        for (int ms = start + 1; ms < start + 16; ms++) {
            if (activeBins(original[ms]) != 4) return false;
        }
        return true;
    }

    // 0 rejects a short sound. -1 means no release was observed yet.
    private static int ending(short[] levels, int from, int limit) {
        return ending(levels, from, limit, GAP);
    }

    private static int ending(short[] levels, int from, int limit, int gap) {
        return ending(levels, from, limit, gap, from);
    }

    private static int ending(short[] levels, int from, int limit, int gap, int first) {
        int last = from, active = 0, rolling = 0;
        for (int i = from; i < limit; i++) {
            if (levels[i] == UNKNOWN) break;
            rolling += activeBins(levels[i]);
            if (i >= from + 8) rolling -= activeBins(levels[i - 8]);
            // An isolated sample must not prolong a vowel or split a gap.
            if (rolling >= 20) {
                last = i - 3;
                active++;
            } else if (i - last >= gap) {
                // Both endpoints are millisecond bins belonging to the word.
                if (last - first + 1 < 140 || active < 80) return 0;
                for (int j = last + 24; j >= last - 4; j--) {
                    if (levels[j] >= ACTIVE) return j + 1;
                }
                return -1;
            }
        }
        return -1;
    }

    private boolean onePair(int start, int end, int voice, int finish, int limit) {
        int last = Math.max(end, finish);
        if (last + GAP > limit || Math.min(end, finish) - Math.max(start, voice) < 100) return false;
        // Each release has already passed its own isolation test. A
        // separate line beginning after both releases is outside the edit.
        for (int ms = Math.min(end, finish); ms < last; ms++) {
            if (original[ms] == UNKNOWN || dub[ms] == UNKNOWN) return false;
            if ((ms >= end && original[ms] >= ACTIVE && attack(original, ms, last + GAP))
                    || (ms >= finish && dub[ms] >= ACTIVE && attack(dub, ms, last + GAP))) return false;
        }
        return true;
    }

    private boolean reservedPause(int from, int to) {
        for (int ms = from; ms < to; ms++) {
            SpeechPcm block = ms < 1000 ? raw : next;
            if (original[ms] != QUIET || !block.reserved(ms % 1000)) return false;
        }
        return true;
    }

    private boolean spoken(int index) {
        if (index < 0) return false;
        if (index < SpeechPcm.RATE) return raw.spoken[index];
        if (index < 2 * SpeechPcm.RATE) return next != null && next.spoken[index - SpeechPcm.RATE];
        return terminal != null && terminal.second == raw.second + 2
                && index < 3 * SpeechPcm.RATE && terminal.spoken[index - 2 * SpeechPcm.RATE];
    }

    private boolean canFit(int start, int count, int room) {
        if (count <= room) return true;
        if (!SpeechPcm.canFit(count, room)) return false;
        int end = start + count;
        for (int at = start; at < end; ) {
            SpeechPcm block = at < SpeechPcm.RATE ? raw : at < 2 * SpeechPcm.RATE ? next : terminal;
            int offset = at % SpeechPcm.RATE;
            int take = Math.min(end - at, SpeechPcm.RATE - offset);
            if (block == null || block.compressed(offset, offset + take)) return false;
            at += take;
        }
        return true;
    }

    private boolean silent(int start, int end) {
        for (int i = start * SAMPLES; i < end * SAMPLES; i++) {
            if (sample(i) != 0) return false;
        }
        return true;
    }

    private boolean apply(int from, int to, int start, int end, int target, int length, int midpoint) {
        if (!canFit(start * SAMPLES, (end - start) * SAMPLES, length * SAMPLES)) return false;
        if (target == start && end == start + length) return false;
        // Never overwrite a low-energy consonant or a neighbouring sound.
        if (!silent(from, start - HEAD)) return false;
        int extra = 0;
        if (!silent(end + TAIL, to)) {
            if (target + length >= end || intactRelease(end, next == null ? 1000 : 2000) != to) return false;
            extra = (to - end - TAIL) * SAMPLES;
        }
        if (planning != null && length == end - start) return true;
        int dst = (target - HEAD) * SAMPLES;
        short[] fitted = cachedFit(raw, next, start, end, length, midpoint);
        if (fitted == null) fitted = fit(start, end, length, midpoint);
        if (planning != null) {
            planning.add(new Fit(raw, next, start, end, length, midpoint, fitted));
            return true;
        }
        if (extra > 0) {
            int n = fitted.length;
            fitted = Arrays.copyOf(fitted, n + extra);
            for (int i = 0; i < extra; i++) fitted[n + i] = sample((end + TAIL) * SAMPLES + i);
        }
        write(from, to, dst, fitted);
        return true;
    }

    private short[] fit(int start, int end, int length, int midpoint) {
        int src = (start - HEAD) * SAMPLES;
        int count = (end - start + HEAD + TAIL) * SAMPLES;
        short[] data = new short[count];
        for (int i = 0; i < count; i++) {
            int index = src + i;
            SpeechPcm block = index < SpeechPcm.RATE ? raw : next;
            int offset = index % SpeechPcm.RATE;
            if (block.spoken[offset]) data[i] = block.samples[offset];
        }
        // Keep the quiet pre-roll and release outside the overlap-add
        // splice. Otherwise it can fade the last voiced sample into silence.
        short[] fitted = data;
        if (length < end - start) {
            int first = HEAD * SAMPLES;
            int last = count - TAIL * SAMPLES;
            short[] body = SpeechPcm.fitAtMidpoint(Arrays.copyOfRange(data, first, last), length * SAMPLES, midpoint);
            fitted = Arrays.copyOf(data, first + body.length + TAIL * SAMPLES);
            System.arraycopy(body, 0, fitted, first, body.length);
            System.arraycopy(data, last, fitted, first + body.length, TAIL * SAMPLES);
        }
        return fitted;
    }

    private void write(int from, int to, int dst, short[] fitted) {
        // When Yandex supplies continuous PCM the original gain stays
        // constant, including in the quiet space left by a moved phrase.
        boolean continuous = spoken(from * SAMPLES - 1) && spoken(to * SAMPLES);
        if (from < 1000 && output == raw) output = raw.copy();
        if (to > 1000 && following == next) following = next.copy();
        if (to > 2000 && terminalOutput == terminal) terminalOutput = terminal.copy();
        // An opening repair must never compress the same region again.
        for (int i = dst; i < dst + fitted.length; ) {
            SpeechPcm block = i < SpeechPcm.RATE ? output : i < 2 * SpeechPcm.RATE ? following : terminalOutput;
            int offset = i % SpeechPcm.RATE;
            int take = Math.min(dst + fitted.length - i, SpeechPcm.RATE - offset);
            block.markCompressed(offset, offset + take);
            i += take;
        }
        for (int i = from * SAMPLES; i < to * SAMPLES; i++) {
            SpeechPcm block = i < SpeechPcm.RATE ? output : i < 2 * SpeechPcm.RATE ? following : terminalOutput;
            int at = i % SpeechPcm.RATE;
            boolean use = i >= dst && i - dst < fitted.length;
            block.samples[at] = use ? fitted[i - dst] : 0;
            block.spoken[at] = use || continuous;
            if (use) block.clearRecovery(at);
        }
    }

    // Walk backwards to the last sustained 5 ms of activity in an
    // 8 ms window. Inspect the following 25 ms for an unvoiced release.
    // A later, isolated click must not extend the original speech.
    private static int terminalRelease(short[] levels, int first, int stop, int bit) {
        int window = 0;
        for (int ms = stop - 1; ms >= first; ms--) {
            for (int part = 3; part >= 0; part--) {
                window = (window << 1) | ((levels[ms] & (bit << part)) != 0 ? 1 : 0);
                if (Integer.bitCount(window) < 20) continue;
                int center = ms * 4 + part + 16;
                for (int q = Math.min(stop * 4 - 1, center + 100); q >= ms * 4; q--) {
                    if ((levels[q / 4] & (bit << (q % 4))) != 0) return q / 4 + 1;
                }
            }
        }
        return first;
    }

    // When a whole line can move without stretching, compare the
    // releases at both levels. Matching soft endings need no speed-up.
    private int pairedDeadline(int speech, int deadline, int translation, int vowel, int end) {
        int core = beforeDecay(speech, deadline);
        if (core < deadline && translation == vowel && end - translation == deadline - speech
                && terminalRelease(dub, translation, end, OriginalAudio.CORE) - translation == core - speech) {
            return deadline;
        }
        return core;
    }

    // A fading release can obscure the last syllable. Recheck the
    // last 64 ms plus the 25 ms release at a second level (about
    // 4 dB louder). A longer soft syllable keeps its own deadline.
    private int beforeDecay(int first, int release) {
        // Include the entire analysis window before the candidate edge.
        int fade = 64 + 25;
        int start = Math.max(first, release - fade - 8 - 25);
        int core = terminalRelease(original, start, release, OriginalAudio.CORE);
        if (core <= start || release - core > fade) return release;
        // A new quiet syllable after a break is not a fading vowel.
        int quiet = 0;
        for (int ms = core; ms < release; ms++) {
            quiet = original[ms] == QUIET ? quiet + 1 : 0;
            if (quiet >= TAIL) return release;
        }
        return core;
    }

    private boolean matchedFade(int first, int release) {
        int core = beforeDecay(first, release);
        // An unchanged deadline can also mean a weak or disconnected
        // ending. Require a real strong release on both tracks.
        if (core == release && terminalRelease(original, first, release, OriginalAudio.CORE) != release) {
            return false;
        }
        if (terminalRelease(dub, first, release, OriginalAudio.CORE) != core) return false;
        int start = onset(original, first, release);
        return start > first && start == onset(dub, first, release)
                && ending(original, start, release) < 0 && ending(dub, start, release) < 0;
    }

    // A native end marker is useful only after the very same decoder
    // buffers have reached the sink and the remaining window is continuous.
    // A loading stall or a gap between queued packets is never an ending.
    void finish(OriginalAudio audio, long us, long durationMs) {
        finish(audio, us, durationMs, null);
    }

    void finish(OriginalAudio audio, long us, long durationMs, SpeechPcm tailBlock) {
        long last = audio.confirmedEnd();
        if (last <= 0 || durationMs <= 0 || Math.abs(durationMs - last) > 250) return;
        long base = raw.second * 1000;
        int limit = next == null ? 1000 : 2000;
        if (next != null && tailBlock != null && tailBlock.second == raw.second + 2
                && Math.max(durationMs, last) > base + 2000) {
            if (terminal != tailBlock) {
                terminal = terminalOutput = tailBlock;
                classify(terminal, 2000);
            }
            limit = 3000;
        }
        int stop = (int) (last - base);
        int end = (int) (durationMs - base);
        int first = (int) (Math.max(editedThrough, (us + 999) / 1000) - base);
        if (first < 0 || stop > limit || end > limit || first + 100 >= Math.min(stop, end)) return;
        audio.levels(base, original);
        for (int i = first; i < stop; i++) {
            if (original[i] == UNKNOWN) {
                fitToCutoff(first, stop, end);
                return;
            }
        }
        int release = terminalRelease(original, first, stop, ACTIVE);
        // A silent original gives us no speech boundary. Its last
        // output frame is still a hard limit for the translated track.
        int deadline = Math.min(end, stop);
        int voiced = terminalRelease(dub, first, end, ACTIVE);
        if (voiced <= first) {
            fitToCutoff(first, stop, end);
            return;
        }
        if (release > first + 100 && stop - release >= 20) {
            int core = beforeDecay(first, release);
            // A guard must not make an otherwise feasible phrase exceed
            // the rate cap. Keep the actual release as the hard deadline.
            int slack = core - first - SpeechPcm.minimumLength(voiced - first);
            deadline = Math.min(deadline, core - Math.max(0, Math.min(4, slack)));
        }
        int lastBurst = Math.min(end, voiced + TAIL);
        for (int ms = voiced; ms < lastBurst; ms++) {
            if (dub[ms] >= ACTIVE) voiced = ms + 1;
        }
        int tail = end * SAMPLES;
        while (tail > voiced * SAMPLES && sample(tail - 1) == 0) tail--;
        // Avoid fitting a fade twice. When both tracks agree on the attack,
        // strong release and softer ending of a single burst, keep the entire
        // unplayed waveform, including samples below the activity threshold.
        if (voiced == release && deadline < voiced && tail <= stop * SAMPLES
                && matchedFade(first, release)) {
            editedFrom = base + first;
            editedThrough = durationMs;
            return;
        }
        if (alignFinalAttack(first, end, stop, release, voiced, tail, deadline)) return;
        if (voiced <= deadline && tail <= stop * SAMPLES) return;

        // Even a short silent gap can separate two words. Keep the
        // quieter onset after the gap with the word being fitted.
        int begin = voiced, gap = 0;
        for (int i = voiced - 1; i >= first; i--) {
            if (dub[i] != QUIET) {
                begin = i;
                gap = 0;
            } else if (++gap >= 40) break;
        }
        if (gap >= 40 && resolveOverlap(first, begin, voiced, deadline, tail, end, stop)) return;
        // An internal break in a synthesized sentence can leave too
        // little time for the last word. Include a continuous, verified
        // quiet prefix in the fit. Do not discard even the quiet samples.
        if (raw.synthesized && deadline > begin && !SpeechPcm.canFit(voiced - begin, deadline - begin)) {
            // If both speakers are already talking, an internal breath
            // can fall after the next original onset. Preserve the whole
            // break and fit the two unplayed parts to that onset.
            if (begin > first + GAP && original[first] >= ACTIVE && dub[first] >= ACTIVE) {
                int priorEnd = ending(original, first, begin);
                int onset = priorEnd > first ? onset(original, priorEnd + GAP, begin) : -1;
                int pause = begin;
                while (pause > first && dub[pause - 1] == QUIET) pause--;
                if (onset > first && begin - onset > MAX_LAG && sustainedAttack(onset, deadline)
                        && begin - pause >= 40 && begin - pause < GAP
                        && ending(original, onset, deadline) < 0) {
                    int split = (begin - HEAD) * SAMPLES;
                    if (fitParts(first, onset, voiced, deadline, tail, end, stop, split, split)) return;
                }
            }
            while (begin > first && original[begin - 1] == QUIET && dub[begin - 1] == QUIET) begin--;
        }
        // No advance into another line. Keep the onset and all samples
        // after the audible release, including a weak final consonant.
        int target = begin;
        // With a confirmed end, move the whole unplayed last line before
        // considering acceleration. Preserve its complete weak release.
        // A weak decay can make the energy estimate impossible on its
        // own. Never use an earlier attack to justify an extra speed-up.
        if (gap >= 40 && voiced > deadline && begin > first && limit <= 2000
                && SpeechPcm.canFit(voiced - begin, deadline - begin)
                && tail <= stop * SAMPLES
                && ending(dub, begin, voiced) < 0) {
            int onset = first;
            while (onset < begin && silent(onset, onset + 1)) onset++;
            for (int at = Math.max(first, GAP); at + ROUNDING < onset; at++) {
                if (original[at] <= QUIET || !softRise(at, stop, base)) continue;
                if (begin - onset <= MAX_LAG && !splitAttack(onset, begin)
                        && !detachedRise(at, begin, base) && !laterAttackMatchesCue(at, onset)
                        && ending(original, at, release) < 0) {
                    begin = onset;
                    target = at + ROUNDING;
                }
                break;
            }
        }
        int length = Math.min(deadline - target, voiced - begin);
        if (length < 100 || !SpeechPcm.canFit(voiced - begin, length)) return;
        int extra = Math.max(0, tail - voiced * SAMPLES);
        int budget = Math.min(length * SAMPLES, (stop - target) * SAMPLES - extra);
        if (budget < 100 * SAMPLES || !canFit(begin * SAMPLES, (voiced - begin) * SAMPLES, budget)) return;
        short[] body = new short[(voiced - begin) * SAMPLES];
        for (int i = 0; i < body.length; i++) body[i] = sample(begin * SAMPLES + i);
        short[] fitted = Arrays.copyOf(SpeechPcm.fit(body, budget), budget + extra);
        for (int i = 0; i < extra; i++) fitted[budget + i] = sample(voiced * SAMPLES + i);
        write(target, end, target * SAMPLES, fitted);
        editedFrom = base + target;
        editedThrough = durationMs;
    }

    // Without a reliable pair there is no permission to borrow a pause.
    // Only the confirmed earlier media cutoff can force a fit. Keep the
    // first nonzero sample fixed and include even a sub-threshold release.
    private void fitToCutoff(int first, int stop, int end) {
        int cut = stop * SAMPLES;
        int last = end * SAMPLES;
        while (last > cut && sample(last - 1) == 0) last--;
        if (last <= cut) return;
        int start = first * SAMPLES;
        while (start < cut && sample(start) == 0) start++;
        int budget = cut - start;
        if (budget < 100 * SAMPLES || !canFit(start, last - start, budget)) return;
        short[] data = new short[last - start];
        for (int i = 0; i < data.length; i++) data[i] = sample(start + i);
        write(start / SAMPLES, end, start, SpeechPcm.fit(data, budget));
        editedFrom = raw.second * 1000 + start / SAMPLES;
        editedThrough = raw.second * 1000 + end;
    }

    // A soft consonant can lead the louder vowel. Keep its onset
    // if the same continuous burst gains strength within 40 ms.
    private boolean sustainedAttack(int speech, int deadline) {
        if (clearAttack(speech, deadline)) return true;
        for (int ms = speech + 1; ms <= Math.min(speech + 40, deadline - 1); ms++) {
            if (original[ms] == QUIET || !attack(original, ms, deadline)) return false;
            if (clearAttack(ms, deadline)) return true;
        }
        return false;
    }

    // A previous translation can still be playing when the last speaker
    // starts. If both voices have distinct boundaries, fit only the unplayed
    // suffix of that line. Keep the final word at its natural speed
    // unless even the corrected onset leaves too little time.
    private boolean resolveOverlap(int first, int begin, int voiced, int deadline, int tail, int end, int stop) {
        if (begin <= first + GAP || dub[first] < ACTIVE) return false;
        int speech = onset(original, first, begin);
        // After a seek, the preview may start inside the previous word.
        // Its release can be too short for ending(). Require a complete
        // low-energy gap before considering the next sustained attack.
        if (speech == first && ending(original, first, begin) == 0) {
            int low = 0;
            for (int ms = first; ms < begin; ms++) {
                if (original[ms] < ACTIVE) {
                    low++;
                } else {
                    if (low >= GAP && attack(original, ms, begin)) {
                        speech = ms;
                        break;
                    }
                    low = 0;
                }
            }
        }
        if (speech < first + 100 || begin - speech <= MAX_LAG || speech + 140 > deadline
                || ending(original, speech, deadline) >= 0) return false;
        if (!sustainedAttack(speech, deadline)) return false;
        int quiet = 0;
        for (int i = first; i < speech; i++) {
            if (original[i] == QUIET) quiet++;
        }
        int word = onset(dub, begin, Math.min(voiced, begin + 80));
        if (quiet < 80 || word < 0 || !attack(dub, word, voiced)) return false;
        int shift = begin - speech;
        if (voiced - shift > deadline && !SpeechPcm.canFit(voiced - begin, deadline - begin))
            return fitBoth(first, begin, speech, voiced, deadline, tail, end, stop);
        if (voiced - shift > deadline || deadline - voiced + shift > EARLY_END - 4
                || tail > (stop + shift) * SAMPLES) return false;
        int previous = begin - 1;
        while (previous > first && dub[previous - 1] == QUIET) previous--;
        if (previous <= speech || !attack(dub, first, previous)) return false;
        int count = (previous - first + HEAD) * SAMPLES;
        if (!safeMargin(speech, begin, speech)) return false;
        int attack = (begin - HEAD) * SAMPLES;
        // Keep a few extra milliseconds of encoder noise or aspiration.
        for (int i = (begin - TAIL) * SAMPLES; i < attack; i++) {
            if (sample(i) != 0) {
                attack = i;
                break;
            }
        }
        int room = attack - (shift + first) * SAMPLES;
        // Guard the entire pre-roll, including the low-level extension.
        for (int i = attack / SAMPLES - shift; i < speech - HEAD; i++) {
            if (original[i] != QUIET) return false;
        }
        if (room < 100 * SAMPLES || !canFit(first * SAMPLES, count, room)) return false;
        // A low-energy interval is not sufficient evidence that it can
        // be removed. Discard only exact digital silence between words.
        for (int i = first * SAMPLES + count; i < attack; i++) {
            if (sample(i) != 0) return false;
        }
        short[] prior = new short[count];
        for (int i = 0; i < count; i++) prior[i] = sample(first * SAMPLES + i);
        short[] combined = Arrays.copyOf(SpeechPcm.fit(prior, room), room + tail - attack);
        for (int i = attack; i < tail; i++) combined[room + i - attack] = sample(i);
        write(first, end, first * SAMPLES, combined);
        editedFrom = raw.second * 1000 + first;
        editedThrough = raw.second * 1000 + end;
        return true;
    }

    // An extended digital gap can leave two unfinished phrases at
    // the end. Retain both sides of the gap, including low-level noise.
    private boolean fitBoth(int first, int begin, int speech, int voiced, int deadline, int tail, int end, int stop) {
        int right = begin * SAMPLES;
        for (int i = right - TAIL * SAMPLES; i < right; i++) {
            if (sample(i) != 0) {
                right = i;
                break;
            }
        }
        int left = right;
        while (left > first * SAMPLES && sample(left - 1) == 0) left--;
        return right - left >= 40 * SAMPLES
                && fitParts(first, speech, voiced, deadline, tail, end, stop, left, right);
    }

    private boolean fitParts(int first, int speech, int voiced, int deadline, int tail, int end, int stop,
                             int left, int right) {
        int prior = left - first * SAMPLES;
        int count = voiced * SAMPLES - right;
        if (prior < 100 * SAMPLES || count < 100 * SAMPLES || !attack(dub, first, left / SAMPLES)) return false;
        int target = Math.max(speech * SAMPLES, first * SAMPLES + SpeechPcm.minimumLength(prior));
        int extra = tail - voiced * SAMPLES;
        int room = Math.min(deadline * SAMPLES, stop * SAMPLES - extra) - target;
        if (target > (speech + MAX_LAG) * SAMPLES || !canFit(right, count, room) || room < 100 * SAMPLES) return false;
        int before = Math.min(prior, target - first * SAMPLES);
        if (!canFit(first * SAMPLES, prior, before)) return false;
        short[] a = new short[prior];
        short[] b = new short[count];
        for (int i = 0; i < prior; i++) a[i] = sample(first * SAMPLES + i);
        for (int i = 0; i < count; i++) b[i] = sample(right + i);
        a = SpeechPcm.fit(a, before);
        b = SpeechPcm.fit(b, room);
        int offset = target - first * SAMPLES;
        short[] data = Arrays.copyOf(a, offset + b.length + extra);
        System.arraycopy(b, 0, data, offset, b.length);
        for (int i = 0; i < extra; i++) data[offset + b.length + i] = sample(voiced * SAMPLES + i);
        write(first, end, first * SAMPLES, data);
        editedFrom = raw.second * 1000 + first;
        editedThrough = raw.second * 1000 + end;
        return true;
    }

    // A final sentence can span three PCM blocks. Match its attack
    // before fitting the release, even when the release already fits.
    private boolean alignFinalAttack(int first, int end, int stop, int release,
                                     int voiced, int tail, int deadline) {
        if (stop - release < 20 || release >= end || voiced > stop) return false;
        int quiet = 0, start = voiced;
        for (int i = voiced - 1; i >= first; i--) {
            if (original[i] >= ACTIVE || dub[i] >= ACTIVE) {
                start = i;
                quiet = 0;
            } else if (++quiet == GAP) break;
        }
        // A seek can land in the final pause. Only use the shorter
        // history on the first packet, with measured silence before
        // both attacks and a continuous, confirmed decoder ending.
        boolean cropped = quiet < GAP;
        if (cropped) {
            // The same line can be both the opening and the ending.
            // At PTS zero the observed opening gap is the whole prefix.
            // A seek into an existing pause still needs a synthesis cue.
            boolean fullPrefix = firstPacket && first == 0 && quiet >= OPENING_GAP;
            if (!afterSeek || (!raw.synthesized && !fullPrefix)
                    || start - first != quiet || quiet < 20) return false;
            int common = 0;
            for (int ms = first; ms < start; ms++) {
                if (dub[ms] != QUIET) return false;
                if (original[ms] == QUIET) common++;
            }
            if (2 * common < quiet) return false;
        } else if (!separated(start)) return false;
        if (start + 140 > voiced) return false;
        int voice = onset(dub, start, voiced);
        int speech = onset(original, start, release);
        if (voice < 0 || speech < 0 || speech + 100 > voiced || voiced - voice < 140) return false;
        // A long, weak release can hide the real end of a word.
        // For a short recorded opening, move the entire waveform
        // at natural speed or leave it to normal end handling.
        // Keep both cases separate from any later attack.
        boolean opening = cropped && !raw.synthesized;
        if (voice > speech && (opening ? clearAttack(speech, release)
                : tail > (voiced + TAIL) * SAMPLES && !SpeechPcm.canFit(voiced - voice, deadline - speech))
                && ending(original, speech, release) < 0 && ending(dub, voice, voiced) < 0) {
            int onset = speech * SAMPLES;
            while (onset < voice * SAMPLES && sample(onset) == 0) onset++;
            int target = (speech + ROUNDING) * SAMPLES;
            if (onset > target && tail - onset <= stop * SAMPLES - target
                    && silent(first, speech)) {
                if (opening) {
                    int finish = target + tail - onset;
                    if (finish < (release - EARLY_END) * SAMPLES) return false;
                    for (int ms = release; ms * SAMPLES < finish; ms++) {
                        if (original[ms] != QUIET) return false;
                    }
                }
                boolean later = false;
                for (int ms = voiced + TAIL; ms < end; ms++) {
                    if (dub[ms] >= ACTIVE && attack(dub, ms, end)) later = true;
                }
                if (!later) {
                    short[] data = new short[tail - onset];
                    for (int i = 0; i < data.length; i++) data[i] = sample(onset + i);
                    write(speech, end, target, data);
                    editedFrom = raw.second * 1000 + speech;
                    editedThrough = raw.second * 1000 + end;
                    return true;
                }
            }
        }
        if (opening || !clearAttack(speech, release)) return false;
        if (ending(original, speech, release) >= 0 || ending(dub, voice, voiced) >= 0) return false;
        if (voice - speech > ROUNDING) {
            if (voice + 100 > release) return false;
            // A lone click in the release stays with the word. Never
            // move a later syllable as part of the trailing quiet.
            for (int i = voiced; i < end; i++) {
                if (dub[i] >= ACTIVE && (i - voiced >= 25 || attack(dub, i, end))) return false;
            }
            return advanceLastWord(first, voice, speech, voiced, deadline, release, tail, end, stop);
        }
        if (cropped) return false;
        for (int i = voiced; i < end; i++) if (dub[i] >= ACTIVE) return false;
        int shift = speech - voice;
        if (shift <= 0 || voiced > deadline || tail > stop * SAMPLES || release - voiced <= 10
                || voiced + shift > release || release - voiced - shift > EARLY_END) return false;
        int extra = tail - voiced * SAMPLES;
        int room = (Math.min(stop, end) - voiced - shift) * SAMPLES;
        if (!canFit(voiced * SAMPLES, extra, room)) return false;
        int begin = voice - HEAD;
        int count = (voiced - begin) * SAMPLES;
        short[] data = new short[count + Math.min(extra, room)];
        for (int i = 0; i < count; i++) data[i] = sample(begin * SAMPLES + i);
        short[] post = new short[extra];
        for (int i = 0; i < extra; i++) post[i] = sample(voiced * SAMPLES + i);
        post = SpeechPcm.fit(post, room);
        System.arraycopy(post, 0, data, count, post.length);
        write(begin, end, (begin + shift) * SAMPLES, data);
        editedFrom = raw.second * 1000 + begin;
        editedThrough = raw.second * 1000 + end;
        return true;
    }

    // Reclaim the gap between the two attacks. Keep the soft lead-in
    // and all samples following the release outside the time stretch.
    private boolean advanceLastWord(int first, int voice, int speech, int voiced, int deadline, int release,
                                    int tail, int end, int stop) {
        // The rolling detector can see the vowel after a weak
        // consonant. Keep that consonant with the word. Only a
        // continuous quiet prefix can be reclaimed.
        int attack = speech;
        while (attack < voice && dub[attack] == QUIET) attack++;
        if (voice - attack > 64 || attack - speech <= ROUNDING) return false;
        int begin = Math.min(voice - TAIL, attack);
        while (begin > speech && !silent(begin - 1, begin)) begin--;
        if (voice - begin > 64) return false;
        // A seek may leave a shorter quiet window than the weak prefix.
        // Neither read nor write before the first unplayed millisecond.
        int from = Math.max(first, speech - (attack - begin));
        // A quiet consonant is part of the word. If it fits at natural
        // speed, align its first occupied bin instead of the loud vowel.
        // Preserve isolated ticks in the pre-roll, but only a connected
        // consonant can set the start of speech. Walk back from the attack.
        int sound = attack;
        while (sound > begin && !silent(sound - 1, sound)) sound--;
        int latest = Math.min(deadline - (voiced - begin),
                stop - ((tail + SAMPLES - 1) / SAMPLES - begin));
        from = Math.max(from, Math.min(speech - (sound - begin), latest));
        // If there is no quiet room for a consonant, start the
        // pre-roll on the first original sample instead.
        for (int ms = from; ms < speech; ms++) if (original[ms] != QUIET) from = ms + 1;
        if (!silent(from, begin)) return false;
        int head = voice - begin;
        int prefixMs = raw.synthesized && head > MAX_LAG && softRumble(begin, voice)
                ? MAX_LAG - HEAD : head;
        if (prefixMs < head) {
            int hum = head - TAIL;
            prefixMs = Math.max(prefixMs, TAIL + SpeechPcm.minimumLength(hum));
            if (!canFit(begin * SAMPLES, hum * SAMPLES, (prefixMs - TAIL) * SAMPLES)) prefixMs = head;
        }
        int target = from + prefixMs;
        int extra = tail - voiced * SAMPLES;
        int room = Math.min((deadline - target) * SAMPLES, (stop - target) * SAMPLES - extra);
        int length = (voiced - voice) * SAMPLES;
        // A weak original can fall below the detector before the end of
        // its syllable. If that estimate is impossible, keep the full line
        // at its natural rate whenever the actual media cutoff permits it.
        if (room >= 100 * SAMPLES && !SpeechPcm.canFit(length, room) && target + (voiced - voice) <= stop
                && tail <= (stop + voice - target) * SAMPLES) room = length;
        if (room < 100 * SAMPLES || !canFit(voice * SAMPLES, length, room)
                || (release - target - EARLY_END) * SAMPLES > Math.min(room, length)) return false;
        short[] body = new short[length];
        for (int i = 0; i < length; i++) body[i] = sample(voice * SAMPLES + i);
        body = SpeechPcm.fit(body, room);
        int prefix = prefixMs * SAMPLES;
        short[] data = new short[prefix + body.length + extra];
        int lead = 0;
        if (prefixMs < head) {
            // Fit only the low-frequency lead-in. Never splice the
            // consonant immediately before the vowel or the vowel itself.
            short[] hum = new short[(head - TAIL) * SAMPLES];
            for (int i = 0; i < hum.length; i++) hum[i] = sample(begin * SAMPLES + i);
            hum = SpeechPcm.fit(hum, (prefixMs - TAIL) * SAMPLES);
            System.arraycopy(hum, 0, data, 0, hum.length);
            lead = hum.length;
        }
        for (int i = lead; i < prefix; i++) data[i] = sample(voice * SAMPLES - prefix + i);
        System.arraycopy(body, 0, data, prefix, body.length);
        for (int i = 0; i < extra; i++) data[prefix + body.length + i] = sample(voiced * SAMPLES + i);
        write(from, end, from * SAMPLES, data);
        editedFrom = raw.second * 1000 + from;
        editedThrough = raw.second * 1000 + end;
        return true;
    }

    // A synthesized clip can start with a very soft bass oscillation.
    // Require both polarities, small steps and low first-difference
    // energy. A fricative, impulse or constant offset keeps its duration.
    private boolean softRumble(int start, int voice) {
        int previous = sample(start * SAMPLES);
        int low = 0, high = 0;
        long energy = 0, difference = 0;
        for (int i = start * SAMPLES; i < (voice - TAIL) * SAMPLES; i++) {
            int value = sample(i);
            int delta = value - previous;
            if (Math.abs(value) > 160 || Math.abs(delta) > 12) return false;
            low = Math.min(low, value);
            high = Math.max(high, value);
            energy += value * value;
            difference += delta * delta;
            previous = value;
        }
        if (low >= -64 || high <= 64 || difference * 400 >= energy) return false;
        // Require a distinct rise into the next sound. A quiet voice
        // throughout the clip should keep its full attack.
        int threshold = 10 * Math.max(-low, high);
        for (int i = voice * SAMPLES; i < (voice + 20) * SAMPLES; i++) {
            if (Math.abs((int) sample(i)) >= threshold) return true;
        }
        return false;
    }

    private short sample(int i) {
        if (!spoken(i)) return 0;
        SpeechPcm block = i < SpeechPcm.RATE ? raw : i < 2 * SpeechPcm.RATE ? next : terminal;
        return block.samples[i % SpeechPcm.RATE];
    }
}
