@file:JvmName("SectionListAccess")

package app.morphe.extension.youtube.patches.components

import android.view.View
import app.reseam.runtime.Export

/** The list view of a section list controller, such as the list of the comments panel. */
@Export
external fun listView(sectionList: Any): View?

/**
 * Reloads the list as when its sort order is changed, if the list can be reloaded.
 *
 * @return If the list is reloaded.
 */
@Export
external fun reload(sectionList: Any): Boolean
