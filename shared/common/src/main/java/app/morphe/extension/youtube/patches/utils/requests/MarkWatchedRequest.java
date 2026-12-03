/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3883
 * https://github.com/MorpheApp/morphe-patches/pull/5754
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-12-04.
 *
 * The playback tracking request is from RAMiK (dd97d9362), the manual and download actions are
 * from perajoke (ced778eb2).
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.youtube.patches.utils.requests;

import android.os.Build;

import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import app.morphe.extension.shared.innertube.requests.InnerTubeRequestBody;
import app.morphe.extension.shared.innertube.utils.AuthUtils;
import app.morphe.extension.shared.innertube.utils.AuthUtils.AccountSnapshot;
import app.morphe.extension.shared.patches.WatchHistoryPatch.WatchHistoryType;
import app.morphe.extension.shared.requests.Requester;
import app.morphe.extension.shared.requests.Route;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

import app.morphe.extension.youtube.settings.*;
import app.morphe.extension.youtube.shared.PlayerType;
import app.morphe.extension.youtube.shared.VideoInformation;

/**
 * Adds a video to the watch history of the signed-in account, as if it was watched to the end,
 * the same way as the {@code --mark-watched} option of yt-dlp.
 * <p>
 * Neither entry point has an override. Marking only happens when the account is signed in and not in incognito,
 * 'Watch history' is not set to block, and Ghost play does not protect the video. This is checked when the
 * action is asked for and again right before each of the three requests, and the account must still be the one
 * that asked, in the same sign-in session: a switch, a sign-out or incognito in between ends the attempt for good,
 * also if the user comes back to the account.
 * <p>
 * The answer of the server is only used for the video that was asked for: it must name that video, and so must both
 * reports. The reports are made at the position right before the end of the video, from the length the reports
 * give or, if they give none, the length in the answer. With no length, or two that differ, nothing is sent.
 * <p>
 * The opt-in switches of the features that use this class are checked by their callers, not here.
 */
public final class MarkWatchedRequest {

    private static final int CONNECTION_TIMEOUT_MILLISECONDS = 10 * 1000;

    /**
     * Characters of the client playback nonce, which identifies a playback in the reports.
     */
    private static final String CPN_ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";

    private static final int CPN_LENGTH = 16;

    private static final SecureRandom RANDOM = new SecureRandom();

    private MarkWatchedRequest() {
    }

    /**
     * @return If a manual action of the video would be tried now. It has no side effects and no network access.
     */
    public static boolean canMarkManually(String videoId) {
        try {
            return Holder.MARKER.canMarkManually(videoId);
        } catch (Exception ex) {
            Logger.printException(() -> "canMarkManually failure", ex);
            return false;
        }
    }

    /**
     * Marks the video as watched because the user asked for it. The user can ask again after an attempt
     * succeeded. Asking again while an attempt for the same account and video runs shares that attempt.
     *
     * @param result Called exactly once on the main thread: {@code true} if the video was added to the watch
     *               history, {@code false} if it was not added or the attempt was not allowed.
     */
    public static void markManually(String videoId, Consumer<Boolean> result) {
        Objects.requireNonNull(result, "result");

        try {
            Holder.MARKER.markManually(videoId, result);
        } catch (Exception ex) {
            Logger.printException(() -> "markManually failure", ex);
            Utils.runOnMainThread(() -> result.accept(false));
        }
    }

    /**
     * Called when the transfer of a download of the video is queued.
     * <p>
     * The returned task marks the video once, without a result and without waiting for the network, so it
     * is safe to run on the transfer thread. Run it only after the download was published successfully, and never
     * for a failed or cancelled transfer. It does nothing when the account, incognito, 'Watch history' or Ghost play
     * state changed since this call, when the video of the task was marked for the account already,
     * or when the player has the video open and the app adds it itself.
     *
     * @return {@code null} if nothing will be marked, because marking is not allowed now or the video was
     * marked for the account already.
     */
    @Nullable
    public static Runnable prepareDownload(String videoId) {
        try {
            return Holder.MARKER.prepareDownload(videoId);
        } catch (Exception ex) {
            Logger.printException(() -> "prepareDownload failure", ex);
            return null;
        }
    }

    /**
     * @return A client playback nonce: 16 characters of the URL-safe alphabet.
     */
    static String createCpn() {
        StringBuilder cpn = new StringBuilder(CPN_LENGTH);
        for (int i = 0; i < CPN_LENGTH; i++) {
            cpn.append(CPN_ALPHABET.charAt(RANDOM.nextInt(CPN_ALPHABET.length())));
        }
        return cpn.toString();
    }

    /**
     * @return If this is the id of a video: 11 characters of the URL-safe alphabet.
     */
    static boolean isValidVideoId(@Nullable String videoId) {
        if (videoId == null || videoId.length() != 11) {
            return false;
        }

        for (int i = 0; i < videoId.length(); i++) {
            char c = videoId.charAt(i);
            boolean valid = c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9'
                    || c == '_' || c == '-';
            if (!valid) {
                return false;
            }
        }
        return true;
    }

    private static final class Holder {
        static final Marker MARKER = new Marker(
                new DeviceEnvironment(),
                new HttpTransport(),
                Utils::runOnBackgroundThread,
                Utils::runOnMainThread,
                MarkWatchedRequest::createCpn
        );
    }

    /**
     * What the marker asks of the app.
     */
    interface Environment {
        /**
         * @return The signed-in state now.
         */
        AccountSnapshot account();

        /**
         * @return If 'Watch history' is set to block.
         */
        boolean historyBlocked();

        /**
         * @return If Ghost play protects the video, because its session is on or the video is a Ghost video.
         */
        boolean isGhostProtected(String videoId);

        /**
         * @return If the player has the video open, where the app adds it to the watch history itself.
         */
        boolean playsNatively(String videoId);
    }

    /**
     * What the marker needs from the network.
     */
    interface Transport {
        /**
         * @param header The request headers of the account.
         * @return The tracking of the video, or {@code null} if the server did not answer with it.
         */
        @Nullable
        Tracking requestTracking(String videoId, Map<String, String> header) throws IOException, JSONException;

        /**
         * @param url A report url the marker checked. Must be requested as it is, without following redirects.
         * @return If the server accepted the report.
         */
        boolean sendReport(String url, @Nullable String userAgent, Map<String, String> header) throws IOException;
    }

    /**
     * What the server answered to the playback tracking request, not checked yet: the video it is for, the length
     * of the video as it was sent, and the urls that report the playback.
     */
    static final class Tracking {
        @Nullable
        final String videoId;
        @Nullable
        final String lengthSeconds;
        @Nullable
        final String playbackUrl;
        @Nullable
        final String watchTimeUrl;
        @Nullable
        final String userAgent;

        Tracking(@Nullable String videoId, @Nullable String lengthSeconds, @Nullable String playbackUrl,
                 @Nullable String watchTimeUrl, @Nullable String userAgent) {
            this.videoId = videoId;
            this.lengthSeconds = lengthSeconds;
            this.playbackUrl = playbackUrl;
            this.watchTimeUrl = watchTimeUrl;
            this.userAgent = userAgent;
        }
    }

    /**
     * Decides, runs and shares the attempts. Everything it needs from the outside is given to it.
     */
    static final class Marker {

        /**
         * How many videos that were marked are remembered, so a download of the same video does not mark it again.
         */
        static final int MAX_REMEMBERED = 256;

        private static final String PLAYBACK_PATH = "/api/stats/playback";
        private static final String WATCH_TIME_PATH = "/api/stats/watchtime";

        private final Environment environment;
        private final Transport transport;
        private final Executor background;
        private final Executor main;
        private final Supplier<String> playbackNonce;

        private final Object lock = new Object();

        /**
         * The attempts that run, with the callbacks that wait for the result of each. Guarded by {@link #lock}.
         */
        private final Map<String, List<Consumer<Boolean>>> running = new HashMap<>();

        /**
         * The videos that were marked, oldest first. Only an attempt that succeeded is kept, so a failure can
         * be tried again by the next download. Guarded by {@link #lock}.
         */
        private final Map<String, Boolean> marked = new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                return size() > MAX_REMEMBERED;
            }
        };

        Marker(Environment environment, Transport transport, Executor background, Executor main,
               Supplier<String> playbackNonce) {
            this.environment = environment;
            this.transport = transport;
            this.background = background;
            this.main = main;
            this.playbackNonce = playbackNonce;
        }

        boolean canMarkManually(@Nullable String videoId) {
            return isValidVideoId(videoId) && isAllowed(environment.account(), videoId);
        }

        void markManually(@Nullable String videoId, Consumer<Boolean> result) {
            AccountSnapshot account = environment.account();
            if (!isValidVideoId(videoId) || !isAllowed(account, videoId)) {
                deliver(result, false);
                return;
            }

            start(new Attempt(videoId, account, false), result);
        }

        @Nullable
        Runnable prepareDownload(@Nullable String videoId) {
            AccountSnapshot account = environment.account();
            if (!isValidVideoId(videoId) || !isAllowed(account, videoId)) {
                return null;
            }

            Attempt attempt = new Attempt(videoId, account, true);
            return isMarked(attempt) ? null : new DownloadCompletion(attempt);
        }

        /**
         * Runs when a download finished. The marking itself is on a background thread.
         */
        private final class DownloadCompletion implements Runnable {
            private final Attempt attempt;
            private final AtomicBoolean consumed = new AtomicBoolean();

            DownloadCompletion(Attempt attempt) {
                this.attempt = attempt;
            }

            @Override
            public void run() {
                if (!consumed.compareAndSet(false, true)) {
                    return;
                }

                try {
                    if (authorizedAccount(attempt) == null) {
                        Logger.printDebug(() -> "Download finished in another state, not marking as watched");
                        return;
                    }

                    start(attempt, null);
                } catch (Exception ex) {
                    Logger.printException(() -> "Marking the download as watched failed", ex);
                }
            }
        }

        /**
         * One try to mark a video for an account. The account is its key and the sign-in session it was asked in,
         * not its credentials.
         */
        private static final class Attempt {
            final String videoId;
            final String accountKey;
            final long sessionGeneration;
            final boolean automatic;

            Attempt(String videoId, AccountSnapshot account, boolean automatic) {
                this.videoId = videoId;
                this.accountKey = account.getAccountKey();
                this.sessionGeneration = account.getSessionGeneration();
                this.automatic = automatic;
            }

            /**
             * Which video of which account was marked. It stays when the user signs in again as the same account.
             */
            String rememberKey() {
                return accountKey + ':' + videoId;
            }

            /**
             * Which attempt runs. A newer sign-in session never joins an attempt of an older one.
             */
            String runKey() {
                return sessionGeneration + ":" + rememberKey();
            }
        }

        private boolean isAllowed(AccountSnapshot account, String videoId) {
            return account.isSignedIn()
                    && !account.getAccountKey().isEmpty()
                    && !account.isIncognito()
                    && !environment.historyBlocked()
                    && !environment.isGhostProtected(videoId);
        }

        /**
         * @return The account to send with, or {@code null} if the attempt must not send anything now.
         * It is the very account that was checked, so its headers are the ones to send.
         */
        @Nullable
        private AccountSnapshot authorizedAccount(Attempt attempt) {
            AccountSnapshot account = environment.account();
            boolean allowed = attempt.accountKey.equals(account.getAccountKey())
                    && attempt.sessionGeneration == account.getSessionGeneration()
                    && isAllowed(account, attempt.videoId)
                    && !(attempt.automatic && environment.playsNatively(attempt.videoId));
            return allowed ? account : null;
        }

        private boolean isMarked(Attempt attempt) {
            synchronized (lock) {
                return marked.containsKey(attempt.rememberKey());
            }
        }

        /**
         * Starts the attempt on a background thread, unless one for the same account, sign-in session and video
         * runs, which then also answers the waiter, or an automatic attempt is not needed because the video was
         * marked already.
         */
        private void start(Attempt attempt, @Nullable Consumer<Boolean> waiter) {
            String runKey = attempt.runKey();

            synchronized (lock) {
                if (attempt.automatic && marked.containsKey(attempt.rememberKey())) {
                    return;
                }

                List<Consumer<Boolean>> waiters = running.get(runKey);
                if (waiters != null) {
                    addWaiter(waiters, waiter);
                    return;
                }

                waiters = new ArrayList<>(1);
                addWaiter(waiters, waiter);
                running.put(runKey, waiters);
            }

            try {
                background.execute(() -> run(attempt));
            } catch (RuntimeException ex) {
                Logger.printException(() -> "Could not start marking as watched", ex);
                finish(attempt, false);
            }
        }

        private static void addWaiter(List<Consumer<Boolean>> waiters, @Nullable Consumer<Boolean> waiter) {
            if (waiter != null) {
                waiters.add(waiter);
            }
        }

        private void run(Attempt attempt) {
            boolean success = false;
            try {
                success = send(attempt);
            } catch (Exception ex) {
                // Only the type: the message of a network error can have the address it failed on.
                Logger.printInfo(() -> "Mark as watched failed: " + ex.getClass().getSimpleName());
            } finally {
                finish(attempt, success);
            }
        }

        private void finish(Attempt attempt, boolean success) {
            List<Consumer<Boolean>> waiters;
            synchronized (lock) {
                waiters = running.remove(attempt.runKey());
                if (success) {
                    marked.put(attempt.rememberKey(), Boolean.TRUE);
                }
            }

            if (waiters != null) {
                for (Consumer<Boolean> waiter : waiters) {
                    deliver(waiter, success);
                }
            }
        }

        private void deliver(Consumer<Boolean> waiter, boolean success) {
            main.execute(() -> waiter.accept(success));
        }

        /**
         * @return If the video was added to the watch history.
         */
        private boolean send(Attempt attempt) throws IOException, JSONException {
            AccountSnapshot account = authorizedAccount(attempt);
            if (account == null) {
                return false;
            }

            Tracking tracking = transport.requestTracking(attempt.videoId, account.getRequestHeader());
            if (tracking == null) {
                Logger.printInfo(() -> "No playback tracking");
                return false;
            }

            // The answer must be for the video that was asked for. A report of another video would put that one
            // in the watch history of the account.
            if (!attempt.videoId.equals(tracking.videoId)) {
                Logger.printInfo(() -> "The playback tracking is not for the video that was asked for");
                return false;
            }

            // Both reports are checked before the first one is sent, so a video is not left half reported.
            ReportUrl playback = ReportUrl.parse(tracking.playbackUrl, PLAYBACK_PATH, attempt.videoId);
            ReportUrl watchTime = ReportUrl.parse(tracking.watchTimeUrl, WATCH_TIME_PATH, attempt.videoId);
            String position = playback == null || watchTime == null
                    ? null : ReportUrl.position(playback, watchTime, tracking.lengthSeconds);
            if (position == null) {
                Logger.printInfo(() -> "The playback tracking is not usable");
                return false;
            }

            // The playback report starts the playback, the watch time report adds it to the watch history.
            // They are the same playback, so they have the same nonce.
            String cpn = playbackNonce.get();
            boolean success = sendReport(attempt, tracking, playback.withValues(cpn, position, false))
                    && sendReport(attempt, tracking, watchTime.withValues(cpn, position, true));
            if (success) {
                Logger.printDebug(() -> "Marked as watched");
            }
            return success;
        }

        private boolean sendReport(Attempt attempt, Tracking tracking, String url) throws IOException {
            AccountSnapshot account = authorizedAccount(attempt);
            return account != null && transport.sendReport(url, tracking.userAgent, account.getRequestHeader());
        }
    }

    /**
     * A report url of the server that is safe to request. It is first-party, so the request headers of the
     * account can go to it, and it is for the video that was asked for, so it cannot add another one to the watch
     * history. The parameters of the server are passed on as they are, without decoding or encoding them again.
     */
    static final class ReportUrl {
        /**
         * The hosts that serve the reports. A host with a port, a user or another name is not one of them.
         */
        private static final Set<String> HOSTS = Set.of("s.youtube.com", "www.youtube.com");

        /**
         * The parameters the marker sets itself, so the server cannot choose them.
         */
        private static final Set<String> OWN_PARAMETERS = Set.of("ver", "cpn", "cmt", "el", "st", "et");

        private static final int MAX_URL_LENGTH = 4096;
        private static final int MAX_PARAMETERS = 64;

        /**
         * The video length in seconds. Hexadecimal, exponent, NaN and Infinity forms are no length.
         */
        private static final Pattern LENGTH = Pattern.compile("\\d{1,7}(\\.\\d{1,6})?");
        private static final BigDecimal MAX_LENGTH_SECONDS = BigDecimal.valueOf(48 * 60 * 60);

        /**
         * The https url with the parameters of the server that stay, and without the ones the marker sets.
         */
        private final String base;

        /**
         * The {@code len} parameter in seconds, or {@code null} if the url has none.
         */
        @Nullable
        private final BigDecimal length;

        private ReportUrl(String base, @Nullable BigDecimal length) {
            this.base = base;
            this.length = length;
        }

        /**
         * @param expectedPath The path of the report, which is the only path accepted.
         * @param videoId      The video that was asked for. The {@code docid} of the report, the id of the video
         *                     it is for, must be this one, once.
         * @return The url, or {@code null} if it is not an https url of a report host with the expected path,
         * for the video, and with a {@code len} that is no more than one number of seconds.
         */
        @Nullable
        static ReportUrl parse(@Nullable String baseUrl, String expectedPath, String videoId) {
            if (baseUrl == null || baseUrl.isEmpty() || baseUrl.length() > MAX_URL_LENGTH) {
                return null;
            }

            URI uri;
            try {
                uri = new URI(baseUrl);
            } catch (URISyntaxException ex) {
                return null;
            }

            String host = uri.getHost() == null ? null : uri.getHost().toLowerCase(Locale.ROOT);
            String query = uri.getRawQuery();
            // The authority is only the host: no user, no port.
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || !host.equalsIgnoreCase(uri.getRawAuthority())
                    || !HOSTS.contains(host)
                    || !expectedPath.equals(uri.getRawPath())
                    || uri.getRawFragment() != null
                    || query == null) {
                return null;
            }

            String[] pairs = query.split("&", -1);
            if (pairs.length > MAX_PARAMETERS) {
                return null;
            }

            StringBuilder url = new StringBuilder(baseUrl.length() + 16)
                    .append("https://").append(host).append(expectedPath).append('?');
            int prefixLength = url.length();
            BigDecimal length = null;
            boolean forVideo = false;

            for (String pair : pairs) {
                if (pair.isEmpty()) {
                    continue;
                }

                int separator = pair.indexOf('=');
                String name = separator < 0 ? pair : pair.substring(0, separator);
                String value = separator < 0 ? "" : pair.substring(separator + 1);
                // The server could decode an escaped name to one that is replaced below.
                if (name.isEmpty() || name.indexOf('%') >= 0) {
                    return null;
                }
                if (OWN_PARAMETERS.contains(name)) {
                    continue;
                }

                if (name.equals("docid")) {
                    if (forVideo || !videoId.equals(value)) {
                        return null;
                    }
                    forVideo = true;
                } else if (name.equals("len")) {
                    length = length == null ? parseSeconds(value) : null;
                    if (length == null) {
                        return null;
                    }
                }

                if (url.length() > prefixLength) {
                    url.append('&');
                }
                url.append(pair);
            }

            return forVideo ? new ReportUrl(url.toString(), length) : null;
        }

        /**
         * @return The seconds, or {@code null} if the text is not a finite number of seconds that is more than zero
         * and not more than two days.
         */
        @Nullable
        static BigDecimal parseSeconds(@Nullable String text) {
            if (text == null || !LENGTH.matcher(text).matches()) {
                return null;
            }

            BigDecimal seconds = new BigDecimal(text);
            return seconds.signum() > 0 && seconds.compareTo(MAX_LENGTH_SECONDS) <= 0 ? seconds : null;
        }

        /**
         * @param lengthSeconds The length that the answer of the server gives, used if the reports give none.
         * @return The position in the video, in seconds, right before its end. {@code null} if there is no length
         * to take it from, or the reports give two that differ.
         */
        @Nullable
        static String position(ReportUrl playback, ReportUrl watchTime, @Nullable String lengthSeconds) {
            BigDecimal length = playback.length != null ? playback.length : watchTime.length;
            if (playback.length != null && watchTime.length != null
                    && playback.length.compareTo(watchTime.length) != 0) {
                return null;
            }
            if (length == null) {
                length = parseSeconds(lengthSeconds);
            }
            if (length == null) {
                return null;
            }

            BigDecimal position = length.subtract(BigDecimal.ONE);
            return (position.signum() < 0 ? BigDecimal.ZERO : position).toPlainString();
        }

        /**
         * @param watchTime If the report is the watch time report, which needs the watched range.
         * @return The url to request: the parameters of the server, and these values. They are made of characters
         * that need no encoding.
         */
        String withValues(String cpn, String position, boolean watchTime) {
            StringBuilder url = new StringBuilder(base.length() + 96).append(base)
                    .append("&ver=2&cpn=").append(cpn)
                    .append("&cmt=").append(position)
                    // Otherwise the playback is reported as a Short.
                    .append("&el=detailpage");
            if (watchTime) {
                url.append("&st=0&et=").append(position);
            }
            return url.toString();
        }
    }

    private static final class DeviceEnvironment implements Environment {
        @Override
        public AccountSnapshot account() {
            return AuthUtils.getAccountSnapshot();
        }

        @Override
        public boolean historyBlocked() {
            return "BLOCK".equals(app.morphe.extension.shared.settings.BaseAppSettings.watchHistoryType.getValue());
        }

        @Override
        public boolean isGhostProtected(String videoId) {
            return false; // This bundle has no Ghost play patch.
        }

        @Override
        public boolean playsNatively(String videoId) {
            return !PlayerType.getCurrent().isNoneOrHidden() && videoId.equals(VideoInformation.getVideoId());
        }
    }

    /**
     * Requests are made with the headers of one account and never follow a redirect: a redirect would send
     * those headers on to the address of the server's choice, and would not be a report that was accepted.
     * A connection that still follows redirects after it was told not to, is refused.
     */
    static final class HttpTransport implements Transport {
        private static final Route.CompiledRoute PLAYBACK_TRACKING = new Route(
                Route.Method.POST,
                "player?fields=playbackTracking,videoDetails.videoId,videoDetails.lengthSeconds&prettyPrint=false"
        ).compile();

        @Nullable
        @Override
        public Tracking requestTracking(String videoId, Map<String, String> header)
                throws IOException, JSONException {
            HttpURLConnection connection = InnerTubeRequestBody.getPlaylistResponseConnectionFromRoute(
                    PLAYBACK_TRACKING,
                    header,
                    CONNECTION_TIMEOUT_MILLISECONDS,
                    CONNECTION_TIMEOUT_MILLISECONDS
            );

            try {
                disableRedirects(connection);

                // The body names the client the connection identifies itself as, the reports use its user agent.
                String clientVersion = connection.getRequestProperty("X-YouTube-Client-Version");
                String userAgent = connection.getRequestProperty("User-Agent");

                byte[] body = playbackTrackingBody(videoId, clientVersion);
                connection.setFixedLengthStreamingMode(body.length);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }

                final int responseCode = connection.getResponseCode();
                if (!isSuccess(responseCode)) {
                    Logger.printInfo(() -> "Playback tracking failed with code: " + responseCode);
                    return null;
                }

                return parseTracking(Requester.parseJSONObject(connection), userAgent);
            } finally {
                connection.disconnect();
            }
        }

        @Override
        public boolean sendReport(String url, @Nullable String userAgent, Map<String, String> header)
                throws IOException {
            HttpURLConnection connection = Requester.openConnection(url);

            try {
                connection.setRequestMethod("GET");
                disableRedirects(connection);
                connection.setUseCaches(false);
                connection.setConnectTimeout(CONNECTION_TIMEOUT_MILLISECONDS);
                connection.setReadTimeout(CONNECTION_TIMEOUT_MILLISECONDS);
                if (userAgent != null) {
                    connection.setRequestProperty("User-Agent", userAgent);
                }
                for (Map.Entry<String, String> entry : header.entrySet()) {
                    String value = entry.getValue();
                    if (value != null && !value.isEmpty()) {
                        connection.setRequestProperty(entry.getKey(), value);
                    }
                }

                final int responseCode = connection.getResponseCode();
                if (!isSuccess(responseCode)) {
                    Logger.printInfo(() -> "Report failed with code: " + responseCode);
                    return false;
                }
                return true;
            } finally {
                connection.disconnect();
            }
        }

        private static boolean isSuccess(int responseCode) {
            return responseCode / 100 == 2;
        }

        private static void disableRedirects(HttpURLConnection connection) throws IOException {
            connection.setInstanceFollowRedirects(false);
            if (connection.getInstanceFollowRedirects()) {
                throw new IOException("The connection follows redirects");
            }
        }

        private static byte[] playbackTrackingBody(String videoId, @Nullable String clientVersion)
                throws IOException {
            if (clientVersion == null) {
                throw new IOException("No client version");
            }

            try {
                Locale locale = Requester.getAppLocale();

                JSONObject client = new JSONObject();
                client.put("clientName", "ANDROID");
                client.put("clientVersion", clientVersion);
                client.put("deviceMake", Build.MANUFACTURER);
                client.put("deviceModel", Build.MODEL);
                client.put("osName", "Android");
                client.put("osVersion", Build.VERSION.RELEASE);
                client.put("androidSdkVersion", Build.VERSION.SDK_INT);
                client.put("hl", locale.getLanguage());
                client.put("gl", locale.getCountry());

                JSONObject context = new JSONObject();
                context.put("client", client);

                JSONObject body = new JSONObject();
                body.put("context", context);
                body.put("contentCheckOk", true);
                body.put("racyCheckOk", true);
                body.put("videoId", videoId);
                return body.toString().getBytes(StandardCharsets.UTF_8);
            } catch (JSONException ex) {
                throw new IOException("The playback tracking body failed", ex);
            }
        }

        @Nullable
        static Tracking parseTracking(JSONObject response, @Nullable String userAgent) {
            JSONObject tracking = response.optJSONObject("playbackTracking");
            if (tracking == null) {
                return null;
            }

            JSONObject details = response.optJSONObject("videoDetails");
            return new Tracking(
                    details == null ? null : details.optString("videoId", null),
                    details == null ? null : details.optString("lengthSeconds", null),
                    baseUrl(tracking, "videostatsPlaybackUrl"),
                    baseUrl(tracking, "videostatsWatchtimeUrl"),
                    userAgent
            );
        }

        @Nullable
        private static String baseUrl(JSONObject playbackTracking, String key) {
            JSONObject url = playbackTracking.optJSONObject(key);
            return url == null ? null : url.optString("baseUrl", null);
        }
    }
}
