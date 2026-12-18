package app.morphe.patches.youtube.utils.settings

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.patches.shared.settings.applyPreferenceIcons
import app.morphe.patches.shared.settings.installNewSettingsIndicator
import app.morphe.patches.shared.settings.installRvxSettingsUi
import app.morphe.patches.shared.settings.openSettingsFromPreferenceIntents
import app.morphe.patches.shared.settings.rvxAbout
import app.morphe.patches.shared.settings.youtubeBrand
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.reseam.patch.PatchRuntime
import app.reseam.patch.settings.About
import app.reseam.patch.settings.Link
import app.reseam.patch.settings.opensSettings
import app.reseam.patch.settings.settingsHost

val youtubeSettings = settingsHost("youtube") {
    compatibleWith(COMPATIBILITY_YOUTUBE)
    brand(youtubeBrand)
    about(
        About(
            links = rvxAbout.links,
            actions = rvxAbout.actions.map { link ->
                when (link.url) {
                    "https://rvxtranslate.vercel.app/" -> Link(YouTubeSettingsStrings.patchInformationTranslations, link.url, link.icon)
                    "https://github.com/anddea/revanced-patches/wiki/Credits" -> Link(YouTubeSettingsStrings.votCredits, link.url, link.icon)
                    else -> link
                }
            },
        ),
    )
    settings(*YouTubeSettingsLayout.BASE)
    layout(*YOUTUBE_SETTINGS_ORDER)
    placePagesLikeRvx()

    install {
        openSettingsFromPreferenceIntents()
        installNewSettingsIndicator()
        installRvxSettingsUi(music = false)
        applyPreferenceIcons()
    }
}

private const val SETTINGS_ENTRY_KEY = "revanced_settings"

/** Adds the settings row at the top of YouTube's settings, in the flat and the Cairo layout. */
internal fun PatchRuntime.addSettingsEntry(label: String) {
    resources.addString("${SETTINGS_ENTRY_KEY}_title", label)
    listOf("settings_fragment", "settings_fragment_cairo")
        .filter { resources.exists("xml", it) }
        .forEach { name ->
            resources.editXml("xml", name) {
                val row = createElement("Preference").apply {
                    this["android:key"] = "${SETTINGS_ENTRY_KEY}_key"
                    this["android:title"] = "@string/${SETTINGS_ENTRY_KEY}_title"
                    appendChild(createElement("intent").apply { opensSettings() })
                }
                val first = root.children.firstOrNull()
                if (first != null) root.insertBefore(row, first) else root.appendChild(row)
            }
        }
}
