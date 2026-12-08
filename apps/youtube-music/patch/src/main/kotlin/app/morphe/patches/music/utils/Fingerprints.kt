package app.morphe.patches.music.utils

import app.morphe.patches.music.utils.resourceid.varispeedUnavailableTitle
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal const val ACTION_BAR_POSITION_FEATURE_FLAG = 45658717L

internal val actionBarPositionFeatureFlagFingerprint = methods("actionBarPositionFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(ACTION_BAR_POSITION_FEATURE_FLAG)
}

internal val pendingIntentReceiverFingerprint = method("pendingIntentReceiverFingerprint") {
    returns("V")
    stringsStartingWith("YTM Dislike")
    stringsContaining("YTM Dislike", "YTM Next", "YTM Previous")
    custom { owner.endsWith("/PendingIntentReceiver;") }
}

internal val playbackSpeedBottomSheetFingerprint = methods("playbackSpeedBottomSheetFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    stringsStartingWith("PLAYBACK_RATE_MENU_BOTTOM_SHEET_FRAGMENT")
}

internal val playbackRateBottomSheetClassFingerprint = method("playbackRateBottomSheetClassFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(varispeedUnavailableTitle)
}

internal val playbackSpeedFingerprint = methods("playbackSpeedFingerprint") {
    inClass(classTarget("playbackSpeedParentFingerprint class") { playbackSpeedParentFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.CONST_HIGH16,
        Opcode.INVOKE_VIRTUAL
    )
}

internal val playbackSpeedFingerprintMatch2 = playbackSpeedFingerprint.single().point {
    opcode(Opcode.CHECK_CAST)
    then { opcode(Opcode.CONST_HIGH16) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
}

internal val playbackSpeedParentFingerprint = method("playbackSpeedParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    params()
    stringsStartingWith("BT metadata: %s, %s, %s")
}
