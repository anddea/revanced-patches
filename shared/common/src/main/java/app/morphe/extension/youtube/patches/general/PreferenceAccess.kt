@file:JvmName("PreferenceAccess")

package app.morphe.extension.youtube.patches.general

import android.graphics.drawable.Drawable
import app.reseam.runtime.Export

@Export
external fun findPreference(group: Any, key: String): Any?

@Export
external fun preferences(group: Any): List<Any?>

@Export
external fun isPreference(value: Any?): Boolean

@Export
external fun preferenceKey(preference: Any): String?

@Export
external fun setIconSpaceReserved(preference: Any, reserved: Boolean)

@Export
external fun setIconResource(preference: Any, resourceId: Int)

@Export
external fun setIcon(preference: Any, icon: Drawable?)
