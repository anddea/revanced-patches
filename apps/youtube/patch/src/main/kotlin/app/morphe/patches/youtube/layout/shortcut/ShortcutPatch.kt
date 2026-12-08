package app.morphe.patches.youtube.layout.shortcut

import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_SHORTCUTS
import app.morphe.patches.youtube.utils.playservice.is_19_44_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.patch
import app.reseam.patch.resourceRef

@Suppress("unused")
val shortcutPatch = patch(HIDE_SHORTCUTS.title) {
    description(HIDE_SHORTCUTS.summary)
    enabledByDefault(false)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        versionCheckPatch
    )

    val explore = boolOption(
        key = "explore",
        title = YouTubePatchStrings.hideShortcutsExplore,
        description = YouTubePatchStrings.hideShortcutsExploreDescription,
        default = false,
        required = true
    )

    val subscriptions = boolOption(
        key = "subscriptions",
        title = YouTubePatchStrings.hideShortcutsSubscriptions,
        description = YouTubePatchStrings.hideShortcutsSubscriptionsDescription,
        default = false,
        required = true
    )

    val search = boolOption(
        key = "search",
        title = YouTubePatchStrings.hideShortcutsSearch,
        description = YouTubePatchStrings.hideShortcutsSearchDescription,
        default = false,
        required = true
    )

    val shorts = boolOption(
        key = "shorts",
        title = YouTubePatchStrings.hideShortcutsShorts,
        description = YouTubePatchStrings.hideShortcutsShortsDescription,
        default = true,
        required = true
    )

    execute {
        var shortcutOptions = listOf(
            subscriptions,
            search,
            shorts
        )

        if (!is_19_44_or_greater) {
            shortcutOptions += explore
        }

        val hidden = shortcutOptions.filter { options[it] }.map { "${it.key}-shortcut" }.toSet()
        resources.editXml("xml", "main_shortcuts") {
            val shortcuts = findByTag("shortcut").associateBy { shortcut ->
                val id = shortcut["android:shortcutId"].orEmpty()
                resourceRef(id)?.let { resources.getString(it) } ?: id
            }
            hidden.forEach { id -> (shortcuts[id] ?: error("No shortcut $id")).remove() }
        }

        HIDE_SHORTCUTS.markIncluded()

    }
}
