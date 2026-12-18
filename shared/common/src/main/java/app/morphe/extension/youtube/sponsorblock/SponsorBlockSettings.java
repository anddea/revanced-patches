package app.morphe.extension.youtube.sponsorblock;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.settings.SbSettings;
import app.morphe.extension.shared.settings.SettingValues;

import android.app.Dialog;
import android.content.Context;
import android.util.Pair;
import android.util.Patterns;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.UUID;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.sponsorblock.objects.CategoryBehaviour;
import app.morphe.extension.youtube.sponsorblock.objects.SegmentCategory;
import app.reseam.runtime.Export;

public class SponsorBlockSettings {
    /**
     * Minimum length a SB user id must be, as set by SB API.
     */
    private static final int SB_PRIVATE_USER_ID_MINIMUM_LENGTH = 30;

    public static void importDesktopSettings(@NonNull String json) {
        Utils.verifyOnMainThread();
        try {
            JSONObject settingsJson = new JSONObject(json);
            JSONObject barTypesObject = settingsJson.getJSONObject("barTypes");
            JSONArray categorySelectionsArray = settingsJson.getJSONArray("categorySelections");

            for (SegmentCategory category : SegmentCategory.categoriesWithoutUnsubmitted()) {
                // Clear existing behavior, as browser plugin exports no behavior for ignored categories.
                category.setBehaviour(CategoryBehaviour.IGNORE);
                if (barTypesObject.has(category.keyValue)) {
                    JSONObject categoryObject = barTypesObject.getJSONObject(category.keyValue);
                    // Older ReVanced SB exports lack an opacity value.
                    if (categoryObject.has("color") && categoryObject.has("opacity")) {
                        category.setColorWithOpacity(categoryObject.getString("color"));
                        category.setOpacity((float) categoryObject.getDouble("opacity"));
                    }
                }
            }

            for (int i = 0, length = categorySelectionsArray.length(); i < length; i++) {
                JSONObject categorySelectionObject = categorySelectionsArray.getJSONObject(i);

                String categoryKey = categorySelectionObject.getString("name");
                SegmentCategory category = SegmentCategory.byCategoryKey(categoryKey);
                if (category == null) {
                    continue; // Unsupported category, ignore.
                }

                final int desktopValue = categorySelectionObject.getInt("option");
                CategoryBehaviour behaviour = CategoryBehaviour.byDesktopKeyValue(desktopValue);
                if (behaviour == null) {
                    Utils.showToastLong(categoryKey + " unknown behavior key: " + categoryKey);
                } else if (category == SegmentCategory.HIGHLIGHT && behaviour == CategoryBehaviour.SKIP_AUTOMATICALLY_ONCE) {
                    Utils.showToastLong("Skip-once behavior not allowed for " + category.keyValue);
                    category.setBehaviour(CategoryBehaviour.SKIP_AUTOMATICALLY); // Use closest match.
                } else {
                    category.setBehaviour(behaviour);
                }
            }
            SegmentCategory.updateEnabledCategories();

            if (settingsJson.has("userID")) {
                // User id does not exist if user never voted or created any segments.
                String userID = settingsJson.getString("userID");
                if (isValidSBUserId(userID)) {
                    SbSettings.sbPrivateUserId.setValue(userID);
                }
            }
            SbSettings.sbUserIsVip.setValue(settingsJson.getBoolean("isVip"));
            SbSettings.sbToastOnSkip.setValue(!settingsJson.getBoolean("dontShowNotice"));
            SbSettings.sbTrackSkipCount.setValue(settingsJson.getBoolean("trackViewCount"));
            SbSettings.sbVideoLengthWithoutSegments.setValue(settingsJson.getBoolean("showTimeWithSkips"));

            String serverAddress = settingsJson.getString("serverAddress");
            if (isValidSBServerAddress(serverAddress)) { // Old versions of ReVanced exported wrong url format.
                SbSettings.sbApiUrl.setValue(serverAddress);
            }

            final float minDuration = (float) settingsJson.getDouble("minDuration");
            if (minDuration < 0) {
                throw new IllegalArgumentException("invalid minDuration: " + minDuration);
            }
            SettingValues.save(SbSettings.sbSegmentMinDuration, minDuration);

            if (settingsJson.has("skipCount")) { // Value not exported in old versions of ReVanced.
                int skipCount = settingsJson.getInt("skipCount");
                if (skipCount < 0) {
                    throw new IllegalArgumentException("invalid skipCount: " + skipCount);
                }
                SettingValues.save(SbSettings.sbLocalTimeSavedNumberSegments, skipCount);
            }

            if (settingsJson.has("minutesSaved")) {
                final double minutesSaved = settingsJson.getDouble("minutesSaved");
                if (minutesSaved < 0) {
                    throw new IllegalArgumentException("invalid minutesSaved: " + minutesSaved);
                }
                SettingValues.save(SbSettings.sbLocalTimeSavedMilliseconds, (long) (minutesSaved * 60 * 1000));
            }

            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSbSettingsImportSuccessful());
        } catch (Exception ex) {
            Logger.printInfo(() -> "failed to import settings", ex); // Use info level, as we are showing our own toast.
            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.revancedSbSettingsImportFailed(ex.getMessage()));
        }
    }

    @NonNull
    public static String exportDesktopSettings() {
        Utils.verifyOnMainThread();
        try {
            Logger.printDebug(() -> "Creating SponsorBlock export settings string");
            JSONObject json = new JSONObject();

            JSONObject barTypesObject = new JSONObject(); // Categories' colors.
            JSONArray categorySelectionsArray = new JSONArray(); // Categories' behavior.

            SegmentCategory[] categories = SegmentCategory.categoriesWithoutUnsubmitted();
            for (SegmentCategory category : categories) {
                JSONObject categoryObject = new JSONObject();
                String categoryKey = category.keyValue;
                // SB settings use separate color and opacity.
                categoryObject.put("color", category.getColorStringWithoutOpacity());
                categoryObject.put("opacity", category.getOpacity());
                barTypesObject.put(categoryKey, categoryObject);

                if (category.behaviour != CategoryBehaviour.IGNORE) {
                    JSONObject behaviorObject = new JSONObject();
                    behaviorObject.put("name", categoryKey);
                    behaviorObject.put("option", category.behaviour.desktopKeyValue);
                    categorySelectionsArray.put(behaviorObject);
                }
            }
            if (SponsorBlockSettings.userHasSBPrivateId()) {
                json.put("userID", SbSettings.sbPrivateUserId.getValue());
            }
            json.put("isVip", SbSettings.sbUserIsVip.getValue());
            json.put("serverAddress", SbSettings.sbApiUrl.getValue());
            json.put("dontShowNotice", !SbSettings.sbToastOnSkip.getValue());
            json.put("showTimeWithSkips", SbSettings.sbVideoLengthWithoutSegments.getValue());
            json.put("minDuration", SettingValues.floatValue(SbSettings.sbSegmentMinDuration));
            json.put("trackViewCount", SbSettings.sbTrackSkipCount.getValue());
            json.put("skipCount", SettingValues.intValue(SbSettings.sbLocalTimeSavedNumberSegments));
            json.put("minutesSaved", SettingValues.longValue(SbSettings.sbLocalTimeSavedMilliseconds) / (60f * 1000));

            json.put("categorySelections", categorySelectionsArray);
            json.put("barTypes", barTypesObject);

            return json.toString(2);
        } catch (Exception ex) {
            Logger.printInfo(() -> "failed to export settings", ex); // Use info level, as we are showing our own toast.
            Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.revancedSbSettingsExportFailed(String.valueOf(ex)));
            return "";
        }
    }

    /**
     * Export the categories using flatten json (no embedded dictionaries or arrays).
     */
    private static void showExportWarningIfNeeded(@Nullable Context dialogContext) {
        Utils.verifyOnMainThread();
        initialize();

        // If user has a SponsorBlock user id then show a warning.
        if (dialogContext != null && SponsorBlockSettings.userHasSBPrivateId()
                && !SbSettings.sbHideExportWarning.getValue()) {
            // Create the custom dialog.
            Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                    dialogContext,
                    null, // No title.
                    YouTubeSettingsStrings.INSTANCE.getRevancedSbSettingsRevancedExportUserIdWarning(), // Message.
                    null, // No EditText.
                    null, // OK button text.
                    () -> {
                    }, // OK button action (dismiss only).
                    null, // No cancel button action.
                    YouTubeSettingsStrings.INSTANCE.getRevancedSbSettingsRevancedExportUserIdWarningDismiss(), // Neutral button text.
                    () -> SbSettings.sbHideExportWarning.setValue(true), // Neutral button action.
                    true // Dismiss dialog when onNeutralClick.
            );

            // Set dialog as non-cancelable.
            dialogPair.first.setCancelable(false);

            // Show the dialog.
            dialogPair.first.show();
        }
    }

    @Export
    @Nullable
    public static String userIdProblem(String userId) {
        return isValidSBUserId(userId) ? null : YouTubeSettingsStrings.INSTANCE.getRevancedSbGeneralUuidInvalid();
    }

    @Export
    @Nullable
    public static String serverAddressProblem(String serverAddress) {
        return isValidSBServerAddress(serverAddress) ? null : YouTubeSettingsStrings.INSTANCE.getRevancedSbApiUrlInvalid();
    }

    @Export
    @Nullable
    public static String minDurationProblem(String duration) {
        try {
            Float.parseFloat(duration);
            return null;
        } catch (NumberFormatException ex) {
            return YouTubeSettingsStrings.INSTANCE.getRevancedSbGeneralMinDurationInvalid();
        }
    }

    @Export
    @Nullable
    public static String newSegmentStepProblem(String step) {
        try {
            if (Integer.parseInt(step) != 0) return null;
        } catch (NumberFormatException ignored) {
        }
        return YouTubeSettingsStrings.INSTANCE.getRevancedSbGeneralAdjustingInvalid();
    }

    /** The DeArrow vote dialog's fine time step, which must move forward: a whole number above zero. */
    @Export
    @Nullable
    public static String positiveStepProblem(String step) {
        try {
            if (Integer.parseInt(step) > 0) return null;
        } catch (NumberFormatException ignored) {
        }
        return YouTubeSettingsStrings.INSTANCE.getRevancedSbGeneralAdjustingInvalid();
    }

    public static boolean isValidSBUserId(@NonNull String userId) {
        return !userId.isEmpty() && userId.length() >= SB_PRIVATE_USER_ID_MINIMUM_LENGTH;
    }

    /**
     * A non comprehensive check if a SB api server address is valid.
     */
    public static boolean isValidSBServerAddress(@NonNull String serverAddress) {
        if (!Patterns.WEB_URL.matcher(serverAddress).matches()) {
            return false;
        }
        // Verify url is only the server address and does not contain a path such as: "https://sponsor.ajay.app/api/"
        // Could use Patterns.compile, but this is simpler.
        final int lastDotIndex = serverAddress.lastIndexOf('.');
        return lastDotIndex > 0 && !serverAddress.substring(lastDotIndex).contains("/");
    }

    /**
     * @return if the user has ever voted, created a segment, or imported existing SB settings.
     */
    public static boolean userHasSBPrivateId() {
        return !SbSettings.sbPrivateUserId.getValue().isEmpty();
    }

    /**
     * Use this only if a user id is required (creating segments, voting).
     */
    @NonNull
    public static String getSBPrivateUserID() {
        String uuid = SbSettings.sbPrivateUserId.getValue();
        if (uuid.isEmpty()) {
            uuid = (UUID.randomUUID().toString() +
                    UUID.randomUUID().toString() +
                    UUID.randomUUID().toString())
                    .replace("-", "");
            SbSettings.sbPrivateUserId.setValue(uuid);
        }
        return uuid;
    }

    public static String migrateOldColorString(String colorString, float opacity) {
        if (colorString.length() >= 8) {
            return colorString;
        }

        // Change color string from #RGB to #ARGB using default alpha.
        if (colorString.startsWith("#")) {
            colorString = colorString.substring(1);
        }

        String alphaHex = String.format(Locale.US, "%02X", (int) (opacity * 255));
        String argbColorString = '#' + alphaHex + colorString.substring(0, 6);
        Logger.printDebug(() -> "Migrating old color string with default opacity: " + argbColorString);
        return argbColorString;
    }

    private static boolean initialized;

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        SegmentCategory.updateEnabledCategories();
    }
}
