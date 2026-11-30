package app.morphe.patches.shared.layout.branding

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

private const val NOTIFICATION_BUILDER = $$"Landroid/app/Notification$Builder;"

val NotificationBuilderFingerprint = method("NotificationBuilderFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike("L")
    calls { owner(NOTIFICATION_BUILDER); name("setSmallIcon"); params("I", "I"); returns(NOTIFICATION_BUILDER) }
    strings("key_action_priority")
    calls { owner(NOTIFICATION_BUILDER); name("setColor"); params("I"); returns(NOTIFICATION_BUILDER) }
}

val NotificationBuilderFingerprintMatch0 = NotificationBuilderFingerprint.point {
    invokeVirtual { owner(NOTIFICATION_BUILDER); name("setSmallIcon"); params("I", "I"); returns(NOTIFICATION_BUILDER) }
}

val NotificationBuilderFingerprintMatch2 = NotificationBuilderFingerprint.point {
    invokeVirtual { owner(NOTIFICATION_BUILDER); name("setSmallIcon"); params("I", "I"); returns(NOTIFICATION_BUILDER) }
    then(within = ANYWHERE) { string("key_action_priority") }
    then(within = ANYWHERE) {
        invokeVirtual { owner(NOTIFICATION_BUILDER); name("setColor"); params("I"); returns(NOTIFICATION_BUILDER) }
    }
}

val NotificationIconFingerprint = method("NotificationIconFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I")
    returns("V")
    accesses { owner("Landroid/app/Notification;"); name("icon"); type("I") }
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Landroid/app/Notification;" } == true
        }
    }
}

val NotificationIconFingerprintMatch1 = NotificationIconFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(NotificationIconFingerprint.owner); type("Landroid/app/Notification;") }
    then(within = 4) {
        opcode(Opcode.IPUT)
        field { owner("Landroid/app/Notification;"); name("icon"); type("I") }
    }
}
