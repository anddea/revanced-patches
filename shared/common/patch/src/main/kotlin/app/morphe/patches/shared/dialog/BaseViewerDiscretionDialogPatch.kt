package app.morphe.patches.shared.dialog

import app.morphe.extension.youtube.patches.bindings.RemoveViewerDiscretionDialogPatch
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo

/**
 * @param confirmDialog `(Landroid/app/AlertDialog;)V`, called once the legacy dialog is shown.
 * @param confirmDialogAgeVerified `(Landroid/app/AlertDialog;)V`, called once the age verified dialog is shown.
 */
fun baseViewerDiscretionDialogPatch(
    confirmDialog: ExtMethod,
    confirmDialogAgeVerified: ExtMethod? = null,
    isYouTubeMusic: Boolean = false
) = patch {
    if (!isYouTubeMusic) dependsOn(versionCheckPatch)

    execute {
        // Music never runs the YouTube version-check patch, so is_20_21_or_greater is uninitialized there.
        if (!isYouTubeMusic && is_20_21_or_greater && BackgroundPlaybackManagerShortsFingerprint.all.isNotEmpty()) {
            CreateDialogFingerprintMatch3.redirectTo(RemoveViewerDiscretionDialogPatch.confirmDialog)

            CreateModernDialogFingerprintMatch2.redirectTo(RemoveViewerDiscretionDialogPatch.confirmDialogBuilder)
            CreateModernDialogFingerprintMatch0.captureAs("modernDialog").after {
                capture("modernDialog").assign(RemoveViewerDiscretionDialogPatch.disableModernDialog(capture("modernDialog")))
            }

            PlayabilityStatusFingerprint.before { RemoveViewerDiscretionDialogPatch.setPlayabilityStatus(param(0)) }
        } else {
            // 9.40 Music: dialog method is public instead of protected; fall back to the public-access variant.
            val legacyCreateDialog = if (legacyCreateDialogFingerprint.all.isEmpty()) {
                legacyCreateDialogFingerprintPublic
            } else {
                legacyCreateDialogFingerprint.single()
            }
            legacyCreateDialog.hookShowDialog(confirmDialog)

            confirmDialogAgeVerified?.let {
                ageVerifiedFingerprintMatch5.previous { opcode(Opcode.INVOKE_VIRTUAL) }
                    .callee().hookShowDialog(it)
            }
        }
    }
}

private fun MethodTarget.hookShowDialog(hook: ExtMethod) =
    point { invoke { name("show") } }.captureArgumentAs("dialog", 0).after { call(hook, capture("dialog")) }
