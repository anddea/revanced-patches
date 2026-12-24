package app.morphe.patches.youtube.utils.castbutton

import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val MenuItemInitializeFingerprint = method("MenuItemInitializeFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    literals(getResourceId(ResourceType.LAYOUT, "castmediaroutebutton"))
    calls { name("setShowAsAction") }
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

private val menuItemInitializeClass = classTarget("MenuItemInitializeFingerprint class") {
    MenuItemInitializeFingerprint.method.classDef
}

internal val MenuItemVisibilityFingerprint = method("MenuItemVisibilityFingerprint") {
    inClass(menuItemInitializeClass)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Z")
    calls { name("setVisible") }
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val ModernMenuItemVisibilityFingerprint = method("ModernMenuItemVisibilityFingerprint") {
    inClass(menuItemInitializeClass)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    calls { name("setVisible") }
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
