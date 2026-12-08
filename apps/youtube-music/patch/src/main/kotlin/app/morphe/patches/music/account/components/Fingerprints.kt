package app.morphe.patches.music.account.components

import app.morphe.patches.music.utils.resourceid.accountSwitcherAccessibility
import app.morphe.patches.music.utils.resourceid.channelHandle
import app.morphe.patches.music.utils.resourceid.menuEntry
import app.morphe.patches.music.utils.resourceid.namesInactiveAccountThumbnailSize
import app.morphe.patches.music.utils.resourceid.tosFooter
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.method

internal val accountSwitcherAccessibilityLabelFingerprint = method("accountSwitcherAccessibilityLabelFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    literals(accountSwitcherAccessibility)
}

internal val channelHandleFingerprint = method("channelHandleFingerprint") {
    inClass(
        classTarget("namesInactiveAccountThumbnailSizeFingerprint class") {
            namesInactiveAccountThumbnailSizeFingerprint.method.classDef
        }
    )
    returns("V")
    literals(channelHandle)
}

internal val menuEntryFingerprint = method("menuEntryFingerprint") {
    returns("V")
    literals(menuEntry)
}

internal val namesInactiveAccountThumbnailSizeFingerprint = method("namesInactiveAccountThumbnailSizeFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    literals(namesInactiveAccountThumbnailSize)
}

internal val termsOfServiceFingerprint = method("termsOfServiceFingerprint") {
    returns("Landroid/view/View;")
    literals(tosFooter)
}
