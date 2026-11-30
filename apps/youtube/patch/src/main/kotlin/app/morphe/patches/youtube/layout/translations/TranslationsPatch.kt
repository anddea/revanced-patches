package app.morphe.patches.youtube.layout.translations

import app.morphe.patches.shared.translations.APP_LANGUAGES
import app.morphe.patches.shared.translations.baseTranslationsPatch
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.TRANSLATIONS_FOR_YOUTUBE
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.patch


@Suppress("unused")
val translationsPatch = patch(TRANSLATIONS_FOR_YOUTUBE.title) {
    description(TRANSLATIONS_FOR_YOUTUBE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(settingsPatch)



    val selectedStringResources = stringOption(
        key = "selectedStringResources",
        title = YouTubePatchStrings.translationsSelectedStringResources,
        description = YouTubePatchStrings.translationsSelectedStringResourcesDescription,
        default = APP_LANGUAGES.joinToString(", "),
        required = true,
    )

    execute {
        baseTranslationsPatch(options[selectedStringResources])

        TRANSLATIONS_FOR_YOUTUBE.markIncluded()

    }
}
