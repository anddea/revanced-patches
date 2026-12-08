@file:JvmName("AmbientModeRenderer")

package app.morphe.extension.youtube.patches.player

import app.reseam.runtime.Export

/** An empty Optional of a CinematicContainerRenderer. */
@Export
external fun emptyRenderer(): Any

/** Whether the renderer is not loaded yet, before the /next response. */
@Export
external fun isWaiting(state: Any): Boolean

@Export
external fun loadedState(): Any

/** The renderer an Optional holds, or null. */
@Export
external fun renderer(optional: Any): Any?

@Export
external fun withRenderer(renderer: Any): Any

@Export
external fun parseRenderer(proto: ByteArray): Any

@Export
external fun hasBits(renderer: Any): Int

@Export
external fun setHasBits(renderer: Any, hasBits: Int)

/** The has-bit of the presentation style (field 3). */
@Export
external fun presentationStyleHasBit(): Int

@Export
external fun setPresentationStyle(renderer: Any, style: Int)

/** The config (field 4), or null. */
@Export
external fun config(renderer: Any): Any?

/** Sets ambient mode on by default (config field 11), used if the flyout menu toggle was never changed. */
@Export
external fun setEnabledByDefault(config: Any, enabled: Boolean)
