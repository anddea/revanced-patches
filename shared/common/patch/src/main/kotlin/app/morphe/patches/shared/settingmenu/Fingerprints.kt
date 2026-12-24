package app.morphe.patches.shared.settingmenu

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method

/**
 * PreferenceGroup.findPreference(CharSequence). The null-key guard distinguishes this lookup
 * from other PreferenceGroup methods with a Preference return type.
 */
val PreferenceGroupFindPreferenceFingerprint = method("PreferenceGroupFindPreferenceFingerprint") {
    inClass(klass("Landroidx/preference/PreferenceGroup;"))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/CharSequence;")
    returns("Landroidx/preference/Preference;")
    strings("Key cannot be null")
}
