package app.morphe.extension.shared.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object GlassMenusSettings : SettingsGroup(SharedSettingsStrings) {
    val glassSnackbars by toggle(default = false, key = "revanced_glass_snackbars", takesEffect = TakesEffect.IMMEDIATELY)
    val glassMenus by toggle(default = false, key = "revanced_glass_menus", takesEffect = TakesEffect.IMMEDIATELY)
    val glassMenusOpacity by number(default = 30.0, key = "revanced_glass_menus_opacity", slider = Slider(0.0, 100.0, 5.0, "%"))
    val glassMenusBlur by number(default = 24.0, key = "revanced_glass_menus_blur", slider = Slider(4.0, 60.0, 2.0, "dp"))
    val glassMenusDim by number(default = 20.0, key = "revanced_glass_menus_dim", slider = Slider(0.0, 80.0, 5.0, "%"))
    val glassMenusVideoTint by toggle(default = true, key = "revanced_glass_menus_video_tint")
    val glassMenusVideoRate by choice(
        default = "SMOOTH", key = "revanced_glass_menus_video_rate",
        choices = listOf(
            Choice("REAL_TIME", SharedSettingsStrings.glassMenusVideoRateRealTime),
            Choice("SMOOTH", SharedSettingsStrings.glassMenusVideoRateSmooth),
            Choice("BATTERY_SAVER", SharedSettingsStrings.glassMenusVideoRateBatterySaver),
            Choice("STATIC", SharedSettingsStrings.glassMenusVideoRateStatic),
        ),
    )
}
