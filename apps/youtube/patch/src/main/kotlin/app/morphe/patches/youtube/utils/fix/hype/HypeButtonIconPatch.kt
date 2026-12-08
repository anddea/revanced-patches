package app.morphe.patches.youtube.utils.fix.hype

import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.spoof.watchnext.spoofAppVersionWatchNextPatch
import app.morphe.patches.youtube.utils.playservice.is_19_26_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch

internal val hypeButtonIconResourcePatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        if (is_19_26_or_greater) {
            return@execute
        }
        arrayOf(
            "xxxhdpi",
            "xxhdpi",
            "xhdpi",
            "hdpi",
            "mdpi"
        ).forEach { dpi ->
            resources.copyResources(
                "youtube/hype",
                "drawable-$dpi",
                "yt_fill_star_shooting_black_24.png",
                "yt_outline_star_shooting_black_24.png"
            )
        }
    }
}

private val rows = SettingsRows()

/**
 * 1. YouTube 19.25.39 can be used without the 'Disable update screen' patch.
 *    This means that even if you use an unpatched YouTube 19.25.39, the 'Update your app' pop-up will not appear.
 * 2. Due to a server-side change, the Hype button is now available on YouTube 19.25.39 and earlier.
 * 3. Google did not add the Hype icon (R.drawable.yt_outline_star_shooting_black_24) to YouTube 19.25.39 or earlier,
 *    So no icon appears on the Hype button when using YouTube 19.25.39.
 * 4. For the same reason, the 'buttonViewModel.iconName' value in the '/next' endpoint response from YouTube 19.25.39 is also empty.
 * 5. There was an issue where the feed layout would break if the app version was spoofed to 19.26.42 via the 'Spoof app version' patch.
 * 6. As a workaround, the app version is spoofed to 19.26.42 only for the '/get_watch' and '/next' endpoints.
 */
val hypeButtonIconPatch = spoofAppVersionWatchNextPatch(
    block = {
        dependsOn(
            settingsPatch,
            hypeButtonIconResourcePatch,
            versionCheckPatch
        )
        settings(youtubeSettings) { rows.sections() }
    },
    patchRequired = {
        !is_19_26_or_greater
    },
    availability = GeneralPatch.fixHypeButtonIconEnabled,
    appVersion = GeneralPatch.getWatchNextEndpointVersionOverride,
    executeBlock = {
        if (!is_19_26_or_greater) {
            rows.addPreference(
                arrayOf(
                    "PREFERENCE_SCREEN: GENERAL",
                    "SETTINGS: FIX_HYPE_BUTTON_ICON"
                )
            )
        }
    }
)
