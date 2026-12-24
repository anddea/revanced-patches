package app.morphe.patches.shared.misc.privacy

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private val newPlainText: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/ClipData;")
    name("newPlainText")
    params("Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;")
    returns("Landroid/content/ClipData;")
}

private val setPrimaryClip: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/ClipboardManager;")
    name("setPrimaryClip")
    params("Landroid/content/ClipData;")
    returns("V")
}

private val intentPutExtra: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/Intent;")
    name("putExtra")
    params("Ljava/lang/String;", "Ljava/lang/String;")
    returns("Landroid/content/Intent;")
}

internal val YouTubeCopyTextFingerprint = method("YouTubeCopyTextFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings("text/plain")
    calls(newPlainText)
    calls(setPrimaryClip)
    opcode(Opcode.IGET_OBJECT, Opcode.MOVE_RESULT_OBJECT)
}

internal val YouTubeCopyTextFingerprintMatch0 = YouTubeCopyTextFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then(within = 3) { string("text/plain") }
    then(within = 3) { invoke(block = newPlainText) }
    then(within = 3) { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = 3) { invoke(block = setPrimaryClip) }
}.previous { string("text/plain") }.previous { opcode(Opcode.IGET_OBJECT) }

internal val YouTubeSystemShareSheetFingerprint = method("YouTubeSystemShareSheetFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    calls {
        owner("Landroid/content/Intent;")
        name("setClassName")
        params("Ljava/lang/String;", "Ljava/lang/String;")
        returns("Landroid/content/Intent;")
    }
    calls { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") }
    accesses { type("Ljava/lang/String;") }
    calls(intentPutExtra)
}

internal val YouTubeSystemShareSheetFingerprintMatch3 = YouTubeSystemShareSheetFingerprint.point {
    invoke {
        owner("Landroid/content/Intent;")
        name("setClassName")
        params("Ljava/lang/String;", "Ljava/lang/String;")
        returns("Landroid/content/Intent;")
    }
    then(within = 5) { invoke { owner("Ljava/util/List;"); name("iterator"); params(); returns("Ljava/util/Iterator;") } }
    then(within = 16) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
    then(within = 16) { invoke(block = intentPutExtra) }
}

internal val YouTubeShareSheetFingerprint = method("YouTubeShareSheetFingerprint") {
    returns("V")
    calls(intentPutExtra)
    strings("YTShare_Logging_Share_Intent_Endpoint_Byte_Array")
    // The text extras come from a list; the image share command logs the same endpoint without one.
    calls(MethodRef("Ljava/util/List;", "iterator", "()Ljava/util/Iterator;"))
    custom {
        // 21.25 and older
        parameterTypes.size == 2 && typeMatches(parameterTypes[0], "L") && parameterTypes[1] == "Ljava/util/Map;" ||
            // 21.26+
            parameterTypes.size == 1 && typeMatches(parameterTypes[0], "L")
    }
}

internal val YouTubeShareSheetFingerprintMatch3 = YouTubeShareSheetFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { checkCast("Ljava/lang/String;") }
    then { opcode(Opcode.GOTO) }
    then(within = ANYWHERE) { invoke(block = intentPutExtra) }
}
