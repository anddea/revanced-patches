package app.morphe.patches.music.utils.fix.fileprovider

import app.morphe.patches.shared.returnsLike
import app.reseam.patch.method

internal val fileProviderResolverFingerprint = method("fileProviderResolverFingerprint") {
    returnsLike("L")
    strings("android.support.FILE_PROVIDER_PATHS")
    stringsContaining(
        "android.support.FILE_PROVIDER_PATHS",
        "Name must not be empty"
    )
}
