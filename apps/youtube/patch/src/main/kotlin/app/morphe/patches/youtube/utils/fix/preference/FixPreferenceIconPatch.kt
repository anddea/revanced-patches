/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.fix.preference

import app.morphe.extension.youtube.patches.general.bindings.FixPreferenceIconPatch
import app.morphe.extension.youtube.patches.general.bindings.PreferenceAccess
import app.morphe.patches.shared.settingmenu.PreferenceGroupFindPreferenceFingerprint
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.point

private const val PREFERENCE = "Landroidx/preference/Preference;"
private const val PREFERENCE_GROUP = "Landroidx/preference/PreferenceGroup;"

/**
 * Adds [hook] before the method that runs after the YouTube settings screen is built returns.
 * [hook] gets the settings screen (not null).
 */
internal fun addPreferenceScreenHook(hook: CodeScope.(screen: ValueRef) -> Unit) {
    val getPreferenceScreen = requireNotNull(PreferenceScreenSyntheticFingerprintMatch1.instruction.methodRef)
    // 21.51 types getPreferenceScreen on the base fragment class while the runnable field holds the subclass.
    val fragmentField = requireNotNull(
        PreferenceScreenSyntheticFingerprint.method.instructions.firstOrNull {
            it.opcode == Opcode.IGET_OBJECT &&
                it.fieldRef?.definingClass == PreferenceScreenSyntheticFingerprint.owner
        }?.fieldRef
    )
    // 21.45+ reuses the fragment register and p0 before returning, and after {} reads p0 saved at entry.
    PreferenceScreenSyntheticFingerprint.after {
        val screen = thisObject.fieldOfType(fragmentField.fieldType)
            .callVirtual(getPreferenceScreen.definingClass, getPreferenceScreen.name, getPreferenceScreen.proto)
        whenNotNull(screen) { hook(screen) }
    }
}

/**
 * Fixes broken preference icons in the old AndroidX settings screen.
 *
 * Based on Morphe's preference icon fix, with RVX's own settings icon preserved.
 */
val fixPreferenceIconPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        val iconDrawableField = SetPreferenceIconFingerprint.point {
            opcode(Opcode.IPUT_OBJECT)
            field { type("Landroid/graphics/drawable/Drawable;") }
        }.field()
        val iconResourceField = SetPreferenceIconFingerprint.point {
            opcode(Opcode.IPUT)
            field { type("I") }
        }.field()
        val notifyPreferenceChanged = SetPreferenceIconFingerprint.point {
            invokeVirtual { owner(PREFERENCE); params(); returns("V") }
        }.callee()
        val setPreferenceIconResource = klass(PREFERENCE).addMethod("patch_setPreferenceIconResource", "(I)V") {
            thisObject.set(iconResourceField, param(0))
            thisObject.set(iconDrawableField, nullObject)
            thisObject.call(notifyPreferenceChanged)
            returnVoid()
        }
        val preferenceKeyField = PreferenceKeyFingerprintMatch0.field()
        val preferencesField = FindPreferenceByIndexFingerprintMatch0.field()

        PreferenceAccess.findPreference.implement {
            returnValue(param(0).cast(PREFERENCE_GROUP).call(PreferenceGroupFindPreferenceFingerprint, param(1)))
        }
        PreferenceAccess.preferences.implement { returnValue(param(0).cast(PREFERENCE_GROUP).field(preferencesField)) }
        PreferenceAccess.isPreference.implement {
            whenInstanceOf(param(0), PREFERENCE) { returnTrue() }
            returnFalse()
        }
        PreferenceAccess.preferenceKey.implement { returnValue(param(0).cast(PREFERENCE).field(preferenceKeyField)) }
        PreferenceAccess.setIconSpaceReserved.implement {
            param(0).cast(PREFERENCE).call(SetPreferenceIconSpaceReservedFingerprint, param(1))
            returnVoid()
        }
        PreferenceAccess.setIconResource.implement {
            param(0).cast(PREFERENCE).call(setPreferenceIconResource, param(1))
            returnVoid()
        }
        PreferenceAccess.setIcon.implement {
            param(0).cast(PREFERENCE).call(SetPreferenceIconFingerprint, param(1))
            returnVoid()
        }

        addPreferenceScreenHook { screen -> FixPreferenceIconPatch.fixPreferenceIcons(screen) }
    }
}
