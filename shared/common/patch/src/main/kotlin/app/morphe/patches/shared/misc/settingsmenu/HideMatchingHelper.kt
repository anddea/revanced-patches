/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2029
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.settingsmenu

import app.morphe.extension.shared.patches.bindings.BaseSettingsMenuFilter
import app.morphe.extension.shared.patches.bindings.SettingsMenuPreferences
import app.morphe.patches.shared.makePublic
import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass

private const val PREFERENCE = "Landroidx/preference/Preference;"
private const val PREFERENCE_GROUP = "Landroidx/preference/PreferenceGroup;"
private const val ARRAY_LIST = "Ljava/util/ArrayList;"

/**
 * Lets `BaseSettingsMenuFilter.hideMatching` walk a preference screen, and hides preferences whose
 * titles are set after the walk. The extension reads the preferences' fields, so private ones are
 * made public.
 */
fun PatchRuntime.injectSettingsMenuFilterHook(needles: ExtMethod) {
    val listField = PreferenceGroupGetPreferenceFingerprintMatch0.field("listField")
    val visibleField = PreferenceSetVisibleFingerprintMatch0.field("visibleField")
    val textFields = klass(PREFERENCE).classDef.instanceFields
        .filter { it.fieldType == "Ljava/lang/CharSequence;" }
        .map { field(PREFERENCE, it.name, it.fieldType) }
    check(textFields.isNotEmpty()) { "No CharSequence fields on $PREFERENCE" }
    makePublic(*textFields.toTypedArray(), listField, visibleField)

    SettingsMenuPreferences.preferences.implement {
        returnValue(param(0).cast(PREFERENCE_GROUP).field(listField))
    }
    SettingsMenuPreferences.isPreferenceGroup.implement {
        whenInstanceOf(param(0), PREFERENCE_GROUP) { returnTrue() }
        returnFalse()
    }
    SettingsMenuPreferences.preferenceTexts.implement {
        val preference = param(0).cast(PREFERENCE)
        val texts = newInstance(ARRAY_LIST)
        textFields.forEach { texts.callVirtual(ARRAY_LIST, "add", "(Ljava/lang/Object;)Z", preference.field(it)) }
        returnValue(texts)
    }
    SettingsMenuPreferences.isVisible.implement {
        returnValue(param(0).cast(PREFERENCE).field(visibleField))
    }
    SettingsMenuPreferences.setVisible.implement {
        param(0).cast(PREFERENCE).call(PreferenceSetVisibleFingerprint, param(1))
        returnVoid()
    }

    PreferenceSetTitleFingerprint.before {
        BaseSettingsMenuFilter.onSetTitle(thisObject, param(0), needles())
    }
}
