package app.morphe.patches.shared.spoof.watchnext

import app.morphe.patches.shared.CLIENT_INFO_CLASS_DESCRIPTOR
import app.morphe.patches.shared.clientTypeFingerprint
import app.morphe.patches.shared.clientTypeFingerprintStringMatch0
import app.morphe.patches.shared.createPlayerRequestBodyFingerprintMatch0
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.patch
import app.reseam.patch.point

fun spoofAppVersionWatchNextPatch(
    block: PatchBuilder.() -> Unit = {},
    patchRequired: () -> Boolean = { false },
    availability: ExtMethod,
    appVersion: ExtMethod,
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch {
    block()

    execute {
        if (patchRequired()) {
            val clientInfoField = clientTypeFingerprint.point {
                opcode(Opcode.IPUT_OBJECT)
                field { type(CLIENT_INFO_CLASS_DESCRIPTOR) }
            }.field()
            val dummyClientVersionRegister = clientTypeFingerprintStringMatch0.instruction.regA
            val clientVersionField = clientTypeFingerprintStringMatch0.next {
                opcode(Opcode.IPUT_OBJECT)
                field { type("Ljava/lang/String;") }
                where { regA == dummyClientVersionRegister }
            }.field()

            // region patch for spoof client body for the '/get_watch' endpoint

            createPlayerRequestBodyFingerprintMatch0.captureAs("clientInfoContainer").after {
                whenTrue(call(availability)) {
                    capture("clientInfoContainer").field(clientInfoField).set(clientVersionField, call(appVersion))
                }
            }

            // endregion
        }

        executeBlock()
    }
}
