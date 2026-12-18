package app.morphe.patches.shared.settings

import app.morphe.extension.shared.settings.bindings.AppearancePreviews
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.settings.onOptionImage

/** Shows the icon or theme color each appearance option picks, beside it in the option's dialog. */
fun previewAppearanceOptions(icon: ChoiceSetting, dark: ChoiceSetting, light: ChoiceSetting?, music: Boolean) {
    onOptionImage(icon) { returnValue(AppearancePreviews.launcherIcon(context, value)) }
    onOptionImage(dark) { returnValue(AppearancePreviews.themeSwatch(context, value, bool(false), bool(music))) }
    light?.let { onOptionImage(it) { returnValue(AppearancePreviews.themeSwatch(context, value, bool(true), bool(music))) } }
}
