/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1881
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.music.patches.actionbar;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;

import app.morphe.extension.music.settings.MiscellaneousSettings;
import app.morphe.extension.music.settings.ActionBarSettings;
import app.morphe.extension.music.patches.DownloadsPatch;
import app.morphe.extension.music.patches.flyout.FlyoutPatch;

import static app.morphe.extension.shared.utils.Utils.hideViewBy0dpUnderCondition;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import java.util.Map;
import java.util.Locale;

import app.morphe.extension.music.shared.VideoInformation;
import app.morphe.extension.music.utils.VideoUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.shared.utils.PackageUtils;

@SuppressWarnings({"unused", "deprecation"})
public class ActionBarPatch {
    private static final boolean CHANGE_ACTION_BAR_POSITION =
            ActionBarSettings.changeActionBarPosition.getValue();
    private static final boolean HIDE_ACTION_BUTTON_LABEL =
            ActionBarSettings.hideActionButtonLabel.getValue();
    private static final boolean HIDE_ACTION_BUTTON_LIKE_DISLIKE =
            ActionBarSettings.hideActionButtonLikeDislike.getValue() || PackageUtils.getAppVersionName().compareTo("7.25.00") >= 0;
    private static final boolean EXTERNAL_DOWNLOADER_ACTION_BUTTON =
            MiscellaneousSettings.externalDownloaderActionButton.getValue();
    private static final boolean REPLACE_ACTION_BUTTON_LIKE =
            ActionBarSettings.replaceActionButtonLike.getValue();
    private static final boolean REPLACE_ACTION_BUTTON_LIKE_TYPE =
            ActionBarSettings.replaceActionButtonLikeType.getValue();
    private static final boolean SETTINGS_INITIALIZED =
            BaseAppSettings.settingsInitialized.getValue();
    private static final String LOTTIE_ANIMATION_JSON_LEGACY_ICON_RESIZED_URL =
            "https://cdn.jsdelivr.net/gh/inotia00/revanced-patches@dev/patches/src/main/resources/music/actionbar/assets/animated_like_icon_dark_v4.json";
    private static final String LOTTIE_ANIMATION_JSON_LEGACY_ICON_ORIGINAL_URL =
            "http://www.gstatic.com/youtube/img/lottie/animated_like_icon/animated_like_icon_dark_v4.json";
    private static final String LOTTIE_ANIMATION_JSON_EXPERIMENTAL_ICON_PREFIX =
            "https://www.gstatic.com/youtube/img/lottie/custom_animated_like_icon/animated_like_music_dark";
    private static final String ELEMENTS_SENDER_VIEW =
            "com.google.android.libraries.youtube.rendering.elements.sender_view";
    private static final int IGNORE_DOUBLE_CLICK_DURATION_MS = 1000;
    private static volatile long lastMainPlayerDownloadTime;
    private static String downloadButtonLabel = "";

    @NonNull
    private static String buttonType = "";

    @Export
    public static boolean changeActionBarPosition(boolean original) {
        return SETTINGS_INITIALIZED
                ? CHANGE_ACTION_BAR_POSITION
                : original;
    }

    public static boolean hideActionBarLabel() {
        return HIDE_ACTION_BUTTON_LABEL;
    }

    public static boolean hideActionButton() {
        for (ActionButton actionButton : ActionButton.values())
            if (actionButton.enabled && actionButton.name.equals(buttonType))
                return true;

        return false;
    }

    @Export
    public static void hideLikeDislikeButton(View view) {
        hideViewUnderCondition(
                HIDE_ACTION_BUTTON_LIKE_DISLIKE,
                view
        );
        hideViewBy0dpUnderCondition(
                HIDE_ACTION_BUTTON_LIKE_DISLIKE,
                view
        );
    }

    @Export
    public static String replaceLikeButton(String original) {
        if (REPLACE_ACTION_BUTTON_LIKE &&
                StringUtils.startsWith(original, LOTTIE_ANIMATION_JSON_EXPERIMENTAL_ICON_PREFIX)) {
            return REPLACE_ACTION_BUTTON_LIKE_TYPE
                    ? LOTTIE_ANIMATION_JSON_LEGACY_ICON_ORIGINAL_URL
                    : LOTTIE_ANIMATION_JSON_LEGACY_ICON_RESIZED_URL;
        }

        return original;
    }

    @Export(name = "inAppDownloadButtonOnClickView")
    public static void inAppDownloadButtonOnClick(View view) {
        if (!DownloadsPatch.isEnabled() && (EXTERNAL_DOWNLOADER_ACTION_BUTTON || MiscellaneousSettings.inAppDownloads.getValue()) &&
                buttonType.equals(ActionButton.DOWNLOAD.name)) {
            view.setOnClickListener(imageView -> VideoUtils.launchExternalDownloader());
        }
    }

    /**
     * The label is the localized download text litho gave us, so no hard coded language is needed.
     */
    private static boolean isPlayerDownloadButton(@Nullable Map<Object, Object> map) {
        if (map == null || downloadButtonLabel.isEmpty()
                || !(map.get(ELEMENTS_SENDER_VIEW) instanceof ViewGroup senderViewGroup)) {
            return false;
        }
        CharSequence description = senderViewGroup.getContentDescription();
        if (description == null || description.length() == 0) return false;

        String value = description.toString().toLowerCase(Locale.ROOT);
        String label = downloadButtonLabel.toLowerCase(Locale.ROOT);
        if (!value.contains(label) && !label.contains(value)) return false;

        int actionBarId = ResourceUtils.getIdIdentifier("video_action_bar");
        View view = senderViewGroup;
        while (view.getParent() instanceof View parent) {
            if (parent.getId() == actionBarId) return true;
            view = parent;
        }
        return false;
    }

    @Export
    public static boolean inAppDownloadButtonOnClick(@Nullable Map<Object, Object> map) {
        try {
            if (FlyoutPatch.isViewInsideDialog(map == null ? null : map.get(ELEMENTS_SENDER_VIEW))
                    || !isPlayerDownloadButton(map)) return false;
            if (!(EXTERNAL_DOWNLOADER_ACTION_BUTTON || MiscellaneousSettings.inAppDownloads.getValue())) {
                FlyoutPatch.onStockPlayerDownload();
                return false;
            }
            String videoId = VideoInformation.getVideoId();
            if (videoId.isEmpty()) return false;
            return playerDownloadOnClick(videoId);
        } catch (Exception ex) {
            Logger.printException(() -> "inAppDownloadButtonOnClick failed", ex);
        }
        return false;
    }

    /**
     * Injection point. Uses the song ID resolved by YouTube Music for the tapped download action.
     */
    @Export
    public static boolean offlineVideoEndpointOnClick(String videoId) {
        return FlyoutPatch.offlineVideoEndpointOnClick(videoId);
    }

    private static boolean playerDownloadOnClick(String videoId) {
        try {
            if (!(EXTERNAL_DOWNLOADER_ACTION_BUTTON || MiscellaneousSettings.inAppDownloads.getValue())) {
                return false;
            }
            long now = System.currentTimeMillis();
            if (now - lastMainPlayerDownloadTime < IGNORE_DOUBLE_CLICK_DURATION_MS) return true;
            lastMainPlayerDownloadTime = now;
            Utils.runOnMainThreadNowOrLater(() -> VideoUtils.launchExternalDownloader(videoId));
            return true;
        } catch (Exception ex) {
            Logger.printException(() -> "offlineVideoEndpointOnClick failure", ex);
            return false;
        }
    }

    @Export
    public static CharSequence onLithoTextLoaded(@NonNull Object conversionContext,
                                                 @NonNull CharSequence original) {
        if ((EXTERNAL_DOWNLOADER_ACTION_BUTTON || MiscellaneousSettings.inAppDownloads.getValue()) &&
                downloadButtonLabel.isEmpty() &&
                conversionContext.toString().contains("music_download_button.")) {
            downloadButtonLabel = original.toString();
            Logger.printDebug(() -> "set download button label: " + original);
        }

        return original;
    }

    public static String getDownloadButtonLabel() {
        return downloadButtonLabel;
    }

    @Export
    public static void setButtonType(@NonNull Object obj) {
        final String buttonType = obj.toString();

        for (ActionButton actionButton : ActionButton.values())
            if (buttonType.contains(actionButton.identifier))
                setButtonType(actionButton.name);
    }

    public static void setButtonType(@NonNull String newButtonType) {
        buttonType = newButtonType;
    }

    @Export
    public static void setButtonTypeDownload(int type) {
        if (type != 0)
            return;

        setButtonType(ActionButton.DOWNLOAD.name);
    }

    private enum ActionButton {
        ADD_TO_PLAYLIST("ACTION_BUTTON_ADD_TO_PLAYLIST", "69487224", ActionBarSettings.hideActionButtonAddToPlaylist.getValue()),
        COMMENT_DISABLED("ACTION_BUTTON_COMMENT", "76623563", ActionBarSettings.hideActionButtonComment.getValue()),
        COMMENT_ENABLED("ACTION_BUTTON_COMMENT", "138681778", ActionBarSettings.hideActionButtonComment.getValue()),
        DOWNLOAD("ACTION_BUTTON_DOWNLOAD", "73080600", ActionBarSettings.hideActionButtonDownload.getValue()),
        RADIO("ACTION_BUTTON_RADIO", "48687757", ActionBarSettings.hideActionButtonRadio.getValue()),
        SHARE("ACTION_BUTTON_SHARE", "90650344", ActionBarSettings.hideActionButtonShare.getValue());

        private final String name;
        private final String identifier;
        private final boolean enabled;

        ActionButton(String name, String identifier, boolean enabled) {
            this.name = name;
            this.identifier = identifier;
            this.enabled = enabled;
        }
    }
}
