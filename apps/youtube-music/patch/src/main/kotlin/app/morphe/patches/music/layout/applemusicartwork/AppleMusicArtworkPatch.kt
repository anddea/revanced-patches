/*
 * Copyright 2026 Morphe.
 * Adapted from the Morphe implementation by Arch and LisoUseInAIKyrios for RVX.
 * https://github.com/MorpheApp/morphe-patches/pull/5082
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.applemusicartwork

import app.morphe.extension.music.patches.applemusicartwork.bindings.AppleMusicArtworkPatch
import app.morphe.extension.music.settings.PlayerSettings
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.YOUTUBE_MUSIC_PACKAGE_NAME
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.misc.media.MediaSessionSetMetadataFingerprintMatch0
import app.morphe.patches.shared.misc.media.MediaSessionSetPlaybackStateFingerprintMatch0
import app.morphe.patches.shared.misc.media.hookMediaSessionArgument
import app.morphe.patches.shared.morpheOrderPatch
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.invoke
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private const val AUTO_CROP_IMAGE_VIEW =
    "Lcom/google/android/apps/youtube/music/ui/image/AutoCropImageView;"

private val playerThumbnail = method("Player thumbnail constructor") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(getResourceId(ResourceType.ID, "player_thumbnail"))
    accesses { type(AUTO_CROP_IMAGE_VIEW) }
    opcode(Opcode.IPUT_OBJECT)
}.point {
    literal(getResourceId(ResourceType.ID, "player_thumbnail"))
    then(within = ANYWHERE) { checkCast(AUTO_CROP_IMAGE_VIEW) }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { type(AUTO_CROP_IMAGE_VIEW) }
    }
}.captureAs("thumbnail", AUTO_CROP_IMAGE_VIEW)

private val rows = SettingsRows()

@Suppress("unused")
val appleMusicArtworkPatch = patch(MusicPatchStrings.appleMusicAnimatedArtwork) {
    description(MusicPatchStrings.appleMusicAnimatedArtworkDescription)
    enabledByDefault(false)
    dependsOn(sharedExtensionPatch, settingsPatch, sharedResourceIdPatch, morpheOrderPatch)
    compatibleWith(YOUTUBE_MUSIC_PACKAGE_NAME("9.45.51", "9.40.51", "9.15.51"))

    settings(musicSettings) { rows.sections() }

    execute {
        playerThumbnail.after { AppleMusicArtworkPatch.setPlayerThumbnail(capture("thumbnail")) }
        MediaSessionSetMetadataFingerprintMatch0.hookMediaSessionArgument(AppleMusicArtworkPatch.onSetMetadata)
        MediaSessionSetPlaybackStateFingerprintMatch0.hookMediaSessionArgument(AppleMusicArtworkPatch.onSetPlaybackState)
        rows.show(CategoryType.PLAYER, PlayerSettings.appleMusicArtwork)
    }
}
