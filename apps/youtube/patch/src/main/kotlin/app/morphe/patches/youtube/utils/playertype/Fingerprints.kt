package app.morphe.patches.youtube.utils.playertype

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.resourceid.reelWatchPlayer
import app.morphe.patches.youtube.utils.resourceid.toolbarContainerId
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.types.MethodRef

// Only its class is used: the player type enum.
internal val PlayerTypeEnumFingerprint = klass("PlayerTypeEnumFingerprint") {
    strings(
        "NONE",
        "HIDDEN",
        "WATCH_WHILE_MINIMIZED",
        "WATCH_WHILE_MAXIMIZED",
        "WATCH_WHILE_FULLSCREEN",
        "WATCH_WHILE_SLIDING_MAXIMIZED_FULLSCREEN",
        "WATCH_WHILE_SLIDING_MINIMIZED_MAXIMIZED",
        "WATCH_WHILE_SLIDING_MINIMIZED_DISMISSED",
        "INLINE_MINIMAL",
        "VIRTUAL_REALITY_FULLSCREEN",
        "WATCH_WHILE_PICTURE_IN_PICTURE",
    )
}

internal val adProgressTextViewVisibilityFingerprint = method("adProgressTextViewVisibilityFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    calls {
        owner("Lcom/google/android/libraries/youtube/ads/player/ui/AdProgressTextView;")
        name("setVisibility")
        params("I")
        returns("V")
    }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                indexOfAdProgressTextViewVisibilityInstruction(this) >= 0
    }
}

internal fun indexOfAdProgressTextViewVisibilityInstruction(method: Method) =
    method.indexOfFirstInstructionReversed {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.descriptor ==
                "Lcom/google/android/libraries/youtube/ads/player/ui/AdProgressTextView;->setVisibility(I)V"
    } ?: -1

internal val browseIdClassFingerprint = method("browseIdClassFingerprint") {
    returns("Ljava/lang/Object;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.SYNTHETIC)
    paramCount(2)
    param(0, "Ljava/lang/Object;")
    stringsContaining("VL")
    custom { parameterTypes[1].startsWith("L") }
}

internal val componentHostFingerprint = method("componentHostFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    calls(MethodRef("Lcom/facebook/litho/ComponentHost;", "<init>", "(Landroid/content/Context;)V"))
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR) &&
                classDef.superclass == "Lcom/facebook/litho/ComponentHost;" &&
                indexOfGetContextInstruction(this) >= 0
    }
}

internal fun indexOfGetContextInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.IGET_OBJECT &&
                fieldRef?.fieldType == "Landroid/content/Context;"
    } ?: -1

internal val playerTypeFingerprint = method("playerTypeFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(1)
    opcodeSequence(
        Opcode.IF_NE,
        Opcode.RETURN_VOID
    )
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L") &&
                owner.endsWith("/YouTubePlayerOverlaysLayout;")
    }
}

internal val reelWatchPagerFingerprint = method("reelWatchPagerFingerprint") {
    returns("Landroid/view/View;")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    literals(reelWatchPlayer)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal fun indexOfStringIsEmptyInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_VIRTUAL &&
                methodRef?.descriptor == "Ljava/lang/String;->isEmpty()Z"
    } ?: -1

internal val searchQueryClassFingerprint = method("searchQueryClassFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(2)
    param(1, "Ljava/util/Map;")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
    )
    stringsContaining("force_enable_sticky_browsy_bars")
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L") &&
                indexOfStringIsEmptyInstruction(this) >= 0
    }
}

internal val toolbarLayoutFingerprint = method("toolbarLayoutFingerprint") {
    name("<init>")
    literals(toolbarContainerId)
    custom { indexOfMainCollapsingToolbarLayoutInstruction(this) >= 0 }
}

internal fun indexOfMainCollapsingToolbarLayoutInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.CHECK_CAST &&
                typeRef == "Lcom/google/android/apps/youtube/app/ui/actionbar/MainCollapsingToolbarLayout;"
    } ?: -1

/**
 * Matches to https://android.googlesource.com/platform/frameworks/support/+/9eee6ba/v7/appcompat/src/android/support/v7/widget/Toolbar.java#963
 */
internal val appCompatToolbarBackButtonFingerprint = method("appCompatToolbarBackButtonFingerprint") {
    inClass(klass("Landroid/support/v7/widget/Toolbar;"))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/graphics/drawable/Drawable;")
    params()
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val videoStateFingerprint = method("videoStateFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Lcom/google/android/libraries/youtube/player/features/overlay/controls/ControlsState;")
    opcodeSequence(
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT, // obfuscated parameter field name
        Opcode.IGET_OBJECT,
        Opcode.IF_NE,
    )
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "equals" }
    }
}
