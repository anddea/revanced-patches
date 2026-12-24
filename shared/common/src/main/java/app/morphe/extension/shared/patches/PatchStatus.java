package app.morphe.extension.shared.patches;

import app.reseam.runtime.Export;

@SuppressWarnings("unused")
public class PatchStatus {

    // Modified by a patch. Do not touch.
    @Export
    public static String PackageNameYouTube() {
        return "com.google.android.youtube";
    }

    // Modified by a patch. Do not touch.
    @Export
    public static String PackageNameYouTubeMusic() {
        return "com.google.android.apps.youtube.music";
    }

    @Export
    public static boolean MobileWebMediaRequest() {
        return false;
    }

    public static boolean SpoofStreamingData() {
        // Replace this with true If the 'Spoof streaming data' patch succeeds.
        return false;
    }

    // Modified by a patch. Do not touch.
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    @Export
    public static boolean GmsCoreSupport() {
        // Replace this with true if the 'GmsCore support' patch succeeds.
        return false;
    }

    // Modified by a patch. Do not touch.
    @Export
    public static boolean PoTokenProvider() {
        // Replace this with true if the 'PoToken provider' patch succeeds.
        return false;
    }

    public static String PatchVersion() {
        return "Unknown";
    }

    @Export
    public static long PatchedTime() {
        return 0L;
    }

    // Modified by a patch. Do not touch.
    @Export
    public static String WebViewActivityClass() {
        return "";
    }
}
