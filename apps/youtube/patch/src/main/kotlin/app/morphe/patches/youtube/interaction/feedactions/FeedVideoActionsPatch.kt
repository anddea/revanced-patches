/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3758
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.feedactions

import app.morphe.extension.youtube.patches.bindings.FeedVideoActionsPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.general.downloads.downloadActionsPatch
import app.morphe.patches.youtube.utils.commandrouter.commandRouterHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.feedcards.feedVideoCardsHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.FEED_VIDEO_ACTIONS
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val feedVideoActionsPatch = patch(FEED_VIDEO_ACTIONS.title) {
    description(FEED_VIDEO_ACTIONS.summary)
    dependsOn(
        morpheOrderPatch,
        morpheOrderPatch,
        sharedExtensionPatch,
        settingsPatch,
        // Finds the video id of the menu, to learn the description of the menu button.
        downloadActionsPatch,
        // Runs the commands of the Watch later button.
        commandRouterHookPatch,
        // Finds the video of each card, to hide the button while it plays in the feed.
        feedVideoCardsHookPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: FEED_VIDEO_ACTIONS"))
        FEED_VIDEO_ACTIONS.markIncluded()

        // Feed videos are Litho components and have no views of their own,
        // so the root host of each video is found when it is laid out
        // and the Watch later button is drawn on its overlay.
        addInMorpheOrder(FeedComponentHostLayoutFingerprint, FeedVideoActionsPatch.onComponentHostLayout) {
            FeedComponentHostLayoutFingerprint.after { FeedVideoActionsPatch.onComponentHostLayout(thisObject) }
        }

        // The touches of the root host decide the long press and the Watch later button.
        // When the extension handles the touch, it is not given to the children.
        addInMorpheOrder(FeedComponentHostTouchFingerprint, FeedVideoActionsPatch.onComponentHostTouch) {
            FeedComponentHostTouchFingerprint.before {
                whenTrue(FeedVideoActionsPatch.onComponentHostTouch(thisObject, param(0))) { returnTrue() }
            }
        }

        FeedVideoActionsPatch.isPatchIncluded.target.alwaysReturn(true)
    }
}
