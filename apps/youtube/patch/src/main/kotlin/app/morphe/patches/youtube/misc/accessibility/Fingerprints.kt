package app.morphe.patches.youtube.misc.accessibility

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.method
import app.reseam.patch.types.FieldRef

private val TIME_UNIT_DAYS = FieldRef("Ljava/util/concurrent/TimeUnit;", "DAYS", "Ljava/util/concurrent/TimeUnit;")

/**
 * The name of the class to find is 'Lcom/google/android/apps/youtube/app/player/overlay/accessibility/PlayerAccessibilitySettingsEduController$LifecycleObserver;'.
 * It is one of the types of fields in the class.
 * This class name has been obfuscated since YouTube 18.25.40.
 * This class is always the same structure despite not a synthetic class.
 * (Same field and method, checked in YouTube 17.34.36 ~ 20.02.41).
 */
internal val playerAccessibilitySettingsEduControllerParentFingerprint = method("playerAccessibilitySettingsEduControllerParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.STATIC or AccessFlags.CONSTRUCTOR)
    params()
    opcodeSequence(
        Opcode.SGET_OBJECT,
        Opcode.CONST_WIDE_16,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_WIDE,
        Opcode.SPUT_WIDE,
        Opcode.RETURN_VOID,
    )
    accesses { owner(TIME_UNIT_DAYS.definingClass); name(TIME_UNIT_DAYS.name); type(TIME_UNIT_DAYS.fieldType) }
    custom {
        // The number of fields is always 12.
        classDef.fields.size == 12 &&
                // The number of methods is always 2 or 3.
                classDef.methods.size <= 3 &&
                instructions.size == 6 &&
                instructions[0].fieldRef == TIME_UNIT_DAYS
    }
}
