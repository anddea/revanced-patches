package app.morphe.patches.music.utils

import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.methods

/**
 * Every new instance of [method]'s class is kept in the extension's [instance] field, and the
 * external [call] runs [method] on the instance it is given.
 */
internal fun keepInstanceFor(method: MethodTarget, instance: FieldTarget, call: ExtMethod) {
    classTarget("${method.name} owner") { method.method.classDef }
        .methods("${method.name} owner constructors") { name("<init>") }
        .forEach { after { setStatic(instance, thisObject) } }
    call.implement {
        param(0).cast(method.owner).call(method)
        returnVoid()
    }
}
