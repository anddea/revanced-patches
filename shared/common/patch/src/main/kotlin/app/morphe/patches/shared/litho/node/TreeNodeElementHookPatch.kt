/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.litho.node

import app.morphe.extension.shared.patches.bindings.TreeNodeElementPatch
import app.reseam.patch.ClassTarget
import app.reseam.patch.ExtMethod
import app.reseam.patch.ReseamPatch
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.FieldRef

private const val EXTENSION_LITHO_CONTAINER_INTERFACE =
    $$"Lapp/morphe/extension/shared/patches/TreeNodeElementPatch$LithoGetBufferContainerInterface;"

/**
 * Shared factory for the tree-node element hook patch used by both YouTube and YT Music.
 *
 * Hooks the tree-node result list from Litho so that patched extensions can inspect (and
 * physically remove entries from) the list before it is converted into rendered components.
 *
 * @param sharedExtensionPatchDep The app-specific `sharedExtensionPatch`.
 * @param conversionContextPatchDep The app-specific `conversionContextPatch`.
 */
fun createTreeNodeElementHookPatch(
    sharedExtensionPatchDep: ReseamPatch,
    conversionContextPatchDep: ReseamPatch,
    addLithoContainerInterface: Boolean,
    useLegacyContextRegister: () -> Boolean
): ReseamPatch = patch {
    dependsOn(
        sharedExtensionPatchDep,
        conversionContextPatchDep,
    )

    execute {
        TreeNodeResultListFingerprint.points { opcode(Opcode.RETURN_OBJECT) }.all.last()
            .captureAs("list", "Ljava/util/List;")
            .before { TreeNodeElementPatch.onTreeNodeResultLoaded(param(1), capture("list")) }

        fun addLithoContainerInterface(
            clazz: ClassTarget,
            reference: FieldRef
        ) {
            clazz.classDef.addInterface(EXTENSION_LITHO_CONTAINER_INTERFACE)
            clazz.addMethod("patch_getContainer", "()Ljava/lang/Object;") {
                returnValue(thisObject.field(reference))
            }
        }

        if (addLithoContainerInterface) {
            addLithoContainerInterface(
                classTarget("TreeNodeListFingerprint class") { TreeNodeListFingerprint.method.classDef },
                TreeNodeListFingerprintMatch0.field().ref
            )

            val helperConstructor = TreeNodeListHelperConstructorFingerprint
            val field = if (useLegacyContextRegister()) {
                val p2 = helperConstructor.method.registersSize - helperConstructor.method.insSize + 2
                helperConstructor.point { opcode(Opcode.IPUT_OBJECT); where { regA == p2 } }
            } else {
                helperConstructor.point { opcode(Opcode.IPUT_OBJECT) }
            }.field().ref

            addLithoContainerInterface(
                classTarget("TreeNodeListHelperConstructorFingerprint class") { helperConstructor.method.classDef },
                field
            )
        }
    }
}

fun hookTreeNodeResult(
    hook: ExtMethod,
    isLazilyConvertedElement: Boolean = true
) = (if (isLazilyConvertedElement) TreeNodeElementPatch.onLazilyConvertedElementLoaded
else TreeNodeElementPatch.onComponentLoaded).target.before { call(hook, param(0), param(1)) }
