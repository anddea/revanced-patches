/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 */

package app.morphe.patches.youtube.shared

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.navigation.YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal val YouTubeActivityOnCreateFingerprint = method("YouTubeActivityOnCreateFingerprint") {
    inClass(klass(YOUTUBE_MAIN_ACTIVITY_CLASS_TYPE))
    name("onCreate")
    returns("V")
    params("Landroid/os/Bundle;")
}

internal val WatchNextResponseParserFingerprint = method("WatchNextResponseParserFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    returns("Ljava/util/List;")
    literals(49399797L, 51779735L, 46659098L)
    opcodeSequence(Opcode.SGET_OBJECT, Opcode.IGET_OBJECT)
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.CHECK_CAST)
    accesses { type("Ljava/lang/Object;") }
}

internal val WatchNextResponseParserFingerprintMatch2 = WatchNextResponseParserFingerprint.point {
    literal(49399797L)
    then(within = ANYWHERE) { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.IGET_OBJECT) }
}

internal val WatchNextResponseParserFingerprintMatch5 = WatchNextResponseParserFingerprint.point {
    literal(49399797L)
    then(within = ANYWHERE) { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.IGET_OBJECT) }
    then(within = ANYWHERE) { literal(51779735L) }
    then(within = 6) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/Object;") }
    }
    then { opcode(Opcode.CHECK_CAST) }
}

/**
 * Handles a received push notification. The second parameter is the PushNotificationSupportedRenderers proto.
 */
internal val PushNotificationReceivedFingerprint = method("PushNotificationReceivedFingerprint") {
    returns("V")
    paramsLike("Landroid/content/Context;", "L")
    strings("Exception processing push notif renderer.")
}
