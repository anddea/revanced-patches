@file:JvmName("SettingsMenuPreferences")

package app.morphe.extension.shared.patches

import app.reseam.runtime.Export

@Export
external fun preferences(group: Any): List<*>

@Export
external fun isPreferenceGroup(preference: Any): Boolean

@Export
external fun preferenceTexts(preference: Any): List<CharSequence?>

@Export
external fun isVisible(preference: Any): Boolean

@Export
external fun setVisible(preference: Any, visible: Boolean)
