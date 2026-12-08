package app.morphe.patches.music.misc.quic

import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.DISABLE_QUIC_PROTOCOL
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.quic.baseQuicProtocolPatch
import app.reseam.patch.patch

private val rows = SettingsRows()

internal val quicProtocolHookPatch = baseQuicProtocolPatch()

@Suppress("unused", "SpellCheckingInspection")
val quicProtocolPatch = patch(DISABLE_QUIC_PROTOCOL.title) {
    description(DISABLE_QUIC_PROTOCOL.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        quicProtocolHookPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        rows.addSwitchPreference(CategoryType.MISC, "revanced_disable_quic_protocol")

        DISABLE_QUIC_PROTOCOL.markIncluded()

    }
}
