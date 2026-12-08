package app.morphe.patches.music.utils.settings

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.shared.settings.applyPreferenceIcons
import app.morphe.patches.shared.settings.installNewSettingsIndicator
import app.morphe.patches.shared.settings.installRvxSettingsUi
import app.morphe.patches.shared.settings.openSettingsFromPreferenceIntents
import app.morphe.patches.shared.settings.rvxAbout
import app.morphe.patches.shared.settings.rvxBrand
import app.reseam.patch.PatchRuntime
import app.reseam.patch.settings.opensSettings
import app.reseam.patch.settings.settingsHost

val musicSettings = settingsHost("youtube-music") {
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    brand(rvxBrand)
    about(rvxAbout)
    layout(*MUSIC_SETTINGS_ORDER)
    placePagesLikeRvx()

    install {
        openSettingsFromPreferenceIntents()
        installNewSettingsIndicator()
        installRvxSettingsUi(music = true)
        applyPreferenceIcons()
    }
}

internal const val SETTINGS_ENTRY_KEY = "revanced_settings"
private const val DIVIDER_BELOW = "app:allowDividerBelow"

/** Adds the settings row to YouTube Music's settings, just above the row [insertKey] names. */
internal fun PatchRuntime.addSettingsEntry(insertKey: String, label: String) {
    resources.addString("${SETTINGS_ENTRY_KEY}_title", label)
    resources.editXml("xml", "settings_headers") {
        val anchor = findByAttribute("android:key", insertKey).first { it[DIVIDER_BELOW] == "false" }
        val row = createElement("PreferenceScreen").apply {
            this["android:title"] = "@string/${SETTINGS_ENTRY_KEY}_title"
            this["android:key"] = SETTINGS_ENTRY_KEY
            this["app:allowDividerAbove"] = "false"
            appendChild(createElement("intent").apply { opensSettings() })
        }
        anchor.parent!!.insertBefore(row, anchor)
        findByAttribute(DIVIDER_BELOW, "true").forEach { it[DIVIDER_BELOW] = "false" }
    }
}
