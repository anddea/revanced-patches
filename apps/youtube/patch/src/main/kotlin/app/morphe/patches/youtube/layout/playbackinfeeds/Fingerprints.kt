/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2261
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.playbackinfeeds

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private fun MethodRef.readsMode() =
    returnType == "I" && parameterTypes.size == 2 && parameterTypes.all { it.startsWith("L") }

/**
 * Sets up the native 'Playback in feeds' setting.
 * The last instruction match is a call to the class that holds the mode in use.
 */
internal val PlaybackInFeedsSettingFingerprint = method("PlaybackInFeedsSettingFingerprint") {
    returns("V")
    strings("inline_global_play_pause")
    calls { owner("Landroidx/preference/ListPreference;"); params("[Ljava/lang/CharSequence;") }
    callsMethod { readsMode() }
}

internal val PlaybackInFeedsSettingFingerprintMatch2 = PlaybackInFeedsSettingFingerprint.point {
    string("inline_global_play_pause")
    then(within = ANYWHERE) {
        invoke { owner("Landroidx/preference/ListPreference;"); params("[Ljava/lang/CharSequence;") }
    }
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_STATIC)
        where { methodRef?.readsMode() == true }
    }
}

// Every patch resolves the mode methods against the class the setting calls.
internal val playbackInFeedsControllerClass = classTarget("PlaybackInFeedsSettingFingerprintMatch2 class") {
    bytecode.findClass(PlaybackInFeedsSettingFingerprintMatch2.instruction.methodRef!!.definingClass)!!
}

/**
 * Returns the mode in use: 0 (off), 1 (Wi-Fi only) or 2 (always on).
 */
internal val PlaybackInFeedsGetModeFingerprint = method("PlaybackInFeedsGetModeFingerprint") {
    inClass(playbackInFeedsControllerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("I")
    params()
    calls { owner("Ljava/util/concurrent/atomic/AtomicInteger;"); name("get"); params(); returns("I") }
}

/**
 * Saves the mode. Called by the native 'Playback in feeds' setting.
 */
internal val PlaybackInFeedsSetModeFingerprint = method("PlaybackInFeedsSetModeFingerprint") {
    inClass(playbackInFeedsControllerClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I")
    calls { returns("Lcom/google/common/util/concurrent/ListenableFuture;") }
}
