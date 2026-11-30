/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.formfactor

import app.morphe.extension.youtube.patches.general.bindings.ChangeFormFactorPatch
import app.morphe.patches.shared.CLIENT_INFO_CLASS_DESCRIPTOR
import app.morphe.patches.shared.createPlayerRequestBodyWithModelFingerprint
import app.morphe.patches.shared.spoof.guide.addClientInfoHook
import app.morphe.patches.youtube.player.action.restoreOldVideoActionBarPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.navigation.navigationBarHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.CHANGE_FORM_FACTOR
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_00_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_30_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val changeFormFactorPatch = patch(CHANGE_FORM_FACTOR.title) {
    description(CHANGE_FORM_FACTOR.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        playerTypeHookPatch,
        navigationBarHookPatch,
        restoreOldVideoActionBarPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        val formFactorEnumClass = formFactorEnumConstructorFingerprint.owner

        val ordinal = createPlayerRequestBodyWithModelFingerprint.point {
            opcode(Opcode.IGET)
            field { owner(formFactorEnumClass); type("I") }
        }
        val clientFormFactorOrdinalField = ordinal.next {
            opcode(Opcode.IPUT)
            field { owner(CLIENT_INFO_CLASS_DESCRIPTOR); type("I") }
        }.field("clientFormFactorOrdinalField")

        // This patch changes the 'clientFormFactor' value to a different value
        ordinal.captureAs("ordinal").after {
            capture("ordinal").assign(ChangeFormFactorPatch.overrideFormFactor(capture("ordinal")))
        }

        // Changing 'clientFormFactor' in all requests will also affect the navigation bar
        // If 'clientFormFactor' is 'AUTOMOTIVE_FORM_FACTOR', the 'Shorts' button in the navigation bar will change to 'Explore'
        // To fix this side effect, requests to the '/guide' endpoint, which are related to navigation buttons, use the original 'clientFormFactor'
        addClientInfoHook { clientInfo ->
            clientInfo.set(clientFormFactorOrdinalField, ChangeFormFactorPatch.getFormFactor())
        }

        // 20.05 computes the width from a Context first; later releases take it as the parameter.
        widthDpUIFingerprint.point { opcode(Opcode.IF_NEZ) }.captureArgumentAs("widthDp", 0).before {
            capture("widthDp").assign(ChangeFormFactorPatch.getWidthDp(capture("widthDp")))
        }

        // Responsive container size classes were introduced in 21.30.
        if (is_21_30_or_greater) {
            getResponsiveContainerPropertiesFingerprint.before {
                param(0).assign(ChangeFormFactorPatch.getResponsiveContainerWidth(param(0)))
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "PREFERENCE_CATEGORY: GENERAL_EXPERIMENTAL_FLAGS",
                "SETTINGS: CHANGE_FORM_FACTOR",
            )
        )
        CHANGE_FORM_FACTOR.markIncluded()

        // endregion

        if (is_20_00_or_greater) {
            RepeatedItemSectionRendererFingerprintMatch1
                .captureArgumentAs("list", 0)
                .captureArgumentAs("listIndex", 1)
                .before {
                    whenFalse(ChangeFormFactorPatch.checkItemSectionRenderer(capture("list"), capture("listIndex"))) {
                        returnVoid()
                    }
                }
        }
    }
}
