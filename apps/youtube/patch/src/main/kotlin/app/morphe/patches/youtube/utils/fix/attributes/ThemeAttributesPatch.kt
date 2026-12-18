package app.morphe.patches.youtube.utils.fix.attributes

import app.morphe.patches.shared.inlinedFeatureFlagReads
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.playservice.is_19_25_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_32_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.patch
import app.reseam.patch.point

val themeAttributesPatch = patch {
    dependsOn(
        sharedResourceIdPatch,
        versionCheckPatch,
    )

    execute {
        if (!is_19_25_or_greater) {
            return@execute
        }

        /**
         * There is a warning in the logcat of an unpatched YouTube 19.25.39+:
         *
         * Drawable com.google.android.youtube:drawable/yt_outline_moon_z_vd_theme_24 has unresolved theme attributes! Consider using Resources.getDrawable(int, Theme) or Context.getDrawable(int).
         * java.lang.RuntimeException
         * 	at android.content.res.Resources.getDrawable(Resources.java:857)
         *
         * According to [stackoverflow](https://stackoverflow.com/questions/28932306/logcat-says-resource-has-unresolved-theme-attributes),
         * Replace [Resources.getDrawable(int)] with [Context.getDrawable(int)].
         */
        if (!is_20_32_or_greater) {
            val getDrawable = setSleepTimerDrawableFingerprint.point {
                invokeVirtual { owner("Landroid/content/Context;"); name("getResources"); params(); returns("Landroid/content/res/Resources;") }
                then { opcode(Opcode.MOVE_RESULT_OBJECT) }
                then { opcode(Opcode.CONST) }
                then {
                    invokeVirtual {
                        owner("Landroid/content/res/Resources;")
                        name("getDrawable")
                        params("I")
                        returns("Landroid/graphics/drawable/Drawable;")
                    }
                }
            }
            val code = getDrawable.method.method
            val getDrawableIndex = getDrawable.index
            val getResourcesIndex = getDrawableIndex - 3
            val contextRegister = code.instructions[getResourcesIndex].invokeRegisters!![0]
            val identifierRegister = code.instructions[getDrawableIndex].invokeRegisters!![1]

            // A code block can only redirect the call to an extension, which has no theme of the caller's context.
            code.replaceInstruction(
                getDrawableIndex,
                buildInstructions {
                    invokeVirtual(
                        "Landroid/content/Context;",
                        "getDrawable",
                        "(I)Landroid/graphics/drawable/Drawable;",
                        contextRegister,
                        identifierRegister,
                    )
                }.single()
            )
            code.removeInstructions(getResourcesIndex, 2)
        }

        /**
         * If playback starts late, the app may force close when 'Stats for nerds' is open.
         * (Unpatched YouTube issue)
         */
        if (is_20_04_or_greater) {
            statsForNerdsFeatureFlagFingerprint.point { literal(STATS_FOR_NERDS_FEATURE_FLAG) }.insertLiteralOverride(false)

            // YouTube 21.39 also inlines the flag into the stats for nerds text builder.
            inlinedFeatureFlagReads(STATS_FOR_NERDS_FEATURE_FLAG).forEach { overrideResult { bool(false) } }
        }
    }
}
