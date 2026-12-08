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

import app.reseam.gmscore.settings.GmsCoreSettings

import app.reseam.patch.settings.section
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.settings.YouTubeSettingsLayout
import app.morphe.patches.youtube.utils.settings.YouTubeSettingsPages
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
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
import app.reseam.patch.point

@Suppress("unused")
val gmsCoreSupportPatch = gmsCoreSupportPatch(
    name = GMSCORE_SUPPORT.title,
    description = GMSCORE_SUPPORT.summary,
    fromPackageName = YOUTUBE_PACKAGE_NAME,
    spoofedPackageSignature = "24bb24c05e47e0aefa68a58a766179d9b613a600",
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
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

        // Spoofing video streams is on by default when GmsCore support is applied.
        settings(
            youtubeSettings,
            section(
                YouTubeSettingsPages.spoofVideoStreamsScreen,
                YouTubeSettingsStrings.sectionRevancedSpoofVideoStreamsScreenTitle,
                YouTubeSharedSettings.spoofVideoStreams.copy(default = true),
            ),
            section(YouTubeSettingsPages.misc, YouTubeSettingsStrings.sectionRevancedPreferenceScreenMiscTitle, GmsCoreSettings.googleSignIn),
            *YouTubeSettingsLayout.GMS_CORE_SETTINGS,
        )
    },
    executeBlock = { packageName, _ ->
        updatePackageName(packageName)
        GMSCORE_SUPPORT.markIncluded()

        val version = requireNotNull(manifest.versionName).split('.').map { it.toInt() }
        if (version[0] > 21 || version[0] == 21 && version[1] >= 30) {
            initializeCastSdkClient.point {
                invokeStatic { params("Landroid/content/Context;", "Ljava/util/concurrent/Executor;") }
            }.captureArgumentAs("context", 0).before {
                whenFalse(GmsCoreSupport.hasCastControllerService(capture("context"))) { returnVoid() }
            }
        }

        // GmsCore allows the capabilities it can not look up, which makes every account a supervised account.
        AccountHasCapabilitiesFingerprint.before {
            whenTrue(GmsCoreSupport.denySupervisedAccountCapability(param(1))) {
                // Same result as Google Play services for accounts without the capability.
                returnValue(callStatic("Ljava/lang/Integer;", "valueOf", "(I)Ljava/lang/Integer;", int(2)))
            }
        }
    },
)
