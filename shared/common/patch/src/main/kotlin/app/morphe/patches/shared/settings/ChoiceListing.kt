package app.morphe.patches.shared.settings

import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.settings.DisplayText

/**
 * The choices the RVX list of a marker offered, in its order, with the [titles] that list gave some of
 * them. RVX listed a few values the enum lacks, which it reset on load, so those are left out.
 */
fun ChoiceSetting.listing(
    vararg values: String,
    default: String = this.default,
    titles: Map<String, DisplayText> = emptyMap(),
) =
    copy(
        default = default,
        choices =
            values.mapNotNull { value ->
                choices.find { it.value == value }?.let { it.copy(title = titles[value] ?: it.title) }
            },
    )
