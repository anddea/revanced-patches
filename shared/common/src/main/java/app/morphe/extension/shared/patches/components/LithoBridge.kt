@file:JvmName("LithoBridge")

package app.morphe.extension.shared.patches.components

import app.reseam.runtime.Export
import java.nio.ByteBuffer

@Export
external fun addFilters(filters: MutableList<Filter>)

@Export
external fun addLegacyFilters(filters: MutableList<Filter>)

@Export
external fun encodeElement(element: Any?): ByteArray?

@Export
external fun flatBuffer(element: Any?): ByteBuffer?

/** Table position within the shared FlatBuffer backing allocation, or -1 when unavailable. */
@Export
external fun flatBufferPosition(element: Any?): Int
