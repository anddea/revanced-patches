package app.morphe.patches.youtube.layout.theme

import app.morphe.extension.youtube.patches.utils.bindings.DrawableColorPatch
import app.morphe.patches.shared.drawable.addDrawableColorHook
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.patch

private const val SPLASH_SCREEN_COLOR_NAME = "splashScreenColor"
private const val SPLASH_SCREEN_COLOR_ATTRIBUTE = "?attr/$SPLASH_SCREEN_COLOR_NAME"
private const val LAUNCHER_THEME = "Base.Theme.YouTube.Launcher"

val sharedThemePatch = patch {
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(drawableColorHookPatch, versionCheckPatch)

    execute {
        addDrawableColorHook(DrawableColorPatch.getLithoColor)

        // The launch screen takes the background color of the theme.
        resources.addAttr(SPLASH_SCREEN_COLOR_NAME, "reference|color")
        mapOf(
            "$LAUNCHER_THEME.Dark" to "@color/yt_black1",
            "$LAUNCHER_THEME.Cairo.Dark" to "@color/yt_black1",
            "$LAUNCHER_THEME.Light" to "@color/yt_white1",
            "$LAUNCHER_THEME.Cairo.Light" to "@color/yt_white1",
        ).filterKeys { resources.styleItems(it) != null }.forEach { (theme, color) ->
            resources.styleIn(theme, "") { this[SPLASH_SCREEN_COLOR_NAME] = color }
        }
        listOf(LAUNCHER_THEME, "$LAUNCHER_THEME.Cairo").filter { resources.styleItems(it, "v31") != null }.forEach { theme ->
            resources.styleIn(theme, "v31") { this["android:windowSplashScreenBackground"] = SPLASH_SCREEN_COLOR_ATTRIBUTE }
        }

        resources.names("style")
            .filter { it.startsWith(LAUNCHER_THEME) }
            .mapNotNull { resources.styleItems(it)?.get("android:windowBackground") }
            .map { it.split("/")[1] }
            .distinct()
            .forEach { launchScreen ->
                resources.files("drawable", launchScreen)
                    .filter { it.qualifiers == "" || it.qualifiers == "sw600dp" }
                    .forEach { file ->
                        files.editXml(file.path) {
                            val layer = findByTag("layer-list").first().children.firstOrNull { it["android:drawable"] != null }
                                ?: error("Failed to modify launch screen")
                            layer["android:drawable"] = SPLASH_SCREEN_COLOR_ATTRIBUTE
                        }
                    }
            }
    }
}
