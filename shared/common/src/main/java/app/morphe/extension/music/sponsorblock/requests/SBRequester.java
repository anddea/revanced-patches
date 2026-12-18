package app.morphe.extension.music.sponsorblock.requests;

import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.music.settings.SbSettings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import app.morphe.extension.music.sponsorblock.SponsorBlockSettings;
import app.morphe.extension.music.sponsorblock.objects.SegmentCategory;
import app.morphe.extension.music.sponsorblock.objects.SponsorSegment;
import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.requests.Route;
import app.morphe.extension.shared.sponsorblock.requests.SBRoutes;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

public class SBRequester {
    /**
     * TCP timeout
     */
    private static final int TIMEOUT_TCP_DEFAULT_MILLISECONDS = 7000;

    /**
     * HTTP response timeout
     */
    private static final int TIMEOUT_HTTP_DEFAULT_MILLISECONDS = 10000;

    /**
     * Response code of a successful API call
     */
    private static final int HTTP_STATUS_CODE_SUCCESS = 200;

    private SBRequester() {
    }

    private static void handleConnectionError(@NonNull String toastMessage, @Nullable Exception ex) {
        if (SbSettings.sbToastOnConnectionError.getValue()) {
            Utils.showToastShort(toastMessage);
        }
        if (ex != null) {
            Logger.printInfo(() -> toastMessage, ex);
        }
    }

    @NonNull
    public static SponsorSegment[] getSegments(@NonNull String videoId) {
        Utils.verifyOffMainThread();
        List<SponsorSegment> segments = new ArrayList<>();
        try {
            HttpURLConnection connection = getConnectionFromRoute(SBRoutes.GET_SEGMENTS, videoId, SegmentCategory.sponsorBlockAPIFetchCategories);
            final int responseCode = connection.getResponseCode();

            if (responseCode == HTTP_STATUS_CODE_SUCCESS) {
                JSONArray responseArray = Requester.parseJSONArray(connection);
                final long minSegmentDuration = 0;
                for (int i = 0, length = responseArray.length(); i < length; i++) {
                    JSONObject obj = (JSONObject) responseArray.get(i);
                    JSONArray segment = obj.getJSONArray("segment");
                    final long start = (long) (segment.getDouble(0) * 1000);
                    final long end = (long) (segment.getDouble(1) * 1000);

                    String uuid = obj.getString("UUID");
                    final boolean locked = obj.getInt("locked") == 1;
                    String categoryKey = obj.getString("category");
                    SegmentCategory category = SegmentCategory.byCategoryKey(categoryKey);
                    if (category == null) {
                        Logger.printException(() -> "Received unknown category: " + categoryKey); // should never happen
                    } else if ((end - start) >= minSegmentDuration) {
                        segments.add(new SponsorSegment(category, uuid, start, end, locked));
                    }
                }
                Logger.printDebug(() -> {
                    StringBuilder builder = new StringBuilder("Downloaded segments:");
                    for (SponsorSegment segment : segments) {
                        builder.append('\n').append(segment);
                    }
                    return builder.toString();
                });
                runVipCheckInBackgroundIfNeeded();
            } else if (responseCode == 404) {
                // no segments are found.  a normal response
                Logger.printDebug(() -> "No segments found for video: " + videoId);
            } else {
                handleConnectionError(MusicSettingsStrings.INSTANCE.revancedSbSponsorblockConnectionFailureStatus(responseCode), null);
                connection.disconnect(); // something went wrong, might as well disconnect
            }
        } catch (SocketTimeoutException ex) {
            handleConnectionError(MusicSettingsStrings.INSTANCE.getRevancedSbSponsorblockConnectionFailureTimeout(), ex);
        } catch (IOException ex) {
            handleConnectionError(MusicSettingsStrings.INSTANCE.getRevancedSbSponsorblockConnectionFailureGeneric(), ex);
        } catch (Exception ex) {
            // Should never happen
            Logger.printException(() -> "getSegments failure", ex);
        }

        return segments.toArray(new SponsorSegment[0]);
    }

    public static void runVipCheckInBackgroundIfNeeded() {
        if (!SponsorBlockSettings.userHasSBPrivateId()) {
            return; // User cannot be a VIP. User has never voted, created any segments, or has imported a SB user id.
        }
        long now = System.currentTimeMillis();
        if (now < (SettingValues.longValue(SbSettings.sbLastVipCheck) + TimeUnit.DAYS.toMillis(3))) {
            return;
        }
        Utils.runOnBackgroundThread(() -> {
            try {
                JSONObject json = getJSONObject(SponsorBlockSettings.getSBPrivateUserID());
                boolean vip = json.getBoolean("vip");
                SbSettings.sbUserIsVip.setValue(vip);
                SettingValues.save(SbSettings.sbLastVipCheck, now);
            } catch (IOException ex) {
                Logger.printInfo(() -> "Failed to check VIP (network error)", ex); // info, so no error toast is shown
            } catch (Exception ex) {
                Logger.printException(() -> "Failed to check VIP", ex); // should never happen
            }
        });
    }

    // helpers

    private static HttpURLConnection getConnectionFromRoute(@NonNull Route route, String... params) throws IOException {
        HttpURLConnection connection = Requester.getConnectionFromRoute(SbSettings.sbApiUrl.getValue(), route, params);
        connection.setConnectTimeout(TIMEOUT_TCP_DEFAULT_MILLISECONDS);
        connection.setReadTimeout(TIMEOUT_HTTP_DEFAULT_MILLISECONDS);
        return connection;
    }

    public enum SegmentSubmitAction {
        SKIP("skip"),
        MUTE("mute"),
        FULL_VIDEO("full");

        public final String type;

        SegmentSubmitAction(String type) {
            this.type = type;
        }
    }

    public static boolean submitSegments(String videoId, SegmentCategory category, SegmentSubmitAction action,
                                         long startTime, long endTime, long videoLength) {
        Utils.verifyOffMainThread();

        try {
            Logger.printDebug(() -> "Submitting videoId: " + videoId + " category: " + category
                    + " action: " + action.type + " start: " + startTime + " end: " + endTime
                    + " length: " + videoLength);

            String privateUserID = SponsorBlockSettings.getSBPrivateUserID();
            String start = String.format(java.util.Locale.US, "%.3f", startTime / 1000f);
            String end = String.format(java.util.Locale.US, "%.3f", endTime / 1000f);
            String duration = String.format(java.util.Locale.US, "%.3f", videoLength / 1000f);

            HttpURLConnection connection = getConnectionFromRoute(SBRoutes.SUBMIT_SEGMENTS,
                    privateUserID, videoId, category.keyValue, start, end, duration, action.type,
                    "Morphe/" + Utils.getAppVersionName());
            final int responseCode = connection.getResponseCode();

            if (responseCode == Requester.HTTP_STATUS_CODE_SUCCESS) {
                Utils.showToastLong(MusicSettingsStrings.INSTANCE.getRevancedSbSubmitSucceeded());
                return true;
            }

            String userErrorMessage = switch (responseCode) {
                case Requester.HTTP_STATUS_CODE_CONFLICT -> MusicSettingsStrings.INSTANCE.getRevancedSbSubmitFailedDuplicate();
                case Requester.HTTP_STATUS_CODE_FORBIDDEN -> MusicSettingsStrings.INSTANCE.revancedSbSubmitFailedForbidden(Requester.parseErrorStringAndDisconnect(connection));
                case Requester.HTTP_STATUS_CODE_TOO_MANY_REQUESTS -> MusicSettingsStrings.INSTANCE.getRevancedSbSubmitFailedRateLimit();
                case Requester.HTTP_STATUS_CODE_BAD_REQUEST -> MusicSettingsStrings.INSTANCE.revancedSbSubmitFailedInvalid(Requester.parseErrorStringAndDisconnect(connection));
                default -> MusicSettingsStrings.INSTANCE.revancedSbSubmitFailedUnknownError(responseCode, connection.getResponseMessage());
            };

            Utils.showToastLong(userErrorMessage);
            return responseCode == Requester.HTTP_STATUS_CODE_CONFLICT;
        } catch (SocketTimeoutException ex) {
            Logger.printDebug(() -> "Timeout", ex);
            Utils.showToastLong(MusicSettingsStrings.INSTANCE.getRevancedSbSubmitFailedTimeout());
        } catch (IOException ex) {
            Logger.printDebug(() -> "IOException", ex);
            Utils.showToastLong(MusicSettingsStrings.INSTANCE.revancedSbSubmitFailedUnknownError(0, ex.getMessage()));
        } catch (Exception ex) {
            Logger.printException(() -> "failed to submit segments", ex);
        }
        return false;
    }

    private static JSONObject getJSONObject(String... params) throws IOException, JSONException {
        return Requester.parseJSONObject(getConnectionFromRoute(SBRoutes.IS_USER_VIP, params));
    }
}
