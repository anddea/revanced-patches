@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.shared.quic

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val cronetEngineBuilderFingerprint = method("cronetEngineBuilderFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC)
    params("Z")
    name("enableQuic")
    custom { owner.endsWith("/CronetEngine\$Builder;") }
}

internal val experimentalCronetEngineBuilderFingerprint = method("experimentalCronetEngineBuilderFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC)
    params("Z")
    name("enableQuic")
    custom { owner.endsWith("/ExperimentalCronetEngine\$Builder;") }
}
