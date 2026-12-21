package app.morphe.patches.music.utils.gms

import app.morphe.patches.music.utils.patch.PatchList.WEBVIEW_SIGN_IN
import app.reseam.patch.ReseamPatch
import app.reseam.patch.patch

import app.morphe.extension.shared.settings.BaseAppSettings
import app.reseam.patch.settings.section
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.MusicSettingsPages
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.patches.shared.misc.potoken.poTokenEnabledByDefault
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.compatibility.Constants.YOUTUBE_MUSIC_PACKAGE_NAME
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.fix.fileprovider.fixFileProviderAuthority
import app.morphe.patches.music.utils.fix.streamingdata.spoofStreamingDataPatch
import app.morphe.patches.music.utils.fix.streamingdata.spoofUserAgentPatch
import app.morphe.patches.music.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.music.utils.patch.PatchList.GMSCORE_SUPPORT
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.gms.gmsCoreSupportPatch

@Suppress("unused")
val gmsCoreSupportPatch: ReseamPatch = gmsCoreSupportPatch(
    name = GMSCORE_SUPPORT.title,
    description = GMSCORE_SUPPORT.summary,
    fromPackageName = YOUTUBE_MUSIC_PACKAGE_NAME,
    spoofedPackageSignature = "afb0fed5eeaebdd86f56a97742f4b6b33ef59875",
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
    webViewEnabled = { WEBVIEW_SIGN_IN.included },
    block = {
        dependsOn(
            sharedExtensionPatch,
            spoofUserAgentPatch,
            spoofStreamingDataPatch,
            settingsPatch,
        )

        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    },
    registerSettings = { signIn ->
        val misc = MusicSettingsPages.of(CategoryType.MISC)
        musicSettings.register(gmsCoreSupportPatch, buildList {
            add(section(
                misc,
                misc.title,
                YouTubeSharedSettings.spoofVideoStreams.copy(default = !poTokenEnabledByDefault),
                BaseAppSettings.gmsCoreSettings,
                BaseAppSettings.gmsShowDialog,
            ))
            if (signIn != null) add(section(misc, misc.title, signIn))
        })
    },
    executeBlock = { packageName, packageNameYouTube ->
        fixFileProviderAuthority(packageNameYouTube, packageName)
        allowCastingToAudioOnlyDevices()
        fixCastRoutesAndQueue()
        searchDeviceFilesWithMediaProvider()

        GMSCORE_SUPPORT.markIncluded()
    },
)

@Suppress("unused")
val webViewSignInPatch = patch(WEBVIEW_SIGN_IN.title) {
    description(WEBVIEW_SIGN_IN.summary)
    enabledByDefault(false)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)
    dependsOn(gmsCoreSupportPatch)
    execute { WEBVIEW_SIGN_IN.markIncluded() }
}
