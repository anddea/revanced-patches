/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2556
 * https://github.com/MorpheApp/morphe-patches/pull/5141
 * Modified for the RVX Reseam runtime, 2026.
 * See NOTICE for GPLv3 Section 7 terms.
 */
package app.morphe.patches.music.misc.album

import app.morphe.extension.music.patches.album.bindings.PlayAlbumSongsPatch
import app.morphe.patches.music.interaction.downloads.ResolveCommandFingerprint
import app.morphe.patches.music.interaction.downloads.protoDefaultInstance
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch

private const val REGISTRY = "Lcom/google/protobuf/ExtensionRegistryLite;"

/** Morphe's queue and command rewrite, enabled by the Play album songs preference. */
internal val playAlbumSongsQueuePatch = patch {
    dependsOn(sharedExtensionPatch, fixProtoLibraryPatch)
    execute {
        val parser = ProtobufClassParseByteArrayWithRegistryFingerprint
        val messageClass = parser.parameterTypes.first()
        val responseClass = albumWatchNextModelConstructor.parameterTypes.single()
        val commandClass = ResolveCommandFingerprint.parameterTypes.first()
        val defaultResponse = protoDefaultInstance(responseClass)
        val defaultCommand = protoDefaultInstance(commandClass)

        PlayAlbumSongsPatch.serializeMessage.implement {
            returnValue(param(0).cast(messageClass).callVirtual(messageClass, "toByteArray", "()[B"))
        }
        PlayAlbumSongsPatch.parseMessage.implement {
            returnValue(call(parser, param(0).cast(messageClass), param(1), param(2).cast(REGISTRY)))
        }
        PlayAlbumSongsPatch.extensionRegistry.implement {
            returnValue(callStatic(REGISTRY, "getGeneratedRegistry", "()$REGISTRY"))
        }
        PlayAlbumSongsPatch.watchNextResponseDefaultInstance.implement { returnValue(staticField(defaultResponse)) }
        PlayAlbumSongsPatch.commandDefaultInstance.implement { returnValue(staticField(defaultCommand)) }

        // Rewrite before the app constructs its queue model, including offline responses.
        albumWatchNextModelConstructor.before {
            param(0).assign(PlayAlbumSongsPatch.rewriteWatchNextResponse(param(0)).cast(responseClass))
        }
        // Prefetch album pages and replace tapped tracks before playback starts.
        ResolveCommandFingerprint.before {
            param(0).assign(PlayAlbumSongsPatch.overrideCommand(param(0)).cast(commandClass))
        }
    }
}

private val albumWatchNextModelConstructor = method("albumWatchNextModelConstructor") {
    name("<init>")
    returns("V")
    paramsLike("L")
    literals(51779735L)
    custom { "Landroid/os/Parcelable;" in classDef.interfaces }
}
