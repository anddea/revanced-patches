package app.morphe.patches.shared.dialog

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private const val ALERT_DIALOG_BUILDER = "Landroid/app/AlertDialog\$Builder;"

private val setNegativeButton: MethodRefMatch.() -> Unit = {
    owner(ALERT_DIALOG_BUILDER)
    name("setNegativeButton")
    params("I", "Landroid/content/DialogInterface\$OnClickListener;")
    returns(ALERT_DIALOG_BUILDER)
}

private val setOnCancelListener: MethodRefMatch.() -> Unit = {
    owner(ALERT_DIALOG_BUILDER)
    name("setOnCancelListener")
    params("Landroid/content/DialogInterface\$OnCancelListener;")
    returns(ALERT_DIALOG_BUILDER)
}

private val builderCreate: MethodRefMatch.() -> Unit = {
    owner(ALERT_DIALOG_BUILDER)
    name("create")
    params()
    returns("Landroid/app/AlertDialog;")
}

private val dialogShow: MethodRefMatch.() -> Unit = {
    owner("Landroid/app/AlertDialog;")
    name("show")
    params()
    returns("V")
}

private val setIcon: MethodRefMatch.() -> Unit = {
    owner(ALERT_DIALOG_BUILDER)
    name("setIcon")
    params("I")
    returns(ALERT_DIALOG_BUILDER)
}

internal val CreateDialogFingerprint = method("CreateDialogFingerprint") {
    returns("V")
    paramsLike("L", "L", "Ljava/lang/String;")
    calls(setNegativeButton)
    calls(setOnCancelListener)
    calls(builderCreate)
    calls(dialogShow)
}

internal val CreateDialogFingerprintMatch3 = CreateDialogFingerprint.point {
    invoke(block = setNegativeButton)
    then(within = ANYWHERE) { invoke(block = setOnCancelListener) }
    then(within = ANYWHERE) { invoke(block = builderCreate) }
    then(within = ANYWHERE) { invoke(block = dialogShow) }
}

internal val CreateModernDialogFingerprint = method("CreateModernDialogFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    opcode(Opcode.MOVE_RESULT)
    calls(setIcon)
    calls(builderCreate)
}

internal val CreateModernDialogFingerprintMatch2 = CreateModernDialogFingerprint.point {
    opcode(Opcode.MOVE_RESULT)
    then(within = ANYWHERE) { invoke(block = setIcon) }
    then(within = ANYWHERE) { invoke(block = builderCreate) }
}

internal val CreateModernDialogFingerprintMatch0 = CreateModernDialogFingerprint.point { opcode(Opcode.MOVE_RESULT) }

internal val PlayabilityStatusEnumFingerprint = method("PlayabilityStatusEnumFingerprint") {
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    strings(
        "OK",
        "ERROR",
        "UNPLAYABLE",
        "LOGIN_REQUIRED",
        "CONTENT_CHECK_REQUIRED",
        "AGE_CHECK_REQUIRED",
        "LIVE_STREAM_OFFLINE",
        "FULLSCREEN_ONLY",
        "GL_PLAYBACK_REQUIRED",
        "AGE_VERIFICATION_REQUIRED",
    )
}

internal val BackgroundPlaybackManagerShortsFingerprint = methods("BackgroundPlaybackManagerShortsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    paramsLike("L")
    literals(151635310)
}

internal val PlayabilityStatusFingerprint = method("PlayabilityStatusFingerprint") {
    inClass(
        classTarget("BackgroundPlaybackManagerShortsFingerprint class") {
            BackgroundPlaybackManagerShortsFingerprint.all.map { it.method.classDef }.distinct().single()
        }
    )
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    params(PlayabilityStatusEnumFingerprint.owner)
    // There's another similar method that's difficult to identify with a typical fingerprint.
    // Instruction counter is used to identify the target method.
    custom { instructionCount < 10 }
}

internal val ageVerifiedFingerprint = method("ageVerifiedFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "Ljava/util/Map;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID
    )
    stringsContaining(
        "com.google.android.libraries.youtube.rendering.elements.sender_view",
        "com.google.android.libraries.youtube.innertube.endpoint.tag",
        "com.google.android.libraries.youtube.innertube.bundle",
        "com.google.android.libraries.youtube.logging.interaction_logger"
    )
}

internal val ageVerifiedFingerprintMatch5 = ageVerifiedFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.RETURN_VOID) }
}

internal val legacyCreateDialogFingerprint = methods("legacyCreateDialogFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PROTECTED)
    paramsLike("L", "L", "Ljava/lang/String;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IPUT_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL // dialog.show()
    )
}

// YouTube Music 9.40: same body as legacyCreateDialogFingerprint, but the method is public instead of protected.
internal val legacyCreateDialogFingerprintPublic = method("legacyCreateDialogFingerprintPublic") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC)
    paramsLike("L", "L", "Ljava/lang/String;")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IPUT_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL // dialog.show()
    )
}
