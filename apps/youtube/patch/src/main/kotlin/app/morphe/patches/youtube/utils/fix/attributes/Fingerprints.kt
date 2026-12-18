package app.morphe.patches.youtube.utils.fix.attributes

import app.morphe.patches.youtube.utils.resourceid.ytOutlineMoonZ
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method

/**
 * Tested on YouTube 19.25.xx ~ YouTube 20.02.xx.
 */
internal val setSleepTimerDrawableFingerprint = method("setSleepTimerDrawableFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,      // Context.getResources()
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CONST,               // R.drawable.yt_outline_moon_z_vd_theme_24
        Opcode.INVOKE_VIRTUAL,      // Resources.getDrawable(int)
    )
    literals(ytOutlineMoonZ)
}

internal const val STATS_FOR_NERDS_FEATURE_FLAG = 45673427L

internal val statsForNerdsFeatureFlagFingerprint = method("statsForNerdsFeatureFlagFingerprint") {
    returns("Z")
    literals(STATS_FOR_NERDS_FEATURE_FLAG)
}
