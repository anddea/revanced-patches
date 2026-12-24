/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4149
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.reseam.patch.dex.regA
import app.reseam.patch.patch
import app.reseam.patch.types.Instruction

/**
 * The subtitle window keeps the height of its measure spec if the width mode is EXACTLY,
 * instead of the height mode. Use the height mode for the height.
 */
internal val captionWindowMeasurePatch = patch {
    execute {
        // A code block cannot change the register a branch compares.
        val heightModeRegister = CaptionWindowMeasureFingerprintMatch4.instruction.regA!!
        val branch = CaptionWindowMeasureFingerprintMatch6.instruction as Instruction.Branch2
        CaptionWindowMeasureFingerprint.method.replaceInstruction(
            CaptionWindowMeasureFingerprintMatch6.index,
            Instruction.Branch2(branch.field0.copy(regA = heightModeRegister.toUShort())),
        )
    }
}
