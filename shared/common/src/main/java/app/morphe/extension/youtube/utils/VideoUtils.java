/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 * - Jav1x (https://github.com/Jav1x)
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

package app.morphe.extension.youtube.utils;

import app.morphe.extension.shared.patches.glassmenus.GlassMenusPatch;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.reseam.runtime.ChoiceValue;
import app.morphe.extension.youtube.settings.VoiceOverTranslationYandexSettings;
import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings;
import app.morphe.extension.youtube.settings.PlayerFlyoutMenuSettings;
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings;
import app.morphe.extension.shared.settings.SettingValues;
import static app.morphe.extension.shared.utils.BaseThemeUtils.getDialogBackgroundColor;
import static app.morphe.extension.shared.utils.ResourceUtils.getDrawable;
import static app.morphe.extension.shared.utils.ResourceUtils.getString;
import static app.morphe.extension.shared.utils.Utils.dipToPixels;
import static app.morphe.extension.youtube.patches.video.CustomPlaybackSpeedPatch.PLAYBACK_SPEED_MAXIMUM;
import static app.morphe.extension.youtube.patches.video.CustomPlaybackSpeedPatch.SPEED_ADJUSTMENT_CHANGE;
import static app.morphe.extension.youtube.patches.video.PlaybackSpeedPatch.userSelectedPlaybackSpeed;
import static app.morphe.extension.youtube.patches.video.VideoQualityPatch.AUTOMATIC_VIDEO_QUALITY_VALUE;
import static app.morphe.extension.youtube.patches.video.VideoQualityPatch.setCurrentQuality;
import static app.morphe.extension.youtube.utils.ThemeUtils.getAdjustedBackgroundColor;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.media.AudioManager;
import android.os.SystemClock;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;

import app.morphe.extension.shared.ui.SheetBottomDialog;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.IntentUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.patches.InAppDownloadsPatch;
import app.morphe.extension.youtube.patches.general.offline.OfflineDownloader;
import app.morphe.extension.youtube.patches.video.CustomPlaybackAudioPitchPatch;
import app.morphe.extension.youtube.patches.video.CustomPlaybackSpeedPatch;
import app.morphe.extension.youtube.patches.video.CustomPlaybackSpeedPatch.PlaybackSpeedMenuType;
import app.morphe.extension.youtube.patches.video.PlaybackSpeedPatch;
import app.morphe.extension.youtube.patches.video.VideoQualityPatch;
import app.morphe.extension.youtube.patches.video.VideoQualityPatch.VideoQualityInterface;
import app.morphe.extension.youtube.patches.video.VideoQualityPatch.VideoQualityMenuInterface;
import app.morphe.extension.youtube.patches.voiceovertranslation.VoiceOverTranslationPatch;
import app.morphe.extension.youtube.settings.preference.PlaylistDownloaders;
import app.morphe.extension.youtube.settings.preference.VideoLongPressDownloaders;
import app.morphe.extension.youtube.settings.preference.VideoDownloaders;
import app.morphe.extension.youtube.shared.PlaylistIdPrefix;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.reseam.runtime.Export;

@SuppressWarnings({"deprecation", "unused"})
public class VideoUtils extends IntentUtils {
    /**
     * Scale used to convert user speed to {@link android.widget.ProgressBar#setProgress(int)}.
     */
    private static final float PROGRESS_BAR_VALUE_SCALE = 100;
    /**
     * Formats speeds to UI strings.
     */
    private static final NumberFormat speedFormatter = NumberFormat.getNumberInstance();

    private static final String CHANNEL_URL = "https://www.youtube.com/channel/";
    private static final String PLAYLIST_URL = "https://www.youtube.com/playlist?list=";
    public static final String VIDEO_URL = "https://youtu.be/";
    private static final String VIDEO_SCHEME_INTENT_FORMAT = "vnd.youtube://%s?start=%d";
    private static final String VIDEO_SCHEME_LINK_FORMAT = "https://youtu.be/%s?t=%d";
    private static final String DEFAULT_YOUTUBE_VIDEO_QUALITY_STRING = getString("quality_auto");
    private static final AtomicBoolean isExternalDownloaderLaunched = new AtomicBoolean(false);
    private static volatile String qualityString = DEFAULT_YOUTUBE_VIDEO_QUALITY_STRING;
    private static volatile Object dismissPlayerClass;
    private static volatile Object fullscreenActionClass;
    private static volatile Object playbackRateBottomSheetClass;
    private static volatile Object videoQualityBottomSheetClass;

    static {
        // Cap at 2 decimals (rounds automatically).
        speedFormatter.setMinimumFractionDigits(2);
        speedFormatter.setMaximumFractionDigits(2);
    }

    private static String getChannelUrl(String channelId) {
        return CHANNEL_URL + channelId;
    }

    private static String getPlaylistUrl(String playlistId) {
        return PLAYLIST_URL + playlistId;
    }

    private static String getVideoUrl(String videoId) {
        return getVideoUrl(videoId, false);
    }

    public static String getVideoUrl(boolean withTimestamp) {
        return getVideoUrl(VideoInformation.getVideoId(), withTimestamp);
    }

    public static String getVideoUrl(String videoId, boolean withTimestamp) {
        StringBuilder builder = new StringBuilder(VIDEO_URL);
        builder.append(videoId);
        final long currentVideoTimeInSeconds = VideoInformation.getVideoTimeInSeconds();
        if (withTimestamp && currentVideoTimeInSeconds > 0) {
            builder.append(builder.indexOf("?") >= 0 ? "&t=" : "?t=");
            builder.append(currentVideoTimeInSeconds);
        }
        return builder.toString();
    }

    public static String getVideoScheme(String videoId, boolean isShorts) {
        return String.format(
                Locale.ENGLISH,
                isShorts ? VIDEO_SCHEME_INTENT_FORMAT : VIDEO_SCHEME_LINK_FORMAT,
                videoId,
                VideoInformation.getVideoTimeInSeconds()
        );
    }

    public static void copyUrl(boolean withTimestamp) {
        copyUrl(getVideoUrl(withTimestamp), withTimestamp);
    }

    public static void copyUrl(String videoUrl, boolean withTimestamp) {
        setClipboard(videoUrl, withTimestamp
                ? YouTubeSettingsStrings.INSTANCE.getRevancedShareCopyUrlTimestampSuccess()
                : YouTubeSettingsStrings.INSTANCE.getRevancedShareCopyUrlSuccess()
        );
    }

    public static void copyTimeStamp() {
        final String timeStamp = getTimeStamp(VideoInformation.getVideoTime());
        setClipboard(timeStamp, YouTubeSettingsStrings.INSTANCE.revancedShareCopyTimestampSuccess(timeStamp));
    }

    public static void launchVideoExternalDownloader() {
        launchVideoExternalDownloader(VideoInformation.getVideoId());
    }

    public static void launchVideoExternalDownloader(@NonNull String videoId) {
        if (InAppDownloadsPatch.isEnabled()) {
            InAppDownloadsPatch.saveVideo(videoId);
            return;
        }
        // every video download entry point funnels through here.
        if (GeneralOverrideButtonsSettings.inAppDownloader.getValue()) {
            OfflineDownloader.download(videoId);
            return;
        }
        try {
            final String downloaderPackageName = GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideo.getValue();
            // If the package is not installed, show a dialog.
            if (VideoDownloaders.showDialogIfAppIsNotInstalled(RootView.getContext(), downloaderPackageName)) {
                return;
            }

            isExternalDownloaderLaunched.compareAndSet(false, true);
            launchExternalDownloader(getVideoUrl(videoId), downloaderPackageName);
        } catch (Exception ex) {
            Logger.printException(() -> "launchExternalDownloader failure", ex);
        } finally {
            runOnMainThreadDelayed(() -> isExternalDownloaderLaunched.compareAndSet(true, false), 500);
        }
    }

    public static void launchLongPressVideoExternalDownloader() {
        launchLongPressVideoExternalDownloader(VideoInformation.getVideoId());
    }

    public static void launchLongPressVideoExternalDownloader(@NonNull String videoId) {
        try {
            final String downloaderPackageName = GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoLongPress.getValue();
            // If the package is not installed, show a dialog.
            if (VideoLongPressDownloaders.showDialogIfAppIsNotInstalled(RootView.getContext(), downloaderPackageName)) {
                return;
            }

            isExternalDownloaderLaunched.compareAndSet(false, true);
            launchExternalDownloader(getVideoUrl(videoId), downloaderPackageName);
        } catch (Exception ex) {
            Logger.printException(() -> "launchExternalDownloader failure", ex);
        } finally {
            runOnMainThreadDelayed(() -> isExternalDownloaderLaunched.compareAndSet(true, false), 500);
        }
    }

    public static void launchPlaylistExternalDownloader(@NonNull String playlistId) {
        if (!InAppDownloadsPatch.isEnabled() && GeneralOverrideButtonsSettings.inAppDownloader.getValue()) {
            OfflineDownloader.downloadPlaylist(playlistId);
            return;
        }
        if (InAppDownloadsPatch.isEnabled()) {
            InAppDownloadsPatch.savePlaylist(playlistId);
            return;
        }
        try {
            final String downloaderPackageName = GeneralOverrideButtonsSettings.externalDownloaderPackageNamePlaylist.getValue();
            // If the package is not installed, show a dialog.
            if (PlaylistDownloaders.showDialogIfAppIsNotInstalled(RootView.getContext(), downloaderPackageName)) {
                return;
            }

            isExternalDownloaderLaunched.compareAndSet(false, true);
            launchExternalDownloader(getPlaylistUrl(playlistId), downloaderPackageName);
        } catch (Exception ex) {
            Logger.printException(() -> "launchPlaylistExternalDownloader failure", ex);
        } finally {
            runOnMainThreadDelayed(() -> isExternalDownloaderLaunched.compareAndSet(true, false), 500);
        }
    }

    public static void openChannel(@NonNull String channelId) {
        launchView(getChannelUrl(channelId), getContext().getPackageName());
    }

    public static void openPlaylist(@NonNull String playlistId) {
        openPlaylist(playlistId, "");
    }

    public static void openPlaylist(@NonNull String playlistId, @NonNull String videoId) {
        openPlaylist(playlistId, videoId, false);
    }

    public static void openPlaylist(@NonNull String playlistId, @NonNull String videoId, boolean withTimestamp) {
        final StringBuilder sb = new StringBuilder();
        if (videoId.isEmpty()) {
            sb.append(getPlaylistUrl(playlistId));
        } else {
            sb.append(VIDEO_URL);
            sb.append(videoId);
            sb.append("?list=");
            sb.append(playlistId);
            if (withTimestamp) {
                final long currentVideoTimeInSeconds = VideoInformation.getVideoTimeInSeconds();
                if (currentVideoTimeInSeconds > 0) {
                    sb.append("&t=");
                    sb.append(currentVideoTimeInSeconds);
                }
            }
        }
        launchView(sb.toString(), getContext().getPackageName());
    }

    public static void openVideo() {
        openVideo(VideoInformation.getVideoId());
    }

    public static void openVideo(@NonNull String videoId) {
        openVideo(videoId, false, null);
    }

    public static void openVideo(@NonNull String videoId, boolean isShorts) {
        openVideo(videoId, isShorts, null);
    }

    public static void openVideo(@NonNull PlaylistIdPrefix playlistIdPrefix) {
        openVideo(VideoInformation.getVideoId(), false, playlistIdPrefix);
    }

    public static void openVideo(@NonNull String videoId, boolean isShorts, @Nullable PlaylistIdPrefix playlistIdPrefix) {
        final StringBuilder sb = new StringBuilder(getVideoScheme(videoId, isShorts));
        // Create playlist with all channel videos.
        if (playlistIdPrefix != null) {
            sb.append("&list=");
            sb.append(playlistIdPrefix.prefixId);
            if (playlistIdPrefix.useChannelId) {
                final String channelId = VideoInformation.getChannelId();
                // Channel id always starts with `UC` prefix
                if (!channelId.startsWith("UC")) {
                    showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedOverlayButtonPlayAllNotAvailableToast());
                    return;
                }
                sb.append(channelId.substring(2));
            } else {
                sb.append(videoId);
            }
        }

        launchView(sb.toString(), getContext().getPackageName());
    }

    /**
     * Pause the media by changing audio focus.
     */
    public static void pauseMedia() {
        Context mContext = getContext();
        if (mContext != null && mContext.getApplicationContext().getSystemService(Context.AUDIO_SERVICE) instanceof AudioManager audioManager) {
            audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        }
    }

    public static void showCustomNoThemePlaybackSpeedDialog(@NonNull Context context) {
        final String[] playbackSpeedEntries = CustomPlaybackSpeedPatch.getTrimmedEntries();
        final String[] playbackSpeedEntryValues = CustomPlaybackSpeedPatch.getTrimmedEntryValues();

        final float playbackSpeed = VideoInformation.getPlaybackSpeed();
        final int index = Arrays.binarySearch(playbackSpeedEntryValues, String.valueOf(playbackSpeed));

        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setSingleChoiceItems(playbackSpeedEntries, index, (mDialog, mIndex) -> {
                    final float selectedPlaybackSpeed = Float.parseFloat(playbackSpeedEntryValues[mIndex] + "f");
                    VideoInformation.setPlaybackSpeed(selectedPlaybackSpeed);
                    VideoInformation.overridePlaybackSpeed(selectedPlaybackSpeed);
                    userSelectedPlaybackSpeed(selectedPlaybackSpeed);
                    mDialog.dismiss();
                });

        setAlertDialogThemeAndShow(builder);
    }

    public static void showCustomLegacyPlaybackSpeedDialog(@NonNull Context context) {
        final String[] playbackSpeedEntries = CustomPlaybackSpeedPatch.getTrimmedEntries();
        final String[] playbackSpeedEntryValues = CustomPlaybackSpeedPatch.getTrimmedEntryValues();

        final float playbackSpeed = VideoInformation.getPlaybackSpeed();
        final int selectedIndex = Arrays.binarySearch(playbackSpeedEntryValues, String.valueOf(playbackSpeed));

        LinearLayout mainLayout = ExtendedUtils.prepareMainLayout(context);
        Map<LinearLayout, Runnable> actionsMap = new LinkedHashMap<>(playbackSpeedEntryValues.length);
        int checkIconId = ResourceUtils.getDrawableIdentifier("quantum_ic_check_white_24");

        int i = 0;
        for (String entryValue : playbackSpeedEntryValues) {
            final float selectedPlaybackSpeed = Float.parseFloat(playbackSpeedEntryValues[i] + "f");
            Runnable action = () -> {
                VideoInformation.setPlaybackSpeed(selectedPlaybackSpeed);
                VideoInformation.overridePlaybackSpeed(selectedPlaybackSpeed);
                userSelectedPlaybackSpeed(selectedPlaybackSpeed);
            };
            LinearLayout itemLayout =
                    ExtendedUtils.createItemLayout(context, playbackSpeedEntries[i], selectedIndex == i ? checkIconId : 0);
            actionsMap.putIfAbsent(itemLayout, action);
            mainLayout.addView(itemLayout);
            i++;
        }

        ExtendedUtils.showBottomSheetDialog(context, mainLayout, actionsMap);
    }

    public static void showPlaybackSpeedDialog(@NonNull Context context,
                                               ChoiceValue type) {
        switch (SettingValues.enumValue(type, PlaybackSpeedMenuType.class)) {
            case YOUTUBE_LEGACY -> showYouTubeLegacyPlaybackSpeedFlyoutMenu();
            case CUSTOM_NO_THEME -> showCustomNoThemePlaybackSpeedDialog(context);
            case CUSTOM_LEGACY -> showCustomLegacyPlaybackSpeedDialog(context);
            case CUSTOM_MODERN -> showCustomModernPlaybackSpeedDialog(context);
        }
    }

    public static String getFormattedQualityString(@Nullable String prefix) {
        return prefix == null ? qualityString : String.format("%s\u2009•\u2009%s", prefix, qualityString);
    }

    public static void updateQualityString(@Nullable String qualityName) {
        if (StringUtils.isEmpty(qualityName)) {
            qualityString = DEFAULT_YOUTUBE_VIDEO_QUALITY_STRING;
            return;
        }
        try {
            int suffixIndex = StringUtils.indexOfAny(qualityName, "p", "s");
            if (suffixIndex > -1) {
                String videoQualityIntString = StringUtils.substring(qualityName, 0, suffixIndex);
                qualityString = videoQualityIntString + qualityName.charAt(suffixIndex);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "updateQualityString failure", ex);
        }
    }

    public static String getFormattedSpeedString(@Nullable String prefix) {
        final float playbackSpeed = VideoInformation.getPlaybackSpeed();

        final String playbackSpeedString = isRightToLeftLocale()
                ? "\u2066x\u2069" + playbackSpeed
                : playbackSpeed + "x";

        return prefix == null ? playbackSpeedString : String.format("%s\u2009•\u2009%s", prefix, playbackSpeedString);
    }

    /**
     * Injection point.
     * Disable PiP mode when an external downloader Intent is started.
     */
    @Export
    public static boolean getExternalDownloaderLaunchedState(boolean original) {
        return !isExternalDownloaderLaunched.get() && original;
    }

    public static void reloadVideo() {
        reloadVideo(VideoInformation.getStartingOrPlayingVideoId());
    }

    public static void reloadVideo(@NonNull String videoId) {
        reloadVideo(videoId, VideoInformation.getPlaylistId());
    }

    /**
     * Available only when dismissPlayerHookPatch is included.
     * If the player is not active, the layout may break.
     * Use it only when it is guaranteed to be used in situations where the player is active.
     */
    public static void reloadVideo(@NonNull String videoId, @NonNull String playlistId) {
        if (videoId.isEmpty()) {
            showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedDismissPlayerNotAvailableToast());
        } else {
            try {
                dismissPlayer();

                Utils.runOnMainThreadDelayed(() -> {
                    // Open the video.
                    if (playlistId.isEmpty()) {
                        openVideo(videoId);
                    } else { // If the video is playing from a playlist, the url must include the playlistId.
                        openPlaylist(playlistId, videoId, true);
                    }
                }, 500);
            } catch (Exception ex) {
                Logger.printException(() -> "reloadVideo failed", ex);
            }
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void setDismissPlayerClass(Object instance) {
        dismissPlayerClass = instance;
    }

    /**
     * Injection point.
     */
    @Export
    public static void setFullscreenActionClass(Object instance) {
        fullscreenActionClass = instance;
    }

    /**
     * Injection point.
     */
    @Export
    public static void setPlaybackRateBottomSheetClass(Object instance) {
        playbackRateBottomSheetClass = instance;
    }

    /**
     * Injection point.
     */
    @Export
    public static void setVideoQualityBottomSheetClass(Object instance) {
        videoQualityBottomSheetClass = instance;
    }

    public static void dismissPlayer() {
        Object instance = dismissPlayerClass;
        if (instance != null) VideoUtilsActions.dismissPlayer(instance);
    }

    public static void enterFullscreenMode() {
        Object instance = fullscreenActionClass;
        if (instance != null) VideoUtilsActions.enterFullscreenMode(instance);
    }

    public static void exitFullscreenMode() {
        Object instance = fullscreenActionClass;
        if (instance != null) VideoUtilsActions.exitFullscreenMode(instance);
    }

    public static void showYouTubeLegacyPlaybackSpeedFlyoutMenu() {
        Object instance = playbackRateBottomSheetClass;
        if (instance != null) VideoUtilsActions.showPlaybackSpeedFlyoutMenu(instance);
    }

    public static void showYouTubeLegacyVideoQualityFlyoutMenu() {
        Object instance = videoQualityBottomSheetClass;
        if (instance != null) VideoUtilsActions.showVideoQualityFlyoutMenu(instance);
    }

    public static void showCustomVideoQualityFlyoutMenu(Context context) {
        try {
            VideoQualityInterface[] currentQualities = VideoQualityPatch.getCurrentQualities();
            VideoQualityInterface currentQuality = VideoQualityPatch.getCurrentQuality();
            if (currentQualities == null || currentQuality == null) {
                Logger.printDebug(() -> "Cannot show qualities dialog, videoQualities is null");
                return;
            }
            if (currentQualities.length < 2) {
                // Should never happen.
                Logger.printException(() -> "Cannot show qualities dialog, no qualities available");
                return;
            }
            VideoQualityMenuInterface menu = VideoQualityPatch.getCurrentMenuInterface();
            if (menu == null) {
                Logger.printDebug(() -> "Cannot show qualities dialog, menu is null");
                return;
            }

            // -1 adjustment for automatic quality at first index.
            int listViewSelectedIndex = -1;
            for (VideoQualityInterface quality : currentQualities) {
                if (quality.patch_getQualityName().equals(currentQuality.patch_getQualityName())) {
                    break;
                }
                listViewSelectedIndex++;
            }

            List<String> qualityLabels = new ArrayList<>(currentQualities.length - 1);
            for (VideoQualityInterface availableQuality : currentQualities) {
                if (availableQuality.patch_getResolution() != AUTOMATIC_VIDEO_QUALITY_VALUE) {
                    qualityLabels.add(availableQuality.patch_getQualityName());
                }
            }

            Dialog dialog = new Dialog(context);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setCanceledOnTouchOutside(true);
            dialog.setCancelable(true);

            final int dip4 = dipToPixels(4);   // Height for handle bar.
            final int dip5 = dipToPixels(5);   // Padding for mainLayout.
            final int dip6 = dipToPixels(6);   // Bottom margin.
            final int dip8 = dipToPixels(8);   // Side padding.
            final int dip16 = dipToPixels(16); // Left padding for ListView.
            final int dip20 = dipToPixels(20); // Margin below handle.
            final int dip40 = dipToPixels(40); // Width for handle bar.

            LinearLayout mainLayout = new LinearLayout(context);
            mainLayout.setOrientation(LinearLayout.VERTICAL);
            mainLayout.setPadding(dip5, dip8, dip5, dip8);

            ShapeDrawable background = new ShapeDrawable(new RoundRectShape(
                    Utils.createCornerRadii(12), null, null));
            background.getPaint().setColor(BaseThemeUtils.getDialogBackgroundColor());
            mainLayout.setBackground(background);

            View handleBar = new View(context);
            ShapeDrawable handleBackground = new ShapeDrawable(new RoundRectShape(
                    Utils.createCornerRadii(4), null, null));
            final int baseColor = BaseThemeUtils.getDialogBackgroundColor();
            final int adjustedHandleBarBackgroundColor = ThemeUtils.adjustColorBrightness(
                    baseColor, 0.9f, 1.25f);
            handleBackground.getPaint().setColor(adjustedHandleBarBackgroundColor);
            handleBar.setBackground(handleBackground);
            LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dip40, dip4);
            handleParams.gravity = Gravity.CENTER_HORIZONTAL;
            handleParams.setMargins(0, 0, 0, dip20);
            handleBar.setLayoutParams(handleParams);
            mainLayout.addView(handleBar);

            if (!PlayerFlyoutMenuSettings.hidePlayerFlyoutMenuQualityHeader.getValue()) {
                // Create SpannableStringBuilder for formatted text.
                SpannableStringBuilder spannableTitle = new SpannableStringBuilder();
                String titlePart = ResourceUtils.getString("video_quality_quick_menu_title");
                String separatorPart = ResourceUtils.getString("video_quality_title_seperator");

                // Append title part with default foreground color.
                spannableTitle.append(titlePart);
                spannableTitle.setSpan(
                        new ForegroundColorSpan(ThemeUtils.getAppForegroundColor()),
                        0,
                        titlePart.length(),
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );
                spannableTitle.append("   "); // Space after title.

                // Append separator part with adjusted title color.
                int separatorStart = spannableTitle.length();
                spannableTitle.append(separatorPart);
                final int adjustedTitleForegroundColor = ThemeUtils.adjustColorBrightness(
                        ThemeUtils.getAppForegroundColor(), 1.6f, 0.6f);
                spannableTitle.setSpan(
                        new ForegroundColorSpan(adjustedTitleForegroundColor),
                        separatorStart,
                        separatorStart + separatorPart.length(),
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );
                spannableTitle.append("   "); // Space after separator.

                // Append quality label with adjusted title color.
                final int qualityStart = spannableTitle.length();
                spannableTitle.append(currentQuality.patch_getQualityName());
                spannableTitle.setSpan(
                        new ForegroundColorSpan(adjustedTitleForegroundColor),
                        qualityStart,
                        qualityStart + currentQuality.patch_getQualityName().length(),
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );

                // Add title with current quality.
                TextView titleView = new TextView(context);
                titleView.setText(spannableTitle);
                titleView.setTextSize(16);
                // Remove setTextColor since color is handled by SpannableStringBuilder.
                LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                titleParams.setMargins(dip8, 0, 0, dip20);
                titleView.setLayoutParams(titleParams);
                mainLayout.addView(titleView);
            }

            ListView listView = new ListView(context);
            ExtendedUtils.CustomAdapter adapter = new ExtendedUtils.CustomAdapter(context, qualityLabels);
            adapter.setSelectedPosition(listViewSelectedIndex);
            listView.setAdapter(adapter);
            listView.setDivider(null);
            listView.setPadding(dip16, 0, 0, 0);

            listView.setOnItemClickListener((parent, view, which, id) -> {
                try {
                    final int originalIndex = which + 1; // Adjust for automatic.
                    VideoQualityInterface selectedQuality = currentQualities[originalIndex];
                    Logger.printDebug(() -> "User clicked on quality: " + selectedQuality);

                    VideoQualityPatch.userChangedQualityInNewFlyout(selectedQuality.patch_getResolution());
                    // Don't update button icon now. Icon will update when the actual
                    // quality is changed by YT.  This is needed to ensure the icon is correct
                    // if YT ignores changing from 1080p Premium to regular 1080p.
                    menu.patch_setQuality(selectedQuality);
                    setCurrentQuality(selectedQuality);

                    dialog.dismiss();
                } catch (Exception ex) {
                    Logger.printException(() -> "Video quality selection failure", ex);
                }
            });

            LinearLayout.LayoutParams listViewParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            listViewParams.setMargins(0, 0, 0, dip5);
            listView.setLayoutParams(listViewParams);
            mainLayout.addView(listView);

            LinearLayout wrapperLayout = new LinearLayout(context);
            wrapperLayout.setOrientation(LinearLayout.VERTICAL);
            wrapperLayout.setPadding(dip8, 0, dip8, 0);
            wrapperLayout.addView(mainLayout);
            dialog.setContentView(wrapperLayout);

            Window window = dialog.getWindow();
            if (window != null) {
                WindowManager.LayoutParams params = window.getAttributes();
                params.gravity = Gravity.BOTTOM;
                params.y = dip6;
                int portraitWidth = context.getResources().getDisplayMetrics().widthPixels;
                if (context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
                    portraitWidth = Math.min(
                            portraitWidth,
                            context.getResources().getDisplayMetrics().heightPixels);
                }
                params.width = portraitWidth;
                params.height = WindowManager.LayoutParams.WRAP_CONTENT;
                window.setAttributes(params);
                window.setBackgroundDrawable(null);
            }

            final int fadeDurationFast = ResourceUtils.getInteger("fade_duration_fast");
            Animation slideInABottomAnimation = ResourceUtils.getAnimation("slide_in_bottom");
            if (slideInABottomAnimation != null) {
                slideInABottomAnimation.setDuration(fadeDurationFast);
            }
            mainLayout.startAnimation(slideInABottomAnimation);

            // noinspection ClickableViewAccessibility
            mainLayout.setOnTouchListener(new View.OnTouchListener() {
                final float dismissThreshold = dipToPixels(100);
                float touchY;
                float translationY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            touchY = event.getRawY();
                            translationY = mainLayout.getTranslationY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            final float deltaY = event.getRawY() - touchY;
                            if (deltaY >= 0) {
                                mainLayout.setTranslationY(translationY + deltaY);
                            }
                            return true;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            if (mainLayout.getTranslationY() > dismissThreshold) {
                                //noinspection ExtractMethodRecommender
                                final float remainingDistance = context.getResources().getDisplayMetrics().heightPixels
                                        - mainLayout.getTop();
                                TranslateAnimation slideOut = new TranslateAnimation(
                                        0, 0, mainLayout.getTranslationY(), remainingDistance);
                                slideOut.setDuration(fadeDurationFast);
                                slideOut.setAnimationListener(new Animation.AnimationListener() {
                                    @Override
                                    public void onAnimationStart(Animation animation) {
                                    }

                                    @Override
                                    public void onAnimationEnd(Animation animation) {
                                        dialog.dismiss();
                                    }

                                    @Override
                                    public void onAnimationRepeat(Animation animation) {
                                    }
                                });
                                mainLayout.startAnimation(slideOut);
                            } else {
                                TranslateAnimation slideBack = new TranslateAnimation(
                                        0, 0, mainLayout.getTranslationY(), 0);
                                slideBack.setDuration(fadeDurationFast);
                                mainLayout.startAnimation(slideBack);
                                mainLayout.setTranslationY(0);
                            }
                            return true;
                        default:
                            return false;
                    }
                }
            });

            if (GlassMenusPatch.isPatchIncluded()) {
                GlassMenusPatch.onSlideDialog(dialog, mainLayout, context);
            }

            dialog.show();
            return;
        } catch (Exception ex) {
            Logger.printException(() -> "showCustomVideoQualityFlyoutMenu failure", ex);
        }
        showYouTubeLegacyVideoQualityFlyoutMenu();
    }

    /**
     * Displays a modern custom dialog for adjusting video playback speed.
     * <p>
     * This method creates a dialog with a slider, plus/minus buttons, and preset speed buttons
     * to allow the user to modify the video playback speed. The dialog is styled with rounded
     * corners and themed colors, positioned at the bottom of the screen. The playback speed
     * can be adjusted in 0.05 increments using the slider or buttons, or set directly to preset
     * values. The dialog updates the displayed speed in real-time and applies changes to the
     * video playback. The dialog is dismissed if the player enters Picture-in-Picture (PiP) mode.
     */
    @SuppressWarnings("ExtractMethodRecommender")
    public static void showCustomModernPlaybackSpeedDialog(Context context) {
        try {
            // Create main layout.
            SheetBottomDialog.DraggableLinearLayout mainLayout =
                    SheetBottomDialog.createMainLayout(context, getDialogBackgroundColor());

            // Preset size constants.
            final int dip4 = dipToPixels(4);
            final int dip6 = dipToPixels(6);
            final int dip8 = dipToPixels(8);
            final int dip10 = dipToPixels(10);
            final int dip12 = dipToPixels(12);
            final int dip16 = dipToPixels(16);
            final int dip20 = dipToPixels(20);
            final int dip32 = dipToPixels(32);
            final int dip60 = dipToPixels(60);
            final boolean isPitchEnabled = VideoPlaybackSpeedSettings.enablePlaybackAudioPitch.getValue();

            TextView currentSpeedText = new TextView(context);
            float currentSpeed = VideoInformation.getPlaybackSpeed();
            currentSpeedText.setText(formatSpeedStringX(currentSpeed));

            if (isPitchEnabled) {
                // Display current playback speed header (icon, title aligned start, value aligned end).
                Drawable speedIcon = getDrawable("revanced_ic_slow_motion_video");
                LinearLayout speedHeader = createSectionHeader(
                        context,
                        speedIcon,
                        YouTubeSettingsStrings.INSTANCE.getRevancedPreferenceCategoryPlaybackSpeed(),
                        currentSpeedText,
                        true
                );
                mainLayout.addView(speedHeader);
            } else {
                // When pitch is disabled, only show centered speed value with no header text or icon.
                currentSpeedText.setTextColor(ThemeUtils.getAppForegroundColor());
                currentSpeedText.setTextSize(16);
                currentSpeedText.setTypeface(Typeface.DEFAULT_BOLD);
                currentSpeedText.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                textParams.setMargins(0, dip20, 0, dip12);
                currentSpeedText.setLayoutParams(textParams);
                mainLayout.addView(currentSpeedText);
            }

            // Create horizontal layout for slider and +/- buttons.
            LinearLayout sliderLayout = new LinearLayout(context);
            sliderLayout.setOrientation(LinearLayout.HORIZONTAL);
            sliderLayout.setGravity(Gravity.CENTER_VERTICAL);

            // Create +/- buttons.
            Button minusButton = createStyledButton(context, false, dip8, dip8);
            Button plusButton = createStyledButton(context, true, dip8, dip8);

            // Create slider for speed adjustment.
            SeekBar speedSlider = new SeekBar(context);
            speedSlider.setFocusable(true);
            speedSlider.setFocusableInTouchMode(true);
            speedSlider.setMax(speedToProgressValue(CustomPlaybackSpeedPatch.getPlaybackSpeedMaximum()));
            speedSlider.setProgress(speedToProgressValue(currentSpeed));
            speedSlider.getProgressDrawable().setColorFilter(
                    ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN); // Theme progress bar.
            speedSlider.getThumb().setColorFilter(
                    ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN); // Theme slider thumb.
            LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            speedSlider.setLayoutParams(sliderParams);

            // Add -/+ and slider views to slider layout.
            sliderLayout.addView(minusButton);
            sliderLayout.addView(speedSlider);
            sliderLayout.addView(plusButton);

            // Add slider layout to main layout.
            mainLayout.addView(sliderLayout);

            Function<Float, Void> userSelectedSpeed = newSpeed -> {
                final float roundedSpeed = roundSpeedToNearestIncrement(newSpeed);
                if (VideoInformation.getPlaybackSpeed() == roundedSpeed) {
                    // Nothing has changed. New speed rounds to the current speed.
                    return null;
                }

                VideoInformation.overridePlaybackSpeed(roundedSpeed);
                PlaybackSpeedPatch.userSelectedPlaybackSpeed(roundedSpeed);
                currentSpeedText.setText(formatSpeedStringX(roundedSpeed, 2)); // Update display.
                speedSlider.setProgress(speedToProgressValue(roundedSpeed)); // Update slider.
                return null;
            };

            // Set listener for slider to update playback speed.
            speedSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) {
                        // Convert from progress value to video playback speed.
                        userSelectedSpeed.apply(CustomPlaybackSpeedPatch.getPlaybackSpeedMinimum() + (progress / PROGRESS_BAR_VALUE_SCALE));
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });

            minusButton.setOnClickListener(v -> userSelectedSpeed.apply(
                    (float) (VideoInformation.getPlaybackSpeed() - SPEED_ADJUSTMENT_CHANGE)));
            plusButton.setOnClickListener(v -> userSelectedSpeed.apply(
                    (float) (VideoInformation.getPlaybackSpeed() + SPEED_ADJUSTMENT_CHANGE)));

            // Observer to keep speed text and slider reactive
            Runnable onSpeedChanged = () -> {
                float speed = VideoInformation.getPlaybackSpeed();
                currentSpeedText.setText(formatSpeedStringX(speed, 2));
                speedSlider.setProgress(speedToProgressValue(speed));
            };
            VideoInformation.addOnPlaybackSpeedChangeListener(onSpeedChanged);

            // Create GridLayout for preset speed buttons.
            GridLayout gridLayout = new GridLayout(context);
            gridLayout.setColumnCount(5); // 5 columns for speed buttons.
            gridLayout.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
            gridLayout.setRowCount((int) Math.ceil(CustomPlaybackSpeedPatch.getLength() / 5.0));
            LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            gridParams.setMargins(dip4, dip12, dip4, dip12); // Speed buttons container.
            gridLayout.setLayoutParams(gridParams);

            synchronized (speedFormatter) {
                // For button use 1 digit minimum.
                speedFormatter.setMinimumFractionDigits(1);

                // Add buttons for each preset playback speed.
                for (float speed : CustomPlaybackSpeedPatch.getPlaybackSpeeds()) {
                    // Container for button and optional label.
                    FrameLayout buttonContainer = new FrameLayout(context);

                    // Set layout parameters for each grid cell.
                    GridLayout.LayoutParams containerParams = new GridLayout.LayoutParams();
                    containerParams.width = 0; // Equal width for columns.
                    containerParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
                    containerParams.setMargins(dip4, 0, dip4, 0); // Button margins.
                    containerParams.height = dip60; // Fixed height for button and label.
                    buttonContainer.setLayoutParams(containerParams);

                    // Create speed button.
                    Button speedButton = new Button(context, null, 0);
                    speedButton.setText(speedFormatter.format(speed));
                    speedButton.setTextColor(ThemeUtils.getAppForegroundColor());
                    speedButton.setTextSize(12);
                    speedButton.setAllCaps(false);
                    speedButton.setGravity(Gravity.CENTER);

                    ShapeDrawable buttonBackground = new ShapeDrawable(new RoundRectShape(
                            Utils.createCornerRadii(20), null, null));
                    buttonBackground.getPaint().setColor(getAdjustedBackgroundColor(false));
                    speedButton.setBackground(buttonBackground);
                    speedButton.setPadding(dip4, dip4, dip4, dip4);

                    // Center button vertically and stretch horizontally in container.
                    FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT, dip32, Gravity.CENTER);
                    speedButton.setLayoutParams(buttonParams);

                    // Add speed buttons view to buttons container layout.
                    buttonContainer.addView(speedButton);

                    // Add "Normal" label for 1.0x speed.
                    if (speed == 1.0f) {
                        TextView normalLabel = new TextView(context);
                        // Use same 'Normal' string as stock YouTube.
                        normalLabel.setText(YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackSpeedNormal());
                        normalLabel.setTextColor(ThemeUtils.getAppForegroundColor());
                        normalLabel.setTextSize(10);
                        normalLabel.setGravity(Gravity.CENTER);
                        normalLabel.setSingleLine(true);
                        normalLabel.setEllipsize(TextUtils.TruncateAt.END);

                        FrameLayout.LayoutParams labelParams = new FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                        labelParams.bottomMargin = 0; // Position label below button.
                        normalLabel.setLayoutParams(labelParams);

                        buttonContainer.addView(normalLabel);
                    }

                    speedButton.setOnClickListener(v -> userSelectedSpeed.apply(speed));

                    gridLayout.addView(buttonContainer);
                }

                // Restore 2 digit minimum.
                speedFormatter.setMinimumFractionDigits(2);
            }

            // Add in-rows speed buttons layout to main layout.
            mainLayout.addView(gridLayout);

            // ## Audio pitch UI: pitch controls and sync toggle, hidden entirely when disabled.
            final Consumer<Float> onPitchChanged;
            if (isPitchEnabled) {
                Consumer<Float> userSelectedPitch = VideoInformation::setAudioPitch;

                Drawable musicIcon = getDrawable("revanced_ic_music_note");
                TextView currentPitchText = new TextView(context);
                float currentPitch = VideoInformation.getPlaybackAudioPitch();
                currentPitchText.setText(VideoInformation.formatAudioPitchStringX(currentPitch));

                LinearLayout pitchHeader = createSectionHeader(
                        context,
                        musicIcon,
                        YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackAudioPitchTitle(),
                        currentPitchText,
                        false
                );
                mainLayout.addView(pitchHeader);

                LinearLayout pitchSliderLayout = new LinearLayout(context);
                pitchSliderLayout.setOrientation(LinearLayout.HORIZONTAL);
                pitchSliderLayout.setGravity(Gravity.CENTER_VERTICAL);

                Button pitchMinusButton = createStyledButton(context, false, dip8, dip8);
                Button pitchPlusButton = createStyledButton(context, true, dip8, dip8);

                pitchMinusButton.setOnClickListener(v -> userSelectedPitch.accept(roundPitchToNearestIncrement(
                        (float) (VideoInformation.getPlaybackAudioPitch() - PITCH_ADJUSTMENT_CHANGE))));
                pitchPlusButton.setOnClickListener(v -> userSelectedPitch.accept(roundPitchToNearestIncrement(
                        (float) (VideoInformation.getPlaybackAudioPitch() + PITCH_ADJUSTMENT_CHANGE))));

                SeekBar pitchSlider = new SeekBar(context);
                pitchSlider.setFocusable(true);
                pitchSlider.setFocusableInTouchMode(true);
                pitchSlider.setMax(pitchToProgressValue(CustomPlaybackAudioPitchPatch.PLAYBACK_AUDIO_PITCH_MAXIMUM));
                pitchSlider.setProgress(pitchToProgressValue(currentPitch));
                pitchSlider.getProgressDrawable().setColorFilter(
                        ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
                pitchSlider.getThumb().setColorFilter(
                        ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
                LinearLayout.LayoutParams pitchSliderParams = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                pitchSlider.setLayoutParams(pitchSliderParams);

                pitchSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        if (fromUser) {
                            userSelectedPitch.accept(roundPitchToNearestIncrement(
                                    CustomPlaybackAudioPitchPatch.PLAYBACK_AUDIO_PITCH_MINIMUM + (progress / PROGRESS_BAR_VALUE_SCALE)));
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                });

                onPitchChanged = pitch -> {
                    currentPitchText.setText(VideoInformation.formatAudioPitchStringX(pitch));
                    pitchSlider.setProgress(pitchToProgressValue(pitch));
                };
                VideoInformation.addOnPlaybackAudioPitchChangeListener(onPitchChanged);

                GridLayout pitchPresetGrid = new GridLayout(context);
                pitchPresetGrid.setColumnCount(5);
                pitchPresetGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
                final float[] customPitchPresets = CustomPlaybackAudioPitchPatch.getPlaybackAudioPitches();
                final String[] defaultPitchButtonLabels = {"/2", "−1st", "1x", "+1st", "×2"};
                final boolean hasCustomPitchPresets = customPitchPresets.length > 0;
                final int pitchPresetCount = hasCustomPitchPresets
                        ? customPitchPresets.length
                        : defaultPitchButtonLabels.length;
                pitchPresetGrid.setRowCount((int) Math.ceil(pitchPresetCount / 5.0));
                LinearLayout.LayoutParams pitchGridParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                pitchGridParams.setMargins(dip4, dip12, dip4, dip12);
                pitchPresetGrid.setLayoutParams(pitchGridParams);

                for (int i = 0; i < pitchPresetCount; i++) {
                    final float customPitch = hasCustomPitchPresets ? customPitchPresets[i] : 0;
                    final String pitchLabel = hasCustomPitchPresets
                            ? formatSpeedStringX(customPitch, 2)
                            : defaultPitchButtonLabels[i];
                    FrameLayout pitchButtonContainer = new FrameLayout(context);
                    GridLayout.LayoutParams pitchContainerParams = new GridLayout.LayoutParams();
                    pitchContainerParams.width = 0;
                    pitchContainerParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
                    pitchContainerParams.setMargins(dip4, 0, dip4, 0);
                    pitchContainerParams.height = dip60;
                    pitchButtonContainer.setLayoutParams(pitchContainerParams);

                    Button pitchPresetButton = new Button(context, null, 0);
                    pitchPresetButton.setText(pitchLabel);
                    pitchPresetButton.setTextColor(ThemeUtils.getAppForegroundColor());
                    pitchPresetButton.setTextSize(12);
                    pitchPresetButton.setAllCaps(false);
                    pitchPresetButton.setGravity(Gravity.CENTER);

                    ShapeDrawable pitchButtonBackground = new ShapeDrawable(new RoundRectShape(
                            Utils.createCornerRadii(20), null, null));
                    pitchButtonBackground.getPaint().setColor(getAdjustedBackgroundColor(false));
                    pitchPresetButton.setBackground(pitchButtonBackground);
                    pitchPresetButton.setPadding(dip4, dip4, dip4, dip4);

                    FrameLayout.LayoutParams pitchButtonParams = new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT, dip32, Gravity.CENTER);
                    pitchPresetButton.setLayoutParams(pitchButtonParams);

                    pitchPresetButton.setOnClickListener(v -> {
                        if (hasCustomPitchPresets) {
                            userSelectedPitch.accept(customPitch);
                            return;
                        }

                        final float pitch = VideoInformation.getPlaybackAudioPitch();
                        final float newValue = switch (pitchLabel) {
                            case "/2" -> pitch * 0.5f;
                            case "−1st" -> (float) (pitch / ONE_SEMITONE);
                            case "1x" -> 1.0f;
                            case "+1st" -> (float) (pitch * ONE_SEMITONE);
                            case "×2" -> pitch * 2.0f;
                            default -> pitch;
                        };
                        // Not rounded, a semitone step is deliberately off the 0.05 grid.
                        userSelectedPitch.accept(clampPitch(newValue));
                    });
                    pitchButtonContainer.addView(pitchPresetButton);
                    pitchPresetGrid.addView(pitchButtonContainer);
                }

                // Sync button below pitch section
                LinearLayout syncLayout = new LinearLayout(context);
                syncLayout.setOrientation(LinearLayout.HORIZONTAL);
                syncLayout.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams syncLayoutParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                syncLayoutParams.setMargins(dip8, dip4, dip8, dip8);
                syncLayout.setLayoutParams(syncLayoutParams);

                Button syncButton = new Button(context, null, 0);
                boolean isTimeStretching = VideoPlaybackSpeedSettings.playbackAudioTimeStretching.getValue();
                boolean isSynced = !isTimeStretching;

                updateSyncButtonVisuals(syncButton, isSynced, dip6);

                ShapeDrawable syncBackground = new ShapeDrawable(new RoundRectShape(
                        Utils.createCornerRadii(20), null, null));
                syncBackground.getPaint().setColor(getAdjustedBackgroundColor(false));
                syncButton.setBackground(syncBackground);
                syncButton.setPaddingRelative(dip10, dip4, dip16, dip4);

                syncButton.setOnClickListener(v -> {
                    boolean currentlyTimeStretching = VideoPlaybackSpeedSettings.playbackAudioTimeStretching.getValue();
                    boolean newTimeStretching = !currentlyTimeStretching;
                    VideoPlaybackSpeedSettings.playbackAudioTimeStretching.setValue(newTimeStretching);

                    boolean nowSynced = !newTimeStretching;
                    updateSyncButtonVisuals(syncButton, nowSynced, dip6);

                    if (nowSynced) {
                        VideoInformation.setAudioPitch(VideoInformation.getPlaybackSpeed());
                    }
                });

                syncLayout.addView(syncButton);

                pitchSliderLayout.addView(pitchMinusButton);
                pitchSliderLayout.addView(pitchSlider);
                pitchSliderLayout.addView(pitchPlusButton);

                mainLayout.addView(pitchSliderLayout);
                mainLayout.addView(pitchPresetGrid);
                mainLayout.addView(syncLayout);
            } else {
                onPitchChanged = null;
            }

            ExtendedUtils.showBottomSheetDialog(context, mainLayout, null, d -> {
                VideoInformation.removeOnPlaybackSpeedChangeListener(onSpeedChanged);
                if (onPitchChanged != null) {
                    VideoInformation.removeOnPlaybackAudioPitchChangeListener(onPitchChanged);
                }
            });
        } catch (Exception ex) {
            Logger.printException(() -> "showCustomModernPlaybackSpeedDialog failure", ex);
        }
    }

    /**
     * Shows a bottom sheet dialog for Voice Over Translation with a volume slider.
     * Similar to the playback speed menu - slides up from the bottom.
     */
    public static void showVotBottomSheetDialog(@NonNull Context context) {
        try {
            SheetBottomDialog.DraggableLinearLayout mainLayout =
                    SheetBottomDialog.createMainLayout(context, getDialogBackgroundColor());

            final int dip4 = dipToPixels(4);
            final int dip8 = dipToPixels(8);
            final int dip12 = dipToPixels(12);
            final int dip16 = dipToPixels(16);
            final int dip20 = dipToPixels(20);

            if (VoiceOverTranslationPatch.isTranslationRequestInProgress()) {
                mainLayout.addView(createVotProgressStatus(context));
            }

            // Translation volume
            TextView titleText = new TextView(context);
            titleText.setText(YouTubeSettingsStrings.INSTANCE.getRevancedVotTranslationVolumeTitle());
            titleText.setTextColor(ThemeUtils.getAppForegroundColor());
            titleText.setTextSize(16);
            titleText.setTypeface(Typeface.DEFAULT_BOLD);
            titleText.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            titleParams.setMargins(0, dip20, 0, dip4);
            titleText.setLayoutParams(titleParams);
            mainLayout.addView(titleText);

            TextView volumeValueText = new TextView(context);
            volumeValueText.setText(YouTubeSettingsStrings.INSTANCE.revancedVotPercentValue(SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume)));
            volumeValueText.setTextColor(ThemeUtils.getAppForegroundColor());
            volumeValueText.setTextSize(14);
            volumeValueText.setIncludeFontPadding(false);
            volumeValueText.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams volumeValueParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            volumeValueParams.setMargins(0, 0, 0, 0);
            volumeValueText.setLayoutParams(volumeValueParams);
            mainLayout.addView(volumeValueText);

            // Slider row with -/+ buttons
            LinearLayout sliderLayout = new LinearLayout(context);
            sliderLayout.setOrientation(LinearLayout.HORIZONTAL);
            sliderLayout.setGravity(Gravity.CENTER_VERTICAL);

            Button minusButton = createStyledButton(context, false, dip16, dip4);
            Button plusButton = createStyledButton(context, true, dip4, dip16);

            SeekBar volumeSlider = new SeekBar(context);
            volumeSlider.setFocusable(true);
            volumeSlider.setFocusableInTouchMode(true);
            volumeSlider.setMax(100);
            volumeSlider.setProgress(SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume));
            volumeSlider.getProgressDrawable().setColorFilter(
                    ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
            volumeSlider.getThumb().setColorFilter(
                    ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
            LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            volumeSlider.setLayoutParams(sliderParams);

            sliderLayout.addView(minusButton);
            sliderLayout.addView(volumeSlider);
            sliderLayout.addView(plusButton);

            mainLayout.addView(sliderLayout);

            java.util.function.Consumer<Integer> applyVolume = vol -> {
                vol = Utils.clamp(vol, 0, 100);
                SettingValues.save(VoiceOverTranslationYandexSettings.votTranslationVolume, vol);
                volumeSlider.setProgress(vol);
                volumeValueText.setText(YouTubeSettingsStrings.INSTANCE.revancedVotPercentValue(vol));
                VoiceOverTranslationPatch.applyVolumeToCurrentPlayer();
            };

            volumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) applyVolume.accept(progress);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) { }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) { }
            });

            minusButton.setOnClickListener(v -> applyVolume.accept(SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) - 5));
            plusButton.setOnClickListener(v -> applyVolume.accept(SettingValues.intValue(VoiceOverTranslationYandexSettings.votTranslationVolume) + 5));

            // Original audio volume
            TextView origTitleText = new TextView(context);
            origTitleText.setText(YouTubeSettingsStrings.INSTANCE.getRevancedVotOriginalAudioVolumeTitle());
            origTitleText.setTextColor(ThemeUtils.getAppForegroundColor());
            origTitleText.setTextSize(16);
            origTitleText.setTypeface(Typeface.DEFAULT_BOLD);
            origTitleText.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams origTitleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            origTitleParams.setMargins(0, dip20, 0, dip4);
            origTitleText.setLayoutParams(origTitleParams);
            mainLayout.addView(origTitleText);

            TextView origVolumeValueText = new TextView(context);
            origVolumeValueText.setText(YouTubeSettingsStrings.INSTANCE.revancedVotPercentValue(SettingValues.intValue(VoiceOverTranslationYandexSettings.votOriginalAudioVolume)));
            origVolumeValueText.setTextColor(ThemeUtils.getAppForegroundColor());
            origVolumeValueText.setTextSize(14);
            origVolumeValueText.setIncludeFontPadding(false);
            origVolumeValueText.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams origVolumeValueParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            origVolumeValueParams.setMargins(0, 0, 0, 0);
            origVolumeValueText.setLayoutParams(origVolumeValueParams);
            mainLayout.addView(origVolumeValueText);

            LinearLayout origSliderLayout = new LinearLayout(context);
            origSliderLayout.setOrientation(LinearLayout.HORIZONTAL);
            origSliderLayout.setGravity(Gravity.CENTER_VERTICAL);

            Button origMinusButton = createStyledButton(context, false, dip16, dip4);
            Button origPlusButton = createStyledButton(context, true, dip4, dip16);

            SeekBar origVolumeSlider = new SeekBar(context);
            origVolumeSlider.setFocusable(true);
            origVolumeSlider.setFocusableInTouchMode(true);
            origVolumeSlider.setMax(100);
            origVolumeSlider.setProgress(SettingValues.intValue(VoiceOverTranslationYandexSettings.votOriginalAudioVolume));
            origVolumeSlider.getProgressDrawable().setColorFilter(
                    ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
            origVolumeSlider.getThumb().setColorFilter(
                    ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
            LinearLayout.LayoutParams origSliderParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            origVolumeSlider.setLayoutParams(origSliderParams);

            origSliderLayout.addView(origMinusButton);
            origSliderLayout.addView(origVolumeSlider);
            origSliderLayout.addView(origPlusButton);

            mainLayout.addView(origSliderLayout);

            java.util.function.Consumer<Integer> applyOrigVolume = vol -> {
                vol = Utils.clamp(vol, 0, 100);
                SettingValues.save(VoiceOverTranslationYandexSettings.votOriginalAudioVolume, vol);
                origVolumeSlider.setProgress(vol);
                origVolumeValueText.setText(YouTubeSettingsStrings.INSTANCE.revancedVotPercentValue(vol));
                if (VoiceOverTranslationPatch.isTranslationActive()) {
                    VoiceOverTranslationPatch.refreshOriginalAudioVolumeIfActive();
                }
            };

            origVolumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) applyOrigVolume.accept(progress);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) { }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) { }
            });

            origMinusButton.setOnClickListener(v -> applyOrigVolume.accept(SettingValues.intValue(VoiceOverTranslationYandexSettings.votOriginalAudioVolume) - 5));
            origPlusButton.setOnClickListener(v -> applyOrigVolume.accept(SettingValues.intValue(VoiceOverTranslationYandexSettings.votOriginalAudioVolume) + 5));

            // Voice style: segmented buttons (Standard | Live)
            LinearLayout voiceStyleRow = createVotVoiceStyleButtons(context, VoiceOverTranslationPatch::restartTranslationIfActive);
            mainLayout.addView(voiceStyleRow);

            // Audio proxy toggle — restart translation when changed (proxy vs direct URL)
            LinearLayout proxyItem = createVotSwitchItem(context, YouTubeSettingsStrings.INSTANCE.getRevancedVotAudioProxyTitle(),
                    VoiceOverTranslationYandexSettings.votAudioProxyEnabled, VoiceOverTranslationPatch::restartTranslationIfActive);
            mainLayout.addView(proxyItem);

            ExtendedUtils.showBottomSheetDialog(context, mainLayout);
        } catch (Exception ex) {
            Logger.printException(() -> "showVotBottomSheetDialog failure", ex);
        }
    }

    private static LinearLayout createVotProgressStatus(Context context) {
        final int dip8 = dipToPixels(8);
        final int dip12 = dipToPixels(12);
        final int dip16 = dipToPixels(16);
        final int dip24 = dipToPixels(24);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setGravity(Gravity.CENTER);
        container.setPadding(dip16, dip8, dip16, dip12);

        VotCountdownProgressView progressView = new VotCountdownProgressView(context);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(dip24, dip24);
        progressParams.setMargins(0, 0, dip12, 0);
        container.addView(progressView, progressParams);

        TextView progressText = new TextView(context);
        progressText.setTextColor(ThemeUtils.getAppForegroundColor());
        progressText.setTextSize(14);
        progressText.setTypeface(Typeface.DEFAULT_BOLD);
        progressText.setGravity(Gravity.CENTER);
        container.addView(progressText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final Runnable[] updateProgress = new Runnable[1];
        updateProgress[0] = () -> {
            String status = VoiceOverTranslationPatch.getTranslationRequestStatusText();
            boolean visible = !status.isEmpty();
            container.setVisibility(visible ? View.VISIBLE : View.GONE);
            progressView.setProgressFraction(
                    VoiceOverTranslationPatch.getTranslationRequestProgressFraction());
            progressText.setText(status);
            if (visible && container.getWindowToken() != null) {
                container.postDelayed(updateProgress[0], 250);
            }
        };

        container.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
                updateProgress[0].run();
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                container.removeCallbacks(updateProgress[0]);
            }
        });
        updateProgress[0].run();
        return container;
    }

    /**
     * Draws the remaining server estimate as a shrinking circular arc. Once the estimate expires,
     * a moving arc communicates that the translation is still processing without inventing a new
     * countdown from a later poll response.
     */
    private static final class VotCountdownProgressView extends View {
        private static final float INDETERMINATE_ARC_DEGREES = 100.0f;
        private static final float PROGRESS_TRACK_ALPHA = 48.0f;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private final float strokeWidth;
        private float progress = -1.0f;

        VotCountdownProgressView(Context context) {
            super(context);
            strokeWidth = Math.max(1.0f, dipToPixels(2));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        void setProgressFraction(float progress) {
            this.progress = Float.isNaN(progress)
                    ? -1.0f
                    : Math.max(-1.0f, Math.min(1.0f, progress));
            invalidate();
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            float inset = strokeWidth / 2.0f;
            bounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
            if (bounds.width() <= 0.0f || bounds.height() <= 0.0f) return;

            int foregroundColor = ThemeUtils.getAppForegroundColor();
            paint.setStrokeWidth(strokeWidth);
            paint.setColor(withAlpha(foregroundColor, (int) PROGRESS_TRACK_ALPHA));
            canvas.drawArc(bounds, -90.0f, 360.0f, false, paint);

            paint.setColor(foregroundColor);
            if (progress >= 0.0f) {
                canvas.drawArc(bounds, -90.0f, 360.0f * progress, false, paint);
            } else {
                float start = (SystemClock.uptimeMillis() / 3.0f) % 360.0f - 90.0f;
                canvas.drawArc(bounds, start, INDETERMINATE_ARC_DEGREES, false, paint);
                if (getVisibility() == View.VISIBLE) {
                    postInvalidateOnAnimation();
                }
            }
        }

        @SuppressWarnings("SameParameterValue")
        private static int withAlpha(int color, int alpha) {
            return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
        }
    }

    /**
     * Creates a segmented control for voice style: two buttons (Standard voices | Live voices).
     * @param onChanged optional callback when the selection changes (e.g. to restart translation)
     */
    private static LinearLayout createVotVoiceStyleButtons(Context context, Runnable onChanged) {
        final int dip8 = dipToPixels(8);
        final int dip12 = dipToPixels(12);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dipToPixels(16), dip12, dipToPixels(16), dip12);

        TextView labelText = new TextView(context);
        labelText.setText(YouTubeSettingsStrings.INSTANCE.getRevancedVotVoiceStyleTitle());
        labelText.setTextColor(ThemeUtils.getAppForegroundColor());
        labelText.setTextSize(14);
        labelText.setTypeface(Typeface.DEFAULT_BOLD);
        labelText.setGravity(Gravity.START);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        labelParams.setMargins(0, 0, 0, dip8);
        labelText.setLayoutParams(labelParams);
        container.addView(labelText);

        LinearLayout buttonsRow = new LinearLayout(context);
        buttonsRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonsRow.setGravity(Gravity.CENTER);

        Button standardButton = createVotSegmentedButton(context, YouTubeSettingsStrings.INSTANCE.getRevancedVotVoiceStyleStandard());
        Button liveButton = createVotSegmentedButton(context, YouTubeSettingsStrings.INSTANCE.getRevancedVotVoiceStyleLive());

        Runnable updateSelection = () -> {
            boolean useLive = VoiceOverTranslationYandexSettings.votUseLiveVoices.getValue();
            int selectedColor = getAdjustedBackgroundColor(true);
            int unselectedColor = getAdjustedBackgroundColor(false);
            ShapeDrawable standardBg = (ShapeDrawable) standardButton.getBackground();
            ShapeDrawable liveBg = (ShapeDrawable) liveButton.getBackground();
            standardBg.getPaint().setColor(useLive ? unselectedColor : selectedColor);
            liveBg.getPaint().setColor(useLive ? selectedColor : unselectedColor);
            standardBg.invalidateSelf();
            liveBg.invalidateSelf();
            standardButton.invalidate();
            liveButton.invalidate();
        };

        standardButton.setOnClickListener(v -> {
            VoiceOverTranslationYandexSettings.votUseLiveVoices.setValue(false);
            updateSelection.run();
            if (onChanged != null) onChanged.run();
        });
        liveButton.setOnClickListener(v -> {
            VoiceOverTranslationYandexSettings.votUseLiveVoices.setValue(true);
            updateSelection.run();
            if (onChanged != null) onChanged.run();
        });

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0, dipToPixels(40), 1f);
        btnParams.setMargins(0, 0, dip8 / 2, 0);
        standardButton.setLayoutParams(btnParams);
        LinearLayout.LayoutParams btnParams2 = new LinearLayout.LayoutParams(0, dipToPixels(40), 1f);
        btnParams2.setMargins(dip8 / 2, 0, 0, 0);
        liveButton.setLayoutParams(btnParams2);

        buttonsRow.addView(standardButton);
        buttonsRow.addView(liveButton);
        container.addView(buttonsRow);

        updateSelection.run();
        return container;
    }

    private static Button createVotSegmentedButton(Context context, String text) {
        Button button = new Button(context, null, 0);
        button.setText(text);
        button.setTextColor(ThemeUtils.getAppForegroundColor());
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);

        ShapeDrawable background = new ShapeDrawable(new RoundRectShape(
                Utils.createCornerRadii(12), null, null));
        background.getPaint().setColor(getAdjustedBackgroundColor(false));
        button.setBackground(background);
        button.setPadding(dipToPixels(12), dipToPixels(8), dipToPixels(12), dipToPixels(8));
        return button;
    }

    /**
     * Creates a row with title and switch for a boolean setting (e.g. audio proxy).
     */
    private static LinearLayout createVotSwitchItem(Context context, String title,
                                                    ToggleValue setting) {
        return createVotSwitchItem(context, title, setting, null);
    }

    private static LinearLayout createVotSwitchItem(Context context, String title,
                                                    ToggleValue setting, Runnable onChanged) {
        LinearLayout itemLayout = new LinearLayout(context);
        itemLayout.setOrientation(LinearLayout.HORIZONTAL);
        itemLayout.setPadding(dipToPixels(16), dipToPixels(12), dipToPixels(16), dipToPixels(12));
        itemLayout.setGravity(Gravity.CENTER_VERTICAL);
        itemLayout.setClickable(true);
        itemLayout.setFocusable(true);

        android.graphics.drawable.StateListDrawable background = new android.graphics.drawable.StateListDrawable();
        background.addState(new int[]{android.R.attr.state_pressed},
                new android.graphics.drawable.ColorDrawable(ThemeUtils.getAdjustedBackgroundColor(true)));
        background.addState(new int[]{}, new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        itemLayout.setBackground(background);

        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextSize(16);
        titleView.setTextColor(ThemeUtils.getAppForegroundColor());
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        itemLayout.addView(titleView, titleParams);

        Switch switchView = new Switch(context);
        switchView.setChecked(setting.getValue());
        switchView.getThumbDrawable().setColorFilter(ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_ATOP);
        switchView.getTrackDrawable().setColorFilter(ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_ATOP);
        switchView.setOnCheckedChangeListener((v, isChecked) -> {
            setting.setValue(isChecked);
            if (onChanged != null) onChanged.run();
        });
        itemLayout.addView(switchView);

        itemLayout.setOnClickListener(v -> switchView.setChecked(!setting.getValue()));

        return itemLayout;
    }

    /**
     * Creates a styled button with a plus or minus symbol.
     *
     * @param context     The Android context used to create the button.
     * @param isPlus      True to display a plus symbol, false to display a minus symbol.
     * @param marginStart The start margin in pixels (left for LTR, right for RTL).
     * @param marginEnd   The end margin in pixels (right for LTR, left for RTL).
     * @return A configured {@link Button} with the specified styling and layout parameters.
     */
    static Button createStyledButton(Context context, boolean isPlus, int marginStart, int marginEnd) {
        Button button = new Button(context, null, 0); // Disable default theme style.
        button.setText(""); // No text on button.
        ShapeDrawable background = new ShapeDrawable(new RoundRectShape(
                Utils.createCornerRadii(20), null, null));
        background.getPaint().setColor(getAdjustedBackgroundColor(false));
        button.setBackground(background);
        button.setForeground(new OutlineSymbolDrawable(isPlus)); // Plus or minus symbol.
        final int dip36 = dipToPixels(36);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dip36, dip36);
        params.setMargins(marginStart, 0, marginEnd, 0); // Set margins.
        button.setLayoutParams(params);
        return button;
    }

    /**
     * @param speed The playback speed value to format.
     * @return A string representation of the speed with 'x' (e.g. "1.25x" or "1.00x").
     */
    private static String formatSpeedStringX(float speed) {
        synchronized (speedFormatter) {
            return speedFormatter.format(speed) + 'x';
        }
    }

    /**
     * @param speed The playback speed value to format.
     * @return A string representation of the speed with 'x' (e.g. "1.25x" or "1.00x").
     */
    static String formatSpeed(float speed, int minimumFractionDigits) {
        synchronized (speedFormatter) {
            speedFormatter.setMinimumFractionDigits(minimumFractionDigits);
            return speedFormatter.format(speed);
        }
    }

    public static String formatSpeedStringX(float speed, int minimumFractionDigits) {
        synchronized (speedFormatter) {
            speedFormatter.setMinimumFractionDigits(minimumFractionDigits);
            return speedFormatter.format(speed) + 'x';
        }
    }

    /**
     * @return user speed converted to a value for {@link SeekBar#setProgress(int)}.
     */
    private static int speedToProgressValue(float speed) {
        return (int) ((speed - CustomPlaybackSpeedPatch.getPlaybackSpeedMinimum()) * PROGRESS_BAR_VALUE_SCALE);
    }

    /**
     * Rounds the given playback speed to the nearest 0.05 increment,
     * unless the speed exactly matches a preset custom speed.
     *
     * @param speed The playback speed to round.
     * @return The rounded speed, constrained to the specified bounds.
     */
    private static float roundSpeedToNearestIncrement(float speed) {
        // Allow speed as-is if it exactly matches a speed preset such as 1.03x.
        if (ArrayUtils.contains(CustomPlaybackSpeedPatch.getArray(), speed)) {
            return speed;
        }

        // Round to nearest 0.05 speed.  Must use double precision otherwise rounding error can occur.
        final double roundedSpeed = Math.round(speed / SPEED_ADJUSTMENT_CHANGE) * SPEED_ADJUSTMENT_CHANGE;
        return Utils.clamp((float) roundedSpeed, (float) SPEED_ADJUSTMENT_CHANGE, PLAYBACK_SPEED_MAXIMUM);
    }

    /**
     * Rounds the given audio pitch to the nearest 0.05 increment, within the valid pitch range.
     */
    private static float roundPitchToNearestIncrement(float pitch) {
        // Double precision for the same reason as the speed rounding.
        final double roundedPitch = Math.round(pitch / PITCH_ADJUSTMENT_CHANGE) * PITCH_ADJUSTMENT_CHANGE;
        return clampPitch((float) roundedPitch);
    }

    /**
     * Keeps the audio pitch within the range the player accepts.
     */
    private static float clampPitch(float pitch) {
        return Utils.clamp(pitch, (float) PITCH_ADJUSTMENT_CHANGE, VideoInformation.PLAYBACK_AUDIO_PITCH_MAXIMUM);
    }

    public static final double PITCH_ADJUSTMENT_CHANGE = 0.05;
    private static final double ONE_SEMITONE = Math.pow(2.0, 1.0 / 12.0);

    private static int pitchToProgressValue(float pitch) {
        return (int) ((pitch - CustomPlaybackAudioPitchPatch.PLAYBACK_AUDIO_PITCH_MINIMUM) * PROGRESS_BAR_VALUE_SCALE);
    }

    private static LinearLayout createSectionHeader(
            Context context,
            @Nullable Drawable iconDrawable,
            String title,
            @Nullable TextView valueTextView,
            boolean isFirstHeader
    ) {
        final int dip8 = dipToPixels(8);
        final int dip12 = dipToPixels(12);
        final int dip16 = dipToPixels(16);
        final int dip20 = dipToPixels(20);
        final int dip22 = dipToPixels(22);

        LinearLayout headerLayout = new LinearLayout(context);
        headerLayout.setOrientation(LinearLayout.HORIZONTAL);
        headerLayout.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headerParams.setMargins(dip8, isFirstHeader ? dip20 : dip16, dip8, dip12);
        headerLayout.setLayoutParams(headerParams);

        if (iconDrawable != null) {
            Drawable icon = iconDrawable.mutate();
            icon.setColorFilter(ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
            ImageView iconView = new ImageView(context);
            iconView.setImageDrawable(icon);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dip22, dip22);
            iconParams.setMarginEnd(dip8);
            iconView.setLayoutParams(iconParams);
            headerLayout.addView(iconView);
        }

        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextColor(ThemeUtils.getAppForegroundColor());
        titleView.setTextSize(16);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleView.setLayoutParams(titleParams);
        headerLayout.addView(titleView);

        if (valueTextView != null) {
            valueTextView.setTextColor(ThemeUtils.getAppForegroundColor());
            valueTextView.setTextSize(16);
            valueTextView.setTypeface(Typeface.DEFAULT_BOLD);
            valueTextView.setGravity(Gravity.END);
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            valueTextView.setLayoutParams(valueParams);
            headerLayout.addView(valueTextView);
        }

        return headerLayout;
    }

    private static void updateSyncButtonVisuals(Button syncButton, boolean isSynced, int drawablePadding) {
        Drawable syncIcon = getDrawable(isSynced ? "revanced_ic_sync" : "revanced_ic_sync_off");
        if (syncIcon != null) {
            syncIcon = syncIcon.mutate();
            syncIcon.setColorFilter(ThemeUtils.getAppForegroundColor(), PorterDuff.Mode.SRC_IN);
        }
        syncButton.setCompoundDrawablesWithIntrinsicBounds(syncIcon, null, null, null);
        syncButton.setCompoundDrawablePadding(drawablePadding);
        syncButton.setText(YouTubeSettingsStrings.INSTANCE.getRevancedPlaybackAudioPitchSync());
        syncButton.setTextColor(ThemeUtils.getAppForegroundColor());
        syncButton.setTextSize(13);
        syncButton.setAllCaps(false);
        syncButton.setGravity(Gravity.CENTER);
    }
}

/**
 * Custom Drawable for rendering outlined plus and minus symbols on buttons.
 */
class OutlineSymbolDrawable extends Drawable {
    private final boolean isPlus; // Determines if the symbol is a plus or minus.
    private final Paint paint;

    OutlineSymbolDrawable(boolean isPlus) {
        this.isPlus = isPlus;
        paint = new Paint(Paint.ANTI_ALIAS_FLAG); // Enable antialiasing for smooth rendering.
        paint.setColor(ThemeUtils.getAppForegroundColor());
        paint.setStyle(Paint.Style.STROKE); // Use stroke style for outline.
        paint.setStrokeWidth(dipToPixels(1)); // 1dp stroke width.
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        final int width = bounds.width();
        final int height = bounds.height();
        final float centerX = width / 2f; // Center X coordinate.
        final float centerY = height / 2f; // Center Y coordinate.
        final float size = Math.min(width, height) * 0.25f; // Symbol size is 25% of button dimensions.

        // Draw horizontal line for both plus and minus symbols.
        canvas.drawLine(centerX - size, centerY, centerX + size, centerY, paint);
        if (isPlus) {
            // Draw vertical line for plus symbol.
            canvas.drawLine(centerX, centerY - size, centerX, centerY + size, paint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
    }

    @Deprecated // Still abstract in Drawable, including on API 36.
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
