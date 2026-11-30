/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1065
 * https://github.com/MorpheApp/morphe-patches/pull/3635
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.interaction.crossfade

import app.morphe.patches.shared.ANYWHERE
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

/**
 * Crossfade discovery uses two tiers of fingerprints:
 *
 * 1. **Anchor fingerprints** — unique log/error strings that resolve stable classes and hook sites.
 * 2. **Execute-time fingerprints** — inline [Fingerprint] instances in `crossfadePatch` for types
 *    only known after anchors resolve.
 *
 * Three method discoveries (`getPlaybackState`, `getDuration`, `getCurrentPosition`) use manual
 * hierarchy-walking instead of `Fingerprint(definingClass=...)` because the methods may be
 * defined on a superclass of the ExoPlayer impl, not on the impl itself.
 */

/** Medialib outer player (atad): `stopVideo`. */
internal val StopVideoFingerprint = method("StopVideoFingerprint") {
    returns("V")
    stringsStartingWith("MedialibPlayer.stopVideo()")
}

/** Inner coordinator (athu): `playNextInQueue` / gapless. */
internal val PlayNextInQueueFingerprint = method("PlayNextInQueueFingerprint") {
    returns("V")
    opcode(Opcode.IGET_OBJECT)
    strings("gapless.seek.next")
    stringsStartingWith("playNextInQueue.")
}

/** Audio/video toggle button class (nba). */
internal val AudioVideoToggleFingerprint = method("AudioVideoToggleFingerprint") {
    returns("V")
    strings("Failed to update user last selected audio")
}

internal val PauseVideoFingerprint = method("PauseVideoFingerprint") {
    returns("V")
    stringsStartingWith("MedialibPlayer.pauseVideo()")
}

internal val PlayVideoFingerprint = method("PlayVideoFingerprint") {
    returns("V")
    stringsContaining("playVideo")
    stringsStartingWith("MedialibPlayer.playVideo()")
}

/**
 * ExoPlayer concrete implementation (cpp) — unique "ExoPlayerImpl" log tag.
 * Must also check that the class implements ExoPlayer, because a synthetic Runnable
 * (coz) also references "ExoPlayerImpl" as a log tag.
 * Matches seekTo, since newer app versions log with this tag in more than one method.
 */
internal val ExoPlayerImplFingerprint = method("ExoPlayerImplFingerprint") {
    strings("ExoPlayerImpl", "seekTo ignored because an ad is playing")
    custom { "Landroidx/media3/exoplayer/ExoPlayer;" in classDef.interfaces }
}

/** MedialibPlayer loadVideo method (atzq.o). Scoped to StopVideoFingerprint class. */
internal val LoadVideoFingerprint = method("LoadVideoFingerprint") {
    inClass(classTarget("StopVideoFingerprint class") { StopVideoFingerprint.method.classDef })
    returns("V")
    stringsStartingWith("MedialibPlayer.loadVideo(")
}

/**
 * REPEAT_SINGLE detection: MediaSessionLoopStateAdapter (kyb.a(Ljava/lang/Object;)V).
 * This adapter converts YTM's loop-state enum (Lnwu: LOOP_OFF=0, LOOP_ALL=1,
 * LOOP_ONE=2, LOOP_DISABLED=3) into the Android MediaSession repeat int and pushes
 * it to the session — so it fires on every loop-state change (and init).  Hooking
 * its entry lets the crossfade manager track the live repeat mode (the native LOCAL
 * repeat state isn't reachable from the player classes the patch holds).  Anchored
 * by the globally-unique log string in this method.
 */
internal val LoopStateAdapterFingerprint = methods("LoopStateAdapterFingerprint") {
    returns("V")
    params("Ljava/lang/Object;")
    stringsStartingWith("attempted to update repeat mode but media session was null")
}

/**
 * #1671: the DismissWatchEvent handler (iqr.handleDismissWatchEvent) — the single
 * point that processes a watch-page / queue dismissal, regardless of source (stock
 * "Dismiss queue" menu, swipe-to-dismiss miniplayer).  A normal skip never posts a
 * DismissWatchEvent, so this is dismiss-UNIQUE (unlike clearQueue, which also runs
 * in the normal skip's queue-advance chain).  The handler is anchored by its call
 * to the unobfuscated WatchWhileLayout class plus the preserved handler name.
 *
 * If this ever fails to match on a future build, crossfade still works — the dismiss
 * just falls back to the slower poll-STATE_IDLE recovery in pollForNewTrackReady.
 */
internal val HandleDismissWatchEventFingerprint = methods("HandleDismissWatchEventFingerprint") {
    returns("V")
    opcode(Opcode.INVOKE_VIRTUAL)
    calls { owner("Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;") }
    name("handleDismissWatchEvent")
    paramCount(1)
}

internal val AudioEffectSessionFingerprint = method("AudioEffectSessionFingerprint") {
    name("<init>")
    strings(
        "android.media.action.OPEN_AUDIO_EFFECT_CONTROL_SESSION",
        "android.media.action.CLOSE_AUDIO_EFFECT_CONTROL_SESSION"
    )
}

private val sendBroadcast: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/Context;")
    name("sendBroadcast")
    params("Landroid/content/Intent;")
    returns("V")
}

internal val CloseAudioEffectSessionFingerprint = method("CloseAudioEffectSessionFingerprint") {
    inClass(classTarget("AudioEffectSessionFingerprint class") { AudioEffectSessionFingerprint.method.classDef })
    returns("V")
    params("I")
    strings("android.media.extra.AUDIO_SESSION")
    calls(sendBroadcast)
}

internal val CloseAudioEffectSessionFingerprintMatch1 = CloseAudioEffectSessionFingerprint.point {
    string("android.media.extra.AUDIO_SESSION")
    then(within = ANYWHERE) { invoke(block = sendBroadcast) }
}

private val exoPlayerSetFloat: MethodRefMatch.() -> Unit = {
    owner("Landroidx/media3/exoplayer/ExoPlayer;")
    returns("V")
    params("F")
}

/**
 * Sets the player volume, which includes the app's volume normalization, and stores it in a field.
 */
internal val PlayerVolumeFingerprint = method("PlayerVolumeFingerprint") {
    inClass(classTarget("PlayNextInQueueFingerprint class") { PlayNextInQueueFingerprint.method.classDef })
    returns("V")
    params("F")
    calls(exoPlayerSetFloat)
    opcode(Opcode.IPUT)
    accesses { type("F") }
}

internal val PlayerVolumeFingerprintMatch1 = PlayerVolumeFingerprint.point {
    invoke(block = exoPlayerSetFloat)
    then {
        opcode(Opcode.IPUT)
        field { type("F") }
    }
}
