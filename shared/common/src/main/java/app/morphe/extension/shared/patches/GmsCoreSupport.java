/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.shared.patches;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.settings.SharedSettingsStrings;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.settings.BaseAppSettings;
import static app.morphe.extension.shared.utils.Utils.isSDKAbove;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.SearchManager;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.apache.commons.lang3.StringUtils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

import androidx.annotation.Nullable;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.BaseThemeUtils;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.gmscore.PlayServicesProvider;
import app.reseam.runtime.Export;

@SuppressWarnings({"deprecation", "unused"})
public class GmsCoreSupport {
    @Export
    public static AlertDialog.Builder createSignInDialog(Context context) {
        return new AlertDialog.Builder(context, BaseThemeUtils.isDarkModeEnabled()
                ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert) {
            @Override
            public AlertDialog show() {
                AlertDialog dialog = super.show();
                Window window = dialog.getWindow();
                if (window != null) {
                    // Tint the existing drawable to preserve the platform's rounded sheet shape.
                    Drawable background = window.getDecorView().getBackground();
                    if (background != null) {
                        background = background.mutate();
                        background.setTint(BaseThemeUtils.getDialogBackgroundColor());
                        window.setBackgroundDrawable(background);
                    }
                    View decor = window.getDecorView();
                    decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> tintSignInText(decor));
                    tintSignInText(decor);
                }
                return dialog;
            }
        };
    }

    private static void tintSignInText(View view) {
        int foreground = BaseThemeUtils.getAppForegroundColor();
        if (view instanceof TextView) {
            ((TextView) view).setTextColor(foreground);
        }
        if (view instanceof CheckedTextView) {
            ((CheckedTextView) view).setCheckMarkTintList(
                    ColorStateList.valueOf(foreground));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) tintSignInText(group.getChildAt(i));
        }
    }

    private static final String PACKAGE_NAME_YOUTUBE = "com.google.android.youtube";
    private static final String PACKAGE_NAME_YOUTUBE_MUSIC = "com.google.android.apps.youtube.music";

    private static final CastRequestGuard castRequests = new CastRequestGuard();

    @app.reseam.runtime.Export
    public static boolean beginCastRequest(Context context, Object client) {
        if (!castRequests.allow(client, android.os.SystemClock.elapsedRealtime())) return false;
        String controller = PlayServicesProvider.name("com.google.android.gms");
        Intent intent = new Intent(controller + ".cast.service.BIND_CAST_DEVICE_CONTROLLER_SERVICE")
                .setPackage(controller);
        return context.getPackageManager().resolveService(intent, 0) != null;
    }

    @app.reseam.runtime.Export
    public static long castRequestFailed(Object client, long squaredMultiplier) {
        return castRequests.failed(client, squaredMultiplier, PlayServicesProvider.usesGmsCore());
    }

    /** Morphe #5844: make the stock provider follow the existing missing-service branch. */
    @app.reseam.runtime.Export
    public static android.content.pm.ServiceInfo filterCastProvider(android.content.pm.ServiceInfo service) {
        return PlayServicesProvider.usesGmsCore() && service != null && "com.google.android.gms".equals(service.packageName) ? null : service;
    }

    private static final String GMS_CORE_PACKAGE_NAME
            = getGmsCoreVendorGroupId() + ".android.gms";
    private static final Uri GMS_CORE_PROVIDER
            = Uri.parse("content://" + getGmsCoreVendorGroupId() + ".android.gsf.gservices/prefix");
    private static final String GMS_CORE_ORIGINAL_VENDOR_GROUP_ID
            = "com.google";
    private static final String DONT_KILL_MY_APP_LINK
            = "https://dontkillmyapp.com";

    /**
     * Account capabilities of child, supervised and teen accounts, as Base32 of "303-cap", "1242-cap",
     * "1786-cap" and "322-cap". GmsCore allows the capabilities it can not look up, so every account got
     * the defaults of a supervised or teen account, such as the bedtime, break and Shorts feed limit
     * reminders turned on, which are set again for each account that is used for the first time,
     * such as after switching account or clearing the app data.
     * Google Play services denies them for other accounts.
     */
    private static final List<String> SUPERVISED_ACCOUNT_CAPABILITIES = List.of(
            "gmydglldmfya",
            "gezdimrnmnqxa",
            "ge3tqnrnmnqxa",
            "gmzdelldmfya"
    );

    /**
     * Injection point.
     *
     * @return If the account capability check is denied without asking GmsCore.
     */
    @Export
    public static boolean denySupervisedAccountCapability(@Nullable String[] capabilities) {
        if (PlayServicesProvider.usesGmsCore() && capabilities != null) {
            for (String capability : capabilities) {
                if (SUPERVISED_ACCOUNT_CAPABILITIES.contains(capability)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void open(Activity mActivity, String queryOrLink) {
        Intent intent;
        try {
            // Check if queryOrLink is a valid URL.
            new URL(queryOrLink);

            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(queryOrLink));
        } catch (MalformedURLException e) {
            intent = new Intent(Intent.ACTION_WEB_SEARCH);
            intent.putExtra(SearchManager.QUERY, queryOrLink);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mActivity.startActivity(intent);

        // Gracefully exit, otherwise the broken app will continue to run.
        System.exit(0);
    }

    private static void showBatteryOptimizationDialog(Activity context,
                                                      String dialogMessage,
                                                      String positiveButtonText,
                                                      DialogInterface.OnClickListener onPositiveClickListener,
                                                      boolean showNegativeButton) {
        // Use a delay to allow the activity to finish initializing.
        // Otherwise, if device is in dark mode the dialog is shown with wrong color scheme.
        Utils.runOnMainThreadDelayed(() -> {
            if (BaseThemeUtils.isSupportModernDialog) {
                // Create the custom dialog.
                Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                        context,
                        // Title.
                        SharedSettingsStrings.INSTANCE.getGmsCoreDialogTitle(),
                        // Message.
                        dialogMessage,
                        // No EditText.
                        null,
                        // OK button text.
                        positiveButtonText,
                        // OK button action
                        () -> onPositiveClickListener.onClick(null, 0),
                        // onCancelClick: We don't want a "Cancel" button.
                        null,
                        // neutralButtonText
                        showNegativeButton ? SharedSettingsStrings.INSTANCE.getGmsCoreDialogDismissText() : null,
                        // onNeutralClick
                        showNegativeButton ? () -> BaseAppSettings.gmsShowDialog.setValue(false) : null,

                        // Dismiss dialog when onNeutralClick.
                        true
                );

                Dialog dialog = dialogPair.first;

                // Do not set cancelable to false, to allow using back button to skip the action,
                // just in case the battery change can never be satisfied.
                dialog.setCancelable(true);

                // Show the dialog
                Utils.showDialog(context, dialog);
            } else {
                AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(context)
                        .setIconAttribute(android.R.attr.alertDialogIcon)
                        .setTitle(SharedSettingsStrings.INSTANCE.getGmsCoreDialogTitle())
                        .setMessage(dialogMessage)
                        .setPositiveButton(positiveButtonText, onPositiveClickListener);

                if (showNegativeButton) {
                    dialogBuilder.setNegativeButton(SharedSettingsStrings.INSTANCE.getGmsCoreDialogDismissText(), (dialog, which) -> BaseAppSettings.gmsShowDialog.setValue(false));
                }

                dialogBuilder.setCancelable(true);
                dialogBuilder.show();
            }
        }, 100);
    }

    /**
     * Injection point.
     */
    @Export
    public static void checkGmsCore(Activity mActivity) {
        try {
            // The user is using LineageOS for microG and the original GmsCore.
            // GmsCore is a system app, so no check is required.
            if (GMS_CORE_ORIGINAL_VENDOR_GROUP_ID.equals(getGmsCoreVendorGroupId())) {
                return;
            }
            // Verify the user has not included GmsCore for a root installation.
            // GmsCore Support changes the package name, but with a mounted installation
            // all manifest changes are ignored and the original package name is used.
            if (StringUtils.equalsAny(mActivity.getPackageName(), PACKAGE_NAME_YOUTUBE, PACKAGE_NAME_YOUTUBE_MUSIC)) {
                Logger.printInfo(() -> "App is mounted with root, but GmsCore patch was included");
                // Cannot use localize text here, since the app will load
                // resources from the unpatched app and all patch strings are missing.
                Utils.showToastLong("The 'GmsCore support' patch breaks mount installations");

                // Do not exit. If the app exits before launch completes (and without
                // opening another activity), then on some devices such as Pixel phone Android 10
                // no toast will be shown and the app will continually be relaunched
                // with the appearance of a hung app.
                return;
            }

            // Verify GmsCore is installed.
            try {
                PackageManager manager = mActivity.getPackageManager();
                manager.getPackageInfo(GMS_CORE_PACKAGE_NAME, PackageManager.GET_ACTIVITIES);
            } catch (PackageManager.NameNotFoundException exception) {
                Logger.printInfo(() -> "GmsCore was not found");
                // Cannot show a dialog and must show a toast,
                // because on some installations the app crashes before a dialog can be displayed.
                Utils.showToastLong(SharedSettingsStrings.INSTANCE.getGmsCoreToastNotInstalledMessage());
                open(mActivity, getGmsCoreDownload());
                return;
            }

            if (contentProviderClientUnAvailable(mActivity)) {
                Logger.printInfo(() -> "GmsCore is not running in the background");

                showBatteryOptimizationDialog(mActivity,
                        AppCheckPatch.IS_YOUTUBE_MUSIC
                                ? MusicSettingsStrings.INSTANCE.getGmsCoreDialogNotWhitelistedNotAllowedInBackgroundMessage()
                                : YouTubeSettingsStrings.INSTANCE.getGmsCoreDialogNotWhitelistedNotAllowedInBackgroundMessage(),
                        SharedSettingsStrings.INSTANCE.getGmsCoreDialogOpenWebsiteText(),
                        (dialog, id) -> open(mActivity, DONT_KILL_MY_APP_LINK),
                        false);
                return;
            }

            // Check if GmsCore is whitelisted from battery optimizations.
            if (isAndroidAutomotive(mActivity)) {
                // Ignore Android Automotive devices (Google built-in),
                // as there is no way to disable battery optimizations.
                Logger.printDebug(() -> "Device is Android Automotive");
            } else if (batteryOptimizationsEnabled(mActivity)) {
                Logger.printInfo(() -> "GmsCore is not whitelisted from battery optimizations");
                if (BaseAppSettings.gmsShowDialog.getValue()) {
                    showBatteryOptimizationDialog(mActivity,
                            SharedSettingsStrings.INSTANCE.getGmsCoreDialogNotWhitelistedUsingBatteryOptimizationsMessage(),
                            SharedSettingsStrings.INSTANCE.getGmsCoreDialogContinueText(),
                            (dialog, id) -> openGmsCoreDisableBatteryOptimizationsIntent(mActivity),
                            true);
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "checkGmsCore failure", ex);
        }
    }

    /**
     * @return If GmsCore is not running in the background.
     */
    @SuppressWarnings("deprecation")
    private static boolean contentProviderClientUnAvailable(Context context) {
        // Check if GmsCore is running in the background.
        // Do this check before the battery optimization check.
        if (isSDKAbove(24)) {
            try (ContentProviderClient client = context.getContentResolver().acquireContentProviderClient(GMS_CORE_PROVIDER)) {
                return client == null;
            }
        } else {
            ContentProviderClient client = null;
            try {
                //noinspection resource
                client = context.getContentResolver()
                        .acquireContentProviderClient(GMS_CORE_PROVIDER);
                return client == null;
            } finally {
                if (client != null) client.release();
            }
        }
    }

    @SuppressLint("BatteryLife") // Permission is part of GmsCore
    private static void openGmsCoreDisableBatteryOptimizationsIntent(Activity mActivity) {
        if (!isSDKAbove(23)) return;
        Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        intent.setData(Uri.fromParts("package", GMS_CORE_PACKAGE_NAME, null));
        mActivity.startActivityForResult(intent, 0);
    }

    /**
     * @return If GmsCore is not whitelisted from battery optimizations.
     */
    private static boolean batteryOptimizationsEnabled(Context context) {
        if (isSDKAbove(23) && context.getSystemService(Context.POWER_SERVICE) instanceof PowerManager powerManager) {
            return !powerManager.isIgnoringBatteryOptimizations(GMS_CORE_PACKAGE_NAME);
        }
        return false;
    }

    private static boolean isAndroidAutomotive(Context context) {
        return context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE);
    }

    private static String getGmsCoreDownload() {
        final String vendorGroupId = getGmsCoreVendorGroupId();
        return switch (vendorGroupId) {
            case "app.revanced" -> "https://github.com/revanced/gmscore/releases/latest";
            case "com.mgoogle" -> "https://github.com/inotia00/VancedMicroG/releases/latest";
            case "app.reseam" -> "https://reseam.app/download/#gmscore";
            default -> vendorGroupId + ".android.gms";
        };
    }

    @Export
    public static void openGmsCoreSettings(Context context) {
        context.startActivity(new Intent().setClassName(GMS_CORE_PACKAGE_NAME, "org.microg.gms.ui.SettingsActivity"));
    }

    // Modified by a patch. Do not touch.
    @Export
    private static String getGmsCoreVendorGroupId() {
        return "app.revanced";
    }
}
