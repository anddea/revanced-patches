package app.morphe.extension.shared.patches;

import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import static app.morphe.extension.shared.privacy.LinkSanitizer.replaceWithShortenedURL;
import static app.morphe.extension.shared.privacy.LinkSanitizer.returnSanitizedURLFromURI;

import android.net.Uri;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import app.reseam.runtime.Export;

/**
 * YouTube and YouTube Music.
 */
@SuppressWarnings("unused")
public final class SanitizeSharingLinksPatch {

    private static final Pattern urlPattern =
            Pattern.compile("https?://\\S+(?<![.!?,-])");
    private static final String googleHostName = "youtube.com";

    /**
     * Injection point.
     */
    @Export
    public static String sanitize(String originalURL) {
        String url;
        boolean urlChangesApplied = false;

        Matcher urlMatcher = urlPattern.matcher(originalURL);
        if (urlMatcher.find()) {
            url = urlMatcher.group();
        } else {
            return originalURL;
        }

        String host = Uri.parse(url).getHost();
        if (host == null || (!host.endsWith(googleHostName) && !host.equals("youtu.be"))) {
            return originalURL;
        }

        if (YouTubeSharedSettings.sanitizeSharingLinks.getValue()) {
            url = returnSanitizedURLFromURI(url);
            urlChangesApplied = true;
        }

        if (YouTubeSharedSettings.replaceMusicLinksWithYoutube.getValue()) {
            url = url.replace("music.youtube.com", googleHostName);
            urlChangesApplied = true;
        }

        if (YouTubeSharedSettings.replaceLinksWithShortener.getValue()) {
            url = replaceWithShortenedURL(url);
            urlChangesApplied = true;
        }

        return !urlChangesApplied ? originalURL : url;
    }
}
