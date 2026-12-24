/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-12-04.
 * Modified by lavinhoque33, 2026-11-30.
 * Modified by lavinhoque33, 2026-11-25.
 * Modified by lavinhoque33, 2026-11-20.
 * Modified by lavinhoque33, 2026-11-05.
 * Written by lavinhoque33, 2026-10-10.
 * Modified by lavinhoque33, 2026-10-25.
 */

package app.morphe.extension.youtube.patches.general.offline;

import static app.morphe.extension.youtube.patches.general.offline.OfflineStrings.str;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Notification;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.text.format.Formatter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;

import app.morphe.extension.music.patches.downloads.AudioTagger;
import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.OfflineProgress;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.general.offline.OfflineDownloadTransfer.Endpoint;
import app.morphe.extension.youtube.patches.general.offline.OfflineDownloadTransfer.ExpiredUrl;
import app.morphe.extension.youtube.patches.general.offline.OfflineTransferControl.PermanentFailure;
import app.morphe.extension.youtube.patches.utils.requests.MarkWatchedRequest;
import app.morphe.extension.youtube.settings.*;

/**
 * Built-in downloader: format picker, chunked parallel download of the DASH (and for the 1080p
 * Premium stream, HLS) streams, muxing, and saving videos to {@code Movies}, audio to {@code Music}
 * and thumbnails to {@code Pictures}. Downloads run one at a time, further downloads wait in a
 * queue. The process is kept alive by the hooked {@code OfflineKeepAliveService}.
 */
public final class OfflineDownloader {
    enum State {
        QUEUED, DOWNLOADING, PAUSING, PAUSED, WAITING, MERGING, SAVING;

        boolean canPause() {
            return this == DOWNLOADING || this == PAUSING || this == PAUSED || this == WAITING;
        }

        boolean isPaused() {
            return this == PAUSING || this == PAUSED;
        }
    }

    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final String THUMBNAIL_URL = "https://i.ytimg.com/vi/%s/hqdefault.jpg";

    // Measured 16 MiB response throttling; six connections saturate below it.
    private static final long CHUNK_SIZE = 8L * 1024 * 1024;
    private static final int PARALLEL_CONNECTIONS = 6;
    private static final int CHUNK_ATTEMPTS = 3;
    private static final int BUFFER_SIZE = 64 * 1024;
    private static final double REQUIRED_SPACE_FACTOR = 2.2;
    private static final long NOTIFICATION_INTERVAL_MS = 1000;
    private static final AtomicInteger NEXT_TASK_ID = new AtomicInteger();

    /** A download in the queue or in progress. */
    static final class Task {
        final int id = NEXT_TASK_ID.incrementAndGet();
        /** {@link OfflineVideo#keyOf}: a video and the audio-only download of it are separate tasks. */
        final String key;
        final String videoId;
        final String title;
        // Empty while a playlist download has not chosen its stream yet.
        volatile String qualityLabel;
        /** Position in the playlist, 1-based. Only set with {@link #batch}. */
        final int index;
        @Nullable
        final Batch batch;
        /** Set once by {@link #run}, so a playlist summary counts every task exactly once. */
        volatile boolean succeeded;
        volatile boolean failed;
        final AtomicLong done = new AtomicLong();
        final OfflineTransferControl transfer = new OfflineTransferControl(
                this::transferChanged, CHUNK_ATTEMPTS, 1000, () -> OfflineDownloadsSettings.offlineSpeedLimit.getValue().intValue());
        private final OfflineProgress meter = new OfflineProgress();
        final AtomicInteger percent = new AtomicInteger(-1);
        volatile long total;
        volatile State state = State.QUEUED;
        /** A note in the notification about an extra file (subtitles, voice-over) being prepared. */
        @Nullable
        volatile String extrasStatus;
        volatile boolean cancelled;
        volatile boolean timedOut;
        @Nullable
        volatile Future<?> future;

        volatile OfflineFormats.Resolved resolved;
        /** The video stream, or the audio stream of an audio-only download. */
        volatile OfflineFormats.Stream stream;
        volatile OfflineCaptions.Selection subtitles;
        final OfflineSponsorBlock.Selection sponsor;
        /** {@link OfflineFormats.AudioTrack#id()} of the chosen language, null for the default track. */
        @Nullable
        final String audioTrackId;
        /** Also save the voice-over translation. Never set for a playlist entry. */
        final boolean voiceOver;
        @Nullable
        final OfflinePlaylistSelection.Item item;
        /**
         * Adds the video to the watch history once its download is saved: {@link MarkWatchedRequest#prepareDownload}
         * as it was when the download was queued, or null when "Mark downloads as watched" was off then. Turning
         * the setting on later therefore never marks a download that was queued before.
         */
        @Nullable
        final Runnable markWatched;

        Task(OfflineFormats.Resolved resolved, OfflineFormats.Stream stream, OfflineSponsorBlock.Selection sponsor,
             @Nullable String audioTrackId, boolean voiceOver, @Nullable Runnable markWatched) {
            this.key = OfflineVideo.keyOf(resolved.videoId(), stream.isAudioOnly());
            this.videoId = resolved.videoId();
            this.title = resolved.title();
            this.qualityLabel = qualityLabel(stream);
            this.resolved = resolved;
            this.stream = stream;
            this.index = 0;
            this.batch = null;
            this.subtitles = stream.isAudioOnly() ? OfflineCaptions.Selection.none() : resolved.captions().selection();
            this.sponsor = sponsor;
            this.audioTrackId = audioTrackId;
            this.voiceOver = voiceOver;
            this.item = null;
            this.markWatched = markWatched;
        }

        /** A playlist entry. Stream urls expire, so the stream is chosen when the task starts. */
        Task(OfflinePlaylistSelection.Item item, int index, Batch batch, @Nullable Runnable markWatched) {
            this.item = item;
            this.key = item.key();
            this.videoId = item.videoId();
            this.title = item.title();
            this.qualityLabel = "";
            this.index = index;
            this.batch = batch;
            this.subtitles = OfflineCaptions.Selection.none();
            this.sponsor = batch.sponsor;
            this.audioTrackId = null;
            this.voiceOver = false;
            this.markWatched = markWatched;
        }

        State getState() {
            State phase = state;
            if (phase != State.DOWNLOADING) return phase;

            State actual = switch (transfer.state()) {
                case RUNNING -> State.DOWNLOADING;
                case PAUSING -> State.PAUSING;
                case PAUSED -> State.PAUSED;
                case WAITING -> State.WAITING;
            };
            // The transfer can seal while the status is being read.
            return state == State.DOWNLOADING ? actual : state;
        }

        void preparingTranslatedSubtitles() {
            showExtrasStatus(str("revanced_offline_subtitles_preparing"));
        }

        void showExtrasStatus(String text) {
            extrasStatus = text;
            notifyChanged();
        }

        /** @return 0-100 without retreating during fallback, or -1 until a size is known. */
        int getPercent() {
            long totalBytes = total;
            if (totalBytes <= 0) return percent.get();
            int current = (int) Math.min(100, done.get() * 100 / totalBytes);
            return percent.accumulateAndGet(current, Math::max);
        }

        void addProgress(int count) {
            done.addAndGet(count);
        }

        // Sample once for both surfaces, including when the network stalls between writes.
        private void tick() {
            synchronized (tasks) {
                if (state != State.DOWNLOADING || !tasks.containsKey(id)) return;
            }
            if (getState() == State.DOWNLOADING) {
                meter.sample(done.get(), System.nanoTime());
                notifyChanged();
            }
            Utils.runOnMainThreadDelayed(this::tick, NOTIFICATION_INTERVAL_MS);
        }

        private void transferChanged() {
            OfflineTransferControl.State phase = transfer.state();
            long received = done.get();
            meter.reset(received, System.nanoTime());
            Logger.printInfo(() -> "Download " + key + " " + phase + " at " + received + " written bytes");
            notifyChanged();
        }

        String statusText(State phase, int progress) {
            return switch (phase) {
                case QUEUED -> str("revanced_offline_download_queued");
                case PAUSING -> str("revanced_offline_download_pausing");
                case PAUSED -> str("revanced_offline_download_paused");
                case WAITING -> str("revanced_offline_download_waiting");
                case MERGING -> str("revanced_offline_download_merging");
                case SAVING -> str("revanced_offline_download_saving");
                case DOWNLOADING -> done.get() == 0 ? str("revanced_offline_download_starting")
                        : meter.text(done.get(), total, progress, str("revanced_offline_eta"));
            };
        }
    }

    /** The videos of one playlist download, which share a quality limit and one summary. */
    static final class Batch {
        private static final AtomicInteger NEXT_ID = new AtomicInteger();

        final int id = NEXT_ID.incrementAndGet();
        final String title;
        final int total;
        /** Videos left out because the library already has them. */
        final int alreadyDownloaded;
        final AtomicInteger remaining;
        final AtomicInteger succeeded = new AtomicInteger();
        final AtomicInteger failed = new AtomicInteger();
        final AtomicInteger cancelled = new AtomicInteger();
        volatile boolean timedOut;
        final OfflineCaptions.Selection subtitles;
        final OfflineBatchSubtitles subtitleCounts = new OfflineBatchSubtitles();
        final OfflineSponsorBlock.Selection sponsor;

        Batch(String title, int total, int alreadyDownloaded, OfflineCaptions.Selection subtitles,
              OfflineSponsorBlock.Selection sponsor) {
            this.title = title;
            this.total = total;
            this.alreadyDownloaded = alreadyDownloaded;
            this.remaining = new AtomicInteger(total);
            this.subtitles = subtitles;
            this.sponsor = sponsor;
        }

        String summary() {
            List<String> parts = new ArrayList<>();
            if (succeeded.get() > 0) parts.add(str("revanced_offline_batch_part_downloaded", succeeded.get()));
            if (failed.get() > 0) parts.add(str("revanced_offline_batch_part_failed", failed.get()));
            if (cancelled.get() > 0) parts.add(str("revanced_offline_batch_part_cancelled", cancelled.get()));
            if (alreadyDownloaded > 0) {
                parts.add(str("revanced_offline_batch_part_already_downloaded", alreadyDownloaded));
            }
            for (String key : subtitleCounts.summaryKeys()) {
                int count = key.endsWith("_saved") ? subtitleCounts.saved : subtitleCounts.skipped;
                parts.add(key.endsWith("_limited") ? str(key) : str(key, count));
            }
            String text = String.join(" · ", parts);
            return timedOut ? text + "\n" + str("revanced_offline_error_time_limit") : text;
        }
    }

    /** HTTP 403: the stream url of this client is not accepted, another client may work. */
    static final class ForbiddenException extends IOException {
        ForbiddenException() {
            super("HTTP 403");
        }
    }

    /** A stream and the work file it is downloaded to. */
    private record Part(OfflineFormats.Stream stream, File file) {
    }

    private static final Map<Integer, Task> tasks = new LinkedHashMap<>();
    private static final Set<String> resolving = ConcurrentHashMap.newKeySet();
    private static final Set<String> resolvingPlaylists = ConcurrentHashMap.newKeySet();
    private static final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final ExecutorService queue = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "rvx-offline-download");
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        return thread;
    });

    private OfflineDownloader() {
    }

    // region entry point and picker

    /**
     * Entry point of every video download button while the built-in downloader is on.
     */
    public static void download(@Nullable String videoId) {
        Utils.runOnMainThread(() -> downloadOnMainThread(videoId));
    }

    private static void downloadOnMainThread(@Nullable String videoId) {
        if (videoId == null || !VIDEO_ID.matcher(videoId).matches()) {
            Logger.printInfo(() -> "Refusing to download an unusable video id: " + videoId);
            Utils.showToastShort(str("revanced_offline_download_unavailable"));
            return;
        }
        if (resolving.contains(videoId)) {
            Utils.showToastShort(str("revanced_offline_already_downloading"));
            return;
        }
        Activity activity = Utils.getActivity();
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            Logger.printInfo(() -> "No activity to show the quality picker");
            return;
        }

        resolving.add(videoId);
        // Set once: either the user dismissed the sheet while loading, or the formats arrived.
        AtomicBoolean settled = new AtomicBoolean();
        OfflinePickerSheet sheet = new OfflinePickerSheet(activity, videoId, () -> {
            if (settled.compareAndSet(false, true)) resolving.remove(videoId);
        });
        sheet.show();

        Utils.runOnBackgroundThread(() -> {
            final Set<String> savedKeys = savedKeys(videoId);
            final OfflineFormats.Resolved resolved = OfflineFormats.resolve(videoId, true, true,
                    OfflineOptions.maxHeight(), formats -> OfflineOptions.filterVideos(formats.videos()).stream()
                            .mapToInt(OfflineFormats.Stream::height).max().orElse(0));
            Utils.runOnMainThread(() -> {
                if (!settled.compareAndSet(false, true)) return; // The user cancelled.
                resolving.remove(videoId);
                if (resolved == null) {
                    sheet.dismiss();
                    Utils.showToastLong(str("revanced_offline_no_formats"));
                } else if (!sheet.isActive()) {
                    sheet.dismiss();
                } else {
                    showFormats(sheet, resolved, savedKeys);
                }
            });
        });
    }

    private static void showFormats(OfflinePickerSheet sheet, OfflineFormats.Resolved resolved,
                                    Set<String> savedKeys) {
        sheet.showFormats(resolved, stream -> {
            sheet.dismiss();
            if (savedKeys.contains(OfflineVideo.keyOf(resolved.videoId(), stream.isAudioOnly()))) {
                Utils.showToastShort(str("revanced_offline_already_downloaded"));
            } else {
                enqueue(resolved, stream, sheet.sponsorSelection(), sheet.audioTrackId(), sheet.includeVoiceOver());
            }
        }, () -> {
            sheet.dismiss();
            saveThumbnailOnly(resolved.videoId(), resolved.author(), resolved.title());
        });
    }

    /** The keys of the downloads of this video whose files still exist. Must be called off the main thread. */
    private static Set<String> savedKeys(String videoId) {
        Set<String> keys = new HashSet<>();
        for (boolean audioOnly : new boolean[]{false, true}) {
            OfflineVideo existing = OfflineIndex.get(OfflineVideo.keyOf(videoId, audioOnly));
            if (existing != null && OfflineMediaStore.exists(Utils.getContext(), existing.contentUri)) {
                keys.add(existing.key());
            }
        }
        return keys;
    }

    /** E.g. {@code 1080p60}, {@code 1080p Premium} or {@code Opus audio}. */
    static String qualityLabel(OfflineFormats.Stream stream) {
        if (stream.isAudioOnly()) return str("revanced_offline_audio_label", stream.codec());
        String label = stream.height() + "p" + (stream.fps() > 30 ? String.valueOf(stream.fps()) : "");
        return stream.premium() ? label + " " + str("revanced_offline_premium") : label;
    }

    /** The bitrate the library shows on the download cards. */
    private static int bitrateKbps(OfflineFormats.Stream stream) {
        return Math.round(stream.bitrate() / 1000f);
    }

    /** Saves only the thumbnail of a video. It is not a library entry, so it does not go through the queue. */
    private static void saveThumbnailOnly(String videoId, String channel, String title) {
        Utils.runOnBackgroundThread(() -> {
            final Context context = Utils.getContext();
            final String folder = OfflineMediaStore.Collection.IMAGE.relativePath(OfflineOptions.thumbnailFolder());
            try {
                OfflineThumbnails.Image image = OfflineThumbnails.fetchOriginal(videoId);
                if (image == null) throw new IOException("No thumbnail");
                Uri uri = OfflineThumbnails.save(context, image,
                        OfflineFileNames.baseName(channel, title, videoId, OfflineOptions.includeVideoIdInFileNames()));
                Logger.printInfo(() -> "Saved the thumbnail of " + videoId + " to " + uri);
                Utils.showToastShort(str("revanced_offline_thumbnail_saved", folder));
            } catch (Exception ex) {
                Logger.printException(() -> "Could not save the thumbnail of " + videoId, ex);
                Utils.showToastLong(str("revanced_offline_thumbnail_failed"));
            }
        });
    }

    // region playlist

    /**
     * Entry point of the playlist download buttons while the built-in downloader is on.
     */
    public static void downloadPlaylist(@Nullable String playlistId) {
        Utils.runOnMainThread(() -> downloadPlaylistOnMainThread(Utils.getActivity(), playlistId));
    }

    /** From the offline library, whose activity is not always the one {@link Utils#getActivity()} reports. */
    static void downloadPlaylist(Activity activity, String playlistId) {
        Utils.runOnMainThread(() -> downloadPlaylistOnMainThread(activity, playlistId));
    }

    private static void downloadPlaylistOnMainThread(@Nullable Activity activity, @Nullable String playlistId) {
        if (!OfflinePlaylist.isValidId(playlistId)) {
            Logger.printInfo(() -> "Refusing to download an unusable playlist id: " + playlistId);
            Utils.showToastShort(str("revanced_offline_download_unavailable"));
            return;
        }
        Logger.printInfo(() -> "Offline playlist " + playlistId + ": requested from "
                + (activity == null ? "no activity" : activity.getClass().getName()));
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            Logger.printInfo(() -> "No active activity to show the playlist picker");
            Utils.showToastLong(str("revanced_offline_batch_unavailable"));
            return;
        }
        if (!resolvingPlaylists.add(playlistId)) {
            Utils.showToastShort(str("revanced_offline_already_downloading"));
            return;
        }

        // Set once: either the user dismissed the sheet while loading, or the playlist arrived.
        AtomicBoolean settled = new AtomicBoolean();
        OfflinePickerSheet loadingSheet = null;
        try {
            loadingSheet = new OfflinePickerSheet(activity, null, () -> {
                if (settled.compareAndSet(false, true)) {
                    resolvingPlaylists.remove(playlistId);
                    Logger.printInfo(() -> "Offline playlist " + playlistId + ": loading sheet dismissed");
                }
            });
            loadingSheet.setLoadingText(str("revanced_offline_batch_loading"));
            loadingSheet.show();
        } catch (Exception ex) {
            resolvingPlaylists.remove(playlistId);
            if (loadingSheet != null) loadingSheet.dismiss();
            Logger.printException(() -> "Offline playlist " + playlistId + ": could not open loading sheet", ex);
            Utils.showToastLong(str("revanced_offline_batch_unavailable"));
            return;
        }

        OfflinePickerSheet sheet = loadingSheet;
        Logger.printInfo(() -> "Offline playlist " + playlistId + ": loading sheet shown");
        Utils.runOnBackgroundThread(() -> loadPlaylist(sheet, playlistId, settled));
    }

    private static void loadPlaylist(OfflinePickerSheet sheet, String playlistId, AtomicBoolean settled) {
        OfflinePlaylist.Result fetched = null;
        List<OfflinePlaylistSelection.Item> loadedItems = List.of();
        try {
            fetched = OfflinePlaylist.fetch(playlistId);
            if (OfflinePlaylist.hasVideos(fetched)) {
                loadedItems = OfflinePlaylistSelection.from(fetched.entries(), key -> {
                    OfflineVideo existing = OfflineIndex.get(key);
                    return existing != null && OfflineMediaStore.exists(Utils.getContext(), existing.contentUri);
                });
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Offline playlist " + playlistId + ": could not prepare entries", ex);
        }

        OfflinePlaylist.Result playlist = fetched;
        List<OfflinePlaylistSelection.Item> items = loadedItems;
        Logger.printInfo(() -> "Offline playlist " + playlistId + ": prepared " + items.size() + " entries");
        Utils.runOnMainThread(() -> showPlaylist(sheet, playlistId, settled, playlist, items));
    }

    private static void showPlaylist(OfflinePickerSheet sheet, String playlistId, AtomicBoolean settled,
                                     @Nullable OfflinePlaylist.Result playlist,
                                     List<OfflinePlaylistSelection.Item> items) {
        if (!settled.compareAndSet(false, true)) return;
        resolvingPlaylists.remove(playlistId);
        if (!sheet.isActive()) {
            Logger.printInfo(() -> "Offline playlist " + playlistId + ": the loading sheet is gone, result dropped");
            sheet.dismiss();
            return;
        }
        if (!OfflinePlaylist.hasVideos(playlist) || items.isEmpty()) {
            Logger.printInfo(() -> "Offline playlist " + playlistId + ": unavailable or empty");
            sheet.dismiss();
            Utils.showToastLong(str("revanced_offline_batch_unavailable"));
            return;
        }

        try {
            sheet.showPlaylist(playlist, items, selected -> {
                sheet.dismiss();
                enqueuePlaylist(playlistId, playlist, selected, sheet.playlistSubtitles(), sheet.sponsorSelection());
            });
            Logger.printInfo(() -> "Offline playlist " + playlistId + ": selection sheet ready");
        } catch (Exception ex) {
            Logger.printException(() -> "Offline playlist " + playlistId + ": could not build selection sheet", ex);
            sheet.dismiss();
            Utils.showToastLong(str("revanced_offline_batch_unavailable"));
        }
    }

    private static void enqueuePlaylist(String playlistId, OfflinePlaylist.Result playlist,
                                        List<OfflinePlaylistSelection.Item> selected,
                                        OfflineCaptions.Selection subtitles, OfflineSponsorBlock.Selection sponsor) {
        Utils.runOnBackgroundThread(() -> {
            final Context context = Utils.getContext();
            final String playlistTitle = playlist.title();
            List<OfflinePlaylistSelection.Item> pending = new ArrayList<>();
            int alreadyDownloaded = 0;
            for (OfflinePlaylistSelection.Item item : selected) {
                OfflineVideo existing = OfflineIndex.get(item.key());
                if (existing != null && OfflineMediaStore.exists(context, existing.contentUri)) {
                    alreadyDownloaded++;
                } else {
                    pending.add(item);
                }
            }

            int queued = 0;
            synchronized (tasks) {
                // A video already being downloaded on its own keeps its task.
                pending.removeIf(item -> containsDownload(item.key()));
                if (!pending.isEmpty()) {
                    Batch batch = new Batch(playlistTitle, pending.size(), alreadyDownloaded, subtitles, sponsor);
                    for (OfflinePlaylistSelection.Item item : pending) {
                        Task task = new Task(item, ++queued, batch, prepareWatchedMark(item.videoId()));
                        tasks.put(task.id, task);
                        task.future = queue.submit(() -> run(task));
                    }
                }
            }
            OfflineExportPlaylists.remember(playlistId, playlist, selected);

            final int count = queued;
            final int skipped = alreadyDownloaded;
            Logger.printInfo(() -> "Queued " + count + " items of playlist " + playlistTitle
                    + ", " + skipped + " already downloaded");
            Utils.runOnMainThread(() -> {
                if (count == 0) {
                    Utils.showToastLong(str("revanced_offline_batch_nothing_new"));
                    return;
                }
                Utils.showToastShort(str("revanced_offline_batch_queued", count)
                        + (skipped > 0 ? " · " + str("revanced_offline_batch_part_already_downloaded", skipped) : ""));
                if (OfflineOptions.allVideoCodecsOff()) Utils.showToastLong(str("revanced_offline_codecs_all_off"));
                // The user just picked a limit, so the app is in the foreground and may start the service.
                OfflineServiceHooks.startDownloadForeground();
                notifyChanged();
            });
        });
    }

    @Nullable
    private static OfflineFormats.Stream selectAudio(OfflineFormats.Resolved resolved) {
        OfflineFormats.Stream best = null;
        for (OfflineFormats.Stream candidate : OfflineOptions.filterAudio(resolved.audioOnly(null))) {
            if (candidate.playable() && (best == null || candidate.bitrate() > best.bitrate())) best = candidate;
        }
        return best;
    }

    /**
     * The best stream of a video that is no taller than {@code heightLimit}, among the codecs and the
     * quality range of the settings: the tallest, then the highest frame rate, then the codec that
     * plays everywhere. The Premium stream is left out: it takes extra requests per video.
     */
    @Nullable
    private static OfflineFormats.Stream selectStream(OfflineFormats.Resolved resolved, int heightLimit) {
        OfflineFormats.Stream best = null;
        for (OfflineFormats.Stream candidate : OfflineOptions.filterVideos(resolved.videos())) {
            if (!candidate.playable() || candidate.premium() || candidate.hls()) continue;
            if (candidate.height() > heightLimit) continue;
            if (best == null || isBetter(candidate, best)) best = candidate;
        }
        return best;
    }

    private static boolean isBetter(OfflineFormats.Stream candidate, OfflineFormats.Stream best) {
        if (candidate.height() != best.height()) return candidate.height() > best.height();
        if (candidate.fps() != best.fps()) return candidate.fps() > best.fps();
        return codecRank(candidate) > codecRank(best);
    }

    private static int codecRank(OfflineFormats.Stream stream) {
        return OfflineFormats.CODEC_H264.equals(stream.codec()) ? 2
                : OfflineFormats.CODEC_VP9.equals(stream.codec()) ? 1 : 0;
    }

    // endregion

    private static void enqueue(OfflineFormats.Resolved resolved, OfflineFormats.Stream stream,
                                OfflineSponsorBlock.Selection sponsor, @Nullable String audioTrackId,
                                boolean voiceOver) {
        Task task = new Task(resolved, stream, sponsor, audioTrackId, voiceOver,
                prepareWatchedMark(resolved.videoId()));
        synchronized (tasks) {
            tasks.put(task.id, task);
            task.future = queue.submit(() -> run(task));
        }
        Logger.printInfo(() -> "Queued " + task.key + " at " + task.qualityLabel + " " + stream.codec()
                + " (itag " + stream.itag() + describeAudio(task) + ")");
        Utils.showToastShort(str("revanced_offline_download_started"));
        // The user just picked a quality, so the app is in the foreground and may start the service.
        OfflineServiceHooks.startDownloadForeground();
        notifyChanged();
    }

    private static String describeAudio(Task task) {
        String track = ", audio track " + (task.audioTrackId == null ? "default" : task.audioTrackId);
        if (task.stream.isAudioOnly()) return track;
        return ", audio itag " + task.resolved.audioFor(task.stream, task.audioTrackId).itag() + track;
    }

    /**
     * The request that adds a video to the watch history once its download is saved, for a download queued
     * now. Null when "Mark downloads as watched" is off, which the task keeps for its whole life.
     */
    @Nullable
    static Runnable prepareWatchedMark(String videoId) {
        if (!markDownloadsAsWatched()) return null;

        try {
            return MarkWatchedRequest.prepareDownload(videoId);
        } catch (Exception ex) {
            Logger.printInfo(() -> "Could not prepare marking " + videoId + " as watched", ex);
            return null;
        }
    }

    private static boolean markDownloadsAsWatched() {
        return OfflineDownloadsSettings.markDownloadsAsWatched.getValue();
    }

    // endregion

    // region queue state

    static boolean hasWork() {
        synchronized (tasks) {
            return !tasks.isEmpty();
        }
    }

    /** Caller holds the queue lock. Playlists still coalesce a video already in the queue. */
    private static boolean containsDownload(String key) {
        for (Task task : tasks.values()) {
            if (task.key.equals(key)) return true;
        }
        return false;
    }

    static List<Task> getTasks() {
        synchronized (tasks) {
            return new ArrayList<>(tasks.values());
        }
    }

    static void setPaused(int id, boolean paused) {
        Task task;
        synchronized (tasks) {
            task = tasks.get(id);
        }
        if (task != null && task.getState().canPause()) task.transfer.setPaused(paused);
    }

    static void cancel(int id) {
        Task task;
        synchronized (tasks) {
            task = tasks.get(id);
        }
        if (task == null) return;
        Logger.printInfo(() -> "Cancelling download " + task.key);
        boolean queued;
        synchronized (task) {
            task.cancelled = true;
            queued = task.state == State.QUEUED;
        }
        task.transfer.cancel();
        if (queued) {
            Future<?> future = task.future;
            if (future != null) future.cancel(false);
            finish(task);
        }
    }

    static void cancelAll(boolean timedOut) {
        for (Task task : getTasks()) {
            task.timedOut = timedOut;
            cancel(task.id);
        }
    }

    static void addListener(Runnable listener) {
        listeners.addIfAbsent(listener);
    }

    static void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    private static void notifyChanged() {
        Utils.runOnMainThread(() -> {
            OfflineServiceHooks.updateDownloadNotification();
            for (Runnable listener : listeners) listener.run();
        });
    }

    static Notification buildProgressNotification(Context context) {
        Task current = null;
        int count;
        synchronized (tasks) {
            count = tasks.size();
            for (Task task : tasks.values()) {
                if (task.state != State.QUEUED) {
                    current = task;
                    break;
                }
            }
            if (current == null && !tasks.isEmpty()) current = tasks.values().iterator().next();
        }
        return OfflineNotifications.buildDownloadProgress(context, current, Math.max(0, count - 1));
    }

    private static void finish(Task task) {
        boolean removed;
        synchronized (tasks) {
            removed = tasks.remove(task.id) != null;
        }
        if (!removed) return;
        final Batch batch = task.batch;
        final boolean batchDone;
        if (batch != null) {
            if (task.succeeded) batch.succeeded.incrementAndGet();
            else if (task.failed) batch.failed.incrementAndGet();
            else batch.cancelled.incrementAndGet();
            if (task.timedOut) batch.timedOut = true;
            batchDone = batch.remaining.decrementAndGet() == 0;
        } else {
            batchDone = false;
        }
        Utils.runOnMainThread(() -> {
            if (!hasWork()) OfflineServiceHooks.stopDownloadForeground();
            else OfflineServiceHooks.updateDownloadNotification();
            if (batchDone) {
                final String summary = batch.summary();
                Logger.printInfo(() -> "Playlist " + batch.title + " finished: " + summary.replace('\n', ' '));
                OfflineNotifications.showBatchSummary(Utils.getContext(), batch, summary);
                Utils.showToastLong(batch.title.isEmpty() ? summary : batch.title + "\n" + summary);
            }
            for (Runnable listener : listeners) listener.run();
        });
    }

    // endregion

    // region download

    private static File workDirectory(Context context) {
        File base = context.getExternalCacheDir();
        if (base == null) base = context.getCacheDir();
        File directory = new File(base, "rvx_offline_tmp");
        //noinspection ResultOfMethodCallIgnored
        directory.mkdirs();
        return directory;
    }

    private static void run(Task task) {
        synchronized (task) {
            if (task.cancelled) return;
            task.state = State.DOWNLOADING;
        }
        final Context context = Utils.getContext();
        File scratch = null;
        File[] files = null;
        final List<HlsParts> hls = new ArrayList<>(1);
        Runnable stopObserving = null;
        try {
            stopObserving = observeNetwork(context, task.transfer);
            Utils.runOnMainThread(task::tick);
            // A queued duplicate still runs if its predecessor failed or was cancelled. If the first
            // copy was published, don't orphan it by replacing its single library entry.
            if (task.batch == null) {
                OfflineVideo saved = OfflineIndex.get(task.key);
                if (saved != null && OfflineMediaStore.exists(context, saved.contentUri)) {
                    Utils.showToastShort(str("revanced_offline_already_downloaded"));
                    return;
                }
            }
            checkCancelled(task);
            scratch = Files.createTempDirectory(workDirectory(context).toPath(), "task-").toFile();
            files = new File[]{new File(scratch, "video"), new File(scratch, "audio")};

            OfflineSponsorBlock.Result sponsorResult = task.sponsor.include()
                    ? task.batch == null ? task.sponsor.result()
                            : task.transfer.execute(attempt -> OfflineSponsorBlock.fetch(task.videoId))
                    : null;

            if (task.resolved == null) chooseBatchStream(task);
            downloadWithFallback(task, scratch, files, hls);

            task.transfer.seal(() -> task.state = task.stream.isAudioOnly() ? State.SAVING : State.MERGING);
            notifyChanged();
            for (HlsParts part : hls) joinFiles(task, part.pieces(), part.file());
            saveCompletedDownload(context, task, files, sponsorResult, OfflineThumbnails::fetchOriginal);
            // A playlist reports once at its end instead of once per video.
            if (task.batch == null) {
                OfflineNotifications.showDownloadFinished(context, task.key, task.title);
                Utils.showToastShort(str("revanced_offline_download_complete_toast", task.title));
            }
        } catch (Throwable ex) {
            reportFailure(context, task, ex);
        } finally {
            if (stopObserving != null) stopObserving.run();
            for (HlsParts part : hls) part.delete();
            if (files != null) for (File file : files) deleteQuietly(file);
            if (scratch != null) deleteQuietly(scratch);
            finish(task);
        }
    }

    @Nullable
    @SuppressLint("MissingPermission") // YouTube declares ACCESS_NETWORK_STATE.
    private static Runnable observeNetwork(Context context, OfflineTransferControl transfer) {
        ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
        if (manager == null) return null;

        DownloadNetwork callback = new DownloadNetwork(transfer);
        try {
            manager.registerDefaultNetworkCallback(callback);
        } catch (RuntimeException failure) {
            Logger.printInfo(() -> "Could not observe download connectivity", failure);
            return null;
        }
        transfer.onNetworkFailure(() -> callback.recheck(false));
        callback.recheck(true);
        return () -> {
            try {
                manager.unregisterNetworkCallback(callback);
            } catch (RuntimeException failure) {
                Logger.printException(() -> "Could not stop observing download connectivity", failure);
            }
        };
    }

    private static final class DownloadNetwork extends ConnectivityManager.NetworkCallback {
        private final OfflineTransferControl transfer;
        @Nullable private Network current;
        private boolean validated;
        private boolean blocked;
        private boolean knowBlocked;
        private long revision;

        DownloadNetwork(OfflineTransferControl transfer) {
            this.transfer = transfer;
        }

        @Override
        public synchronized void onAvailable(Network network) {
            current = network;
            validated = false;
            blocked = false;
            knowBlocked = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q;
            revision++;
            // Capabilities (and, on Android 10+, the blocked bit) follow this callback in order.
        }

        @Override
        public synchronized void onCapabilitiesChanged(Network network, NetworkCapabilities capabilities) {
            if (!network.equals(current)) return;
            validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            revision++;
            if (knowBlocked || !validated) transfer.setOnline(validated && !blocked);
        }

        @Override
        public synchronized void onBlockedStatusChanged(Network network, boolean blocked) {
            if (!network.equals(current)) return;
            this.blocked = blocked;
            knowBlocked = true;
            revision++;
            transfer.setOnline(validated && !blocked);
        }

        @Override
        public synchronized void onLost(Network network) {
            if (!network.equals(current)) return;
            current = null;
            blocked = false;
            revision++;
            transfer.setOnline(false);
        }

        /** Initial/failed-request check, never invoked on the ConnectivityManager callback path. */
        void recheck(boolean initial) {
            final long sample;
            synchronized (this) {
                if (blocked || initial && revision != 0) return;
                sample = ++revision;
            }
            boolean reachable = Utils.isInternetReachable();
            synchronized (this) {
                // An ordered callback or a newer sample supersedes a synchronous read already in flight.
                if (sample == revision && !reachable) transfer.networkUnreachable();
            }
        }
    }

    private static void reportFailure(Context context, Task task, Throwable ex) {
        if (task.cancelled) {
            Logger.printInfo(() -> "Download cancelled: " + task.key);
            if (task.timedOut && task.batch == null) {
                OfflineNotifications.showDownloadFailed(context, task.key, task.title,
                        str("revanced_offline_error_time_limit"));
            }
            return;
        }

        Logger.printException(() -> "Download failed: " + task.key, ex);
        task.failed = true;
        if (task.batch != null) return;

        String reason = ex instanceof ForbiddenException || ex instanceof ExpiredUrl
                ? str("revanced_offline_error_forbidden")
                : ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
        OfflineNotifications.showDownloadFailed(context, task.key, task.title, reason);
        Utils.showToastLong(str("revanced_offline_download_failed", reason));
    }

    /** A playlist entry: its formats are resolved now, since stream urls expire within hours. */
    private static void chooseBatchStream(Task task) throws IOException {
        boolean withCaptions = !task.item.audioOnly()
                && task.batch.subtitleCounts.shouldResolve(!task.batch.subtitles.tracks().isEmpty());
        OfflineFormats.Resolved resolved = task.transfer.execute(attempt -> {
            OfflineFormats.Resolved formats = OfflineFormats.resolve(task.videoId, false, withCaptions,
                    task.item.audioOnly() ? 1 : Math.min(task.item.heightLimit(), OfflineOptions.maxHeight()),
                    candidate -> {
                        if (task.item.audioOnly()) return selectAudio(candidate) == null ? 0 : 1;
                        OfflineFormats.Stream selected = selectStream(candidate, task.item.heightLimit());
                        return selected == null ? 0 : selected.height();
                    });
            if (formats == null) {
                throw OfflineDownloadTransfer.unavailableMetadata(attempt, str("revanced_offline_no_formats"));
            }
            return formats;
        });
        checkCancelled(task);
        task.batch.subtitleCounts.metadataResolved(resolved.captions().rateLimited);

        OfflineFormats.Stream video = task.item.audioOnly() ? selectAudio(resolved)
                : selectStream(resolved, task.item.heightLimit());
        if (video == null) throw new IOException(str("revanced_offline_batch_no_quality"));

        task.resolved = resolved;
        if (!task.item.audioOnly() && !task.batch.subtitles.tracks().isEmpty()) {
            List<OfflineCaptionChoices.Track> matches = task.batch.subtitleCounts.shouldResolve(withCaptions)
                    ? OfflineBatchSubtitles.match(task.batch.subtitles.tracks(), resolved.captions().tracks) : List.of();
            task.batch.subtitleCounts.skipped += task.batch.subtitles.tracks().size() - matches.size();
            task.subtitles = new OfflineCaptions.Selection(matches, task.batch.subtitles.format());
        }
        task.stream = video;
        task.qualityLabel = qualityLabel(video);
        Logger.printInfo(() -> "Chose " + task.qualityLabel + " " + video.codec() + " for " + task.videoId);
        notifyChanged();
    }

    /** Before the first byte only, the existing client fallback may select a different encode. */
    private static void downloadWithFallback(Task task, File work, File[] files, List<HlsParts> hls)
            throws IOException {
        Set<Integer> refused = new HashSet<>();
        while (true) {
            try {
                downloadParts(task, parts(task, files), work, hls);
                return;
            } catch (ExpiredUrl ex) {
                if (task.done.get() != 0) throw ex;
                for (HlsParts part : hls) part.delete();
                hls.clear();

                final OfflineFormats.Stream stream = task.stream;
                refused.add(task.resolved.clientIndex());
                OfflineFormats.Resolved other = task.transfer.execute(attempt ->
                        OfflineFormats.retry(task.videoId, stream, task.audioTrackId, refused));
                if (other == null) throw ex;
                OfflineFormats.Stream match = other.find(stream.key(), task.audioTrackId);
                Logger.printInfo(() -> "URL refused for " + task.key + ", retrying with client #" + other.clientIndex());
                task.resolved = other;
                task.stream = match;
            }
        }
    }

    /** An audio-only download is one stream; a video is the video stream and the audio of its container. */
    private static List<Part> parts(Task task, File[] files) {
        List<Part> parts = new ArrayList<>(2);
        parts.add(new Part(task.stream, files[0]));
        if (!task.stream.isAudioOnly()) {
            parts.add(new Part(task.resolved.audioFor(task.stream, task.audioTrackId), files[1]));
        }
        return parts;
    }

    /** HLS streams are downloaded first, segment by segment; then all DASH streams share the workers. */
    private static void downloadParts(Task task, List<Part> parts, File work, List<HlsParts> hls) throws IOException {
        checkCancelled(task);
        final OfflineFormats.Resolved resolved = task.resolved;
        final long[] lengths = new long[parts.size()];
        List<DownloadSource> dashSources = new ArrayList<>(parts.size());
        Part hlsPart = null;
        for (int index = 0; index < parts.size(); index++) {
            Part part = parts.get(index);
            deleteQuietly(part.file());
            if (part.stream().hls()) {
                hlsPart = part;
                // Approximation: HLS segments are cut from this source file.
                lengths[index] = part.stream().contentLength();
            } else {
                DownloadSource source = new DownloadSource(task, part, resolved);
                lengths[index] = source.transfer.length();
                dashSources.add(source);
            }
        }
        reserveSpace(task, lengths, work);
        logParts(task, parts, lengths);

        if (hlsPart != null) downloadHls(task, hlsPart, resolved.hlsUserAgent(), hls);
        if (!dashSources.isEmpty()) downloadRanges(task, dashSources.toArray(new DownloadSource[0]));

        task.total = task.done.get(); // Unknown-length streams now have an exact total.
        notifyChanged();
    }

    private static void reserveSpace(Task task, long[] lengths, File work) throws IOException {
        long knownBytes = 0;
        boolean allKnown = true;
        for (long length : lengths) {
            knownBytes += Math.max(0, length);
            allKnown &= length > 0;
        }
        task.done.set(0);
        task.meter.reset(0, System.nanoTime());
        task.total = allKnown ? knownBytes : 0;

        long required = (long) (knownBytes * REQUIRED_SPACE_FACTOR);
        if (knownBytes > 0 && work.getUsableSpace() < required) {
            throw new IOException(str("revanced_offline_error_space",
                    Formatter.formatShortFileSize(Utils.getContext(), required)));
        }
    }

    private static void logParts(Task task, List<Part> parts, long[] lengths) {
        StringBuilder text = new StringBuilder("Downloading ").append(task.key).append(':');
        for (int i = 0; i < parts.size(); i++) {
            OfflineFormats.Stream stream = parts.get(i).stream();
            text.append(i == 0 ? " " : ", ").append(stream.isAudioOnly() ? "audio" : "video")
                    .append(" itag ").append(stream.itag()).append(stream.hls() ? " HLS" : "")
                    .append(" (").append(lengths[i]).append(" bytes)");
        }
        Logger.printInfo(text::toString);
    }

    // Share workers across both streams and reuse complete bounded responses.
    private static void downloadRanges(Task task, DownloadSource[] sources) throws IOException {
        RangeQueue ranges = new RangeQueue(sources);
        long requests = 0;
        for (DownloadSource source : sources) {
            if (source.length > 0) {
                try (RandomAccessFile output = new RandomAccessFile(source.file, "rw")) {
                    output.setLength(source.length);
                }
            }
            requests += source.length <= 0 ? 1 : (source.length - 1) / CHUNK_SIZE + 1;
        }
        IntConsumer progress = task::addProgress;
        runWorkers(task, (int) Math.min(PARALLEL_CONNECTIONS, requests), () -> {
            byte[] buffer = new byte[BUFFER_SIZE];
            RandomAccessFile[] outputs = new RandomAccessFile[sources.length];
            try {
                DownloadRange range;
                while ((range = ranges.take()) != null) {
                    checkCancelled(task);
                    int index = range.sourceIndex;
                    DownloadSource source = sources[index];
                    RandomAccessFile output = outputs[index];
                    if (output == null) outputs[index] = output = new RandomAccessFile(source.file, "rw");
                    OfflineDownloadTransfer.copy(task.transfer, source.transfer, range.start, range.end,
                            output, range.start, buffer, progress);
                }
                return null;
            } finally {
                for (RandomAccessFile output : outputs) {
                    if (output != null) output.close();
                }
            }
        });
    }

    private record HlsParts(File file, File[] pieces) {
        void delete() {
            for (File piece : pieces) deleteQuietly(piece);
        }
    }

    /** Segments stay separate until all transfers finish; no interrupted job has to join them twice. */
    private static void downloadHls(Task task, Part part, @Nullable String userAgent, List<HlsParts> hls)
            throws IOException {
        HlsSource rendition = new HlsSource(task, part.stream(), userAgent);
        final List<OfflineHls.Segment> segments = rendition.segments;
        final File[] pieces = new File[segments.size()];
        for (int i = 0; i < pieces.length; i++) pieces[i] = new File(part.file().getPath() + ".hls" + i);
        hls.add(new HlsParts(part.file(), pieces));

        AtomicInteger next = new AtomicInteger();
        IntConsumer progress = task::addProgress;
        runWorkers(task, Math.min(PARALLEL_CONNECTIONS, segments.size()), () -> {
            byte[] buffer = new byte[BUFFER_SIZE];
            int index;
            while ((index = next.getAndIncrement()) < segments.size()) {
                checkCancelled(task);
                OfflineHls.Segment segment = segments.get(index);
                OfflineDownloadTransfer.Source source = rendition.source(index);
                long start = segment.offset();
                long end = segment.length() < 0 ? -1 : start + segment.length() - 1;
                try (RandomAccessFile output = new RandomAccessFile(pieces[index], "rw")) {
                    OfflineDownloadTransfer.copy(task.transfer, source, start, end, output, 0, buffer, progress);
                }
            }
            return null;
        });
    }

    /**
     * Runs {@code workers} copies of {@code worker} and waits for all of them. The first failure
     * stops the others. No worker is still running when this returns or throws.
     */
    private static void runWorkers(Task task, int workers, Callable<Void> worker) throws IOException {
        checkCancelled(task);
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        ExecutorCompletionService<Void> completed = new ExecutorCompletionService<>(pool);
        boolean finished = false;
        try {
            for (int i = 0; i < workers; i++) completed.submit(worker);
            for (int i = 0; i < workers; i++) {
                try {
                    completed.take().get();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof IOException io) throw io;
                    if (cause instanceof RuntimeException runtime) throw runtime;
                    throw new IOException(cause);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted", ex);
                }
            }
            checkCancelled(task);
            finished = true;
        } finally {
            if (finished) {
                pool.shutdown();
            } else {
                pool.shutdownNow();
                task.transfer.abortRequests();
            }
            // No worker may still write when fallback truncates files or cancellation deletes them.
            boolean interrupted = false;
            while (!pool.isTerminated()) {
                try {
                    pool.awaitTermination(1, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    interrupted = true;
                }
            }
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    private static final class DownloadSource {
        final OfflineDownloadTransfer.Source transfer;
        private volatile Endpoint endpoint;
        final long length;
        final File file;
        long next;
        boolean claimed;

        DownloadSource(Task task, Part part, OfflineFormats.Resolved resolved) throws IOException {
            OfflineFormats.Stream original = part.stream();
            endpoint = new Endpoint(original.url(), resolved.userAgent());
            file = part.file();
            long known = original.contentLength() > 0 ? original.contentLength() : -1;
            transfer = new OfflineDownloadTransfer.Source(() -> endpoint,
                    rejected -> refresh(task, original, resolved.clientIndex(), rejected), known);
            length = known > 0 ? known : OfflineDownloadTransfer.probeLength(task.transfer, transfer);
        }

        private synchronized void refresh(Task task, OfflineFormats.Stream original, int client, Endpoint rejected)
                throws IOException {
            if (endpoint != rejected) return;
            OfflineFormats.Stream fresh = refreshMetadata(task, rejected, attempt ->
                    OfflineFormats.refreshDash(task.videoId, client, original, attempt));
            if (fresh == null || fresh.contentLength() > 0 && transfer.length() > 0
                    && fresh.contentLength() != transfer.length()) {
                throw changedRepresentation(task, rejected);
            }
            endpoint = new Endpoint(fresh.url(), rejected.userAgent());
            Logger.printInfo(() -> "Refreshed download URL for " + task.key + " (itag " + original.itag() + ")");
        }
    }

    private static final class HlsSource {
        private final Task task;
        private final OfflineFormats.Stream original;
        final List<OfflineHls.Segment> segments;
        private volatile Endpoint[] endpoints;

        HlsSource(Task task, OfflineFormats.Stream original, @Nullable String userAgent) throws IOException {
            this.task = task;
            this.original = original;

            Endpoint playlist = new Endpoint(original.url(), userAgent);
            List<OfflineHls.Segment> initial;
            try {
                initial = OfflineHls.fetchMediaPlaylist(task.transfer, playlist).segments();
            } catch (ExpiredUrl ex) {
                OfflineHls.Premium fresh = refreshPlaylist(ex.endpoint);
                initial = fresh.playlist().segments();
                userAgent = fresh.userAgent();
            }
            segments = initial;
            endpoints = segmentEndpoints(segments, userAgent);
        }

        OfflineDownloadTransfer.Source source(int index) {
            return new OfflineDownloadTransfer.Source(() -> endpoints[index], rejected -> refresh(index, rejected), -1);
        }

        private OfflineHls.Premium refreshPlaylist(Endpoint rejected) throws IOException {
            OfflineHls.Premium fresh = refreshMetadata(task, rejected, attempt -> {
                OfflineHls.Premium resolved = OfflineHls.fetchPremium(
                        task.videoId, OfflineFormats.requestHeaders(), attempt);
                if (resolved == null) {
                    throw OfflineDownloadTransfer.unavailableMetadata(attempt, "Could not refresh HLS download metadata");
                }
                return resolved;
            });
            if (fresh.stream().itag() != original.itag() || !fresh.stream().mimeType().equals(original.mimeType())) {
                throw changedRepresentation(task, rejected);
            }
            return fresh;
        }

        private synchronized void refresh(int index, Endpoint rejected) throws IOException {
            if (endpoints[index] != rejected) return;
            OfflineHls.Premium playlist = refreshPlaylist(rejected);
            List<OfflineHls.Segment> fresh = playlist.playlist().segments();
            if (segments.size() != fresh.size()) throw changedRepresentation(task, rejected);
            for (int piece = 0; piece < segments.size(); piece++) {
                OfflineHls.Segment before = segments.get(piece);
                OfflineHls.Segment after = fresh.get(piece);
                if (before.offset() != after.offset() || before.length() != after.length()
                        || !OfflineHlsIdentity.same(before.url(), after.url(), before.length() > 0)) {
                    throw changedRepresentation(task, rejected);
                }
            }
            endpoints = segmentEndpoints(fresh, playlist.userAgent());
            Logger.printInfo(() -> "Refreshed HLS download URLs for " + task.key);
        }

        private static Endpoint[] segmentEndpoints(List<OfflineHls.Segment> segments, @Nullable String userAgent) {
            Endpoint[] endpoints = new Endpoint[segments.size()];
            for (int index = 0; index < endpoints.length; index++) {
                endpoints[index] = new Endpoint(segments.get(index).url(), userAgent);
            }
            return endpoints;
        }
    }

    private static <T> T refreshMetadata(Task task, Endpoint rejected, OfflineTransferControl.Operation<T> operation)
            throws IOException {
        try {
            return task.transfer.execute(operation);
        } catch (IOException failure) {
            if (task.done.get() != 0) throw failure;

            ExpiredUrl refused = new ExpiredUrl(403, rejected);
            refused.addSuppressed(failure);
            throw refused;
        }
    }

    private static PermanentFailure changedRepresentation(Task task, Endpoint rejected) {
        return task.done.get() == 0 ? new ExpiredUrl(403, rejected)
                : new PermanentFailure("Cannot verify the same bytes after refreshing the download URL");
    }

    private record DownloadRange(int sourceIndex, long start, long end) {
    }

    /** Assign bounded ranges from the largest unscheduled remainder of either stream. */
    private static final class RangeQueue {
        final DownloadSource[] sources;

        RangeQueue(DownloadSource[] sources) {
            this.sources = sources;
        }

        synchronized DownloadRange take() {
            int largest = -1;
            long remaining = 0;
            for (int i = 0; i < sources.length; i++) {
                DownloadSource source = sources[i];
                if (source.length <= 0 && !source.claimed) {
                    source.claimed = true;
                    return new DownloadRange(i, 0, -1);
                }
                long candidate = source.length - source.next;
                if (candidate > remaining) {
                    largest = i;
                    remaining = candidate;
                }
            }
            if (largest < 0) return null;
            DownloadSource source = sources[largest];
            long size = Math.min(remaining, CHUNK_SIZE);
            long start = source.next;
            source.next += size;
            return new DownloadRange(largest, start, source.next - 1);
        }
    }

    /** Appends the pieces to {@code destination} in order, deleting each once it is copied. */
    private static void joinFiles(Task task, File[] pieces, File destination) throws IOException {
        try (FileChannel output = new FileOutputStream(destination).getChannel()) {
            for (File piece : pieces) {
                try (FileChannel input = new FileInputStream(piece).getChannel()) {
                    long size = input.size();
                    long position = 0;
                    while (position < size) {
                        checkCancelled(task);
                        long copied = input.transferTo(position, Math.min(CHUNK_SIZE, size - position), output);
                        if (copied <= 0) throw new IOException("Could not assemble HLS download");
                        position += copied;
                    }
                }
                deleteQuietly(piece);
            }
        }
    }

    private static void checkCancelled(Task task) {
        if (task.cancelled) throw new CancellationException();
    }

    // endregion

    // region files

    /**
     * The name of the main file of a download, without its extension: channel and title, with the video id unless
     * the setting leaves it out, and a number if the folder already has a file of that name.
     */
    private static String freeBaseName(Context context, OfflineMediaStore.Collection collection, String folder,
                                       String channel, String title, String videoId, String extension) {
        String base = OfflineFileNames.baseName(channel, title, videoId, OfflineOptions.includeVideoIdInFileNames());
        return OfflineFileNames.uniqueBaseName(base, extension,
                name -> OfflineMediaStore.find(context, collection, folder, name) != null);
    }

    /** The size and uri of a published download. */
    private record Published(Uri uri, long size) {
    }

    /** Writes the download into a pending MediaStore item. */
    private interface ContentWriter {
        void write(FileDescriptor output) throws IOException;
    }

    /** Lets {@code writer} fill the pending item, then publishes it. Discards it on any failure. */
    private static Published publish(Task task, OfflineMediaStore.Pending pending, ContentWriter writer)
            throws IOException {
        try {
            writer.write(pending.fileDescriptor());
            checkCancelled(task);
            task.state = State.SAVING;
            notifyChanged();
            final long size = pending.length();
            return new Published(pending.commit(), size);
        } catch (Throwable ex) {
            pending.abort();
            throw ex;
        }
    }

    /**
     * Saves a download, counts it as succeeded and then reports it to the watch history. A save that failed or
     * was cancelled throws before the report. A copy that already existed never gets here, {@link #run}
     * returns before the save.
     */
    static void saveCompletedDownload(Context context, Task task, File[] files,
                                      @Nullable OfflineSponsorBlock.Result sponsorResult,
                                      Function<String, OfflineThumbnails.Image> fetchOriginal) throws IOException {
        saveDownload(context, task, files, sponsorResult, fetchOriginal);

        task.succeeded = true;
        markWatchedAfterSave(task);
    }

    /**
     * Starts the request prepared at enqueue, if "Mark downloads as watched" is still on. The request runs
     * in the background and decides for itself whether the watch history may be changed. Its failure is only
     * logged, the download is already saved and stays a success.
     */
    private static void markWatchedAfterSave(Task task) {
        final Runnable markWatched = task.markWatched;
        if (markWatched == null || !markDownloadsAsWatched()) return;

        try {
            markWatched.run();
        } catch (Exception ex) {
            Logger.printInfo(() -> "Could not mark " + task.key + " as watched", ex);
        }
    }

    static void saveDownload(Context context, Task task, File[] files,
                             @Nullable OfflineSponsorBlock.Result sponsorResult,
                             Function<String, OfflineThumbnails.Image> fetchOriginal) throws IOException {
        checkCancelled(task);

        final OfflineThumbnails.Image audioThumbnail;
        final OfflineVideo saved;
        if (task.stream.isAudioOnly()) {
            task.state = State.SAVING;
            notifyChanged();
            audioThumbnail = fetchOriginal.apply(task.videoId);
            saved = saveAudio(context, task, files[0], audioThumbnail);
        } else {
            audioThumbnail = null;
            saved = saveVideo(context, task, files[0], files[1]);
        }

        OfflineCaptions.download(context, saved, task);
        if (sponsorResult != null) OfflineSponsorBlock.save(saved, task.sponsor, sponsorResult);
        OfflineIndex.put(saved);
        if (OfflineOptions.saveThumbnailWithDownloads()) {
            saveThumbnailCopy(context, saved, audioThumbnail, fetchOriginal);
        }
        if (task.voiceOver) OfflineVoiceOver.save(context, task, saved);
    }

    // Merge straight into the pending MediaStore item.
    private static OfflineVideo saveVideo(Context context, Task task, File videoFile, File audioFile)
            throws IOException {
        final OfflineFormats.Resolved resolved = task.resolved;
        final OfflineFormats.Stream video = task.stream;
        task.state = State.MERGING;
        notifyChanged();
        Logger.printInfo(() -> "Merging " + task.key);

        final String requestedName = freeBaseName(context, OfflineMediaStore.Collection.VIDEO,
                OfflineOptions.videoFolder(), resolved.author(), resolved.title(), task.videoId, video.fileExtension())
                + "." + video.fileExtension();
        OfflineMediaStore.Pending pending = OfflineMediaStore.create(context, OfflineMediaStore.Collection.VIDEO,
                OfflineOptions.videoFolder(), requestedName);
        final String displayName = pending.displayName(requestedName);
        Published published = publish(task, pending, output -> {
            merge(task, video, videoFile, audioFile, output);
            deleteQuietly(videoFile);
            deleteQuietly(audioFile);
        });
        Logger.printInfo(() -> "Saved " + task.key + " to " + published.uri() + " (" + published.size() + " bytes)");

        String thumbnail = saveLibraryThumbnail(context, task.key, task.videoId, resolved.thumbnailUrl());
        return new OfflineVideo(task.videoId, resolved.title(), resolved.author(), resolved.channelId(),
                resolved.lengthMs(), published.uri().toString(), displayName, published.size(), task.qualityLabel,
                video.codec(), video.itag(), bitrateKbps(video), System.currentTimeMillis(), thumbnail, false, 0);
    }

    // .webm for VP9 downloads.
    private static void merge(Task task, OfflineFormats.Stream video, File videoFile, File audioFile,
                              FileDescriptor output) throws IOException {
        if (video.hls()) {
            Mp4Merger.mergeHlsVp9(videoFile, audioFile, output, () -> task.cancelled);
        } else if (video.isWebm()) {
            Mp4Merger.mergeWebm(videoFile, audioFile, output, () -> task.cancelled);
        } else {
            Mp4Merger.merge(videoFile, audioFile, output, () -> task.cancelled);
        }
    }

    /**
     * Opus is repackaged into tagged Ogg Opus, AAC into tagged M4A, the same way YouTube Music's
     * downloads are, so music players show the title, the channel and the thumbnail.
     */
    private static OfflineVideo saveAudio(Context context, Task task, File audioFile,
                                          @Nullable OfflineThumbnails.Image thumbnailImage) throws IOException {
        final OfflineFormats.Resolved resolved = task.resolved;
        final OfflineFormats.Stream audio = task.stream;

        final AudioTagger.Tags tags = new AudioTagger.Tags(resolved.title(), resolved.author(), null,
                artwork(thumbnailImage));
        final String requestedName = freeBaseName(context, OfflineMediaStore.Collection.AUDIO,
                OfflineOptions.audioFolder(), resolved.author(), resolved.title(), task.videoId, audio.fileExtension())
                + "." + audio.fileExtension();
        OfflineMediaStore.Pending pending = OfflineMediaStore.create(context, OfflineMediaStore.Collection.AUDIO,
                OfflineOptions.audioFolder(), requestedName);
        final String displayName = pending.displayName(requestedName);
        Published published = publish(task, pending, output -> {
            // Not closed: the descriptor belongs to the pending item, which closes it.
            AudioTagger.write(audioFile, audio.mimeType(), new FileOutputStream(output), tags);
            deleteQuietly(audioFile);
        });
        Logger.printInfo(() -> "Saved " + task.key + " to " + published.uri() + " (" + published.size() + " bytes)");

        String thumbnail = saveLibraryThumbnail(context, task.key, task.videoId, resolved.thumbnailUrl());
        return new OfflineVideo(task.videoId, resolved.title(), resolved.author(), resolved.channelId(),
                resolved.lengthMs(), published.uri().toString(), displayName, published.size(), task.qualityLabel,
                audio.codec(), audio.itag(), bitrateKbps(audio), System.currentTimeMillis(), thumbnail, true, 0);
    }

    /** @return The thumbnail as embedded cover art (JPEG or PNG only), or null. */
    @Nullable
    private static byte[] artwork(@Nullable OfflineThumbnails.Image image) {
        if (image == null || AudioTagger.imageMimeType(image.bytes()) == null) return null;
        return image.bytes();
    }

    /** "Save thumbnail with downloads". The download is already saved, so a failure here is only logged. */
    private static void saveThumbnailCopy(Context context, OfflineVideo saved,
                                          @Nullable OfflineThumbnails.Image audioThumbnail,
                                          Function<String, OfflineThumbnails.Image> fetchOriginal) {
        try {
            // Audio already looked for an original, even when none was available.
            OfflineThumbnails.Image image = saved.audioOnly ? audioThumbnail : fetchOriginal.apply(saved.videoId);
            if (image == null) throw new IOException("No thumbnail");
            Uri uri = OfflineThumbnails.save(context, image, OfflineFileNames.stripExtension(saved.displayName));
            Logger.printInfo(() -> "Saved the thumbnail of " + saved.key() + " to " + uri);
        } catch (Exception ex) {
            Logger.printInfo(() -> "Could not save the thumbnail of " + saved.key(), ex);
        }
    }

    /** The small copy the library shows. @return Its path, or an empty string. */
    @NonNull
    private static String saveLibraryThumbnail(Context context, String key, String videoId,
                                               @Nullable String preferredUrl) {
        File destination = OfflineIndex.getThumbnailFile(context, key);
        String[] urls = {preferredUrl, String.format(Locale.US, THUMBNAIL_URL, videoId)};
        for (String url : urls) {
            if (url == null || url.isEmpty()) continue;
            HttpURLConnection connection = null;
            try {
                connection = Requester.openHttpConnection(url);
                connection.setConnectTimeout(15_000);
                connection.setReadTimeout(30_000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("Accept", "*/*");
                connection.setRequestProperty("Accept-Encoding", "identity");
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) continue;
                try (InputStream input = connection.getInputStream();
                     OutputStream output = new FileOutputStream(destination)) {
                    byte[] buffer = new byte[BUFFER_SIZE];
                    int read;
                    while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                }
                return destination.getAbsolutePath();
            } catch (Exception ex) {
                Logger.printDebug(() -> "Could not fetch thumbnail " + url, ex);
            } finally {
                if (connection != null) connection.disconnect();
            }
        }
        return "";
    }

    private static void deleteQuietly(File file) {
        if (file.exists() && !file.delete()) {
            Logger.printDebug(() -> "Could not delete " + file);
        }
    }

    // endregion
}
