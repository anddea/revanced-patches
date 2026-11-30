/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2261
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.playbackinfeeds

import app.morphe.extension.youtube.settings.FeedSettings
import app.morphe.extension.youtube.patches.bindings.PlaybackInFeedsControllerAccess
import app.morphe.extension.youtube.patches.bindings.PlaybackInFeedsPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.PLAYBACK_IN_FEEDS
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.onChange

private val rows = SettingsRows()

@Suppress("unused")
val playbackInFeedsPatch = patch(PLAYBACK_IN_FEEDS.title) {
    description(PLAYBACK_IN_FEEDS.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: FEED",
                "SETTINGS: PLAYBACK_IN_FEEDS"
            )
        )
        PLAYBACK_IN_FEEDS.markIncluded()

        onChange(FeedSettings.playbackInFeeds) { PlaybackInFeedsPatch.applySelectedMode() }

        // The class is found using the setting of YouTube itself,
        // since the class and its methods are obfuscated.
        val controllerClass = playbackInFeedsControllerClass.descriptor

        PlaybackInFeedsControllerAccess.getMode.implement {
            returnValue(param(0).cast(controllerClass).call(PlaybackInFeedsGetModeFingerprint))
        }
        PlaybackInFeedsControllerAccess.setMode.implement {
            param(0).cast(controllerClass).call(PlaybackInFeedsSetModeFingerprint, param(1))
            returnVoid()
        }

        // Hook the end of the constructor, since the fields this class uses
        // are not set until then.
        playbackInFeedsControllerClass.method("<init>").after { PlaybackInFeedsPatch.setController(thisObject) }
    }
}
