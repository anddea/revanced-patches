/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.shared.audiotracks

import app.morphe.patches.shared.CurrentAudioVideoFormatToStringFingerprint
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.MethodTarget
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * YT 21.26+
 * YTM 9.26+
 */
internal val AudioTrackRecordToStringFingerprint = method("AudioTrackRecordToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    strings("id;displayName;isAutoDubbed;isDefault")
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Ljava/lang/String;" } == true
        } && instructions.any {
            it.opcode == Opcode.IGET_BOOLEAN &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "Z" } == true
        }
    }
}

// id
internal val AudioTrackRecordToStringFingerprintMatch0 = AudioTrackRecordToStringFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(AudioTrackRecordToStringFingerprint.owner); type("Ljava/lang/String;") }
}

// displayName
internal val AudioTrackRecordToStringFingerprintMatch1 = AudioTrackRecordToStringFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(AudioTrackRecordToStringFingerprint.owner); type("Ljava/lang/String;") }
    then(within = 6) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(AudioTrackRecordToStringFingerprint.owner); type("Ljava/lang/String;") }
    }
}

// isDefault
internal val AudioTrackRecordToStringFingerprintMatch3 = AudioTrackRecordToStringFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(AudioTrackRecordToStringFingerprint.owner); type("Ljava/lang/String;") }
    then(within = 6) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(AudioTrackRecordToStringFingerprint.owner); type("Ljava/lang/String;") }
    }
    then(within = 6) {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(AudioTrackRecordToStringFingerprint.owner); type("Z") }
    }
    then(within = 11) {
        opcode(Opcode.IGET_BOOLEAN)
        field { owner(AudioTrackRecordToStringFingerprint.owner); type("Z") }
    }
}

/**
 * YT 21.26+
 * YTM 9.26+
 */
private val AudioTrackItemOnClickParentFingerprint = method("AudioTrackItemOnClickParentFingerprint") {
    params()
    returns("Ljava/lang/String;")
    literals(getResourceId(ResourceType.STRING, "audio_tracks_title"))
    calls { owner("Landroid/content/res/Resources;"); name("getString"); params("I"); returns("Ljava/lang/String;") }
}

private val audioTrackItemOnClickParentClass = classTarget("AudioTrackItemOnClickParentFingerprint class") {
    AudioTrackItemOnClickParentFingerprint.method.classDef
}

/**
 * YT 21.26+
 * YTM 9.26+
 */
internal fun getAudioTrackItemOnClickFingerprint(
    audioTrackRecordClass: String
) = method("getAudioTrackItemOnClickFingerprint") {
    inClass(audioTrackItemOnClickParentClass)
    name("onItemClick")
    returns("V")
    // id
    accesses { owner(audioTrackRecordClass); type("Ljava/lang/String;") }
    calls { params("Ljava/lang/String;") }
}

internal fun getAudioTrackItemOnClickFingerprintMatch1(fingerprint: MethodTarget, audioTrackRecordClass: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(audioTrackRecordClass); type("Ljava/lang/String;") }
        then(within = 4) { invoke(Opcode.INVOKE_VIRTUAL) { params("Ljava/lang/String;") } }
    }

private val currentAudioVideoFormatClass = classTarget("CurrentAudioVideoFormatToStringFingerprint class") {
    CurrentAudioVideoFormatToStringFingerprint.method.classDef
}

/**
 * YT 21.26+
 * YTM 9.26+
 */
internal fun getCurrentAudioFormatConstructorFingerprint(
    audioTrackRecordClass: String
) = method("getCurrentAudioFormatConstructorFingerprint") {
    inClass(currentAudioVideoFormatClass)
    name("<init>")
    returns("V")
    accesses { type("[$audioTrackRecordClass") }
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == "[$audioTrackRecordClass" } == true
        }
    }
}

internal fun getCurrentAudioFormatConstructorFingerprintMatch0(fingerprint: MethodTarget, audioTrackRecordClass: String) =
    fingerprint.point {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(fingerprint.owner); type("[$audioTrackRecordClass") }
    }

/**
 * YT 21.26+
 * YTM 9.26+
 */
internal fun getSetVideoQualityListFingerprint(
    audioVideoFormatClass: String,
    playerControllerClass: String
) = method("getSetVideoQualityListFingerprint") {
    params(audioVideoFormatClass)
    returns("V")
    accesses { owner(audioVideoFormatClass) }
    literals(getResourceId(ResourceType.STRING, "quality_auto"))
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT &&
                it.fieldRef?.let { field ->
                    field.definingClass == audioVideoFormatClass && field.fieldType.startsWith("[L")
                } == true
        } && classDef.fields.any { it.fieldType == playerControllerClass }
    }
}

internal fun getSetVideoQualityListFingerprintMatch0(fingerprint: MethodTarget, audioVideoFormatClass: String) =
    fingerprint.point {
        opcode(Opcode.IGET_OBJECT)
        field { owner(audioVideoFormatClass) }
        where { fieldRef?.fieldType?.startsWith("[L") == true }
    }

internal val FormatStreamModelToStringFingerprint = method("FormatStreamModelToStringFingerprint") {
    name("toString")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    stringsContaining("isDefaultAudioTrack=", "audioTrackId=")
}

/**
 * ~ YT 21.25
 * ~ YTM 9.25
 */
internal val SelectAudioStreamFingerprint = method("SelectAudioStreamFingerprint") {
    // Replaced with 45673827L?
    literals(45666189L)
}

internal val SelectAudioStreamFingerprintMatch0 = SelectAudioStreamFingerprint.point { literal(45666189L) }

/**
 * YT 21.26+
 *
 * Quality menu controller of YouTube, a subclass of the class of [getSetVideoQualityListFingerprint]
 * shared by the regular player and the Shorts player, with a second player controller field
 * for the Shorts player.
 */
internal fun getShortsQualityMenuControllerFingerprint(
    qualityMenuControllerClass: String,
    playerControllerClass: String
) = method("getShortsQualityMenuControllerFingerprint") {
    name("<init>")
    returns("V")
    calls { owner(qualityMenuControllerClass); name("<init>") }
    accesses { type(playerControllerClass) }
    custom {
        instructions.any {
            it.opcode == Opcode.IPUT_OBJECT &&
                it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType == playerControllerClass } == true
        }
    }
}

/**
 * YT 21.26+
 *
 * Returns if a Short is playing, which makes the class of [getShortsQualityMenuControllerFingerprint]
 * use the player controller of the Shorts player.
 */
internal fun getShortsQualityMenuControllerIsShortsPlayerFingerprint(
    shortsQualityMenuControllerClass: String
) = method("getShortsQualityMenuControllerIsShortsPlayerFingerprint") {
    inClass(klass(shortsQualityMenuControllerClass))
    returns("Z")
    params()
    calls { owner("Lj$/util/Optional;"); name("isPresent"); params(); returns("Z") }
    calls { owner("Lj$/util/Optional;"); name("orElse"); params("Ljava/lang/Object;"); returns("Ljava/lang/Object;") }
}
