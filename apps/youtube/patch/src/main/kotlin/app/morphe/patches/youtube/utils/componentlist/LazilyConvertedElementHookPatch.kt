package app.morphe.patches.youtube.utils.componentlist

import app.morphe.extension.youtube.patches.utils.bindings.LazilyConvertedElementPatch
import app.morphe.patches.shared.litho.context.conversionContextIdentifier
import app.morphe.patches.shared.litho.context.conversionContextPathBuilder
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.points

val lazilyConvertedElementHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        (if (is_21_04_or_greater) TreeNodeResultListFingerprint else ComponentListFingerprint)
            .points { opcode(Opcode.RETURN_OBJECT) }.all.last()
            .captureAs("list", "Ljava/util/List;")
            .before {
                LazilyConvertedElementPatch.hookElements(
                    capture("list"),
                    param(1).field(conversionContextIdentifier),
                    param(1).field(conversionContextPathBuilder),
                )
            }
    }
}

internal fun hookComponentList(hook: ExtMethod) =
    LazilyConvertedElementPatch.hookComponentList.target.before { call(hook, param(0), param(1)) }

internal fun hookElementList(hook: ExtMethod) =
    LazilyConvertedElementPatch.hookElementList.target.before { call(hook, param(0), param(1)) }
