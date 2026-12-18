package app.morphe.patches.youtube.utils.settings

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.youtube.utils.resourceid.appearance
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

internal val GlobalConfigGroupFingerprint = method("GlobalConfigGroupFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    calls { owner("Ljava/util/concurrent/locks/ReentrantLock;"); name("lock"); params(); returns("V") }
    strings("com.google.android.libraries.youtube.innertube.cold_stored_timestamp")
    calls { name("putLong") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                instructions.any { it.opcode == Opcode.INVOKE_INTERFACE && it.methodRef?.name == "putLong" } &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL &&
                            it.methodRef?.let { call ->
                                call.definingClass == "Ljava/util/concurrent/locks/ReentrantLock;" && call.name == "lock" && call.proto == "()V"
                            } == true
                }
    }
}

internal val GlobalConfigGroupFingerprintMatch2 = GlobalConfigGroupFingerprint.point {
    invokeVirtual { owner("Ljava/util/concurrent/locks/ReentrantLock;"); name("lock"); params(); returns("V") }
    then(within = ANYWHERE) { string("com.google.android.libraries.youtube.innertube.cold_stored_timestamp") }
    then(within = ANYWHERE) { invokeInterface { name("putLong") } }
}

internal val licenseActivityOnCreateFingerprint = method("licenseActivityOnCreateFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramCount(1)
    name("onCreate")
    custom {
        info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L") &&
                owner.endsWith("LicenseActivity;")
    }
}

internal val settingsFragmentStylePrimaryFingerprint = method("settingsFragmentStylePrimaryFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params(
        "Ljava/lang/String;",
        "Ljava/util/List;",
        "Landroidx/preference/Preference;",
        "Lj${'$'}/util/Optional;",
        "Lj${'$'}/util/Optional;",
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

// The patch resolves this against the class of settingsFragmentStylePrimaryFingerprint.
internal val settingsFragmentStyleSecondaryFingerprint = method("settingsFragmentStyleSecondaryFingerprint") {
    inClass(classTarget("settingsFragmentStylePrimaryFingerprint class") { settingsFragmentStylePrimaryFingerprint.method.classDef })
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params(
        "Ljava/util/List;",
        "Landroidx/preference/Preference;",
    )
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val themeSetterSystemFingerprint = method("themeSetterSystemFingerprint") {
    literals(appearance)
    custom { returnType.startsWith("L") }
}

internal val licenseMenuActivityOnCreateFingerprint = method("licenseMenuActivityOnCreateFingerprint") {
    returns("V")
    params("Landroid/os/Bundle;")
    name("onCreate")
    custom { owner.endsWith("/LicenseMenuActivity;") }
}

internal val proxyBillingActivityV2OnCreateFingerprint = method("proxyBillingActivityV2OnCreateFingerprint") {
    returns("V")
    params("Landroid/os/Bundle;")
    name("onCreate")
    custom { owner.endsWith("/ProxyBillingActivityV2;") }
}
