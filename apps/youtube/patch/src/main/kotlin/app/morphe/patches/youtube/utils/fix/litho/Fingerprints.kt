/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/907
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.utils.fix.litho

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.scrollTopParentFingerprint
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val scrollPositionFingerprint = methods("scrollPositionFingerprint") {
    returns("V")
    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params("Landroid/os/Bundle;")
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.INVOKE_DIRECT
    )
    strings("scroll_position")
    custom {
        info.accessFlags.toInt() == (AccessFlags.PROTECTED or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L")
    }
}

internal val scrollPositionFingerprintMatch0 = scrollPositionFingerprint.single().point {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.INVOKE_DIRECT) }
}.previous { opcode(Opcode.IF_NEZ) }

// YouTube 21.51 inlines scroll position restoration into a multi-parameter method and calls scrollToTop via invoke-virtual.
internal val scrollPositionFingerprint2151 = method("scrollPositionFingerprint2151") {
    returns("V")
    strings("scroll_position")
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.INVOKE_VIRTUAL
    )
    custom { parameterTypes.contains("Landroid/os/Bundle;") }
}

internal val scrollPositionFingerprint2151Match0 = scrollPositionFingerprint2151.point {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
}.previous { opcode(Opcode.IF_NEZ) }

// The patch resolves this against the class of scrollTopParentFingerprint.
internal val scrollTopFingerprint = method("scrollTopFingerprint") {
    inClass(classTarget("scrollTopParentFingerprint class") { scrollTopParentFingerprint.method.classDef })
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
        Opcode.GOTO,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_INTERFACE
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
    // 20.05 has identical copies of this method; Morphe hooks the first in class order.
    rankBy("class order") { -method.classDef.methods.indexOfFirst { it.name == method.name && it.proto == method.proto } }
}

internal val scrollTopFingerprintMatch5 = scrollTopFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.GOTO) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.INVOKE_INTERFACE) }
}

internal val scrollTopFingerprint2016 = method("scrollTopFingerprint2016") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.CONST_4,
        Opcode.INVOKE_VIRTUAL,
        Opcode.GOTO,
        Opcode.IGET_OBJECT,
        Opcode.IF_EQZ,
        Opcode.INVOKE_INTERFACE
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val swipeRefreshLayoutFingerprint = method("swipeRefreshLayoutFingerprint") {
    inClass(klass("Landroidx/swiperefreshlayout/widget/SwipeRefreshLayout;"))
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    calls { owner("Landroid/view/View;"); name("canScrollVertically"); params("I"); returns("Z") }
}

internal val swipeRefreshLayoutFingerprintMatch3 = swipeRefreshLayoutFingerprint.point {
    invokeVirtual { owner("Landroid/view/View;"); name("canScrollVertically"); params("I"); returns("Z") }
    then { opcode(Opcode.MOVE_RESULT) }
}

internal val backToRefreshFeatureFlagFingerprint = methods("backToRefreshFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(45359221L)
}

/**
 * Back pressed in the feed, when there is no pane left to go back to.
 * Scrolls the feed to the top, and returns whether back was handled.
 *
 * The first match is the call that scrolls. Its interface has several implementations
 * that do the same, but this method is the only caller.
 */
internal val RecyclerViewTopScrollingCallingMethodFingerprint = method("RecyclerViewTopScrollingCallingMethodFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    // YouTube 21.51 removed flag 45414493; keep 45385099 to distinguish the feed fragment from the sibling class.
    literals(45359224L)
    calls { returns("V"); params() }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
            instructions.any { it.literal == 45414493L || it.literal == 45385099L }
    }
}

internal val RecyclerViewTopScrollingCallingMethodFingerprintMatch0 = RecyclerViewTopScrollingCallingMethodFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { returns("V"); params() }
    then(within = 5) { literal(45359224L) }
}.previous { invoke(Opcode.INVOKE_INTERFACE) { returns("V"); params() } }
