package app.morphe.patches.music.general.splash

import app.morphe.extension.music.patches.general.bindings.CairoSplashAnimationPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.DISABLE_CAIRO_SPLASH_ANIMATION
import app.morphe.patches.music.utils.playservice.is_7_16_or_greater
import app.morphe.patches.music.utils.playservice.is_7_20_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.mainActivityLaunchAnimation
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

private val SKIPPED_PATH_MOVES = arrayOf(
    Opcode.MOVE, Opcode.MOVE_FROM16, Opcode.MOVE_16,
    Opcode.MOVE_WIDE, Opcode.MOVE_WIDE_FROM16, Opcode.MOVE_WIDE_16,
    Opcode.MOVE_OBJECT, Opcode.MOVE_OBJECT_FROM16, Opcode.MOVE_OBJECT_16,
)

@Suppress("unused")
val cairoSplashAnimationPatch = patch(DISABLE_CAIRO_SPLASH_ANIMATION.title) {
    description(DISABLE_CAIRO_SPLASH_ANIMATION.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        sharedResourceIdPatch,
        versionCheckPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        if (!is_7_16_or_greater) {
            log.warn("\"${DISABLE_CAIRO_SPLASH_ANIMATION.title}\" is not supported in this version. Use YouTube Music 7.16.53 or later.")
            return@execute
        }

        if (!is_7_20_or_greater) {
            cairoSplashAnimationConfigFingerprint.point { literal(CAIRO_SPLASH_ANIMATION_FEATURE_FLAG) }
                .insertLiteralOverride(CairoSplashAnimationPatch.disableCairoSplashAnimation)
        } else {
            // Where the app goes when the animation view is missing: its register moves, then past the animation.
            val withoutAnimation = cairoSplashAnimationConfigFingerprint.point { string("sa_e") }
                .next { invokeVirtual { params(); returns("V") } }
                .next { opcode(*SKIPPED_PATH_MOVES, Opcode.GOTO, Opcode.GOTO_16, Opcode.GOTO_32) }
            cairoSplashAnimationConfigFingerprint.point { literal(mainActivityLaunchAnimation) }
                .previous { invokeVirtual { name("setContentView") } }
                .after {
                    whenFalse(CairoSplashAnimationPatch.disableCairoSplashAnimation(bool(true))) {
                        jumpTo(withoutAnimation)
                    }
                }
        }

        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_disable_cairo_splash_animation")

        DISABLE_CAIRO_SPLASH_ANIMATION.markIncluded()

    }
}
