package app.morphe.patches.shared.captions

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val storyboardRendererDecoderRecommendedLevelFingerprint =
    method("storyboardRendererDecoderRecommendedLevelFingerprint") {
        returns("V")
        exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        paramsLike("L")
        stringsContaining("#-1#")
    }

internal val subtitleTrackFingerprint = method("subtitleTrackFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    stringsContaining("DISABLE_CAPTIONS_OPTION")
}
