/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Hoàng Gia Bảo (https://github.com/YT-Advanced)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-21.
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

package app.morphe.extension.music.patches.flyout;

import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.music.settings.FlyoutMenuSettings;
import static app.morphe.extension.shared.utils.ResourceUtils.getIdentifier;
import static app.morphe.extension.shared.utils.Utils.clickView;
import static app.morphe.extension.shared.utils.Utils.runOnMainThreadDelayed;

import android.app.Activity;
import android.net.Uri;
import android.util.Base64;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import app.morphe.extension.music.patches.DownloadsPatch;
import app.morphe.extension.music.patches.downloads.DownloadedMark;
import app.morphe.extension.music.patches.components.DownloadedMarkFilter;
import app.morphe.extension.shared.patches.components.ContextInterface;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.List;
import java.util.regex.Pattern;

import app.morphe.extension.music.patches.actionbar.ActionBarPatch;
import app.morphe.extension.music.shared.VideoInformation;
import app.morphe.extension.music.shared.VideoType;
import app.morphe.extension.music.utils.ExtendedUtils;
import app.morphe.extension.music.utils.VideoUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class FlyoutPatch {
    /**
     * Exposes the serialized command protobuf through a stable, non-obfuscated interface.
     */
    public interface ProtocolBufferFieldInterface {
        byte[] toByteArray();
    }

    /** Implemented on the app's menu item protobuf by the patch. */
    public interface ItemFactory {
        Object rvxWithBytes(byte[] bytes);
    }

    @Export
    public static List<?> withDownloadItem(List<?> items) {
        return FlyoutDownloadEntry.withDownloadItem(items);
    }

    static boolean overridesDownloadItem() {
        return DownloadsPatch.isEnabled() || isFlyoutMenuOverridden();
    }

    private static final ToggleValue DISABLE_TRIM_SILENCE =
            FlyoutMenuSettings.disableTrimSilence;
    private static final ToggleValue ENABLE_COMPACT_DIALOG =
            FlyoutMenuSettings.enableCompactDialog;
    private static final ToggleValue REPLACE_FLYOUT_MENU_DISMISS_QUEUE =
            FlyoutMenuSettings.replaceFlyoutMenuDismissQueue;
    private static final ToggleValue REPLACE_FLYOUT_MENU_REPORT =
            FlyoutMenuSettings.replaceFlyoutMenuReport;
    private static final ToggleValue REPLACE_FLYOUT_MENU_REPORT_ONLY_PLAYER =
            FlyoutMenuSettings.replaceFlyoutMenuReportOnlyPlayer;
    private static final boolean HIDE_FLYOUT_MENU_LIKE_DISLIKE =
            FlyoutMenuSettings.hideFlyoutMenuLikeDislike.getValue();
    private static final String ELEMENTS_SENDER_VIEW =
            "com.google.android.libraries.youtube.rendering.elements.sender_view";
    private static final int IGNORE_DOUBLE_CLICK_DURATION_MS = 1000;

    /** Command field of the 'ypc/get_offline_upsell' endpoint. */
    private static final int OFFLINE_UPSELL_ENDPOINT = 133724106;
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    private static volatile long lastFlyoutDownloadTime;
    /** When the player button was last left to the app, because only menus are overridden. */
    private static volatile long lastStockPlayerButtonTime;

    /** Keeps stock player commands out of the menu hook across the split patch classes. */
    public static void onStockPlayerDownload() {
        lastStockPlayerButtonTime = System.currentTimeMillis();
    }
    private static volatile boolean lastMenuWasDismissQueue = false;
    private static WeakReference<View> touchOutSideViewRef = new WeakReference<>(null);
    private static final ColorFilter cf = new PorterDuffColorFilter(Color.parseColor("#ffffffff"), PorterDuff.Mode.SRC_ATOP);

    @Export
    public static boolean disableTrimSilence(boolean original) {
        return VideoType.getCurrent().isPodCast() && !DISABLE_TRIM_SILENCE.getValue();
    }

    @Export
    public static boolean disableTrimSilenceSwitch(boolean original) {
        return VideoType.getCurrent().isPodCast() && !DISABLE_TRIM_SILENCE.getValue();
    }

    @Export
    public static int enableCompactDialog(int original) {
        return ENABLE_COMPACT_DIALOG.getValue()
                ? Math.max(original, 600)
                : original;
    }

    private static void launchExternalDownloader(String videoId) {
        VideoUtils.launchExternalDownloader(videoId);
    }

    private static boolean isFlyoutMenuOverridden() {
        return !DownloadsPatch.isEnabled() && (MiscellaneousSettings.inAppDownloads.getValue() || MiscellaneousSettings.externalDownloaderFlyoutMenu.getValue());
    }

    /**
     * The player button is handled by the command resolver, so a Download command that reaches
     * the app is from a menu, unless the player button was just left to the app.
     */
    private static boolean onMenuDownload(String videoId) {
        if (!isFlyoutMenuOverridden()) return false;

        final long now = System.currentTimeMillis();
        if (now - lastStockPlayerButtonTime < IGNORE_DOUBLE_CLICK_DURATION_MS) return false;
        // The song menu stays open after Download, so repeated taps can repeat the request.
        // Keep this timer separate from the player button so a menu download of another song is not blocked.
        if (now - lastFlyoutDownloadTime < IGNORE_DOUBLE_CLICK_DURATION_MS) return true;
        lastFlyoutDownloadTime = now;

        Logger.printDebug(() -> "Menu download of " + videoId);
        launchExternalDownloader(videoId);
        return true;
    }

    /**
     * The endpoint holds the video ID, or encoded parameters with the video ID in field 4.
     *
     * @return The video ID, or an empty string for albums and playlists.
     */
    private static String getOfflineUpsellVideoId(byte[] command) {
        String value = new ProtoMessage(command).messageField(OFFLINE_UPSELL_ENDPOINT).stringField(1);
        if (value.isEmpty() || VIDEO_ID.matcher(value).matches()) return value;

        return new ProtoMessage(Base64.decode(Uri.decode(value), Base64.URL_SAFE)).stringField(4);
    }

    /**
     * Injection point.
     * Called for accounts that are allowed to save the song.
     */
    public static boolean offlineVideoEndpointOnClick(String videoId) {
        try {
            Utils.verifyOnMainThread();
            return onMenuDownload(videoId);
        } catch (Exception ex) {
            Logger.printException(() -> "offlineVideoEndpointOnClick failure", ex);
            return false;
        }
    }

    /**
     * Injection point.
     * Called for accounts that are offered Premium instead of saving the song.
     */
    @Export
    public static boolean offlineUpsellOnClick(@Nullable Object command) {
        try {
            if (!isFlyoutMenuOverridden()
                    || !(command instanceof ProtocolBufferFieldInterface message)) {
                return false;
            }
            Utils.verifyOnMainThread();

            String videoId = getOfflineUpsellVideoId(message.toByteArray());
            // Albums and playlists are left to the app.
            if (videoId.isEmpty()) return false;

            return onMenuDownload(videoId);
        } catch (Exception ex) {
            Logger.printException(() -> "offlineUpsellOnClick failure", ex);
            return false;
        }
    }

    public static boolean isViewInsideDialog(@Nullable Object viewObj) {
        if (viewObj instanceof View view) {
            View buttonRoot = view.getRootView();

            Activity activity = Utils.getActivity();
            if (activity != null) {
                View activityRoot = activity.getWindow().getDecorView();
                return buttonRoot != activityRoot;
            }
        }
        return false;
    }

    /**
     * Intercepts matching Download commands from Music's flyout menu.
     *
     * Can be called on or off main thread.
     */
    @Export
    public static boolean commandResolverOnClick(ProtocolBufferFieldInterface command,
                                                  Map<Object, Object> map) {
        try {
            if (DownloadsPatch.isEnabled() || command == null || map == null) {
                return false;
            }

            if (ActionBarPatch.inAppDownloadButtonOnClick(map)) {
                return true;
            }

            // Menu Download commands have no sender view, and are handled when they reach
            // the offline video endpoint or the offline upsell.
        } catch (Exception ex) {
            Logger.printException(() -> "commandResolverOnClick failure", ex);
        }
        return false;
    }

    /** Field of the renderer of a native song row that holds the command of a tap on the row. */
    private static final int ROW_TAP_COMMAND = 5;
    /** Extension of a command that holds the watch endpoint, with the video ID in its field 1. */
    private static final int WATCH_ENDPOINT = 48_687_757;
    private static final int WATCH_ENDPOINT_VIDEO_ID = 1;
    /**
     * Field of the renderer of a native song row of a playlist page that describes its entry in
     * the playlist, with the video ID in its field 6.
     */
    private static final int ROW_PLAYLIST_ITEM = 12;
    private static final int PLAYLIST_ITEM_VIDEO_ID = 6;

    /**
     * Injection point.
     * Called on the main thread when a song is bound to a native row of a playlist, of Liked
     * music or of the song results, once the details text of the row is set.
     *
     * @param details  The text of the row with the artist, the album and the length of the song.
     * @param renderer The renderer of the row, which holds its song in the command of a tap.
     */
    @Export
    public static void onTwoColumnItemBound(TextView details, Object renderer) {
        try {
            if (!DownloadedMark.isEnabled()
                    || !(renderer instanceof ProtocolBufferFieldInterface message)) {
                return;
            }

            ProtoMessage row = new ProtoMessage(message.toByteArray());
            String videoId = row.messagePath(ROW_TAP_COMMAND, WATCH_ENDPOINT)
                    .stringField(WATCH_ENDPOINT_VIDEO_ID);
            if (videoId.isEmpty()) {
                videoId = row.messageField(ROW_PLAYLIST_ITEM).stringField(PLAYLIST_ITEM_VIDEO_ID);
            }
            // The rows of albums, artists and playlists have no video ID, and open a page instead.
            if (DownloadedMark.isDownloaded(videoId)) {
                details.setText(DownloadedMark.addTo(details.getText()));
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onTwoColumnItemBound failure", ex);
        }
    }

    /**
     * Injection point.
     * Usually is called off the main thread, when a litho text is created and its style runs
     * are applied.
     *
     * @return The text, with the downloaded mark if it is the details text of a downloaded song.
     */
    @Export
    public static CharSequence onDownloadedTextLoaded(Object context, CharSequence original) {
        try {
            if (original.length() != 0 && DownloadedMark.isEnabled()
                    && context instanceof ContextInterface conversionContext
                    && DownloadedMarkFilter.isDownloadedSongDetails(conversionContext.patch_getPathBuilder())) {
                return DownloadedMark.addTo(original);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onDownloadedTextLoaded failure", ex);
        }
        return original;
    }

    @Export
    public static boolean hideComponents(@Nullable Enum<?> flyoutMenuEnum) {
        if (flyoutMenuEnum != null) {
            final String flyoutMenuName = flyoutMenuEnum.name();
            for (FlyoutPanelComponent component : FlyoutPanelComponent.values()) {
                if (component.name().equals(flyoutMenuName)) {
                    final boolean hidden = component.shouldHide();
                    Logger.printDebug(() -> "flyoutMenu loaded: " + flyoutMenuName +
                            ", hidden: " + hidden);
                    return hidden;
                }
            }
            Logger.printDebug(() -> "flyoutMenu loaded: " + flyoutMenuName + ", unmapped");
        }

        return false;
    }

    @Export
    public static void hideLikeDislikeContainer(View view) {
        if (HIDE_FLYOUT_MENU_LIKE_DISLIKE &&
                view.getParent() instanceof ViewGroup viewGroup) {
            viewGroup.removeView(view);
        }
    }

    @Export
    public static void setTouchOutSideView(View touchOutSideView) {
        touchOutSideViewRef = new WeakReference<>(touchOutSideView);
    }

    @Export
    public static void replaceComponents(@Nullable Enum<?> flyoutPanelEnum, @NonNull TextView textView, @NonNull ImageView imageView) {
        if (flyoutPanelEnum == null)
            return;

        final String enumString = flyoutPanelEnum.name();
        final boolean isDismissQue = enumString.equals("DISMISS_QUEUE");
        final boolean isReport = enumString.equals("FLAG");

        if (isDismissQue) {
            replaceDismissQueue(textView, imageView);
        } else if (isReport) {
            replaceReport(textView, imageView, lastMenuWasDismissQueue);
        }
        lastMenuWasDismissQueue = isDismissQue;
    }

    private static void replaceDismissQueue(@NonNull TextView textView, @NonNull ImageView imageView) {
        if (REPLACE_FLYOUT_MENU_DISMISS_QUEUE.getValue() &&
                textView.getParent() instanceof ViewGroup clickAbleArea) {
            runOnMainThreadDelayed(() -> {
                        textView.setText(MusicSettingsStrings.INSTANCE.getRevancedReplaceFlyoutMenuDismissQueueWatchOnYoutubeLabel());
                        final String drawableName = ExtendedUtils.IS_9_00_OR_GREATER
                                ? "yt_bold_youtube_logo_icon_vd_theme_24"
                                : "yt_outline_youtube_logo_icon_vd_theme_24";
                        imageView.setImageResource(getIdentifier(drawableName, ResourceType.DRAWABLE, clickAbleArea.getContext()));
                        clickAbleArea.setOnClickListener(view -> {
                            clickView(touchOutSideViewRef.get());
                            VideoUtils.openInYouTube();
                        });
                    }, 0L
            );
        }
    }

    private static void replaceReport(@NonNull TextView textView, @NonNull ImageView imageView,
                                      boolean wasDismissQueue) {
        if (REPLACE_FLYOUT_MENU_REPORT.getValue() &&
                (!REPLACE_FLYOUT_MENU_REPORT_ONLY_PLAYER.getValue() || wasDismissQueue) &&
                textView.getParent() instanceof ViewGroup clickAbleArea
        ) {
            runOnMainThreadDelayed(() -> {
                        textView.setText(ResourceUtils.getString("playback_rate_title"));
                        final String drawableName = ExtendedUtils.IS_9_00_OR_GREATER
                                ? "yt_bold_play_arrow_half_circle_black_24"
                                : "yt_outline_play_arrow_half_circle_black_24";
                        imageView.setImageResource(getIdentifier(drawableName, ResourceType.DRAWABLE, clickAbleArea.getContext()));
                        imageView.setColorFilter(cf);
                        clickAbleArea.setOnClickListener(view -> {
                            clickView(touchOutSideViewRef.get());
                            VideoUtils.showPlaybackSpeedFlyoutMenu();
                        });
                    }, 0L
            );
        }
    }

    private enum FlyoutPanelComponent {
        ADD_TO_PLAYLIST(FlyoutMenuSettings.hideFlyoutMenuSaveToPlaylist),
        ALBUM(FlyoutMenuSettings.hideFlyoutMenuGoToAlbum),
        ARTIST(FlyoutMenuSettings.hideFlyoutMenuGoToArtist),
        BOOKMARK(FlyoutMenuSettings.hideFlyoutMenuRemoveFromLibrary),
        BOOKMARK_BORDER(FlyoutMenuSettings.hideFlyoutMenuSaveEpisodeForLaterSaveToLibrary),
        BROADCAST(FlyoutMenuSettings.hideFlyoutMenuGoToPodcast),
        CAPTIONS(FlyoutMenuSettings.hideFlyoutMenuCaptions),
        DELETE(FlyoutMenuSettings.hideFlyoutMenuDeletePlaylist),
        DISMISS_QUEUE(FlyoutMenuSettings.hideFlyoutMenuDismissQueue),
        EDIT(FlyoutMenuSettings.hideFlyoutMenuEditPlaylist),
        FLAG(FlyoutMenuSettings.hideFlyoutMenuReport),
        HELP_OUTLINE(FlyoutMenuSettings.hideFlyoutMenuHelp),
        HIDE(FlyoutMenuSettings.hideFlyoutMenuNotInterested),
        INFO(FlyoutMenuSettings.hideFlyoutMenuGoToEpisode),
        KEEP(FlyoutMenuSettings.hideFlyoutMenuPinToSpeedDial),
        KEEP_OFF(FlyoutMenuSettings.hideFlyoutMenuUnpinFromSpeedDial),
        LIBRARY_ADD(FlyoutMenuSettings.hideFlyoutMenuSaveEpisodeForLaterSaveToLibrary),
        LIBRARY_REMOVE(FlyoutMenuSettings.hideFlyoutMenuRemoveFromLibrary),
        MIX(FlyoutMenuSettings.hideFlyoutMenuStartRadio),
        MOON_Z(FlyoutMenuSettings.hideFlyoutMenuSleepTimer),
        OFFLINE_DOWNLOAD(FlyoutMenuSettings.hideFlyoutMenuDownload),
        PEOPLE_GROUP(FlyoutMenuSettings.hideFlyoutMenuViewSongCredit),
        PIN_OFF_OUTLINE(FlyoutMenuSettings.hideFlyoutMenuUnpinFromSpeedDial),
        PIN_OUTLINE(FlyoutMenuSettings.hideFlyoutMenuPinToSpeedDial),
        PLANNER_REVIEW(FlyoutMenuSettings.hideFlyoutMenuStatsForNerds),
        QUEUE_MUSIC(FlyoutMenuSettings.hideFlyoutMenuAddToQueue),
        QUEUE_PLAY_NEXT(FlyoutMenuSettings.hideFlyoutMenuPlayNext),
        REMOVE_FROM_PLAYLIST(FlyoutMenuSettings.hideFlyoutMenuRemoveFromPlaylist),
        SETTINGS_MATERIAL(FlyoutMenuSettings.hideFlyoutMenuQuality),
        SHARE(FlyoutMenuSettings.hideFlyoutMenuShare),
        SHUFFLE(FlyoutMenuSettings.hideFlyoutMenuShufflePlay),
        SUBSCRIBE(FlyoutMenuSettings.hideFlyoutMenuSubscribe);

        private final ToggleValue[] settings;

        FlyoutPanelComponent(ToggleValue... settings) {
            this.settings = settings;
        }

        boolean shouldHide() {
            for (ToggleValue setting : settings) {
                if (setting.getValue()) {
                    return true;
                }
            }
            return false;
        }
    }
}
