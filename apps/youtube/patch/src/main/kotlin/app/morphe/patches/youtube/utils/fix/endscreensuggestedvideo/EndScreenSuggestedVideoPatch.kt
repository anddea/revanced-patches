package app.morphe.patches.youtube.utils.fix.endscreensuggestedvideo

import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point

val endScreenSuggestedVideoPatch = patch {
    execute {

        /**
         * The reasons why this patch is classified as a patch that fixes a 'bug' are as follows:
         * 1. In YouTube v18.29.38, the end screen suggested video was only shown when the autoplay setting was turned on.
         * 2. Starting from YouTube v18.35.36, the end screen suggested video is shown regardless of whether autoplay setting was turned on or off.
         *
         * This patch changes the end screen suggested video to be shown only when the autoplay setting is turned on.
         * Automatically closing the end screen suggested video is not appropriate as it will disable the autoplay behavior.
         */
        val walker = removeOnLayoutChangeListenerFingerprintMatch1.callee()
        val autoNavStatusMethodName = autoNavStatusFingerprint.name
        val autoNavStatus = walker.point {
            where {
                methodRef?.let {
                    it.returnType == "Z" && it.parameterTypes.isEmpty() && it.name == autoNavStatusMethodName
                } == true
            }
        }
        val autoNavField = autoNavStatus.previous { opcode(Opcode.IGET_OBJECT) }.field("autoNavField")
        val autoNav = autoNavStatus.instruction.methodRef!!
        val isInterface = autoNavStatus.instruction.opcode == Opcode.INVOKE_INTERFACE

        walker.before {
            whenTrue(PlayerPatch.hideEndScreenSuggestedVideo()) {
                // This reference checks whether autoplay is turned on.
                val autoNavObject = thisObject.field(autoNavField)
                val autoplay = if (isInterface) {
                    autoNavObject.callInterface(autoNav.definingClass, autoNav.name, autoNav.proto)
                } else {
                    autoNavObject.callVirtual(autoNav.definingClass, autoNav.name, autoNav.proto)
                }

                // Hide end screen suggested video only when autoplay is turned off.
                whenFalse(autoplay) { returnVoid() }
            }
        }
    }
}
