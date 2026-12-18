package app.morphe.patches.youtube.misc.quic

import app.morphe.patches.shared.quic.baseQuicProtocolPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_QUIC_PROTOCOL
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.patch

private val rows = SettingsRows()

internal val quicProtocolHookPatch = baseQuicProtocolPatch()

@Suppress("unused", "SpellCheckingInspection")
val quicProtocolPatch = patch(DISABLE_QUIC_PROTOCOL.title) {
    description(DISABLE_QUIC_PROTOCOL.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        quicProtocolHookPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(
            arrayOf(
                "SETTINGS: DISABLE_QUIC_PROTOCOL"
            )
        )
        DISABLE_QUIC_PROTOCOL.markIncluded()
    }
}
