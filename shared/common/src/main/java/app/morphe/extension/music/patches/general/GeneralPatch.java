/*
 * Copyright (C) 2026 anddea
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

package app.morphe.extension.music.patches.general;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.settings.BaseAppSettings;
import app.reseam.runtime.Export;
import app.reseam.runtime.SettingValue;

import app.morphe.extension.music.settings.GeneralSettings;
import static app.morphe.extension.shared.utils.Utils.hideViewBy0dpUnderCondition;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.apache.commons.lang3.StringUtils;

import app.morphe.extension.music.utils.ExtendedUtils;
import app.morphe.extension.shared.patches.CustomBrandingPatch;
import app.morphe.extension.shared.utils.PackageUtils;
import app.morphe.extension.shared.utils.Utils;

@SuppressWarnings("unused")
public class GeneralPatch {
    private static final boolean SPOOF_APP_VERSION =
            GeneralSettings.spoofAppVersion.getValue();
    private static final String SPOOF_APP_VERSION_TARGET =
            supportedTarget(GeneralSettings.spoofAppVersionTarget);
    private static final boolean SPOOF_APP_VERSION_WATCH_NEXT_ENDPOINT =
            SPOOF_APP_VERSION &&
                    (!ExtendedUtils.IS_8_00_OR_GREATER ||
                            PackageUtils.isVersionToLessThan(SPOOF_APP_VERSION_TARGET, "7.17.00"));
    private static final boolean SPOOF_APP_VERSION_FOR_LYRICS =
            GeneralSettings.spoofAppVersionForLyrics.getValue();
    private static final String SPOOF_APP_VERSION_FOR_LYRICS_TARGET =
            supportedTarget(GeneralSettings.spoofAppVersionForLyricsTarget);
    private static final String APP_VERSION =
            PackageUtils.getAppVersionName();
    private static final boolean SETTINGS_INITIALIZED =
            BaseAppSettings.settingsInitialized.getValue();

    /**
     * Versions older than the default no longer work reliably, so such a target resets to the
     * default, as the RVX settings did when they loaded.
     */
    private static String supportedTarget(SettingValue<String> target) {
        String value = target.getValue();
        if (value.compareTo(target.getDefault()) >= 0) return value;

        Utils.showToastShort(MusicSettingsStrings.INSTANCE.revancedSpoofAppVersionTargetInvalidToast(value));
        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedResetToDefaultToast());
        target.reset();
        return target.getDefault();
    }

    // region [Change header] patch

    @Export
    public static int getHeaderDrawableId(int original) {
        return CustomBrandingPatch.getMusicHeaderDrawableId(original);
    }

    // endregion

    // region [Disable dislike redirection] patch

    @Export
    public static boolean disableDislikeRedirection() {
        return GeneralSettings.disableDislikeRedirection.getValue();
    }

    // endregion

    // region [Enable landscape mode] patch

    /**
     * Overrides form-factor checks only while the current activity is in landscape orientation.
     * Keeping the original result in portrait prevents the landscape layout from changing the
     * vertical player layout and clipping the queue section below it.
     */
    @Export
    public static boolean enableLandScapeMode(boolean original) {
        return original || (GeneralSettings.enableLandscapeMode.getValue() && Utils.isLandscapeOrientation());
    }

    // endregion

    // region [Hide layout components] patch

    @Export
    public static int hideCastButton(int original) {
        return GeneralSettings.hideCastButton.getValue() ? View.GONE : original;
    }

    @Export(name = "hideCastButtonView")
    public static void hideCastButton(View view) {
        hideViewBy0dpUnderCondition(GeneralSettings.hideCastButton.getValue(), view);
    }

    @Export
    public static void hideCategoryBar(View view) {
        hideViewBy0dpUnderCondition(GeneralSettings.hideCategoryBar.getValue(), view);
    }

    @Export
    public static boolean hideFloatingButton() {
        return GeneralSettings.hideFloatingButton.getValue();
    }

    @Export
    public static boolean hideTapToUpdateButton() {
        return GeneralSettings.hideTapToUpdateButton.getValue();
    }

    @Export
    public static boolean hideHistoryButton(boolean original) {
        return !GeneralSettings.hideHistoryButton.getValue() && original;
    }

    @Export
    public static void hideNotificationButton(View view) {
        if (view.getParent() instanceof ViewGroup viewGroup) {
            hideViewBy0dpUnderCondition(GeneralSettings.hideNotificationButton, viewGroup);
        }
    }

    @Export
    public static void hideSearchButton(View view) {
        if (GeneralSettings.hideSearchButton.getValue()) {
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, 0);
            view.setLayoutParams(layoutParams);
        }
    }

    @Export
    public static boolean hideSoundSearchButton() {
        return GeneralSettings.hideSoundSearchButton.getValue();
    }

    @Export(name = "hideSoundSearchButtonFlag")
    public static boolean hideSoundSearchButton(boolean original) {
        return SETTINGS_INITIALIZED
                ? !GeneralSettings.hideSoundSearchButton.getValue()
                : original;
    }

    @Export
    public static void hideVoiceSearchButton(ImageView view, int visibility) {
        final int finalVisibility = GeneralSettings.hideVoiceSearchButton.getValue()
                ? View.GONE
                : visibility;

        view.setVisibility(finalVisibility);
    }

    @Export
    public static void hideTasteBuilder(View view) {
        view.setVisibility(View.GONE);
    }

    // endregion

    // region [Hide overlay filter] patch

    @Export
    public static void disableDimBehind(Window window) {
        if (window != null) {
            // Disable AlertDialog's background dim.
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
    }

    // endregion

    // region [Remove viewer discretion dialog] patch

    /**
     * Injection point.
     * <p>
     * The {@link AlertDialog#getButton(int)} method must be used after {@link AlertDialog#show()} is called.
     * Otherwise {@link AlertDialog#getButton(int)} method will always return null.
     * <a href="https://stackoverflow.com/a/4604145">Reference</a>
     * <p>
     * That's why {@link AlertDialog#show()} is absolutely necessary.
     * Instead, use two tricks to hide Alertdialog.
     * <p>
     * 1. Change the size of AlertDialog to 0.
     * 2. Disable AlertDialog's background dim.
     * <p>
     * This way, AlertDialog will be completely hidden,
     * and {@link AlertDialog#getButton(int)} method can be used without issue.
     */
    @Export
    public static void confirmDialog(final AlertDialog dialog) {
        if (!GeneralSettings.removeViewerDiscretionDialog.getValue()) {
            return;
        }

        // This method is called after AlertDialog#show(),
        // So we need to hide the AlertDialog before pressing the positive button.
        final Window window = dialog.getWindow();
        final Button button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (window != null && button != null) {
            WindowManager.LayoutParams params = window.getAttributes();
            params.height = 0;
            params.width = 0;

            // Change the size of AlertDialog to 0.
            window.setAttributes(params);

            // Disable AlertDialog's background dim.
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

            button.callOnClick();
        }
    }

    // endregion

    // region [Restore old style library shelf] patch

    @Export
    public static String restoreOldStyleLibraryShelf(final String browseId) {
        final boolean oldStyleLibraryShelfEnabled =
                GeneralSettings.restoreOldStyleLibraryShelf.getValue();
        return oldStyleLibraryShelfEnabled && browseId.equals("FEmusic_library_landing")
                ? "FEmusic_liked"
                : browseId;
    }

    // endregion

    // region [Spoof app version] patch

    public static boolean spoofWatchNextEndpointAppVersionEnabled() {
        return SPOOF_APP_VERSION_WATCH_NEXT_ENDPOINT;
    }

    public static String getWatchNextEndpointVersionOverride() {
        return APP_VERSION;
    }

    public static String getVersionOverride(String version) {
        return SPOOF_APP_VERSION
                ? SPOOF_APP_VERSION_TARGET
                : version;
    }

    @Export
    public static String getBrowseVersionOverride(String browseId) {
        if (spoofLyricsAppVersionEnabled(browseId)) {
            return SPOOF_APP_VERSION_FOR_LYRICS_TARGET;
        }
        if (SPOOF_APP_VERSION) {
            return SPOOF_APP_VERSION_TARGET;
        }
        return null;
    }

    private static boolean spoofLyricsAppVersionEnabled(String browseId) {
        return SPOOF_APP_VERSION_FOR_LYRICS &&
                StringUtils.isNotEmpty(browseId) &&
                browseId.startsWith("MPLY"); // lyrics browseId
    }

    @Export
    public static String getLyricsVersionOverride(String browseId) {
        return spoofLyricsAppVersionEnabled(browseId)
                ? SPOOF_APP_VERSION_FOR_LYRICS_TARGET
                : null;
    }

    // endregion

}
