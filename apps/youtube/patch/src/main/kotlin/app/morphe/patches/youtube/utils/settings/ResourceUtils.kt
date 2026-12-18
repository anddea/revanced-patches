package app.morphe.patches.youtube.utils.settings

import app.morphe.patches.youtube.utils.compatibility.Constants.YOUTUBE_PACKAGE_NAME
import app.reseam.patch.PatchRuntime

internal const val YOUTUBE_SETTINGS = "settings_fragment"
internal const val YOUTUBE_CAIRO_SETTINGS = "settings_fragment_cairo"
internal const val YOUTUBE_LEGACY_SETTINGS = "settings_fragment_legacy"

/** Points the intents of YouTube's settings screens at the app renamed to [newPackageName]. */
internal fun PatchRuntime.updatePackageName(newPackageName: String) =
    listOf(YOUTUBE_SETTINGS, YOUTUBE_CAIRO_SETTINGS, YOUTUBE_LEGACY_SETTINGS)
        .filter { resources.exists("xml", it) }
        .forEach { name ->
            resources.editXml("xml", name) {
                findByTag("intent").forEach { intent ->
                    val targetPackage = intent["android:targetPackage"] ?: return@forEach
                    if (targetPackage.startsWith(YOUTUBE_PACKAGE_NAME)) {
                        intent["android:targetPackage"] = newPackageName + targetPackage.removePrefix(YOUTUBE_PACKAGE_NAME)
                    }
                }
            }
        }
