/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-13.
 * Modified by lavinhoque33, 2026-11-19.
 * Modified by lavinhoque33, 2026-11-30.
 */

package app.morphe.extension.shared.spoof.requests;

import android.text.TextUtils;
import static app.morphe.extension.shared.patches.AppCheckPatch.IS_YOUTUBE;
import app.morphe.extension.youtube.settings.ShortsExperimentalFlagsSettings;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.Locale;

import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.requests.Route;
import app.morphe.extension.shared.spoof.ClientType;
import app.morphe.extension.shared.spoof.MwebSiteSession;
import app.morphe.extension.shared.spoof.SpoofVideoStreamsPatch;
import app.morphe.extension.shared.spoof.js.JavaScriptManager;
import app.morphe.extension.shared.spoof.potoken.PoTokenManager;
import app.morphe.extension.shared.utils.Logger;

public final class PlayerRoutes {

    public static final Route.CompiledRoute GET_CHANNEL_FROM_ID = new Route(
            Route.Method.POST,
            "player" +
                    "?prettyPrint=false" +
                    "&fields=videoDetails.channelId"
    ).compile();

    public static final Route.CompiledRoute GET_PLAYER_STREAMING_DATA = new Route(
            Route.Method.POST,
            "player" +
                    "?fields=responseContext.visitorData,playabilityStatus,streamingData,playerConfig" +
                    "&alt=proto"
    ).compile();

    /**
     * Downloads and Shorts author replacement need video details. Full responses are used
     * because requesting just videoDetails through the fields mask omits them on some clients.
     */
    private static final Route.CompiledRoute GET_PLAYER_STREAMING_DATA_WITH_DETAILS = new Route(
            Route.Method.POST,
            "player?alt=proto"
    ).compile();


    public static final Route.CompiledRoute GET_REEL_STREAMING_DATA = new Route(
            Route.Method.POST,
            "reel/reel_item_watch" +
                    "?fields=responseContext.visitorData,playerResponse.playabilityStatus,playerResponse.streamingData,playerResponse.playerConfig" +
                    "&alt=proto"
    ).compile();

    public static final Route.CompiledRoute SEND_SAVE_VIDEO_TO_WATCH_LATER = new Route(
            Route.Method.POST,
            "browse/edit_playlist" +
                    "?fields=status,playlistEditResults"
    ).compile();

    private static final Route.CompiledRoute GET_REEL_STREAMING_DATA_WITH_DETAILS = new Route(
            Route.Method.POST,
            "reel/reel_item_watch?alt=proto"
    ).compile();

    private static final String YT_API_URL = "https://youtubei.googleapis.com/youtubei/v1/";

    /**
     * InnerTube of the website. The API host ignores the cookies of a web sign in,
     * so a signed in Mobile Web request uses the website host, as the website does.
     */
    private static final String WEB_API_URL = MwebSiteSession.ORIGIN + "/youtubei/v1/";

    private static final int CONNECTION_TIMEOUT_MILLISECONDS = 10 * 1000;

    private PlayerRoutes() {
    }

    static String createInnertubeBody(ClientType clientType, String videoId, String visitorId) {
        return createInnertubeBody(clientType, videoId, visitorId, 0);
    }

    static String createInnertubeBody(ClientType clientType, String videoId, String visitorId,
                                      int webSignatureTimestamp) {
        JSONObject innerTubeBody = new JSONObject();

        try {
            JSONObject context = new JSONObject();

            JSONObject client = new JSONObject();
            final boolean mobileWeb = clientType == ClientType.MWEB;
            client.put("clientName", clientType.clientName);
            client.put("clientVersion", clientType.clientVersion);
            if (visitorId != null && !visitorId.isEmpty()) {
                client.put("visitorData", visitorId);
            }
            if (mobileWeb) {
                client.put("userAgent", clientType.getUserAgent());
            } else if (clientType.deviceModel != null) {
                client.put("deviceMake", clientType.deviceMake);
                client.put("deviceModel", clientType.deviceModel);
                client.put("osName", clientType.osName);
                client.put("osVersion", clientType.osVersion);
                String androidSdkVersion = clientType.androidSdkVersion;
                if (androidSdkVersion != null && !androidSdkVersion.isEmpty()) {
                    client.put("androidSdkVersion", androidSdkVersion);
                }
            }
            String platform = clientType.clientPlatform;
            if (!mobileWeb && platform != null && !platform.isEmpty()) {
                client.put("platform", platform);
            }

            JSONObject user = new JSONObject();
            user.put("lockedSafetyMode", false);
            Locale streamLocale = SpoofVideoStreamsPatch.getLocaleOverride();
            client.put("hl", streamLocale.getLanguage());
            client.put("gl", streamLocale.getCountry());
            context.put("client", client);

            if (!clientType.usePlayerEndpoint) {
                JSONObject playerRequest = new JSONObject();
                playerRequest.put("contentCheckOk", true);
                playerRequest.put("racyCheckOk", true);
                playerRequest.put("videoId", videoId);
                innerTubeBody.put("playerRequest", playerRequest);
                innerTubeBody.put("disablePlayerResponse", false);
            } else {
                innerTubeBody.put("contentCheckOk", true);
                innerTubeBody.put("racyCheckOk", true);
                innerTubeBody.put("videoId", videoId);
                if (clientType == ClientType.SAVE_TO_WATCH_LATER) {
                    innerTubeBody.put("playlistId", "WL");
                    innerTubeBody.put("excludeWatchLater", false);

                    JSONObject action = new JSONObject();
                    action.put("action", "ACTION_ADD_VIDEO");
                    action.put("addedVideoId", videoId);

                    JSONArray actions = new JSONArray();
                    actions.put(action);

                    innerTubeBody.put("actions", actions);
                }
            }

            if (clientType.requireJS || mobileWeb) {
                JSONObject configInfo = new JSONObject();
                configInfo.put("appInstallData", "");
                client.put("configInfo", configInfo);

                context.put("user", user);

                JSONObject contentPlaybackContext = new JSONObject();
                contentPlaybackContext.put(
                        "referer",
                        mobileWeb ? MwebSiteSession.ORIGIN + "/watch?v=" + videoId
                                : String.format("https://www.youtube.com/tv#/watch?v=%s", videoId)
                );
                contentPlaybackContext.put("html5Preference", "HTML5_PREF_WANTS");
                if (mobileWeb) {
                    contentPlaybackContext.put("signatureTimestamp", webSignatureTimestamp);
                } else {
                    Integer signatureTimestamp = JavaScriptManager.getSignatureTimestamp();
                    if (signatureTimestamp != null) {
                        contentPlaybackContext.put("signatureTimestamp", signatureTimestamp);
                    }
                }

                JSONObject devicePlaybackCapabilities = new JSONObject();
                devicePlaybackCapabilities.put("supportsVp9Encoding", true);
                devicePlaybackCapabilities.put("supportXhr", true);

                JSONObject playbackContext = new JSONObject();
                playbackContext.put("contentPlaybackContext", contentPlaybackContext);
                playbackContext.put("devicePlaybackCapabilities", devicePlaybackCapabilities);

                innerTubeBody.put("playbackContext", playbackContext);
            }

            if (clientType.requirePoToken) {
                String poToken = PoTokenManager.getPlayerPoToken(clientType, videoId);
                if (!TextUtils.isEmpty(poToken)) {
                    JSONObject serviceIntegrityDimensions = new JSONObject();
                    serviceIntegrityDimensions.put("poToken", poToken);
                    innerTubeBody.put("serviceIntegrityDimensions", serviceIntegrityDimensions);
                }
            }

            innerTubeBody.put("context", context);
        } catch (JSONException e) {
            Logger.printException(() -> "Failed to create innerTubeBody", e);
        }

        return innerTubeBody.toString();
    }

    static HttpURLConnection getPlayerResponseConnectionFromRoute(ClientType clientType) throws IOException {
        return getPlayerResponseConnectionFromRoute(clientType, false);
    }

    static HttpURLConnection getPlayerResponseConnectionFromRoute(ClientType clientType,
                                                                  boolean includeVideoDetails) throws IOException {
        return getPlayerResponseConnectionFromRoute(clientType, includeVideoDetails, false);
    }

    /**
     * @param webSignIn If the request is made with the cookies of a web sign in.
     */
    static HttpURLConnection getPlayerResponseConnectionFromRoute(ClientType clientType,
                                                                  boolean includeVideoDetails,
                                                                  boolean webSignIn) throws IOException {
        includeVideoDetails |= IS_YOUTUBE && ShortsExperimentalFlagsSettings.replaceChannelHandle.getValue();
        Route.CompiledRoute route;
        if (!clientType.usePlayerEndpoint) {
            route = includeVideoDetails
                    ? GET_REEL_STREAMING_DATA_WITH_DETAILS
                    : GET_REEL_STREAMING_DATA;
        } else {
            route = includeVideoDetails
                    ? GET_PLAYER_STREAMING_DATA_WITH_DETAILS
                    : GET_PLAYER_STREAMING_DATA;
        }
        var connection = Requester.getConnectionFromCompiledRoute(webSignIn ? WEB_API_URL : YT_API_URL, route);

        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("User-Agent", clientType.getUserAgent());
        // Not a typo. "Client-Name" uses the client type id (ported from Morphe).
        connection.setRequestProperty("X-YouTube-Client-Name", String.valueOf(clientType.id));
        connection.setRequestProperty("X-YouTube-Client-Version", clientType.clientVersion);
        if (clientType == ClientType.MWEB) {
            connection.setInstanceFollowRedirects(false);
        }

        connection.setUseCaches(false);
        connection.setDoOutput(true);

        connection.setConnectTimeout(CONNECTION_TIMEOUT_MILLISECONDS);
        connection.setReadTimeout(CONNECTION_TIMEOUT_MILLISECONDS);
        return connection;
    }
}
