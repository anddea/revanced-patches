package app.morphe.patches.shared

import app.reseam.patch.FieldTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.dex.AccessFlags

/** Makes [fields] public, so extension code, which lives in another package, can read and write them. */
fun PatchRuntime.makePublic(vararg fields: FieldTarget) = fields.forEach { field ->
    val owner = bytecode.findClass(field.owner)!!
    val flags = owner.fields.single { it.name == field.name }.accessFlags.toInt()
    val visibility = AccessFlags.PUBLIC or AccessFlags.PRIVATE or AccessFlags.PROTECTED
    if (flags and visibility != AccessFlags.PUBLIC) {
        owner.setFieldAccessFlags(field.name, (flags and visibility.inv()) or AccessFlags.PUBLIC)
    }
}
