/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2029
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.settingsmenu

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private const val PREFERENCE = "Landroidx/preference/Preference;"
private const val PREFERENCE_GROUP = "Landroidx/preference/PreferenceGroup;"

/**
 * Preference.setTitle(CharSequence). setSummary shares the parameter type but is not final.
 */
val PreferenceSetTitleFingerprint = method("PreferenceSetTitleFingerprint") {
    inClass(klass(PREFERENCE))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/CharSequence;")
    returns("V")
}

/**
 * Preference.setVisible(boolean). Only (Z)V setter that stores + notifies via a listener field.
 */
internal val PreferenceSetVisibleFingerprint = method("PreferenceSetVisibleFingerprint") {
    inClass(klass(PREFERENCE))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    returns("V")
    accesses { owner(PREFERENCE) }
    opcode(Opcode.IPUT_BOOLEAN, Opcode.IGET_OBJECT)
}

internal val PreferenceSetVisibleFingerprintMatch0 = PreferenceSetVisibleFingerprint.point {
    opcode(Opcode.IPUT_BOOLEAN)
    field { owner(PREFERENCE) }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(PREFERENCE) }
    }
}.previous {
    opcode(Opcode.IPUT_BOOLEAN)
    field { owner(PREFERENCE) }
}

/**
 * PreferenceGroup.getPreference(int). The captured iget yields the backing list field ref.
 */
internal val PreferenceGroupGetPreferenceFingerprint = method("PreferenceGroupGetPreferenceFingerprint") {
    inClass(klass(PREFERENCE_GROUP))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    returns(PREFERENCE)
    accesses { owner(PREFERENCE_GROUP); type("Ljava/util/List;") }
}

internal val PreferenceGroupGetPreferenceFingerprintMatch0 = PreferenceGroupGetPreferenceFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(PREFERENCE_GROUP); type("Ljava/util/List;") }
}
