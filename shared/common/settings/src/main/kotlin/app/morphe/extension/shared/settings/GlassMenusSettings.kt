package app.morphe.extension.shared.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object GlassMenusSettings : SettingsGroup(SharedSettingsStrings) {
    val glassMenus by toggle(default = false, key = "morphe_glass_menus", takesEffect = TakesEffect.IMMEDIATELY)
    val glassMenusOpacity by number(default = 30.0, key = "morphe_glass_menus_opacity", slider = Slider(0.0, 100.0, 5.0, "%"))
    val glassMenusBlur by number(default = 24.0, key = "morphe_glass_menus_blur", slider = Slider(4.0, 60.0, 2.0, "dp"))
    val glassMenusDim by number(default = 20.0, key = "morphe_glass_menus_dim", slider = Slider(0.0, 80.0, 5.0, "%"))
}
