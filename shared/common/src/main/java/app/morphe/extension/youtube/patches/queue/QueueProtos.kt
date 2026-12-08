// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("QueueProtos")

package app.morphe.extension.youtube.patches.queue

import app.reseam.runtime.Export
import com.google.protobuf.MessageLite

/** Parses [bytes] as the message type of [prototype], with the app's parser and its generated extension registry. */
@Export
external fun parse(prototype: MessageLite, bytes: ByteArray): MessageLite
