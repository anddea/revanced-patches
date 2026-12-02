package app.morphe.patches.shared.webview

import app.morphe.extension.shared.patches.bindings.PatchStatus
import app.morphe.extension.shared.settings.bindings.WebViewHostActivity
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point

fun webViewPatch(
    block: PatchBuilder.() -> Unit = {},
    targetActivityFingerprint: MethodTarget,
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch {
    block()

    execute {
        val hostActivity = WebViewHostActivity.target.classDef
        val targetActivity = targetActivityFingerprint.method.classDef

        // The extension overrides methods of the hierarchy, so none of it may be final.
        (listOf(targetActivity, hostActivity) + targetActivity.superclassChain).forEach { activityClass ->
            activityClass.definal()
            activityClass.methods.forEach { method ->
                method.setAccessFlags(method.info.accessFlags.toInt() and AccessFlags.FINAL.inv())
            }
        }
        hostActivity.setSuperclass(targetActivity.superclass!!)
        targetActivity.setSuperclass(hostActivity.descriptor)

        targetActivity.methods
            .filter { it.name != "<init>" && it.returnType == "V" && it.instructions.any { insn -> insn.opcode == Opcode.INVOKE_SUPER } }
            .forEach { method ->
                methodTarget("${targetActivity.descriptor} ${method.name}") { method }
                    .point { opcode(Opcode.INVOKE_SUPER) }
                    .after { whenTrue(thisObject.call(WebViewHostActivity.isInitialized)) { returnVoid() } }
            }

        PatchStatus.WebViewActivityClass.target.alwaysReturn(
            targetActivity.descriptor.removePrefix("L").removeSuffix(";").replace('/', '.')
        )

        executeBlock()
    }
}
