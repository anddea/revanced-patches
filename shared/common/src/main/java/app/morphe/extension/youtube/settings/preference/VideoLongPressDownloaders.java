package app.morphe.extension.youtube.settings.preference;


import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import app.morphe.extension.shared.ui.CustomDialog;
import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.shared.utils.Utils;
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings;
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import app.reseam.runtime.Export;

/**
 * The external downloaders RVX knows, and the warning shown when the chosen one is missing.
 */
public final class VideoLongPressDownloaders {

    private enum Downloader {
        YTDLNIS("YTDLnis",
                "com.deniscerri.ytdl",
                "https://ytdlnis.org",
                true),
        SEAL_PLUS("Seal Plus",
                "com.maheshtechnicals.sealplus",
                "https://github.com/MaheshTechnicals/Sealplus/releases/latest",
                true),
        SEAL("Seal",
                "com.junkfood.seal",
                "https://github.com/JunkFood02/Seal/releases/latest",
                true),
        GRAYJAY("Grayjay",
                "com.futo.platformplayer",
                "https://grayjay.app"),
        LIBRETUBE("LibreTube",
                "com.github.libretube",
                "https://libretube.dev"),
        NEWPIPE("NewPipe",
                "org.schabi.newpipe",
                "https://newpipe.net"),
        PIPEPIPE("PipePipe",
                "InfinityLoop1309.NewPipeEnhanced",
                "https://pipepipe.dev"),
        SEAL_PLUS_OLD("Seal Plus (Old)",
                "com.junkfood.sealplus",
                "https://github.com/MaheshTechnicals/Sealplus/releases/latest"),
        TUBULAR("Tubular",
                "org.polymorphicshade.tubular",
                "https://github.com/polymorphicshade/Tubular/releases/latest"),
        OTHER(YouTubeSettingsStrings.INSTANCE.getRevancedExternalDownloaderOtherItem(),
                null,
                null,
                true);

        private static final Map<String, Downloader> PACKAGE_TO_ENUM = new HashMap<>();

        static {
            for (Downloader downloader : values()) {
                String packageName = downloader.packageName;
                if (packageName != null) {
                    PACKAGE_TO_ENUM.put(packageName, downloader);
                }
            }
        }

        /**
         * Finds a Downloader by its package name. This method can never return {@link #OTHER}.
         *
         * @return The Downloader enum or null if not found.
         */
        @Nullable
        public static Downloader findByPackageName(String packageName) {
            return PACKAGE_TO_ENUM.get(Objects.requireNonNull(packageName));
        }

        public final String name;
        @Nullable
        public final String packageName;
        @Nullable
        public final String downloadUrl;
        /**
         * If a downloader app should be shown in the preference settings
         * if the app is not currently installed.
         */
        public final boolean isPreferred;

        Downloader(String name, String packageName, String downloadUrl) {
            this(name, packageName, downloadUrl, false);
        }

        Downloader(String name, @Nullable String packageName, @Nullable String downloadUrl, boolean isPreferred) {
            this.name = name;
            this.packageName = packageName;
            this.downloadUrl = downloadUrl;
            this.isPreferred = isPreferred;
        }

        public boolean isInstalled() {
            return packageName != null && isAppInstalledAndEnabled(packageName);
        }
    }

    @Export
    public static void show(Context context) {
        List<ExternalDownloaderDialog.App> apps = new ArrayList<>();
        for (Downloader downloader : Downloader.values()) {
            if (downloader.isPreferred || downloader.isInstalled()) {
                apps.add(new ExternalDownloaderDialog.App(downloader.name, downloader.packageName));
            }
        }
        ExternalDownloaderDialog.show(context, YouTubeSettingsStrings.INSTANCE.getExternalDownloaderPackageNameVideoLongPress(),
                GeneralOverrideButtonsSettings.externalDownloaderPackageNameVideoLongPress, apps,
                packageName -> Downloader.findByPackageName(packageName) != null,
                VideoLongPressDownloaders::showDialogIfAppIsNotInstalled);
    }

    private static boolean isAppInstalledAndEnabled(String packageName) {
        try {
            if (Utils.getContext().getPackageManager().getApplicationInfo(packageName, 0).enabled) {
                Logger.printDebug(() -> "App installed: " + packageName);
                return true;
            }
        } catch (PackageManager.NameNotFoundException error) {
            Logger.printDebug(() -> "App not installed: " + packageName);
        }
        return false;
    }

    /**
     * @return If the app is not installed and a dialog was shown.
     */
    public static boolean showDialogIfAppIsNotInstalled(Context context, String packageName) {
        if (isAppInstalledAndEnabled(packageName)) {
            return false;
        }

        Downloader downloader = Downloader.findByPackageName(packageName);
        String downloadUrl = downloader != null
                ? downloader.downloadUrl
                : null;
        String okButtonText = downloadUrl != null
                ? YouTubeSettingsStrings.INSTANCE.getGmsCoreDialogOpenWebsiteText() // Open website.
                : null; // Ok.
        // Show a dialog if the recommended app is not installed or if the custom package cannot be found.
        String message = downloader != null
                ? YouTubeSettingsStrings.INSTANCE.revancedExternalDownloaderNotInstalledWarning(downloader.name)
                : YouTubeSettingsStrings.INSTANCE.revancedExternalDownloaderPackageNotFoundWarning(packageName);

        CustomDialog.create(
                context,
                YouTubeSettingsStrings.INSTANCE.getRevancedExternalDownloaderNotFoundTitle(),
                message,
                null,
                okButtonText,
                () -> {
                    try {
                        // OK button action: open the downloader's URL if available.
                        if (downloadUrl != null) {
                            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl));
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(intent);
                        }
                    } catch (Exception ex) {
                        Logger.printException(() -> "Failed to open downloader URL: " + downloader, ex);
                    }
                },
                () -> {
                }, // Cancel button action (dismiss only).
                null,
                null,
                false
        ).first.show();

        return true;
    }
}
