/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2524
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.shared.requests;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.concurrent.Callable;
import java.util.Locale;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import app.morphe.extension.shared.utils.PackageUtils;

@SuppressWarnings("unused")
public class Requester {
    public static final int HTTP_STATUS_CODE_SUCCESS = 200;
    public static final int HTTP_STATUS_CODE_BAD_REQUEST = 400;
    public static final int HTTP_STATUS_CODE_FORBIDDEN = 403;
    public static final int HTTP_STATUS_CODE_NOT_FOUND = 404;
    public static final int HTTP_STATUS_CODE_CONFLICT = 409;
    public static final int HTTP_STATUS_CODE_TOO_MANY_REQUESTS = 429;

    /**
     * Opens connections for a scoped request, including work passed to another executor.
     * Without an override, the existing dual-stack transport is used.
     */
    public interface ConnectionProvider {
        HttpURLConnection openConnection(URL url) throws IOException;

        /** In-flight readers may stop without making a network or binder call. */
        default boolean cancelled() { return false; }
    }

    private static final ThreadLocal<ConnectionProvider> scopedConnection = new ThreadLocal<>();

    private Requester() {
    }

    /** Captures a request's route for work it dispatches to a different executor. */
    @Nullable
    public static ConnectionProvider scopedConnection() {
        return scopedConnection.get();
    }

    public static <T> T withConnection(@Nullable ConnectionProvider provider, Callable<T> work) throws Exception {
        if (provider == null) return work.call();
        ConnectionProvider previous = scopedConnection.get();
        scopedConnection.set(provider);
        try {
            return work.call();
        } finally {
            if (previous == null) scopedConnection.remove();
            else scopedConnection.set(previous);
        }
    }

    /** Preserves a caller's direct transport unless the request has an explicitly scoped route. */
    public static HttpURLConnection openDirectConnection(URL url) throws IOException {
        ConnectionProvider provider = scopedConnection.get();
        return provider == null ? openHttpConnectionUnscoped(url) : provider.openConnection(url);
    }

    /**
     * @return The locale the app itself is configured with, which differs from the system one
     *         when the user picks another language inside the app. Request bodies send the
     *         language and the country of it as their hl and gl fields.
     */
    @NonNull
    public static Locale getAppLocale() {
        try {
            Context context = Utils.getContext();
            if (context != null) {
                return context.getResources().getConfiguration().getLocales().get(0);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "getAppLocale failure", ex);
        }

        return Locale.getDefault();
    }

    /**
     * Opens a connection that tries the IPv6 and IPv4 addresses of the host at the same time,
     * so an address that does not answer does not hold up the request. No header is set.
     *
     * @see OkHttpURLConnection
     */
    public static HttpURLConnection openHttpConnection(URL url) throws IOException {
        ConnectionProvider provider = scopedConnection.get();
        return provider == null ? openHttpConnectionUnscoped(url) : provider.openConnection(url);
    }

    private static HttpURLConnection openHttpConnectionUnscoped(URL url) throws IOException {
        String protocol = url.getProtocol();
        if ("https".equalsIgnoreCase(protocol) || "http".equalsIgnoreCase(protocol)) {
            return new OkHttpURLConnection(url);
        }
        return (HttpURLConnection) url.openConnection();
    }

    /**
     * @see #openHttpConnection(URL)
     */
    public static HttpURLConnection openHttpConnection(String url) throws IOException {
        return openHttpConnection(new URL(url));
    }

    public static HttpURLConnection openConnection(URL url) throws IOException {
        return openHttpConnection(url);
    }

    public static HttpURLConnection openConnection(String url) throws IOException {
        HttpURLConnection connection = openHttpConnection(url);
        String agentString = System.getProperty("http.agent")
                + "; RVX/" + PackageUtils.getAppVersionName();
        connection.setRequestProperty("User-Agent", agentString);
        return connection;
    }

    public static HttpURLConnection getConnectionFromRoute(String apiUrl, Route route, String... params) throws IOException {
        return getConnectionFromCompiledRoute(apiUrl, route.compile(params));
    }

    public static HttpURLConnection getConnectionFromCompiledRoute(String apiUrl, Route.CompiledRoute route) throws IOException {
        String url = apiUrl + route.getCompiledRoute();
        HttpURLConnection connection = openHttpConnection(url);
        // Request data is in the URL parameters and no body is sent.
        // The calling code must set a length if using a request body.
        connection.setFixedLengthStreamingMode(0);
        connection.setRequestMethod(route.getMethod().name());
        String agentString = System.getProperty("http.agent")
                + "; RVX/" + PackageUtils.getAppVersionName();
        connection.setRequestProperty("User-Agent", agentString);

        return connection;
    }

    /**
     * Parse the {@link HttpURLConnection}, and closes the underlying InputStream.
     */
    private static String parseInputStreamAndClose(InputStream inputStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder jsonBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
                jsonBuilder.append('\n');
            }
            return jsonBuilder.toString();
        }
    }

    /**
     * Parse the {@link HttpURLConnection} response as a String.
     * This does not close the url connection. If further requests to this host are unlikely
     * in the near future, then instead use {@link #parseStringAndDisconnect(HttpURLConnection)}.
     */
    public static String parseString(HttpURLConnection connection) throws IOException {
        return parseInputStreamAndClose(connection.getInputStream());
    }

    /**
     * Parse the {@link HttpURLConnection} response as a String, and disconnect.
     * <p>
     * <b>Should only be used if other requests to the server in the near future are unlikely</b>
     *
     * @see #parseString(HttpURLConnection)
     */
    public static String parseStringAndDisconnect(HttpURLConnection connection) throws IOException {
        String result = parseString(connection);
        connection.disconnect();
        return result;
    }

    /**
     * Parse the {@link HttpURLConnection} error stream as a String.
     * If the server sent no error response data, this returns an empty string.
     */
    public static String parseErrorString(HttpURLConnection connection) throws IOException {
        InputStream errorStream = connection.getErrorStream();
        if (errorStream == null) {
            return "";
        }
        return parseInputStreamAndClose(errorStream);
    }

    /**
     * Parse the {@link HttpURLConnection} error stream as a String, and disconnect.
     * If the server sent no error response data, this returns an empty string.
     * <p>
     * Should only be used if other requests to the server are unlikely in the near future.
     *
     * @see #parseErrorString(HttpURLConnection)
     */
    public static String parseErrorStringAndDisconnect(HttpURLConnection connection) throws IOException {
        String result = parseErrorString(connection);
        connection.disconnect();
        return result;
    }

    /**
     * Parse the {@link HttpURLConnection} response into a JSONObject.
     * This does not close the url connection. If further requests to this host are unlikely
     * in the near future, then instead use {@link #parseJSONObjectAndDisconnect(HttpURLConnection)}.
     */
    public static JSONObject parseJSONObject(HttpURLConnection connection) throws JSONException, IOException {
        return new JSONObject(parseString(connection));
    }

    /**
     * Parse the {@link HttpURLConnection}, close the underlying InputStream, and disconnect.
     * <p>
     * <b>Should only be used if other requests to the server in the near future are unlikely</b>
     *
     * @see #parseJSONObject(HttpURLConnection)
     */
    public static JSONObject parseJSONObjectAndDisconnect(HttpURLConnection connection) throws JSONException, IOException {
        JSONObject object = parseJSONObject(connection);
        connection.disconnect();
        return object;
    }

    /**
     * Parse the {@link HttpURLConnection}, and closes the underlying InputStream.
     * This does not close the url connection. If further requests to this host are unlikely
     * in the near future, then instead use {@link #parseJSONArrayAndDisconnect(HttpURLConnection)}.
     */
    public static JSONArray parseJSONArray(HttpURLConnection connection) throws JSONException, IOException {
        return new JSONArray(parseString(connection));
    }

    /**
     * Parse the {@link HttpURLConnection}, close the underlying InputStream, and disconnect.
     * <p>
     * <b>Should only be used if other requests to the server in the near future are unlikely</b>
     *
     * @see #parseJSONArray(HttpURLConnection)
     */
    public static JSONArray parseJSONArrayAndDisconnect(HttpURLConnection connection) throws JSONException, IOException {
        JSONArray array = parseJSONArray(connection);
        connection.disconnect();
        return array;
    }

}