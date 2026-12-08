@file:JvmName("NativeDownloadsBridge")

package app.morphe.extension.music.patches.downloads

import app.reseam.runtime.Export

/** Parses [bytes] as a message of the type of [defaultInstance], with the generated extension registry. */
@Export
external fun parseMessage(defaultInstance: Any, bytes: ByteArray): Any?

@Export
external fun playerResponse(playerResponseModel: Any): Any?

@Export
external fun playerResponseModelFromBytes(bytes: ByteArray, time: Long): Any?
