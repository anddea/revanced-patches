/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/954
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.overlaybuttons

import app.morphe.extension.youtube.patches.utils.bindings.PlayerControlsPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.playservice.is_21_08_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_11_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_15_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_36_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

/** Feature flag used by the newer top-control layout. */
private val ModernPlayerTopControlsFeatureFlagFingerprint = methods("ModernPlayerTopControlsFeatureFlagFingerprint") {
    literals(45750838L)
}

/**
 * Elevated player, which shows the video metadata in a player overlay.
 */
private val ElevatedPlayerFeatureFlagFingerprint = methods("ElevatedPlayerFeatureFlagFingerprint") {
    literals(45757309L)
}

private val PlayerCommentTeaserFeatureFlagFingerprint = methods("PlayerCommentTeaserFeatureFlagFingerprint") {
    literals(45771730L)
}

/**
 * Watch feed resize: scrolling the watch next feed resizes the player,
 * and every scroll event relayouts the whole watch page.
 */
private val WatchFeedResizeFeatureFlagFingerprint = methods("WatchFeedResizeFeatureFlagFingerprint") {
    literals(45763727L) // 21.11+
}

private val WatchFeedResizeFeatureFlagFingerprintMatch0 = WatchFeedResizeFeatureFlagFingerprint.points {
    literal(45763727L)
}

private val restoreOldPlayerButtonsSupported
    get() = is_21_13_or_greater && !is_21_36_or_greater

private val rows = SettingsRows()

/**
 * Keeps the current overlay-button implementation usable when YouTube's modern player controls
 * are disabled at runtime. The legacy row itself is supplied by [overlayButtonsPatch].
 */
internal val legacyOverlayButtonsPatch = patch {
    dependsOn(
        playerControlsPatch,
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (is_21_08_or_greater) {
            // The elevated player shows the video metadata without a background over the
            // ambient mode colors, so the light theme text can not be read.
            ElevatedPlayerFeatureFlagFingerprint.forEach {
                point { literal(45757309L) }.insertLiteralOverride(false)
            }
        }

        // Watch feed resize A/B test: every scroll event of the watch next feed
        // resizes the player and relayouts the watch page, and scrolling lags.
        // It also interferes with the old player icons, so always turn it off.
        if (is_21_11_or_greater) {
            WatchFeedResizeFeatureFlagFingerprintMatch0.forEach { insertLiteralOverride(false) }
        }

        if (!restoreOldPlayerButtonsSupported) return@execute

        rows.addPreference(arrayOf("SETTINGS: RESTORE_OLD_PLAYER_BUTTONS"))

        ModernPlayerTopControlsFeatureFlagFingerprint.forEach {
            point { literal(45750838L) }.insertLiteralOverride(PlayerControlsPatch.useModernPlayerTopControls)
        }

        if (is_21_15_or_greater) {
            PlayerCommentTeaserFeatureFlagFingerprint.forEach {
                point { literal(45771730L) }.insertLiteralOverride(PlayerControlsPatch.allowModernPlayerLayoutFlags)
            }
        }
    }
}
