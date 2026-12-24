@file:JvmName("VideoInformationActions")

package app.morphe.extension.youtube.shared

import app.reseam.runtime.Export

@Export
external fun seekTo(player: Any, time: Long): Boolean

@Export
external fun seekToRelative(player: Any, time: Long): Boolean

@Export
external fun seekMdxTo(mdxPlayer: Any, time: Long): Boolean

@Export
external fun seekMdxToRelative(mdxPlayer: Any, time: Long): Boolean

@Export
external fun overridePlaybackSpeed(playbackSpeedClass: Any, speed: Float)

@Export
external fun overrideShortsPlaybackSpeed(playbackSpeedShortsClass: Any, speed: Float)

/** Native controller pause bridge, resolved during patching. */
@Export
external fun pauseVideo(player: Any): Boolean

@Export
external fun isPauseVideoSupported(): Boolean
