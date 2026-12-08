package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.SharedSettingsStrings;
import app.reseam.runtime.ToggleValue;
import app.morphe.extension.shared.settings.BaseAppSettings;
import static app.morphe.extension.shared.patches.AppCheckPatch.IS_YOUTUBE;
import static app.morphe.extension.shared.utils.Utils.hideViewBy0dpUnderCondition;

import android.app.Dialog;
import android.content.DialogInterface;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import app.morphe.extension.shared.patches.components.ByteArrayFilterGroup;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class FullscreenAdsPatch {
    private static final ToggleValue HIDE_FULLSCREEN_ADS =
            BaseAppSettings.hideFullscreenAds;
    private static final ByteArrayFilterGroup filter =
            new ByteArrayFilterGroup(
                    HIDE_FULLSCREEN_ADS,
                    "_interstitial"
            );

    /**
     * Whether the last built dialog contains an ad
     */
    private static boolean isFullscreenAds = false;

    /**
     * {@link Dialog#dismiss()} can be used after {@link Dialog#show()}
     * When {@link Dialog#show()} is invoked, byte buffer register may not exist
     * (byte buffer register has already been assigned to another value)
     * <p>
     * Therefore, make sure that the dialog contains the ads at the beginning of the Method
     *
     * @param bytes proto buffer array
     */
    @Export
    public static void checkDialog(byte[] bytes) {
        isFullscreenAds = bytes != null &&
                filter.check(bytes).isFiltered();
    }

    /**
     * Called after {@link #checkDialog(byte[])}
     *
     * @param customDialog Custom dialog which bound by litho
     *                     Can be cast as {@link Dialog} or {@link DialogInterface}
     */
    @SuppressWarnings("deprecation")
    @Export
    public static void dismissDialog(Object customDialog) {
        if (isFullscreenAds && customDialog instanceof Dialog dialog) {
            Window window = dialog.getWindow();
            if (window != null) {
                // Set the dialog size to 0 before closing.
                // If the dialog is not resized to 0, it will remain visible for about a second before closing.
                WindowManager.LayoutParams params = window.getAttributes();
                params.height = 0;
                params.width = 0;

                // Change the size of dialog to 0.
                window.setAttributes(params);

                // Disable dialog's background dim.
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

                // Restore window flags.
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED);

                // Restore decorView visibility.
                window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }

            if (IS_YOUTUBE) {
                // Dismiss dialog.
                dialog.dismiss();
            } else {
                // In YouTube Music, the home feed doesn't load when the dialog is closed with [Dialog.dismiss()].
                // Use [Dialog.onBackPressed()] to close the dialog, even with a 0.5-second delay.
                // Casting customDialog to 'android.app.Dialog' and calling [dialog.onBackPressed()] also works with limitations.
                // If the targetSDKVersion is 36+ and the device is running Android 16+, this method will most likely not work.
                //
                // So the 'onBackPressed()' method of the custom dialog class is called.
                // The 'onBackPressed()' method of the customDialog class handles the OnBackInvokedDispatcher.
                Utils.runOnMainThreadDelayed(() -> FullscreenAdsActions.closeDialog(customDialog), 100);
            }

            if (BaseAppSettings.debugToastOnError.getValue()
                    || (!IS_YOUTUBE && BaseAppSettings.debug.getValue())) {
                Utils.showToastShort(SharedSettingsStrings.INSTANCE.getRevancedFullscreenAdsClosedToast());
            }
        }
    }

    /**
     * Injection point.
     * Invoke only in old clients.
     */
    @Export
    public static void hideFullscreenAds(View view) {
        hideViewBy0dpUnderCondition(
                HIDE_FULLSCREEN_ADS,
                view
        );
    }
}
