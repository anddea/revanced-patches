package app.morphe.patches.shared

import app.reseam.patch.ClassTarget
import app.reseam.patch.ExtMethod
import app.reseam.patch.after
import app.reseam.patch.methods

/** Morphe's `addStaticFieldToExtension` constructor hook: hands [hook] each instance of this class once it is constructed. */
fun ClassTarget.hookConstructors(hook: ExtMethod) =
    methods("$this constructors") { name("<init>") }.forEach { after { call(hook, thisObject) } }
