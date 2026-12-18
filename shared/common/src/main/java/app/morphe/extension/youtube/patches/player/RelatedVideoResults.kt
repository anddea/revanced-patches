@file:JvmName("RelatedVideoResults")

package app.morphe.extension.youtube.patches.player

import app.reseam.runtime.Export

/** The contents of the results of a watch-next response, a protobuf list. */
@Export
external fun contents(results: Any): Any

@Export
external fun setContents(results: Any, contents: Any)

/** Empty continuations, so the app does not request more related videos. */
@Export
external fun clearContinuations(results: Any)

/** What the protobuf list's boolean check returns. A list it returns true for is left alone. */
@Export
external fun skipsCopy(contents: Any): Boolean

@Export
external fun mutableCopy(contents: Any): List<Any>

/** Replaces the item section renderer of a contents item with its default instance. */
@Export
external fun clearItemSection(item: Any)

/** Replaces the shelf renderer of a contents item with its default instance. */
@Export
external fun clearShelf(item: Any)
