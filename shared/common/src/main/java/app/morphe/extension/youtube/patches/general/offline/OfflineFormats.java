/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 */

package app.morphe.extension.youtube.patches.general.offline;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.Format;
import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.PlayerResponse;
import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.ThumbnailEntry;
import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.VideoDetails;
import app.morphe.extension.shared.innertube.utils.AuthUtils;
import app.morphe.extension.shared.spoof.ClientType;
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch;
import app.morphe.extension.shared.spoof.requests.StreamOrDetailsDataRequest;
import app.morphe.extension.shared.utils.Logger;

/**
 * Resolves the downloadable streams of a video, the same way the voice-over-translation
 * audio downloader does: one player request per spoof client, until a client answers with
 * plain stream urls (SABR-only clients have none).
 * <p>
 * Every quality is offered in every codec the server has: H.264 and AV1 (MP4 with AAC audio) and
 * VP9 (WebM with Opus audio), plus the 1080p Premium stream where {@link OfflineHls} finds it and
 * the two audio-only streams. What the settings hide is filtered by {@link OfflineOptions}.
 */
final class OfflineFormats {
    // Direct download URLs have different requirements from playback.
    private static final List<ClientType> DOWNLOAD_CLIENTS = List.of(
            ClientType.TV_SIMPLY, ClientType.ANDROID_CREATOR);

    static final String CODEC_H264 = "H.264";
    static final String CODEC_AV1 = "AV1";
    static final String CODEC_VP9 = "VP9";
    static final String CODEC_OPUS = "Opus";
    static final String CODEC_AAC = "AAC";

    private static final String CPN_ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";
    private static final SecureRandom CPN_RANDOM = new SecureRandom();
    /** The mime type is lower case: {@code codecs="av01.0.12m.10"}. */
    private static final Pattern AV1_TEN_BIT = Pattern.compile("av01\\.\\d+\\.\\d+[mh]\\.1[02]");
    private static final Pattern VP9_PROFILE2 = Pattern.compile("vp09\\.0[23]|profile_id=[23]");
    private static final Pattern QUALITY_LABEL = Pattern.compile("^(\\d+)p(\\d+)?");
    /** Premium accounts get extra DASH formats labelled like {@code 1080p Premium}. */
    private static final String PREMIUM_LABEL = "Premium";

    /** Index 0: 8 bit, 1: 10 bit. Filled on first use. */
    @SuppressWarnings("unchecked")
    private static final List<MediaCodecInfo.VideoCapabilities>[] av1Decoders = new List[2];
    private static List<MediaCodecInfo.VideoCapabilities> vp9Decoders;

    private OfflineFormats() {
    }

    /**
     * One downloadable stream: a video stream (height above 0) or an audio-only stream.
     *
     * @param premium The enhanced-bitrate 1080p Premium stream of its quality.
     * @param hls     {@link #url} is an HLS media playlist instead of a DASH stream.
     */
    record Stream(String url, int itag, String mimeType, long contentLength, int height, int fps,
                  String codec, int bitrate, boolean playable, boolean premium, boolean hls,
                  long revision, String audioTrack) {
        boolean isAudioOnly() {
            return mimeType.toLowerCase(Locale.US).startsWith("audio/");
        }

        /** The downloaded stream is a WebM file. */
        boolean isWebm() {
            return mimeType.toLowerCase(Locale.US).contains("webm");
        }

        /** VP9 is saved as WebM with Opus audio, H.264 and AV1 as MP4 with AAC audio. */
        boolean isVp9() {
            return CODEC_VP9.equals(codec);
        }

        String fileExtension() {
            if (isAudioOnly()) return CODEC_OPUS.equals(codec) ? "opus" : "m4a";
            return isVp9() ? "webm" : "mp4";
        }

        /** Identifies the same stream on another client, whose urls and itags may differ. */
        String key() {
            if (isAudioOnly()) return "audio/" + codec;
            return height + "p" + fps + "/" + codec + (premium ? "/premium" : "");
        }

        private boolean sameDashBytes(Stream candidate) {
            if (hls || candidate.hls || itag != candidate.itag || !mimeType.equals(candidate.mimeType)
                    || !audioTrack.equals(candidate.audioTrack) || bitrate != candidate.bitrate
                    || revision <= 0 || revision != candidate.revision
                    || contentLength > 0 && candidate.contentLength > 0 && contentLength != candidate.contentLength) {
                return false;
            }
            Uri original = Uri.parse(url);
            Uri refresh = Uri.parse(candidate.url);
            return Objects.equals(original.getQueryParameter("id"), refresh.getQueryParameter("id"))
                    && Objects.equals(original.getQueryParameter("drc"), refresh.getQueryParameter("drc"));
        }
    }

    /**
     * One language of a video that has more than one audio track. Either stream is null if the track
     * has no stream of that codec.
     *
     * @param original  The track in the language the video was made in.
     * @param isDefault The track YouTube plays first.
     */
    record AudioTrack(String id, String name, boolean original, boolean isDefault,
                      @Nullable Stream aac, @Nullable Stream opus) {
    }

    /**
     * The streams of one video as answered by one client.
     *
     * @param hlsUserAgent The user agent the HLS stream of {@link #videos} has to be fetched with.
     * @param audio        The AAC stream, null if the client has none (then no MP4 video is listed).
     * @param webmAudio    The Opus stream, null if the client has none (then no VP9 video is listed).
     * @param audioTracks  Every audio track, the best original first. Empty unless the video has at least two.
     */
    record Resolved(String videoId, int clientIndex, @Nullable String userAgent, @Nullable String hlsUserAgent,
                    String title, String author, String channelId, long lengthMs,
                    @Nullable String thumbnailUrl, List<Stream> videos, @Nullable Stream audio,
                    @Nullable Stream webmAudio, OfflineCaptions.Catalog captions, List<AudioTrack> audioTracks) {
        /**
         * The audio stream that goes with {@code video}: Opus for WebM, AAC for MP4.
         *
         * @param trackId {@link AudioTrack#id()}, or null for the default track.
         * @return Null if the track has no stream of that codec.
         */
        @Nullable
        Stream audioFor(Stream video, @Nullable String trackId) {
            return audioOfCodec(video.isVp9() ? CODEC_OPUS : CODEC_AAC, trackId);
        }

        /** The audio streams that can be downloaded on their own, Opus first. */
        List<Stream> audioOnly(@Nullable String trackId) {
            List<Stream> streams = new ArrayList<>(2);
            Stream opus = audioOfCodec(CODEC_OPUS, trackId);
            Stream aac = audioOfCodec(CODEC_AAC, trackId);
            if (opus != null) streams.add(opus);
            if (aac != null) streams.add(aac);
            return streams;
        }

        /** The videos whose container has audio in this track, so every one of them can be downloaded. */
        List<Stream> videosWithAudio(@Nullable String trackId) {
            if (trackId == null) return videos;

            List<Stream> playable = new ArrayList<>(videos.size());
            for (Stream video : videos) {
                if (audioFor(video, trackId) != null) playable.add(video);
            }
            return playable;
        }

        @Nullable
        private Stream audioOfCodec(String codec, @Nullable String trackId) {
            if (trackId == null) return CODEC_OPUS.equals(codec) ? webmAudio : audio;

            for (AudioTrack track : audioTracks) {
                if (track.id().equals(trackId)) return CODEC_OPUS.equals(codec) ? track.opus() : track.aac();
            }
            return null;
        }

        /** @return The track the picker starts on: the one of the default streams, which is a plain download's. */
        @Nullable
        AudioTrack defaultTrack() {
            String id = audio != null ? audio.audioTrack() : webmAudio != null ? webmAudio.audioTrack() : "";
            for (AudioTrack track : audioTracks) {
                if (track.id().equals(id)) return track;
            }
            return audioTracks.isEmpty() ? null : audioTracks.get(0);
        }

        /**
         * @param audioTrackId The track an audio-only stream has to be of, null for the default track.
         * @return The video or audio-only stream with this {@link Stream#key()}, or null.
         */
        @Nullable
        Stream find(String key, @Nullable String audioTrackId) {
            for (Stream video : videos) {
                if (video.key().equals(key)) return video;
            }
            for (Stream stream : audioOnly(audioTrackId)) {
                if (stream.key().equals(key)) return stream;
            }
            return null;
        }

        Resolved withCaptions(OfflineCaptions.Catalog catalog) {
            return new Resolved(videoId, clientIndex, userAgent, hlsUserAgent, title, author, channelId,
                    lengthMs, thumbnailUrl, videos, audio, webmAudio, catalog, audioTracks);
        }

        Resolved withPremium(Stream premium, String premiumUserAgent) {
            List<Stream> all = new ArrayList<>(videos);
            all.add(premium);
            return new Resolved(videoId, clientIndex, userAgent, premiumUserAgent, title, author, channelId,
                    lengthMs, thumbnailUrl, sorted(all), audio, webmAudio, captions, audioTracks);
        }
    }

    record Candidate(Resolved formats, PlayerResponse response, int score) {}

    /** A negative score rejects a response. Ties keep the preferred client. */
    @Nullable
    static Candidate choose(int count, Set<Integer> refused, int target, IntFunction<Candidate> fetch) {
        Candidate best = null;
        for (int index = 0; index < count; index++) {
            if (refused.contains(index)) continue;
            Candidate candidate = fetch.apply(index);
            if (candidate == null || candidate.score() < 0) continue;
            if (best == null || candidate.score() > best.score()) best = candidate;
            if (best.score() >= target) break;
        }
        return best;
    }

    /** Rank whole responses, keeping the issuing client for URL refresh and matching audio tracks. */
    @Nullable
    static Resolved resolve(String videoId, boolean withPremium, boolean withCaptions, int target,
                            ToIntFunction<Resolved> score) {
        return resolve(videoId, withPremium, withCaptions, target, score, Set.of());
    }

    /** Retry only a client that can supply this exact selection. Earlier clients may still qualify. */
    @Nullable
    static Resolved retry(String videoId, Stream stream, @Nullable String trackId, Set<Integer> refused) {
        return resolve(videoId, stream.hls() && stream.premium(), false, 1, formats -> {
            Stream match = formats.find(stream.key(), trackId);
            return match != null && (match.isAudioOnly() || formats.audioFor(match, trackId) != null) ? 1 : -1;
        }, refused);
    }

    @Nullable
    private static Resolved resolve(String videoId, boolean withPremium, boolean withCaptions, int target,
                                    ToIntFunction<Resolved> score, Set<Integer> refused) {
        Map<String, String> headers = requestHeaders();
        Candidate chosen = choose(DOWNLOAD_CLIENTS.size(), refused, target, index -> {
            ClientType client = DOWNLOAD_CLIENTS.get(index);
            try {
                Logger.printInfo(() -> "Resolving " + videoId + " with client " + client.name());
                StreamOrDetailsDataRequest.StreamData stream =
                        StreamOrDetailsDataRequest.fetchDownloadStream(videoId, client, headers);
                if (stream == null) {
                    Logger.printInfo(() -> "No playable stream response from " + client.name());
                    return null;
                }
                PlayerResponse response = PlayerResponse.parseFrom(stream.streamingData());
                Resolved resolved = parse(videoId, index, client.userAgent, response);
                if (resolved == null) return null;
                if (withPremium && !refused.isEmpty()) resolved = addPremium(resolved, headers);
                int quality = score.applyAsInt(resolved);
                int highest = resolved.videos().stream().mapToInt(Stream::height).max().orElse(0);
                Logger.printInfo(() -> "Resolved " + videoId + " with " + client.name()
                        + ": highest DASH quality " + highest + "p");
                return new Candidate(resolved, response, quality);
            } catch (Exception ex) {
                Logger.printInfo(() -> "Could not resolve " + videoId + " with client " + client.name(), ex);
                return null;
            }
        });

        if (chosen == null) return null;
        Resolved best = chosen.formats();

        // Only the chosen response needs additional requests for captions and Premium HLS.
        if (withCaptions) best = best.withCaptions(OfflineCaptions.resolve(videoId, chosen.response(), true));
        if (withPremium && refused.isEmpty()) {
            try {
                return addPremium(best, headers);
            } catch (Exception ex) {
                Logger.printInfo(() -> "Could not resolve optional Premium stream for " + videoId, ex);
            }
        }
        return best;
    }

    /** Use the exact itag and revision, not the picker list's best encode of a quality. */
    @Nullable
    static Stream refreshDash(String videoId, int clientIndex, Stream original, OfflineTransferControl.Attempt attempt)
            throws IOException {
        ClientType client = DOWNLOAD_CLIENTS.get(clientIndex);
        StreamOrDetailsDataRequest.StreamData data = StreamOrDetailsDataRequest.fetchDownloadStream(videoId, client, requestHeaders());

        if (data == null) {
            throw OfflineDownloadTransfer.unavailableMetadata(attempt, "Could not refresh download metadata");
        }

        PlayerResponse response = PlayerResponse.parseFrom(data.streamingData());
        for (Format format : response.getStreamingData().getAdaptiveFormatsList()) {
            if (format.getItag() != original.itag() || format.getUrl().isEmpty()) continue;

            String url = format.getUrl();
            long length = format.getContentLength() > 0 ? format.getContentLength() : parseClen(url);
            Stream candidate = original.isAudioOnly() ? audioStream(format, url, length, original.codec())
                    : videoStream(format, url, format.getMimeType().toLowerCase(Locale.US), length);
            if (candidate != null && original.sameDashBytes(candidate)) return candidate;
        }
        return null;
    }

    static Map<String, String> requestHeaders() {
        Map<String, String> headers = SpoofVideoStreamsPatch.currentVideoRequestHeader;
        // AuthUtils retains headers across incognito changes. Do not revive a signed-in session there.
        if ((headers == null || headers.isEmpty()) && !AuthUtils.isNotLoggedIn()) {
            headers = AuthUtils.getRequestHeader();
        }
        return headers == null ? Collections.emptyMap() : headers;
    }

    /** The Premium stream is VP9, which is saved with Opus audio, so it needs the Opus stream. */
    private static Resolved addPremium(Resolved resolved, Map<String, String> headers) throws IOException {
        if (resolved.webmAudio() == null) return resolved;
        OfflineHls.Premium premium = OfflineHls.fetchPremium(resolved.videoId(), headers, null);
        return premium == null ? resolved : resolved.withPremium(premium.stream(), premium.userAgent());
    }

    @Nullable
    private static Resolved parse(String videoId, int clientIndex, @Nullable String userAgent,
                          PlayerResponse response) {
        // One stream per quality and codec. The largest file of a quality is the best encode.
        Map<String, Stream> videos = new LinkedHashMap<>();
        BestAudio aac = new BestAudio();
        BestAudio opus = new BestAudio();
        AudioTracks tracks = new AudioTracks();

        for (Format format : response.getStreamingData().getAdaptiveFormatsList()) {
            String url = format.getUrl();
            if (url.isEmpty()) continue;
            String mimeType = format.getMimeType().toLowerCase(Locale.US);
            long length = format.getContentLength() > 0 ? format.getContentLength() : parseClen(url);

            if (mimeType.startsWith("video/")) {
                Stream candidate = videoStream(format, url, mimeType, length);
                if (candidate != null) keepLargest(videos, candidate);
            } else if (mimeType.startsWith("audio/webm") && mimeType.contains("opus")) {
                Stream candidate = audioStream(format, url, length, CODEC_OPUS);
                opus.offer(candidate, url);
                tracks.offer(format, candidate, url);
            } else if (mimeType.startsWith("audio/mp4") && mimeType.contains("mp4a")) {
                Stream candidate = audioStream(format, url, length, CODEC_AAC);
                aac.offer(candidate, url);
                tracks.offer(format, candidate, url);
            }
        }

        // A video is only listed if the audio of its container is there too.
        if (opus.best == null) videos.values().removeIf(Stream::isVp9);
        if (aac.best == null) videos.values().removeIf(stream -> !stream.isVp9());
        if (videos.isEmpty()) return null;

        VideoDetails details = response.getVideoDetails();
        String title = details.getTitle().isBlank() ? videoId : details.getTitle();
        long lengthMs = details.getLengthSeconds() * 1000L;

        return new Resolved(videoId, clientIndex, userAgent, null, title, details.getOwnerChannelName(),
                details.getChannelId(), lengthMs, largestThumbnail(details), sorted(videos.values()),
                aac.best, opus.best, OfflineCaptions.resolve(videoId, response, false), tracks.build());
    }

    /** @return Null for codecs and containers the downloader does not save, and for HDR VP9. */
    @Nullable
    private static Stream videoStream(Format format, String url, String mimeType, long length) {
        final String codec = videoCodec(mimeType);
        if (codec == null) return null;
        if (CODEC_VP9.equals(codec) && VP9_PROFILE2.matcher(mimeType).find()) return null;

        // The label and the key follow YouTube's quality label, not the pixel height.
        int[] quality = qualityOf(format);
        if (quality == null) return null;

        final int width = format.getWidth();
        final int height = pixelHeight(format, quality[0]);
        final int fps = decoderFps(format, quality[1]);
        // A stream this device cannot decode is listed too, and marked as such in the picker.
        final boolean playable = switch (codec) {
            case CODEC_AV1 -> canDecodeAv1(width, height, fps, mimeType);
            case CODEC_VP9 -> canDecodeVp9(width, height, fps);
            default -> true;
        };
        final boolean premium = format.getQualityLabel().contains(PREMIUM_LABEL);
        return new Stream(addCpn(url), format.getItag(), format.getMimeType(), length, quality[0], quality[1],
                codec, format.getBitrate(), playable, premium, false, streamRevision(format, url), "");
    }

    @Nullable
    private static String videoCodec(String mimeType) {
        if (mimeType.startsWith("video/mp4")) {
            if (mimeType.contains("av01")) return CODEC_AV1;
            if (mimeType.contains("avc1")) return CODEC_H264;
        } else if (mimeType.startsWith("video/webm") && (mimeType.contains("vp9") || mimeType.contains("vp09"))) {
            return CODEC_VP9;
        }
        return null;
    }

    private static Stream audioStream(Format format, String url, long length, String codec) {
        return new Stream(addCpn(url), format.getItag(), format.getMimeType(), length, 0, 0, codec,
                format.getBitrate(), true, false, false, streamRevision(format, url), format.getAudioTrack().getId());
    }

    private static void keepLargest(Map<String, Stream> streams, Stream candidate) {
        Stream existing = streams.get(candidate.key());
        if (existing == null || candidate.bitrate() > existing.bitrate()) {
            streams.put(candidate.key(), candidate);
        }
    }

    private static boolean isOriginalTrack(String url) {
        return url.contains("acont%3Doriginal") || url.contains("acont=original");
    }

    private static boolean isDubbedTrack(String url) {
        return url.contains("acont%3Ddubbed") || url.contains("acont=dubbed");
    }

    /** The loudness-normalized copy of a track, which is not what the user means by a language. */
    private static boolean isNormalizedAudio(String url) {
        return url.contains("drc%3D1") || url.contains("drc=1");
    }

    /** The original-language track with the highest bitrate. Dubbed and loudness-normalized tracks are skipped. */
    private static final class BestAudio {
        @Nullable
        Stream best;
        boolean bestIsOriginal;

        void offer(Stream candidate, String url) {
            boolean original = isOriginalTrack(url);
            if (isDubbedTrack(url) || isNormalizedAudio(url)) return;

            if (best == null
                    || (original && !bestIsOriginal)
                    || (original == bestIsOriginal && candidate.bitrate() > best.bitrate())) {
                best = candidate;
                bestIsOriginal = original;
            }
        }
    }

    /** Groups the audio streams by language track, keeping the highest bitrate of each codec. */
    private static final class AudioTracks {
        private final Map<String, TrackDraft> drafts = new LinkedHashMap<>();

        void offer(Format format, Stream candidate, String url) {
            String id = format.getAudioTrack().getId();
            if (id.isEmpty() || isNormalizedAudio(url)) return;

            TrackDraft draft = drafts.computeIfAbsent(id, key -> new TrackDraft(id));
            draft.offer(format, candidate, isOriginalTrack(url));
        }

        /** @return The tracks, or none at all when there is only one language to choose from. */
        List<AudioTrack> build() {
            if (drafts.size() < 2) return List.of();

            List<AudioTrack> tracks = new ArrayList<>(drafts.size());
            for (TrackDraft draft : drafts.values()) tracks.add(draft.toTrack());
            tracks.sort(Comparator.comparing(AudioTrack::original, Comparator.reverseOrder())
                    .thenComparing(AudioTrack::isDefault, Comparator.reverseOrder())
                    .thenComparing(AudioTrack::name, String.CASE_INSENSITIVE_ORDER));
            return Collections.unmodifiableList(tracks);
        }
    }

    private static final class TrackDraft {
        private final String id;
        private String name = "";
        private boolean original;
        private boolean isDefault;
        @Nullable
        private Stream aac;
        @Nullable
        private Stream opus;

        TrackDraft(String id) {
            this.id = id;
        }

        void offer(Format format, Stream candidate, boolean originalUrl) {
            if (name.isEmpty()) name = format.getAudioTrack().getDisplayName();
            original |= originalUrl;
            isDefault |= format.getAudioTrack().getAudioIsDefault();

            if (CODEC_OPUS.equals(candidate.codec())) {
                if (opus == null || candidate.bitrate() > opus.bitrate()) opus = candidate;
            } else if (aac == null || candidate.bitrate() > aac.bitrate()) {
                aac = candidate;
            }
        }

        AudioTrack toTrack() {
            return new AudioTrack(id, name.isEmpty() ? id : name, original, isDefault, aac, opus);
        }
    }

    /**
     * Tallest first, the Premium stream ahead of the other streams of its height, then the higher
     * frame rate. Within one quality: H.264, playable AV1, playable VP9, then what this device
     * cannot play.
     */
    private static List<Stream> sorted(Collection<Stream> videos) {
        List<Stream> sorted = new ArrayList<>(videos);
        sorted.sort(Comparator.comparingInt(Stream::height).reversed()
                .thenComparing(Stream::premium, Comparator.reverseOrder())
                .thenComparing(Comparator.comparingInt(Stream::fps).reversed())
                .thenComparingInt(OfflineFormats::codecRank));
        return sorted;
    }

    /**
     * The quality as YouTube labels it, e.g. 1080p60 for a 1920x960 stream or 1440p for 2560x1280:
     * {@code {label number, frame rate}}. The label is absent or unparsable only rarely, then the
     * shorter side of the picture stands in (vertical videos count by their width).
     *
     * @return Null if neither tells the size.
     */
    @Nullable
    private static int[] qualityOf(Format format) {
        int height = 0;
        int fps = 0;
        Matcher matcher = QUALITY_LABEL.matcher(format.getQualityLabel());
        if (matcher.find()) {
            height = Integer.parseInt(matcher.group(1));
            if (matcher.group(2) != null) fps = Integer.parseInt(matcher.group(2));
        }
        if (height <= 0) {
            height = Math.min(format.getWidth() > 0 ? format.getWidth() : Integer.MAX_VALUE, format.getHeight());
            if (height <= 0 || height == Integer.MAX_VALUE) return null;
        }
        if (fps <= 0) fps = 30;
        return new int[]{height, fps};
    }

    /** The real picture height, which the decoder capability checks need (not the label number). */
    private static int pixelHeight(Format format, int labelHeight) {
        return format.getHeight() > 0 ? format.getHeight() : labelHeight;
    }

    /** The real frame rate for decoder checks; the label has none below 50 fps. */
    private static int decoderFps(Format format, int labelFps) {
        return format.getFps() > 0 ? format.getFps() : labelFps;
    }

    private static int codecRank(Stream stream) {
        return switch (stream.codec()) {
            case CODEC_H264 -> 0;
            case CODEC_AV1 -> stream.playable() ? 1 : 4;
            default -> stream.playable() ? 2 : 3;
        };
    }

    @Nullable
    private static String largestThumbnail(VideoDetails details) {
        String url = null;
        int widest = 0;
        for (ThumbnailEntry entry : details.getThumbnail().getThumbnailsList()) {
            if (entry.getWidth() >= widest && !entry.getUrl().isBlank()) {
                widest = entry.getWidth();
                url = entry.getUrl();
            }
        }
        return url;
    }

    /**
     * H.264 is always offered. AV1 is offered per stream, only if the saved file can be written (the
     * platform muxer needs Android 14 for AV1 in MP4) and played: a hardware decoder has to handle
     * the stream's size, frame rate and bit depth.
     * <p>
     * Software AV1 decoders are not accepted. The Android software decoder is limited to 2048 pixels
     * wide and, by its own report, to well under 60 fps at 1080p, so on devices without an AV1 chip
     * the offline player showed audio over a grey picture. YouTube offers H.264 up to 1080p, so the
     * software decoder would only be useful where it cannot do the job.
     */
    static boolean canDecodeAv1(int width, int height, int fps, String mimeType) {
        if (Build.VERSION.SDK_INT < 34) return false;
        if (width <= 0) width = (int) Math.round(height * 16 / 9.0 / 2) * 2;

        final boolean tenBit = AV1_TEN_BIT.matcher(mimeType).find();
        for (MediaCodecInfo.VideoCapabilities capabilities : av1HardwareDecoders(tenBit)) {
            try {
                if (capabilities.areSizeAndRateSupported(width, height, fps)) return true;
            } catch (Exception ex) {
                Logger.printDebug(() -> "AV1 capability query failed", ex);
            }
        }
        return false;
    }

    /** Hardware AV1 decoders (not the secure variants) that handle the wanted bit depth. */
    private static List<MediaCodecInfo.VideoCapabilities> av1HardwareDecoders(boolean tenBit) {
        List<MediaCodecInfo.VideoCapabilities> decoders = av1Decoders[tenBit ? 1 : 0];
        if (decoders != null) return decoders;

        decoders = new ArrayList<>();
        try {
            for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                if (info.isEncoder() || !hardwareCodec(info)) continue;
                for (String type : info.getSupportedTypes()) {
                    if (!"video/av01".equalsIgnoreCase(type)) continue;
                    MediaCodecInfo.CodecCapabilities capabilities = info.getCapabilitiesForType(type);
                    MediaCodecInfo.VideoCapabilities video = capabilities.getVideoCapabilities();
                    if (video == null
                            || capabilities.isFeatureRequired(MediaCodecInfo.CodecCapabilities.FEATURE_SecurePlayback)
                            || !supportsAv1Profile(capabilities, tenBit)) {
                        continue;
                    }
                    final String name = info.getName();
                    Logger.printInfo(() -> "AV1 hardware decoder " + name + (tenBit ? " (10 bit)" : ""));
                    decoders.add(video);
                }
            }
        } catch (Exception ex) {
            Logger.printInfo(() -> "Could not query AV1 decoders", ex);
        }
        av1Decoders[tenBit ? 1 : 0] = decoders;
        return decoders;
    }

    private static boolean supportsAv1Profile(MediaCodecInfo.CodecCapabilities capabilities, boolean tenBit) {
        for (MediaCodecInfo.CodecProfileLevel level : capabilities.profileLevels) {
            if (tenBit) {
                if (level.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10
                        || level.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10
                        || level.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10Plus) {
                    return true;
                }
            } else if (level.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain8) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hardware VP9 decoder (profile 0, not secure-only) that takes this size and frame rate.
     * Software VP9 (libvpx) is not accepted, for the same reason as software AV1.
     */
    static boolean canDecodeVp9(int width, int height, int fps) {
        if (width <= 0) width = (int) Math.round(height * 16 / 9.0 / 2) * 2;
        for (MediaCodecInfo.VideoCapabilities capabilities : vp9HardwareDecoders()) {
            try {
                if (capabilities.areSizeAndRateSupported(width, height, fps)) return true;
            } catch (Exception ex) {
                Logger.printDebug(() -> "VP9 capability query failed", ex);
            }
        }
        return false;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean hardwareCodec(MediaCodecInfo info) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isHardwareAccelerated() && !info.isSoftwareOnly();
        }

        // Android 8 and 9 expose codec names but not the hardware/software flags.
        String name = info.getName().toLowerCase(Locale.US);
        return (name.startsWith("omx.") || name.startsWith("c2."))
                && !name.startsWith("omx.google.") && !name.startsWith("omx.ffmpeg.")
                && !name.startsWith("c2.android.") && !name.startsWith("c2.google.")
                && !name.contains(".sw.") && !name.endsWith(".sw") && !name.endsWith(".vp9sw");
    }

    private static synchronized List<MediaCodecInfo.VideoCapabilities> vp9HardwareDecoders() {
        if (vp9Decoders != null) return vp9Decoders;
        List<MediaCodecInfo.VideoCapabilities> decoders = new ArrayList<>();
        try {
            for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                if (info.isEncoder() || !hardwareCodec(info)) continue;
                for (String type : info.getSupportedTypes()) {
                    if (!"video/x-vnd.on2.vp9".equalsIgnoreCase(type)) continue;

                    MediaCodecInfo.CodecCapabilities capabilities = info.getCapabilitiesForType(type);
                    MediaCodecInfo.VideoCapabilities video = capabilities.getVideoCapabilities();

                    if (video == null || capabilities.isFeatureRequired(MediaCodecInfo.CodecCapabilities.FEATURE_SecurePlayback)) {
                        continue;
                    }

                    boolean profile0 = false;
                    for (MediaCodecInfo.CodecProfileLevel level : capabilities.profileLevels) {
                        if (level.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile0) {
                            profile0 = true;
                            break;
                        }
                    }

                    if (!profile0) continue;
                    final String name = info.getName();
                    Logger.printInfo(() -> "VP9 hardware decoder " + name);
                    decoders.add(video);
                }
            }
        } catch (Exception ex) {
            Logger.printInfo(() -> "Could not query VP9 decoders", ex);
        }
        vp9Decoders = decoders;
        return decoders;
    }

    private static String addCpn(String url) {
        StringBuilder cpn = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            cpn.append(CPN_ALPHABET.charAt(CPN_RANDOM.nextInt(CPN_ALPHABET.length())));
        }
        return Uri.parse(url).buildUpon().appendQueryParameter("cpn", cpn.toString()).build().toString();
    }

    private static long streamRevision(Format format, String url) {
        return format.getLastModified() > 0 ? format.getLastModified() : numberParameter(url, "lmt");
    }

    private static long parseClen(String url) {
        return numberParameter(url, "clen");
    }

    private static long numberParameter(String url, String name) {
        try {
            String value = Uri.parse(url).getQueryParameter(name);
            return value == null ? -1 : Long.parseLong(value);
        } catch (Exception ex) {
            return -1;
        }
    }
}
