@file:JvmName("ToolbarBridge")

package app.morphe.extension.youtube.patches.general

import android.content.Context
import android.graphics.drawable.Drawable
import app.reseam.runtime.Export

/** The drawable the theme attribute [attributeId] references, resolved as the app resolves its header. */
@Export
external fun headerDrawable(context: Context, attributeId: Int): Drawable?

/** Whether [searchTerm] is a search suggestion with an endpoint. */
@Export
external fun isSearchSuggestionEndpoint(searchTerm: Any?): Boolean

/** The endpoint of a search suggestion, see [isSearchSuggestionEndpoint]. */
@Export
external fun searchSuggestionEndpoint(searchTerm: Any): String?
