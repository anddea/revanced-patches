/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.youtube.patches.utils;

import app.reseam.runtime.Export;
import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.PlayerResponse;
import android.text.Spanned;
import android.widget.TextView;
import java.util.WeakHashMap;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import android.text.SpannableString;
import app.morphe.extension.shared.patches.LithoRelayoutPatch;
import app.morphe.extension.shared.utils.Utils;

import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import app.morphe.extension.shared.utils.Logger;

@SuppressWarnings("unused")
public class ReturnYouTubeChannelNamePatch {

    /**
     * The last character of some handles is an official channel certification mark.
     * This was in the form of nonBreakSpaceCharacter before SpannableString was made.
     */
    private static final String NON_BREAK_SPACE_CHARACTER = "\u00A0";


    // Native TextViews are bound and refreshed on the main thread. Never retain their hosts.
    private static final Map<TextView, Boolean> textViews = new WeakHashMap<>();
    private static final AtomicBoolean textViewRefreshScheduled = new AtomicBoolean();
    private static final String SHORTS_CHANNEL_CONTEXT = "|reel_channel_bar_inner.";

    private static void refreshLabels() {
        LithoRelayoutPatch.relayoutOutdatedTexts();
        if (textViewRefreshScheduled.compareAndSet(false, true)) {
            Utils.runOnMainThreadDelayed(() -> {
                textViewRefreshScheduled.set(false);
                for (TextView view : new ArrayList<>(textViews.keySet())) {
                    CharSequence text = view.getText();
                    ChannelNameSpan span = getChannelNameSpan(text);
                    if (span == null) textViews.remove(view);
                    else if (span.isOutdated()) view.setText(onCharSequenceLoaded(SHORTS_CHANNEL_CONTEXT, text));
                }
            }, 100);
        }
    }

    /** Intercepts all text assignments on the optional native Shorts text renderer. */
    @Export
    public static CharSequence onTextViewTextLoaded(TextView view, CharSequence text) {
        if (text == null || getChannelNameSpan(text) == null) {
            textViews.remove(view);
            return text;
        }
        textViews.put(view, Boolean.TRUE);
        // Also covers stale prefetch text assigned after the metadata refresh already ran.
        return onCharSequenceLoaded(SHORTS_CHANNEL_CONTEXT, text);
    }

    /**
     * Key: channelId, Value: channelName.
     */
    private static final Map<String, String> channelIdMap = Collections.synchronizedMap(
            new LinkedHashMap<>(20) {
                private static final int CACHE_LIMIT = 128;

                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry eldest) {
                    return size() > CACHE_LIMIT; // Evict the oldest entry if over the cache limit.
                }
            });

    /**
     * Key: normalized handle, Value: channelId. Names are resolved from channelIdMap.
     */
    private static final Map<String, String> channelHandleIdMap = Collections.synchronizedMap(
            new LinkedHashMap<>(20) {
                private static final int CACHE_LIMIT = 128;

                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry eldest) {
                    return size() > CACHE_LIMIT; // Evict the oldest entry if over the cache limit.
                }
            });

    /**
     * This method is only invoked on Shorts and is updated whenever the user swipes up or down on the Shorts.
     */
    @Export
    public static void newShortsVideoStarted(@NonNull String newlyLoadedChannelId, @NonNull String newlyLoadedChannelName,
                                             @NonNull String newlyLoadedVideoId, @NonNull String newlyLoadedVideoTitle,
                                             final long newlyLoadedVideoLength, boolean newlyLoadedLiveStreamValue) {
        setCachedChannelName(newlyLoadedChannelId, newlyLoadedChannelName);
    }

    /**
     * Reads both values from the same player response, independently of duration/seekbar updates.
     * Shorts may not dispatch another duration callback while their author label is visible.
     */
    @Export
    public static void onChannelMetadataLoaded(@Nullable String channelId, @Nullable String channelName) {
        if (channelId == null || channelName == null || channelId.isEmpty() || channelName.isEmpty()) {
            Logger.printDebug(() -> "Player response author missing: channelId=" + channelId + ", name=" + channelName);
            return;
        }
        setCachedChannelName(channelId, channelName);
    }

    /** Author data from the same already-fetched playback response, before native decoding. */
    public static void onStreamingMetadataLoaded(String requestedVideoId, PlayerResponse response) {
        if (!ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue() || !response.hasVideoDetails()) return;
        var details = response.getVideoDetails();
        if (!requestedVideoId.equals(details.getVideoId())) return;
        onChannelMetadataLoaded(details.getChannelId(), details.getOwnerChannelName());
    }

    @NonNull
    public static String getCachedChannelName(@NonNull String channelId) {
        String cachedChannelName = channelIdMap.get(channelId);
        return cachedChannelName == null ? "" : cachedChannelName;
    }

    public static void setCachedChannelName(@NonNull String channelId, @NonNull String channelName) {
        if (channelId.isEmpty() || channelName.isEmpty()) {
            return;
        }
        String previous = channelIdMap.put(channelId, channelName);
        if (!channelName.equals(previous) && ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue()) {
            Logger.printDebug(() -> "Shorts author metadata: " + channelId + " -> " + channelName);
            refreshLabels();
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static CharSequence onCharSequenceLoaded(@NonNull Object conversionContext,
                                                    @NonNull CharSequence charSequence) {
        try {
            if (!ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue()) {
                return charSequence;
            }
            final String conversionContextString = conversionContext.toString();
            if (!conversionContextString.contains("|reel_channel_bar_inner.")) {
                return charSequence;
            }
            ChannelNameSpan existing = getChannelNameSpan(charSequence);
            final String handle = existing == null ? charSequence.toString() : existing.handle();
            if (!handle.startsWith("@")) return charSequence;

            String replacement = getChannelName(handle).toString();
            // Eviction or missing identity must not undo an already resolved label.
            if (existing != null && replacement.equals(handle)) return charSequence;
            if (existing != null && replacement.contentEquals(charSequence)) return charSequence;

            SpannableString result = charSequence instanceof Spanned spanned
                    ? Utils.newSpanUsingStylingOfAnotherSpan(spanned, replacement)
                    : new SpannableString(replacement);
            for (ChannelNameSpan span : result.getSpans(0, result.length(), ChannelNameSpan.class)) {
                result.removeSpan(span);
            }
            // Even an unresolved handle must be tracked: metadata can arrive after mounting.
            result.setSpan(new ChannelNameSpan(handle, replacement), 0, result.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return result;
        } catch (Exception ex) {
            Logger.printException(() -> "onCharSequenceLoaded failed", ex);
        }
        return charSequence;
    }

    private static ChannelNameSpan getChannelNameSpan(CharSequence text) {
        if (text instanceof Spanned spanned) {
            ChannelNameSpan[] spans = spanned.getSpans(0, text.length(), ChannelNameSpan.class);
            if (spans.length != 0) return spans[0];
        }
        return null;
    }

    /** Identity stays attached to cached/reused text; it never comes from the playing video. */
    private record ChannelNameSpan(String handle, String displayedText) implements LithoRelayoutPatch.RelayoutSpan {
        @Override public boolean isOutdated() {
            if (!ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue()) return false;
            String resolved = getChannelName(handle).toString();
            return !resolved.equals(handle) && !resolved.equals(displayedText);
        }
    }

    private static CharSequence getChannelName(@NonNull String handle) {
        final String trimmedHandle = handle.replaceAll(NON_BREAK_SPACE_CHARACTER, "");

        String channelId = channelHandleIdMap.get(trimmedHandle);
        String cachedChannelName = channelId == null ? null : channelIdMap.get(channelId);
        // Rendering can precede the playback callback, or belong to a prefetched Short.
        // Never infer identity from the last playing video: that poisons the handle cache.
        if (cachedChannelName == null || cachedChannelName.isEmpty()) return handle;

        if (handle.contains(NON_BREAK_SPACE_CHARACTER)) {
            cachedChannelName += NON_BREAK_SPACE_CHARACTER;
        }
        String replacedChannelName = cachedChannelName;
        Logger.printDebug(() -> "Replace Handle " + handle + " to " + replacedChannelName);
        return replacedChannelName;
    }

    public synchronized static void setLastShortsChannelId(@NonNull String handle, @NonNull String channelId) {
        String normalizedHandle = handle.replace(NON_BREAK_SPACE_CHARACTER, "").trim();
        if (!normalizedHandle.startsWith("@") || normalizedHandle.length() == 1 || channelId.isEmpty()) return;
        // Either side of the identity/name pair may arrive last, including after mounting.
        String previous = channelHandleIdMap.put(normalizedHandle, channelId);
        if (!channelId.equals(previous) && ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue()) {
            refreshLabels();
        }
    }
}
