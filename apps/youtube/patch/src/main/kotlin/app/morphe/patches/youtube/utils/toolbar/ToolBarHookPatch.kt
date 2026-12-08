package app.morphe.patches.youtube.utils.toolbar

import app.morphe.extension.youtube.patches.utils.bindings.ToolBarPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.toolBarButtonFingerprint
import app.reseam.patch.ExtMethod
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point

val toolBarHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
    )

    execute {
        val getDrawable = toolBarButtonFingerprint.point {
            invoke(Opcode.INVOKE_VIRTUAL) {
                owner("Landroid/content/res/Resources;")
                name("getDrawable")
                params("I")
                returns("Landroid/graphics/drawable/Drawable;")
            }
        }
        val enumOrdinal = getDrawable.previous { invoke(Opcode.INVOKE_INTERFACE) { returns("I") } }
        val imageViewField = enumOrdinal.next {
            opcode(Opcode.IGET_OBJECT)
            field { type("Landroid/widget/ImageView;") }
        }.field("imageViewField")

        enumOrdinal.captureArgumentAs("buttonEnum", 1, "Ljava/lang/Enum;").before {
            ToolBarPatch.hideToolbarMessagesButton(capture("buttonEnum"), param(0))
            ToolBarPatch.hookToolBarButton(capture("buttonEnum"), thisObject.field(imageViewField))
        }
    }
}

internal fun hookToolBar(hook: ExtMethod) =
    ToolBarPatch.hookToolBar.target.before { call(hook, param(0), param(1)) }

internal fun hookToolBarWithImageView(hook: ExtMethod) =
    ToolBarPatch.hookToolBarWithImageView.target.before { call(hook, param(0), param(1), param(2)) }
