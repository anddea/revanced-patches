package app.morphe.patches.youtube.utils.recyclerview

import app.morphe.patches.shared.exactFlags
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.methods

internal const val RECYCLER_VIEW_BUILDER_FEATURE_FLAG = 45382015L

internal val recyclerViewBuilderFingerprint = methods("recyclerViewBuilderFingerprint") {
    literals(RECYCLER_VIEW_BUILDER_FEATURE_FLAG)
}

internal val recyclerViewTreeObserverFingerprint = method("recyclerViewTreeObserverFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    param(1, "Landroid/support/v7/widget/RecyclerView;")
    stringsContaining("LithoRVSLCBinder")
    custom { parameterTypes.size > 2 }
}
