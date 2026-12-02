/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.auth

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.FieldRef

internal const val GET_PAGE_ID_STRING = ", getPageId="
internal const val IS_INCOGNITO_STRING = ", isIncognito="

internal val AccountIdentityToStringFingerprint = method("AccountIdentityToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    stringsContaining(GET_PAGE_ID_STRING, IS_INCOGNITO_STRING)
}

private val accountIdentityClass = classTarget("AccountIdentityToStringFingerprint class") {
    AccountIdentityToStringFingerprint.method.classDef
}

internal fun getIncognitoStatusFingerprint(incognitoField: FieldRef) = methods("getIncognitoStatusFingerprint") {
    inClass(accountIdentityClass)
    returns("Z")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions[0].opcode == Opcode.IGET_BOOLEAN &&
                instructions[0].fieldRef == incognitoField &&
                instructions.getOrNull(1)?.opcode == Opcode.RETURN
    }
}

internal fun getIncognitoStatusFingerprintMatch0(incognitoField: FieldRef) =
    getIncognitoStatusFingerprint(incognitoField).points {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(incognitoField.definingClass); name(incognitoField.name); type(incognitoField.fieldType) }
        then { opcode(Opcode.RETURN) }
    }

internal fun getPageIdFingerprint(pageIdField: FieldRef) = method("getPageIdFingerprint") {
    inClass(accountIdentityClass)
    returns("Ljava/lang/String;")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions[0].opcode == Opcode.IGET_OBJECT &&
                instructions[0].fieldRef == pageIdField &&
                instructions.getOrNull(1)?.opcode == Opcode.RETURN_OBJECT
    }
}

internal fun isEmptyPageIdFingerprint(pageIdField: FieldRef) = method("isEmptyPageIdFingerprint") {
    inClass(accountIdentityClass)
    returns("Z")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions[0].opcode == Opcode.IGET_OBJECT &&
                instructions[0].fieldRef == pageIdField &&
                instructions.getOrNull(1)?.stringValue == "" &&
                instructions.getOrNull(2)?.let {
                    it.opcode == Opcode.INVOKE_VIRTUAL &&
                            it.methodRef?.descriptor == "Ljava/lang/String;->equals(Ljava/lang/Object;)Z"
                } == true
    }
}

// Both page id fingerprints match the field read at the start of the method.
internal fun pageIdFingerprintMatch0(fingerprint: MethodTarget, pageIdField: FieldRef) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(pageIdField.definingClass); name(pageIdField.name); type(pageIdField.fieldType) }
    }
