/*
 * Portions of this file are adapted from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.music.utils.sponsorblock

import app.morphe.patches.music.utils.resourceid.inlineTimeBarAdBreakMarkerColor
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.points

/** Matches {@code MusicPlaybackControlsTimeBar.draw(Canvas)} for compact-player markers. */
internal val MusicPlaybackControlsTimeBarDrawFingerprint = method("MusicPlaybackControlsTimeBarDrawFingerprint") {
    custom { owner.endsWith("/MusicPlaybackControlsTimeBar;") }
    name("draw")
    returns("V")
}

/** Matches {@code MusicPlaybackControlsTimeBar.onMeasure(int, int)} to locate its track rect. */
internal val MusicPlaybackControlsTimeBarOnMeasureFingerprint = method("MusicPlaybackControlsTimeBarOnMeasureFingerprint") {
    custom { owner.endsWith("/MusicPlaybackControlsTimeBar;") }
    name("onMeasure")
    returns("V")
}

internal val SeekBarConstructorFingerprint = method("SeekBarConstructorFingerprint") {
    returns("V")
    literals(inlineTimeBarAdBreakMarkerColor)
}

internal val RectangleFieldInvalidatorFingerprint = method("RectangleFieldInvalidatorFingerprint") {
    inClass(classTarget("SeekBarConstructorFingerprint class") { SeekBarConstructorFingerprint.method.classDef })
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE
    )
    custom { instructions.any { it.methodRef?.name == "invalidate" } }
}

internal const val RECT = "Landroid/graphics/Rect;"

internal val rectangleFieldInvalidatorInvalidates =
    RectangleFieldInvalidatorFingerprint.points { where { methodRef?.name == "invalidate" } }

internal val SeekbarOnDrawFingerprint = method("SeekbarOnDrawFingerprint") {
    inClass(classTarget("SeekBarConstructorFingerprint class") { SeekBarConstructorFingerprint.method.classDef })
    name("onDraw")
}

internal val seekbarOnDrawRound = SeekbarOnDrawFingerprint.point { where { methodRef?.name == "round" } }

internal val seekbarOnDrawCircles = SeekbarOnDrawFingerprint.points { where { methodRef?.name == "drawCircle" } }

internal val musicPlaybackControlsTimeBarRectangles = MusicPlaybackControlsTimeBarOnMeasureFingerprint.points {
    opcode(Opcode.IGET_OBJECT)
    field { type(RECT) }
}
