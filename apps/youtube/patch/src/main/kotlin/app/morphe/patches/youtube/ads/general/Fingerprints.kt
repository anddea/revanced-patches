/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.ads.general

import app.morphe.patches.shared.ads.playerBytesAdLayoutFingerprint
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.resourceid.badgeLabel
import app.morphe.patches.youtube.utils.resourceid.fullScreenEngagementAdContainer
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val compactYpcOfferModuleViewFingerprint = methods("compactYpcOfferModuleViewFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params("I", "I")
    opcodeSequence(
        Opcode.ADD_INT_2ADDR,
        Opcode.ADD_INT_2ADDR,
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID
    )
    name("onMeasure")
    custom { owner.endsWith("/CompactYpcOfferModuleView;") }
}

internal val compactYpcOfferModuleViewFingerprintMatch0 = compactYpcOfferModuleViewFingerprint.single().point {
    opcode(Opcode.ADD_INT_2ADDR)
    then { opcode(Opcode.ADD_INT_2ADDR) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.RETURN_VOID) }
}
    .previous { opcode(Opcode.INVOKE_VIRTUAL) }
    .previous { opcode(Opcode.ADD_INT_2ADDR) }
    .previous { opcode(Opcode.ADD_INT_2ADDR) }

internal val fullScreenEngagementAdContainerFingerprint = method("fullScreenEngagementAdContainerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(fullScreenEngagementAdContainer)
    custom { instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "add" } }
}

/**
 * There are two classes where R.id.badge_label[badgeLabel] is used; the label is the one returned as a view.
 */
internal val shortsPaidPromotionFingerprint = method("shortsPaidPromotionFingerprint") {
    literals(badgeLabel)
    returns("Landroid/widget/TextView;")
}

internal val PlayerOverlayTimelyShelfFingerprint = methods("PlayerOverlayTimelyShelfFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/Object;")
    strings(
        "player_overlay_timely_shelf",
        "innertube_cue_range",
        "Null id",
        "Null onExitActions"
    )
}

// YouTube 21.39: the timely shelf handler was split up; "player_overlay_timely_shelf" is now
// compared inside a switch-lambda (Object)V that also contains "menu_item_stable_volume".
// YouTube 21.51 moves "menu_item_stable_volume" to a different lambda; match via Optional.get() as well.
internal val playerOverlayTimelyShelfSwitchFingerprint = method("playerOverlayTimelyShelfSwitchFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Ljava/lang/Object;")
    stringsContaining("player_overlay_timely_shelf")
    calls { owner($$"Lj$/util/Optional;"); name("get"); params(); returns("Ljava/lang/Object;") }
    opcode(Opcode.CHECK_CAST)
}

/**
 * Supplies the future the player waits on before it starts a video that has a
 * player bytes ad slot. The future is completed only once the ad slot is scheduled.
 */
internal val PlayerBytesAdSchedulingFingerprint = method("PlayerBytesAdSchedulingFingerprint") {
    inClass(classTarget("playerBytesAdLayoutFingerprint class") { playerBytesAdLayoutFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC)
    returns("Lj$/util/Optional;")
    paramsLike("L", "L", "Ljava/lang/String;")
}

/**
 * Handles the activated triggers of the ad slots, such as the triggers that enter a slot
 * and the triggers that expire a slot.
 */
internal val LoadVideoAdsFingerprint = method("LoadVideoAdsFingerprint") {
    strings(
        "TriggerBundle doesn't have the required metadata specified by the trigger ",
        "Ping migration no associated ping bindings for activated trigger: ",
    )
    // The triggers are handled by their category.
    accesses { type("I") }
    calls { owner("Landroid/util/SparseArray;"); name("get"); params("I"); returns("Ljava/lang/Object;") }
}

internal val LoadVideoAdsFingerprintMatch0 = LoadVideoAdsFingerprint.point {
    opcode(Opcode.IGET)
    field { type("I") }
    then { invoke { owner("Landroid/util/SparseArray;"); name("get"); params("I"); returns("Ljava/lang/Object;") } }
}.previous {
    opcode(Opcode.IGET)
    field { type("I") }
}
