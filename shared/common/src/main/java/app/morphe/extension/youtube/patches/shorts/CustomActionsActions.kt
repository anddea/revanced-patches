@file:JvmName("CustomActionsActions")

package app.morphe.extension.youtube.patches.shorts

import android.graphics.drawable.Drawable
import app.reseam.runtime.Export

/** Adds a copy of [bottomSheetMenuObject] with the custom action's label, icon and click action to the menu list. */
@Export
external fun addFlyoutMenu(
    bottomSheetMenuClass: Any,
    bottomSheetMenuList: Any,
    bottomSheetMenuObject: Any?,
    label: String,
    drawable: Drawable?,
    onClick: Runnable,
)
