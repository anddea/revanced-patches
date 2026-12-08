// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.morphe.patches.youtube.interaction.queue

import app.morphe.extension.youtube.patches.queue.bindings.QueuePatch
import app.morphe.extension.youtube.patches.queue.bindings.QueueProtos
import app.morphe.extension.youtube.settings.PlayerMoreButtonsSettings
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayWithRegistryFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.UNLOCK_QUEUE
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.whenEnabled

private const val MESSAGE = "Lcom/google/protobuf/MessageLite;"

private val rows = SettingsRows()

@Suppress("unused")
val unlockQueuePatch = patch(UNLOCK_QUEUE.title) {
    description(UNLOCK_QUEUE.summary)
    dependsOn(sharedExtensionPatch, settingsPatch, videoInformationPatch, fixProtoLibraryPatch, versionCheckPatch)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (!is_20_21_or_greater) {
            log.warn("\"Unlock queue\" is not supported in this version. Use YouTube 20.21 or greater.")
            return@execute
        }

        rows.addPreference(arrayOf("PREFERENCE_SCREEN: VIDEO", "SETTINGS: UNLOCK_QUEUE"))
        UNLOCK_QUEUE.markIncluded()

        // Commands contain extensions, so parse with the generated registry, as upstream does.
        val parser = ProtobufClassParseByteArrayWithRegistryFingerprint
        QueueProtos.parse.implement {
            val registry = callStatic(
                "Lcom/google/protobuf/ExtensionRegistryLite;",
                "getGeneratedRegistry",
                "()Lcom/google/protobuf/ExtensionRegistryLite;",
            )
            returnValue(call(parser, param(0).cast(parser.parameterTypes.first()), param(1), registry))
        }

        MenuCommandResolverFingerprint.before {
            param(0).assign(QueuePatch.unlockMenu(param(0)).cast(MenuCommandResolverFingerprint.parameterTypes.first()))
        }

        // Older releases send only the device ID.
        if (ActiveDevicesSenderFingerprint.parameterTypes.size > 1) {
            // Keep the request params intact even if the app reuses their original register.
            val params = ActiveDevicesSenderFingerprint.reserveLocal("params", "Ljava/lang/String;")
            ActiveDevicesSenderFingerprint.before { local(params).assign(param(1)) }
            ActiveDevicesResponseFingerprint.captureAs("response").after {
                capture("response").assign(QueuePatch.wrap(capture("response"), local(params)))
            }
        }

        val queueContext = QueueContextReadFingerprint.field()
        val queueStateField = QueueStateReadFingerprint.field()
        val queueState = queueStateClass.descriptor

        WatchNextModelConstructorFingerprint.after {
            QueuePatch.watched(thisObject.fieldOfType(QueueInsertResolverFingerprint.parameterTypes.first()))
        }

        val byteString = klass(MESSAGE).classDef.method("toByteString")!!.info.proto.substringAfter(')')
        val byteStringClass = klass(byteString)
        val byteStringBytes = byteStringClass.methods("byteStringBytes") {
            params()
            returns("[B")
        }.single()
        val byteStringCopy = byteStringClass.methods("byteStringCopy") {
            flags(AccessFlags.STATIC)
            params("[B")
            returns(byteString)
            callsMethod { parameterTypes == listOf("[B", "I", "I") }
        }.single()

        val current = QueueInsertResolverFingerprint.reserveLocal("queue context", "[B")
        QueueInsertResolverFingerprint.before {
            whenEnabled(PlayerMoreButtonsSettings.unlockQueue) {
                val receiver = thisObject.field(queueStateField)
                whenInstanceOf(receiver, queueState) {
                    val state = receiver.cast(queueState)
                    val stored = state.field(queueContext)
                    local(current).assign(nullObject)
                    whenTrue(stored.callVirtual(OPTIONAL, "isPresent", "()Z")) {
                        local(current).assign(
                            stored.callVirtual(OPTIONAL, "get", "()Ljava/lang/Object;").cast(byteString).call(byteStringBytes)
                        )
                    }
                    val completed = QueuePatch.complete(local(current))
                    whenNotNull(completed) {
                        state.set(
                            queueContext,
                            callStatic(OPTIONAL, "of", "(Ljava/lang/Object;)$OPTIONAL", call(byteStringCopy, completed)),
                        )
                    }
                }
            }
        }
    }
}
