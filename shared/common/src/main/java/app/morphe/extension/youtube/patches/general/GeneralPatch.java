/*
 * Copyright (C) 2024-2026 anddea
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

package app.morphe.extension.youtube.patches.general;

import static app.morphe.extension.shared.utils.BaseThemeUtils.getAppForegroundColor;
import static app.morphe.extension.shared.utils.BaseThemeUtils.getDialogBackgroundColor;
import static app.morphe.extension.shared.utils.ResourceUtils.getXmlIdentifier;
import static app.morphe.extension.shared.utils.Utils.getChildView;
import static app.morphe.extension.shared.utils.Utils.hideViewByLayoutParams;
import static app.morphe.extension.shared.utils.Utils.hideViewGroupByMarginLayoutParams;
import static app.morphe.extension.shared.utils.Utils.hideViewUnderCondition;
import static app.morphe.extension.youtube.patches.utils.PatchStatus.ImageSearchButton;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.util.Pair;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.view.ViewGroup.MarginLayoutParams;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.apps.youtube.app.application.Shell_SettingsActivity;
import com.google.protobuf.MessageLite;

import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntSupplier;

import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.requests.Route;
import app.morphe.extension.shared.settings.SettingValues;
import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.PackageUtils;
import app.morphe.extension.shared.utils.ResourceType;
import app.morphe.extension.shared.utils.ResourceUtils;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.innertube.ConfigResponseOuterClass.ConfigResponse;
import app.morphe.extension.youtube.patches.utils.PlaylistPatch;
import app.morphe.extension.youtube.patches.utils.ReturnYouTubeChannelNamePatch;
import app.morphe.extension.youtube.settings.GeneralAccountMenuSettings;
import app.morphe.extension.youtube.settings.GeneralSettings;
import app.morphe.extension.youtube.settings.GeneralToolbarSettings;
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.morphe.extension.youtube.shared.RootView;
import app.morphe.extension.youtube.shared.VideoInformation;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.reseam.runtime.Export;
import app.reseam.runtime.Reseam;

@SuppressWarnings({"deprecation", "unused"})
public class GeneralPatch {

    private static final String OPEN_SEARCH_ACTION = "com.google.android.youtube.action.open.search";
    private static final String YOUTUBE_MAIN_ACTIVITY_CLASS_NAME =
            "com.google.android.apps.youtube.app.watchwhile.MainActivity";
    private static final int SEARCH_INTENT_FLAGS =
            Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP;
    private static final String CHANNEL_BROWSE_ID_PREFIX = "UC";
    private static final int YOUTUBE_VIDEO_ID_LENGTH = 11;
    private static final String CHANNEL_SEARCH_WEBVIEW_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.6099.230 Mobile Safari/537.36";
    private static final String CHANNEL_SEARCH_WEBVIEW_HOST = "m.youtube.com";
    private static final String CHANNEL_SEARCH_WEBVIEW_BRIDGE_SCHEME = "revanced-channel-search";
    private static final String CHANNEL_SEARCH_WEBVIEW_LOG_PREFIX = "revanced-channel-search:";
    private static final String YOUTUBE_VIDEO_SCHEME_URL = "vnd.youtube://";
    private static final String CHANNEL_SEARCH_WEBVIEW_JAVASCRIPT = """
            (function() {
                function openInApp(event) {
                    var target = event.target;
                    while (target && target.tagName !== 'A') {
                        target = target.parentElement;
                    }
                    if (!target || !target.href) { return; }
            
                    var href = target.getAttribute('href') || '';
                    if (href.indexOf('/watch') < 0 && href.indexOf('/shorts/') < 0 && href.indexOf('/playlist') < 0) {
                        return;
                    }
            
                    event.preventDefault();
                    event.stopPropagation();
                    event.stopImmediatePropagation();
                    window.location.href = 'revanced-channel-search://open?url=' + encodeURIComponent(target.href);
                }
            
                function recordResult(result) {
                    if (window.revancedChannelSearchLastFilterResult !== result) {
                        try {
                            console.log('revanced-channel-search:filter-result='
                                    + result + ', url=' + window.location.href);
                        } catch (error) {
                        }
                    }
                    window.revancedChannelSearchLastFilterResult = result;
                    return result;
                }

                function renderUnfiltered(reason) {
                    window.revancedChannelSearchRenderUnfiltered = true;
                    if (window.revancedChannelSearchMissingTabFallback) {
                        window.clearTimeout(window.revancedChannelSearchMissingTabFallback);
                        window.revancedChannelSearchMissingTabFallback = null;
                    }
                    var style = document.getElementById('revanced-channel-search-style');
                    if (style && style.parentElement) {
                        style.parentElement.removeChild(style);
                    }
                    if (window.revancedChannelSearchObserver) {
                        window.revancedChannelSearchObserver.disconnect();
                        window.revancedChannelSearchObserver = null;
                    }
                    return recordResult('unfiltered:' + reason);
                }

                function getSearchTitle() {
                    var searchTab = document.querySelector('yt-tab-shape.ytTabShapeLastTab');
                    if (searchTab) {
                        return searchTab.getAttribute('tab-title');
                    }
                    var activeTab = document.querySelector('yt-tab-shape[aria-selected="true"]');
                    if (activeTab) {
                        return activeTab.getAttribute('tab-title');
                    }
                    return null;
                }

                function trim() {
                    if (window.revancedChannelSearchRenderUnfiltered) {
                        return recordResult('unfiltered:cached');
                    }

                    var searchTitle = getSearchTitle();
                    var search = null;
                    if (searchTitle) {
                        search = document.querySelector('.tab-content[tab-title="' + searchTitle + '"]');
                    }

                    if (!search || !search.parentElement) {
                        if (!window.revancedChannelSearchMissingTabFallback) {
                            window.revancedChannelSearchMissingTabFallback = window.setTimeout(function() {
                                var fallbackTitle = getSearchTitle();
                                var fallbackSearch = fallbackTitle ? document.querySelector('.tab-content[tab-title="' + fallbackTitle + '"]') : null;
                                if (!fallbackSearch) {
                                    renderUnfiltered('missing-search-tab-timeout');
                                }
                            }, 5000);
                        }
                        return recordResult('waiting:missing-search-tab');
                    }

                    if (window.revancedChannelSearchMissingTabFallback) {
                        window.clearTimeout(window.revancedChannelSearchMissingTabFallback);
                        window.revancedChannelSearchMissingTabFallback = null;
                    }

                    var style = document.getElementById('revanced-channel-search-style');
                    if (!style) {
                        style = document.createElement('style');
                        style.id = 'revanced-channel-search-style';
                        var escapedTitle = searchTitle.replace(/'/g, "\\\\'");
                        style.textContent = 'ytm-mobile-topbar-renderer, ytm-pivot-bar-renderer, yt-page-header-renderer, .single-column-browse-results-tab-bar, #player-container-id, ytm-tabs-renderer, ytm-channel-header-renderer, ytm-browse-header-renderer, ytm-app-header, ytm-bottom-sheet-renderer { display: none !important; } html, body, ytm-app, .page-container, ytm-browse, ytm-single-column-browse-results-renderer { margin: 0 !important; padding: 0 !important; } body { overflow: auto !important; } .tab-content:not([tab-title="' + escapedTitle + '"]) { display: none !important; } .tab-content[tab-title="' + escapedTitle + '"] { display: block !important; margin: 0 !important; padding: 0 !important; } ytm-section-list-renderer { margin-top: 0 !important; } ytm-item-section-renderer { border-bottom: 0 !important; }';
                        (document.head || document.documentElement).appendChild(style);
                    }
            
                    Array.prototype.forEach.call(search.parentElement.children, function(child) {
                        if (child !== search) {
                            child.style.display = 'none';
                        }
                    });
                    return recordResult('filtered');
                }
            
                var result = trim();
            
                if (!window.revancedChannelSearchClickBridge) {
                    window.addEventListener('click', openInApp, true);
                    window.addEventListener('auxclick', openInApp, true);
                    document.addEventListener('click', openInApp, true);
                    document.addEventListener('auxclick', openInApp, true);
                    window.revancedChannelSearchClickBridge = true;
                }
            
                if (result.indexOf('unfiltered:') !== 0 && !window.revancedChannelSearchObserver) {
                    window.revancedChannelSearchObserver = new MutationObserver(trim);
                    window.revancedChannelSearchObserver.observe(document.documentElement, { childList: true, subtree: true });
                }

                return result;
            })();
            """;

    private static final String CHANNEL_SEARCH_WEBVIEW_VIDEO_IDS_JAVASCRIPT = """
            (function() {
                function getSearchResults() {
                    var searchTab = document.querySelector('yt-tab-shape.ytTabShapeLastTab');
                    var searchTitle = searchTab ? searchTab.getAttribute('tab-title') : null;
                    if (!searchTitle) {
                        var activeTab = document.querySelector('yt-tab-shape[aria-selected="true"]');
                        searchTitle = activeTab ? activeTab.getAttribute('tab-title') : null;
                    }
                    if (searchTitle) {
                        var tabs = document.querySelectorAll('.tab-content');
                        for (var i = 0; i < tabs.length; i++) {
                            if (tabs[i].getAttribute('tab-title') === searchTitle) {
                                return tabs[i];
                            }
                        }
                    }
                    return document;
                }

                function getVideoId(href) {
                    var watchMatch = href.match(/[?&]v=([^&#]+)/);
                    if (watchMatch) {
                        return watchMatch[1];
                    }
                    var shortsMatch = href.match(/\\/shorts\\/([^/?#]+)/);
                    return shortsMatch ? shortsMatch[1] : null;
                }

                var videoIds = [];
                var seen = {};
                var results = getSearchResults();
                var anchors = results.querySelectorAll(
                        'ytm-compact-video-renderer a[href], '
                        + 'ytm-video-renderer a[href], '
                        + 'ytm-reel-item-renderer a[href]');
                Array.prototype.forEach.call(anchors, function(anchor) {
                    var videoId = getVideoId(anchor.getAttribute('href') || '');
                    if (videoId && videoId.length === 11 && !seen[videoId]) {
                        seen[videoId] = true;
                        videoIds.push(videoId);
                    }
                });
                return videoIds;
            })();
            """;

    private static volatile String lastSearchInChannelQuery = "";
    private static volatile String pendingSearchInChannelVisibleQuery = "";
    private static volatile String pendingSearchInChannelRequestQuery = "";

    // region [Disable layout updates] patch

    private static final String[] REQUEST_HEADER_KEYS = {
            "X-Youtube-Cold-Config-Data",
            "X-Youtube-Cold-Hash-Data",
            "X-Youtube-Hot-Config-Data",
            "X-Youtube-Hot-Hash-Data"
    };
    private static final int CONFIG_CONNECTION_TIMEOUT_MILLISECONDS = 10 * 1000;
    private static final int MAX_MILLISECONDS_TO_WAIT_FOR_CONFIG_FETCH = 20 * 1000;
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String COLD_CONFIG_DATA_HEADER = "X-Youtube-Cold-Config-Data";
    private static final String COLD_HASH_DATA_HEADER = "X-Youtube-Cold-Hash-Data";
    private static final String VISITOR_ID_HEADER = "X-Goog-Visitor-Id";
    private static final String CONFIG_CLIENT_VERSION = ExtendedUtils.IS_21_21_OR_GREATER
            // YT 21.21+ includes an experimental flag that is incompatible with the phone layout.
            ? "21.20.402"
            : PackageUtils.getAppVersionName();
    private static final Route.CompiledRoute GET_CONFIG = new Route(
            Route.Method.POST,
            "config" +
                    "?fields=responseContext.globalConfigGroup.bytesSerializedColdConfigGroup," +
                    "responseContext.globalConfigGroup.coldHashData" +
                    "&alt=proto"
    ).compile();

    private static final boolean DISABLE_LAYOUT_UPDATES =
            GeneralSettings.disableLayoutUpdates.getValue();
    private static final boolean FIX_VIDEO_ACTION_BAR =
            app.morphe.extension.youtube.patches.RestoreOldVideoActionBarPatch.usesClassicLayout();
    private static volatile boolean needFetch = true;

    /**
     * Interface implemented by YouTube's generated config model during patching.
     */
    @Export
    public interface ConfigInfoInterface {
        void patch_setColdConfigData(String coldConfigData);
        void patch_setColdHashData(String coldHashData);
    }

    /**
     * Interface to use obfuscated methods.
     */
    @Export
    public interface RequestInterface {
        // Method is added during patching.
        String patch_getEndpoint();
    }

    /**
     * Field number of the continuation token in the body of 'next' requests.
     * Watch page requests have no continuation. Comment requests do.
     */
    private static final int NEXT_REQUEST_CONTINUATION_FIELD = 8;
    /**
     * Time when the body of a watch page 'next' request was last built, or zero if none is pending.
     * Comment requests also use the 'next' endpoint, and overriding their config
     * prevents newly posted comments from showing until the comment sorting is changed.
     */
    private static volatile long watchNextRequestTime;
    private static final long WATCH_NEXT_REQUEST_TIMEOUT_MILLISECONDS = 10_000;

    private record ConfigGroup(String coldConfigData, String coldHashData) {
    }

    /**
     * @param key   Keys to be added to the header of CronetBuilder.
     * @param value Values to be added to the header of CronetBuilder.
     * @return Empty value if setting is enabled.
     */
    @Export
    public static String disableLayoutUpdates(String key, String value) {
        if (DISABLE_LAYOUT_UPDATES && StringUtils.equalsAny(key, REQUEST_HEADER_KEYS)) {
            Logger.printDebug(() -> "Blocking: " + key);
            return "";
        }

        return value;
    }

    private static void fetchConfigRequest(Map<String, String> requestHeaders) {
        CompletableFuture<ConfigGroup> future = CompletableFuture.supplyAsync(
                () -> sendConfigRequest(requestHeaders)
        );
        try {
            ConfigGroup configGroup = future.get(
                    MAX_MILLISECONDS_TO_WAIT_FOR_CONFIG_FETCH,
                    TimeUnit.MILLISECONDS
            );
            if (configGroup == null) {
                Logger.printInfo(() -> "Received null config");
            } else {
                String coldConfigData = configGroup.coldConfigData;
                String coldHashData = configGroup.coldHashData;
                Logger.printInfo(() -> "Received config length: " + coldConfigData.length()
                        + " hash length: " + coldHashData.length());
                PlayerActionButtonsSettings.innertubeColdConfigData.setValue(coldConfigData);
                PlayerActionButtonsSettings.innertubeColdHashData.setValue(coldHashData);
            }
        } catch (TimeoutException ex) {
            Logger.printInfo(() -> "getConfigGroup timed out", ex);
            future.cancel(true);
        } catch (CancellationException ex) {
            Logger.printInfo(() -> "getConfigGroup was previously cancelled");
        } catch (InterruptedException ex) {
            Logger.printException(() -> "getConfigGroup interrupted", ex);
            future.cancel(true);
            Thread.currentThread().interrupt(); // Restore interrupt status flag.
        } catch (ExecutionException ex) {
            Logger.printException(() -> "getConfigGroup failure", ex);
        }
    }

    private static void handleConfigConnectionError(String toastMessage, Exception ex) {
        Logger.printInfo(() -> toastMessage, ex);
    }

    private static ConfigGroup parseConfigResponse(HttpURLConnection connection) {
        try (InputStream inputStream = connection.getInputStream()) {
            ConfigResponse configResponse = ConfigResponse.parseFrom(inputStream);
            if (!configResponse.hasContext()) {
                Logger.printDebug(() -> "Context is empty");
                return null;
            }

            app.morphe.extension.youtube.innertube.ConfigResponseOuterClass.Context context = configResponse.getContext();
            if (!context.hasGlobalConfigGroup()) {
                Logger.printDebug(() -> "GlobalConfigGroup is empty");
                return null;
            }

            app.morphe.extension.youtube.innertube.ConfigResponseOuterClass.GlobalConfigGroup globalConfigGroup =
                    context.getGlobalConfigGroup();
            String coldHashData = globalConfigGroup.getColdHashData();
            if (StringUtils.isEmpty(coldHashData)) {
                Logger.printDebug(() -> "ColdHashData is empty");
                return null;
            }
            if (!globalConfigGroup.hasRawColdConfigGroup()) {
                Logger.printDebug(() -> "RawColdConfigGroup is empty");
                return null;
            }

            app.morphe.extension.youtube.innertube.ConfigResponseOuterClass.RawColdConfigGroup rawColdConfigGroup =
                    globalConfigGroup.getRawColdConfigGroup();
            String coldConfigData = rawColdConfigGroup.getConfigData();
            if (StringUtils.isEmpty(coldConfigData)) {
                Logger.printDebug(() -> "ConfigData is empty");
                return null;
            }

            return new ConfigGroup(coldConfigData, coldHashData);
        } catch (Exception ex) {
            Logger.printException(() -> "Parse failed", ex);
        }

        return null;
    }

    private static byte[] configRequestBody() {
        try {
            JSONObject client = new JSONObject();
            client.put("clientName", "ANDROID");
            client.put("clientVersion", CONFIG_CLIENT_VERSION);
            client.put("deviceMake", Build.MANUFACTURER);
            client.put("deviceModel", Build.MODEL);
            client.put("osName", "Android");
            client.put("osVersion", Build.VERSION.RELEASE);
            // The modern video action bar is not enabled for unknown cold-config clients.
            client.put("clientFormFactor", "UNKNOWN_FORM_FACTOR");
            client.put("androidSdkVersion", Build.VERSION.SDK_INT);
            client.put("screenWidthPoints", 1280);
            client.put("screenHeightPoints", 720);
            client.put("screenPixelDensity", 4);
            client.put("screenDensityFloat", 4);

            Locale localeDefault = Locale.getDefault();
            client.put("hl", localeDefault.getLanguage());
            client.put("gl", localeDefault.getCountry());

            JSONObject context = new JSONObject();
            context.put("client", client);

            JSONObject innerTubeBody = new JSONObject();
            innerTubeBody.put("context", context);
            return innerTubeBody.toString().getBytes(StandardCharsets.UTF_8);
        } catch (JSONException ex) {
            Logger.printException(() -> "configBody failed", ex);
        }

        return new byte[0];
    }

    private static HttpURLConnection getConfigConnection(Map<String, String> requestHeaders) throws IOException {
        String userAgent = String.format(
                Locale.US,
                "com.google.android.youtube/%s(Linux; U; Android %s; %s; %s Build/%s)",
                CONFIG_CLIENT_VERSION,
                Build.VERSION.RELEASE,
                Locale.getDefault(),
                Build.MODEL,
                Build.ID
        );

        HttpURLConnection connection = Requester.getConnectionFromCompiledRoute(
                "https://youtubei.googleapis.com/youtubei/v1/",
                GET_CONFIG
        );
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("User-Agent", userAgent);
        connection.setRequestProperty("X-YouTube-Client-Name", "3");
        connection.setRequestProperty("X-YouTube-Client-Version", CONFIG_CLIENT_VERSION);
        connection.setRequestProperty("X-GOOG-API-FORMAT-VERSION", "2");
        connection.setUseCaches(false);
        connection.setDoOutput(true);
        connection.setConnectTimeout(CONFIG_CONNECTION_TIMEOUT_MILLISECONDS);
        connection.setReadTimeout(CONFIG_CONNECTION_TIMEOUT_MILLISECONDS);

        if (requestHeaders != null) {
            for (Map.Entry<String, String> entry : requestHeaders.entrySet()) {
                String headerValue = entry.getValue();
                if (headerValue != null && !headerValue.isEmpty()) {
                    connection.setRequestProperty(entry.getKey(), headerValue);
                }
            }
        }

        return connection;
    }

    private static ConfigGroup sendConfigRequest(Map<String, String> requestHeaders) {
        Utils.verifyOffMainThread();

        final long startTime = System.currentTimeMillis();
        Logger.printDebug(() -> "Fetching config request");

        try {
            byte[] requestBody = configRequestBody();
            HttpURLConnection connection = getConfigConnection(requestHeaders);
            connection.setFixedLengthStreamingMode(requestBody.length);
            connection.getOutputStream().write(requestBody);

            int responseCode = connection.getResponseCode();
            if (responseCode == Requester.HTTP_STATUS_CODE_SUCCESS && connection.getContentLength() != 0) {
                return parseConfigResponse(connection);
            }

            handleConfigConnectionError("Config request failed with code: " + responseCode, null);
        } catch (SocketTimeoutException ex) {
            handleConfigConnectionError("Connection timeout", ex);
        } catch (IOException ex) {
            handleConfigConnectionError("Network error", ex);
        } catch (Exception ex) {
            Logger.printException(() -> "sendRequest failed", ex);
        } finally {
            Logger.printDebug(() -> "Fetched config request, took: "
                    + (System.currentTimeMillis() - startTime) + "ms");
        }

        return null;
    }

    private static void fetchConfigRequestIfNeeded(String url, Map<String, String> requestHeaders) {
        if (PlayerActionButtonsSettings.innertubeColdConfigData.getValue().equals(PlayerActionButtonsSettings.innertubeColdConfigData.getDefault())
                || PlayerActionButtonsSettings.innertubeColdHashData.getValue().equals(PlayerActionButtonsSettings.innertubeColdHashData.getDefault())) {
            if (needFetch) {
                if (requestHeaders != null) {
                    String visitorId = requestHeaders.get(VISITOR_ID_HEADER);
                    if (StringUtils.isNotEmpty(visitorId)) {
                        Map<String, String> minHeaders = new HashMap<>();
                        minHeaders.put(VISITOR_ID_HEADER, visitorId);

                        String authorization = requestHeaders.get(AUTHORIZATION_HEADER);
                        if (StringUtils.isNotEmpty(authorization)) {
                            minHeaders.put(AUTHORIZATION_HEADER, authorization);
                        }

                        needFetch = false;
                        fetchConfigRequest(minHeaders);
                    }
                }
            }
        } else {
            needFetch = false;
        }
    }

    /**
     * Overrides the matching cold-config headers on {@code /next} requests.
     */
    @Export(name = "fixVideoActionBarHeaders")
    public static Map<String, String> fixVideoActionBar(
            String url,
            Map<String, String> requestHeaders
    ) {
        if (FIX_VIDEO_ACTION_BAR && url != null) {
            fetchConfigRequestIfNeeded(url, requestHeaders);

            Uri uri = Uri.parse(url);
            String path = uri.getPath();
            if (path != null && path.contains("next") && requestHeaders != null && isWatchNextRequest()) {
                if (requestHeaders.get(COLD_CONFIG_DATA_HEADER) != null) {
                    String coldConfigData = PlayerActionButtonsSettings.innertubeColdConfigData.getValue();
                    if (StringUtils.isNotEmpty(coldConfigData)) {
                        requestHeaders.put(COLD_CONFIG_DATA_HEADER, coldConfigData);
                    }
                }
                if (requestHeaders.get(COLD_HASH_DATA_HEADER) != null) {
                    String coldHashData = PlayerActionButtonsSettings.innertubeColdHashData.getValue();
                    if (StringUtils.isNotEmpty(coldHashData)) {
                        requestHeaders.put(COLD_HASH_DATA_HEADER, coldHashData);
                    }
                }
            }
        }

        return requestHeaders;
    }

    /**
     * Whether a 'next' request is for the watch page, and not for comments.
     */
    private static boolean isWatchNextRequest() {
        final long requestTime = watchNextRequestTime;
        watchNextRequestTime = 0;
        return requestTime != 0
                && System.currentTimeMillis() - requestTime < WATCH_NEXT_REQUEST_TIMEOUT_MILLISECONDS;
    }

    /**
     * Injection point.
     * Called when the body of an InnerTube request is built.
     */
    @Export
    public static void onBuildRequestBody(MessageLite body, RequestInterface request) {
        try {
            if (FIX_VIDEO_ACTION_BAR && body != null && request != null
                    && "next".equals(request.patch_getEndpoint())
                    && !hasTopLevelField(body.toByteArray(), NEXT_REQUEST_CONTINUATION_FIELD)) {
                watchNextRequestTime = System.currentTimeMillis();
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onBuildRequestBody failure", ex);
        }
    }

    /**
     * @return If the serialized protocol buffer message has a top level field with the given number.
     *         If the message cannot be read, true is returned.
     */
    @SuppressWarnings("SameParameterValue")
    private static boolean hasTopLevelField(byte[] message, int fieldNumber) {
        int position = 0;
        final int end = message.length;
        while (position < end) {
            long tag = 0;
            int shift = 0;
            int value;
            do {
                // A varint is at most 10 bytes; a larger shift would wrap (shift & 63) and corrupt the tag.
                if (position >= end || shift >= 64) return true;
                value = message[position++] & 0xFF;
                tag |= (long) (value & 0x7F) << shift;
                shift += 7;
            } while ((value & 0x80) != 0);

            if ((tag >>> 3) == fieldNumber) return true;

            switch ((int) (tag & 0x7)) {
                case 0: // Varint.
                    do {
                        if (position >= end) return true;
                    } while ((message[position++] & 0x80) != 0);
                    break;
                case 1: // 64-bit.
                    // Truncated message: subtracting avoids int overflow and stops position running past the end.
                    if (end - position < 8) return true;
                    position += 8;
                    break;
                case 2: // Length delimited.
                    long length = 0;
                    shift = 0;
                    do {
                        // Same 10-byte varint limit as the tag loop above.
                        if (position >= end || shift >= 64) return true;
                        value = message[position++] & 0xFF;
                        length |= (long) (value & 0x7F) << shift;
                        shift += 7;
                    } while ((value & 0x80) != 0);
                    // A 10-byte varint can set bit 63, making length negative and moving position backwards.
                    if (length < 0 || length > end - position) return true;
                    position += (int) length;
                    break;
                case 5: // 32-bit.
                    // Truncated message: same overflow-safe check as the 64-bit case.
                    if (end - position < 4) return true;
                    position += 4;
                    break;
                default: // Groups (3, 4) and invalid wire types (6, 7): treat as unreadable.
                    return true;
            }
        }
        return false;
    }

    /**
     * Overrides the generated request model before it is serialized.
     */
    @Export(name = "fixVideoActionBarConfig")
    public static void fixVideoActionBar(ConfigInfoInterface configInfo) {
        if (FIX_VIDEO_ACTION_BAR && configInfo != null) {
            String coldConfigData = PlayerActionButtonsSettings.innertubeColdConfigData.getValue();
            if (StringUtils.isNotEmpty(coldConfigData)) {
                configInfo.patch_setColdConfigData(coldConfigData);
            }
            String coldHashData = PlayerActionButtonsSettings.innertubeColdHashData.getValue();
            if (StringUtils.isNotEmpty(coldHashData)) {
                configInfo.patch_setColdHashData(coldHashData);
            }
        }
    }

    /**
     * The tablet cold config restores the old action bar but also forces the legacy related
     * videos overlay. Keep that old overlay path to avoid a broken fullscreen panel.
     */
    @Export
    public static boolean fixRelatedVideoOverlay(boolean original) {
        if (FIX_VIDEO_ACTION_BAR
                && !PlayerActionButtonsSettings.innertubeColdConfigData.getValue().equals(PlayerActionButtonsSettings.innertubeColdConfigData.getDefault())
                && !PlayerActionButtonsSettings.innertubeColdHashData.getValue().equals(PlayerActionButtonsSettings.innertubeColdHashData.getDefault())) {
            return false;
        }

        return original;
    }

    /**
     * Injection point.
     * Turns off a feature flag that interferes with overriding config.
     */
    @Export
    public static boolean useMediaSessionFeatureFlag(boolean original) {
        if (FIX_VIDEO_ACTION_BAR) {
            return false;
        }
        return original;
    }

    // endregion

    // region [Disable sign in to TV popup] patch

    @Export
    public static boolean disableSignInToTvPopup() {
        return GeneralSettings.disableSigninToTvPopup.getValue();
    }

    // endregion

    // region [Enable gradient loading screen] patch

    @Export
    public static boolean enableGradientLoadingScreen() {
        return GeneralSettings.enableGradientLoadingScreen.getValue();
    }

    // endregion

    // region [Hide layout components] patch

    private static String[] accountMenuBlockList;

    private static String[] getAccountMenuBlockList(Context mContext) {
        if (accountMenuBlockList == null) {
            int settingsIdentifier = ResourceUtils.getIdentifier("settings", ResourceType.STRING, mContext);
            if (settingsIdentifier != 0) {
                String settings = mContext.getResources().getString(settingsIdentifier);
                accountMenuBlockList = GeneralAccountMenuSettings.hideAccountMenuFilterStrings.getValue().split("\\n");
                // Some settings should not be hidden.
                accountMenuBlockList = Arrays.stream(accountMenuBlockList)
                        .filter(item -> !Objects.equals(item, settings))
                        .toArray(String[]::new);
            }
        }
        return Objects.requireNonNullElseGet(accountMenuBlockList, () -> GeneralAccountMenuSettings.hideAccountMenuFilterStrings.getValue().split("\\n"));
    }

    /**
     * hide account menu in you tab
     *
     * @param menuTitleCharSequence menu title
     */
    @Export
    public static void hideAccountList(View view, CharSequence menuTitleCharSequence) {
        if (!GeneralAccountMenuSettings.hideAccountMenu.getValue())
            return;
        if (menuTitleCharSequence == null)
            return;
        if (!(view.getParent().getParent().getParent() instanceof ViewGroup viewGroup))
            return;

        hideAccountMenu(viewGroup, menuTitleCharSequence.toString());
    }

    /**
     * hide account menu for tablet and old clients
     *
     * @param menuTitleCharSequence menu title
     */
    @Export
    public static void hideAccountMenu(View view, CharSequence menuTitleCharSequence) {
        if (!GeneralAccountMenuSettings.hideAccountMenu.getValue())
            return;
        if (menuTitleCharSequence == null)
            return;
        if (!(view.getParent().getParent() instanceof ViewGroup viewGroup))
            return;

        hideAccountMenu(viewGroup, menuTitleCharSequence.toString());
    }

    private static void hideAccountMenu(ViewGroup viewGroup, String menuTitleString) {
        for (String filter : getAccountMenuBlockList(viewGroup.getContext())) {
            if (!filter.isEmpty()) {
                if (GeneralAccountMenuSettings.hideAccountMenuFilterType.getValue()) {
                    if (menuTitleString.contains(filter))
                        hideViewGroup(viewGroup);
                } else {
                    if (menuTitleString.equals(filter))
                        hideViewGroup(viewGroup);
                }
            }
        }
    }

    private static void hideViewGroup(ViewGroup viewGroup) {
        if (viewGroup.getLayoutParams() instanceof MarginLayoutParams)
            hideViewGroupByMarginLayoutParams(viewGroup);
        else
            viewGroup.setLayoutParams(new LayoutParams(0, 0));
    }

    @Export
    public static int hideHandle(int originalValue) {
        return GeneralAccountMenuSettings.hideHandle.getValue() ? 8 : originalValue;
    }

    @Export
    public static boolean hideFloatingMicrophone(boolean original) {
        return GeneralSettings.hideFloatingMicrophone.getValue() || original;
    }

    // endregion

    // region [Remove viewer discretion dialog] patch

    /**
     * Injection point.
     * <p>
     * The {@link AlertDialog#getButton(int)} method must be used after {@link AlertDialog#show()} is called.
     * Otherwise {@link AlertDialog#getButton(int)} method will always return null.
     * <a href="https://stackoverflow.com/a/4604145"/>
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
            Utils.clickView(button);
        }
    }

    @Export
    public static void confirmDialogAgeVerified(final AlertDialog dialog) {
        final Button button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (!button.getText().toString().equals(ResourceUtils.getString("og_continue")))
            return;

        confirmDialog(dialog);
    }

    // endregion

    // region [Fix Hype button icon] patch

    @Export
    public static boolean fixHypeButtonIconEnabled() {
        return GeneralSettings.fixHypeButtonIcon.getValue();
    }

    @Export
    public static String getWatchNextEndpointVersionOverride() {
        return "19.26.42";
    }

    // endregion

    // region [Spoof app version] patch

    private static int legacySettingsFragmentId;

    @Export
    public static String getVersionOverride(String appVersion) {
        return GeneralSettings.spoofAppVersion.getValue()
                ? spoofAppVersionTarget()
                : appVersion;
    }

    /**
     * Versions older than the default no longer work reliably, so such a target resets to the
     * default, as the RVX settings did when they loaded.
     */
    public static String spoofAppVersionTarget() {
        String target = GeneralSettings.spoofAppVersionTarget.getValue();
        if (target.compareTo(GeneralSettings.spoofAppVersionTarget.getDefault()) >= 0) return target;

        Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.revancedSpoofAppVersionTargetInvalidToast(target));
        Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedResetToDefaultToast());
        GeneralSettings.spoofAppVersionTarget.reset();
        return GeneralSettings.spoofAppVersionTarget.getDefault();
    }

    /**
     * Injection point.
     */
    @Export
    public static int useLegacySettingsFragment(int original) {
        return useLegacySettingsFragment(original, () -> {
            if (legacySettingsFragmentId == 0) {
                legacySettingsFragmentId = getXmlIdentifier("settings_fragment_legacy");
            }
            return legacySettingsFragmentId;
        });
    }

    static int useLegacySettingsFragment(int original, IntSupplier legacyFragmentIdSupplier) {
        if (GeneralSettings.restoreOldSettingsMenus.getValue()
                || ExtendedUtils.isSpoofingToLessThan("19.35.36")) {
            final int legacyFragmentId = legacyFragmentIdSupplier.getAsInt();
            if (legacyFragmentId != 0) {
                return legacyFragmentId;
            }
        }

        return original;
    }

    // endregion

    // region [Toolbar components] patch

    private static int generalHeaderAttributeId = 0;
    private static int premiumHeaderAttributeId = 0;

    @Export
    public static void setDrawerNavigationHeader(View lithoView) {
        final int headerAttributeId = getHeaderAttributeId();

        lithoView.getViewTreeObserver().addOnDrawListener(() -> {
            if (!(lithoView instanceof ViewGroup viewGroup))
                return;
            if (!(viewGroup.getChildAt(0) instanceof ImageView imageView))
                return;
            final Activity mActivity = Utils.getActivity();
            if (mActivity == null)
                return;
            imageView.setImageDrawable(getHeaderDrawable(mActivity, headerAttributeId));
        });
    }

    @Export
    public static int getHeaderAttributeId() {
        if (premiumHeaderAttributeId == 0) {
            generalHeaderAttributeId = ResourceUtils.getAttrIdentifier("ytWordmarkHeader");
            premiumHeaderAttributeId = ResourceUtils.getAttrIdentifier("ytPremiumWordmarkHeader");
        }

        return GeneralToolbarSettings.changeYoutubeHeader.getValue()
                ? premiumHeaderAttributeId
                : generalHeaderAttributeId;
    }

    @Export
    public static boolean overridePremiumHeader() {
        return GeneralToolbarSettings.changeYoutubeHeader.getValue();
    }

    private static Drawable getHeaderDrawable(Activity mActivity, int resourceId) {
        return ToolbarBridge.headerDrawable(mActivity, resourceId);
    }

    @Export(name = "hideCastButtonVisibility")
    public static boolean hideCastButton(boolean original) {
        return !GeneralToolbarSettings.hideToolbarCastButton.getValue() && original;
    }

    @Export(name = "hideCastButtonMenuItem")
    public static void hideCastButton(MenuItem menuItem) {
        if (!GeneralToolbarSettings.hideToolbarCastButton.getValue())
            return;

        menuItem.setVisible(false);
        menuItem.setEnabled(false);
    }

    @Export
    public static void hideCreateButton(String enumString, View view) {
        if (!GeneralToolbarSettings.hideToolbarCreateButton.getValue())
            return;

        hideViewUnderCondition(isCreateButton(enumString), view);
    }

    @Export
    public static void hideNotificationButton(String enumString, View view) {
        if (!GeneralToolbarSettings.hideToolbarNotificationButton.getValue())
            return;

        hideViewUnderCondition(isNotificationButton(enumString), view);
    }

    @Export(name = "hideSearchButton")
    public static void hideSearchButton(String enumString, View view) {
        if (!GeneralToolbarSettings.hideToolbarSearchButton.getValue())
            return;

        hideViewUnderCondition(isSearchButton(enumString), view);
    }

    @Export(name = "hideSearchButtonMenuItem")
    public static void hideSearchButton(MenuItem menuItem, int original) {
        menuItem.setShowAsAction(
                GeneralToolbarSettings.hideToolbarSearchButton.getValue()
                        ? MenuItem.SHOW_AS_ACTION_NEVER
                        : original
        );
    }

    @Export
    public static void openSearchInChannel(String enumString, View toolbarView) {
        if (!isSearchButton(enumString))
            return;

        ImageView imageView = getChildView((ViewGroup) toolbarView, view -> view instanceof ImageView);
        if (imageView == null)
            return;

        // YouTube assigns the original listener after creating the button.
        Utils.runOnMainThreadDelayed(() ->
                imageView.setOnClickListener(GeneralPatch::openSearchInChannel), 0);
    }

    @Export
    public static String overrideSearchInChannelRequestQuery(String original) {
        String visibleQuery = pendingSearchInChannelVisibleQuery;
        String requestQuery = pendingSearchInChannelRequestQuery;

        if (StringUtils.isEmpty(requestQuery)) {
            return original;
        }

        if (StringUtils.isBlank(original)
                || StringUtils.equals(original, visibleQuery)
                || StringUtils.equals(original, requestQuery)) {
            clearPendingSearchInChannelQuery();
            return requestQuery;
        }

        clearPendingSearchInChannelQuery();
        return original;
    }

    private static void openSearchInChannel(View view) {
        String channelId = RootView.getBrowseId();
        if (!isChannelBrowseId(channelId)) {
            openSearchBar(view);
            return;
        }

        Context context = view.getContext();
        String channelName = getChannelName(channelId, view);
        EditText editText = new EditText(context);
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editText.setHint(YouTubeSettingsStrings.INSTANCE.getRevancedSearchInChannelQueryHint());
        if (!StringUtils.isBlank(lastSearchInChannelQuery)) {
            editText.setText(lastSearchInChannelQuery);
            editText.setSelection(editText.length());
        }

        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedSearchInChannelTitle(),
                null,
                editText,
                YouTubeSettingsStrings.INSTANCE.getRevancedChangeStartPageEntrySearch(),
                () -> {
                    String query = editText.getText().toString().trim();
                    if (!query.isEmpty()) {
                        cacheSearchInChannelQuery(query);
                        openSearchInChannel(context, channelId, channelName, query);
                    }
                },
                () -> {
                },
                YouTubeSettingsStrings.INSTANCE.getRevancedSearchInChannelSearchYoutube(),
                () -> {
                    String query = editText.getText().toString().trim();
                    if (query.isEmpty()) {
                        openSearchBar(view);
                    } else {
                        cacheSearchInChannelQuery(query);
                        openSearch(context, query);
                    }
                },
                true,
                true
        );

        Dialog dialog = dialogPair.first;
        dialog.setOnShowListener(dialogInterface -> {
            editText.requestFocus();
            Window window = dialog.getWindow();
            if (window != null) {
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });
        dialog.show();
    }

    private static boolean isChannelBrowseId(String browseId) {
        return browseId != null && browseId.startsWith(CHANNEL_BROWSE_ID_PREFIX);
    }

    private static void openSearchBar(View view) {
        Context context = view.getContext();
        clearPendingSearchInChannelQuery();
        Intent intent = new Intent(OPEN_SEARCH_ACTION);
        intent.setClassName(context.getPackageName(), YOUTUBE_MAIN_ACTIVITY_CLASS_NAME);
        intent.addFlags(SEARCH_INTENT_FLAGS);
        context.startActivity(intent);
    }

    private static void openSearchInChannel(Context context, String channelId, String channelName, String query) {
        if (GeneralToolbarSettings.searchInChannelUseWebview.getValue()) {
            openSearchInChannelWebView(context, channelId, channelName, query);
            return;
        }

        openSearchInChannelNative(context, channelName, query);
    }

    private static void openSearchInChannelNative(Context context, String channelName, String query) {
        setPendingSearchInChannelQuery(query, getSearchInChannelNativeQuery(channelName, query));
        openSearch(context, query, true);
    }

    private static void openSearch(Context context, String query) {
        openSearch(context, query, false);
    }

    private static void openSearch(Context context, String query, boolean preservePendingSearchInChannelQuery) {
        if (!preservePendingSearchInChannelQuery) {
            clearPendingSearchInChannelQuery();
        }
        Intent intent = new Intent(Intent.ACTION_SEARCH);
        intent.setClassName(context.getPackageName(), YOUTUBE_MAIN_ACTIVITY_CLASS_NAME);
        intent.addCategory(Intent.CATEGORY_DEFAULT);
        intent.addFlags(SEARCH_INTENT_FLAGS);
        intent.putExtra(SearchManager.QUERY, query);
        context.startActivity(intent);
    }

    private static void cacheSearchInChannelQuery(String query) {
        lastSearchInChannelQuery = query;
    }

    private static void setPendingSearchInChannelQuery(String visibleQuery, String requestQuery) {
        pendingSearchInChannelVisibleQuery = visibleQuery;
        pendingSearchInChannelRequestQuery = requestQuery;
    }

    private static void clearPendingSearchInChannelQuery() {
        pendingSearchInChannelVisibleQuery = "";
        pendingSearchInChannelRequestQuery = "";
    }

    private static String getChannelName(String channelId) {
        String videoChannelId = VideoInformation.getChannelId();
        if (StringUtils.equals(channelId, videoChannelId)) {
            return VideoInformation.getChannelName();
        }

        return ReturnYouTubeChannelNamePatch.getCachedChannelName(channelId);
    }

    private static String getChannelName(String channelId, View anchorView) {
        String channelName = getChannelName(channelId);
        if (StringUtils.isNotBlank(channelName)) {
            return channelName;
        }

        channelName = getVisibleChannelName(anchorView);
        if (StringUtils.isNotBlank(channelName)) {
            ReturnYouTubeChannelNamePatch.setCachedChannelName(channelId, channelName);
        }

        return channelName;
    }

    private static String getVisibleChannelName(View anchorView) {
        try {
            Activity activity = Utils.getActivity();
            View rootView = activity == null
                    ? anchorView.getRootView()
                    : activity.findViewById(android.R.id.content);
            String[] bestText = {""};
            float[] bestTextSize = {0.0f};
            float minimumTextSize = anchorView.getResources().getDisplayMetrics().scaledDensity * 16.0f;
            findVisibleChannelName(rootView, minimumTextSize, bestText, bestTextSize);
            return bestText[0];
        } catch (Exception ex) {
            Logger.printException(() -> "getVisibleChannelName failed", ex);
            return "";
        }
    }

    private static void findVisibleChannelName(View view, float minimumTextSize, String[] bestText, float[] bestTextSize) {
        if (view == null || !view.isShown()) {
            return;
        }

        if (view instanceof TextView textView) {
            String text = StringUtils.trimToEmpty(textView.getText().toString());
            Rect visibleRect = new Rect();
            if (isVisibleChannelNameCandidate(text)
                    && textView.getTextSize() >= minimumTextSize
                    && textView.getTextSize() > bestTextSize[0]
                    && textView.getGlobalVisibleRect(visibleRect)) {
                bestText[0] = text;
                bestTextSize[0] = textView.getTextSize();
            }
        }

        if (view instanceof ViewGroup viewGroup) {
            for (int i = 0, childCount = viewGroup.getChildCount(); i < childCount; i++) {
                findVisibleChannelName(viewGroup.getChildAt(i), minimumTextSize, bestText, bestTextSize);
            }
        }
    }

    private static boolean isVisibleChannelNameCandidate(String text) {
        return StringUtils.isNotBlank(text)
                && text.length() <= 100
                && !StringUtils.contains(text, "\n")
                && !StringUtils.startsWith(text, "@")
                && !StringUtils.equalsAnyIgnoreCase(
                text,
                "Home",
                "Videos",
                "Shorts",
                "Live",
                "Playlists",
                "Community",
                "Channels",
                "About",
                "Subscribe",
                "Subscribed"
        );
    }

    private static String getSearchInChannelNativeQuery(String channelName, String query) {
        channelName = StringUtils.trimToEmpty(channelName);
        return StringUtils.isBlank(channelName) || StringUtils.containsIgnoreCase(query, channelName)
                ? query
                : query + " " + channelName;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private static void openSearchInChannelWebView(Context context, String channelId, String channelName, String query) {
        clearPendingSearchInChannelQuery();

        if (!Utils.isWebViewSupported()) {
            Utils.showToastLong(YouTubeSettingsStrings.INSTANCE.getRevancedSearchInChannelWebviewUnavailable());
            openSearchInChannelNative(context, channelName, query);
            return;
        }

        try {
            Dialog dialog = new Dialog(context);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout layout = new LinearLayout(context);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setBackgroundColor(getDialogBackgroundColor());
            layout.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

            android.widget.FrameLayout webViewContainer = new android.widget.FrameLayout(context);
            webViewContainer.setLayoutParams(new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, 0, 1.0f));

            android.widget.ProgressBar progressBar = new android.widget.ProgressBar(context);
            android.widget.FrameLayout.LayoutParams progressParams = new android.widget.FrameLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            progressParams.gravity = android.view.Gravity.CENTER;
            progressBar.setLayoutParams(progressParams);

            LinearLayout actionPanel = new LinearLayout(context);
            actionPanel.setOrientation(LinearLayout.VERTICAL);
            actionPanel.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            actionPanel.setPadding(
                    Utils.dipToPixels(24),
                    Utils.dipToPixels(8),
                    Utils.dipToPixels(24),
                    Utils.dipToPixels(8));
            actionPanel.setBackgroundColor(getDialogBackgroundColor());

            TextView addToQueueTip = new TextView(context);
            addToQueueTip.setText(YouTubeSettingsStrings.INSTANCE.getRevancedSearchInChannelScrollTip());
            addToQueueTip.setTextColor(getAppForegroundColor());
            addToQueueTip.setTextSize(14);
            addToQueueTip.setGravity(android.view.Gravity.CENTER);
            addToQueueTip.setPadding(0, 0, 0, Utils.dipToPixels(4));

            Button addToQueueButton = Utils.addButton(
                    context,
                    YouTubeSettingsStrings.INSTANCE.getRevancedQueueManagerAddToQueueAndOpenQueue(),
                    null,
                    true,
                    false,
                    dialog);
            addToQueueButton.setEnabled(false);

            String webViewUrl = getChannelSearchWebViewUrl(channelId, query);
            Logger.printDebug(() -> "Channel search WebView load URL: " + webViewUrl);
            WebView webView = getWebView(context, dialog, progressBar, addToQueueButton);
            webView.setVisibility(View.INVISIBLE);
            addToQueueButton.setOnClickListener(view ->
                    addChannelSearchResultsToQueue(webView, dialog, addToQueueButton));

            webViewContainer.addView(webView);
            webViewContainer.addView(progressBar);
            layout.addView(webViewContainer);
            actionPanel.addView(addToQueueTip, new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            actionPanel.addView(addToQueueButton, new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, Utils.dipToPixels(36)));
            layout.addView(actionPanel, new LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

            dialog.setContentView(layout);
            dialog.setOnDismissListener(dialogInterface -> {
                webView.stopLoading();
                webView.destroy();
            });
            dialog.show();

            Window window = dialog.getWindow();
            if (window != null) {
                window.setLayout(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }

            webView.loadUrl(webViewUrl);
        } catch (Exception ex) {
            Logger.printException(() -> "openSearchInChannelWebView failed", ex);
            openSearchInChannelNative(context, channelName, query);
        }
    }

    private static void addChannelSearchResultsToQueue(
            WebView webView,
            Dialog dialog,
            Button addToQueueButton
    ) {
        addToQueueButton.setEnabled(false);
        try {
            webView.evaluateJavascript(CHANNEL_SEARCH_WEBVIEW_VIDEO_IDS_JAVASCRIPT, result -> {
                String[] videoIds = parseChannelSearchVideoIds(result);
                if (videoIds.length == 0) {
                    addToQueueButton.setEnabled(true);
                    Utils.showToastShort(YouTubeSettingsStrings.INSTANCE.getRevancedSearchInChannelNoResults());
                    return;
                }

                Logger.printDebug(() -> "Channel search WebView queue videos: " + videoIds.length);
                dialog.dismiss();
                PlaylistPatch.addVideosToQueueAndOpen(videoIds);
            });
        } catch (Exception ex) {
            addToQueueButton.setEnabled(true);
            Logger.printException(() -> "addChannelSearchResultsToQueue failed", ex);
        }
    }

    private static String[] parseChannelSearchVideoIds(String result) {
        try {
            JSONArray videoIdsJson = new JSONArray(result);
            LinkedHashSet<String> videoIds = new LinkedHashSet<>();
            for (int i = 0; i < videoIdsJson.length(); i++) {
                String videoId = videoIdsJson.optString(i, "");
                if (videoId.length() == YOUTUBE_VIDEO_ID_LENGTH) {
                    videoIds.add(videoId);
                }
            }
            return videoIds.toArray(new String[0]);
        } catch (JSONException ex) {
            Logger.printException(() -> "parseChannelSearchVideoIds failed: " + result, ex);
            return new String[0];
        }
    }

    @SuppressLint("SetJavaScriptEnabled") // Required by YouTube mobile search. WebView is restricted below.
    @NonNull
    private static WebView getWebView(Context context, Dialog dialog, View progressBar, Button addToQueueButton) {
        WebView webView = new WebView(context);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setGeolocationEnabled(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUserAgentString(CHANNEL_SEARCH_WEBVIEW_USER_AGENT);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                String message = consoleMessage.message();
                if (StringUtils.startsWith(message, CHANNEL_SEARCH_WEBVIEW_LOG_PREFIX)) {
                    Logger.printDebug(() -> "Channel search WebView JS " + message);
                    return true;
                }
                return super.onConsoleMessage(consoleMessage);
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleChannelSearchWebViewNavigation(context, dialog, request.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleChannelSearchWebViewNavigation(context, dialog, url);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                addToQueueButton.setEnabled(false);
                Logger.printDebug(() -> "Channel search WebView page started: " + url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                view.setVisibility(View.VISIBLE);
                boolean searchUrl = isChannelSearchWebViewSearchUrl(url);
                addToQueueButton.setEnabled(searchUrl);
                Logger.printDebug(() -> "Channel search WebView page finished: "
                        + url + ", searchUrl: " + searchUrl);
                if (searchUrl) {
                    view.evaluateJavascript(CHANNEL_SEARCH_WEBVIEW_JAVASCRIPT, result ->
                            Logger.printDebug(() -> "Channel search WebView filter result: "
                                    + result + ", url: " + url));
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    Logger.printDebug(() -> "Channel search WebView page error: "
                            + request.getUrl()
                            + ", code: " + error.getErrorCode()
                            + ", description: " + error.getDescription());
                }
            }

            @Override
            public void onReceivedHttpError(
                    WebView view,
                    WebResourceRequest request,
                    WebResourceResponse errorResponse
            ) {
                super.onReceivedHttpError(view, request, errorResponse);
                if (request.isForMainFrame()) {
                    Logger.printDebug(() -> "Channel search WebView HTTP error: "
                            + request.getUrl()
                            + ", status: " + errorResponse.getStatusCode()
                            + ", reason: " + errorResponse.getReasonPhrase());
                }
            }
        });
        return webView;
    }

    private static boolean handleChannelSearchWebViewNavigation(Context context, Dialog dialog, String url) {
        try {
            Uri uri = Uri.parse(url);
            Logger.printDebug(() -> "Channel search WebView navigation requested: " + url);
            if (StringUtils.equalsIgnoreCase(uri.getScheme(), CHANNEL_SEARCH_WEBVIEW_BRIDGE_SCHEME)) {
                String targetUrl = uri.getQueryParameter("url");
                Logger.printDebug(() -> "Channel search WebView bridge target URL: " + targetUrl);
                if (StringUtils.isNotBlank(targetUrl)) {
                    openYouTubeUrlInApp(context, dialog, targetUrl);
                }
                return true;
            }

            if (openYouTubeUrlInApp(context, dialog, url)) {
                Logger.printDebug(() -> "Channel search WebView opened in app: " + url);
                return true;
            }

            boolean allowed = isAllowedChannelSearchWebViewUrl(uri);
            Logger.printDebug(() -> "Channel search WebView navigation "
                    + (allowed ? "allowed: " : "blocked: ") + url);
            return !allowed;
        } catch (Exception ex) {
            Logger.printException(() -> "handleChannelSearchWebViewNavigation failed", ex);
            return true;
        }
    }

    private static boolean isAllowedChannelSearchWebViewUrl(Uri uri) {
        return StringUtils.equalsAnyIgnoreCase(uri.getScheme(), "https", "http");
    }

    private static boolean isChannelSearchWebViewSearchUrl(String url) {
        try {
            Uri uri = Uri.parse(url);
            String path = StringUtils.stripEnd(uri.getPath(), "/");
            return StringUtils.equalsIgnoreCase(uri.getScheme(), "https")
                    && StringUtils.equalsIgnoreCase(uri.getHost(), CHANNEL_SEARCH_WEBVIEW_HOST)
                    && StringUtils.endsWith(path, "/search")
                    && StringUtils.startsWithAny(path, "/channel/", "/@", "/c/", "/user/");
        } catch (Exception ex) {
            Logger.printException(() -> "isChannelSearchWebViewSearchUrl failed", ex);
            return false;
        }
    }

    private static boolean openYouTubeUrlInApp(Context context, Dialog dialog, String url) {
        try {
            Uri uri = Uri.parse(url);
            String scheme = uri.getScheme();
            if (StringUtils.equalsAnyIgnoreCase(scheme, "vnd.youtube", "youtube")) {
                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                intent.setPackage(context.getPackageName());
                context.startActivity(intent);
                dialog.dismiss();
                return true;
            }

            String host = uri.getHost();
            String path = uri.getPath();
            if (!StringUtils.equalsAnyIgnoreCase(host, "m.youtube.com", "www.youtube.com", "youtube.com", "youtu.be")
                    || StringUtils.isBlank(path)) {
                return false;
            }
            if (!path.startsWith("/watch") && !path.startsWith("/shorts/") && !path.startsWith("/playlist")) {
                return false;
            }

            String videoId = getYouTubeVideoId(uri);
            Uri launchUri = StringUtils.isEmpty(videoId)
                    ? getYouTubeWebLaunchUri(uri)
                    : Uri.parse(YOUTUBE_VIDEO_SCHEME_URL + videoId);

            Intent intent = new Intent(Intent.ACTION_VIEW, launchUri);
            intent.setPackage(context.getPackageName());
            context.startActivity(intent);
            dialog.dismiss();
            return true;
        } catch (Exception ex) {
            Logger.printException(() -> "openYouTubeUrlInApp failed", ex);
            return false;
        }
    }

    private static Uri getYouTubeWebLaunchUri(Uri uri) {
        if (StringUtils.equalsIgnoreCase(uri.getHost(), "m.youtube.com")) {
            return uri.buildUpon().authority("www.youtube.com").build();
        }

        return uri;
    }

    private static String getYouTubeVideoId(Uri uri) {
        String host = uri.getHost();
        String path = uri.getPath();
        if (StringUtils.isBlank(path)) {
            return "";
        }

        if (StringUtils.equalsIgnoreCase(host, "youtu.be")) {
            return getValidVideoId(StringUtils.substringBefore(path.substring(1), "/"));
        }
        if (path.startsWith("/watch")) {
            return getValidVideoId(uri.getQueryParameter("v"));
        }
        if (path.startsWith("/shorts/")) {
            return getValidVideoId(StringUtils.substringBefore(path.substring("/shorts/".length()), "/"));
        }

        return "";
    }

    private static String getValidVideoId(String videoId) {
        return videoId != null && videoId.length() == YOUTUBE_VIDEO_ID_LENGTH
                ? videoId
                : "";
    }

    private static String getChannelSearchWebViewUrl(String channelId, String query) {
        return "https://" + CHANNEL_SEARCH_WEBVIEW_HOST + "/channel/" + channelId + "/search?query="
                + encodeUrl(query);
    }

    @SuppressWarnings("CharsetObjectCanBeUsed")
    private static String encodeUrl(String string) {
        try {
            return URLEncoder.encode(string, "UTF-8");
        } catch (Exception ex) {
            Logger.printException(() -> "encodeUrl failed", ex);
            return string;
        }
    }

    @Export(name = "hideSearchTermThumbnail")
    public static boolean hideSearchTermThumbnail() {
        return GeneralToolbarSettings.hideSearchTermThumbnail.getValue();
    }

    @Export(name = "hideSearchTermThumbnailFlag")
    public static boolean hideSearchTermThumbnail(boolean original) {
        return !hideSearchTermThumbnail() && original;
    }

    private static final boolean hideImageSearchButton = GeneralToolbarSettings.hideImageSearchButton.getValue();
    private static final boolean hideSearchBarBackButton = GeneralToolbarSettings.hideSearchBarBackButton.getValue();
    private static final boolean hideVoiceSearchButton = GeneralToolbarSettings.hideVoiceSearchButton.getValue();
    private static final int SEARCH_BAR_BACK_BUTTON_SPACER_WIDTH_DIP = 8;
    private static final Map<View, SearchBarBackButtonState> searchBarBackButtonStates =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<View> searchBarViews =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static volatile WeakReference<ViewGroup> searchBarBackButtonToolbarRef = new WeakReference<>(null);
    private static volatile WeakReference<View> searchBarBackButtonViewRef = new WeakReference<>(null);
    private static volatile boolean searchBarBackButtonActive;

    private static class SearchBarBackButtonState {
        private final int width;
        private final int height;
        private final int minWidth;
        private final int visibility;
        private final int paddingLeft;
        private final int paddingTop;
        private final int paddingRight;
        private final int paddingBottom;
        private final int importantForAccessibility;
        private final boolean clickable;
        private final boolean enabled;
        private final boolean focusable;

        private SearchBarBackButtonState(ImageButton button) {
            LayoutParams layoutParams = button.getLayoutParams();
            width = layoutParams.width;
            height = layoutParams.height;
            minWidth = button.getMinimumWidth();
            visibility = button.getVisibility();
            paddingLeft = button.getPaddingLeft();
            paddingTop = button.getPaddingTop();
            paddingRight = button.getPaddingRight();
            paddingBottom = button.getPaddingBottom();
            importantForAccessibility = button.getImportantForAccessibility();
            clickable = button.isClickable();
            enabled = button.isEnabled();
            focusable = button.isFocusable();
        }

        private void restore(ImageButton button) {
            LayoutParams layoutParams = button.getLayoutParams();
            layoutParams.width = width;
            layoutParams.height = height;
            button.setLayoutParams(layoutParams);
            button.setMinimumWidth(minWidth);
            button.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
            button.setVisibility(visibility);
            button.setClickable(clickable);
            button.setEnabled(enabled);
            button.setFocusable(focusable);
            button.setImportantForAccessibility(importantForAccessibility);
        }
    }

    /**
     * If the user does not hide the Image search button but only the Voice search button,
     * {@link View#setVisibility(int)} cannot be used on the Voice search button.
     * (This breaks the search bar layout.)
     * <p>
     * In this case, {@link Utils#hideViewByLayoutParams(View)} should be used.
     */
    private static final boolean showImageSearchButtonAndHideVoiceSearchButton = !hideImageSearchButton && hideVoiceSearchButton && ImageSearchButton();

    public static boolean hideImageSearchButton(boolean original) {
        return !hideImageSearchButton && original;
    }

    @Export
    public static void setSearchBarBackButtonActive() {
        searchBarBackButtonActive = true;
        applySearchBarBackButtonSpacing(searchBarBackButtonToolbarRef.get(), null);
    }

    @Export
    public static void setSearchBarBackButtonView(View view) {
        if (view != null && searchBarViews.add(view)) {
            view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(@NonNull View v) {
                    if (searchBarBackButtonActive) {
                        applySearchBarBackButtonSpacing(searchBarBackButtonToolbarRef.get(), null);
                    }
                }

                @Override
                public void onViewDetachedFromWindow(@NonNull View v) {
                    searchBarViews.remove(v);
                    if (searchBarViews.isEmpty()) {
                        searchBarBackButtonActive = false;
                        searchBarBackButtonViewRef = new WeakReference<>(null);
                        restoreSearchBarBackButtonSpacing(searchBarBackButtonToolbarRef.get());
                    }
                }
            });
        }
        searchBarBackButtonViewRef = new WeakReference<>(view);
        searchBarBackButtonActive = true;
        applySearchBarBackButtonSpacing(searchBarBackButtonToolbarRef.get(), null);
    }

    @Export
    public static void clearSearchBarBackButtonView() {
        if (searchBarViews.size() <= 1) {
            searchBarBackButtonActive = false;
            searchBarBackButtonViewRef = new WeakReference<>(null);
            searchBarViews.clear();
            restoreSearchBarBackButtonSpacing(searchBarBackButtonToolbarRef.get());
        }
    }

    private static boolean isSearchBarBackButtonActive() {
        if (!searchBarBackButtonActive) {
            return false;
        }

        if (searchBarViews.isEmpty()) {
            View view = searchBarBackButtonViewRef.get();
            return view == null || view.isShown() || view.getWindowToken() != null;
        }

        synchronized (searchBarViews) {
            for (View view : searchBarViews) {
                if (view != null && (view.isShown() || view.getWindowToken() != null || view.isAttachedToWindow())) {
                    return true;
                }
            }
        }

        return false;
    }

    private static ImageButton getToolbarNavigationButton(ViewGroup toolbar, Drawable navigationIcon) {
        ImageButton fallback = null;

        for (int i = 0, childCount = toolbar.getChildCount(); i < childCount; i++) {
            View child = toolbar.getChildAt(i);
            if (child instanceof ImageButton imageButton) {
                if (fallback == null) {
                    fallback = imageButton;
                }
                if (navigationIcon != null && imageButton.getDrawable() == navigationIcon) {
                    return imageButton;
                }
            }
        }

        return fallback;
    }

    private static void restoreSearchBarBackButtonSpacing(ViewGroup toolbar) {
        if (toolbar == null) {
            return;
        }

        ImageButton button = getToolbarNavigationButton(toolbar, null);
        if (button == null) {
            return;
        }

        SearchBarBackButtonState state = searchBarBackButtonStates.remove(button);
        if (state != null) {
            state.restore(button);
        }
    }

    @Export
    public static void applySearchBarBackButtonSpacing(ViewGroup toolbar, Drawable navigationIcon) {
        if (toolbar == null) {
            return;
        }

        searchBarBackButtonToolbarRef = new WeakReference<>(toolbar);

        ImageButton button = getToolbarNavigationButton(toolbar, navigationIcon);
        if (button == null) {
            return;
        }

        if (!hideSearchBarBackButton || !isSearchBarBackButtonActive()) {
            restoreSearchBarBackButtonSpacing(toolbar);
            return;
        }

        if (!searchBarBackButtonStates.containsKey(button)) {
            searchBarBackButtonStates.put(button, new SearchBarBackButtonState(button));
        }

        LayoutParams layoutParams = button.getLayoutParams();
        layoutParams.width = Utils.dipToPixels(SEARCH_BAR_BACK_BUTTON_SPACER_WIDTH_DIP);
        button.setLayoutParams(layoutParams);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        button.setVisibility(View.INVISIBLE);
        button.setClickable(false);
        button.setEnabled(false);
        button.setFocusable(false);
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Export(name = "hideVoiceSearchButton")
    public static void hideVoiceSearchButton(View view) {
        if (showImageSearchButtonAndHideVoiceSearchButton) {
            hideViewByLayoutParams(view);
        } else {
            hideViewUnderCondition(hideVoiceSearchButton, view);
        }
    }

    @Export(name = "hideVoiceSearchButtonVisibility")
    public static void hideVoiceSearchButton(View view, int visibility) {
        if (showImageSearchButtonAndHideVoiceSearchButton) {
            view.setVisibility(visibility);
            hideViewByLayoutParams(view);
        } else {
            view.setVisibility(
                    hideVoiceSearchButton
                            ? View.GONE : visibility
            );
        }
    }

    /**
     * Injection point.
     * If the round search bar is enabled, the patch will not work.
     * Forcibly disable it.
     */
    @Export
    public static boolean disableRoundSearchBar(boolean original) {
        return !GeneralToolbarSettings.hideYouMayLikeSection.getValue() && original;
    }

    /**
     * Injection point. YouTube 20.15+.
     *
     * @param searchQuery Keywords entered in the search bar.
     * @param searchTerms Trending searches ("You may like") and search history.
     * @return The search terms without the search suggestions, if the section is hidden.
     */
    @Export
    public static Collection<Object> filterYouMayLikeSection(String searchQuery, Collection<Object> searchTerms) {
        if (!hideYouMayLikeSection(searchQuery) || searchTerms == null) {
            return searchTerms;
        }

        ArrayList<Object> searchHistory = new ArrayList<>();
        for (Object searchTerm : searchTerms) {
            if (!ToolbarBridge.isSearchSuggestionEndpoint(searchTerm)
                    || isSearchHistory(searchTerm, ToolbarBridge.searchSuggestionEndpoint(searchTerm))) {
                searchHistory.add(searchTerm);
            }
        }
        return searchHistory;
    }

    /**
     * Injection point. YouTube 19.46 ~ 20.14.
     *
     * @param searchTerms Trending searches ("You may like") and search history.
     * @param searchQuery Keywords entered in the search bar.
     * @return The search terms, with the search suggestions removed if the section is hidden.
     */
    @Export
    public static Collection<Object> removeYouMayLikeSection(Collection<Object> searchTerms, String searchQuery) {
        if (!hideYouMayLikeSection(searchQuery)) {
            return searchTerms;
        }

        searchTerms.removeIf(searchTerm -> ToolbarBridge.isSearchSuggestionEndpoint(searchTerm)
                && !isSearchHistory(searchTerm, ToolbarBridge.searchSuggestionEndpoint(searchTerm)));
        return searchTerms;
    }

    /**
     * @param searchQuery Keywords entered in the search bar.
     * @return Whether the setting is enabled and the search query is empty.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean hideYouMayLikeSection(String searchQuery) {
        return GeneralToolbarSettings.hideYouMayLikeSection.getValue()
                // The 'You may like' section is only visible when no search terms are entered.
                // To avoid unnecessary collection traversals, filtering is performed only when the searchQuery is empty.
                && StringUtils.isEmpty(searchQuery);
    }

    /**
     * @param searchTerm This class contains information related to search terms.
     *                   The {@code toString()} method of this class overrides the search term.
     * @param endpoint   Endpoint related with the search term.
     *                   For search history, this value is:
     *                   '/complete/deleteitems?client=youtube-android-pb&delq=${searchTerm}&deltok=${token}'.
     *                   (If you long press on the search history,
     *                   you will see a dialog 'Remove from search history?')
     *                   For search suggestions, this value is null or empty.
     * @return Whether search term is a search history or not.
     */
    private static boolean isSearchHistory(Object searchTerm, String endpoint) {
        boolean isSearchHistory = endpoint != null && endpoint.contains("/delete");
        if (!isSearchHistory) {
            Logger.printDebug(() -> "Remove search suggestion: " + searchTerm);
        }
        return isSearchHistory;
    }

    /**
     * In ReVanced, image files are replaced to change the header,
     * Whereas in RVX, the header is changed programmatically.
     * There is an issue where the header is not changed in RVX when YouTube Doodles are hidden.
     * As a workaround, manually set the header when YouTube Doodles are hidden.
     */
    @Export
    public static void hideYouTubeDoodles(ImageView imageView, Drawable drawable) {
        final Activity mActivity = Utils.getActivity();
        if (GeneralToolbarSettings.hideYoutubeDoodles.getValue() && mActivity != null) {
            drawable = getHeaderDrawable(mActivity, getHeaderAttributeId());
        }
        imageView.setImageDrawable(drawable);
    }

    public static void openYouTubeSettings(View view) {
        Context context = view.getContext();
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.setPackage(context.getPackageName());
        intent.setClass(context, Shell_SettingsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        context.startActivity(intent);
    }

    public static void openRVXSettings(View view) {
        Reseam.openSettings(SettingValues.bundle());
    }

    private static boolean isCreateButton(String enumString) {
        return StringUtils.equalsAny(
                enumString,
                "CREATION_ENTRY", // Create button for Phone layout
                "FAB_CAMERA" // Create button for Tablet layout
        );
    }

    private static boolean isNotificationButton(String enumString) {
        return StringUtils.equalsAny(
                enumString,
                "TAB_ACTIVITY", // Notification button
                "TAB_ACTIVITY_CAIRO" // Notification button (New layout)
        );
    }

    private static boolean isSearchButton(String enumString) {
        return StringUtils.equalsAny(
                enumString,
                "SEARCH", // Search button
                "SEARCH_CAIRO", // Search button (New layout)
                "SEARCH_BOLD" // Search button (Shorts)
        );
    }

    // endregion

}
