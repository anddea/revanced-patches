@file:JvmName("VideoUtilsActions")

package app.morphe.extension.youtube.utils

import app.reseam.runtime.Export

@Export
external fun dismissPlayer(dismissPlayerClass: Any)

@Export
external fun enterFullscreenMode(fullscreenActionClass: Any)

@Export
external fun exitFullscreenMode(fullscreenActionClass: Any)

@Export
external fun showPlaybackSpeedFlyoutMenu(playbackRateBottomSheetClass: Any)

@Export
external fun showVideoQualityFlyoutMenu(videoQualityBottomSheetClass: Any)
