package app.morphe.patches.music.ads.general

import app.morphe.patches.music.utils.resourceid.buttonContainer
import app.morphe.patches.music.utils.resourceid.floatingLayout
import app.morphe.patches.music.utils.resourceid.modernDialogBackground
import app.morphe.patches.music.utils.resourceid.musicNotifierShelf
import app.morphe.patches.music.utils.resourceid.privacyTosFooter
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.PointMatch
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods

internal val accountMenuFooterFingerprint = method("accountMenuFooterFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    opcodeSequence(
        Opcode.CONST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.IGET_OBJECT
    )
    literals(privacyTosFooter)
}

internal val floatingLayoutFingerprint = method("floatingLayoutFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(floatingLayout)
}

internal val getPremiumDialogParentFingerprint = method("getPremiumDialogParentFingerprint") {
    returns("Landroid/graphics/drawable/Drawable;")
    exactFlags(AccessFlags.PROTECTED)
    params("Landroid/content/Context;")
    literals(modernDialogBackground)
}

internal val getPremiumDialogFingerprint = method("getPremiumDialogFingerprint") {
    inClass(classTarget("getPremiumDialogParentFingerprint class") { getPremiumDialogParentFingerprint.method.classDef })
    returns("Landroid/app/Dialog;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/os/Bundle;")
    calls {
        owner("Landroid/app/Dialog;")
        name("setContentView")
        params("Landroid/view/View;")
        returns("V")
    }
}

internal val getPremiumTextViewFingerprint = methods("getPremiumTextViewFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IGET_BOOLEAN,
        Opcode.CONST_4,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_STATIC
    )
    strings("FEmusic_history")
}

/** The `get premium` flag read, followed by the visibility constant [constOpcode] and the views it applies to. */
internal fun premiumTextViewFlag(constOpcode: Opcode): PointMatch.() -> Unit = {
    opcode(Opcode.IGET_BOOLEAN)
    then { opcode(constOpcode) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.INVOKE_STATIC) }
}

// 9.40: the visibility constant after the "get premium" flag is `const/16` instead of `const/4`.
internal val getPremiumTextViewV940Fingerprint = method("getPremiumTextViewV940Fingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.IGET_BOOLEAN,
        Opcode.CONST_16,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_STATIC
    )
    strings("FEmusic_history")
}

internal val notifierShelfFingerprint = method("notifierShelfFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(musicNotifierShelf, buttonContainer)
}

/**
 * Lazily builds the in-player ad overlay (ad title, ad progress text, skip ad button).
 * Matches the findViewById call for skip_ad_button, whose receiver is the overlay root.
 *
 * Older app versions build the overlay in a separate method that returns the root view,
 * newer versions inline it into a method with no parameters. The method signature is not
 * declared so both match.
 */
internal val AdOverlayInflateFingerprint = methods("AdOverlayInflateFingerprint") {
    literals(
        getResourceId(ResourceType.LAYOUT, "default_ad_overlay"),
        getResourceId(ResourceType.ID, "skip_ad_button"),
    )
    calls { name("inflate") }
    opcode(Opcode.INVOKE_VIRTUAL)
    calls { name("findViewById"); returns("Landroid/view/View;") }
}

/** The `findViewById` of the skip ad button, whose receiver is the overlay root. */
internal val adOverlaySkipButtonLookup: PointMatch.() -> Unit = {
    literal(getResourceId(ResourceType.LAYOUT, "default_ad_overlay"))
    then(within = ANYWHERE) { invoke { name("inflate") } }
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.ID, "skip_ad_button")) }
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_VIRTUAL) { name("findViewById"); returns("Landroid/view/View;") }
    }
}
