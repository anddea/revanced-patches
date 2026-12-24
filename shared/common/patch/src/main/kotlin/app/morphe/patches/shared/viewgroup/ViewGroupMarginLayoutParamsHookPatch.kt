package app.morphe.patches.shared.viewgroup

import app.morphe.extension.shared.utils.bindings.Utils
import app.reseam.patch.before
import app.reseam.patch.patch

val viewGroupMarginLayoutParamsHookPatch = patch {
    execute {
        Utils.hideViewGroupByMarginLayoutParams.target.before {
            call(viewGroupMarginFingerprint, param(0), int(0), int(0))
        }
    }
}
