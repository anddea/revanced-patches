@file:JvmName("PlaybackInFeedsControllerAccess")

package app.morphe.extension.youtube.patches

import app.reseam.runtime.Export

/** The mode of the 'Playback in feeds' controller of the app. */
@Export
external fun getMode(controller: Any): Int

/** Saves the mode, as the native 'Playback in feeds' setting does. */
@Export
external fun setMode(controller: Any, mode: Int)
