@file:JvmName("PlayerActions")

package app.morphe.extension.music.utils

import app.reseam.runtime.Export

@Export
external fun dismissQueue(queueController: Any)

@Export
external fun showPlaybackSpeedFlyoutMenu(playbackRateBottomSheet: Any)

@Export
external fun clickNextButton(controller: Any)

@Export
external fun clickPreviousButton(controller: Any)

@Export
external fun shuffleTracks(shuffleController: Any)
