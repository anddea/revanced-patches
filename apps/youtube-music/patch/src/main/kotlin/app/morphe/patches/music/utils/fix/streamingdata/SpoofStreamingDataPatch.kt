/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.music.utils.fix.streamingdata

import app.morphe.extension.music.patches.spoof.bindings.SpoofVideoStreamsPatch
import app.morphe.extension.music.settings.MiscellaneousSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.settings.preference.bindings.MwebSignInDialog
import app.morphe.extension.shared.settings.preference.bindings.OAuth2SignInDialog
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.compatibility.Constants.YOUTUBE_MUSIC_PACKAGE_NAME
import app.morphe.patches.music.utils.extension.hooks.applicationInitHook
import app.morphe.patches.music.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.music.utils.playservice.is_7_33_or_greater
import app.morphe.patches.music.utils.playservice.is_8_35_or_greater
import app.morphe.patches.music.utils.playservice.is_9_12_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.utils.webview.webViewPatch
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.misc.spoof.spoofVideoStreamsPatch
import app.morphe.patches.shared.settings.listing
import app.morphe.patches.shared.spoof.useragent.baseSpoofUserAgentPatch
import app.reseam.patch.settings.onAction

val spoofUserAgentPatch = baseSpoofUserAgentPatch(YOUTUBE_MUSIC_PACKAGE_NAME)

private val rows = SettingsRows()

@Suppress("unused")
val spoofStreamingDataPatch = spoofVideoStreamsPatch(
    name = MusicPatchStrings.spoofVideoStreams,
    description = MusicPatchStrings.spoofVideoStreamsDescription,
    setClientOrderToUse = SpoofVideoStreamsPatch.setClientOrderToUse,
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
    // Also set the client order on Application init (Morphe a60a3b6).
    applicationInitFingerprint = applicationInitHook.target,
    fixParsePlaybackResponseFeatureFlag = {
        is_7_33_or_greater
    },
    fixMediaSessionFeatureFlag = {
        false
    },
    fixReelItemWatchResponseFeatureFlag = {
        false
    },
    restoreMissingCuepointMethod = {
        is_8_35_or_greater && !is_9_12_or_greater
    },
    block = {
        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

        dependsOn(
            settingsPatch,
            versionCheckPatch,
            videoInformationPatch,
            webViewPatch,
            spoofUserAgentPatch,
        )

        settings(musicSettings) { rows.sections() }
    },
    executeBlock = {
        rows.addSwitchPreference(CategoryType.MISC, "revanced_spoof_video_streams")
        rows.show(
            CategoryType.MISC,
            MiscellaneousSettings.spoofVideoStreamsClientType.listing(
                "ANDROID_MUSIC_REEL", "ANDROID_MUSIC_NO_SDK", "ANDROID_VR_SABR", "ANDROID_VR_DASH",
                "ANDROID_VR_EXPERIMENTAL", "MWEB", "TV_SABR", "TV_SIMPLY", "VISIONOS_1_02", "VISIONOS_1_06",
            ),
        )
        rows.add(CategoryType.MISC, "revanced_spoof_video_streams_sign_in_android_vr_about")
        rows.add(CategoryType.MISC, "revanced_spoof_video_streams_sign_in_mweb_about")
        onAction(YouTubeSharedSettings.spoofVideoStreamsSignInAndroidVrAbout) { OAuth2SignInDialog.show(activity) }
        onAction(YouTubeSharedSettings.spoofVideoStreamsSignInMwebAbout) { MwebSignInDialog.show(activity) }
    },
)
