package app.morphe.patches.youtube.layout.doubletaplength

import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.CUSTOM_DOUBLE_TAP_LENGTH
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.patch

@Suppress("unused")
val doubleTapLengthPatch = patch(CUSTOM_DOUBLE_TAP_LENGTH.title) {
    description(CUSTOM_DOUBLE_TAP_LENGTH.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(settingsPatch)

    val doubleTapLengthArraysOption = stringOption(
        key = "doubleTapLengthArrays",
        title = YouTubePatchStrings.customDoubleTapLengthArrays,
        description = YouTubePatchStrings.customDoubleTapLengthArraysDescription,
        default = "3, 5, 10, 15, 20, 30, 60, 120, 180",
        required = true,
    )

    execute {
        // Check patch options first.
        val lengthElements = options[doubleTapLengthArraysOption]
            .replace(" ", "")
            .split(",")
        require(lengthElements.isNotEmpty()) { "Invalid double-tap length elements" }

        resources.setStringArray("double_tap_length_entries", lengthElements)
        resources.setStringArray("double_tap_length_values", lengthElements)

        CUSTOM_DOUBLE_TAP_LENGTH.markIncluded()

    }
}
