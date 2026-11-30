/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.flyoutmenu.hide

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.youtube.utils.YOUTUBE_VIDEO_QUALITY_CLASS_TYPE
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

private const val ADD_HEADER_VIEW =
    "Landroid/widget/ListView;->addHeaderView(Landroid/view/View;Ljava/lang/Object;Z)V"
private const val ADD_FOOTER_VIEW =
    "Landroid/widget/ListView;->addFooterView(Landroid/view/View;Ljava/lang/Object;Z)V"

internal val CaptionsOldBottomSheetLayoutInflaterFingerprint = methods("CaptionsOldBottomSheetLayoutInflaterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    params(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;",
    )
    literals(
        getResourceId(ResourceType.ID, "bottom_sheet_title"),
        getResourceId(ResourceType.STRING, "subtitle_menu_settings_footer_info"),
    )
    opcode(Opcode.INVOKE_VIRTUAL)
    calls { name("findViewById") }
    calls { owner("Landroid/widget/ListView;"); name("addFooterView"); params("Landroid/view/View;", "Ljava/lang/Object;", "Z"); returns("V") }
}

internal val CaptionsOldBottomSheetLayoutInflaterFingerprintMatch3 = CaptionsOldBottomSheetLayoutInflaterFingerprint.points {
    literal(getResourceId(ResourceType.ID, "bottom_sheet_title"))
    then(within = 4) { invoke(Opcode.INVOKE_VIRTUAL) { name("findViewById") } }
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.STRING, "subtitle_menu_settings_footer_info")) }
    then(within = ANYWHERE) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.descriptor == ADD_FOOTER_VIEW }
    }
}

internal val QualityOldBottomSheetLayoutInflaterFingerprint = methods("QualityOldBottomSheetLayoutInflaterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Landroid/view/View;")
    params(
        "Landroid/view/LayoutInflater;",
        "Landroid/view/ViewGroup;",
        "Landroid/os/Bundle;",
    )
    literals(getResourceId(ResourceType.LAYOUT, "video_quality_bottom_sheet_list_fragment_title"))
    opcode(Opcode.INVOKE_VIRTUAL)
    calls { owner("Landroid/widget/ListView;"); name("addHeaderView"); params("Landroid/view/View;", "Ljava/lang/Object;", "Z"); returns("V") }
    calls { owner("Landroid/widget/ListView;"); name("addFooterView"); params("Landroid/view/View;", "Ljava/lang/Object;", "Z"); returns("V") }
}

internal val QualityOldBottomSheetLayoutInflaterFingerprintMatch1 = QualityOldBottomSheetLayoutInflaterFingerprint.points {
    literal(getResourceId(ResourceType.LAYOUT, "video_quality_bottom_sheet_list_fragment_title"))
    then(within = ANYWHERE) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.descriptor == ADD_HEADER_VIEW }
    }
}

internal val QualityOldBottomSheetLayoutInflaterFingerprintMatch2 = QualityOldBottomSheetLayoutInflaterFingerprint.points {
    literal(getResourceId(ResourceType.LAYOUT, "video_quality_bottom_sheet_list_fragment_title"))
    then(within = ANYWHERE) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.descriptor == ADD_HEADER_VIEW }
    }
    then(within = ANYWHERE) {
        opcode(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.descriptor == ADD_FOOTER_VIEW }
    }
}

private val currentVideoFormatClass = classTarget("CurrentVideoFormatToStringFingerprint class") {
    CurrentVideoFormatToStringFingerprint.method.classDef
}

internal val CurrentVideoFormatConstructorFingerprint = method("CurrentVideoFormatConstructorFingerprint") {
    inClass(currentVideoFormatClass)
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    accesses { type("[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE") }
    custom { indexOfVideoQualitiesInstruction(this) >= 0 }
}

internal fun indexOfVideoQualitiesInstruction(method: Method) =
    method.indexOfFirstInstruction {
        opcode == Opcode.IPUT_OBJECT &&
                fieldRef?.fieldType == "[$YOUTUBE_VIDEO_QUALITY_CLASS_TYPE"
    } ?: -1

internal val CurrentVideoFormatToStringFingerprint = method("CurrentVideoFormatToStringFingerprint") {
    name("toString")
    returns("Ljava/lang/String;")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    strings("currentVideoFormat=")
}

private const val DEFAULT_OVERFLOW_OVERLAY =
    "Lcom/google/android/libraries/youtube/player/features/overlay/overflow/ui/DefaultOverflowOverlay;"

internal val DefaultOverflowOverlayOnClickFingerprint = method("DefaultOverflowOverlayOnClickFingerprint") {
    inClass(klass(DEFAULT_OVERFLOW_OVERLAY))
    name("onClick")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;")
    opcode(Opcode.IF_NE, Opcode.IGET_OBJECT)
    accesses { owner(DEFAULT_OVERFLOW_OVERLAY) }
}

internal val DefaultOverflowOverlayOnClickFingerprintMatch1 = DefaultOverflowOverlayOnClickFingerprint.point {
    opcode(Opcode.IF_NE)
    then(within = 3) {
        opcode(Opcode.IGET_OBJECT)
        field { owner(DEFAULT_OVERFLOW_OVERLAY) }
    }
}

internal fun getCurrentVideoFormatConstructorFingerprint(
    videoQualityArray: String,
) = method("getCurrentVideoFormatConstructorFingerprint") {
    inClass(currentVideoFormatClass)
    name("<init>")
    returns("V")
    opcode(Opcode.IPUT_OBJECT)
    accesses { owner(CurrentVideoFormatToStringFingerprint.owner); type(videoQualityArray) }
}

internal fun getCurrentVideoFormatConstructorFingerprintMatch0(fingerprint: MethodTarget, videoQualityArray: String) =
    fingerprint.point {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(CurrentVideoFormatToStringFingerprint.owner); type(videoQualityArray) }
    }

/**
 * This fingerprint is compatible with YouTube v18.39.xx+
 */
internal val PipModeConfigFingerprint = methods("PipModeConfigFingerprint") {
    literals(45427407L)
}
