package app.morphe.patches.shared.translations

import app.reseam.patch.PatchRuntime

// Array of all possible app languages.
val APP_LANGUAGES = arrayOf(
    "af", "am", "ar", "ar-rXB", "as", "az",
    "b+es+419", "b+sr+Latn", "be", "bg", "bn", "bs",
    "ca", "cs",
    "da", "de",
    "el", "en-rAU", "en-rCA", "en-rGB", "en-rIN", "en-rXA", "en-rXC", "es", "es-rUS", "et", "eu",
    "fa", "fi", "fil-rPH", "fr", "fr-rCA",
    "gl", "gu",
    "hi", "hr", "hu", "hy",
    "id", "in", "is", "it", "iw",
    "ja",
    "ka", "kk", "km", "kn", "ko", "ky",
    "lo", "lt", "lv",
    "mk", "ml", "mn", "mr", "ms", "my",
    "nb", "ne", "nl", "no",
    "or",
    "pa", "pl", "pt", "pt-rBR", "pt-rPT",
    "ro", "ru",
    "si", "sk", "sl", "sq", "sr", "sv", "sw",
    "ta", "te", "th", "tl", "tr",
    "uk", "ur", "uz",
    "vi",
    "zh", "zh-rCN", "zh-rHK", "zh-rTW", "zu",
)

fun PatchRuntime.baseTranslationsPatch(selectedStringResources: String?) {
    val selectedStringResourcesArray = requireNotNull(selectedStringResources) { "Invalid selected string resources." }
        .split(",").map { it.trim() }

    // Filter the app languages to include both versions of locales (with and without 'r', en-rGB and en-GB)
    // and also handle locales with "b+" prefix
    val filteredAppLanguages = (selectedStringResourcesArray + "en").map { language ->
        language.replace("-r", "-").replace("b+", "").replace("+", "-")
    }.toSet()

    // Remove unselected app languages from UI
    if (resources.exists("xml", "locales_config")) {
        resources.editXml("xml", "locales_config") {
            findByTag("locale")
                .filter { it["android:name"].let { name -> name != null && name !in filteredAppLanguages } }
                .forEach { it.remove() }
        }
    }
}
