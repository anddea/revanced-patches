package app.morphe.patches.youtube.general.loadingscreen

import app.reseam.patch.methods

internal const val GRADIENT_LOADING_SCREEN_AB_CONSTANT = 45412406L

internal val useGradientLoadingScreenFingerprint = methods("useGradientLoadingScreenFingerprint") {
    literals(GRADIENT_LOADING_SCREEN_AB_CONSTANT)
}
