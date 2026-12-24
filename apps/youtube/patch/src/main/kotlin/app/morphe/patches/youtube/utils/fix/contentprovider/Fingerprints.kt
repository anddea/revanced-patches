package app.morphe.patches.youtube.utils.fix.contentprovider

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.point

internal val UnstableContentProviderFingerprint = method("UnstableContentProviderFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/content/ContentResolver;", "[Ljava/lang/String;")
    // Early targets use HashMap and later targets use ConcurrentMap.
    calls { name("putAll"); params("Ljava/util/Map;") }
    strings("ContentProvider query returned null cursor")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}

internal val UnstableContentProviderFingerprintMatch0 = UnstableContentProviderFingerprint.point {
    where { methodRef?.let { it.name == "putAll" && it.parameterTypes == listOf("Ljava/util/Map;") } == true }
}
