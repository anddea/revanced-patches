package app.morphe.patches.shared.spans

import app.morphe.extension.shared.patches.spans.bindings.InclusiveSpanPatch
import app.morphe.extension.shared.patches.spans.bindings.SpanBridge
import app.morphe.patches.shared.textcomponent.hookSpannableString
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val SPANNABLE_STRING = "Landroid/text/SpannableString;"

private val spanFilters = RunList<String>()

/** Adds the span filter class [classDescriptor]. Call from `execute` of a dependent. */
fun addSpanFilter(classDescriptor: String) = spanFilters.add(classDescriptor)

val inclusiveSpanPatch = patch {
    dependsOn(textComponentPatch)

    execute {
        hookSpannableString(InclusiveSpanPatch.setConversionContext)

        setInclusiveSpanFingerprint.points {
            invokeVirtual {
                owner(SPANNABLE_STRING)
                name("setSpan")
                params("Ljava/lang/Object;", "I", "I", "I")
                returns("V")
            }
        }.all.last().redirectTo(InclusiveSpanPatch.setSpan)

        SpanBridge.isCustomCharacterStyle.implement {
            customCharacterStyleFingerprint.all.map { it.owner }.distinct().forEach { style ->
                whenInstanceOf(param(0), style) { returnTrue() }
            }
            returnFalse()
        }
    }

    afterDependents {
        val filters = spanFilters.values.distinct()
        SpanBridge.addFilters.implement {
            filters.forEach { param(0).callInterface(Type.List, "add", "(Ljava/lang/Object;)Z", newInstance(it)) }
            returnVoid()
        }
    }
}
