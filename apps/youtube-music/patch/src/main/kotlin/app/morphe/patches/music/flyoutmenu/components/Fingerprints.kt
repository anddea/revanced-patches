/* Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03. */

package app.morphe.patches.music.flyoutmenu.components

import app.morphe.patches.music.utils.resourceid.endButtonsContainer
import app.morphe.patches.music.utils.resourceid.touchOutside
import app.morphe.patches.music.utils.resourceid.trimSilenceSwitch
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

internal val endButtonsContainerFingerprint = method("endButtonsContainerFingerprint") {
    returns("V")
    literals(endButtonsContainer)
}

internal val menuItemFingerprint = method("menuItemFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("toggleMenuItemMutations")
    accesses { type("Landroid/widget/FrameLayout;") }
}

// 9.44 separates the text/icon binder from the row builder.
internal val menuItemIconFingerprint = method("menuItemIconFingerprint") {
    inClass(classTarget("menuItemFingerprint class") { menuItemFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls { owner("Landroid/widget/TextView;"); name("setText") }
    calls { owner("Landroid/widget/ImageView;"); name("setImageResource") }
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET, Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT_OBJECT)
}

internal val menuItemIconEnum = menuItemIconFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

/** The text view of the menu item, then its image view. */
internal val menuItemViews = menuItemFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    then { opcode(Opcode.INVOKE_DIRECT) }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}.previous { opcode(Opcode.CHECK_CAST) }

internal val screenWidthFingerprint = method("screenWidthFingerprint") {
    inClass(classTarget("screenWidthParentFingerprint class") { screenWidthParentFingerprint.method.classDef })
    returns("Z")
    paramsLike("L")
    opcodeSequence(Opcode.IF_LT)
    literals(600L)
}

internal val screenWidthParentFingerprint = method("screenWidthParentFingerprint") {
    returns("Landroid/graphics/Bitmap;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    custom {
        instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "destroyDrawingCache" }
    }
}

internal val sleepTimerFingerprint = methods("sleepTimerFingerprint") {
    returns("Z")
    params()
    literals(45372767L)
}

internal val touchOutsideFingerprint = method("touchOutsideFingerprint") {
    returns("Landroid/view/View;")
    literals(touchOutside)
}

internal const val TRIM_SILENCE_FEATURE_FLAG = 45619123L

internal val trimSilenceConfigFingerprint = methods("trimSilenceConfigFingerprint") {
    returns("Z")
    literals(TRIM_SILENCE_FEATURE_FLAG)
}

internal val trimSilenceSwitchFingerprint = method("trimSilenceSwitchFingerprint") {
    returns("Landroid/view/View;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(trimSilenceSwitch)
}
