@file:JvmName("NavigationBridge")

package app.morphe.extension.youtube.patches.general

import app.reseam.runtime.Export
import com.google.protobuf.ExtensionRegistryLite
import com.google.protobuf.MessageLite

/** The app's generated extension registry. Button commands are extensions, lost when parsed without it. */
@Export
external fun generatedRegistry(): ExtensionRegistryLite?

/** Parses [bytes] as the app's message class of [message], with [registry]. */
@Export
external fun parseWithRegistry(message: MessageLite, bytes: ByteArray, registry: ExtensionRegistryLite?): MessageLite?

/** Parses a toolbar button of the app's top bar renderer. */
@Export
external fun parseToolbarButton(bytes: ByteArray): MessageLite

/** Creates a navigation bar item from its proto with the app's item factory, or null. */
@Export
external fun buildPivotBarItem(pivotBarItem: ByteArray): Any?
