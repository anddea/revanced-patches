/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3447
 * https://github.com/MorpheApp/morphe-patches/pull/4840
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.layout.dearrow

import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.extension.youtube.patches.dearrow.bindings.DeArrowPatch
import app.morphe.extension.youtube.patches.dearrow.bindings.DeArrowVoteButton
import app.morphe.extension.youtube.settings.AlternativeThumbnailsSettings
import app.morphe.extension.youtube.settings.preference.bindings.DeArrowAccountDialog
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.imageurl.addImageUrlErrorCallbackHook
import app.morphe.patches.shared.imageurl.addImageUrlHook
import app.morphe.patches.shared.imageurl.addImageUrlSuccessCallbackHook
import app.morphe.patches.shared.imageurl.cronetRequestImageUrlHookPatch
import app.morphe.patches.shared.litho.relayout.lithoRelayoutPatch
import app.morphe.patches.youtube.layout.originaltitles.restoreOriginalTitlesPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.navigation.navigationBarHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.DEARROW
import app.morphe.patches.youtube.utils.playercontrols.addTopControl
import app.morphe.patches.youtube.utils.playercontrols.injectControl
import app.morphe.patches.youtube.utils.playercontrols.playerControlsPatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction

/** Copies the upstream button assets and inserts the control into the local player layout. */
internal val deArrowResourcePatch = patch {
    dependsOn(settingsPatch, playerControlsPatch)
    execute {
        resources.copyResources("youtube/dearrowbutton", "drawable", "revanced_yt_dearrow.xml", "revanced_yt_dearrow_bold.xml")
    }
    afterDependents {
        addTopControl(
            "youtube/dearrowbutton",
            "@+id/revanced_dearrow_vote_button",
            "@+id/revanced_dearrow_vote_button",
        )
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val deArrowPatch = patch(DEARROW.title) {
    description(DEARROW.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        cronetRequestImageUrlHookPatch,
        navigationBarHookPatch,
        playerTypeHookPatch,
        settingsPatch,
        // Thumbnails that fail to load are loaded again by mounting the Litho views again.
        lithoRelayoutPatch,
        restoreOriginalTitlesPatch,
        deArrowResourcePatch,
        playerControlsPatch,
        videoInformationPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        injectControl(
            DeArrowVoteButton.initializeButton,
            DeArrowVoteButton.setVisibility,
            DeArrowVoteButton.setVisibilityImmediate,
            DeArrowVoteButton.setVisibilityNegatedImmediate,
        )

        addImageUrlHook(DeArrowPatch.overrideImageURL)
        addImageUrlSuccessCallbackHook(DeArrowPatch.handleCronetSuccess)
        addImageUrlErrorCallbackHook(DeArrowPatch.handleCronetFailure)

        // region add settings

        rows.addPreference(arrayOf("SETTINGS: DEARROW"))
        onAction(AlternativeThumbnailsSettings.dearrowAccount) { DeArrowAccountDialog.show(activity) }
        onAction(AlternativeThumbnailsSettings.dearrowAbout) {
            UrlLink.open(activity, string("https://dearrow.ajay.app"))
        }
        onAction(AlternativeThumbnailsSettings.dearrowGuidelines) {
            UrlLink.open(activity, string("https://wiki.sponsor.ajay.app/w/DeArrow/Guidelines"))
        }
        DEARROW.markIncluded()

        // endregion

    }
}
