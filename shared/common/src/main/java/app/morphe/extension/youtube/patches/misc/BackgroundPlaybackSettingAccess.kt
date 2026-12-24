@file:JvmName("BackgroundPlaybackSettingAccess")

package app.morphe.extension.youtube.patches.misc

import app.reseam.runtime.Export

/** If the background playback setting of YouTube allows background playback now. */
@Export
external fun isBackgroundPlaybackAllowed(setting: Any): Boolean
