package app.morphe.patches.music.utils.returnyoutubedislike

import app.morphe.extension.music.patches.utils.bindings.ReturnYouTubeDislikePatch
import app.morphe.extension.music.settings.MusicSettingsStrings
import app.morphe.extension.music.settings.ReturnYouTubeDislikeSettings
import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.patches.music.utils.ACTION_BAR_POSITION_FEATURE_FLAG
import app.morphe.patches.music.utils.actionBarPositionFeatureFlagFingerprint
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.RETURN_YOUTUBE_DISLIKE
import app.morphe.patches.music.utils.playservice.is_7_17_or_greater
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.video.information.videoIdHook
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.dislikeFingerprint
import app.morphe.patches.shared.likeFingerprint
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.shared.removeLikeFingerprint
import app.morphe.patches.shared.textcomponent.hookSpannableString
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onAction

val returnYouTubeDislikeBytecodePatch = patch {
    dependsOn(
        settingsPatch,
        sharedResourceIdPatch,
        videoInformationPatch,
        textComponentPatch,
    )

    execute {

        mapOf(
            likeFingerprint to Vote.LIKE,
            dislikeFingerprint to Vote.DISLIKE,
            removeLikeFingerprint to Vote.REMOVE_LIKE,
        ).forEach { (fingerprint, vote) ->
            fingerprint.before { ReturnYouTubeDislikePatch.sendVote(int(vote.value)) }
        }

        if (!is_7_25_or_greater) {
            textComponentFingerprint.point { invokeStatic { returns("Ljava/lang/CharSequence;") } }
                .next { resultOf() }
                .captureAs("spanned")
                .after {
                    val spanned = capture("spanned")
                    spanned.assign(ReturnYouTubeDislikePatch.onSpannedCreated(spanned.cast("Landroid/text/Spanned;")))
                }
        } else {
            // The flag is gone in YouTube Music 9.40. Its value is only used to size the separators.
            overrideFeatureFlag(actionBarPositionFeatureFlagFingerprint, ACTION_BAR_POSITION_FEATURE_FLAG, warnIfMissing = false) {
                ReturnYouTubeDislikePatch.actionBarFeatureFlagLoaded(it)
            }
        }

        if (is_7_17_or_greater) {
            hookSpannableString(ReturnYouTubeDislikePatch.onLithoTextLoaded)
        }

        videoIdHook(ReturnYouTubeDislikePatch.newVideoLoaded)

    }
}

enum class Vote(val value: Int) {
    LIKE(1),
    DISLIKE(-1),
    REMOVE_LIKE(0),
}

private val rows = SettingsRows()

@Suppress("unused")
val returnYouTubeDislikePatch = patch(RETURN_YOUTUBE_DISLIKE.title) {
    description(RETURN_YOUTUBE_DISLIKE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        returnYouTubeDislikeBytecodePatch,
        settingsPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        listOf(
            "revanced_ryd_enabled",
            "revanced_ryd_dislike_percentage",
            "revanced_ryd_compact_layout",
            "revanced_ryd_estimated_like",
            "revanced_ryd_toast_on_connection_error",
        ).forEach { rows.addSwitchPreference(CategoryType.RETURN_YOUTUBE_DISLIKE, it) }
        rows.add(CategoryType.RETURN_YOUTUBE_DISLIKE, "revanced_ryd_attribution", MusicSettingsStrings.sectionAboutTitle)
        onAction(ReturnYouTubeDislikeSettings.rydAttribution) {
            UrlLink.open(activity, string("https://returnyoutubedislike.com"))
        }

        RETURN_YOUTUBE_DISLIKE.markIncluded()

    }
}
