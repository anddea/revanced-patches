/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2269
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.media

import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.PointTarget
import app.reseam.patch.before

/**
 * Passes the argument of the matched `MediaSession` call to [hook], before the call itself runs;
 * [withSession] passes the session first. Hooks at one call run in Morphe's order, so patches
 * calling this depend on [morpheOrderPatch].
 */
fun PointTarget.hookMediaSessionArgument(hook: ExtMethod, withSession: Boolean = false) =
    addInMorpheOrder(method, hook) {
        captureArgumentAs("session", 0).captureArgumentAs("argument", 1).before {
            if (withSession) call(hook, capture("session"), capture("argument"))
            else call(hook, capture("argument"))
        }
    }
