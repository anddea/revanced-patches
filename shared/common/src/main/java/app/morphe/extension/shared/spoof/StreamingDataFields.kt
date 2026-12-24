@file:JvmName("StreamingDataFields")

package app.morphe.extension.shared.spoof

import app.reseam.runtime.Export
import java.io.IOException

@Export
external fun videoId(videoDetails: Any?): String?

@Export
external fun parsePlayerResponse(bytes: ByteArray): Any?

@Export
external fun streamingData(playerResponse: Any): Any?

@Export
external fun setStreamingData(streamingDataHolder: Any, streamingData: Any)

@Export
external fun playerConfig(playerResponse: Any): Any?

@Export
external fun setPlayerConfig(playerResponse: Any, playerConfig: Any)

@Export
external fun playerConfigBytes(playerConfig: Any): ByteArray

@Export
external fun parsePlayerConfig(bytes: ByteArray): Any

@Export
external fun mediaCommonConfig(playerConfig: Any): Any?

@Export
external fun mediaUstreamerRequestConfig(mediaCommonConfig: Any): Any?

@Export
external fun setMediaUstreamerRequestConfig(mediaCommonConfig: Any, mediaUstreamerRequestConfig: Any)

@Export
external fun remainingBytes(dataSource: Any): Long

@Export
external fun serverErrorException(dataSource: Any): IOException

@Export
external fun priorityTooLowException(): IOException
