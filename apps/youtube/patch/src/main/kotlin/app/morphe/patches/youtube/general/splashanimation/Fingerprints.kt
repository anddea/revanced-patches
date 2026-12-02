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

import app.morphe.patches.youtube.utils.navigation.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val SPLASH_SCREEN_STYLE_LITERAL = 1074339245L // 20.30+
private const val SPLASH_SCREEN_STYLE_LEGACY_LITERAL = 269032877L // 20.29 and lower.

internal val SplashScreenStyleFingerprint = method("SplashScreenStyleFingerprint") {
    inClass(klass(YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
    custom {
        containsLiteral(SPLASH_SCREEN_STYLE_LITERAL) || containsLiteral(SPLASH_SCREEN_STYLE_LEGACY_LITERAL)
    }
}

internal val SplashScreenStyleFingerprintMatch0 = SplashScreenStyleFingerprint.point {
    where { literal == SPLASH_SCREEN_STYLE_LITERAL || literal == SPLASH_SCREEN_STYLE_LEGACY_LITERAL }
}

/**
 * Matches the splash screen visibility checks in the same method as [SplashScreenStyleFingerprint].
 */
internal val ShowSplashScreenFingerprint = method("ShowSplashScreenFingerprint") {
    inClass(klass(YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
    calls { params("I"); returns("Z") }
    opcodeSequence(Opcode.MOVE_RESULT, Opcode.IF_EQZ)
    opcode(Opcode.GOTO, Opcode.IF_NE)
}

internal val ShowSplashScreenFingerprintMatch5 = ShowSplashScreenFingerprint.point {
    invoke(Opcode.INVOKE_STATIC) { params("I"); returns("Z") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQZ) }
    then(within = 3) { opcode(Opcode.GOTO) }
    then { opcode(Opcode.CONST_4, Opcode.CONST_16) }
    then { opcode(Opcode.IF_NE) }
}

internal val ShowSplashScreenFingerprintMatch1 =
    ShowSplashScreenFingerprintMatch5.previous { opcode(Opcode.IF_EQZ) }.previous { opcode(Opcode.MOVE_RESULT) }
