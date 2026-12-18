package app.morphe.patches.shared.settings

import app.morphe.patches.shared.copyResources
import app.reseam.patch.ResourceScope

/** The drawables and layout the extension's dialogs use in both apps. The host styles reference them. */
fun ResourceScope.addSharedSettingsResources() {
    // Shared with custom branding, which ships it for its icon list too. The checked list item uses it.
    copyResources("shared/custombranding", "drawable", "revanced_settings_custom_checkmark.xml")
    copyResources(
        "shared/settings",
        "drawable",
        "revanced_settings_rounded_corners_background.xml",
        "revanced_settings_search_icon.xml",
        "revanced_settings_search_remove.xml",
    )
    copyResources("shared/settings", "layout", "revanced_custom_list_item_checked.xml")
}
