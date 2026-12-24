/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.fix.padding

import app.morphe.extension.youtube.patches.bindings.FixPagePaddingPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_26_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_07_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.regA
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal

val fixPagePaddingPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch
    )
    compatibleWith(COMPATIBILITY_YOUTUBE)

    execute {
        if (is_21_07_or_greater) {
            listOf(
                IncognitoSearchPaddingFeatureFlagFingerprintMatch0,
                KeyboardHidesNavigationBarFeatureFlagFingerprintMatch0
            ).forEach { flagReads ->
                flagReads.forEach { insertLiteralOverride(false) }
            }
        }

        // With the edge-to-edge/translucent navigation bar, the keyboard shrinks the layout that holds
        // the page and the navigation bar to the top of the keyboard, so the navigation bar is moved above
        // the keyboard. The keyboard height is replaced with no margin (0), so the navigation bar stays
        // at the bottom behind the keyboard, except while the legacy miniplayer is shown.
        if (is_20_21_or_greater) {
            val keyboard = PageBottomMarginFingerprint.reserveLocal("keyboard visible", Type.Boolean)
            val keyboardBranch = PageBottomMarginFingerprintMatch2.jumpSource()
            keyboardBranch.captureArgumentAs("keyboard", 0, Type.Boolean).before {
                local(keyboard).assign(capture("keyboard"))
            }

            val inset = keyboardBranch.next {
                opcode(Opcode.IGET)
                field { owner("Landroid/graphics/Rect;"); name("bottom") }
            }
            val marginRegister = checkNotNull(inset.instruction.regA)
            // Both branches write the margin, so read it at the constructor that consumes it.
            inset.next {
                where {
                    methodRef?.name == "<init>" &&
                        methodRef?.parameterTypes?.firstOrNull() == Type.Int &&
                        invokeRegisters?.getOrNull(1) == marginRegister
                }
            }.captureArgumentAs("margin", 1, Type.Int).before {
                whenTrue(local(keyboard)) {
                    capture("margin").assign(FixPagePaddingPatch.getKeyboardMargin(capture("margin")))
                }
            }
        }

        if (is_20_26_or_greater) {
            BrowseListBottomPaddingFingerprintMatch2
                .captureArgumentAs("list", 0)
                .captureArgumentAs("bottomPadding", 4)
                .before {
                    capture("bottomPadding").assign(
                        FixPagePaddingPatch.getAdjustedFeedListBottomPadding(capture("list"), capture("bottomPadding"))
                    )
                }
        }
    }
}
