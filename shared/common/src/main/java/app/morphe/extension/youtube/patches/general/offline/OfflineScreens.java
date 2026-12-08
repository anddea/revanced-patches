/*
 * Copyright (C) 2026 lavinhoque33
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-11-24.
 * Written by lavinhoque33, 2026-10-10.
 * Modified by lavinhoque33, 2026-10-24.
 */

package app.morphe.extension.youtube.patches.general.offline;

import app.reseam.runtime.Export;
import app.morphe.extension.youtube.patches.InAppDownloadsPatch;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.protobuf.MessageLite;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.WeakHashMap;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.*;

/**
 * Hosts the offline library and player screens in the hijacked {@code LicenseActivity}, the
 * same activity the RVX settings use. The screen is chosen by the intent data string.
 */
@SuppressWarnings("unused")
public final class OfflineScreens {
    public static final String LIBRARY_INTENT = "rvx_offline_library_intent";
    public static final String PLAYER_INTENT = "rvx_offline_player_intent";
    /** {@link OfflineVideo#key()} of a library entry, or {@link OfflineDownloader.Task#key} of a download. */
    static final String EXTRA_VIDEO_ID = "rvx_offline_video_id";
    static final String EXTRA_PREFER_YOUTUBE = "rvx_offline_prefer_youtube_player";

    private static final String LICENSE_ACTIVITY = "com.google.android.libraries.social.licenses.LicenseActivity";
    private static final String DOWNLOADS_BROWSE_ID = "FEdownloads";
    private static final byte[] DOWNLOADS_BROWSE_ID_BYTES = DOWNLOADS_BROWSE_ID.getBytes(StandardCharsets.UTF_8);

    // modified by lavinhoque33, 2026-10-15: field numbers of the commands in YouTube's innertube
    // protocol. browseEndpoint carries the browse id as field 1; the Downloads page endpoint is the
    // command of the "Downloads" row in the You tab's library list.
    private static final int BROWSE_ENDPOINT_FIELD = 48687626;
    private static final int DOWNLOADS_PAGE_ENDPOINT_FIELD = 167315449;

    static final String SORT_NEWEST = "NEWEST";
    static final String SORT_OLDEST = "OLDEST";
    static final String SORT_TITLE = "TITLE";
    static final String SORT_SIZE = "SIZE";

    /** A screen living in one LicenseActivity instance. */
    interface Screen {
        /** @return True if the back press was handled and the activity must stay. */
        boolean onBackPressed();

        void onResume();

        void onPause();

        void onDestroy();
    }

    private static final WeakHashMap<Activity, Screen> screens = new WeakHashMap<>();
    private static final WeakHashMap<Activity, PendingPlayerOpen> pendingPlayerOpens = new WeakHashMap<>();
    private static boolean lifecycleCallbacksRegistered;

    private OfflineScreens() {
    }

    // region intents

    static Intent libraryIntent(Context context) {
        return hostIntent(context, LIBRARY_INTENT);
    }

    static Intent playerIntent(Context context, @Nullable String key) {
        Intent intent = hostIntent(context, PLAYER_INTENT);
        if (key != null) intent.putExtra(EXTRA_VIDEO_ID, key);
        return intent;
    }

    /** A player intent that opens YouTube's player when it can play the video, else the built-in player. */
    static Intent preferYouTubePlayerIntent(Context context, String key) {
        return playerIntent(context, key).putExtra(EXTRA_PREFER_YOUTUBE, true);
    }

    private static Intent hostIntent(Context context, String key) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.setData(Uri.parse(key));
        intent.setClassName(context.getPackageName(), LICENSE_ACTIVITY);
        return intent;
    }

    private static void start(@Nullable Context context, Intent intent) {
        if (context == null) context = Utils.getActivity();
        if (context == null) context = Utils.getContext();
        if (!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (Exception ex) {
            Logger.printException(() -> "Could not open the offline screen", ex);
        }
    }

    @Export
    public static void openLibrary(@Nullable Context context) {
        Context base = context != null ? context : Utils.getContext();
        start(context, libraryIntent(base));
    }

    /**
     * Plays a download, in YouTube's player if the setting is on and it can play the file,
     * otherwise in the built-in player.
     */
    static void openPlayer(Activity activity, String key) {
        PendingPlayerOpen pending = pendingPlayerOpens.get(activity);
        if (pending != null && key.equals(pending.key)) return;

        OfflineVideo video = OfflineIndex.get(key);
        queuePlayerOpen(activity, key, video, false);
    }

    static void openBuiltInPlayer(Activity activity, String key) {
        cancelPendingOpen(activity);
        start(activity, playerIntent(activity, key));
    }

    private static void queuePlayerOpen(Activity activity, @Nullable String key, @Nullable OfflineVideo video,
                                        boolean inHost) {
        cancelPendingOpen(activity);
        PendingPlayerOpen request = new PendingPlayerOpen(activity, key, video, inHost);
        pendingPlayerOpens.put(activity, request);
        request.start();
    }

    private static void cancelPendingOpen(Activity activity) {
        PendingPlayerOpen request = pendingPlayerOpens.remove(activity);
        if (request != null) request.handler.removeCallbacksAndMessages(null);
    }

    /** Main-thread launch state. Replacing or leaving a row invalidates its worker result. */
    private static final class PendingPlayerOpen {
        private final Activity activity;
        @Nullable
        private final String key;
        @Nullable
        private final OfflineVideo video;
        private final boolean inHost;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable timeout = () -> probeFinished(false);
        private boolean resumed;
        private boolean resolved;
        private boolean useWatchPlayer;

        private PendingPlayerOpen(Activity activity, @Nullable String key, @Nullable OfflineVideo video,
                                  boolean inHost) {
            this.activity = activity;
            this.key = key;
            this.video = video;
            this.inHost = inHost;
            // A library tap already has a resumed host. A notification opens a new activity.
            resumed = !inHost;
        }

        private void start() {
            if (video == null || !OfflineStreamSource.canTryWatchPlayer(video)) {
                resolved = true;
                openIfReady();
                return;
            }

            // DNS resolution may outlive a socket timeout. Do not leave the user waiting for it.
            handler.postDelayed(timeout, OfflineWatchProbe.TIMEOUT_MS);
            WeakReference<PendingPlayerOpen> owner = new WeakReference<>(this);
            Utils.runOnBackgroundThread(() -> {
                boolean reachable = OfflineWatchProbe.isReachable();
                PendingPlayerOpen request = owner.get();
                if (request != null) request.handler.post(() -> request.probeFinished(reachable));
            });
        }

        private void probeFinished(boolean reachable) {
            if (pendingPlayerOpens.get(activity) != this || resolved) return;
            handler.removeCallbacks(timeout);
            resolved = true;
            useWatchPlayer = reachable;
            if (!reachable) {
                Logger.printInfo(() -> "YouTube reachability probe failed or timed out; using the built-in player for "
                        + key);
            }
            openIfReady();
        }

        private void openIfReady() {
            if (!resumed || !resolved || activity.isFinishing() || activity.isDestroyed()) return;

            boolean openedWatchPlayer = useWatchPlayer && video != null
                    && OfflineStreamSource.openWatchPlayer(activity, video);
            if (inHost) {
                activity.getIntent().removeExtra(EXTRA_PREFER_YOUTUBE);
                if (openedWatchPlayer) {
                    activity.finish();
                } else {
                    Screen screen = showScreen(activity, false);
                    if (screen != null) screen.onResume();
                }
                cancelPendingOpen(activity);
            } else {
                if (!openedWatchPlayer) OfflineScreens.start(activity, playerIntent(activity, key));

                // Suppress a second tap while Android is bringing the next activity forward.
                handler.postDelayed(() -> {
                    if (pendingPlayerOpens.get(activity) == this) cancelPendingOpen(activity);
                }, ViewConfiguration.getDoubleTapTimeout());
            }
        }
    }

    // endregion

    // region injection points

    /**
     * Injection point, from {@code YouTubeActivityHook.initialize}.
     *
     * @return True if the activity hosts an offline screen.
     */
    @Export
    public static boolean initialize(Activity activity) {
        String data = activity.getIntent().getDataString();
        final boolean library = LIBRARY_INTENT.equals(data);
        final boolean player = PLAYER_INTENT.equals(data);
        if (!library && !player) return false;

        registerLifecycleCallbacks(activity);

        if (player && activity.getIntent().getBooleanExtra(EXTRA_PREFER_YOUTUBE, false)) {
            String key = activity.getIntent().getStringExtra(EXTRA_VIDEO_ID);
            OfflineVideo video = key == null ? null : OfflineIndex.get(key);
            queuePlayerOpen(activity, key, video, true);
            return true;
        }

        showScreen(activity, library);
        return true;
    }

    @Nullable
    private static Screen showScreen(Activity activity, boolean library) {
        try {
            Screen screen = library ? new OfflineLibraryScreen(activity) : new OfflinePlayerScreen(activity);
            screens.put(activity, screen);
            Logger.printInfo(() -> "Showing offline " + (library ? "library" : "player"));
            return screen;
        } catch (Exception ex) {
            Logger.printException(() -> "Could not show the offline screen", ex);
        }
        return null;
    }

    /**
     * Injection point, from the patched {@code LicenseActivity.finish()}.
     *
     * @return True if the screen handled the back press and the activity must stay.
     */
    @Export
    public static boolean handleBackPress(Activity activity) {
        Screen screen = screens.get(activity);
        return screen != null && screen.onBackPressed();
    }

    /**
     * @return If the activity hosts an offline screen, whose back presses must not reach the
     * settings search.
     */
    public static boolean hostsScreen(Activity activity) {
        return screens.containsKey(activity) || pendingPlayerOpens.containsKey(activity);
    }

    /**
     * Injection point, at the start of YouTube's browse-endpoint command handler.
     * Opens the offline library instead of YouTube's Downloads page. The navigation is cancelled,
     * so YouTube stays on the current page and Back from the library returns there.
     *
     * @return True to cancel YouTube's navigation.
     */
    @Export
    public static boolean openLibraryInsteadOfBrowse(@Nullable String browseId) {
        return DOWNLOADS_BROWSE_ID.equals(browseId) && openLibraryInsteadOfDownloadsPage();
    }

    // modified by lavinhoque33, 2026-10-15: the You tab library row opens the Downloads page with a
    // dedicated endpoint, which never reaches the browse-endpoint handler. Every command is checked
    // where YouTube resolves it, so each entry to the Downloads page is replaced.
    /**
     * Injection point, at the start of YouTube's command resolver.
     * Opens the offline library instead of YouTube's Downloads page for the two commands that
     * navigate to it: a browse endpoint with the browse id "FEdownloads" and the Downloads page
     * endpoint (used by the library row of the You tab). The command is cancelled, so YouTube stays
     * on the current page and Back from the library returns there.
     *
     * @param command The command, a protobuf message.
     * @return True to cancel YouTube's command.
     */
    @Export
    public static boolean openLibraryInsteadOfCommand(@Nullable Object command) {
        if (!(command instanceof MessageLite message)
                || InAppDownloadsPatch.isEnabled()
                || !GeneralOverrideButtonsSettings.inAppDownloader.getValue()
                || !GeneralOverrideButtonsSettings.replaceDownloadsPage.getValue()) {
            return false;
        }
        try {
            return isDownloadsPageCommand(message.toByteArray()) && openLibraryInsteadOfDownloadsPage();
        } catch (Exception ex) {
            Logger.printException(() -> "Could not check the command for the Downloads page", ex);
            return false;
        }
    }

    private static boolean openLibraryInsteadOfDownloadsPage() {
        if (InAppDownloadsPatch.isEnabled() || !GeneralOverrideButtonsSettings.inAppDownloader.getValue() || !GeneralOverrideButtonsSettings.replaceDownloadsPage.getValue()) return false;
        Logger.printInfo(() -> "Replacing the Downloads page with the offline library");
        Utils.runOnMainThread(() -> openLibrary(Utils.getActivity()));
        return true;
    }

    /**
     * Reads the top-level fields of a serialized command. The field numbers are part of YouTube's
     * protocol, so they do not change with the obfuscated class names of each app version.
     */
    static boolean isDownloadsPageCommand(byte[] command) {
        int[] position = {0};
        while (position[0] < command.length) {
            long tag = readVarint(command, position);
            int wireType = (int) (tag & 7);
            int field = (int) (tag >>> 3);
            if (wireType == 2) {
                int length = (int) readVarint(command, position);
                int start = position[0];
                if (length < 0 || start + length > command.length) return false;
                if (field == DOWNLOADS_PAGE_ENDPOINT_FIELD) return true;
                if (field == BROWSE_ENDPOINT_FIELD && browseIdEquals(command, start, start + length)) {
                    return true;
                }
                position[0] = start + length;
            } else if (wireType == 0) {
                readVarint(command, position);
            } else if (wireType == 1) {
                position[0] += 8;
            } else if (wireType == 5) {
                position[0] += 4;
            } else {
                return false;
            }
        }
        return false;
    }

    /** @return If field 1 (browseId) of the browse endpoint in [start, end) is "FEdownloads". */
    private static boolean browseIdEquals(byte[] data, int start, int end) {
        int[] position = {start};
        while (position[0] < end) {
            long tag = readVarint(data, position);
            int wireType = (int) (tag & 7);
            if (wireType != 2) return false;
            int length = (int) readVarint(data, position);
            int valueStart = position[0];
            if (length < 0 || valueStart + length > end) return false;
            if ((tag >>> 3) == 1) {
                if (length != DOWNLOADS_BROWSE_ID_BYTES.length) return false;
                for (int i = 0; i < length; i++) {
                    if (data[valueStart + i] != DOWNLOADS_BROWSE_ID_BYTES[i]) return false;
                }
                return true;
            }
            position[0] = valueStart + length;
        }
        return false;
    }

    private static long readVarint(byte[] data, int[] position) {
        long result = 0;
        for (int shift = 0; shift < 64 && position[0] < data.length; shift += 7) {
            byte b = data[position[0]++];
            result |= (long) (b & 0x7F) << shift;
            if (b >= 0) return result;
        }
        position[0] = data.length;
        return -1;
    }

    // endregion

    // region lifecycle

    private static void registerLifecycleCallbacks(Activity activity) {
        if (lifecycleCallbacksRegistered) return;
        lifecycleCallbacksRegistered = true;
        // LicenseActivity has no lifecycle methods left after the settings patch, so the
        // application callbacks forward them to the screen of that instance.
        activity.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                Screen screen = screens.get(activity);
                PendingPlayerOpen pending = pendingPlayerOpens.get(activity);
                if (screen == null && pending != null) {
                    pending.resumed = true;
                    pending.openIfReady();
                    return;
                }
                if (screen != null) screen.onResume();
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
                PendingPlayerOpen pending = pendingPlayerOpens.get(activity);
                if (pending != null) {
                    if (pending.inHost) pending.resumed = false;
                    else cancelPendingOpen(activity);
                }
                Screen screen = screens.get(activity);
                if (screen != null) screen.onPause();
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
                cancelPendingOpen(activity);
                Screen screen = screens.remove(activity);
                if (screen != null) screen.onDestroy();
            }
        });
    }

    // endregion

    // region library order

    /** @return The videos in the library display order of the chosen sort. */
    static List<OfflineVideo> sorted(List<OfflineVideo> videos) {
        List<OfflineVideo> result = new ArrayList<>(videos);
        Comparator<OfflineVideo> comparator = switch (GeneralOverrideButtonsSettings.offlineLibrarySort.getValue()) {
            case SORT_OLDEST -> Comparator.comparingLong(video -> video.downloadedAt);
            case SORT_TITLE -> Comparator.comparing(video -> video.title.toLowerCase(Locale.ROOT));
            case SORT_SIZE -> Comparator.comparingLong((OfflineVideo video) -> video.sizeBytes).reversed();
            default -> Comparator.comparingLong((OfflineVideo video) -> video.downloadedAt).reversed();
        };
        result.sort(comparator);
        return result;
    }

    static List<String> order() {
        List<String> keys = new ArrayList<>();
        for (OfflineVideo video : sorted(OfflineIndex.getAll())) keys.add(video.key());
        return keys;
    }

    // endregion
}
