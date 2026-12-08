package app.morphe.patches.shared.ads

import app.morphe.extension.shared.patches.bindings.FullscreenAdsActions
import app.morphe.extension.shared.patches.bindings.FullscreenAdsPatch
import app.morphe.patches.shared.mapping.ResourceType.ID
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.StringRef

/**
 * @param hideVideoAds `()Z`, whether video ads are hidden.
 * @param hideVideoAdsOverride `(Z)Z`, the original flag of the legacy video ads, or false to hide them.
 */
fun adsPatch(
    name: StringRef,
    block: PatchBuilder.() -> Unit = {},
    hideVideoAds: ExtMethod,
    hideVideoAdsOverride: ExtMethod,
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch(name) {
    block()

    dependsOn(resourceMappingPatch)

    execute {
        videoAdsLegacyFingerprint.point { invokeVirtual { returns("V"); params("Z") } }.callee().before {
            param(0).assign(call(hideVideoAdsOverride, param(0)))
        }

        arrayOf(
            playerBytesAdLayoutFingerprint,
            videoAdsFingerprint,
        ).forEach { fingerprint ->
            fingerprint.before { whenTrue(call(hideVideoAds)) { returnVoid() } }
        }

        // non-litho view, used in some old clients
        interstitialsContainerFingerprint.point { literal(getResourceId(ID, "interstitials_container")) }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("view")
            .after { FullscreenAdsPatch.hideFullscreenAds(capture("view")) }

        // litho view, used in 'ShowDialogCommandOuterClass' in innertube
        // It is ideal to check the dialog type and proto buffer before closing the dialog.
        // The proto buffer is checked at the start of the method and the dialog when it is set.
        val dialogClass = showDialogCommandFingerprint.point { invoke { name("show") } }
            .instruction.methodRef!!.definingClass

        showDialogCommandFingerprint.points {
            opcode(Opcode.IPUT_OBJECT)
            field { type(dialogClass) }
        }.all.last().captureAs("dialog", dialogClass).before {
            FullscreenAdsPatch.dismissDialog(capture("dialog"))
        }

        // Disable fullscreen ads
        showDialogCommandFingerprint.before {
            // Used only in very old versions.
            val bytes = if (showDialogCommandFingerprint.parameterTypes.first() == "[B") {
                param(0)
            } else {
                val toByteArray = showDialogCommandFingerprint.point { invoke { name("toByteArray") } }
                    .instruction.methodRef!!
                param(0).callVirtual(toByteArray.definingClass, toByteArray.name, toByteArray.proto)
            }
            FullscreenAdsPatch.checkDialog(bytes)
        }

        // Set close dialog method
        FullscreenAdsActions.closeDialog.implement {
            param(0).cast(customDialogOnBackPressedFingerprint.owner).call(customDialogOnBackPressedFingerprint)
            returnVoid()
        }

        executeBlock()
    }
}
