package app.morphe.patches.youtube.utils.bottomsheet

import app.morphe.extension.youtube.patches.utils.bindings.BottomSheetHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_34_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

val bottomSheetHookPatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        if (!is_20_34_or_greater) {
            val bottomSheetClass = classTarget("bottomSheetClass") { bottomSheetBehaviorFingerprint.method.classDef }

            bottomSheetClass.method("onAttachedToWindow")
                .point { invoke(Opcode.INVOKE_SUPER) { name("onAttachedToWindow") } }
                .after { call(BottomSheetHookPatch.onAttachedToWindow) }
            bottomSheetClass.method("onDetachedFromWindow").before { call(BottomSheetHookPatch.onDetachedFromWindow) }
        }
    }
}
