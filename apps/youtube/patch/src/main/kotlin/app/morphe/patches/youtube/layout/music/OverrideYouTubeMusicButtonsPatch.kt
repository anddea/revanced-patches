/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.music

import app.morphe.extension.youtube.patches.bindings.OverrideYouTubeMusicButtonsPatch
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.OVERRIDE_YOUTUBE_MUSIC_BUTTONS
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch

private const val INTENT = "android.content.Intent"
private const val ACTION_MAIN = "android.intent.action.MAIN"
private const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"

private val rows = SettingsRows()

@Suppress("unused")
val overrideYouTubeMusicButtonsPatch = patch(OVERRIDE_YOUTUBE_MUSIC_BUTTONS.title) {
    description(OVERRIDE_YOUTUBE_MUSIC_BUTTONS.summary)
    dependsOn(settingsPatch)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: HOOK_BUTTONS",
                "SETTINGS: OVERRIDE_YOUTUBE_MUSIC_BUTTONS"
            )
        )
        OVERRIDE_YOUTUBE_MUSIC_BUTTONS.markIncluded()

        bytecode.redirectCalls(INTENT, "setPackage", OverrideYouTubeMusicButtonsPatch.overrideSetPackage)
        bytecode.redirectCalls(INTENT, "setData", OverrideYouTubeMusicButtonsPatch.overrideSetData)
        bytecode.redirectCalls(INTENT, "setComponent", OverrideYouTubeMusicButtonsPatch.overrideSetComponent)
    }
}

@Suppress("unused")
val overrideYouTubeMusicManifestPatch = patch(YouTubePatchStrings.musicAppVisibility) {
    description(YouTubePatchStrings.musicAppVisibilityDescription)
    dependsOn(overrideYouTubeMusicButtonsPatch)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    execute {
        // Only launchable apps are needed here, and QUERY_ALL_PACKAGES additionally exposes
        // OEM media route providers whose route descriptors crash the app when unmarshalled.
        manifest.edit {
            val queries = findByTag("queries")
            val hasLauncherQuery = queries.flatMap { it.children }.any { intent ->
                intent.tag == "intent" &&
                        intent.children.any { it.tag == "action" && it["android:name"] == ACTION_MAIN } &&
                        intent.children.any { it.tag == "category" && it["android:name"] == CATEGORY_LAUNCHER }
            }
            if (hasLauncherQuery) return@edit

            val intent = createElement("intent").apply {
                appendChild(createElement("action").apply { this["android:name"] = ACTION_MAIN })
                appendChild(createElement("category").apply { this["android:name"] = CATEGORY_LAUNCHER })
            }
            queries.firstOrNull()?.appendChild(intent) ?: root.insertBefore(
                createElement("queries").apply { appendChild(intent) },
                findByTag("application").single(),
            )
        }
    }
}
