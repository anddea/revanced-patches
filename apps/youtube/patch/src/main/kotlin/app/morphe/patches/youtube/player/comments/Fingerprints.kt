/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.comments

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

internal val ShortsLiveStreamEmojiPickerOnClickListenerFingerprint = method("ShortsLiveStreamEmojiPickerOnClickListenerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC)
    paramsLike("L")
    literals(126326492L)
}

internal val ShortsLiveStreamEmojiPickerOpacityFingerprint = method("ShortsLiveStreamEmojiPickerOpacityFingerprint") {
    returns("Landroid/widget/ImageView;")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params()
    literals(getResourceId(ResourceType.ID, "emoji_picker_icon"))
}

/**
 * Reads the payload of an entity sent by the server. Its field number is the type of the entity.
 */
internal val EntityMutationPayloadFingerprint = method("EntityMutationPayloadFingerprint") {
    returns("[B")
    strings("There can be only one field in EntityMutationPayload")
}
