/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/** Decode each voice at its natural speed. All line positions are in media time. */
final class GoogleSpeech implements TranslationMixer.Source {
    interface Synthesis {
        byte[] get(int index, TranscriptSegment line) throws Exception;
    }

    // The renderer can already be waiting at the new position while the UI
    // still reports the old play head. Keep this separate from prefetch time.
    private record Demand(String id, String voice, String lang, int index, long start, String text) {}
    private static final AtomicReference<Demand> pending = new AtomicReference<>();

    static int requestedIndex(String id, List<TranscriptSegment> lines, String voice, String lang) {
        Demand d = pending.get();
        if (d == null || !d.id.equals(id) || !d.voice.equals(voice) || !d.lang.equals(lang)
                || d.index >= lines.size()) return -1;
        TranscriptSegment line = lines.get(d.index);
        if (line.startMs != d.start || !line.text.equals(d.text)
                || TranscriptFetcher.isSpokenLanguageDifferent(lang, line.lang)
                || !TtsCache.notCached(id, d.index, voice, lang, line.text)) return -1;
        return d.index;
    }

    // The same Edge request can still be in flight at the local retry
    // deadline. Keep that request on the shared clock, but never extend
    // the renderer stall limit or wait longer on an idle or stale queue.
    boolean waitForEdge(long elapsed, int index, TranscriptSegment line) {
        if (TtsPrefetcher.unavailable(videoId, voice, lang)) return false;
        return elapsed < 12_000_000_000L || (elapsed < TranslationMixer.STALL_NANOS
                && TtsPrefetcher.fetching(videoId, index, line.startMs, voice, lang, line.text));
    }

    private final String videoId, lang, voice;
    private final Synthesis system;
    private final LinkedHashMap<Integer, Clip> recent = new LinkedHashMap<>();
    private volatile List<TranscriptSegment> lines;
    private final DoubleSupplier maxRate;
    private long returnedUntil;
    private PreparedSpeech ending;
    private long endingStart, endingCutoff;
    private List<TranscriptSegment> endingSnapshot;
    private final LinkedHashMap<Integer, short[]> prepared = new LinkedHashMap<>();
    private List<TranscriptSegment> preparedFor;

    // Plan ready, non-overlapping translations together. No additional network
    // requests. Bound the size and time of optional local synthesis. The
    // worker reuses its decoded samples if planning cannot help.
    private PreparedSpeech planEnding(List<TranscriptSegment> batch, int first,
                                      long lower, long cutoff, long duration, BooleanSupplier stale) throws Exception {
        int count = batch.size() - first;
        long start = batch.get(first).startMs;
        // Caption duration is display time. A final caption can remain
        // visible past the last audio frame. Only clamp its time budget:
        // all synthesized samples are still required.
        if (count > 6 || cutoff <= start || cutoff - start > 20000
                || batch.get(batch.size() - 1).endMs < duration) return null;
        long end = start;
        for (int i = first; i < batch.size(); i++) {
            TranscriptSegment line = batch.get(i);
            // The group must be ordered. Check acoustic space separately.
            if (line.startMs < end || line.endMs <= line.startMs
                    || line.startMs >= cutoff || (line.endMs > duration && i + 1 < batch.size())
                    || TranscriptFetcher.isSpokenLanguageDifferent(lang, line.lang)
                    || TranscriptTranslator.isAwaitingTranslationAt(i, line.startMs, line.text)
                    || (system == null && TtsCache.notCached(videoId, i, voice, lang, line.text))) return null;
            end = line.endMs;
        }
        long began = System.nanoTime();
        var group = new java.util.ArrayList<PreparedSpeech.Cue>();
        int total = 0;
        boolean shortage = false;
        for (int i = first; i < batch.size(); i++) {
            if (stale.getAsBoolean() || System.nanoTime() - began >= 2_000_000_000L) return null;
            TranscriptSegment line = batch.get(i);
            short[] raw = prepared.get(i);
            if (raw == null) {
                try {
                    byte[] bytes = system == null ? TtsCache.get(videoId, i, voice, lang, line.text)
                            : system.get(i, line);
                    if (bytes == null || bytes.length == 0) return null;
                    raw = decode(bytes);
                } catch (InterruptedException ex) {
                    throw ex;
                } catch (Exception ex) {
                    if (i == first) throw ex;
                    return null;
                }
                if (raw.length == 0 || raw.length > 30 * SpeechPcm.RATE) return null;
                prepared.put(i, raw);
            }
            total += raw.length;
            if (total > 30 * SpeechPcm.RATE) return null;
            long begin = line.startMs * 24, stop = Math.min(line.endMs, cutoff) * 24;
            shortage |= raw.length > stop - begin;
            long pauseEnd = stop;
            if (i + 1 < batch.size() && raw.length > stop - begin) {
                long next = batch.get(i + 1).startMs;
                pauseEnd = original.quietUntil(line.endMs, next) * 24;
            }
            // Never start so early that the natural first half itself
            // would finish before the original midpoint.
            long lead = Math.max(0, raw.length / 2 - (stop - begin) / 2);
            long floor = original.silentFrom(Math.max(lower, (begin - lead) / 24), line.startMs) * 24;
            group.add(new PreparedSpeech.Cue(begin, stop, raw, pauseEnd, Math.max(floor, begin - lead)));
        }
        // Do not disturb ordinary lines. Never advance into unplanned audio.
        if (!shortage) return null;
        long available = Math.min(lower, start);
        return PreparedSpeech.prepare(group, available * 24, cutoff * 24, true, stale);
    }

    private short[] decode(byte[] bytes) throws IOException {
        short[] raw = system != null ? wave(bytes) : edge(bytes);
        int first = SpeechPcm.synthesisStart(raw);
        int last = first == raw.length ? first : raw.length - SpeechPcm.trailingPadding(raw);
        return first == 0 && last == raw.length ? raw : Arrays.copyOfRange(raw, first, last);
    }
    private record Clip(String text, long cue, long earliest, long cueEnd, long deadline,
                        long start, float rateLimit, short[] data, int compressedFrom) {
        long occupiedUntil() {
            return start + (data.length + 23L) / 24;
        }
    }

    GoogleSpeech(String videoId, String lang, String voice, Synthesis system,
                 List<TranscriptSegment> lines, DoubleSupplier maxRate) {
        this.videoId = videoId;
        this.lang = lang;
        this.voice = voice;
        this.system = system;
        this.lines = lines;
        this.maxRate = maxRate;
    }

    void update(List<TranscriptSegment> lines) {
        this.lines = lines;
    }

    private final OriginalAudio original = new OriginalAudio();

    @Override public OriginalAudio originalAudio() { return original; }

    @Override public void close() {
        recent.clear();
        prepared.clear();
        ending = null;
        endingSnapshot = preparedFor = null;
    }

    @Override public SpeechPcm load(long second) throws Exception {
        return load(second, () -> false);
    }

    @Override public SpeechPcm load(long second, BooleanSupplier obsolete) throws Exception {
        SpeechPcm block = new SpeechPcm(second, true);
        long from = second * 1000;
        List<TranscriptSegment> snapshot = lines;
        // Read the current setting once per window, including after a seek.
        float rate = (float) maxRate.getAsDouble();
        float limit = Float.isFinite(rate) ? Math.max(1, Math.min(SpeechPcm.MAX_RATE, rate)) : 1;
        int low = 0, high = snapshot.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (snapshot.get(mid).endMs <= from) low = mid + 1;
            else high = mid;
        }
        // The preceding clip can have a final syllable in this gap even
        // when its original cue ended in the previous second.
        if (low > 0 && low < snapshot.size() && snapshot.get(low).startMs > from) low--;
        long duration = app.morphe.extension.youtube.shared.VideoInformation.getVideoLength();
        // A group already in flight must keep its original sample mapping.
        // Changing its start after the first write would skip or replay PCM.
        long videoEnd = duration > 0 ? original.planningDeadline(duration) : duration;
        if (preparedFor != snapshot) {
            prepared.clear();
            preparedFor = snapshot;
        }
        if (ending != null) {
            if (endingSnapshot != snapshot || endingCutoff != duration || limit < SpeechPcm.MAX_RATE) {
                ending = null;
            } else if (from >= endingStart && from < endingCutoff) {
                if (obsolete.getAsBoolean()) return null;
                SpeechPcm result = ending.load(second);
                if (snapshot != lines || obsolete.getAsBoolean()) return null;
                returnedUntil = from + 1000;
                return result;
            }
        }
        int through = low;
        for (int i = low; i < snapshot.size(); i++) {
            if (obsolete.getAsBoolean()) return null;
            TranscriptSegment line = snapshot.get(i);
            long next = i + 1 < snapshot.size() ? snapshot.get(i + 1).startMs : -1;
            long cueEnd = next > line.startMs ? Math.min(line.endMs, next) : line.endMs;
            if (videoEnd > 0) cueEnd = Math.min(cueEnd, videoEnd);
            if (cueEnd <= line.startMs) continue;
            long endMs = cueEnd;
            if (next > cueEnd && (videoEnd <= 0 || next < videoEnd)) {
                endMs = original.quietUntil(cueEnd, next);
            }
            if (endMs <= from) continue;
            long previous = i == 0 ? 0 : snapshot.get(i - 1).endMs;
            Clip prior = recent.get(i - 1);
            if (prior != null && i > 0 && prior.cue == snapshot.get(i - 1).startMs
                    && prior.text.equals(snapshot.get(i - 1).text)) {
                previous = Math.max(previous, prior.occupiedUntil());
            }
            // Only consider a future line if the observed quiet reaches
            // this window. The first line may have a quiet opening too.
            long lower = returnedUntil == from ? Math.max(previous, from) : previous;
            long earliest = original.silentFrom(lower, line.startMs);
            // A lead in verified silence can start in this block even
            // when the cue itself is in the next one. Cache the same
            // schedule across that boundary, without starting a fetch.
            long floor = prior != null && i > 0 && prior.cue == snapshot.get(i - 1).startMs
                    && prior.text.equals(snapshot.get(i - 1).text) ? prior.occupiedUntil() : previous;
            long firstWritable = Math.max(from, floor);
            if (limit == SpeechPcm.MAX_RATE && videoEnd > 0
                    && (line.startMs < from + 1000 || (videoEnd - from <= 20000
                        && original.silentFrom(firstWritable, line.startMs) < from + 1000))
                    && (line.startMs >= from || (i == low && returnedUntil != from))
                    && previous <= line.startMs && !recent.containsKey(i)) {
                // A genuine seek can start inside a word. Reconstruct the
                // same absolute schedule, never restart that word at zero.
                // Do not relocate a line that has already been returned.
                int anchor = i;
                if (line.startMs < from) {
                    while (anchor > 0 && snapshot.size() - anchor < 6
                            && videoEnd - snapshot.get(anchor - 1).startMs <= 20000
                            && snapshot.get(anchor - 1).endMs <= snapshot.get(anchor).startMs
                            && !recent.containsKey(anchor - 1)) anchor--;
                }
                long deadline = original.planningDeadline(duration);
                // Keep the previous translation, including any borrowed tail.
                // Only a known, unissued interval may precede the first cue.
                long free = snapshot.get(anchor).startMs;
                if (anchor == i && free >= from) free = firstWritable;
                PreparedSpeech candidate = planEnding(snapshot, anchor, free, deadline, duration,
                        () -> lines != snapshot || obsolete.getAsBoolean());
                if (lines != snapshot || obsolete.getAsBoolean()) return null;
                if (candidate != null) {
                    if (app.morphe.extension.youtube.shared.VideoInformation.getVideoLength() != duration
                            || original.planningDeadline(duration) != deadline)
                        return null;
                    candidate.fill(block);
                    if (lines != snapshot || obsolete.getAsBoolean()) return null;
                    endingStart = Math.min(snapshot.get(anchor).startMs, from + 1000);
                    endingCutoff = duration;
                    endingSnapshot = snapshot;
                    ending = candidate;
                    returnedUntil = from + 1000;
                    return block;
                }
            }
            if (earliest >= from + 1000) break;
            through = i + 1;
            Clip clip = recent.get(i);
            if (clip != null && (clip.cue != line.startMs || !clip.text.equals(line.text))) clip = null;
            // A replay can now use silence that was unknown on the first
            // pass. Never restart a line that crossed the window boundary.
            if (clip != null && (returnedUntil != from || clip.start >= from)
                    && (clip.rateLimit != limit || clip.earliest != earliest)) {
                clip = null;
            }
            if (clip != null && (clip.cueEnd != cueEnd || clip.deadline != endMs)) {
                // A late duration update can shorten a phrase already in progress.
                // Refit only samples the renderer has not received yet.
                if (returnedUntil == from && clip.start < from && clip.deadline > from) {
                    int sent = (int) Math.min(clip.data.length, (from - clip.start) * 24);
                    short[] rest = Arrays.copyOfRange(clip.data, sent, clip.data.length);
                    int budget = (int) Math.min(rest.length, (endMs - from) * 24);
                    short[] fitted = SpeechPcm.fitDeadline(rest, budget, budget / 2);
                    short[] complete = Arrays.copyOf(clip.data, sent + fitted.length);
                    System.arraycopy(fitted, 0, complete, sent, fitted.length);
                    clip = new Clip(line.text, line.startMs, earliest, cueEnd, endMs, clip.start,
                            clip.rateLimit, complete, fitted == rest ? clip.compressedFrom : sent);
                    recent.put(i, clip);
                } else {
                    clip = null;
                }
            }
            if (clip == null && TranscriptTranslator.isAwaitingTranslationAt(i, line.startMs, line.text)) {
                if (line.startMs >= from + 1000) break;
                TranscriptTranslator.onSeek(line.startMs);
                for (int j = 0; j < 150; j++) {
                    Thread.sleep(20);
                    if (obsolete.getAsBoolean()) return null;
                    // A translation batch can also replace a line already
                    // copied into this block. Retry from one snapshot.
                    if (lines != snapshot) return null;
                    if (!TranscriptTranslator.isAwaitingTranslationAt(i, line.startMs, line.text)) break;
                }
                if (TranscriptTranslator.isAwaitingTranslationAt(i, line.startMs, line.text))
                    throw new IOException("Translation not available");
            }
            if (TranscriptFetcher.isSpokenLanguageDifferent(lang, line.lang)) continue;
            if (clip == null) {
                short[] raw = prepared.remove(i);
                if (raw == null) {
                    byte[] bytes;
                    if (system != null) {
                        bytes = system.get(i, line);
                    } else {
                        bytes = TtsCache.get(videoId, i, voice, lang, line.text);
                        if (bytes == null) {
                            if (line.startMs >= from + 1000) break;
                            Demand request = new Demand(videoId, voice, lang, i, line.startMs, line.text);
                            pending.set(request);
                            try {
                                TtsPrefetcher.triggerRescan();
                                long started = System.nanoTime();
                                while (bytes == null) {
                                    if (obsolete.getAsBoolean()) return null;
                                    List<TranscriptSegment> current = lines;
                                    if (i >= current.size() || current.get(i).startMs != line.startMs
                                            || !current.get(i).text.equals(line.text)) return null;
                                    // Check the queue outside the cache lock. The producer
                                    // takes those locks in that order. Recheck the cache
                                    // even on timeout, in case the request just completed.
                                    boolean wait = waitForEdge(System.nanoTime() - started, i, line);
                                    synchronized (TtsCache.class) {
                                        bytes = TtsCache.get(videoId, i, voice, lang, line.text);
                                        if (bytes == null) {
                                            if (!wait) break;
                                            TtsCache.class.wait(20);
                                        }
                                    }
                                }
                            } finally {
                                pending.compareAndSet(request, null);
                            }
                        }
                    }
                    if (bytes == null || bytes.length == 0) throw new IOException("Missing voice data");
                    raw = decode(bytes);
                }
                // Do not speed up or borrow quiet time just for synthetic padding.
                int nominal = (int) Math.min(raw.length, (cueEnd - line.startMs) * 24);
                int preferred = (int) Math.ceil(raw.length / (double) limit);
                // Round down. Even a fraction of a millisecond borrowed
                // past the natural midpoint can only make the fit worse.
                long needed = (raw.length / 2 - nominal / 2) / 24;
                long start = Math.max(earliest, line.startMs - needed);
                int available = (int) Math.min(raw.length, (cueEnd - start) * 24);
                if (available < preferred && endMs > cueEnd) {
                    available = (int) Math.min(preferred, (endMs - start) * 24);
                }
                if (raw.length > available) raw = reclaimSilence(raw, available);
                int midpoint = (int) ((line.startMs - start) * 24 + nominal / 2);
                short[] data = SpeechPcm.fitDeadline(raw, available, midpoint);
                clip = new Clip(line.text, line.startMs, earliest, cueEnd, endMs, start, limit,
                        data, data == raw ? data.length : 0);
                if (recent.size() >= 8) recent.remove(recent.keySet().iterator().next());
                recent.put(i, clip);
            }
            long offset = (clip.start - from) * 24;
            long begin = Math.max(0, offset);
            long end = Math.min(Math.min(SpeechPcm.RATE, (endMs - from) * 24), offset + clip.data.length);
            if (begin >= end) continue;
            System.arraycopy(clip.data, (int) (begin - offset), block.samples, (int) begin, (int) (end - begin));
            Arrays.fill(block.spoken, (int) begin, (int) end, true);
            long compressed = Math.max(begin, offset + clip.compressedFrom);
            if (compressed < end) block.markCompressed((int) compressed, (int) end);
            if (clip.occupiedUntil() > cueEnd && from + (end + 23) / 24 > cueEnd) {
                block.reservePause((int) Math.max(0, cueEnd - from), (int) ((end + 23) / 24));
            }
            block.recoverDuringPauses(clip.data, offset);
        }
        // Synthesis may have blocked while the translator published a new
        // batch. Discard only windows whose spoken lines actually changed.
        if (obsolete.getAsBoolean()) return null;
        List<TranscriptSegment> current = lines;
        if (current != snapshot) {
            if (through > current.size()) return null;
            for (int i = low; i < through; i++) {
                TranscriptSegment before = snapshot.get(i), after = current.get(i);
                if (before.startMs != after.startMs || before.endMs != after.endMs
                        || !before.text.equals(after.text) || !java.util.Objects.equals(before.lang, after.lang)) return null;
            }
        }
        returnedUntil = from + 1000;
        return block;
    }

    static short[] reclaimSilence(short[] raw, int available) throws IOException {
        if (raw.length <= available) return raw;
        return SpeechPcm.compactPause(raw, raw.length - available);
    }

    // Edge returns 24 kHz, 48 kbps mono Layer III, with 144 bytes per frame.
    static short[] edge(byte[] bytes) throws IOException {
        if (bytes.length > 6000 * 120) throw new IOException("Oversized utterance");
        YandexSpeech decoder = new YandexSpeech((pos, out, offset, length) -> {
            System.arraycopy(bytes, (int) pos, out, offset, length);
            return length;
        }, bytes.length);
        try {
            short[] result = new short[bytes.length / 144 * 576];
            for (int at = 0; at < result.length; at += SpeechPcm.RATE) {
                SpeechPcm chunk = decoder.load(at / SpeechPcm.RATE);
                System.arraycopy(chunk.samples, 0, result, at, Math.min(result.length - at, SpeechPcm.RATE));
            }
            return result;
        } finally {
            decoder.close();
        }
    }

    static short[] wave(byte[] bytes) throws IOException {
        ByteBuffer in = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (bytes.length < 44 || in.getInt(0) != 0x46464952 || in.getInt(8) != 0x45564157)
            throw new IOException("Not a WAV file");
        int rate = 0, channels = 0;
        in.position(12);
        while (in.remaining() >= 8) {
            int id = in.getInt(), size = in.getInt();
            if (size < 0 || size > in.remaining()) break;
            int pos = in.position();
            if (id == 0x20746d66 && size >= 16 && in.getShort(pos) == 1 && in.getShort(pos + 14) == 16) {
                channels = in.getShort(pos + 2);
                rate = in.getInt(pos + 4);
            } else if (id == 0x61746164 && rate >= 8000 && rate <= 96000 && (channels == 1 || channels == 2)) {
                if (size % (channels * 2) != 0) throw new IOException("Incomplete PCM frame");
                int count = size / (channels * 2);
                if (count > rate * 120) throw new IOException("Oversized utterance");
                short[] samples = new short[(int) ((long) count * SpeechPcm.RATE / rate)];
                for (int i = 0; i < samples.length; i++) {
                    int p = pos + (int) ((long) i * rate / SpeechPcm.RATE) * channels * 2;
                    samples[i] = channels == 1 ? in.getShort(p) : (short) ((in.getShort(p) + in.getShort(p + 2)) / 2);
                }
                return samples;
            }
            if (size == in.remaining()) break;
            in.position(pos + size + (size & 1));
        }
        throw new IOException("Unsupported system speech format");
    }
}
