package app.morphe.patches.youtube.shorts.components

import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeChannelNamePatch
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.methodTarget
import app.reseam.patch.point

/** The optional native TextView renderer, identified without obfuscated class names. */
internal fun hookShortsChannelNameTextView() {
    val factories = methods("Shorts channel TextView factory") {
        returns("Ljava/lang/Object;")
        params("Landroid/content/Context;")
        custom {
            classDef.directMethods.any { constructor ->
                constructor.instructions.any { it.stringValue == "TextViewComponent" }
            }
        }
    }.all
    if (factories.isEmpty()) return
    check(factories.size == 1) { "Expected one native TextView component factory" }
    val type = factories.single().point { opcode(Opcode.NEW_INSTANCE) }.instruction.typeRef!!
    val view = classTarget("Shorts native text view") { klass(type).classDef }
    val parent = checkNotNull(view.classDef.superclass)
    check(parent == "Landroid/widget/TextView;" || parent.endsWith("/AppCompatTextView;")) {
        "Unexpected native text view superclass: $parent"
    }
    val proto = $$"(Ljava/lang/CharSequence;Landroid/widget/TextView$BufferType;)V"
    val setter = view.classDef.methods.singleOrNull { it.name == "setText" && it.proto == proto }
    if (setter != null) {
        methodTarget("Shorts native text setter") { setter }.before {
            param(0).assign(ReturnYouTubeChannelNamePatch.onTextViewTextLoaded(thisObject, param(0)))
        }
    } else {
        view.addMethod("setText", proto) {
            val text = ReturnYouTubeChannelNamePatch.onTextViewTextLoaded(thisObject, param(0))
            thisObject.callSuper(parent, "setText", proto, text, param(1))
            returnVoid()
        }
    }
}
