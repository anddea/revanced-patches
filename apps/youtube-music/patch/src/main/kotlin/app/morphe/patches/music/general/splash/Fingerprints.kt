package app.morphe.patches.music.general.splash

import app.morphe.patches.music.utils.resourceid.mainActivityLaunchAnimation
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method

internal const val CAIRO_SPLASH_ANIMATION_FEATURE_FLAG = 45635386L

/**
 * This fingerprint is compatible with YouTube Music v7.06.53+
 */
internal val cairoSplashAnimationConfigFingerprint = method("cairoSplashAnimationConfigFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/activities/MusicActivity;"))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
    strings("sa_e")
    custom {
        instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "setContentView" } &&
                (containsLiteral(CAIRO_SPLASH_ANIMATION_FEATURE_FLAG) || containsLiteral(mainActivityLaunchAnimation))
    }
}
