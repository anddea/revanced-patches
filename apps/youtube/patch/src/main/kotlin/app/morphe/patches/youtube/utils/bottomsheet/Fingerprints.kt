package app.morphe.patches.youtube.utils.bottomsheet

import app.morphe.patches.youtube.utils.resourceid.designBottomSheet
import app.reseam.patch.method

internal val bottomSheetBehaviorFingerprint = method("bottomSheetBehaviorFingerprint") {
    returns("V")
    literals(designBottomSheet)
}
