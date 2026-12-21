/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.gms

import app.morphe.patches.youtube.utils.patch.PatchList.WEBVIEW_SIGN_IN
import app.reseam.patch.ReseamPatch
import app.reseam.patch.patch

import app.reseam.patch.settings.section
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.settings.YouTubeSettingsLayout
import app.morphe.patches.youtube.utils.settings.YouTubeSettingsPages
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.patches.shared.misc.potoken.poTokenEnabledByDefault
import app.morphe.extension.shared.patches.bindings.GmsCoreSupport
import app.morphe.patches.shared.gms.gmsCoreSupportPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.compatibility.Constants.YOUTUBE_PACKAGE_NAME
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.fix.streamingdata.spoofStreamingDataPatch
import app.morphe.patches.youtube.utils.fix.streamingdata.spoofUserAgentPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.youtube.utils.patch.PatchList.GMSCORE_SUPPORT
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.updatePackageName
import app.reseam.patch.before

@Suppress("unused")
val gmsCoreSupportPatch: ReseamPatch = gmsCoreSupportPatch(
    name = GMSCORE_SUPPORT.title,
    description = GMSCORE_SUPPORT.summary,
    fromPackageName = YOUTUBE_PACKAGE_NAME,
    spoofedPackageSignature = "24bb24c05e47e0aefa68a58a766179d9b613a600",
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
    webViewEnabled = { WEBVIEW_SIGN_IN.included },
    block = {
        dependsOn(
            sharedExtensionPatch,
            deviceComplianceCheckPatch,
            spoofUserAgentPatch,
            spoofStreamingDataPatch,
            settingsPatch,
            accountCredentialsInvalidTextPatch,
        )

        compatibleWith(COMPATIBILITY_YOUTUBE)
    },
    registerSettings = { signIn ->
        youtubeSettings.register(gmsCoreSupportPatch, buildList {
            add(section(
                YouTubeSettingsPages.spoofVideoStreamsScreen,
                YouTubeSettingsStrings.sectionRevancedSpoofVideoStreamsScreenTitle,
                YouTubeSharedSettings.spoofVideoStreams.copy(default = !poTokenEnabledByDefault),
            ))
            addAll(YouTubeSettingsLayout.GMS_CORE_SETTINGS)
            if (signIn != null) add(section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, signIn))
        })
    },
    executeBlock = { packageName, _ ->
        updatePackageName(packageName)
        GMSCORE_SUPPORT.markIncluded()

        // GmsCore allows the capabilities it can not look up, which makes every account a supervised account.
        AccountHasCapabilitiesFingerprint.before {
            whenTrue(GmsCoreSupport.denySupervisedAccountCapability(param(1))) {
                // Same result as Google Play services for accounts without the capability.
                returnValue(callStatic("Ljava/lang/Integer;", "valueOf", "(I)Ljava/lang/Integer;", int(2)))
            }
        }
    },
)

@Suppress("unused")
val webViewSignInPatch = patch(WEBVIEW_SIGN_IN.title) {
    description(WEBVIEW_SIGN_IN.summary)
    enabledByDefault(false)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(gmsCoreSupportPatch)
    execute { WEBVIEW_SIGN_IN.markIncluded() }
}
