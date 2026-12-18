package app.morphe.patches.shared.comments

import app.morphe.extension.shared.patches.bindings.CommentsPanelActions
import app.morphe.extension.shared.patches.bindings.CommentsPanelPatch
import app.morphe.patches.shared.mapping.ResourceType.ID
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val RECYCLER_VIEW = "Landroid/support/v7/widget/RecyclerView;"

val commentsPanelPatch = patch {
    dependsOn(resourceMappingPatch)

    execute {
        val engagementPanelMessageClass = engagementPanelIdFingerprint.parameterTypes.first()
        val engagementPanelClass = engagementPanelRecyclerViewFingerprint.owner

        CommentsPanelActions.engagementPanelId.implement {
            returnValue(call(engagementPanelIdFingerprint, param(0).cast(engagementPanelMessageClass)))
        }
        CommentsPanelActions.recyclerView.implement {
            returnValue(param(0).cast(engagementPanelClass).call(engagementPanelRecyclerViewOptionalFingerprint))
        }
        CommentsPanelActions.smoothScrollToPosition.implement {
            param(0).call(recyclerViewSmoothScrollToPositionFingerprint, param(1))
            returnVoid()
        }

        val onEngagementPanelBound: CodeScope.(ValueRef) -> Unit = {
            CommentsPanelPatch.onEngagementPanelBound(thisObject, it)
        }
        val engagementPanelMessageParameter =
            engagementPanelRecyclerViewFingerprint.parameterTypes.indexOf(engagementPanelMessageClass)

        if (engagementPanelMessageParameter == 0) {
            engagementPanelRecyclerViewFingerprint.point { checkCast(RECYCLER_VIEW) }
                .previous { invokeVirtual { name("isPresent") } }
                .next { opcode(Opcode.IF_EQZ) }
                .before { onEngagementPanelBound(param(0)) }
        } else {
            val ifPresent = engagementPanelRecyclerViewFingerprint.points {
                invokeVirtual()
                where { methodRef?.name?.startsWith("ifPresent") == true }
            }.all.last()

            if (engagementPanelMessageParameter > 0) {
                ifPresent.next { }.before { onEngagementPanelBound(param(engagementPanelMessageParameter)) }
            } else {
                // Older versions keep the engagement panel message in a local register.
                val engagementPanelMessageCall = ifPresent.next {
                    where { methodRef?.parameterTypes?.firstOrNull() == engagementPanelMessageClass }
                }
                val argument = if (engagementPanelMessageCall.instruction.opcode == Opcode.INVOKE_STATIC) 0 else 1
                engagementPanelMessageCall.captureArgumentAs("engagementPanelMessage", argument)
                    .before { onEngagementPanelBound(capture("engagementPanelMessage")) }
            }
        }

        mapOf(
            "information_button" to CommentsPanelPatch.hideInformationButton,
            "modern_title" to CommentsPanelPatch.setContentHeader,
            "title" to CommentsPanelPatch.setContentHeader,
        ).forEach { (name, hook) ->
            engagementPanelTitleFingerprint.point { literal(getResourceId(ID, name)) }
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("view")
                .after { call(hook, capture("view")) }
        }
    }
}
