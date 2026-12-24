package app.morphe.patches.youtube.utils.engagement

import app.morphe.patches.shared.ANYWHERE
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

private const val OPTIONAL_OR_ELSE = "Lj$/util/Optional;->orElse(Ljava/lang/Object;)Ljava/lang/Object;"
private const val ARRAY_DEQUE_ITERATOR = "Ljava/util/ArrayDeque;->iterator()Ljava/util/Iterator;"

internal val EngagementPanelControllerFingerprint = method("EngagementPanelControllerFingerprint") {
    paramCount(4)
    param(2, "Z")
    param(3, "Z")
    strings("EngagementPanelController: cannot show EngagementPanel before EngagementPanelController.init() has been called.")
    calls { owner("Lj$/util/Optional;"); name("orElse"); params("Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
    calls { owner("Ljava/util/ArrayDeque;"); name("iterator"); params(); returns("Ljava/util/Iterator;") }
    literals(45615449L)
    opcode(Opcode.CHECK_CAST, Opcode.IF_EQZ, Opcode.IGET_OBJECT)
    accesses { type("Ljava/lang/String;") }
    custom {
        returnType.startsWith("L") &&
                parameterTypes[0].startsWith("L") &&
                parameterTypes[1].startsWith("L")
    }
}

internal val EngagementPanelControllerFingerprintMatch5 = EngagementPanelControllerFingerprint.point {
    string("EngagementPanelController: cannot show EngagementPanel before EngagementPanelController.init() has been called.")
    then(within = ANYWHERE) { where { methodRef?.descriptor == OPTIONAL_OR_ELSE } }
    then(within = ANYWHERE) { where { methodRef?.descriptor == OPTIONAL_OR_ELSE } }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.IGET_OBJECT) }
}

internal val EngagementPanelControllerFingerprintMatch8 = EngagementPanelControllerFingerprintMatch5.next {
    literal(45615449L)
    then(within = ANYWHERE) { where { methodRef?.descriptor == ARRAY_DEQUE_ITERATOR } }
    then(within = 10) {
        opcode(Opcode.IGET_OBJECT)
        field { type("Ljava/lang/String;") }
    }
}

internal val EngagementPanelUpdateFingerprint = method("EngagementPanelUpdateFingerprint") {
    // Scope this common Activity-field pattern to the engagement-panel controller. Without the
    // parent, the close hook can resolve an unrelated private method and leave panel state latched.
    inClass(classTarget("EngagementPanelControllerFingerprint class") { EngagementPanelControllerFingerprint.method.classDef })
    flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    paramCount(2)
    param(1, "Z")
    accesses { type("Landroid/app/Activity;") }
    custom {
        info.accessFlags.toInt() == (AccessFlags.PRIVATE or AccessFlags.FINAL) &&
                parameterTypes[0].startsWith("L") &&
                instructions.any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.fieldType == "Landroid/app/Activity;" }
    }
}
