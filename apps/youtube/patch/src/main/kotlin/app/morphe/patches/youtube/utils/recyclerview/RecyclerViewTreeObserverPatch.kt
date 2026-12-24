package app.morphe.patches.youtube.utils.recyclerview

import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.overrideFeatureFlag
import app.reseam.patch.ExtMethod
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

private val recyclerViewTreeObserverInsert = recyclerViewTreeObserverFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { type("Landroid/view/ViewTreeObserver${'$'}OnDrawListener;") }
}.previous { opcode(Opcode.CHECK_CAST) }

val recyclerViewTreeObserverPatch = patch {
    dependsOn(morpheOrderPatch)

    execute {
        /**
         * If this value is false, RecyclerViewTreeObserver is not initialized.
         * This value is usually true so this patch is not strictly necessary,
         * But in very rare cases this value may be false.
         * Therefore, we need to force this to be true.
         */
        overrideFeatureFlag(recyclerViewBuilderFingerprint, RECYCLER_VIEW_BUILDER_FEATURE_FLAG) { bool(true) }

        recyclerViewTreeObserverInsert.index
    }
}

fun recyclerViewTreeObserverHook(hook: ExtMethod) =
    addInMorpheOrder(recyclerViewTreeObserverInsert.method, hook) {
        recyclerViewTreeObserverInsert.after { call(hook, param(1)) }
    }
