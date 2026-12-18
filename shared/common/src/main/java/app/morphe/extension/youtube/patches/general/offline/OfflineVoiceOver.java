/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-11-30.
 */

package app.morphe.extension.youtube.patches.general.offline;

import static app.morphe.extension.youtube.patches.general.offline.OfflineStrings.str;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CancellationException;

import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.utils.PatchStatus;
import app.morphe.extension.youtube.patches.voiceovertranslation.VotApiClient;
import app.morphe.extension.youtube.patches.voiceovertranslation.VotAudioUploadState;
import app.morphe.extension.youtube.settings.*;

/**
 * Saves the Yandex voice-over translation of a downloaded video as an MP3 file next to its audio
 * downloads. Yandex serves the translated voice as a stand-alone MP3 of the whole video; it is not
 * merged into the video file, because neither Android's muxer nor the VP9 WebM output can carry an MP3 track.
 */
final class OfflineVoiceOver {
    /** Yandex needs minutes for a video it has not translated before. */
    private static final long TRANSLATION_DEADLINE_MS = 8 * 60_000L;
    private static final double MAX_DURATION_SECONDS = 4 * 3600;
    private static final double UNKNOWN_DURATION_SECONDS = 60;
    /** Below this the answer is an error page, not audio. */
    private static final long MIN_AUDIO_BYTES = 1000;
    private static final int MAX_REDIRECTS = 5;
    private static final int BUFFER_SIZE = 64 * 1024;
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/145.0.0.0 Safari/537.36";
    private static final byte[] ID3_MAGIC = {'I', 'D', '3'};

    private OfflineVoiceOver() {
    }

    /** The voice-over patch is in the app and switched on, so a translation can be requested. */
    static boolean isAvailable() {
        return PatchStatus.VoiceOverTranslation() && VoiceOverTranslationYandexSettings.votEnabled.getValue();
    }

    /**
     * Requests the translation, downloads it and saves it. The video itself is already saved, so every
     * failure is only reported and never fails the download.
     *
     * @param saved The download the voice-over belongs to, whose file name the MP3 follows.
     */
    static void save(Context context, OfflineDownloader.Task task, OfflineVideo saved) {
        File download = null;
        try {
            task.showExtrasStatus(str("revanced_offline_voice_over_preparing"));
            String language = VoiceOverTranslationYandexSettings.votTargetLanguage.getValue();
            VotApiClient.TranslationResult result = translate(task, language);

            task.showExtrasStatus(str("revanced_offline_voice_over_saving"));
            download = fetchAudio(context, task, result.audioUrl());
            Uri uri = publish(context, task, saved, language, download);
            Logger.printInfo(() -> "Saved the voice-over of " + task.key + " to " + uri);
            Utils.showToastShort(str("revanced_offline_voice_over_saved",
                    OfflineMediaStore.Collection.AUDIO.relativePath(OfflineOptions.audioFolder())));
        } catch (CancellationException ex) {
            Logger.printInfo(() -> "Voice-over of " + task.key + " cancelled");
        } catch (VoiceOverUnavailable ex) {
            Logger.printInfo(() -> "No voice-over for " + task.key + ": " + ex.getMessage());
            Utils.showToastLong(str("revanced_offline_voice_over_failed", ex.getMessage()));
        } catch (Exception ex) {
            Logger.printException(() -> "Could not save the voice-over of " + task.key, ex);
            Utils.showToastLong(str("revanced_offline_voice_over_failed", ex.getClass().getSimpleName()));
        } finally {
            if (download != null && !download.delete()) {
                Logger.printDebug(() -> "Could not delete " + task.key + " voice-over scratch file");
            }
        }
    }

    /** The translation cannot be had, for a reason the user can act on. */
    private static final class VoiceOverUnavailable extends IOException {
        VoiceOverUnavailable(String reason) {
            super(reason);
        }
    }

    private static VotApiClient.TranslationResult translate(OfflineDownloader.Task task, String targetLanguage)
            throws VoiceOverUnavailable {
        String sourceLanguage = VoiceOverTranslationYandexSettings.votSourceLanguage.getValue();
        if (!sourceLanguage.isEmpty() && !"auto".equalsIgnoreCase(sourceLanguage)
                && sourceLanguage.equals(targetLanguage)) {
            throw new VoiceOverUnavailable(str("revanced_offline_voice_over_same_language"));
        }

        double seconds = task.resolved.lengthMs() / 1000.0;
        if (seconds <= 0) seconds = UNKNOWN_DURATION_SECONDS;
        if (seconds > MAX_DURATION_SECONDS) throw new VoiceOverUnavailable(str("revanced_offline_voice_over_too_long"));

        TranslationRequest request = new TranslationRequest(task);
        VotApiClient.TranslationResult result = VotApiClient.pollUntilReady("https://youtu.be/" + task.videoId,
                seconds, sourceLanguage, targetLanguage, task.title, 0, request);
        if (task.cancelled) throw new CancellationException();

        if (result != null && result.audioUrl() != null && !result.audioUrl().isEmpty()) return result;
        throw new VoiceOverUnavailable(str(request.sessionRequired
                ? "revanced_vot_auth_required" : "revanced_vot_stream_not_ready"));
    }

    /** Polling behaviour of one download: it ends with the task, or when Yandex takes too long. */
    private static final class TranslationRequest implements VotApiClient.PollHandler {
        private final OfflineDownloader.Task task;
        private final long deadline = System.currentTimeMillis() + TRANSLATION_DEADLINE_MS;
        private final VotAudioUploadState audioUpload = new VotAudioUploadState();
        boolean sessionRequired;

        TranslationRequest(OfflineDownloader.Task task) {
            this.task = task;
        }

        @Override
        public boolean isCancelled() {
            return task.cancelled || Thread.currentThread().isInterrupted() || System.currentTimeMillis() >= deadline;
        }

        @Override
        public void onAudioReady(VotApiClient.TranslationResult result) {
        }

        /** Yandex asks for the original audio of videos it cannot fetch itself. */
        @Override
        public void onAudioRequested(String videoUrl, String translationId) {
            audioUpload.upload(task.videoId, videoUrl, translationId);
        }

        @Override
        public boolean onFailed(VotApiClient.TranslationResult failed) {
            if (!VoiceOverTranslationYandexSettings.votUseLiveVoices.getValue() || !VotApiClient.isLivelyVoiceUnavailableError(failed.message())) {
                return false;
            }
            // The same recovery as the player: plain voices instead of live voices.
            VoiceOverTranslationYandexSettings.votUseLiveVoices.setValue(false);
            Utils.runOnMainThread(() -> Utils.showToastShort(str("revanced_vot_live_voices_unavailable")));
            return true;
        }

        @Override
        public void onSessionRequired() {
            sessionRequired = true;
        }

        @Override
        public void onWaiting(int waitSeconds, boolean isFirstWait) {
            if (isFirstWait) task.showExtrasStatus(str("revanced_offline_voice_over_waiting"));
        }
    }

    /** Through the VOT proxy first when the setting asks for it, then straight from Yandex. */
    private static File fetchAudio(Context context, OfflineDownloader.Task task, String audioUrl) throws IOException {
        List<String> urls = new ArrayList<>(2);
        if (VoiceOverTranslationYandexSettings.votAudioProxyEnabled.getValue()) urls.add(VotApiClient.toProxyAudioUrl(audioUrl));
        urls.add(audioUrl);

        IOException last = null;
        for (String url : urls) {
            try {
                return download(context, task, url);
            } catch (IOException ex) {
                Logger.printInfo(() -> "Could not download the voice-over of " + task.key, ex);
                last = ex;
            }
        }
        throw last;
    }

    private static File download(Context context, OfflineDownloader.Task task, String audioUrl) throws IOException {
        String location = audioUrl;
        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
            HttpURLConnection connection = Requester.openHttpConnection(location);
            try {
                connection.setConnectTimeout(15_000);
                connection.setReadTimeout(60_000);
                connection.setInstanceFollowRedirects(false);
                connection.setRequestProperty("User-Agent", USER_AGENT);
                connection.setRequestProperty("Accept", "*/*");
                connection.setRequestProperty("Accept-Encoding", "identity");

                int status = connection.getResponseCode();
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    String next = connection.getHeaderField("Location");
                    if (next == null || next.isEmpty()) throw new IOException("Redirect without a location");
                    location = new URL(new URL(location), next).toString();
                    continue;
                }
                if (status != HttpURLConnection.HTTP_OK) throw new IOException("Voice-over HTTP " + status);

                return copyToScratch(context, task, connection);
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Too many redirects");
    }

    private static File copyToScratch(Context context, OfflineDownloader.Task task, HttpURLConnection connection)
            throws IOException {
        File scratch = File.createTempFile("voice_over_", ".mp3", context.getCacheDir());
        boolean complete = false;
        try (InputStream input = connection.getInputStream(); FileOutputStream output = new FileOutputStream(scratch)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) != -1) {
                if (task.cancelled) throw new CancellationException();
                output.write(buffer, 0, read);
            }
            complete = true;
        } finally {
            if (!complete && !scratch.delete()) Logger.printDebug(() -> "Could not delete " + scratch);
        }
        if (scratch.length() < MIN_AUDIO_BYTES) {
            if (!scratch.delete()) Logger.printDebug(() -> "Could not delete " + scratch);
            throw new IOException("The voice-over is empty");
        }
        return scratch;
    }

    /** {@code <video file name>.<language>.mp3} in the audio folder, tagged with the title and the channel. */
    private static Uri publish(Context context, OfflineDownloader.Task task, OfflineVideo saved,
                               String language, File audio) throws IOException {
        String base = OfflineFileNames.stripExtension(saved.displayName) + "." + fileNameLanguage(language);
        String folder = OfflineOptions.audioFolder();
        String unique = OfflineFileNames.uniqueBaseName(base, "mp3", name ->
                OfflineMediaStore.find(context, OfflineMediaStore.Collection.AUDIO, folder, name) != null);

        OfflineMediaStore.Pending pending = OfflineMediaStore.create(context, OfflineMediaStore.Collection.AUDIO,
                folder, unique + ".mp3");
        try {
            // Not closed: the descriptor belongs to the pending item, which closes it.
            FileOutputStream output = new FileOutputStream(pending.fileDescriptor());
            if (!startsWithId3(audio)) output.write(id3Tag(task.resolved.title(), task.resolved.author()));
            try (FileInputStream input = new FileInputStream(audio)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
            }
            output.flush();
            return pending.commit();
        } catch (Throwable ex) {
            pending.abort();
            throw ex;
        }
    }

    /** The language code as part of a file name: letters, digits and dashes only. */
    static String fileNameLanguage(String language) {
        String clean = language.replaceAll("[^A-Za-z0-9-]", "");
        return clean.isEmpty() ? "voiceover" : clean;
    }

    private static boolean startsWithId3(File file) throws IOException {
        byte[] head = new byte[ID3_MAGIC.length];
        try (FileInputStream input = new FileInputStream(file)) {
            return input.read(head) == head.length && Arrays.equals(head, ID3_MAGIC);
        }
    }

    /** An ID3v2.4 tag with the title (TIT2) and the artist (TPE1), so music players show what it is. */
    static byte[] id3Tag(String title, @Nullable String artist) {
        ByteArrayOutputStream frames = new ByteArrayOutputStream();
        writeTextFrame(frames, "TIT2", title);
        if (artist != null && !artist.isEmpty()) writeTextFrame(frames, "TPE1", artist);

        byte[] body = frames.toByteArray();
        ByteArrayOutputStream tag = new ByteArrayOutputStream(10 + body.length);
        tag.writeBytes(ID3_MAGIC);
        tag.write(4); // Version 2.4.0.
        tag.write(0);
        tag.write(0); // No flags.
        tag.writeBytes(synchsafe(body.length));
        tag.writeBytes(body);
        return tag.toByteArray();
    }

    private static void writeTextFrame(ByteArrayOutputStream frames, String id, String text) {
        byte[] utf8 = text.getBytes(StandardCharsets.UTF_8);
        frames.writeBytes(id.getBytes(StandardCharsets.US_ASCII));
        frames.writeBytes(synchsafe(utf8.length + 1));
        frames.write(0);
        frames.write(0); // No flags.
        frames.write(3); // Text encoding: UTF-8.
        frames.writeBytes(utf8);
    }

    /** Four bytes of seven bits each, the size format of ID3v2.4. */
    private static byte[] synchsafe(int value) {
        return new byte[]{(byte) (value >> 21 & 0x7F), (byte) (value >> 14 & 0x7F),
                (byte) (value >> 7 & 0x7F), (byte) (value & 0x7F)};
    }
}
