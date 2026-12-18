/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.fix.preference

import app.morphe.patches.shared.ANYWHERE
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val PREFERENCE_GROUP = "Landroidx/preference/PreferenceGroup;"
private const val PREFERENCE = "Landroidx/preference/Preference;"

internal val FindPreferenceByIndexFingerprint = method("FindPreferenceByIndexFingerprint") {
    inClass(klass(PREFERENCE_GROUP))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    returns("Landroidx/preference/Preference;")
    accesses { owner(PREFERENCE_GROUP); type("Ljava/util/List;") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any {
                    it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.let { field ->
                        field.definingClass == PREFERENCE_GROUP && field.fieldType == "Ljava/util/List;"
                    } == true
                }
    }
}

internal val FindPreferenceByIndexFingerprintMatch0 = FindPreferenceByIndexFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(PREFERENCE_GROUP); type("Ljava/util/List;") }
}

internal val PreferenceScreenSyntheticFingerprint = method("PreferenceScreenSyntheticFingerprint") {
    name("run")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    strings(":android:show_fragment_args")
    calls { params(); returns("Landroidx/preference/PreferenceScreen;") }
    opcode(Opcode.RETURN_VOID)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.let { call ->
                        call.parameterTypes.isEmpty() && call.returnType == "Landroidx/preference/PreferenceScreen;"
                    } == true
                }
    }
}

internal val PreferenceScreenSyntheticFingerprintMatch1 = PreferenceScreenSyntheticFingerprint.point {
    string(":android:show_fragment_args")
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("Landroidx/preference/PreferenceScreen;") }
    }
}

internal val SetPreferenceIconFingerprint = method("SetPreferenceIconFingerprint") {
    inClass(klass(PREFERENCE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/graphics/drawable/Drawable;")
    returns("V")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val PreferenceKeyFingerprint = method("PreferenceKeyFingerprint") {
    inClass(klass(PREFERENCE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("Z")
    accesses { owner(PREFERENCE); type("Ljava/lang/String;") }
    calls { owner("Landroid/text/TextUtils;"); params("Ljava/lang/CharSequence;"); returns("Z") }
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val PreferenceKeyFingerprintMatch0 = PreferenceKeyFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(PREFERENCE); type("Ljava/lang/String;") }
    then {
        invoke(Opcode.INVOKE_STATIC) {
            owner("Landroid/text/TextUtils;")
            params("Ljava/lang/CharSequence;")
            returns("Z")
        }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(PREFERENCE); type("Ljava/lang/String;") }
}

internal val SetPreferenceIconSpaceReservedFingerprint = method("SetPreferenceIconSpaceReservedFingerprint") {
    inClass(klass(PREFERENCE))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    returns("V")
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQ, Opcode.IPUT_BOOLEAN, Opcode.INVOKE_VIRTUAL, Opcode.RETURN_VOID)
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                (0 until instructions.size - 4).any { index ->
                    val call = instructions[index + 3].methodRef
                    instructions[index].opcode == Opcode.IGET_BOOLEAN &&
                            instructions[index].fieldRef?.definingClass == PREFERENCE &&
                            instructions[index + 1].opcode == Opcode.IF_EQ &&
                            instructions[index + 2].opcode == Opcode.IPUT_BOOLEAN &&
                            instructions[index + 2].fieldRef?.definingClass == PREFERENCE &&
                            instructions[index + 3].opcode == Opcode.INVOKE_VIRTUAL &&
                            call?.definingClass == PREFERENCE &&
                            call.parameterTypes.isEmpty() && call.returnType == "V" &&
                            instructions[index + 4].opcode == Opcode.RETURN_VOID
                }
    }
}
