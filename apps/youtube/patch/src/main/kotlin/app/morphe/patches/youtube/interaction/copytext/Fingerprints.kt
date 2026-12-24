/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3592
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.copytext

import app.reseam.patch.klass
import app.reseam.patch.method

internal val ComponentHostDispatchTouchEventFingerprint = method("ComponentHostDispatchTouchEventFingerprint") {
    inClass(klass("Lcom/facebook/litho/ComponentHost;"))
    name("dispatchTouchEvent")
    returns("Z")
    params("Landroid/view/MotionEvent;")
}
