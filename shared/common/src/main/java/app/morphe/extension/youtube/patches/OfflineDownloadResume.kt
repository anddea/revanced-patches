@file:JvmName("OfflineDownloadResume")

package app.morphe.extension.youtube.patches

import app.reseam.runtime.Export

@Export
external fun playlistId(descriptor: Any): String?

@Export
external fun videoId(descriptor: Any): String?

/** The position saved in the Downloads entry of the video in seconds, or -1 when the video is not saved. */
@Export
external fun savedPositionSeconds(worker: Any, videoId: String): Long

@Export
external fun durationSeconds(playerResponse: Any): Int

/** The start time a Downloads card uses for a video of this duration saved at this position. */
@Export
external fun startTimeSeconds(durationSeconds: Long, positionSeconds: Long): Float

@Export
external fun downloadStartTimeMs(descriptor: Any): Long?

@Export
external fun setDownloadStartTimeMs(descriptor: Any, startTimeMs: Long?)

@Export
external fun setStartTime(loadTarget: Any, startTimeMs: Long)
