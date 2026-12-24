package app.morphe.patches.youtube.utils.lottie

import app.morphe.extension.youtube.patches.utils.bindings.LottieAnimationViewActions
import app.reseam.patch.patch

val lottieAnimationViewHookPatch = patch {
    execute {
        LottieAnimationViewActions.setAnimation.implement {
            param(0).cast(LOTTIE_ANIMATION_VIEW_CLASS_DESCRIPTOR).call(setAnimationFingerprint, param(1))
            returnVoid()
        }
    }
}
