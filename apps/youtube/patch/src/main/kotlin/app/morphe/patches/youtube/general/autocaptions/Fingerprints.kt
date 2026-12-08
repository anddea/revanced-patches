/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3566
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.MethodRef

/** Morphe's `fieldAccess(definingClass = "this")`. */
private fun Method.accessesOwnField(opcode: Opcode, type: String? = null) =
    instructions.any { insn ->
        insn.opcode == opcode &&
                insn.fieldRef?.let { it.definingClass == owner && (type == null || typeMatches(it.fieldType, type)) } == true
    }

/** Morphe's `methodCall(definingClass = "this")`. */
private fun Method.callsOwnMethod(opcode: Opcode?, parameters: List<String>, returnType: String? = null) =
    instructions.any { insn ->
        (opcode == null || insn.opcode == opcode) && insn.methodRef?.let { ref ->
            ref.definingClass == owner &&
                    (returnType == null || typeMatches(ref.returnType, returnType)) &&
                    ref.parameterTypes.size == parameters.size &&
                    ref.parameterTypes.zip(parameters).all { (actual, declared) -> typeMatches(actual, declared) }
        } == true
    }

private const val CRONET_NEW_URL_REQUEST_BUILDER_PROTO =
    $$"(Ljava/lang/String;Lorg/chromium/net/UrlRequest$Callback;Ljava/util/concurrent/Executor;)Lorg/chromium/net/UrlRequest$Builder;"

private val SubtitleManagerFingerprintClassFingerprint = method("SubtitleManagerFingerprintClassFingerprint") {
    returns("Z")
    paramsLike("L", "Landroid/view/accessibility/CaptioningManager;")
    accesses {
        owner("Ljava/util/concurrent/TimeUnit;")
        name("SECONDS")
        type("Ljava/util/concurrent/TimeUnit;")
    }
    calls(MethodRef("Landroid/view/accessibility/CaptioningManager;", "isEnabled", "()Z"))
    flags(AccessFlags.STATIC)
}

internal val subtitleManagerClass = classTarget("SubtitleManagerFingerprintClassFingerprint class") {
    SubtitleManagerFingerprintClassFingerprint.method.classDef
}

internal val SubtitleManagerFingerprint = method("SubtitleManagerFingerprint") {
    inClass(subtitleManagerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    // Reason of the track selection: 2 when the caption tracks of a video are loaded
    // and YouTube selects the track itself, other values for the selections of the user.
    accesses { type("I") }
    strings("")
    calls { params(); returns("Z") }
    opcode(Opcode.IF_EQZ)
    custom {
        instructions.firstOrNull()?.let { it.opcode == Opcode.IGET && it.fieldRef?.fieldType == "I" } == true
    }
}

internal val SubtitleManagerFingerprintMatch0 = SubtitleManagerFingerprint.point {
    opcode(Opcode.IGET)
    field { type("I") }
}

internal val SubtitleManagerFingerprintMatch3 = SubtitleManagerFingerprint.point {
    opcode(Opcode.IGET)
    field { type("I") }
    then(within = ANYWHERE) { string("") }
    then(within = ANYWHERE) { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Z") } }
    then(within = 4) { opcode(Opcode.IF_EQZ) }
}

/**
 * Same method as [SubtitleManagerFingerprint]. If no track is selected, the track that the audio track
 * of the video marks as forced is shown anyway: `if (audioTrack.hasForcedTrack && audioTrack.forcedTrackIndex >= 0)`.
 */
internal val SubtitleManagerForcedTrackFingerprint = method("SubtitleManagerForcedTrackFingerprint") {
    inClass(subtitleManagerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    accesses { type("Z") }
    accesses { type("I") }
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQZ, Opcode.IGET, Opcode.IF_LTZ)
}

internal val SubtitleManagerForcedTrackFingerprintMatch0 = SubtitleManagerForcedTrackFingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    field { type("Z") }
    then { opcode(Opcode.IF_EQZ) }
    then {
        opcode(Opcode.IGET)
        field { type("I") }
    }
    then { opcode(Opcode.IF_LTZ) }
}.previous { opcode(Opcode.IGET_BOOLEAN) }

/**
 * YouTube 20.26+
 */

internal val TimedTextUrlFingerprint = method("TimedTextUrlFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    calls(MethodRef("Lorg/chromium/net/CronetEngine;", "newUrlRequestBuilder", CRONET_NEW_URL_REQUEST_BUILDER_PROTO))
    opcode(Opcode.MOVE_RESULT_OBJECT)
    calls(
        MethodRef(
            "Lorg/chromium/net/UploadDataProviders;",
            "create",
            "(Ljava/nio/ByteBuffer;)Lorg/chromium/net/UploadDataProvider;"
        )
    )
}

/**
 * Timed text (srv3) `<s>` segment element handler. Resolves to the pen lookup method.
 */
internal val TimedTextSegmentElementFingerprint = method("TimedTextSegmentElementFingerprint") {
    returns("V")
    params("Ljava/util/Deque;", "Lorg/xml/sax/Attributes;", "Ljava/lang/String;")
    strings("p", "t", "ac", "<br/>")
    calls(MethodRef("Lorg/xml/sax/Attributes;", "getValue", "(Ljava/lang/String;)Ljava/lang/String;"))
    // Pen lookup by id.
    callsMethod { parameterTypes == listOf("I") && typeMatches(returnType, "L") }
}

internal val TimedTextSegmentElementFingerprintMatch2 = TimedTextSegmentElementFingerprint.point {
    string("p")
    then {
        invoke {
            owner("Lorg/xml/sax/Attributes;")
            name("getValue")
            params("Ljava/lang/String;")
            returns("Ljava/lang/String;")
        }
    }
    then(within = 6) {
        invoke(Opcode.INVOKE_VIRTUAL) { params("I") }
        where { methodRef?.let { typeMatches(it.returnType, "L") } == true }
    }
}

/**
 * Parses a cached caption track file.
 */
internal val CaptionFileParserFingerprint = method("CaptionFileParserFingerprint") {
    returns("V")
    paramsLike("Ljava/lang/Object;", "L")
    // Caption request.
    // 19.28 has an R8 dispatcher before the request cast. Patcher 2.0 MatchFirst
    // requires index zero, so search for the cast within the method instead.
    opcode(Opcode.CHECK_CAST, Opcode.IGET_OBJECT)
    calls(MethodRef("Ljava/io/File;", "exists", "()Z"))
    calls(MethodRef("Ljava/io/FileInputStream;", "<init>", "(Ljava/io/File;)V"))
    callsMethod {
        returnType == "Ljava/lang/Object;" &&
                parameterTypes.size == 2 &&
                parameterTypes[0] == "Ljava/io/InputStream;" &&
                typeMatches(parameterTypes[1], "L")
    }
}

internal val CaptionFileParserFingerprintMatch1 = CaptionFileParserFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    // Caption track of the request.
    then(within = 3) { opcode(Opcode.IGET_OBJECT) }
}

internal val CaptionFileParserFingerprintMatch4 = CaptionFileParserFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then(within = 3) { opcode(Opcode.IGET_OBJECT) }
    then(within = ANYWHERE) {
        invoke { owner("Ljava/io/File;"); name("exists"); params(); returns("Z") }
    }
    then(within = ANYWHERE) {
        invoke { owner("Ljava/io/FileInputStream;"); name("<init>"); params("Ljava/io/File;"); returns("V") }
    }
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_VIRTUAL) { returns("Ljava/lang/Object;"); paramCount(2) }
        where {
            methodRef?.parameterTypes?.let {
                it[0] == "Ljava/io/InputStream;" && typeMatches(it[1], "L")
            } == true
        }
    }
}

/**
 * Parses the response of a request. Used for caption tracks and other requests.
 */
internal val RequestResponseParserFingerprint = method("RequestResponseParserFingerprint") {
    name("run")
    returns("V")
    params()
    // Response parser.
    calls { params("Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    opcode(Opcode.MOVE_RESULT_OBJECT)
    // Response callback.
    calls { params("Ljava/lang/Object;", "Ljava/lang/Object;"); returns("V") }
    // Parse failure handler.
    callsMethod {
        returnType == "V" &&
                parameterTypes.size == 4 &&
                parameterTypes[0] == "Ljava/lang/Object;" &&
                parameterTypes[1] == "Ljava/lang/Object;" &&
                typeMatches(parameterTypes[2], "L") &&
                parameterTypes[3] == "Ljava/lang/Exception;"
    }
    // Request.
    custom { accessesOwnField(Opcode.IGET_OBJECT, "Ljava/lang/Object;") }
}

internal val RequestResponseParserFingerprintMatch2 = RequestResponseParserFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { params("Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = 2) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(RequestResponseParserFingerprint.owner); type("Ljava/lang/Object;") }
    }
}

/**
 * Resolves to the caption track class. 21.02+
 */
internal val CaptionTrackIsDisableOptionFingerprint = method("CaptionTrackIsDisableOptionFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    strings("DISABLE_CAPTIONS_OPTION")
    calls(MethodRef("Ljava/lang/String;", "equals", "(Ljava/lang/Object;)Z"))
    // Language code.
    custom { accessesOwnField(Opcode.IGET_OBJECT, "Ljava/lang/String;") }
}

internal val CaptionTrackIsDisableOptionFingerprintMatch1 = CaptionTrackIsDisableOptionFingerprint.point {
    string("DISABLE_CAPTIONS_OPTION")
    then {
        opcode(Opcode.IGET_OBJECT)
        field { owner(CaptionTrackIsDisableOptionFingerprint.owner); type("Ljava/lang/String;") }
    }
}

/**
 * Resolves to the caption track class. Before 21.02 the class is abstract and uses getters.
 */
internal val CaptionTrackIsDisableOptionLegacyFingerprint = method("CaptionTrackIsDisableOptionLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    strings("DISABLE_CAPTIONS_OPTION")
    calls(MethodRef("Ljava/lang/String;", "equals", "(Ljava/lang/Object;)Z"))
    // Language code.
    custom { callsOwnMethod(null, listOf(), "Ljava/lang/String;") }
}

internal val CaptionTrackIsDisableOptionLegacyFingerprintMatch1 = CaptionTrackIsDisableOptionLegacyFingerprint.point {
    string("DISABLE_CAPTIONS_OPTION")
    then {
        invoke {
            owner(CaptionTrackIsDisableOptionLegacyFingerprint.owner)
            params()
            returns("Ljava/lang/String;")
        }
    }
}

internal val captionTrackClass = classTarget("CaptionTrackIsDisableOptionFingerprint class") {
    CaptionTrackIsDisableOptionFingerprint.method.classDef
}

internal val captionTrackLegacyClass = classTarget("CaptionTrackIsDisableOptionLegacyFingerprint class") {
    CaptionTrackIsDisableOptionLegacyFingerprint.method.classDef
}

/**
 * 21.02+
 */
internal val CaptionTrackIsAutoTranslatedFingerprint = method("CaptionTrackIsAutoTranslatedFingerprint") {
    inClass(captionTrackClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    strings("t")
    calls(MethodRef("Ljava/lang/String;", "startsWith", "(Ljava/lang/String;)Z"))
    // Vss id.
    custom { accessesOwnField(Opcode.IGET_OBJECT, "Ljava/lang/String;") }
}

internal val CaptionTrackIsAutoTranslatedFingerprintMatch0 = CaptionTrackIsAutoTranslatedFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(CaptionTrackIsAutoTranslatedFingerprint.owner); type("Ljava/lang/String;") }
    then { string("t") }
    then {
        invoke { owner("Ljava/lang/String;"); name("startsWith"); params("Ljava/lang/String;"); returns("Z") }
    }
}.previous { opcode(Opcode.IGET_OBJECT) }

/**
 * Before 21.02.
 */
internal val CaptionTrackIsAutoTranslatedLegacyFingerprint = method("CaptionTrackIsAutoTranslatedLegacyFingerprint") {
    inClass(captionTrackLegacyClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    strings("t")
    calls(MethodRef("Ljava/lang/String;", "startsWith", "(Ljava/lang/String;)Z"))
    // Vss id.
    custom { callsOwnMethod(null, listOf(), "Ljava/lang/String;") }
}

internal val CaptionTrackIsAutoTranslatedLegacyFingerprintMatch0 = CaptionTrackIsAutoTranslatedLegacyFingerprint.point {
    invoke { owner(CaptionTrackIsAutoTranslatedLegacyFingerprint.owner); params(); returns("Ljava/lang/String;") }
    then(within = 2) { string("t") }
    then {
        invoke { owner("Ljava/lang/String;"); name("startsWith"); params("Ljava/lang/String;"); returns("Z") }
    }
}.previous {
    invoke { owner(CaptionTrackIsAutoTranslatedLegacyFingerprint.owner); params(); returns("Ljava/lang/String;") }
}

/**
 * Resolves to the caption tracks manager class.
 */
internal val CaptionTracksManagerDirectTracksFingerprint = method("CaptionTracksManagerDirectTracksFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/util/List;")
    params()
    strings("AUTO_TRANSLATE_CAPTIONS_OPTION")
}

internal val captionTracksManagerClass = classTarget("CaptionTracksManagerDirectTracksFingerprint class") {
    CaptionTracksManagerDirectTracksFingerprint.method.classDef
}

internal val CaptionTracksManagerAutoTranslateTracksFingerprint =
    method("CaptionTracksManagerAutoTranslateTracksFingerprint") {
        inClass(captionTracksManagerClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("Ljava/util/List;")
        params()
        // Url of the source caption track.
        accesses { type("Ljava/lang/String;") }
        calls(
            MethodRef(
                "Ljava/lang/StringBuilder;",
                "append",
                "(Ljava/lang/String;)Ljava/lang/StringBuilder;"
            )
        )
        strings("&tlang=")
    }

internal val CaptionTracksManagerAutoTranslateTracksFingerprintMatch0 =
    CaptionTracksManagerAutoTranslateTracksFingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
        then {
            invoke {
                owner("Ljava/lang/StringBuilder;")
                name("append")
                params("Ljava/lang/String;")
                returns("Ljava/lang/StringBuilder;")
            }
        }
        then { string("&tlang=") }
    }.previous { opcode(Opcode.IGET_OBJECT) }

/** The track manager's default source, without subtitle preference or CC state overrides. */
internal fun CaptionTracksManagerDefaultSourceFingerprint(captionTrackType: String) =
    method("CaptionTracksManagerDefaultSourceFingerprint") {
        inClass(captionTracksManagerClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns(captionTrackType)
        params()
    }

private val listIterator = MethodRef("Ljava/util/List;", "iterator", "()Ljava/util/Iterator;")
private val integerIntValue = MethodRef("Ljava/lang/Integer;", "intValue", "()I")
private val listContains = MethodRef("Ljava/util/List;", "contains", "(Ljava/lang/Object;)Z")

/**
 * Auto-translate tracks method, matched at the general translation source fallback that is used
 * if a translation language has no source of its own.
 */
internal val CaptionTracksManagerTranslationSourceFingerprint =
    method("CaptionTracksManagerTranslationSourceFingerprint") {
        inClass(captionTracksManagerClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("Ljava/util/List;")
        params()
        opcode(Opcode.IGET_OBJECT, Opcode.IF_EQZ, Opcode.MOVE_RESULT_OBJECT)
        calls(listIterator)
        calls(integerIntValue)
        calls(listContains)
        calls { name("get"); params("I"); returns("Ljava/lang/Object;") }
        custom {
            // Caption metadata, current audio track, and the source of the translation language.
            accessesOwnField(Opcode.IGET_OBJECT) && callsOwnMethod(Opcode.INVOKE_DIRECT, listOf("L"))
        }
    }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch0 =
    CaptionTracksManagerTranslationSourceFingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(CaptionTracksManagerTranslationSourceFingerprint.owner) }
    }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch1 =
    CaptionTracksManagerTranslationSourceFingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(CaptionTracksManagerTranslationSourceFingerprint.owner) }
        then(within = ANYWHERE) {
            opcode(Opcode.IGET_OBJECT)
            field { owner(CaptionTracksManagerTranslationSourceFingerprint.owner) }
        }
        then { opcode(Opcode.IF_EQZ) }
    }.previous { opcode(Opcode.IGET_OBJECT) }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch12 =
    CaptionTracksManagerTranslationSourceFingerprint.point {
        val manager = CaptionTracksManagerTranslationSourceFingerprint.owner
        opcode(Opcode.IGET_OBJECT)
        field { owner(manager) }
        then(within = ANYWHERE) {
            opcode(Opcode.IGET_OBJECT)
            field { owner(manager) }
        }
        then { opcode(Opcode.IF_EQZ) }
        // Source of the translation language.
        then(within = ANYWHERE) {
            invoke(Opcode.INVOKE_DIRECT) { owner(manager); paramCount(1) }
            where { methodRef?.parameterTypes?.let { typeMatches(it[0], "L") } == true }
        }
        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
        // 21.45 inserts an additional branch before the general translation sources.
        then(within = 3) { opcode(Opcode.IGET_OBJECT) }
        then { invoke { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") } }
        then(within = 8) { invoke { owner("Ljava/lang/Integer;"); name("intValue"); params(); returns("I") } }
        // Caption track indices of the current audio track.
        then(within = 2) { opcode(Opcode.IGET_OBJECT) }
        then {
            invoke { owner("Ljava/util/List;"); name("contains"); params("Ljava/lang/Object;"); returns("Z") }
        }
        // Caption tracks.
        then(within = 3) { opcode(Opcode.IGET_OBJECT) }
        then { invoke { name("get"); params("I"); returns("Ljava/lang/Object;") } }
        // Converts the caption track metadata to a caption track.
        then(within = 3) {
            invoke(Opcode.INVOKE_DIRECT) { owner(manager); paramCount(1) }
            where { methodRef?.parameterTypes?.let { typeMatches(it[0], "L") } == true }
        }
    }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch11 =
    CaptionTracksManagerTranslationSourceFingerprintMatch12.previous {
        invoke { name("get"); params("I"); returns("Ljava/lang/Object;") }
    }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch10 =
    CaptionTracksManagerTranslationSourceFingerprintMatch11.previous { opcode(Opcode.IGET_OBJECT) }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch8 =
    CaptionTracksManagerTranslationSourceFingerprintMatch10.previous {
        invoke { owner("Ljava/util/List;"); name("contains"); params("Ljava/lang/Object;"); returns("Z") }
    }.previous { opcode(Opcode.IGET_OBJECT) }

internal val CaptionTracksManagerTranslationSourceFingerprintMatch5 =
    CaptionTracksManagerTranslationSourceFingerprintMatch8.previous {
        invoke { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") }
    }.previous { opcode(Opcode.IGET_OBJECT) }

internal val defaultCaptionTrackClass = classTarget("DefaultCaptionTrackFingerprint class") {
    DefaultCaptionTrackFingerprint.method.classDef
}

/**
 * Calls of the caption tracks manager auto-translate getter inside the subtitle manager.
 */
internal fun AutoTranslateTracksCallFingerprint(autoTranslateTracksMethod: MethodRef) =
    methods("AutoTranslateTracksCallFingerprint") {
        inClass(defaultCaptionTrackClass)
        calls(autoTranslateTracksMethod)
    }

internal fun AutoTranslateTracksCallFingerprintMatch0(
    fingerprint: MethodsTarget,
    autoTranslateTracksMethod: MethodRef,
) = fingerprint.points { where { methodRef == autoTranslateTracksMethod } }

/**
 * Resolves to the caption track builder class.
 */
internal val CaptionTrackBuilderBuildFingerprint = method("CaptionTrackBuilderBuildFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    params()
    strings(" languageCode", " vssId", " url")
    // Display name.
    custom { accessesOwnField(Opcode.IGET_OBJECT, "Ljava/lang/CharSequence;") }
}

internal val CaptionTrackBuilderBuildFingerprintMatch0 = CaptionTrackBuilderBuildFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(CaptionTrackBuilderBuildFingerprint.owner); type("Ljava/lang/CharSequence;") }
}

internal val captionTrackBuilderClass = classTarget("CaptionTrackBuilderBuildFingerprint class") {
    CaptionTrackBuilderBuildFingerprint.method.classDef
}

internal val CaptionTrackBuilderCopyConstructorFingerprint = method("CaptionTrackBuilderCopyConstructorFingerprint") {
    inClass(captionTrackBuilderClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike("L")
    custom { accessesOwnField(Opcode.IPUT_OBJECT, "Ljava/lang/CharSequence;") }
}

/**
 * @param nullValueMessage Exception message of the setter, such as "Null url".
 */
internal fun CaptionTrackBuilderSetterFingerprint(nullValueMessage: String) =
    method("CaptionTrackBuilderSetterFingerprint") {
        inClass(captionTrackBuilderClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        params("Ljava/lang/String;")
        strings(nullValueMessage)
    }

/**
 * Subtitle manager method that returns the direct caption tracks.
 *
 * @param directTracksMethod Caption tracks manager method that returns the direct tracks.
 */
internal fun SubtitleManagerDirectTracksFingerprint(directTracksMethod: MethodRef) =
    method("SubtitleManagerDirectTracksFingerprint") {
        inClass(subtitleManagerClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("Ljava/util/List;")
        params()
        opcode(Opcode.IF_EQZ)
        calls(directTracksMethod)
        // Caption tracks manager.
        custom { accessesOwnField(Opcode.IGET_OBJECT, directTracksMethod.definingClass) }
    }

internal fun SubtitleManagerDirectTracksFingerprintMatch0(fingerprint: MethodTarget, directTracksMethod: MethodRef) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(fingerprint.owner); type(directTracksMethod.definingClass) }
        then { opcode(Opcode.IF_EQZ) }
        then { where { methodRef == directTracksMethod } }
    }.previous { opcode(Opcode.IGET_OBJECT) }

internal val DefaultCaptionTrackFingerprint = method("DefaultCaptionTrackFingerprint") {
    inClass(subtitleManagerClass)
    returnsLike("L")
    params()
    calls(MethodRef("Landroid/view/accessibility/CaptioningManager;", "isEnabled", "()Z"))
}

internal val preferredCaptionsTrackFingerprint = method("preferredCaptionsTrackFingerprint") {
    inClass(defaultCaptionTrackClass)
    calls(DefaultCaptionTrackFingerprint)
    opcode(Opcode.MOVE_RESULT_OBJECT)
    firstInAppOrder()
}

/**
 * Selects a caption track for a selection reason, and calls [SetSubtitleTrackFingerprint].
 */
internal fun CaptionSelectionFingerprint(setter: MethodRef) = method("CaptionSelectionFingerprint") {
    inClass(subtitleManagerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params(*setter.parameterTypes.take(2).toTypedArray())
    calls(setter)
}

/**
 * Enum of the caption selection reasons. Matches at the field of the default reason.
 */
internal fun captionDefaultSelectionFingerprint(enumType: String) = method("captionDefaultSelectionFingerprint") {
    inClass(klass(enumType))
    name("<clinit>")
    strings("DEFAULT")
    calls { name("<init>") }
    accesses { owner(enumType); type(enumType) }
}

internal fun captionDefaultSelectionFingerprintMatch2(fingerprint: MethodTarget, enumType: String) =
    fingerprint.point {
        string("DEFAULT")
        then(within = 6) { invoke { name("<init>") } }
        then {
            opcode(Opcode.SPUT_OBJECT)
            field { owner(enumType); type(enumType) }
        }
    }

/**
 * Native caption track handler, matched at the failure callback of its requests.
 * The source file name of the handler is only in 21.20+.
 */
internal val CaptionTrackHandlerErrorFingerprint = method("CaptionTrackHandlerErrorFingerprint") {
    returns("V")
    params("Ljava/lang/Object;", "Ljava/lang/Exception;")
    strings("error retrieving subtitle")
}

internal val captionTrackHandlerClass = classTarget("CaptionTrackHandlerErrorFingerprint class") {
    CaptionTrackHandlerErrorFingerprint.method.classDef
}

/**
 * Track selection of the native caption track handler, which creates the track request.
 *
 * @param requestTrack Caption track field of the track request.
 * @param trackType Class of the caption track, which the field of the track request
 *                  can declare as an Object.
 * @param subtitleManagerType Class of [SubtitleManagerFingerprint].
 */
internal fun CaptionTrackHandlerSelectFingerprint(
    requestTrack: FieldRef,
    trackType: String,
    subtitleManagerType: String
) = method("CaptionTrackHandlerSelectFingerprint") {
    inClass(captionTrackHandlerClass)
    returns("V")
    params(trackType)
    calls { owner(requestTrack.definingClass); name("<init>"); params(trackType) }
    // Request of the loader, with the request and its callback.
    callsMethod {
        returnType == "V" &&
                parameterTypes.size == 2 &&
                parameterTypes[0] == requestTrack.definingClass &&
                typeMatches(parameterTypes[1], "L")
    }
    // Loader of the track requests.
    custom {
        accessesOwnField(Opcode.IGET_OBJECT) && accessesOwnField(Opcode.IGET_OBJECT, subtitleManagerType)
    }
}

internal fun CaptionTrackHandlerSelectFingerprintMatch2(
    fingerprint: MethodTarget,
    requestTrack: FieldRef,
    trackType: String,
) = fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(fingerprint.owner) }
    then(within = 5) { invoke { owner(requestTrack.definingClass); name("<init>"); params(trackType) } }
    then(within = 5) {
        invoke(Opcode.INVOKE_INTERFACE) { returns("V"); paramCount(2) }
        where {
            methodRef?.parameterTypes?.let {
                it[0] == requestTrack.definingClass && typeMatches(it[1], "L")
            } == true
        }
    }
}

internal fun CaptionTrackHandlerSelectFingerprintMatch0(
    fingerprint: MethodTarget,
    requestTrack: FieldRef,
    trackType: String,
) = CaptionTrackHandlerSelectFingerprintMatch2(fingerprint, requestTrack, trackType)
    .previous { invoke { owner(requestTrack.definingClass); name("<init>"); params(trackType) } }
    .previous {
        opcode(Opcode.IGET_OBJECT)
        field { owner(fingerprint.owner) }
    }

internal fun CaptionTrackHandlerSelectFingerprintMatch3(
    fingerprint: MethodTarget,
    requestTrack: FieldRef,
    trackType: String,
    subtitleManagerType: String,
) = fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(fingerprint.owner) }
    then(within = 5) { invoke { owner(requestTrack.definingClass); name("<init>"); params(trackType) } }
    then(within = 5) {
        invoke(Opcode.INVOKE_INTERFACE) { returns("V"); paramCount(2) }
        where {
            methodRef?.parameterTypes?.let {
                it[0] == requestTrack.definingClass && typeMatches(it[1], "L")
            } == true
        }
    }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(fingerprint.owner); type(subtitleManagerType) }
    }
}

/**
 * Track selection event of the subtitle manager, the same method as [SubtitleManagerFingerprint].
 * Matches at the field of the selected track.
 *
 * @param trackType Caption track class.
 */
internal fun SubtitleManagerSelectedTrackFingerprint(trackType: String) =
    method("SubtitleManagerSelectedTrackFingerprint") {
        inClass(subtitleManagerClass)
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        returns("V")
        paramsLike("L")
        strings("")
        // Track of the selection event.
        accesses { type(trackType) }
        custom { accessesOwnField(Opcode.IPUT_OBJECT, trackType) }
    }

internal fun SubtitleManagerSelectedTrackFingerprintMatch2(fingerprint: MethodTarget, trackType: String) =
    fingerprint.point {
        string("")
        then(within = 6) {
            opcode(Opcode.IGET_OBJECT)
            field { type(trackType) }
        }
        then(within = 4) {
            opcode(Opcode.IPUT_OBJECT)
            field { owner(fingerprint.owner); type(trackType) }
        }
    }

/**
 * Result callback of the requests of the native caption track handler.
 */
internal fun CaptionTrackHandlerResultFingerprint(requestTrack: FieldRef) =
    method("CaptionTrackHandlerResultFingerprint") {
        inClass(captionTrackHandlerClass)
        returns("V")
        params("Ljava/lang/Object;", "Ljava/lang/Object;")
        opcode(Opcode.CHECK_CAST)
        custom {
            instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == requestTrack.definingClass }
        }
    }

/**
 * Updates the installed caption renderer with the playback time and speed.
 */
internal val CaptionTrackHandlerTimeFingerprint = method("CaptionTrackHandlerTimeFingerprint") {
    inClass(captionTrackHandlerClass)
    returns("V")
    params("J", "F")
    calls { params("J", "F"); returns("V") }
}

/**
 * Old captions bottom sheet, matched at its list view. Does not use the list footer method,
 * since the "Hide player flyout menu components" patch replaces calls of it.
 */
internal val CaptionsBottomSheetListFingerprint = methods("CaptionsBottomSheetListFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    params("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;")
    literals(getResourceId(ResourceType.STRING, "subtitle_menu_settings_footer_info"))
    opcode(Opcode.CHECK_CAST)
    custom {
        instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/widget/ListView;" }
    }
}

internal val SetSubtitleTrackFingerprint = method("SetSubtitleTrackFingerprint") {
    inClass(subtitleManagerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    // 21.40+ removed the "setSubtitleTrack name:%s languageCode:%s ..." log string,
    // but the Throwable used for the log statement remains.
    opcode(Opcode.NEW_INSTANCE)
    custom {
        instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/lang/Throwable;" }
    }
}

/** The final translation-count check before YouTube builds its own Auto-translate row. */
internal val CaptionTracksManagerTranslationCountFingerprint =
    method("CaptionTracksManagerTranslationCountFingerprint") {
        inClass(captionTracksManagerClass)
        params()
        returns("Ljava/util/List;")
        calls { name("size"); params(); returns("I") }
        opcodeSequence(Opcode.MOVE_RESULT, Opcode.IF_LEZ, Opcode.IGET_BOOLEAN, Opcode.IF_NEZ)
        strings("AUTO_TRANSLATE_CAPTIONS_OPTION")
        opcode(Opcode.RETURN_OBJECT)
        custom { accessesOwnField(Opcode.IGET_BOOLEAN, "Z") }
    }

/**
 * Player state given to each player overlay to decide if it is shown.
 * Its fields are listed in toString(), such as "watchDynamicLayoutState;isVrActive;isInlineActive;isPipActive".
 */
internal val PlayerOverlayStateToStringFingerprint = method("PlayerOverlayStateToStringFingerprint") {
    name("toString")
    returns("Ljava/lang/String;")
    stringsContaining("isPipActive")
}

/**
 * Creates the player state and asks an overlay if it is shown. More than one overlay layout does this.
 */
internal fun getPlayerOverlayVisibilityFingerprint(stateType: String) =
    method("getPlayerOverlayVisibilityFingerprint") {
        calls { owner(stateType); name("<init>") }
        calls { params(stateType); returns("Z") }
    }

/**
 * Asks an overlay if it is shown for the player type, which can be picture-in-picture.
 * Used instead of the player state by older versions.
 */
internal fun getPlayerTypeOverlayVisibilityFingerprint(playerType: String) =
    method("getPlayerTypeOverlayVisibilityFingerprint") {
        inClass(klass("Lcom/google/android/apps/youtube/app/common/player/overlay/YouTubePlayerOverlaysLayout;"))
        returns("Z")
        calls { params(playerType); returns("Z") }
        opcode(Opcode.MOVE_RESULT)
    }

/**
 * Name of the captions overlay.
 */
internal val CaptionsOverlayNameFingerprint = method("CaptionsOverlayNameFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    strings("player_overlay_caption")
}

/**
 * Sets the caption track of a caption track event.
 */
internal fun getCaptionTrackEventFingerprint(trackType: String) = method("getCaptionTrackEventFingerprint") {
    returns("V")
    paramsLike("L")
    accesses { type(trackType) }
    custom { callsOwnMethod(Opcode.INVOKE_VIRTUAL, listOf(trackType), "V") }
}

/**
 * Cue range manager seek. Its class also adds and removes cue ranges.
 */
internal val CueRangeManagerSeekFingerprint = method("CueRangeManagerSeekFingerprint") {
    returns("J")
    params("J", "J", "Z")
    stringsContaining("CueRangeManager")
}

/**
 * Server flag to start cue ranges that are added while the video time is inside them.
 */
internal val EnterCueRangeOnAddFeatureFlagFingerprint = method("EnterCueRangeOnAddFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(45415907L)
}

/**
 * Adds a list of cue ranges. Matches at the cast of each cue range and the flag check.
 */
internal fun getAddCueRangesFingerprint(enterCueRangeOnAddFlagMethod: MethodRef) =
    method("getAddCueRangesFingerprint") {
        inClass(classTarget("CueRangeManagerSeekFingerprint class") { CueRangeManagerSeekFingerprint.method.classDef })
        returns("V")
        params("Ljava/util/List;")
        calls(MethodRef("Ljava/util/Iterator;", "next", "()Ljava/lang/Object;"))
        opcode(Opcode.CHECK_CAST, Opcode.MOVE_RESULT)
        calls(enterCueRangeOnAddFlagMethod)
    }

/**
 * Caption cue, a cue range with the caption windows it shows when it starts.
 */
internal fun getCaptionCueConstructorFingerprint(cueRangeType: String) =
    method("getCaptionCueConstructorFingerprint") {
        name("<init>")
        returns("V")
        paramsLike("J", "J", "Ljava/util/List;", "L")
        calls { owner(cueRangeType); name("<init>") }
        custom { classDef.superclass == cueRangeType }
    }

/**
 * Captions of a fully loaded caption track.
 * Matches at the field of the sorted times the captions change at.
 */
internal val CaptionWindowsConstructorFingerprint = method("CaptionWindowsConstructorFingerprint") {
    name("<init>")
    returns("V")
    params("Ljava/util/List;")
    opcode(Opcode.NEW_INSTANCE, Opcode.MOVE_RESULT_OBJECT)
    calls(MethodRef("Ljava/util/TreeSet;", "addAll", "(Ljava/util/Collection;)Z"))
    calls(MethodRef($$"Lj$/util/DesugarCollections;", "unmodifiableList", "(Ljava/util/List;)Ljava/util/List;"))
    custom {
        instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/util/TreeSet;" } &&
                instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/util/ArrayList;" } &&
                accessesOwnField(Opcode.IPUT_OBJECT, "Ljava/util/List;")
    }
}

internal val CaptionWindowsConstructorFingerprintMatch5 = CaptionWindowsConstructorFingerprint.point {
    newInstance("Ljava/util/TreeSet;")
    then(within = ANYWHERE) {
        invoke { owner("Ljava/util/TreeSet;"); name("addAll"); params("Ljava/util/Collection;"); returns("Z") }
    }
    then(within = ANYWHERE) { newInstance("Ljava/util/ArrayList;") }
    then(within = ANYWHERE) {
        invoke {
            owner($$"Lj$/util/DesugarCollections;")
            name("unmodifiableList")
            params("Ljava/util/List;")
            returns("Ljava/util/List;")
        }
    }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CaptionWindowsConstructorFingerprint.owner); type("Ljava/util/List;") }
    }
}

/**
 * Caption chunk loader. Matches at the field of the captions it loads from.
 */
internal fun getCaptionChunkLoaderConstructorFingerprint(captionWindowsType: String) =
    method("getCaptionChunkLoaderConstructorFingerprint") {
        name("<init>")
        returns("V")
        opcode(Opcode.NEW_INSTANCE)
        custom {
            instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/util/TreeMap;" } &&
                    accessesOwnField(Opcode.IPUT_OBJECT, captionWindowsType)
        }
    }

/**
 * Loads the caption cues that start in the chunk of a video time.
 */
internal fun getCaptionChunkLoaderFingerprint(loaderType: String) = method("getCaptionChunkLoaderFingerprint") {
    inClass(klass(loaderType))
    returns("V")
    params("J")
    calls(MethodRef("Ljava/util/concurrent/Executor;", "execute", "(Ljava/lang/Runnable;)V"))
}

internal const val SUBTITLE_WINDOW_VIEW_CLASS =
    "Lcom/google/android/libraries/youtube/player/subtitles/ui/SubtitleWindowView;"

internal val subtitleWindowViewClass = klass(SUBTITLE_WINDOW_VIEW_CLASS)

internal val CaptionWindowLayoutFingerprint = method("CaptionWindowLayoutFingerprint") {
    inClass(subtitleWindowViewClass)
    name("onLayout")
    returns("V")
    params("Z", "I", "I", "I", "I")
}

/**
 * Caption cue of a subtitle window. Matches the id, time, text, full text and settings fields.
 */
internal val CaptionCueToStringFingerprint = method("CaptionCueToStringFingerprint") {
    name("toString")
    returns("Ljava/lang/String;")
    params()
    strings("id: %d time: %d text: %s fullText: %s settings: %s")
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.IGET_OBJECT, Opcode.IGET_OBJECT)
    custom {
        accessesOwnField(Opcode.IGET, "I") &&
                accessesOwnField(Opcode.IGET_WIDE, "J") &&
                accessesOwnField(Opcode.IGET_OBJECT, "Ljava/lang/CharSequence;")
    }
}

internal val CaptionCueToStringFingerprintMatch4 = CaptionCueToStringFingerprint.point {
    val cue = CaptionCueToStringFingerprint.owner
    opcode(Opcode.IGET)
    field { owner(cue); type("I") }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_WIDE)
        field { owner(cue); type("J") }
    }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(cue); type("Ljava/lang/CharSequence;") }
    }
    then {
        opcode(Opcode.IGET_OBJECT)
        field { owner(cue); type("Ljava/lang/CharSequence;") }
    }
    then {
        opcode(Opcode.IGET_OBJECT)
        field { owner(cue) }
    }
}

internal val CaptionCueToStringFingerprintMatch3 =
    CaptionCueToStringFingerprintMatch4.previous { opcode(Opcode.IGET_OBJECT) }

internal val CaptionCueToStringFingerprintMatch2 =
    CaptionCueToStringFingerprintMatch3.previous { opcode(Opcode.IGET_OBJECT) }

internal val CaptionCueToStringFingerprintMatch1 = CaptionCueToStringFingerprintMatch2.previous {
    opcode(Opcode.IGET_WIDE)
    field { owner(CaptionCueToStringFingerprint.owner); type("J") }
}

internal val CaptionCueToStringFingerprintMatch0 = CaptionCueToStringFingerprintMatch1.previous {
    opcode(Opcode.IGET)
    field { owner(CaptionCueToStringFingerprint.owner); type("I") }
}

internal val CaptionCueConstructorFingerprint = method("CaptionCueConstructorFingerprint") {
    inClass(classTarget("CaptionCueToStringFingerprint class") { CaptionCueToStringFingerprint.method.classDef })
    name("<init>")
    returns("V")
    paramsLike("I", "J", "Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "L")
}

/** Caption window visibility is independent from its nonempty styled text. */
internal fun getCaptionSettingsVisibilityFingerprint(settingsType: String) =
    method("getCaptionSettingsVisibilityFingerprint") {
        inClass(klass(settingsType))
        name("toString")
        returns("Ljava/lang/String;")
        params()
        accesses { owner(settingsType); type("Z") }
        strings("ap=%d, ah=%d, av=%d, vs=%b, sd=%b")
    }

internal fun getCaptionSettingsVisibilityFingerprintMatch0(fingerprint: MethodTarget, settingsType: String) =
    fingerprint.point {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(settingsType); type("Z") }
    }

/**
 * Matches at the default caption window settings.
 */
internal fun getCaptionDefaultSettingsFingerprint(settingsType: String) =
    method("getCaptionDefaultSettingsFingerprint") {
        inClass(klass(settingsType))
        name("<clinit>")
        returns("V")
        accesses { owner(settingsType); type(settingsType) }
    }

internal fun getCaptionDefaultSettingsFingerprintMatch0(fingerprint: MethodTarget, settingsType: String) =
    fingerprint.point {
        opcode(Opcode.SPUT_OBJECT)
        field { owner(settingsType); type(settingsType) }
    }

/**
 * Returns the caption cues shown at a video time.
 */
internal fun getCaptionSamplerFingerprint(cueType: String) = method("getCaptionSamplerFingerprint") {
    inClass(classTarget("CaptionWindowsConstructorFingerprint class") { CaptionWindowsConstructorFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/util/List;")
    params("J")
    opcode(Opcode.NEW_INSTANCE)
    calls { owner(cueType); name("<init>") }
    custom {
        accessesOwnField(Opcode.IGET_OBJECT, "Ljava/util/List;") &&
                instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == cueType }
    }
}

internal fun getCaptionSamplerFingerprintMatch0(fingerprint: MethodTarget) = fingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(fingerprint.owner); type("Ljava/util/List;") }
}

/**
 * Sets the cue of a subtitle window and splits its text into lines.
 */
internal fun getCaptionWindowSetterFingerprint(cueType: String) = method("getCaptionWindowSetterFingerprint") {
    inClass(subtitleWindowViewClass)
    returns("V")
    params(cueType)
    accesses { owner(SUBTITLE_WINDOW_VIEW_CLASS); type(cueType) }
    // Visible text lines and full text lines.
    accesses { owner(SUBTITLE_WINDOW_VIEW_CLASS); type("Ljava/util/List;") }
    calls(MethodRef("Ljava/util/List;", "clear", "()V"))
    // Split the visible text, then the full text.
    calls { params("Ljava/util/List;", "Ljava/lang/CharSequence;"); returns("V") }
}

internal fun getCaptionWindowSetterFingerprintMatch4(fingerprint: MethodTarget, cueType: String) =
    fingerprint.point {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(SUBTITLE_WINDOW_VIEW_CLASS); type(cueType) }
        then {
            opcode(Opcode.IGET_OBJECT)
            field { owner(SUBTITLE_WINDOW_VIEW_CLASS); type("Ljava/util/List;") }
        }
        then { invoke { owner("Ljava/util/List;"); name("clear"); params(); returns("V") } }
        then {
            opcode(Opcode.IGET_OBJECT)
            field { owner(SUBTITLE_WINDOW_VIEW_CLASS); type("Ljava/util/List;") }
        }
        then { invoke { owner("Ljava/util/List;"); name("clear"); params(); returns("V") } }
    }

internal fun getCaptionWindowSetterFingerprintMatch3(fingerprint: MethodTarget, cueType: String) =
    getCaptionWindowSetterFingerprintMatch4(fingerprint, cueType).previous { opcode(Opcode.IGET_OBJECT) }

internal fun getCaptionWindowSetterFingerprintMatch1(fingerprint: MethodTarget, cueType: String) =
    getCaptionWindowSetterFingerprintMatch3(fingerprint, cueType).previous { opcode(Opcode.IGET_OBJECT) }

internal fun getCaptionWindowSetterFingerprintMatch0(fingerprint: MethodTarget, cueType: String) =
    getCaptionWindowSetterFingerprintMatch1(fingerprint, cueType).previous { opcode(Opcode.IPUT_OBJECT) }

/**
 * Subtitle window constructor. Matches at the row used to measure caption text.
 */
internal fun getCaptionWindowConstructorFingerprint(rowType: String) =
    method("getCaptionWindowConstructorFingerprint") {
        inClass(subtitleWindowViewClass)
        name("<init>")
        returns("V")
        params("Landroid/content/Context;")
        accesses { owner(SUBTITLE_WINDOW_VIEW_CLASS); type(rowType) }
    }

internal fun getCaptionWindowConstructorFingerprintMatch0(fingerprint: MethodTarget, rowType: String) =
    fingerprint.point {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(SUBTITLE_WINDOW_VIEW_CLASS); type(rowType) }
    }

/**
 * The height measure spec branch incorrectly checks the width measure mode.
 */
internal val CaptionWindowMeasureFingerprint = method("CaptionWindowMeasureFingerprint") {
    inClass(subtitleWindowViewClass)
    name("onMeasure")
    returns("V")
    params("I", "I")
    calls(MethodRef($$"Landroid/view/View$MeasureSpec;", "getMode", "(I)I"))
    literals(0x40000000L)
    // Height mode is AT_MOST.
    opcodeSequence(Opcode.MOVE_RESULT, Opcode.IF_NE)
}

internal val CaptionWindowMeasureFingerprintMatch6 = CaptionWindowMeasureFingerprint.point {
    invoke { owner($$"Landroid/view/View$MeasureSpec;"); name("getMode"); params("I"); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { literal(0x40000000L) }
    then(within = ANYWHERE) {
        invoke { owner($$"Landroid/view/View$MeasureSpec;"); name("getMode"); params("I"); returns("I") }
    }
    then { opcode(Opcode.MOVE_RESULT) }
    // Height mode is AT_MOST.
    then { opcode(Opcode.IF_NE) }
    // Width mode is EXACTLY.
    then(within = 5) { opcode(Opcode.IF_EQ, Opcode.IF_NE) }
}

internal val CaptionWindowMeasureFingerprintMatch4 = CaptionWindowMeasureFingerprint.point {
    invoke { owner($$"Landroid/view/View$MeasureSpec;"); name("getMode"); params("I"); returns("I") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { literal(0x40000000L) }
    then(within = ANYWHERE) {
        invoke { owner($$"Landroid/view/View$MeasureSpec;"); name("getMode"); params("I"); returns("I") }
    }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NE) }
    then(within = 5) { opcode(Opcode.IF_EQ, Opcode.IF_NE) }
}.previous { opcode(Opcode.IF_NE) }.previous { opcode(Opcode.MOVE_RESULT) }

/** Final font size setter shared by the native caption renderers. */
internal val CaptionWindowFontSizeFingerprint = method("CaptionWindowFontSizeFingerprint") {
    inClass(classTarget("CaptionWindowMeasureFingerprint class") { CaptionWindowMeasureFingerprint.method.classDef })
    returns("V")
    params("F")
    calls(MethodRef("Ljava/lang/Math;", "abs", "(F)F"))
    literals(0.01f.toRawBits().toLong())
    custom { accessesOwnField(Opcode.IPUT, "F") }
}

/** Resolves the window's effective row background, including native cue overrides. */
internal val CaptionWindowBackgroundColorFingerprint = methods("CaptionWindowBackgroundColorFingerprint") {
    inClass(subtitleWindowViewClass)
    returns("I")
    params()
    calls(MethodRef("Ljava/lang/Integer;", "intValue", "()I"))
}

internal val CaptionWindowBackgroundSetterFingerprint = method("CaptionWindowBackgroundSetterFingerprint") {
    inClass(subtitleWindowViewClass)
    returns("V")
    params("I")
    accesses { owner(SUBTITLE_WINDOW_VIEW_CLASS); type("I") }
    calls { name("setBackgroundColor"); params("I"); returns("V") }
}

internal val CaptionWindowBackgroundSetterFingerprintMatch0 = CaptionWindowBackgroundSetterFingerprint.point {
    opcode(Opcode.IPUT)
    field { owner(SUBTITLE_WINDOW_VIEW_CLASS); type("I") }
}

/**
 * Text layout of a caption row.
 */
internal val CaptionRowLayoutFingerprint = method("CaptionRowLayoutFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/text/StaticLayout;")
    params()
    strings("Edge type %d is not supported.")
    custom { classDef.superclass == "Landroid/view/View;" }
}

internal val captionRowClass = classTarget("CaptionRowLayoutFingerprint class") {
    CaptionRowLayoutFingerprint.method.classDef
}

internal val CaptionRowSetTextFingerprint = method("CaptionRowSetTextFingerprint") {
    inClass(captionRowClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/CharSequence;")
}

internal const val CAPTION_STATIC_LAYOUT_PARAMETERS =
    $$"Ljava/lang/CharSequence;Landroid/text/TextPaint;ILandroid/text/Layout$Alignment;FFZ"

/**
 * Creates the fill and the outline text layouts of a caption row.
 */
internal val CaptionRowLayoutFactoryFingerprint = methods("CaptionRowLayoutFactoryFingerprint") {
    inClass(captionRowClass)
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("Landroid/text/StaticLayout;")
    params("I")
    opcode(Opcode.NEW_INSTANCE)
    calls(MethodRef("Landroid/text/StaticLayout;", "<init>", "(${CAPTION_STATIC_LAYOUT_PARAMETERS})V"))
    custom {
        instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Landroid/text/StaticLayout;" }
    }
}

internal val CaptionRowLayoutFactoryFingerprintMatch0 = CaptionRowLayoutFactoryFingerprint.points {
    newInstance("Landroid/text/StaticLayout;")
}

internal val CaptionRowLayoutFactoryFingerprintMatch1 = CaptionRowLayoutFactoryFingerprint.points {
    newInstance("Landroid/text/StaticLayout;")
    then(within = ANYWHERE) {
        invoke { owner("Landroid/text/StaticLayout;"); name("<init>") }
        where { methodRef?.proto == "(${CAPTION_STATIC_LAYOUT_PARAMETERS})V" }
    }
}

/**
 * Shows the caption cues of the subtitle overlay.
 */
internal fun getCaptionOverlayPresenterFingerprint(cueType: String) =
    method("getCaptionOverlayPresenterFingerprint") {
        exactFlags(AccessFlags.PUBLIC)
        returns("V")
        params("Ljava/util/List;")
        calls { owner(SUBTITLE_WINDOW_VIEW_CLASS); params(cueType); returns("V") }
    }

/**
 * Layout of the subtitle overlay, which contains the caption windows.
 */
internal fun getCaptionOverlayLayoutFingerprint(cueType: String) = method("getCaptionOverlayLayoutFingerprint") {
    inClass(classTarget("getCaptionOverlayPresenterFingerprint class") {
        getCaptionOverlayPresenterFingerprint(cueType).method.classDef
    })
    name("onLayout")
    returns("V")
    params("Z", "I", "I", "I", "I")
}

/**
 * Caption font size, calculated from the size of the subtitle overlay.
 */
internal val CaptionFontSizeFingerprint = method("CaptionFontSizeFingerprint") {
    returns("F")
    params("F", "I", "I")
    calls(MethodRef("Ljava/lang/Math;", "min", "(II)I"))
    accesses { owner("Landroid/util/DisplayMetrics;"); name("scaledDensity"); type("F") }
    literals(0.0625f.toRawBits().toLong(), 13.0f.toRawBits().toLong())
}

internal val StartVideoInformerFingerprint = method("StartVideoInformerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    opcodeSequence(Opcode.INVOKE_INTERFACE, Opcode.RETURN_VOID)
    strings("pc")
}
