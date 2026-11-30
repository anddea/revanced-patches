package app.morphe.patches.music.layout.translations

import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.TRANSLATIONS_FOR_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.translations.APP_LANGUAGES
import app.morphe.patches.shared.translations.baseTranslationsPatch
import app.reseam.patch.patch


@Suppress("unused")
val translationsPatch = patch(TRANSLATIONS_FOR_YOUTUBE_MUSIC.title) {
    description(TRANSLATIONS_FOR_YOUTUBE_MUSIC.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(settingsPatch)



    val selectedStringResources = stringOption(
        key = "selectedStringResources",
        title = MusicPatchStrings.translationsSelectedStringResources,
        description = MusicPatchStrings.translationsSelectedStringResourcesDescription,
        default = APP_LANGUAGES.joinToString(", "),
        required = true,
    )

    execute {
        baseTranslationsPatch(options[selectedStringResources])

        TRANSLATIONS_FOR_YOUTUBE_MUSIC.markIncluded()

    }
}
