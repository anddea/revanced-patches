package app.morphe.patches.youtube.misc.openlinks.directly

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

private fun MethodRefMatch.uriParse() {
    owner("Landroid/net/Uri;")
    name("parse")
    params("Ljava/lang/String;")
    returns("Landroid/net/Uri;")
}

private fun MethodRefMatch.booleanValueOf() {
    owner("Ljava/lang/Boolean;")
    name("valueOf")
    params("Z")
    returns("Ljava/lang/Boolean;")
}

/**
 * 20.36 and lower.
 */
internal val AbUriParserLegacyFingerprint = method("AbUriParserLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/Object;")
    params("Ljava/lang/Object;")
    strings("Found entityKey=`")
    stringsContaining("that does not contain a PlaylistVideoEntityId")
    calls { uriParse() }
}

internal val AbUriParserLegacyFingerprintMatch2 = AbUriParserLegacyFingerprint.point {
    string("Found entityKey=`")
    then(within = ANYWHERE) { stringContains("that does not contain a PlaylistVideoEntityId") }
    then(within = ANYWHERE) { invoke { uriParse() } }
}

/**
 * 20.37+
 */
internal val AbUriParserFingerprint = method("AbUriParserFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/Object;")
    params("Ljava/lang/Object;")
    // Method is a switch statement of unrelated code,
    // and there's no strings or anything unique to fingerprint.
    calls { booleanValueOf() }
    calls { uriParse() }
    calls { owner("Ljava/util/List;"); name("get"); params("I"); returns("Ljava/lang/Object;") }
    custom {
        instructions.count { it.methodRef?.descriptor == "Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;" } >= 2
    }
}

internal val AbUriParserFingerprintMatch2 = AbUriParserFingerprint.point {
    invoke { booleanValueOf() }
    then(within = ANYWHERE) { invoke { booleanValueOf() } }
    then(within = ANYWHERE) { invoke { uriParse() } }
}

internal val HttpUriParserFingerprint = method("HttpUriParserFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Landroid/net/Uri;")
    params("Ljava/lang/String;")
    calls { uriParse() }
    strings("https", "://", "https:")
}

internal val HttpUriParserFingerprintMatch0 = HttpUriParserFingerprint.point { invoke { uriParse() } }

internal val openLinksDirectlyFingerprintPrimary = method("openLinksDirectlyFingerprintPrimary") {
    returnsLike("Ljava/lang/Object")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("Ljava/lang/Object")
    opcodeSequence(
        Opcode.CHECK_CAST,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.RETURN_OBJECT
    )
    name("a")
    accesses { name("webviewEndpoint") }
    custom {
        instructions.count { it.opcode == Opcode.SGET_OBJECT && it.fieldRef?.name == "webviewEndpoint" } == 1
    }
}

internal val openLinksDirectlyFingerprintSecondary = method("openLinksDirectlyFingerprintSecondary") {
    returnsLike("Landroid/net/Uri")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("Ljava/lang/String")
    opcodeSequence(
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT
    )
    stringsContaining("://")
}
