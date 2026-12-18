/* Copyright 2026 Morphe. Adapted for Reseam RVX, 2026-12-10.
 * https://github.com/MorpheApp/morphe-patches/pull/5484
 * See NOTICE for GPLv3 Section 7 terms. */
package app.morphe.patches.youtube.interaction.cast

import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.*
import app.reseam.patch.dex.*

internal const val COPY_ON_WRITE_ARRAY_LIST = "Ljava/util/concurrent/CopyOnWriteArrayList;"
internal val screenManager = method("Cast screen manager") { strings("<unknown ip address>") }
internal val screenManagerClass = classTarget("Cast screen manager class") { screenManager.method.classDef }
internal val screenManagerConstructor = method("Cast screen manager constructor") { inClass(screenManagerClass); name("<init>") }
internal val addScreen = method("Cast add paired screen") {
    inClass(screenManagerClass); returns("V"); paramsLike("L")
    calls { owner(COPY_ON_WRITE_ARRAY_LIST); name("contains") }
}
internal val removeScreen = method("Cast remove paired screen") {
    inClass(screenManagerClass); returns("V"); custom { parameterTypes == addScreen.parameterTypes }
    calls { owner(COPY_ON_WRITE_ARRAY_LIST); name("remove") }
    custom { instructions.count { it.methodRef?.let { r -> r.definingClass == COPY_ON_WRITE_ARRAY_LIST && r.name == "remove" } == true } >= 2 }
}
internal val screenConstructor = method("Cast screen constructor") {
    inClass(klass(addScreen.parameterTypes.first())); name("<init>"); paramsLike("L", "Z")
}
internal val screenInfoConstructor = method("Cast screen info constructor") {
    inClass(klass(screenConstructor.parameterTypes.first())); name("<init>")
    paramsLike("L", "Ljava/lang/String;", "L", "L", "Ljava/util/List;", "L", "L", "L", "I")
}
internal val routes = method("Cast screen media routes") {
    returnsLike("L"); params(); strings("YouTube")
    custom { instructions.any { it.fieldRef?.let { f -> f.definingClass == screenManager.owner && f.fieldType == COPY_ON_WRITE_ARRAY_LIST } == true } }
}
internal val discoveryConstructor = method("Cast discovery request") { name("<init>"); strings("activeScan") }
internal val discovery = method("Cast route discovery changed") {
    inClass(klass(routes.owner)); returns("V"); params(discoveryConstructor.owner)
}
internal val terminate = method("Cast cloud terminate") { returns("V"); strings("clientDisconnectReason") }
internal val cloudClass = classTarget("Cast cloud channel") { terminate.method.classDef }
internal val cloudState = method("Cast cloud state") { inClass(cloudClass); returns("I"); params() }
internal val cloudSend = method("Cast cloud send") {
    inClass(cloudClass); returns("Lcom/google/common/util/concurrent/ListenableFuture;"); paramsLike("L", "L")
}
internal val cloudDisconnect = method("Cast cloud disconnect") {
    inClass(cloudClass); returns("V"); paramsLike("L", "Z", "Z", "Lj\$/util/Optional;")
}
internal val messageHandler = method("Cast lounge message handler") { returns("V"); paramsLike("L"); strings("firstVideoId") }
internal val cloudConnect = method("Cast cloud connect 21.47+") {
    inClass(cloudClass); returns("V"); params(messageHandler.method.classDef.interfaces.single(), "I")
}
internal val cloudListener = method("Cast cloud set listener") {
    inClass(cloudClass); returns("V"); params(messageHandler.method.classDef.interfaces.single())
    custom { instructions.any { it.methodRef?.let { r -> r.definingClass == owner && r.returnType == "V" && r.parameterTypes.isEmpty() } == true } }
}
internal val sessionConnect = method("Cast session connect") {
    returns("V"); paramsLike("L", "L", "Lj\$/util/Optional;")
    strings("setStatesParams", "remotePlayabilityStatusParams")
    custom { instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.definingClass == terminate.owner } }
}
internal val videoSelect = method("Cast disconnect on video select") { returns("V"); literals(45693138L) }
internal val playerClose = methods("Cast disconnect on player close") { literals(45798912L) }
internal val swipeDown = method("Cast swipe down target") { returns("I"); params("I"); literals(45783248L, 4096L) }
