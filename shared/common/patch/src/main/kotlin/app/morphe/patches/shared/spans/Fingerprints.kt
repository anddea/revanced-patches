package app.morphe.patches.shared.spans

import app.morphe.patches.shared.SPANNABLE_STRING_REFERENCE
import app.morphe.patches.shared.spannableStringBuilderFingerprint
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

// Some versions carry two copies of this span class.
internal val customCharacterStyleFingerprint = methods("customCharacterStyleFingerprint") {
    returns("Landroid/graphics/Path;")
    params("Landroid/text/Layout;")
}

internal val setInclusiveSpanFingerprint = spannableStringBuilderFingerprint
    .point { where { methodRef?.descriptor == SPANNABLE_STRING_REFERENCE } }
    .next {
        invokeStatic { returns("V") }
        where {
            methodRef?.parameterTypes?.let { it.size > 3 && it.first() == "Landroid/text/SpannableString;" } == true
        }
    }
    .callee()
