@file:JvmName("PlaylistEditResponses")

package app.morphe.extension.youtube.patches

import app.reseam.runtime.Export
import com.google.protobuf.MessageLite

/** Parses a playlist edit response with the protobuf class of the app. */
@Export
external fun parse(bytes: ByteArray): MessageLite
