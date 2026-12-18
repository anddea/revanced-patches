package app.morphe.extension.shared.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.settings.SharedSettingsStrings;
import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import static app.morphe.extension.shared.oauth2.requests.OAuth2Requester.isActivationCodeDataAvailable;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import app.morphe.extension.shared.oauth2.object.AccessTokenData;
import app.morphe.extension.shared.oauth2.object.ActivationCodeData;
import app.morphe.extension.shared.oauth2.requests.OAuth2Requester;
import app.morphe.extension.shared.patches.AppCheckPatch;
import app.morphe.extension.shared.patches.spoof.SpoofStreamingDataPatch;
import app.morphe.extension.shared.ui.BulletPoints;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.Export;

public final class OAuth2SignInDialog {

    private final Context context;

    private OAuth2SignInDialog(Context context) {
        this.context = context;
    }

    @Export
    public static boolean isEnabled() {
        return YouTubeSharedSettings.spoofVideoStreams.getValue()
                && SpoofStreamingDataPatch.getSelectedClientType().supportsOAuth2;
    }

    /**
     * Whether the user is signed in, as the row's summary.
     */
    @Export
    public static String summary() {
        if (!isEnabled()) return SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrAboutSummaryDisabled();
        return YouTubeSharedSettings.oauth2RefreshToken.getValue().isEmpty()
                ? SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrAboutSummary()
                : signedInSummary();
    }

    private static String signedInSummary() {
        return AppCheckPatch.IS_YOUTUBE_MUSIC
                ? MusicSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrAboutSummarySignedIn()
                : YouTubeSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrAboutSummarySignedIn();
    }

    @Export
    public static void show(Context context) {
        new OAuth2SignInDialog(context).showDialog();
    }

    /**
     * How many times to try to get a refresh token after the user returns to the app.
     */
    private static final int GET_REFRESH_TOKENS_MAX_ATTEMPTS = 5;

    /**
     * Interval of fetched {@link ActivationCodeData#interval}.
     */
    private int getTokenIntervalCheckMilliseconds;

    /**
     * How many get token attempts are left. Used to prevent re-trying if the user abandons
     * the website sign-in process.
     */
    private int getTokenAttemptsLeft;

    /**
     * The last time token auth was checked. Required to prevent "too_fast" errors
     * if re-checking too quickly.
     */
    private long lastGetTokenAttemptTime;

    /**
     * If a get token attempt is scheduled for the future.
     */
    private boolean getTokenAttemptScheduled;

    /**
     * Callback when the app is resumed. Used to automatically finish the client side sign in process.
     */
    private final Application.ActivityLifecycleCallbacks ACTIVITY_LIFECYCLE_CALLBACKS
            = new Application.ActivityLifecycleCallbacks() {

        public void onActivityResumed(@NonNull Activity activity) {
            // Check for auth approval when the app resumes.
            // This could be done in the background on a timer, but the Google update interval is
            // usually 5 seconds which means if the user returns to the app there could be up to 5-second
            // delay before showing the success dialog.
            //
            // Instead, check when the app resumes with some logic to wait a few seconds if the
            // user is changing back and forth before auth is approved.
            Logger.printDebug(() -> "onActivityResumed");
            if (isActivationCodeDataAvailable()) {
                if (getTokenAttemptScheduled) {
                    return;
                }

                final long now = System.currentTimeMillis();
                if (System.currentTimeMillis() > (lastGetTokenAttemptTime + getTokenIntervalCheckMilliseconds)) {
                    lastGetTokenAttemptTime = now;
                    getRefreshToken();
                } else {
                    getTokenAttemptScheduled = true;
                    // Too soon to check again. Schedule a check in the future.
                    final long delayMillis = getTokenIntervalCheckMilliseconds - (now - lastGetTokenAttemptTime);
                    Logger.printDebug(() -> "Scheduling get token check in: " + delayMillis + "ms");
                    Utils.runOnMainThreadDelayed(() -> {
                        lastGetTokenAttemptTime = System.currentTimeMillis();
                        getTokenAttemptScheduled = false;
                        getRefreshToken();
                    }, delayMillis);
                }
            }
        }

        public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) {}
        public void onActivityStarted(@NonNull Activity a) {}
        public void onActivityPaused(@NonNull Activity a) {}
        public void onActivityStopped(@NonNull Activity a) {}
        public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) {}
        public void onActivityDestroyed(@NonNull Activity a) {}
    };

    private void registerApplicationOnResumeCallback() {
        ((Application) context.getApplicationContext()).registerActivityLifecycleCallbacks(
                ACTIVITY_LIFECYCLE_CALLBACKS
        );
    }

    private void unregisterApplicationOnResumeCallback() {
        ((Application) context.getApplicationContext()).unregisterActivityLifecycleCallbacks(
                ACTIVITY_LIFECYCLE_CALLBACKS
        );
    }

    private boolean isRefreshTokenSaved() {
        return !YouTubeSharedSettings.oauth2RefreshToken.getValue().isEmpty();
    }

    private void showDialog() {
        String title;
        String message;
        String okButtonText;
        Runnable okButtonRunnable;

        if (isRefreshTokenSaved()) {
            title = signedInSummary();
            message = SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrSuccessDialogMessage();
            okButtonText = SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrDialogReset();
            okButtonRunnable = () -> {
                OAuth2Requester.revokeToken(YouTubeSharedSettings.oauth2RefreshToken.getValue());
                // Don't wait for revoke to finish and clear the token now so UI is up to date.
                YouTubeSharedSettings.oauth2RefreshToken.reset();
            };
        } else {
            title = SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrDialogTitle();
            message = SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrDialogNotSignedInMessage();
            okButtonText = SharedSettingsStrings.INSTANCE.getGmsCoreDialogContinueText();
            okButtonRunnable = this::showActivationCodeDialog;
        }

        CustomDialog.create(
                context,
                // Title.
                title,
                // Message.
                BulletPoints.format(message),
                // No EditText.
                null,
                // OK button text.
                okButtonText,
                // OK button action.
                okButtonRunnable,
                // Cancel button action.
                () -> {

                },
                // Neutral button text.
                null,
                // Neutral button action.
                null,
                // Dismiss dialog when onNeutralClick.
                true
        ).first.show();
    }

    private void showActivationCodeDialog() {
        getTokenAttemptsLeft = GET_REFRESH_TOKENS_MAX_ATTEMPTS;

        Utils.runOnBackgroundThread(() -> {
            ActivationCodeData activationCodeData = OAuth2Requester.getActivationCodeData();
            if (activationCodeData == null) {
                Utils.showToastLong(SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrToastGetActivationCodeFailed());
                return;
            }

            Utils.runOnMainThread(() -> {
                String userCode = activationCodeData.userCode;
                String verificationUrl = activationCodeData.verificationUrl;
                getTokenIntervalCheckMilliseconds = 1000 * activationCodeData.interval;

                CustomDialog.create(
                        context,
                        // Title.
                        SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrActivationCodeDialogTitle(),
                        // Message.
                        SharedSettingsStrings.INSTANCE.revancedSpoofVideoStreamsSignInAndroidVrActivationCodeDialogMessage(userCode),
                        // No EditText.
                        null,
                        // OK button text.
                        SharedSettingsStrings.INSTANCE.getGmsCoreDialogOpenWebsiteText(),
                        // OK button action.
                        () -> openInBrowser(context, userCode, verificationUrl),
                        // Cancel button action (dismiss only).
                        null,
                        // Neutral button text.
                        null,
                        // Neutral button action.
                        null,
                        // Dismiss dialog when onNeutralClick.
                        false
                ).first.show();
            });
        });
    }

    private void getRefreshToken() {
        final boolean reachedMaxGetTokenAttempts = --getTokenAttemptsLeft <= 0;
        if (reachedMaxGetTokenAttempts) {
            unregisterApplicationOnResumeCallback();
        }

        Utils.runOnBackgroundThread(() -> {
            AccessTokenData accessTokenData = OAuth2Requester.getRefreshTokenData(reachedMaxGetTokenAttempts);

            Utils.runOnMainThread(() -> {
                if (accessTokenData == null) {
                    Logger.printDebug(() -> "No refresh token found");
                    if (reachedMaxGetTokenAttempts) {
                        Utils.showToastLong(SharedSettingsStrings.INSTANCE.getRevancedSpoofStreamingDataSignInAndroidVrToastFailed());
                    }
                    return;
                }
                String refreshToken = accessTokenData.refreshToken;
                if (!Utils.isNotEmpty(refreshToken)) {
                    Logger.printException(() -> "No refresh token found");
                    return;
                }

                unregisterApplicationOnResumeCallback();

                YouTubeSharedSettings.oauth2RefreshToken.setValue(refreshToken);
                OAuth2Requester.setAuthorization(accessTokenData);

                CustomDialog.create(
                        context,
                        // Title.
                        SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrSuccessDialogTitle(),
                        // Message.
                        BulletPoints.format(
                                SharedSettingsStrings.INSTANCE.getRevancedSpoofVideoStreamsSignInAndroidVrSuccessDialogMessage()
                        ),
                        // No EditText.
                        null,
                        // OK button text.
                        null,
                        // OK button action.
                        () -> {
                        },
                        // Cancel button action.
                        null,
                        // Neutral button text.
                        null,
                        // Neutral button action.
                        null,
                        // Dismiss dialog when onNeutralClick.
                        true
                ).first.show();
            });
        });
    }

    // Check in-app browser availability.
    @Nullable
    private String getDefaultCustomTabsBrowser(Context context) {
        Intent activityIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("http://"));
        Intent serviceIntent = new Intent("android.support.customtabs.action.CustomTabsService");
        PackageManager packageManager = context.getPackageManager();
        ResolveInfo resolveInfo = packageManager.resolveActivity(activityIntent, 0);
        if (resolveInfo != null) {
            String packageName = resolveInfo.activityInfo.packageName;
            serviceIntent.setPackage(packageName);
            if (packageManager.resolveService(serviceIntent, 0) != null) {
                return packageName;
            }
        }

        return null;
    }

    private void openInBrowser(Context context, String userCode, String verificationUrl) {
        // Automatically fetch the auth token after the user returns.
        registerApplicationOnResumeCallback();
        Utils.setClipboard(userCode);
        Intent baseIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(verificationUrl));

        try {
            // Try opening it in the in-app browser first.
            Intent intent = baseIntent.cloneFilter();
            intent.putExtra("android.support.customtabs.extra.SESSION", (Bundle) null);
            intent.putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1);
            String packageName = getDefaultCustomTabsBrowser(context);
            if (packageName != null) {
                intent.setPackage(packageName);
            }
            context.startActivity(intent);
        } catch (Exception ex) {
            // Fallback to legacy method.
            Logger.printDebug(() -> "Could not open in-app browser, using legacy method", ex);
            context.startActivity(baseIntent.cloneFilter());
        }
    }
}
