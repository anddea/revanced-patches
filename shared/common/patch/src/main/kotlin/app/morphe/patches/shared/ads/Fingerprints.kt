package app.morphe.patches.shared.ads

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType.ID
import app.morphe.patches.shared.mapping.ResourceType.STYLE
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method

internal val customDialogOnBackPressedParentFingerprint = method("customDialogOnBackPressedParentFingerprint") {
    paramsLike("L")
    returns("V")
    calls { owner("Landroid/app/Dialog;"); name("onBackPressed"); params(); returns("V") }
    custom {
        classDef.superclass == "Landroid/app/Dialog;" &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_SUPER &&
                            it.methodRef?.descriptor == "Landroid/app/Dialog;->onBackPressed()V"
                }
    }
}

internal val customDialogOnBackPressedFingerprint = method("customDialogOnBackPressedFingerprint") {
    inClass(
        classTarget("customDialogOnBackPressedParentFingerprint class") {
            customDialogOnBackPressedParentFingerprint.method.classDef
        }
    )
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    name("onBackPressed")
}

internal val interstitialsContainerFingerprint = method("interstitialsContainerFingerprint") {
    returns("V")
    stringsContaining("overlay_controller_param")
    literals(getResourceId(ID, "interstitials_container"))
}

/**
 * Simply injecting into [videoAdsFingerprint] can block video ads.
 *
 * Nevertheless, if this Method is not injected,
 * Video ad stream is downloaded, consuming unnecessary network resources.
 */
val playerBytesAdLayoutFingerprint = method("playerBytesAdLayoutFingerprint") {
    returns("V")
    paramsLike("L")
    stringsContaining(
        "Bootstrapped layout construction resulted in non PlayerBytesLayout. PlayerAds count: "
    )
}

internal val showDialogCommandFingerprint = method("showDialogCommandFingerprint") {
    returns("V")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.IGET, // get dialog code
    )
    literals(getResourceId(STYLE, "SlidingDialogAnimation"))
    // YouTube 18.43 / YouTube Music 6.26 and earlier has a different first parameter.
    // Since this fingerprint is somewhat weak, work around by checking for both method parameter signatures.
    // YouTube 18.43 / YouTube Music 6.26 and earlier parameters are: "L", "L"
    // YouTube 18.44+ / YouTube Music 6.27+ parameters are "[B", "L"
    paramCount(2)
    custom { parameterTypes[1].startsWith("L") }
}

internal val videoAdsFingerprint = method("videoAdsFingerprint") {
    returns("V")
    stringsContaining("markFillRequested", "requestEnterSlot")
}

/**
 * This method seems to be deprecated, but I'm not sure.
 */
internal val videoAdsLegacyFingerprint = method("videoAdsLegacyFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.CONST_WIDE_16,
        Opcode.IPUT_WIDE,
        Opcode.CONST_WIDE_16,
        Opcode.IPUT_WIDE,
        Opcode.IPUT_WIDE,
        Opcode.IPUT_WIDE,
        Opcode.IPUT_WIDE,
        Opcode.CONST_4,
    )
    literals(4L)
}
