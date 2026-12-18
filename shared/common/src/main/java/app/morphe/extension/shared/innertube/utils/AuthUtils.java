package app.morphe.extension.shared.innertube.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.morphe.extension.shared.utils.Logger;
import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class AuthUtils {
    private static final String AUTHORIZATION_HEADER = "Authorization";
    // Used to identify brand accounts.
    private static final String PAGE_ID_HEADER = "X-Goog-PageId";
    private static final String VISITOR_ID_HEADER = "X-Goog-Visitor-Id";
    // Written by the hooks of the app, and read by the background threads of requests.
    @NonNull
    private static volatile String authorization = "";
    @NonNull
    private static volatile String pageId = "";
    @NonNull
    private static volatile String visitorId = "";
    private static volatile boolean incognitoStatus = false;

    // Strict account state is separate from the legacy, last-seen headers used by read-only requests.
    // Updated under the AuthUtils monitor; readers get one consistent identity and credential snapshot.
    private static String selectedAccount;
    private static String selectedPage = "";
    private static String lastAuthenticatedAccount;
    private static String lastAuthenticatedAuthorization = "";
    private static String previousAuthorization = "";
    private static volatile AccountSnapshot watchedAccount = new AccountSnapshot("", "", "", false);

    /**
     * Injection point.
     */
    @Export
    public static synchronized void setRequestHeaders(String url, Map<String, String> requestHeaders) {
        if (!MapUtils.isEmpty(requestHeaders)) {
            String newlyLoadedAuthorization = requestHeaders.get(AUTHORIZATION_HEADER);
            String newlyLoadedVisitorId = requestHeaders.get(VISITOR_ID_HEADER);

            if (StringUtils.isNotEmpty(newlyLoadedAuthorization) &&
                    StringUtils.isNotEmpty(newlyLoadedVisitorId)) {
                authorization = newlyLoadedAuthorization;
                visitorId = newlyLoadedVisitorId;
                captureWatchedHeaders(newlyLoadedAuthorization, newlyLoadedVisitorId,
                        requestHeaders.get(PAGE_ID_HEADER));
            }
        }
    }

    /**
     * Injection point.
     */
    public static void setAccountIdentity(@Nullable String newlyLoadedPageId,
                                          boolean newlyLoadedIncognitoStatus) {
        setPageId(newlyLoadedPageId == null ? "" : newlyLoadedPageId);
        setIncognitoStatus(newlyLoadedIncognitoStatus);
    }

    /**
     * Injection point.
     */
    @Export
    public static void setPageId(@Nullable String newlyLoadedPageId) {
        if (newlyLoadedPageId != null && !pageId.equals(newlyLoadedPageId)) {
            pageId = newlyLoadedPageId;
            Logger.printDebug(() -> "new PageId loaded: " + newlyLoadedPageId);
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void setIncognitoStatus(boolean newlyLoadedIncognitoStatus) {
        incognitoStatus = newlyLoadedIncognitoStatus;
    }

    public static Map<String, String> getRequestHeader() {
        return new HashMap<>() {{
            put(AUTHORIZATION_HEADER, authorization);
            put(VISITOR_ID_HEADER, visitorId);
            put(PAGE_ID_HEADER, pageId);
        }};
    }

    @NonNull
    public static String getAuthorization() {
        return authorization;
    }

    @NonNull
    public static String getVisitorId() {
        return visitorId;
    }

    public static boolean isNotLoggedIn() {
        return authorization.isEmpty() || (pageId.isEmpty() && incognitoStatus);
    }

    /** Injection point: the native account manager has selected a new identity. */
    @Export
    public static synchronized void setWatchedAccount(@Nullable String id, @Nullable String page, boolean incognito) {
        String accountPage = page == null ? "" : page;
        if (Objects.equals(id, selectedAccount) && accountPage.equals(selectedPage)
                && incognito == watchedAccount.isIncognito()) {
            return;
        }

        selectedAccount = id;
        selectedPage = accountPage;
        previousAuthorization = Objects.equals(id, lastAuthenticatedAccount) ? "" : lastAuthenticatedAuthorization;
        watchedAccount = new AccountSnapshot("", "", "", incognito, "", watchedAccount.sessionGeneration + 1);
    }

    private static void captureWatchedHeaders(String auth, String visitor, @Nullable String headerPage) {
        if (StringUtils.isEmpty(selectedAccount) || watchedAccount.isIncognito()) return;

        // A previous account's request can finish building after a switch. A brand page must agree
        // with the selected identity if the request explicitly carries a page ID.
        boolean pageMatches = selectedPage.equals(headerPage);
        if ((!StringUtils.isEmpty(headerPage) && !pageMatches)
                || (auth.equals(previousAuthorization) && (selectedPage.isEmpty() || !pageMatches))) {
            return;
        }

        if (!auth.equals(watchedAccount.authorization) || !visitor.equals(watchedAccount.visitorId)) {
            watchedAccount = new AccountSnapshot(auth, visitor, selectedPage, false,
                    selectedAccount, watchedAccount.sessionGeneration);
        }
        lastAuthenticatedAccount = selectedAccount;
        lastAuthenticatedAuthorization = auth;
    }

    /** The latest signed headers bound to the currently selected account, or an unsigned snapshot. */
    public static AccountSnapshot getAccountSnapshot() {
        return watchedAccount;
    }

    /**
     * The signed-in state at one moment. A request is decided on a snapshot and sent with the headers
     * of the same snapshot, so both are about the same account.
     * <p>
     * The account key stands for the account without holding its credentials, so a feature can remember
     * the account of a queued job and compare it later. Unlike the headers it is not reversible.
     */
    public static final class AccountSnapshot {
        @NonNull
        private final String authorization;
        @NonNull
        private final String visitorId;
        @NonNull
        private final String pageId;
        private final boolean incognito;
        private final String selectedAccount;
        private final long sessionGeneration;
        @Nullable
        private volatile String accountKey;

        public AccountSnapshot(@Nullable String authorization, @Nullable String visitorId,
                               @Nullable String pageId, boolean incognito) {
            this(authorization, visitorId, pageId, incognito, "", 0);
        }

        private AccountSnapshot(@Nullable String authorization, @Nullable String visitorId,
                                @Nullable String pageId, boolean incognito, String selectedAccount,
                                long sessionGeneration) {
            this.authorization = authorization == null ? "" : authorization;
            this.visitorId = visitorId == null ? "" : visitorId;
            this.pageId = pageId == null ? "" : pageId;
            this.incognito = incognito;
            this.selectedAccount = selectedAccount;
            this.sessionGeneration = sessionGeneration;
        }

        public boolean isSignedIn() {
            return !authorization.isEmpty();
        }

        public boolean isIncognito() {
            return incognito;
        }

        public long getSessionGeneration() {
            return sessionGeneration;
        }

        /**
         * @return A digest of the values that differ per account, or an empty string when nobody is signed in.
         * The authorization changes when the token is renewed, so the same account can have another key later.
         */
        @NonNull
        public String getAccountKey() {
            String key = accountKey;
            if (key == null) {
                key = isSignedIn() ? sha256(authorization + '\n' + pageId + '\n' + selectedAccount) : "";
                accountKey = key;
            }
            return key;
        }

        public Map<String, String> getRequestHeader() {
            Map<String, String> header = new HashMap<>();
            header.put(AUTHORIZATION_HEADER, authorization);
            header.put(VISITOR_ID_HEADER, visitorId);
            header.put(PAGE_ID_HEADER, pageId);
            return header;
        }
    }

    private static String sha256(String input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hexString.append(Character.forDigit((b >> 4) & 0xf, 16));
                hexString.append(Character.forDigit(b & 0xf, 16));
            }
            return hexString.toString();
        } catch (Exception ex) {
            Logger.printException(() -> "sha256 failed", ex);
        }
        return "";
    }

    public static Map<String, String> parseCookies(String cookie) {
        Map<String, String> cookies = new HashMap<>();
        String[] cookiePairs = cookie.split("; ");
        for (String pair : cookiePairs) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                cookies.put(keyValue[0], keyValue[1]);
            }
        }
        return cookies;
    }

    public static Map<String, String> parseCookieString(String cookies) {
        Map<String, String> cookieList = new HashMap<>();
        Pattern cookiePattern = Pattern.compile("([^=]+)=([^;]*);?\\s?");
        Matcher matcher = cookiePattern.matcher(cookies);
        while (matcher.find()) {
            String cookieKey = matcher.group(1);
            String cookieValue = matcher.group(2);
            cookieList.put(cookieKey, cookieValue);
        }
        return cookieList;
    }

    public static String sha1(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception ex) {
            Logger.printException(() -> "sha1 failed", ex);
        }
        return "";
    }

    // Converts Header string Cookies to 'Authorization' header.
    // This function is required to support login Cookies on 'Mobile Web' clients.
    public static String getAuthorizationHeader(Map<String, String> cookies) {
        String ytURL = "https://www.youtube.com";
        try {
            String sapisid = cookies.get("SAPISID");

            if (sapisid == null) {
                sapisid = cookies.get("__Secure-3PAPISID");
                if (sapisid == null) {
                    return "";
                }
            }

            long currentTimestamp = System.currentTimeMillis() / 1000;
            String initialData = currentTimestamp + " " + sapisid + " " + ytURL;
            String hash = sha1(initialData);

            return "SAPISIDHASH " + currentTimestamp + "_" + hash;
        } catch (Exception ex) {
            Logger.printException(() -> "getAuthorizationHeader failed", ex);
        }
        return "";
    }

}
