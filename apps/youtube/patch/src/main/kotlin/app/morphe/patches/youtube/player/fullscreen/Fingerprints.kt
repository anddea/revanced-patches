/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.fullscreen

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.youtube.utils.resourceid.appRelatedEndScreenResults
import app.morphe.patches.youtube.utils.resourceid.fullScreenEngagementPanel
import app.morphe.patches.youtube.utils.resourceid.playerVideoTitleView
import app.morphe.patches.youtube.utils.resourceid.quickActionsElementContainer
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

/**
 * 19.46+
 */
internal val OpenVideosFullscreenPortraitFingerprint = method("OpenVideosFullscreenPortraitFingerprint") {
    returns("V")
    paramsLike("L", "Lj$/util/Optional;")
    opcode(Opcode.MOVE_RESULT)
    literals(45666112L)
}

internal val OpenVideosFullscreenPortraitFingerprintMatch1 = OpenVideosFullscreenPortraitFingerprint.point {
    opcode(Opcode.MOVE_RESULT) // Conditional check to modify.
    // Open videos fullscreen portrait feature flag (distance increased to 7 in YouTube 21.51).
    then(within = 8) { literal(45666112L) }
}

internal val OpenVideosFullscreenPortraitFingerprintMatch0 = OpenVideosFullscreenPortraitFingerprintMatch1.previous {
    opcode(Opcode.MOVE_RESULT)
}

internal val OpenVideosFullscreenPortraitFingerprintMatch2 = OpenVideosFullscreenPortraitFingerprint.point {
    opcode(Opcode.MOVE_RESULT)
    then(within = 8) { literal(45666112L) }
    then(within = 11) { opcode(Opcode.MOVE_RESULT) }
}

internal val AdPlayerFullscreenFingerprint = method("AdPlayerFullscreenFingerprint") {
    strings("Ad player fullscreen state entity is null in onSuccess on exit")
    calls {
        name("getFullscreenForced") // Oddly only this method is not obfuscated.
        returns("Ljava/lang/Boolean;")
        params()
    }
    opcode(Opcode.INVOKE_VIRTUAL)
}

internal val AdPlayerFullscreenFingerprintMatch2 = AdPlayerFullscreenFingerprint.point {
    string("Ad player fullscreen state entity is null in onSuccess on exit")
    then(within = ANYWHERE) { invoke { name("getFullscreenForced"); returns("Ljava/lang/Boolean;"); params() } }
    then(within = 11) { invoke(Opcode.INVOKE_VIRTUAL) { params(); returns("V") } }
}

internal val BroadcastReceiverFingerprint = method("BroadcastReceiverFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/content/Context;", "Landroid/content/Intent;")
    strings(
        "android.intent.action.SCREEN_ON",
        "android.intent.action.SCREEN_OFF",
        "android.intent.action.BATTERY_CHANGED"
    )
    custom { classDef.superclass == "Landroid/content/BroadcastReceiver;" }
}

internal val FullScreenEngagementPanelFingerprint = method("FullScreenEngagementPanelFingerprint") {
    returnsLike("L")
    paramsLike("L")
    literals(fullScreenEngagementPanel)
}

/**
 * This fingerprint is compatible with YouTube v18.42.41+
 */
internal val LandScapeModeConfigFingerprint = method("LandScapeModeConfigFingerprint") {
    returns("Z")
    literals(45446428L)
}

internal val PlayerTitleViewFingerprint = method("PlayerTitleViewFingerprint") {
    returns("V")
    literals(playerVideoTitleView)
}

internal val LegacyQuickActionsElementSyntheticFingerprint = method("LegacyQuickActionsElementSyntheticFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/View;")
    literals(quickActionsElementContainer)
    custom { AccessFlags.SYNTHETIC.isSet(classDef.info.accessFlags) }
}

private val appRelatedEndScreenResultsMethods = methods("appRelatedEndScreenResultsMethods") {
    returns("V")
    literals(appRelatedEndScreenResults)
}

// Only its class is used.
internal val RelatedEndScreenResultsFingerprint = classTarget("RelatedEndScreenResultsFingerprint") {
    appRelatedEndScreenResultsMethods.all.map { it.method.classDef }.distinctBy { it.descriptor }.single()
}

internal val YouTubePlayerOverlaysLayoutConstructorFingerprint = methods("YouTubePlayerOverlaysLayoutConstructorFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/common/player/overlay/YouTubePlayerOverlaysLayout;"))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("Landroid/content/Context;", "Landroid/util/AttributeSet;")
    opcode(Opcode.RETURN_VOID)
}

internal val YouTubePlayerOverlaysLayoutConstructorFingerprintMatch0 = YouTubePlayerOverlaysLayoutConstructorFingerprint.points {
    opcode(Opcode.RETURN_VOID)
}

internal val YouTubePlayerViewOnLayoutFingerprint = method("YouTubePlayerViewOnLayoutFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/player/YouTubePlayerViewNotForReflection;"))
    name("onLayout")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    params("Z", "I", "I", "I", "I")
    opcode(Opcode.RETURN_VOID)
}

internal val YouTubePlayerViewOnLayoutFingerprintMatch0 = YouTubePlayerViewOnLayoutFingerprint.point {
    opcode(Opcode.RETURN_VOID)
}

/**
 * Matches the method that processes the quick actions container view.
 * Used to inject a top margin adjustment into the quick actions bar.
 */
internal val QuickActionsElementSyntheticFingerprint = method("QuickActionsElementSyntheticFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;")
    literals(getResourceId(ResourceType.ID, "quick_actions_element_container"))
    opcode(Opcode.CHECK_CAST)
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Landroid/view/ViewGroup;" } }
}

internal val QuickActionsElementSyntheticFingerprintMatch1 = QuickActionsElementSyntheticFingerprint.point {
    literal(getResourceId(ResourceType.ID, "quick_actions_element_container"))
    then(within = 11) { checkCast("Landroid/view/ViewGroup;") }
}
