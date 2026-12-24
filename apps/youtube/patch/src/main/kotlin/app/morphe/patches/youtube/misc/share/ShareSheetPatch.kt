/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.misc.share

import app.morphe.extension.youtube.patches.bindings.OpenSystemShareSheetActions
import app.morphe.extension.youtube.patches.bindings.OpenSystemShareSheetPatch
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.CHANGE_SHARE_SHEET
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.patch
import app.reseam.patch.point

private const val MESSAGE_LITE = "Lcom/google/protobuf/MessageLite;"

/** Opens the system share sheet with [endpoint], and skips the in-app share sheet when it opened. */
private fun CodeScope.openSystemShareSheet(endpoint: ValueRef) =
    whenTrue(OpenSystemShareSheetPatch.openSystemShareSheet(endpoint.callInterface(MESSAGE_LITE, "toByteArray", "()[B"))) {
        returnVoid()
    }

/**
 * The endpoint is unpacked from the command with the extension descriptor,
 * a static field of the endpoint class, and then cast to the endpoint class.
 * Returns false if the method does not unpack the endpoint.
 */
private fun MethodTarget.openSystemShareSheetAfterEndpointCast(): Boolean {
    val staticFieldClasses = mutableSetOf<String>()
    val endpointClass = method.instructions.firstNotNullOfOrNull { instruction ->
        if (instruction.opcode == Opcode.SGET_OBJECT) staticFieldClasses += instruction.fieldRef!!.definingClass
        instruction.typeRef?.takeIf { instruction.opcode == Opcode.CHECK_CAST && it in staticFieldClasses }
    } ?: return false

    point {
        opcode(Opcode.SGET_OBJECT)
        field { owner(endpointClass) }
        then(within = ANYWHERE) { checkCast(endpointClass) }
    }.captureAs("endpoint").after { openSystemShareSheet(capture("endpoint")) }
    return true
}

private val rows = SettingsRows()

@Suppress("unused")
val shareSheetPatch = patch(CHANGE_SHARE_SHEET.title) {
    description(CHANGE_SHARE_SHEET.summary)

    dependsOn(
        sharedExtensionPatch,
        settingsPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_CATEGORY: MISC_EXPERIMENTAL_FLAGS",
                "SETTINGS: CHANGE_SHARE_SHEET"
            )
        )
        CHANGE_SHARE_SHEET.markIncluded()

        // The only method of the class that takes an optional sheet id dismisses the action sheet.
        val dismissActionSheetMethod = ShowActionSheetCommandFingerprint.method.classDef.methods.single { method ->
            method.info.proto.endsWith(")V") &&
                    method.parameterTypes.singleOrNull()?.endsWith("/util/Optional;") == true
        }
        val actionSheetController = ShowActionSheetCommandFingerprint.owner
        val optionalType = dismissActionSheetMethod.parameterTypes.single()

        OpenSystemShareSheetActions.dismissActionSheet.implement {
            param(0).cast(actionSheetController).callVirtual(
                actionSheetController,
                dismissActionSheetMethod.name,
                dismissActionSheetMethod.info.proto,
                callStatic(optionalType, "empty", "()$optionalType"),
            )
            returnVoid()
        }

        ShowActionSheetCommandFingerprint.before { OpenSystemShareSheetPatch.setActionSheetController(thisObject) }

        // Open the system share sheet and skip the share panel request,
        // so the in-app share sheet is never opened.
        check(ShareEndpointCommandFingerprint.openSystemShareSheetAfterEndpointCast()) {
            "Could not find share endpoint cast"
        }

        // 20.x unpacks the endpoint in this method, newer versions get the endpoint as p1.
        if (!ShareEntityEndpointCommandFingerprint.openSystemShareSheetAfterEndpointCast()) {
            ShareEntityEndpointCommandFingerprint.before { openSystemShareSheet(param(0)) }
        }
    }
}
