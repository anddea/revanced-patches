/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-08.
 */

package app.morphe.patches.youtube.general.components

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.typeMatches
import app.morphe.patches.youtube.utils.resourceid.accountSwitcherAccessibility
import app.morphe.patches.youtube.utils.resourceid.compactLink
import app.morphe.patches.youtube.utils.resourceid.compactListItem
import app.morphe.patches.youtube.utils.resourceid.editSettingsAction
import app.morphe.patches.youtube.utils.resourceid.toolTipContentView
import app.morphe.patches.youtube.utils.resourceid.ytCallToAction
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val accountListFingerprint = method("accountListFingerprint") {
    inClass(classTarget("accountListParentFingerprint class") { accountListParentFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL or AccessFlags.SYNTHETIC)
    literals(ytCallToAction)
}

internal val accountListParentFingerprint = method("accountListParentFingerprint") {
    literals(compactListItem)
}

private val accountMenuOpcodes = listOf(
    Opcode.INVOKE_STATIC,
    Opcode.MOVE_RESULT_OBJECT,
    Opcode.INVOKE_STATIC,
    Opcode.IGET,
    Opcode.AND_INT_LIT16
)

internal val accountMenuFingerprint = method("accountMenuFingerprint") {
    inClass(classTarget("accountMenuParentFingerprint class") { accountMenuParentFingerprint.method.classDef })
    returns("V")
    opcodeSequence(*accountMenuOpcodes.toTypedArray())
}

internal val accountMenuFingerprintMatch0 = accountMenuFingerprint.point {
    opcode(accountMenuOpcodes.first())
    accountMenuOpcodes.drop(1).forEach { then { opcode(it) } }
}.previous { opcode(Opcode.INVOKE_STATIC) }.previous { opcode(Opcode.INVOKE_STATIC) }

internal val accountMenuParentFingerprint = method("accountMenuParentFingerprint") {
    opcodeSequence(
        Opcode.CONST,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT
    )
    literals(compactLink)
}

internal val accountSwitcherAccessibilityLabelFingerprint = method("accountSwitcherAccessibilityLabelFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    literals(accountSwitcherAccessibility)
}

internal val appBlockingCheckResultToStringFingerprint = method("appBlockingCheckResultToStringFingerprint") {
    returns("Ljava/lang/String;")
    stringsContaining("AppBlockingCheckResult{intent=")
}


internal val pipNotificationFingerprint = method("pipNotificationFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    literals(editSettingsAction)
}

internal val tooltipContentFullscreenFingerprint = methods("tooltipContentFullscreenFingerprint") {
    returns("V")
    literals(45384061L)
}

internal val tooltipContentViewFingerprint = method("tooltipContentViewFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    literals(toolTipContentView)
}

internal val SyncButtonFingerprint = method("SyncButtonFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    literals(getResourceId(ResourceType.LAYOUT, "sync_button"))
    calls { name("inflate"); returns("Landroid/view/View;") }
    opcode(Opcode.MOVE_RESULT_OBJECT)
}

internal val SyncButtonFingerprintMatch2 = SyncButtonFingerprint.point {
    literal(getResourceId(ResourceType.LAYOUT, "sync_button"))
    then(within = ANYWHERE) { invoke(Opcode.INVOKE_VIRTUAL) { name("inflate"); returns("Landroid/view/View;") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

/**
 * Shows a HaTS survey ("Which of these issues do you have?") in the bottom UI container.
 */
internal val HatsSurveyDisplayFingerprint = methods("HatsSurveyDisplayFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    calls {
        owner("Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;")
        params()
        returns("Lcom/google/android/apps/youtube/app/common/ui/bottomui/HatsContainer;")
    }
    callsMethod {
        definingClass == "Lcom/google/android/apps/youtube/app/common/ui/bottomui/BottomUiContainer;" &&
                returnType == "V" &&
                parameterTypes.size == 3 &&
                parameterTypes.all { typeMatches(it, "L") }
    }
}

/**
 * Makes the engagement panels extend behind the navigation bar, which hides the bottom
 * of the panels that do not add the bottom padding themselves, such as the live chat.
 */
internal val EngagementPanelEdgeToEdgeFeatureFlagFingerprint = methods("EngagementPanelEdgeToEdgeFeatureFlagFingerprint") {
    literals(45744676L)
}

private val showFloatingMicrophoneButtonClass = classTarget("ShowFloatingMicrophoneButtonParentFingerprint class") {
    val all = ShowFloatingMicrophoneButtonParentFingerprint.all
    val preferred = all.filterNot {
        it.method.classDef.interfaces.contains($$"Landroid/view/View$OnClickListener;")
    }
    (preferred.ifEmpty { all }).single().method.classDef
}

/**
 * 21.11+
 *
 * Resolves using the method found in [ShowFloatingMicrophoneButtonParentFingerprint]
 */
internal val ShowFloatingMicrophoneButtonFingerprint = method("ShowFloatingMicrophoneButtonFingerprint") {
    inClass(showFloatingMicrophoneButtonClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;", "Lcom/google/android/libraries/quantum/fab/FloatingActionButton;", "Landroid/view/ViewStub;")
    opcode(Opcode.IGET_BOOLEAN)
}

internal val ShowFloatingMicrophoneButtonFingerprintMatch0 =
    ShowFloatingMicrophoneButtonFingerprint.point { opcode(Opcode.IGET_BOOLEAN) }

/**
 * 21.25+
 *
 * Same as [ShowFloatingMicrophoneButtonFingerprint], but the button is inflated later from a ViewStub.
 * Used instead of [ShowFloatingMicrophoneButtonFingerprint] with some server layout experiments.
 */
internal val ShowFloatingMicrophoneButtonStubFingerprint = method("ShowFloatingMicrophoneButtonStubFingerprint") {
    inClass(showFloatingMicrophoneButtonClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;", "Landroid/view/ViewStub;", "Landroid/view/ViewStub;")
    opcode(Opcode.IGET_BOOLEAN)
}

internal val ShowFloatingMicrophoneButtonStubFingerprintMatch0 =
    ShowFloatingMicrophoneButtonStubFingerprint.point { opcode(Opcode.IGET_BOOLEAN) }

/**
 * 21.11+
 */
internal val ShowFloatingMicrophoneButtonParentFingerprint = methods("ShowFloatingMicrophoneButtonParentFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params("Z")
    strings("Current FAB View Wrapper does not support this operation. Text: ")
}

/**
 * ~ 21.10
 */
internal val ShowFloatingMicrophoneButtonLegacyFingerprint = method("ShowFloatingMicrophoneButtonLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    literals(getResourceId(ResourceType.ID, "fab"))
    opcode(Opcode.CHECK_CAST, Opcode.IGET_BOOLEAN)
    custom {
        instructions.any {
            it.opcode == Opcode.CHECK_CAST && it.typeRef?.endsWith("/FloatingActionButton;") == true
        }
    }
}

internal val ShowFloatingMicrophoneButtonLegacyFingerprintMatch2 = ShowFloatingMicrophoneButtonLegacyFingerprint.point {
    literal(getResourceId(ResourceType.ID, "fab"))
    then(within = 11) {
        opcode(Opcode.CHECK_CAST)
        where { typeRef?.endsWith("/FloatingActionButton;") == true }
    }
    then(within = 16) { opcode(Opcode.IGET_BOOLEAN) }
}

/**
 * Rounded box of an element in the fullscreen engagement panel, such as the channel bar.
 */
internal val MetadataHighlightsColumnMeasureFingerprint = method("MetadataHighlightsColumnMeasureFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/player/overlay/fullscreenengagement/layout/MetadataHighlightsColumnLinearLayout;"))
    name("onMeasure")
    returns("V")
    params("I", "I")
}
