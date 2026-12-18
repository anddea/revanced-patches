/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 */

package app.morphe.patches.music.interaction.downloads

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

// resolve native playlist commands and the local-playlist repository across obfuscated clients.
// InOrderCommandMapping.tryResolve; the patch hooks its caller, the dispatcher that chooses the resolver.
internal val nativeDownloadsCommandResolverFingerprint = method("nativeDownloadsCommandResolverFingerprint") {
    returns("Z")
    paramsLike("L", "L", "Ljava/util/Map;")
    strings("CommandResolver threw exception during resolution")
}

internal val nativePlaylistDatabaseFingerprint = method("nativePlaylistDatabaseFingerprint") {
    name("<init>")
    paramsLike("L")
    strings("music_sideloaded_playlist_database")
}

/**
 * Request of the 'ypc/get_offline_upsell' endpoint.
 */
internal val OfflineUpsellRequestFingerprint = method("OfflineUpsellRequestFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    strings("ypc/get_offline_upsell")
}

/**
 * Handles the Download command of accounts that are offered Premium instead,
 * by showing a progress dialog and then the Premium upsell of the endpoint.
 */
internal fun offlineUpsellCommandFingerprint(offlineUpsellRequestType: String) = method("offlineUpsellCommandFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings("com.google.android.libraries.youtube.logging.interaction_logger")
    custom {
        instructions.any {
            (it.opcode == Opcode.NEW_INSTANCE || it.opcode == Opcode.NEW_ARRAY) && it.typeRef == offlineUpsellRequestType
        }
    }
}

/**
 * The constructors of the two presenters of the native song rows of the playlists, of Liked
 * music and of the song results, which inflate the layout music_two_column_item. The text view
 * stored right after the id of the subtitle is looked up shows the details of the song.
 */
internal val TwoColumnItemPresenterConstructorFingerprint = methods("TwoColumnItemPresenterConstructorFingerprint") {
    name("<init>")
    returns("V")
    literals(
        getResourceId(ResourceType.LAYOUT, "music_two_column_item"),
        getResourceId(ResourceType.ID, "subtitle"),
    )
    accesses { type("Landroid/widget/TextView;") }
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                    it.fieldRef?.let { field ->
                        field.definingClass == owner && field.fieldType == "Landroid/widget/TextView;"
                    } == true
        }
    }
}

internal val TwoColumnItemPresenterConstructorFingerprintMatch2 = TwoColumnItemPresenterConstructorFingerprint.points {
    literal(getResourceId(ResourceType.LAYOUT, "music_two_column_item"))
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.ID, "subtitle")) }
    then(within = 5) {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Landroid/widget/TextView;") }
    }
}

/**
 * The method of a presenter that binds a song to its row. The corner radius of the thumbnail
 * is read once the details text is set, whichever path the accessibility text took.
 */
internal fun twoColumnItemBindFingerprint(presenterType: String) = method("twoColumnItemBindFingerprint") {
    inClass(klass(presenterType))
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    strings("isDraggable")
    literals(getResourceId(ResourceType.DIMEN, "music_thumbnail_default_corner_radius"))
}

internal fun twoColumnItemBindFingerprintMatch1(presenterType: String) = twoColumnItemBindFingerprint(presenterType).point {
    string("isDraggable")
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.DIMEN, "music_thumbnail_default_corner_radius")) }
}

/**
 * The bind method of the presenter that binds a wrapper of the renderer of the row, instead of
 * the renderer itself like the other presenter. The renderer is read out of the wrapper before
 * the draggable flag of the row.
 */
internal val TwoColumnItemWrapperBindFingerprint = methods("TwoColumnItemWrapperBindFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/lang/Object;")
    opcodeSequence(Opcode.CHECK_CAST, Opcode.IGET_OBJECT)
    strings("isDraggable")
    literals(getResourceId(ResourceType.DIMEN, "music_thumbnail_default_corner_radius"))
}.points {
    opcode(Opcode.CHECK_CAST)
    where { typeRef?.startsWith("L") == true }
    then { opcode(Opcode.IGET_OBJECT) }
    then(within = 4) { string("isDraggable") }
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.DIMEN, "music_thumbnail_default_corner_radius")) }
}.single().method

internal val TwoColumnItemWrapperBindFingerprintMatch1 = TwoColumnItemWrapperBindFingerprint.point {
    opcode(Opcode.CHECK_CAST)
    where { typeRef?.startsWith("L") == true }
    then { opcode(Opcode.IGET_OBJECT) }
    then(within = 4) { string("isDraggable") }
}.previous { opcode(Opcode.IGET_OBJECT) }
