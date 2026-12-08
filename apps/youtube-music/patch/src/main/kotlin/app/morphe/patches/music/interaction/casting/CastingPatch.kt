/* Copyright 2026 Morphe. Adapted for Reseam RVX, 2026-12-10.
 * https://github.com/MorpheApp/morphe-patches/pull/4891
 * https://github.com/MorpheApp/morphe-patches/pull/6159
 * See NOTICE for GPLv3 Section 7 terms. */
package app.morphe.patches.music.interaction.casting

import app.morphe.extension.music.patches.casting.bindings.CastingPatch
import app.morphe.extension.music.settings.CastingSettings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.settings.MusicSettingsPages
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.misc.media.*
import app.morphe.patches.music.MusicPatchStrings
import app.reseam.patch.*
import app.reseam.patch.dex.*
import app.reseam.patch.settings.section

private val routeController = method("Music Cast route controller") {
    name("<clinit>")
    custom { instructions.any { it.stringValue?.endsWith("MediaRouteButtonController") == true } }
}
private val updateRoutes = method("Music Cast route availability") {
    inClass(klass(routeController.owner)); params(); returns("V")
    custom { instructions.any { it.methodRef?.let { r -> r.parameterTypes.size == 2 && r.parameterTypes[0].startsWith("L") && r.parameterTypes[1] == "I" && r.returnType == "Z" } == true } }
}
private val audioWrite = method("Music decoded audio writer") {
    returns("V")
    calls { owner("Landroid/media/AudioTrack;"); name("write"); params("Ljava/nio/ByteBuffer;", "I", "I"); returns("I") }
}
private val audioVolume = method("Music decoded audio volume") {
    inClass(klass(audioWrite.owner)); returns("V"); params()
    calls { owner("Landroid/media/AudioTrack;"); name("setVolume"); params("F"); returns("I") }
}
private val audioFocus = method("Music audio focus listener") {
    name("onAudioFocusChange"); params("I"); returns("V")
    strings("AudioFocus DUCK")
}

@Suppress("unused")
val castingPatch = patch(MusicPatchStrings.casting) {
    description(MusicPatchStrings.castingDescription)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(morpheOrderPatch, sharedExtensionPatch, settingsPatch)
    settings(musicSettings, section(MusicSettingsPages.player, CastingSettings.enabled))
    execute {
        manifest.addPermission("android.permission.ACCESS_LOCAL_NETWORK")
        val result = updateRoutes.point {
            invokeStatic { returns("Z"); paramCount(2); hasParam("I") }
            where { methodRef!!.parameterTypes.let { it[0].startsWith("L") && it[1] == "I" } }
            then { opcode(Opcode.MOVE_RESULT) }
        }
        // All availability branches converge at the comparison with the previous value.
        // Capture at the comparison itself so alternate definitions remain valid.
        val compare = result.next { opcode(Opcode.IGET_BOOLEAN); field { owner(updateRoutes.owner); type("Z") } }
            .next { opcode(Opcode.IF_EQ, Opcode.IF_NE) }
        val availableRegister = result.instruction.regA!!
        check(availableRegister == compare.instruction.regA || availableRegister == compare.instruction.regB) {
            "Cast availability comparison does not use the route availability result"
        }
        val argument = if (compare.instruction.regA == availableRegister) 0 else 1
        compare.captureArgumentAs("available", argument, "Z").before {
            capture("available").assign(CastingPatch.isCastButtonAvailable(capture("available")))
        }
        klass("Lcom/google/android/libraries/youtube/mdx/mediaroute/MdxMediaRouteButton;").method("performClick").before {
            whenTrue(CastingPatch.onCastButtonClick(thisObject)) { returnTrue() }
        }
        audioVolume.point { invoke { owner("Landroid/media/AudioTrack;"); name("setVolume") } }
            .redirectTo(CastingPatch.setVolume)
        audioWrite.point { invoke { owner("Landroid/media/AudioTrack;"); name("write"); params("Ljava/nio/ByteBuffer;", "I", "I") } }
            .redirectTo(CastingPatch.writeAudio)
        audioFocus.before { whenTrue(CastingPatch.deferAudioFocusChange(thisObject, param(0))) { returnVoid() } }
        MediaSessionSetMetadataFingerprintMatch0.hookMediaSessionArgument(CastingPatch.onSetMetadata, withSession = true)
        MediaSessionSetPlaybackStateFingerprintMatch0.hookMediaSessionArgument(CastingPatch.onSetPlaybackState)
    }
}
