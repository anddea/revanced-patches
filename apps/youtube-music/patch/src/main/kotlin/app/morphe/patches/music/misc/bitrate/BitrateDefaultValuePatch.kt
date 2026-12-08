package app.morphe.patches.music.misc.bitrate

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.BITRATE_DEFAULT_VALUE
import app.morphe.patches.music.utils.settings.settingsPatch
import app.reseam.patch.patch

@Suppress("unused")
val bitrateDefaultValuePatch = patch(BITRATE_DEFAULT_VALUE.title) {
    description(BITRATE_DEFAULT_VALUE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(settingsPatch)

    execute {
        resources.editXml("xml", "data_saving_settings") {
            val preferences = findByTag("com.google.android.apps.youtube.music.ui.preference.PreferenceCategoryCompat")
                .first().children
            arrayOf("BitrateAudioMobile", "BitrateAudioWiFi").forEach { key ->
                preferences.firstOrNull { it["android:key"]?.endsWith(key) == true }
                    ?.set("android:defaultValue", "Always High")
            }
        }

        BITRATE_DEFAULT_VALUE.markIncluded()

    }
}
