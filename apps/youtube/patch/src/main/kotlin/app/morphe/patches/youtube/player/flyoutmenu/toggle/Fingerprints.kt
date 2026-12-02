package app.morphe.patches.youtube.player.flyoutmenu.toggle

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.methods

internal val additionalSettingsConfigFingerprint = method("additionalSettingsConfigFingerprint") {
    returns("Z")
    literals(45412662L)
}

internal val cinematicLightingFingerprint = method("cinematicLightingFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    stringsContaining("menu_item_cinematic_lighting")
}

internal val pipFingerprint = methods("pipFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    stringsContaining("menu_item_picture_in_picture")
    custom { classDef.methods.count() > 5 }
}

// The patch resolves this against the class of playbackLoopOnClickListenerFingerprint.
internal val playbackLoopInitFingerprint = method("playbackLoopInitFingerprint") {
    inClass(classTarget("playbackLoopOnClickListenerFingerprint class") { playbackLoopOnClickListenerFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L")
    stringsContaining("menu_item_single_video_playback_loop")
}

internal val playbackLoopOnClickListenerFingerprint = method("playbackLoopOnClickListenerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I", "Z")
    stringsContaining("menu_item_single_video_playback_loop")
}

internal val stableVolumeFingerprint = method("stableVolumeFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    stringsContaining("menu_item_stable_volume")
}
