package app.morphe.patches.all.misc.versioncode

import app.morphe.patches.all.UniversalPatchStrings
import app.reseam.patch.patch
import app.reseam.patch.OptionPreset

private const val MAX_VALUE = Int.MAX_VALUE.toString()

@Suppress("unused")
val changeVersionCodePatch = patch(UniversalPatchStrings.changeVersionCode) {
    description(UniversalPatchStrings.changeVersionCodeDescription)

    val versionCodeOption = stringOption(
        key = "versionCode",
        default = MAX_VALUE,
        presets = listOf(
            OptionPreset(UniversalPatchStrings.changeVersionCodeVersionCodeLowest, "1"),
            OptionPreset(UniversalPatchStrings.changeVersionCodeVersionCodeHighest, MAX_VALUE),
        ),
        title = UniversalPatchStrings.changeVersionCodeVersionCode,
        description = UniversalPatchStrings.changeVersionCodeVersionCodeDescription,
        required = true,
    )

    execute {
        val versionCodeString = options[versionCodeOption]
        val versionCode = versionCodeString.toIntOrNull()?.takeIf { it >= 1 }
            ?: error(
                "Invalid versionCode: $versionCodeString, " +
                    "Version code should be larger than 1 and smaller than $MAX_VALUE."
            )

        manifest.setVersionCode(versionCode)
    }
}
