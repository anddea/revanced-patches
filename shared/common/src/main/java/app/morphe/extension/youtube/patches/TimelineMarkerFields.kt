@file:JvmName("TimelineMarkerFields")

package app.morphe.extension.youtube.patches

import app.reseam.runtime.Export

@Export
external fun startMillis(timelineMarker: Any): Long

@Export
external fun endMillis(timelineMarker: Any): Long

@Export
external fun title(timelineMarker: Any): CharSequence?
