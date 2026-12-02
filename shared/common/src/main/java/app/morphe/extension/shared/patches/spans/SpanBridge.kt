@file:JvmName("SpanBridge")

package app.morphe.extension.shared.patches.spans

import app.reseam.runtime.Export

@Export
external fun addFilters(filters: MutableList<Filter>)

@Export
external fun isCustomCharacterStyle(span: Any): Boolean
