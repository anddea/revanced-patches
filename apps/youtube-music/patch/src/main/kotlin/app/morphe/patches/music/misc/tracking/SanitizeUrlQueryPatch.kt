package app.morphe.patches.music.misc.tracking

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.SANITIZE_SHARING_LINKS
import app.morphe.patches.music.utils.playservice.is_8_05_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.misc.privacy.hookQueryParameters
import app.morphe.patches.shared.misc.privacy.sanitizeSharingLinksPatch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val sanitizeUrlQueryPatch = sanitizeSharingLinksPatch(
    SANITIZE_SHARING_LINKS.title,
    SANITIZE_SHARING_LINKS.summary,
    block = {
        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

        dependsOn(
            settingsPatch,
            versionCheckPatch,
        )

        settings(musicSettings) { rows.sections() }
    },
    executeBlock = {
        if (is_8_05_or_greater) {
            imageShareLinkFormatterFingerprint.point { string("android.intent.extra.TEXT") }
                .next { invokeVirtual { owner("Landroid/content/Intent;"); name("putExtra") } }
                .hookQueryParameters()
        }

        rows.addSwitchPreference(CategoryType.MISC, "revanced_sanitize_sharing_links")
        rows.addSwitchPreference(CategoryType.MISC, "revanced_replace_music_with_youtube")

        SANITIZE_SHARING_LINKS.markIncluded()
    }
)
