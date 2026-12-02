/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4896
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.notifications

import app.morphe.extension.youtube.patches.bindings.UngroupNotificationsPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.UNGROUP_NOTIFICATIONS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_40_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.videoid.hookBackgroundPlayVideoId
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.before
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val ungroupNotificationsPatch = patch(UNGROUP_NOTIFICATIONS.title) {
    description(UNGROUP_NOTIFICATIONS.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
        videoIdPatch,
        videoInformationPatch,
        playerTypeHookPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: UNGROUP_NOTIFICATIONS"))
        UNGROUP_NOTIFICATIONS.markIncluded()

        hookVideoId(UngroupNotificationsPatch.onVideoLoaded)
        hookBackgroundPlayVideoId(UngroupNotificationsPatch.onVideoLoaded)

        val buffersConstructorFingerprint = if (is_21_40_or_greater) {
            NetworkResponseBuffersConstructorFingerprint
        } else {
            NetworkResponseBuffersConstructorLegacyFingerprint
        }

        // The body is the second parameter of every supported constructor.
        val constructors = if (is_20_21_or_greater) listOf(
            NetworkResponseBytesConstructorFingerprint to UngroupNotificationsPatch.ungroupNotificationBytes,
            buffersConstructorFingerprint to UngroupNotificationsPatch.ungroupNotificationBuffers,
        ) else listOf(
            (if (is_20_05_or_greater) NetworkResponseBytesConstructorOldFingerprint
            else NetworkResponseBytesConstructorV1928Fingerprint) to UngroupNotificationsPatch.ungroupNotificationBytes
        )

        constructors.forEach { (constructor, ungroup) ->
            constructor.before { param(1).assign(call(ungroup, param(1))) }
        }
    }
}
