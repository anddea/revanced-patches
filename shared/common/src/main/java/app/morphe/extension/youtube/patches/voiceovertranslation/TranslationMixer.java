/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import android.media.AudioFormat;
import android.media.AudioTrack;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.shared.VideoInformation;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.BooleanSupplier;

/** Pull speech at the renderer's media timestamp, before speed and route processing. */
final class TranslationMixer {
    interface Source {
        SpeechPcm load(long second) throws Exception;
        // A superseded wait may return null. The worker will re-read wanted.
        default SpeechPcm load(long second, BooleanSupplier obsolete) throws Exception {
            return load(second);
        }
        void close();
        default OriginalAudio originalAudio() { return null; }
    }

    // Individual sources enforce their own network, synthesis and decoder
    // timeouts. This last resort must allow a 5 s connect, 8 s read and
    // 2.5 s decode. Never hand out untranslated samples while waiting.
    static final long STALL_NANOS = 16_000_000_000L;
    private static final long OFFSET_US = 1000000000000L;
    private static volatile TranslationMixer current;
    // The Opus decoder can fill its output pool before the translation
    // request completes. Keep weak packet identities and activity only.
    private record Opening(Object player, String id, OriginalAudio audio) {}
    private static volatile Opening opening;
    private static final ThreadLocal<Pending> pending = ThreadLocal.withInitial(Pending::new);

    // The sink can keep a partially consumed buffer across calls, even across
    // a pause. Preserve its identity until the renderer presents another one.
    private static final class Pending {
        WeakReference<Object> owner = new WeakReference<>(null);
        ByteBuffer original, mixed, selected;
        long pts;
        TranslationMixer staged;
        long timeUs;
        SpeechPcm a, b;
    }

    private final Source source;
    private final SpeechAlignment alignment = new SpeechAlignment();
    private final String videoId;
    private final Runnable fallback;
    private final Thread worker;
    private volatile long wanted;
    private volatile boolean needsNext;
    private volatile SpeechPcm first, second;
    private record LastWindow(SpeechPcm previous, SpeechPcm data) {}
    private volatile LastWindow lastWindow;

    // Rebuild a missed advance on the worker, never on the audio thread.
    // A seek does not change the ordinary schedule used on a later replay.
    private static final class Entry {
        final PreparedSpeech original;
        final long sample;
        volatile SpeechPcm[] windows;

        Entry(PreparedSpeech original, long sample) {
            this.original = original;
            this.sample = sample;
        }

        SpeechPcm select(SpeechPcm block) {
            if (block == null || block.ending != original) return block;
            long index = block.second - sample / SpeechPcm.RATE;
            return index >= 0 && index < windows.length ? windows[(int) index] : block;
        }
    }

    private volatile Entry entry;

    private volatile float originalGain, speechGain;
    private long waitingSince;
    private long expectedUs = -1;
    private boolean failed;
    private volatile boolean receivedInput;
    private long firstPosition = -1, lastPosition = -1;

    private TranslationMixer(Source source, String videoId, Runnable fallback) {
        this.source = source;
        this.videoId = videoId;
        this.fallback = fallback;
        wanted = Math.max(0, VideoInformation.getVideoTime() / 1000);
        worker = new Thread(this::prepare, "RVX speech");
    }

    static void finished(Object decoder) {
        TranslationMixer mixer = current;
        if (mixer == null) {
            synchronized (TranslationMixer.class) {
                mixer = current;
                if (mixer == null) {
                    if (opening != null) opening.audio.finished(decoder);
                    return;
                }
            }
        }
        OriginalAudio audio = mixer.source.originalAudio();
        if (audio != null) audio.finished(decoder);
    }

    static void decoded(Object decoder, ByteBuffer pcm, long pts, boolean reset) {
        long us = pts >= OFFSET_US - 1000000 ? pts - OFFSET_US : pts;
        TranslationMixer mixer = current;
        if (mixer == null) {
            Object player = TranslationPlaybackController.pendingPlayer();
            if (player == null && opening == null) return;
            String id = player == null ? null : VideoInformation.getVideoId();
            synchronized (TranslationMixer.class) {
                mixer = current;
                if (mixer == null) {
                    if (id == null || id.isEmpty()) {
                        opening = null;
                        return;
                    }
                    if (opening == null || opening.player != player || !id.equals(opening.id)) {
                        opening = new Opening(player, id, new OriginalAudio());
                    }
                    opening.audio.decoded(decoder, pcm, us, reset);
                    return;
                }
            }
        }
        OriginalAudio audio = mixer.source.originalAudio();
        if (audio != null) audio.decoded(decoder, pcm, us, reset);
    }

    static long quietStart(String videoId, long lower, long start) {
        TranslationMixer mixer = current;
        if (mixer == null || !mixer.videoId.equals(videoId)) return start;
        OriginalAudio audio = mixer.source.originalAudio();
        return audio == null ? start : audio.silentFrom(lower, start);
    }

    // A cached response can beat the very first buffer on history resume.
    // Only infer a missing sink from continuous playback of this video.
    static void onProgress(long position) {
        TranslationMixer m = current;
        if (m == null || m.receivedInput || !m.videoId.equals(VideoInformation.getVideoId())) return;
        if (!VideoInformation.isPlayerPlaying() || position < 0) {
            m.lastPosition = -1;
            return;
        }
        long delta = position - m.lastPosition;
        if (m.lastPosition < 0 || delta < 0 || delta > 1000) m.firstPosition = position;
        m.lastPosition = position;
        if (position - m.firstPosition >= 3000) {
            Utils.runOnMainThread(() -> {
                if (current == m && !m.receivedInput && m.videoId.equals(VideoInformation.getVideoId())) m.fail();
            });
        }
    }

    static void start(Source source, String videoId, float original, float speech, Runnable fallback) {
        TranslationMixer old = current;
        TranslationMixer mixer = new TranslationMixer(source, videoId, fallback);
        mixer.originalGain = original;
        mixer.speechGain = speech;
        Object player = TranslationPlaybackController.pendingPlayer();
        synchronized (TranslationMixer.class) {
            if (opening != null && opening.player == player && videoId.equals(opening.id)) {
                OriginalAudio audio = source.originalAudio();
                if (audio != null) audio.takeOpening(opening.audio);
            }
            opening = null;
            current = mixer;
        }
        if (old != null) old.worker.interrupt();
        mixer.worker.start();
    }

    static boolean active(Source source) {
        TranslationMixer mixer = current;
        return mixer != null && mixer.source == source;
    }

    static void volume(Source source, float original, float speech) {
        TranslationMixer mixer = current;
        if (mixer != null && mixer.source == source) {
            mixer.originalGain = original;
            mixer.speechGain = speech;
        }
    }

    static void stop(Source source) {
        TranslationMixer mixer = current;
        if (mixer == null || mixer.source != source) return;
        current = null;
        mixer.worker.interrupt();
    }

    private void prepare() {
        long deferred = -1;
        try {
            while (current == this) {
                long n = wanted;
                Entry request = entry;
                if (request != null && request.windows == null) {
                    try {
                        request.windows = request.original.atEntry(request.sample,
                                () -> current != this || entry != request);
                    } catch (RuntimeException invalid) {
                        request.windows = new SpeechPcm[0];
                    }
                    continue;
                }
                boolean advance = first != null && first.second == n;
                if (advance && ((second != null && second.second == n + 1)
                        || (deferred == n && !needsNext))) {
                    synchronized (this) {
                        if (current == this && wanted == n && entry == request
                                && (deferred != n || !needsNext)) wait();
                    }
                    continue;
                }
                try {
                    if (advance) {
                        LastWindow last = lastWindow;
                        second = last != null && last.previous == first ? last.data
                                : source.load(n + 1, () -> wanted != n && wanted != n + 1);
                        lastWindow = null;
                        OriginalAudio audio = source.originalAudio();
                        if (audio != null && current == this && wanted == n) {
                            if (first.ending == null && (second == null || second.ending == null))
                                alignment.prefetch(audio, first, second);
                            // Two seconds of decoder output can span three
                            // speech windows. Prepare just the final partial
                            // window, without holding either playable one.
                            long remaining = VideoInformation.getVideoLength() - (n + 2) * 1000;
                            if (second != null && remaining > 0 && remaining <= 1000 && wanted == n) {
                                try {
                                    SpeechPcm tail = source.load(n + 2,
                                            () -> current != this || wanted < n || wanted > n + 2);
                                    if (tail != null && tail.second == n + 2) lastWindow = new LastWindow(second, tail);
                                } catch (InterruptedException ex) {
                                    throw ex;
                                } catch (Exception ignored) {
                                    // Optional lookahead. Normal demand will retry.
                                }
                            }
                        }
                    } else {
                        SpeechPcm cached = second;
                        if (cached == null || cached.second != n) lastWindow = null;
                        first = cached != null && cached.second == n ? cached : source.load(n, () -> wanted != n);
                    }
                    deferred = -1;
                } catch (Exception ex) {
                    if (current != this) return;
                    // A seek can supersede a download or synthesis in flight.
                    if (wanted != n) continue;
                    // Keep the playable second. Retry a failed prefetch once
                    // when the renderer actually needs the next window.
                    if (advance && deferred != n) {
                        deferred = n;
                        continue;
                    }
                    fail();
                    return;
                }
            }
        } catch (InterruptedException ex) {
            if (current == this) fail();
        } finally {
            source.close();
        }
    }

    private synchronized void fail() {
        if (failed) return;
        failed = true;
        Utils.runOnMainThread(() -> {
            if (current != this) return;
            stop(source);
            fallback.run();
        });
    }

    static ByteBuffer buffer(ByteBuffer input) {
        Pending p = pending.get();
        return p.original == input && p.selected != null ? p.selected : input;
    }

    static boolean waitForSpeech(Object sink, ByteBuffer input, long pts, AudioTrack track) {
        Pending p = pending.get();
        if (p.owner.get() == sink && p.original == input && p.pts == pts) return false;
        p.original = p.selected = null;
        p.staged = null;
        p.a = p.b = null;
        if (input == null || !input.hasRemaining()) return false;

        // Even an untranslated buffer can already be partially written when
        // translation starts during a pause. The sink requires the exact same
        // object for every retry. Only switch sources at the next buffer.
        long us = pts >= OFFSET_US - 1000000 ? pts - OFFSET_US : pts;
        if (us >= 0) {
            if (TranslationPlaybackController.holdingAudio()) return true;
            TranslationMixer mixer = current;
            if (mixer != null && mixer.videoId.equals(VideoInformation.getVideoId())) {
                mixer.receivedInput = true;
                if (mixer.render(p, input, us, track)) return true;
            }
        }
        if (p.owner.get() != sink) p.owner = new WeakReference<>(sink);
        p.pts = pts;
        p.original = input;
        p.selected = p.staged == null ? input : p.mixed;
        if (p.staged != null && track != null && track.getState() == AudioTrack.STATE_INITIALIZED) trackReady(track);
        return false;
    }

    // The sink creates its AudioTrack while handling the first buffer. Fill
    // that same staged copy at setVolume before its very first write.
    static void trackReady(AudioTrack track) {
        Pending p = pending.get();
        TranslationMixer mixer = p.staged;
        if (mixer == null || mixer != current || track == null) return;
        p.staged = null;
        int rate = track.getSampleRate(), channels = track.getChannelCount();
        ByteBuffer input = p.original;
        if (track.getAudioFormat() != AudioFormat.ENCODING_PCM_16BIT || rate < 8000 || rate > 192000
                || channels < 1 || channels > 2 || input.order() != ByteOrder.LITTLE_ENDIAN
                || input.remaining() % (channels * 2) != 0 || input.remaining() > channels * rate) {
            mixer.fail();
            return;
        }
        mixer.apply(p, input, p.timeUs, rate, channels, p.a, p.b);
    }

    // Opus pre-skip shortens the first packet but the following PTS may
    // still refer to the untrimmed packet. Recover only that opening. A
    // discontinuity or source change must never replay the adjustment.
    private SpeechPcm openingRaw, openingFit;
    private int openingFrames;
    // Keep fractional microseconds across packets. A PTS can be rounded
    // in either direction, but an exact boundary must match exactly.
    private long openingNextUsTimesRate;

    private SpeechPcm opening(SpeechPcm block, long us, int rate, int frames) {
        if (us == 0 || rate != 48000 || block != openingRaw || (us > 180000 && (openingFit == null || openingFit == openingRaw))) {
            openingRaw = us == 0 && rate == 48000 && frames < 960 ? block : null;
            openingFrames = frames;
            openingFit = null;
            return block;
        }
        if (openingFrames > 0) {
            // Only the first 20 ms Opus packet with a trimmed beginning.
            if (us < 20000 || us > 21000 || us % 125 != 0) {
                openingRaw = null;
                return block;
            }
            int from = (openingFrames + 1) / 2;
            int to = (int) (us * 24 / 1000);
            openingFit = block.recoverOpening(from, to);
            openingFrames = 0;
            openingNextUsTimesRate = us * rate;
        } else if (Math.abs(us * rate - openingNextUsTimesRate) >= rate) {
            openingRaw = openingFit = null;
            return block;
        }
        openingNextUsTimesRate += frames * 1000000L;
        return openingFit;
    }

    private void apply(Pending p, ByteBuffer input, long us, int rate, int channels, SpeechPcm a, SpeechPcm b) {
        expectedUs = us + input.remaining() * 500000L / (rate * channels);
        OriginalAudio original = source.originalAudio();
        if (original != null) original.observe(input, us, rate, channels);
        if (original != null && a.ending == null) {
            boolean plannedNext = b != null && b.ending != null;
            alignment.prepare(original, a, plannedNext ? null : b, us, input.remaining() / (2 * channels), rate);
            if (!plannedNext && original.confirmedEnd() > 0) {
                LastWindow last = lastWindow;
                alignment.finish(original, us, VideoInformation.getVideoLength(),
                        last != null && last.previous == b && last.data.ending == null ? last.data : null);
            }
            a = alignment.first();
            if (!plannedNext) b = alignment.second();
        }
        a = opening(a, us, rate, input.remaining() / (2 * channels));
        a.mix(p.mixed, us, rate, channels, b, originalGain, speechGain);
    }

    private boolean render(Pending p, ByteBuffer input, long us, AudioTrack track) {
        long n = us / 1000000;
        boolean initialized = track != null && track.getState() == AudioTrack.STATE_INITIALIZED;
        int units = initialized ? track.getSampleRate() * track.getChannelCount() : 8000;
        long offset = us % 1000000;
        boolean cross = offset + input.remaining() * 500000L / Math.max(units, 1) >= 1000000;
        // The fallback estimate treats a 3840-byte packet as 240 ms.
        // Do not hold it for the next line if we know its real duration.
        if (cross && !initialized && offset + 20000 < 1000000) {
            OriginalAudio audio = source.originalAudio();
            if (audio != null && audio.isTwentyMsPacket(input, us)) cross = false;
        }
        if (wanted != n || (cross && !needsNext)) {
            synchronized (this) {
                if (wanted != n) waitingSince = 0;
                needsNext = cross;
                wanted = n;
                notifyAll();
            }
        }
        SpeechPcm a = first, b = second;
        // The worker may still be decoding the optional ending. Play
        // the ready window immediately even if it has not rotated yet.
        if ((a == null || a.second != n) && b != null && b.second == n) {
            LastWindow last = lastWindow;
            a = b;
            b = last != null && last.previous == a ? last.data : null;
        }
        if (a == null || a.second != n || (cross && (b == null || b.second != n + 1))) {
            long now = System.nanoTime();
            if (waitingSince == 0) waitingSince = now;
            if (now - waitingSince < STALL_NANOS) return true;
            fail();
            return false;
        }
        if (current != this) return false;
        Entry active = entry;
        if (Math.abs(us - expectedUs) > 1) {
            long sample = (us * 24 + 999) / 1000;
            if (a.ending == null || !a.ending.missedLead(sample)) {
                entry = active = null;
            } else if (active == null || active.original != a.ending || active.sample != sample) {
                synchronized (this) {
                    entry = new Entry(a.ending, sample);
                    waitingSince = System.nanoTime();
                    notifyAll();
                }
                return true;
            }
        }
        if (active != null && active.original == a.ending) {
            SpeechPcm[] windows = active.windows;
            if (windows == null) {
                if (System.nanoTime() - waitingSince >= STALL_NANOS) fail();
                return true;
            }
            if (windows.length == 0) {
                fail();
                return true;
            }
            a = active.select(a);
            b = active.select(b);
        }
        waitingSince = 0;
        if (p.mixed == null || p.mixed.capacity() < input.limit()) {
            p.mixed = ByteBuffer.allocateDirect(input.limit()).order(ByteOrder.LITTLE_ENDIAN);
        }
        int position = input.position();
        p.mixed.clear().position(position);
        p.mixed.put(input);
        input.position(position);
        p.mixed.flip().position(position);
        p.staged = this;
        p.a = a;
        p.b = b;
        p.timeUs = us;
        return false;
    }
}
