/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3758
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.feedactions

import app.reseam.patch.klass
import app.reseam.patch.method

/**
 * Litho is not obfuscated, and both methods override the framework,
 * so these match by name on every supported app version.
 */
internal val FeedComponentHostTouchFingerprint = method("FeedComponentHostTouchFingerprint") {
    inClass(klass("Lcom/facebook/litho/ComponentHost;"))
    name("dispatchTouchEvent")
    returns("Z")
    params("Landroid/view/MotionEvent;")
}

internal val FeedComponentHostLayoutFingerprint = method("FeedComponentHostLayoutFingerprint") {
    inClass(klass("Lcom/facebook/litho/ComponentHost;"))
    name("onLayout")
    returns("V")
    params("Z", "I", "I", "I", "I")
}
