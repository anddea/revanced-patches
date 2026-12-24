/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 * Written by lavinhoque33, 2026-12-10.
 */

package app.morphe.extension.youtube.shared;

import androidx.annotation.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The title and the channel of the videos whose player response was loaded, by video id.
 * <p>
 * The player loads the response of videos that are not played yet, such as the video that follows by itself,
 * so the title and the channel that were loaded last are not the ones of the video that is playing. Whatever
 * shows them for the playing video has to ask for that video.
 * <p>
 * The latest videos are kept, so a video that plays again after many others were loaded, such as the Shorts
 * of a feed, is not known any more and its title is left as it was shown. Safe to use from any thread.
 */
public final class LoadedVideoMetadata {

    /**
     * What a loaded player response says about its video.
     */
    public static final class Entry {
        public final String title;
        public final String channelName;

        Entry(String title, String channelName) {
            this.title = title;
            this.channelName = channelName;
        }
    }

    private final Map<String, Entry> entries;
    private final Map<String, Boolean> shortIds;

    /**
     * @param limit The number of videos kept, and the number of Shorts that are remembered as Shorts.
     */
    public LoadedVideoMetadata(int limit) {
        entries = boundedMap(limit);
        shortIds = boundedMap(limit);
    }

    private static <V> Map<String, V> boundedMap(int limit) {
        return new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, V> eldest) {
                return size() > limit;
            }
        };
    }

    /**
     * Remembers what the player response of a video says about it. Nothing is remembered without a video id.
     */
    public synchronized void remember(String videoId, String title, String channelName) {
        if (videoId.isEmpty()) return;

        entries.put(videoId, new Entry(title, channelName));
    }

    /**
     * @return What the player response of the video said, or null if no response of it is known.
     */
    @Nullable
    public synchronized Entry get(String videoId) {
        return entries.get(videoId);
    }

    /**
     * Remembers that the video is a Short, as the Shorts that are open have the same video information
     * as the other videos.
     */
    public synchronized void markShort(String videoId) {
        if (!videoId.isEmpty()) shortIds.put(videoId, Boolean.TRUE);
    }

    public synchronized boolean isShort(String videoId) {
        return shortIds.containsKey(videoId);
    }
}
