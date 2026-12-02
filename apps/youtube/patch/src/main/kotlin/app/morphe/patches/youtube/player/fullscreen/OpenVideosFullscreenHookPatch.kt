/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.fullscreen

import app.morphe.extension.youtube.patches.player.bindings.OpenVideosFullscreenHookPatch
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.is_19_46_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.methods
import app.reseam.patch.points

/**
 * Pre 19.46.
 */
internal val OpenVideosFullscreenPortraitLegacyFingerprint = method("OpenVideosFullscreenPortraitLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Lj$/util/Optional;")
    opcodeSequence(
        Opcode.GOTO,
        Opcode.SGET_OBJECT,
        Opcode.GOTO,
        Opcode.SGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQ,
        Opcode.IF_EQ,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT
    )
}

internal val OpenVideosFullscreenPortraitLegacyFingerprintMatch10 = OpenVideosFullscreenPortraitLegacyFingerprint.point {
    opcode(Opcode.GOTO)
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.GOTO) }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_EQ) }
    then { opcode(Opcode.IF_EQ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
}

/**
 * Used by the fullscreen components patch and the Shorts component patch.
 */
internal val openVideosFullscreenHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
    )

    execute {
        if (!is_19_46_or_greater) {
            OpenVideosFullscreenPortraitLegacyFingerprintMatch10.overrideResult {
                OpenVideosFullscreenHookPatch.doNotOpenVideoFullscreenPortrait(it)
            }
            return@execute
        }

        val fullScreenMethod = AdPlayerFullscreenFingerprintMatch2.instruction.methodRef!!
        val fullScreenDefiningClass = fullScreenMethod.definingClass

        val enterFullscreenMethod = methods("enterFullscreenFingerprint") {
            name("onClick")
            returns("V")
            params("Landroid/view/View;")
            calls { owner(fullScreenDefiningClass); name(fullScreenMethod.name); params(); returns("V") }
        }.points {
            opcode(Opcode.IGET_OBJECT)
            field { type(fullScreenDefiningClass) }
            then(within = 4) { invokeVirtual { owner(fullScreenDefiningClass); params(); returns("V") } }
            then(within = 11) {
                invokeVirtual { owner(fullScreenDefiningClass); name(fullScreenMethod.name); params(); returns("V") }
            }
        }.single().method.point {
            opcode(Opcode.IGET_OBJECT)
            field { type(fullScreenDefiningClass) }
            then(within = 4) { invokeVirtual { owner(fullScreenDefiningClass); params(); returns("V") } }
        }.instruction.methodRef!!

        // Implement fullscreen interface.
        klass(fullScreenDefiningClass).apply {
            classDef.addInterface(OpenVideosFullscreenHookPatch.FullscreenInterface.descriptor)

            addMethod("patch_exitFullscreen", "()V") {
                thisObject.callVirtual(fullScreenDefiningClass, fullScreenMethod.name, fullScreenMethod.proto)
                returnVoid()
            }

            addMethod("patch_enterFullscreen", "()V") {
                thisObject.callVirtual(fullScreenDefiningClass, enterFullscreenMethod.name, enterFullscreenMethod.proto)
                returnVoid()
            }
        }

        // Pass the fullscreen interface object to extension code.
        method("nextGenWatchLayoutConstructorFingerprint") {
            inClass(klass("Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;"))
            exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
            custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == fullScreenDefiningClass } }
        }.point { checkCast(fullScreenDefiningClass) }
            .captureAs("fullscreenInterface")
            .after { OpenVideosFullscreenHookPatch.setFullscreenInterface(capture("fullscreenInterface")) }

        // Remove A/B feature call that forces what this patch already does.
        // Cannot use the A/B flag to accomplish the same goal because 19.50+
        // Shorts fullscreen regular player does not use fullscreen
        // if the player is minimized, and it must be forced using other conditional check.
        OpenVideosFullscreenPortraitFingerprintMatch2.overrideResult { bool(false) }

        OpenVideosFullscreenPortraitFingerprintMatch0.overrideResult {
            OpenVideosFullscreenHookPatch.doNotOpenVideoFullscreenPortrait(it)
        }
    }
}
