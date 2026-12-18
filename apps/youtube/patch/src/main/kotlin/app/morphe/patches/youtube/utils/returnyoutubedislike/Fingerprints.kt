package app.morphe.patches.youtube.utils.returnyoutubedislike

import app.morphe.patches.shared.ANYWHERE
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal val DislikeFingerprint = method("DislikeFingerprint") {
    returns("V")
    strings("like/dislike")
}

internal val EndpointServiceNameFingerprint = method("EndpointServiceNameFingerprint") {
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    strings("serviceName")
    custom {
        info.accessFlags.toInt() == (AccessFlags.PROTECTED or AccessFlags.FINAL) &&
                returnType.startsWith("L") &&
                instructions.any {
                    it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.let { field ->
                        field.definingClass == owner && field.fieldType == "Ljava/lang/String;"
                    } == true
                }
    }
}

internal val EndpointServiceNameFingerprintMatch1 = EndpointServiceNameFingerprint.point {
    string("serviceName")
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(EndpointServiceNameFingerprint.owner); type("Ljava/lang/String;") }
    }
}

internal fun likeEndpointParserFingerprint(definingClass: String) = method("likeEndpointParserFingerprint") {
    inClass(klass(definingClass))
    returns("V")
    strings("")
    custom {
        instructions[0].opcode == Opcode.SGET_OBJECT &&
                instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.definingClass == owner }
    }
}

internal fun likeEndpointParserFingerprintMatch1(fingerprint: MethodTarget, definingClass: String) =
    fingerprint.point {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(definingClass) }
    }

internal fun requestParameterCheckFingerprint(definingClass: String) = method("requestParameterCheckFingerprint") {
    inClass(klass(definingClass))
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    calls { owner("Ljava/lang/String;"); name("isEmpty"); params(); returns("Z") }
    accesses { type("Ljava/lang/String;") }
    custom { info.accessFlags.toInt() == (AccessFlags.PROTECTED or AccessFlags.FINAL) }
}

internal fun requestParameterCheckFingerprintMatch2(fingerprint: MethodTarget) =
    fingerprint.point {
        // playlistId
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
        then(within = ANYWHERE) {
            invoke(Opcode.INVOKE_VIRTUAL) { owner("Ljava/lang/String;"); name("isEmpty"); params(); returns("Z") }
        }
        // videoId
        then(within = ANYWHERE) {
            opcode(Opcode.IGET_OBJECT)
            field { type("Ljava/lang/String;") }
        }
    }

/**
 * This fingerprint is compatible with YouTube v18.30.xx+
 */
internal val RollingNumberMeasureAnimatedTextFingerprint = method("RollingNumberMeasureAnimatedTextFingerprint") {
    calls { owner("Landroid/text/TextPaint;"); name("measureText"); params("[C", "I", "I"); returns("F") }
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.ADD_FLOAT_2ADDR, // measuredTextWidth
        Opcode.ADD_INT_LIT8,
        Opcode.GOTO,
    )
}

internal val RollingNumberMeasureAnimatedTextFingerprintMatch4 = RollingNumberMeasureAnimatedTextFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.ADD_FLOAT_2ADDR) }
    then { opcode(Opcode.ADD_INT_LIT8) }
    then { opcode(Opcode.GOTO) }
}

internal val RollingNumberMeasureTextParentFingerprint = method("RollingNumberMeasureTextParentFingerprint") {
    returns("Ljava/lang/String;")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("RollingNumberFontProperties{paint=")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

// The patch resolves this against the class of RollingNumberMeasureTextParentFingerprint.
internal val RollingNumberMeasureStaticLabelFingerprint = method("RollingNumberMeasureStaticLabelFingerprint") {
    inClass(classTarget("RollingNumberMeasureTextParentFingerprint class") { RollingNumberMeasureTextParentFingerprint.method.classDef })
    returns("F")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/String;")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.RETURN,
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val RollingNumberMeasureStaticLabelFingerprintMatch0 = RollingNumberMeasureStaticLabelFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.RETURN) }
}.previous { opcode(Opcode.IGET_OBJECT) }

/**
 * This fingerprint is compatible with YouTube v18.29.38+
 */
internal val RollingNumberSetterFingerprint = method("RollingNumberSetterFingerprint") {
    stringsStartingWith("RollingNumberType required properties missing! Need")
    opcode(Opcode.CHECK_CAST)
    custom {
        instructions.any {
            it.opcode == Opcode.CONST_STRING &&
                    it.stringValue?.startsWith("RollingNumberType required properties missing! Need") == true
        }
    }
}

internal val RollingNumberSetterFingerprintMatch0 = RollingNumberSetterFingerprint.point {
    opcode(Opcode.CHECK_CAST)
}

internal const val LITHO_NEW_TEXT_COMPONENT_FEATURE_FLAG = 45675738L

internal val TextComponentFeatureFlagFingerprint = method("TextComponentFeatureFlagFingerprint") {
    flags(AccessFlags.FINAL)
    returns("Z")
    params()
    literals(LITHO_NEW_TEXT_COMPONENT_FEATURE_FLAG)
    custom { info.accessFlags.toInt() == AccessFlags.FINAL }
}
