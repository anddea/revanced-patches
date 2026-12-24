/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.music.interaction.downloads

import app.morphe.extension.music.patches.bindings.DownloadsPatch
import app.morphe.extension.music.patches.downloads.bindings.NativeDownloadsBridge
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.fix.streamingdata.spoofStreamingDataPatch
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.textcomponent.hookSpannableStringResult
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.reseam.patch.FieldTarget
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private const val SONG_MENU_FILTER =
    "Lapp/morphe/extension/music/patches/components/SongMenuFilter;"
private const val PLAYLIST_PAGE_FILTER =
    "Lapp/morphe/extension/music/patches/components/PlaylistPageFilter;"
private const val EXTENSION_REGISTRY = "Lcom/google/protobuf/ExtensionRegistryLite;"

/**
 * @return The default instance field of a proto message, which the message is parsed with.
 */
internal fun protoDefaultInstance(messageType: String): FieldTarget =
    klass(messageType).method("<clinit>")
        .point { opcode(Opcode.SPUT_OBJECT); field { owner(messageType); type(messageType) } }
        .field()

/** Ports Morphe's offline engine hooks while leaving the local downloader available as a fallback. */
val nativeDownloadsPatch = patch {
    dependsOn(versionCheckPatch, sharedExtensionPatch, fixProtoLibraryPatch, textComponentPatch, lithoFilterPatch, spoofStreamingDataPatch)
    execute {
        // Older offline-player responses do not match Morphe's native download hooks.
        if (!is_7_25_or_greater) {
            log.warn("Native downloads require YouTube Music 7.25 or later; using the configured downloader.")
            return@execute
        }
        DownloadsPatch.isPatchIncluded.target.alwaysReturn(true)

        NativeDownloadsBridge.parseMessage.implement {
            returnValue(
                call(
                    ProtobufClassParseByteArrayWithRegistryFingerprint,
                    param(0).cast(ProtobufClassParseByteArrayWithRegistryFingerprint.parameterTypes[0]),
                    param(1),
                    callStatic(EXTENSION_REGISTRY, "getGeneratedRegistry", "()$EXTENSION_REGISTRY"),
                )
            )
        }

        // Captures the localized download button label from Litho text creation.
        hookSpannableStringResult(DownloadsPatch.onLithoTextLoaded)

        // Finds the song of a menu, for the menu Download of accounts offered Premium.
        addLithoFilter(SONG_MENU_FILTER)

        // Finds the playlist or album of a page, for the page and menu Download.
        addLithoFilter(PLAYLIST_PAGE_FILTER)

        // Replace premium upsell and offline commands in CommandResolver with native OfflineCommand
        // so songs, albums, and playlists are saved directly by YouTube Music's offline engine.
        ResolveCommandFingerprint.let { resolver ->
            val commandType = resolver.parameterTypes.first()
            val defaultCommand = protoDefaultInstance(commandType)
            resolver.before {
                val command = DownloadsPatch.resolveDownloadCommand(staticField(defaultCommand), param(0), param(1))
                whenNull(command) { returnVoid() }
                param(0).assign(command.cast(commandType))
            }
        }

        // Unlock the offlineability of the songs, albums and playlists the endpoints save.
        listOf(
            MusicOfflineVideoEndpointFingerprintMatch0,
            SaveOfflinePlaylistCallFingerprintMatch0,
        ).forEach { saveCall ->
            val offlineabilityType = saveCall.instruction.methodRef!!.parameterTypes[1]
            val defaultOfflineability = protoDefaultInstance(offlineabilityType)

            // The arguments of the call are the instance, the id, then the offlineability.
            saveCall.captureArgumentAs("offlineability", 2).before {
                val offlineability = capture("offlineability")
                offlineability.assign(
                    DownloadsPatch.unlockOfflineabilityMessage(staticField(defaultOfflineability), offlineability)
                        .cast(offlineabilityType)
                )
            }
        }

        // Save the track instead of showing the Premium upsell of the offline upsell endpoint.
        MusicOfflineUpsellResponseFingerprint.let { upsell ->
            val responseType = MusicOfflineUpsellResponseFingerprintMatch0.instruction.typeRef!!
            val defaultResponse = protoDefaultInstance(responseType)
            val commandField = MusicOfflineUpsellResponseFingerprintMatch2.field()

            upsell.before {
                param(0).assign(
                    DownloadsPatch.replaceOfflineUpsellResponse(
                        staticField(defaultResponse),
                        thisObject.field(commandField),
                        param(0),
                    )
                )
            }
        }

        // Save the track with streams of another client, if the server declines to save the track.
        MusicOfflinePlayerResponseFingerprint.let { offlinePlayerResponse ->
            val playerResponseModelType = offlinePlayerResponse.returnType
            val fromBytes = playerResponseModelFromBytesFingerprint(playerResponseModelType)
            val playerResponseType = playerResponseModelFromBytesFingerprintMatch1(playerResponseModelType)
                .instruction.typeRef!!
            val playerResponseGetter = playerResponseGetterFingerprint(fromBytes.owner, playerResponseType)

            NativeDownloadsBridge.playerResponse.implement {
                returnValue(
                    param(0).cast(playerResponseModelType).callInterface(
                        playerResponseModelType,
                        playerResponseGetter.name,
                        "()$playerResponseType",
                    )
                )
            }
            NativeDownloadsBridge.playerResponseModelFromBytes.implement {
                returnValue(call(fromBytes, param(0), param(1)))
            }

            val errorLogged = offlinePlayerResponse.point { string("Some error occurred when reading from the cache player response") }
            // Older versions cast a future's result to the model instead of calling a method that returns it.
            val playerResponseModel =
                if (offlinePlayerResponse.method.instructions.any { it.methodRef?.returnType == playerResponseModelType })
                    errorLogged.next { resultOf(playerResponseModelType) }
                else errorLogged.next { checkCast(playerResponseModelType) }
            playerResponseModel.captureAs("playerResponseModel").after {
                val playerResponseModel = capture("playerResponseModel")
                playerResponseModel.assign(
                    DownloadsPatch.replaceDeclinedPlayerResponseModel(playerResponseModel).cast(playerResponseModelType)
                )
            }
        }

        // Keep saved tracks playable if the server disables them during background policy refreshes.
        UpdateOfflineVideoPolicyFingerprint.forEach {
            val offlineStateType = parameterTypes[2]
            val defaultOfflineState = protoDefaultInstance(offlineStateType)
            before {
                param(2).assign(
                    DownloadsPatch.replaceDisabledOfflineStateMessage(staticField(defaultOfflineState), param(2))
                        .cast(offlineStateType)
                )
            }
        }

    }
}
