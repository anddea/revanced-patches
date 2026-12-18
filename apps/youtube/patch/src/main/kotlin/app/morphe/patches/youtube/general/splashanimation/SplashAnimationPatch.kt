/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.splashanimation

import app.morphe.extension.youtube.patches.theme.bindings.ThemePatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch

internal val splashScreenAnimationBytecodePatch = patch {
    dependsOn(settingsPatch)

    execute {
        if (!is_20_05_or_greater) return@execute

        // Lottie splash screen exists in earlier versions, but it may not be always on.
        SplashScreenStyleFingerprintMatch0.insertLiteralOverride(ThemePatch.getLoadingScreenType)

        // The splash type compared with the animated type is the one the visibility check reads.
        ShowSplashScreenFingerprintMatch1
            .previous { invoke(Opcode.INVOKE_STATIC) { params("I"); returns("Z") } }
            .captureArgumentAs("splashType", 0)
            .next { opcode(Opcode.CONST_4, Opcode.CONST_16) }
            .captureAs("animatedType", "I")
            .next { opcode(Opcode.IF_NE) }
            .before {
                capture("splashType").assign(
                    ThemePatch.showSplashScreenAnimation(capture("splashType"), capture("animatedType"))
                )
            }

        ShowSplashScreenFingerprintMatch1.overrideResult { ThemePatch.showSplashScreenFlag(it) }
    }
}
