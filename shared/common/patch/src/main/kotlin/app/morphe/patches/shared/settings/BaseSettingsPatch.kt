package app.morphe.patches.shared.settings

import app.morphe.extension.shared.utils.bindings.BaseThemeUtils
import app.reseam.patch.alwaysReturn
import app.reseam.patch.patch

private const val THEME_FOREGROUND_COLOR = "yt_white1"
private const val THEME_BACKGROUND_COLOR = "yt_black3"

val baseSettingsPatch = patch {
    execute {
        BaseThemeUtils.getThemeLightColorResourceName.target.alwaysReturn(THEME_FOREGROUND_COLOR)
        BaseThemeUtils.getThemeDarkColorResourceName.target.alwaysReturn(THEME_BACKGROUND_COLOR)
    }
}
