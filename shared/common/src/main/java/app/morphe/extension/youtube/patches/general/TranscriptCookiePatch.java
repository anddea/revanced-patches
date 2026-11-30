package app.morphe.extension.youtube.patches.general;

import app.morphe.extension.youtube.settings.GeneralSettings;
import android.net.Uri;

import org.apache.commons.lang3.StringUtils;
import org.chromium.net.UrlRequest;

import java.nio.charset.StandardCharsets;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.utils.ExtendedUtils;
import app.reseam.runtime.Export;

@SuppressWarnings({"deprecation", "unused"})
public final class TranscriptCookiePatch {

    private static final boolean FIX_TRANSCRIPT =
            GeneralSettings.fixTranscript.getValue() &&
                    !ExtendedUtils.isSpoofingToLessThan("20.05.00");

    private static final boolean SET_TRANSCRIPT_COOKIES =
            GeneralSettings.setTranscriptCookies.getValue();

    private static final boolean SET_TRANSCRIPT_COOKIES_ALL =
            SET_TRANSCRIPT_COOKIES && GeneralSettings.setTranscriptCookiesAll.getValue();

    private static final String TRANSCRIPT_COOKIES =
            GeneralSettings.transcriptCookies.getValue();

    private static final String USER_AGENT_CHROME =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36";

    private static volatile boolean requireCookies = false;

    /**
     * Injection point.
     */
    @Export
    public static void checkUrl(String url) {
        if (SET_TRANSCRIPT_COOKIES && !TRANSCRIPT_COOKIES.isEmpty()) {
            requireCookies = false;
            // https://www.youtube.com/api/timedtext?v={video_id}...
            if (StringUtils.contains(url, "api/timedtext")) {
                if (SET_TRANSCRIPT_COOKIES_ALL) {
                    requireCookies = true;
                } else {
                    try {
                        Uri uri = Uri.parse(url);
                        // 'Auto-translated subtitles' requests include the 'tlang' query parameter.
                        String tlang = uri.getQueryParameter("tlang");
                        requireCookies = StringUtils.isNotEmpty(tlang);
                    } catch (Exception ex) {
                        Logger.printException(() -> "checkUrl failure", ex);
                    }
                }
            }
        }
    }

    /**
     * Injection point.
     */
    @Export
    public static void setUrlRequestHeaders(UrlRequest.Builder builder) {
        if (!SET_TRANSCRIPT_COOKIES || !requireCookies) {
            return;
        }
        builder.addHeader("Cookie", TRANSCRIPT_COOKIES);
        builder.addHeader("User-Agent", USER_AGENT_CHROME);
    }

    /**
     * Injection point.
     */
    @Export
    public static byte[] fixTranscriptRequestBody(String url, byte[] requestBody) {
        if (!FIX_TRANSCRIPT || requestBody == null || !StringUtils.contains(url, "get_transcript")) {
            return requestBody;
        }

        try {
            String body = new String(requestBody, StandardCharsets.UTF_8);
            String updatedBody = body.replaceFirst(
                    "\"clientVersion\":\"[^\"]+\"",
                    "\"clientVersion\":\"20.05.46\""
            );

            return updatedBody.equals(body)
                    ? requestBody
                    : updatedBody.getBytes(StandardCharsets.UTF_8);
        } catch (Exception ex) {
            Logger.printException(() -> "fixTranscriptRequestBody failure", ex);
        }

        return requestBody;
    }

}
