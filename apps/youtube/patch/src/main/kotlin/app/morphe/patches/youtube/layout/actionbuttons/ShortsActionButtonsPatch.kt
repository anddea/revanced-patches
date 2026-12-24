package app.morphe.patches.youtube.layout.actionbuttons

import app.morphe.patches.shared.bundledResourceOrNull
import app.morphe.patches.shared.copyResources
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.CUSTOM_SHORTS_ACTION_BUTTONS
import app.morphe.patches.youtube.utils.playservice.is_19_36_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.PatchRuntime
import app.reseam.patch.patch
import app.reseam.patch.OptionPreset

private const val DEFAULT_ICON = "cairo"
private const val YOUTUBE_ICON = "youtube"

private val sizeArray = arrayOf(
    "xxxhdpi",
    "xxhdpi",
    "xhdpi",
    "hdpi",
    "mdpi"
)

/** Adds each alias whose name the app lacks and whose target it has; returns how many were added and skipped. */
private fun PatchRuntime.addDrawableAliases(aliases: Map<String, String>): Pair<Int, Int> {
    val (added, skipped) = aliases.entries.partition { (name, value) ->
        !resources.exists("drawable", name) && resources.exists("drawable", value.removePrefix("@drawable/"))
    }
    added.forEach { (name, value) -> resources.add("drawable", name, value) }
    return added.size to skipped.size
}

/** Replaces each WebP file of the drawable [name] with the icon of its density in [icons], when there is one. */
private fun PatchRuntime.replaceWebp(name: String, icons: Map<String, ByteArray>) {
    if (!resources.exists("drawable", name)) return
    val entries = try {
        resources.files("drawable", name)
    } catch (ex: Exception) {
        // A drawable alias (TYPE_REFERENCE) follows its target automatically.
        // ResourceScope.files rejects aliases, including ones we just added.
        if (ex.message?.contains("drawable/$name is not file-backed: its value is of kind 0x01") == true) return
        throw ex
    }
    entries.filter { it.path.endsWith(".webp") }.forEach { file ->
        file.qualifiers.split('-').firstNotNullOfOrNull { icons[it] }?.let { files.write(file.path, it) }
    }
}

@Suppress("unused")
val shortsActionButtonsPatch = patch(CUSTOM_SHORTS_ACTION_BUTTONS.title) {
    description(CUSTOM_SHORTS_ACTION_BUTTONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        versionCheckPatch
    )

    val iconTypeOption = stringOption(
        key = "iconType",
        title = YouTubePatchStrings.customShortsActionButtonsIconType,
        description = YouTubePatchStrings.customShortsActionButtonsIconTypeDescription,
        default = DEFAULT_ICON,
        presets = listOf(
            OptionPreset(YouTubePatchStrings.customShortsActionButtonsIconTypeCairo, DEFAULT_ICON),
            OptionPreset(YouTubePatchStrings.customShortsActionButtonsIconTypeOutline, "outline"),
            OptionPreset(YouTubePatchStrings.customShortsActionButtonsIconTypeOutlinecircle, "outlinecircle"),
            OptionPreset(YouTubePatchStrings.customShortsActionButtonsIconTypeRound, "round"),
            OptionPreset(YouTubePatchStrings.customShortsActionButtonsIconTypeYoutubeoutline, "youtubeoutline"),
            OptionPreset(YouTubePatchStrings.customShortsActionButtonsIconTypeYoutube, YOUTUBE_ICON),
        ),
        required = true,
    )

    execute {
        val (addedAliases, skippedAliases) = addDrawableAliases(
            mapOf(
                // Modern Shorts action button names requested by server-side layouts.
                // YouTube 19.16.39 already has the original white shadowed buttons, so
                // keep the legacy look and only add missing aliases.
                "youtube_shorts_like_outline_32dp" to "@drawable/ic_right_like_off_shadowed",
                "youtube_shorts_like_fill_32dp" to "@drawable/ic_right_like_on_shadowed",
                "youtube_shorts_thumbs_up_outline_28dp" to "@drawable/ic_right_like_off_shadowed",
                "youtube_shorts_thumbs_up_fill_28dp" to "@drawable/ic_right_like_on_shadowed",
                "youtube_shorts_dislike_outline_32dp" to "@drawable/ic_right_dislike_off_shadowed",
                "youtube_shorts_dislike_fill_32dp" to "@drawable/ic_right_dislike_on_shadowed",
                "youtube_shorts_thumbs_down_outline_28dp" to "@drawable/ic_right_dislike_off_shadowed",
                "youtube_shorts_thumbs_down_fill_28dp" to "@drawable/ic_right_dislike_on_shadowed",
                "youtube_shorts_comment_outline_28dp" to "@drawable/ic_right_comment_shadowed",
                "youtube_shorts_comment_outline_32dp" to "@drawable/ic_right_comment_shadowed",
                "youtube_shorts_share_outline_28dp" to "@drawable/ic_right_share_shadowed",
                "youtube_shorts_share_outline_32dp" to "@drawable/ic_right_share_shadowed",
                "youtube_shorts_remix_outline_28dp" to "@drawable/ic_remix_filled_white_shadowed",
                "youtube_shorts_remix_outline_32dp" to "@drawable/ic_remix_filled_white_shadowed",
                "youtube_shorts_heart_outline_28dp" to "@drawable/youtube_shorts_heart_off_32dp",
                "youtube_shorts_heart_outline_32dp" to "@drawable/youtube_shorts_heart_off_32dp",
                "youtube_shorts_heart_fill_28dp" to "@drawable/youtube_shorts_heart_on_32dp",
                "youtube_shorts_heart_fill_32dp" to "@drawable/youtube_shorts_heart_on_32dp",
                "youtube_shorts_save_outline_28dp" to "@drawable/yt_outline_bookmark_black_24",
                "youtube_shorts_save_outline_32dp" to "@drawable/yt_outline_bookmark_black_24",
                "youtube_shorts_save_fill_28dp" to "@drawable/yt_fill_bookmark_black_24",
                "youtube_shorts_save_fill_32dp" to "@drawable/yt_fill_bookmark_black_24",
                "youtube_shorts_save_fill_selected_32dp" to "@drawable/yt_fill_bookmark_black_24",
                "youtube_shorts_save_fill_unselected_32dp" to "@drawable/yt_outline_bookmark_black_24",
                "youtube_shorts_original_sound_16dp" to "@drawable/quantum_ic_music_note_white_24",
                "youtube_shorts_pivot_fab" to "@drawable/ic_youtube_shorts_24",

                // Other small Shorts resources introduced after 19.16.39.
                "ic_youtube_shorts_24_cairo" to "@drawable/ic_youtube_shorts_24",
                "shorts_creation_secondary_rounded_button_background" to "@drawable/shorts_creation_rounded_button_background",
            )
        )
        log.info(
            "Custom Shorts action buttons: added $addedAliases drawable aliases, " +
                    "skipped $skippedAliases existing aliases."
        )

        // Check patch options first.
        val iconType = options[iconTypeOption].lowercase()

        if (iconType == YOUTUBE_ICON) {
            log.info("Shorts action buttons will remain unchanged as it matches the original.")
            CUSTOM_SHORTS_ACTION_BUTTONS.markIncluded()
            return@execute
        }

        val sourceResourceDirectory = "youtube/shorts/actionbuttons/$iconType"

        ShortsActionButtons.entries.forEach { button ->
            button.resources.forEach { fromFileName ->
                // Some densities are missing in the bundles.
                val icons = sizeArray.mapNotNull { dpi ->
                    bundledResourceOrNull(sourceResourceDirectory, "drawable-$dpi/$fromFileName.webp")?.let { dpi to it }
                }.toMap()
                replaceWebp(fromFileName, icons)
                if (is_19_36_or_greater) {
                    replaceWebp(button.newResource, icons)
                    replaceWebp(button.compactResource, icons)
                }
            }
        }

        resources.copyResources(
            sourceResourceDirectory,
            "drawable",
            "ic_right_comment_32c.xml",
            "ic_right_dislike_off_32c.xml",
            "ic_right_like_off_32c.xml",
            "ic_right_share_32c.xml"
        )

        CUSTOM_SHORTS_ACTION_BUTTONS.markIncluded()

        if (iconType == DEFAULT_ICON) {
            return@execute
        }

        resources.copyResources(
            "youtube/shorts/actionbuttons/shared",
            "drawable",
            "reel_camera_bold_24dp.xml",
            "reel_more_vertical_bold_24dp.xml",
            "reel_search_bold_24dp.xml"
        )
    }
}

internal enum class ShortsActionButtons(val newResource: String, val compactResource: String, vararg val resources: String) {
    LIKE(
        "youtube_shorts_like_outline_32dp",
        "youtube_shorts_thumbs_up_outline_28dp",
        // This replaces the new icon.
        "ic_right_like_off_shadowed",
    ),
    LIKE_FILLED(
        "youtube_shorts_like_fill_32dp",
        "youtube_shorts_thumbs_up_fill_28dp",
        "ic_right_like_on_32c",
        // This replaces the new icon.
        "ic_right_like_on_shadowed",
    ),
    DISLIKE(
        "youtube_shorts_dislike_outline_32dp",
        "youtube_shorts_thumbs_down_outline_28dp",
        // This replaces the new icon.
        "ic_right_dislike_off_shadowed",
    ),
    DISLIKE_FILLED(
        "youtube_shorts_dislike_fill_32dp",
        "youtube_shorts_thumbs_down_fill_28dp",
        "ic_right_dislike_on_32c",
        // This replaces the new icon.
        "ic_right_dislike_on_shadowed",
    ),
    COMMENT(
        "youtube_shorts_comment_outline_32dp",
        "youtube_shorts_comment_outline_28dp",
        // This replaces the new icon.
        "ic_right_comment_shadowed",
    ),
    SHARE(
        "youtube_shorts_share_outline_32dp",
        "youtube_shorts_share_outline_28dp",
        // This replaces the new icon.
        "ic_right_share_shadowed",
    ),
    REMIX(
        "youtube_shorts_remix_outline_32dp",
        "youtube_shorts_remix_outline_28dp",
        "ic_remix_filled_white_24",
        // This replaces the new icon.
        "ic_remix_filled_white_shadowed",
    ),
}
