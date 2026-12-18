package app.morphe.patches.shared.mainactivity

import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private lateinit var mainActivityOnCreate: MethodTarget

val mainActivityClass = classTarget("mainActivityClass") { mainActivityOnCreate.method.classDef }

fun getMainActivityMethod(name: String) = mainActivityClass.method(name)

val onCreateMethod: MethodTarget
    get() = mainActivityOnCreate
val onConfigurationChangedMethod = getMainActivityMethod("onConfigurationChanged")
val onStartMethod = getMainActivityMethod("onStart")
val onStopMethod = getMainActivityMethod("onStop")

private val constructorMethod = getMainActivityMethod("<init>")
private val onBackPressedMethod = getMainActivityMethod("onBackPressed")

fun baseMainActivityResolvePatch(
    mainActivityOnCreateFingerprint: MethodTarget,
) = patch {
    dependsOn(morpheOrderPatch)

    execute {
        mainActivityOnCreate = mainActivityOnCreateFingerprint
        listOf(mainActivityOnCreate, constructorMethod, onBackPressedMethod, onConfigurationChangedMethod, onStartMethod, onStopMethod)
            .forEach { it.method }
    }
}

/** Calls [target] with the activity just before the constructor returns. */
fun injectConstructorMethodCall(target: ExtMethod) =
    constructorMethod.after { call(target, thisObject) }

/** Calls [target] with the activity before `onBackPressed` first returns. */
fun injectOnBackPressedMethodCall(target: ExtMethod) =
    onBackPressedMethod.point { opcode(Opcode.RETURN_VOID) }.before { call(target, thisObject) }

/** Calls [target] with the activity at the start of `onCreate`. */
fun injectOnCreateMethodCall(target: ExtMethod) = getMainActivityMethod("onCreate").let { onCreate ->
    addInMorpheOrder(onCreate, target) { onCreate.before { call(target, thisObject) } }
}
