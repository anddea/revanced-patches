package app.morphe.patches.youtube.utils.fix.streamingdata

import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.shared.settings.preference.bindings.MwebSignInDialog
import app.morphe.extension.shared.settings.preference.bindings.OAuth2SignInDialog
import app.morphe.extension.youtube.patches.spoof.bindings.SpoofVideoStreamsPatch
import app.morphe.patches.shared.misc.spoof.spoofVideoStreamsPatch
import app.morphe.patches.shared.spoof.useragent.baseSpoofUserAgentPatch
import app.morphe.patches.youtube.utils.extension.hooks.applicationInitHook
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.compatibility.Constants.YOUTUBE_PACKAGE_NAME
import app.morphe.patches.youtube.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.youtube.utils.patch.PatchList.SPOOF_VIDEO_STREAMS
import app.morphe.patches.youtube.utils.playservice.is_19_50_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_14_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_35_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_11_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.settings.onAction

val spoofUserAgentPatch = baseSpoofUserAgentPatch(YOUTUBE_PACKAGE_NAME)

private val rows = SettingsRows()

@Suppress("unused")
val spoofStreamingDataPatch = spoofVideoStreamsPatch(
    name = SPOOF_VIDEO_STREAMS.title,
    description = SPOOF_VIDEO_STREAMS.summary,
    setClientOrderToUse = SpoofVideoStreamsPatch.setClientOrderToUse,
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
    // Also set the client order on Application init (Morphe a60a3b6).
    applicationInitFingerprint = applicationInitHook.target,
    fixParsePlaybackResponseFeatureFlag = {
        is_19_50_or_greater
    },
    fixMediaSessionFeatureFlag = {
        is_20_14_or_greater
    },
    fixReelItemWatchResponseFeatureFlag = {
        // Flag has existed since at least 20.05, but only causes issues in newer versions.
        is_20_31_or_greater
    },
    hookAccountIdentity = {
        true
    },
    // 21.11 and 21.12 do not have the cuepoint list class, and pass the cuepoint list as bytes.
    restoreMissingCuepointMethod = {
        is_20_35_or_greater && !is_21_11_or_greater
    },
    block = {
        compatibleWith(COMPATIBILITY_YOUTUBE)

        dependsOn(
            settingsPatch,
            versionCheckPatch,
            spoofUserAgentPatch,
            videoIdPatch,
            videoInformationPatch,
        )

        settings(youtubeSettings) { rows.sections() }
    },
    executeBlock = {
        rows.addPreference(
            arrayOf(
                "SETTINGS: SPOOF_VIDEO_STREAMS"
            )
        )
        onAction(YouTubeSharedSettings.spoofVideoStreamsSignInMwebAbout) { MwebSignInDialog.show(activity) }
        onAction(YouTubeSharedSettings.spoofVideoStreamsSignInAndroidVrAbout) { OAuth2SignInDialog.show(activity) }
        SPOOF_VIDEO_STREAMS.markIncluded()
    },
)
