/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.ads.general

import app.morphe.extension.youtube.patches.ads.bindings.AdTriggers
import app.morphe.extension.youtube.patches.ads.bindings.AdsPatch
import app.morphe.extension.youtube.patches.components.bindings.AdsFilter
import app.morphe.extension.youtube.patches.utils.bindings.PatchStatus
import app.morphe.patches.shared.ANDROID_AUTOMOTIVE_STRING
import app.morphe.patches.shared.ads.adsPatch
import app.morphe.patches.shared.autoMotiveFingerprint
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.spoof.guide.addClientOSVersionHook
import app.morphe.patches.youtube.general.spoofappversion.Endpoint
import app.morphe.patches.youtube.general.spoofappversion.addOSNameHook
import app.morphe.patches.youtube.general.spoofappversion.clientContextHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.engagement.addEngagementPanelIdHook
import app.morphe.patches.youtube.utils.engagement.engagementPanelHookPatch
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_ADS
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_25_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.resourceid.adAttribution
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val ADS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/AdsFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val adsPatch = adsPatch(
    name = HIDE_ADS.title,
    block = {
        description(HIDE_ADS.summary)
        compatibleWith(COMPATIBILITY_YOUTUBE)

        dependsOn(
            settingsPatch,
            elementProtoParserHookPatch,
            lithoFilterPatch,
            lithoLayoutPatch,
            sharedResourceIdPatch,
            clientContextHookPatch,
            versionCheckPatch,
            engagementPanelHookPatch,
        )

        settings(youtubeSettings) { rows.sections() }
    },
    hideVideoAds = AdsPatch.hideVideoAds,
    hideVideoAdsOverride = AdsPatch.hideVideoAdsOverride,
    executeBlock = {
        addLithoFilter(ADS_FILTER_CLASS_DESCRIPTOR)
        hookElement(AdsFilter.hidePremiumPromotionCard)
        addEngagementPanelIdHook(AdsPatch.hidePlayerPopupAds) { panelId -> AdsPatch.hidePlayerPopupAds(panelId) }

        // Only the triggers that expire the ad slots are handled, so no ad slot is entered.
        // The slots are kept by the app until they expire, so without these triggers
        // every video adds its ad slots to the slots that are kept until the app closes.
        val categoryField = LoadVideoAdsFingerprintMatch0.field("categoryField")
        AdTriggers.triggerCategory.implement {
            returnValue(param(0).cast(categoryField.owner).field(categoryField))
        }
        LoadVideoAdsFingerprint.before { param(0).assign(AdsPatch.filterVideoAdTriggers(param(0))) }

        // The player defers the start of playback until the player bytes ad slot is
        // scheduled. The hooks above stop the slot from ever being scheduled, so the
        // deferral is never released and the video never starts. Skip the deferral.
        if (is_21_25_or_greater) {
            PlayerBytesAdSchedulingFingerprint.before {
                whenTrue(AdsPatch.hideVideoAds()) {
                    returnValue(callStatic("Lj\$/util/Optional;", "empty", "()Lj\$/util/Optional;"))
                }
            }
        }

        // region patch for hide general ads

        // The view with the id adAttribution is looked up right after its id is loaded.
        methods("adAttribution users") { literals(adAttribution) }.points {
            opcode(Opcode.CONST)
            literal(adAttribution)
            then { opcode(Opcode.INVOKE_VIRTUAL) }
        }.forEach {
            captureArgumentAs("view", 0).before { AdsPatch.hideAdAttributionView(capture("view")) }
        }

        // endregion

        // region patch for hide get premium
        // YouTube 21.51 removes CompactYpcOfferModuleView and its layout completely.
        if (compactYpcOfferModuleViewFingerprint.all.isNotEmpty()) {
            compactYpcOfferModuleViewFingerprintMatch0.captureAs("measuredWidth")
                .next { opcode(Opcode.ADD_INT_2ADDR) }
                .captureAs("measuredHeight")
                .after {
                    whenTrue(AdsPatch.hideGetPremium()) {
                        capture("measuredWidth").assign(int(0))
                        capture("measuredHeight").assign(int(0))
                    }
                }
        }
        // endregion

        // region patch for hide player overlay ad

        // This can be hidden with a regular Litho filter, but an empty space remains.
        if (is_20_21_or_greater) {
            val timelyShelf = PlayerOverlayTimelyShelfFingerprint.all.singleOrNull()
            if (timelyShelf != null) {
                timelyShelf.before { whenTrue(AdsPatch.hideAds()) { returnVoid() } }
            } else {
                // YouTube 21.39 moved the timely shelf check into a switch-lambda; hook inside the case instead.
                // invoke Optional.get, move-result-object, check-cast
                playerOverlayTimelyShelfSwitchFingerprint.point { string("player_overlay_timely_shelf") }
                    .previous {
                        invokeVirtual { name("get"); returns("Ljava/lang/Object;") }
                        where { methodRef?.definingClass?.endsWith("Optional;") == true }
                    }
                    .next { resultOf() }
                    .next { opcode(Opcode.CHECK_CAST) }
                    .after { whenTrue(AdsPatch.hideAds()) { returnVoid() } }
            }
        }

        // endregion

        // region patch for hide end screen store banner

        fullScreenEngagementAdContainerFingerprint.points { invokeVirtual { name("add") } }.all.last()
            .redirectTo(AdsPatch.hideEndScreenStoreBanner)

        // endregion

        // region patch for hide shorts ad

        addOSNameHook(Endpoint.REEL, AdsFilter.hideShortsAds)

        // Hide Shorts ads by changing 'OSName' to 'Android Automotive'
        autoMotiveFingerprint.point { string(ANDROID_AUTOMOTIVE_STRING) }
            .previous { opcode(Opcode.IF_EQZ) }
            .captureArgumentAs("automotive", 0)
            .before { capture("automotive").assign(AdsPatch.hideShortsAds(capture("automotive"))) }

        // If 'OSName' is changed to 'Android Automotive' in all requests, a Notification button will appear in the navigation bar
        // To fix this side effect, requests to the '/guide' endpoint, which are related to navigation buttons, use the original 'OSName'
        addClientOSVersionHook(AdsPatch.overrideOSName)

        // endregion

        // region patch for hide paid promotion label in Shorts (non-litho)

        shortsPaidPromotionFingerprint.after { AdsPatch.hideShortsPaidPromotionLabel(result) }

        // endregion

        // region add settings

        rows.addPreference(arrayOf("PREFERENCE_SCREEN: ADS"))
        HIDE_ADS.markIncluded()

        PatchStatus.HideAds.target.alwaysReturn(true)

        // endregion
    }
)
