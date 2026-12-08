package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.toggle

object GeneralSnackBarSettings : SettingsGroup(YouTubeSettingsStrings) {
    val hideSnackBar by toggle(default = false, key = "revanced_hide_snack_bar")
    val hideServerSideSnackBar by
        toggle(default = false, key = "revanced_hide_server_side_snack_bar")
    val changeServerSideSnackBarBackground by
        toggle(default = false, key = "revanced_change_server_side_snack_bar_background")
    val invertSnackBarTheme by toggle(default = false, key = "revanced_invert_snack_bar_theme")
}
