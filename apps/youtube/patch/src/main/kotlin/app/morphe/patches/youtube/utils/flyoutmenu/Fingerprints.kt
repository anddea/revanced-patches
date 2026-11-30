package app.morphe.patches.youtube.utils.flyoutmenu

import app.morphe.patches.youtube.utils.resourceid.videoQualityUnavailableAnnouncement
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val videoQualityBottomSheetClassFingerprint = method("videoQualityBottomSheetClassFingerprint") {
    returns("V")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    literals(videoQualityUnavailableAnnouncement)
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) }
}
