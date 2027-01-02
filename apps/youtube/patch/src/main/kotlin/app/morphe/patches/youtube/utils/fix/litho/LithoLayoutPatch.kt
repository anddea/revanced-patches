/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.utils.fix.litho

import app.morphe.extension.youtube.patches.utils.bindings.DoubleBackToClosePatch
import app.morphe.patches.shared.mainactivity.injectOnBackPressedMethodCall
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.playservice.is_20_16_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_45_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

val lithoLayoutPatch = patch {
    dependsOn(versionCheckPatch, mainActivityResolvePatch)

    execute {

        // region patch double back to close

        // Hook onBackPressed method inside MainActivity (WatchWhileActivity)
        injectOnBackPressedMethodCall(DoubleBackToClosePatch.closeActivityOnBackPressed)

        // Inject the methods which start of ScrollView
        val scrollToTopCall = if (scrollPositionFingerprint.all.isNotEmpty()) {
            scrollPositionFingerprintMatch0.next { opcode(Opcode.INVOKE_DIRECT) }
        } else {
            scrollPositionFingerprint2151Match0.next { opcode(Opcode.INVOKE_VIRTUAL) }
        }
        scrollToTopCall.callee()
            .points { opcode(Opcode.RETURN_VOID) }.all.last()
            .previous { opcode(Opcode.INVOKE_VIRTUAL) }
            .before { DoubleBackToClosePatch.onStartScrollView() }

        // Inject the methods which stop of ScrollView
        if (!is_20_16_or_greater) {
            scrollTopFingerprintMatch5.before { DoubleBackToClosePatch.onStopScrollView() }
        } else {
            // Hooked after the call that scrolls the feed to the top, not in the called method,
            // because the call goes through an interface with several identical implementations.
            RecyclerViewTopScrollingCallingMethodFingerprintMatch0.after { DoubleBackToClosePatch.onStopScrollView() }

            if (is_21_45_or_greater) {
                // The feature flag is gone and the feed always scrolls to the top. Back is handled by
                // one of two navigation controllers, and both ask the feed through this method, which
                // does the scrolling. Returning false skips it, and back then exits as usual.
                RecyclerViewTopScrollingCallingMethodFingerprint.before {
                    whenFalse(DoubleBackToClosePatch.allowBackButtonToScrollToTopOfFeed(bool(true))) {
                        returnFalse()
                    }
                }
            } else {
                backToRefreshFeatureFlagFingerprint.forEach {
                    point { literal(45359221L) }
                        .next { opcode(Opcode.MOVE_RESULT) }
                        .captureAs("allowScrollToTop", Type.Boolean)
                        .after {
                            capture("allowScrollToTop").assign(
                                DoubleBackToClosePatch.allowBackButtonToScrollToTopOfFeed(capture("allowScrollToTop"))
                            )
                        }
                }
            }
        }

        // endregion

        // region fix swipe to refresh

        swipeRefreshLayoutFingerprintMatch3
            .captureAs("result", Type.Boolean)
            .after { capture("result").assign(bool(false)) }

        // endregion

    }
}
