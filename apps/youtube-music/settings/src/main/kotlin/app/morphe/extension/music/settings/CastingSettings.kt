// Copyright 2026 Morphe. Adapted for Reseam RVX, 2026-12-10.
package app.morphe.extension.music.settings

import app.reseam.patch.settings.*

object CastingSettings : SettingsGroup(MusicSettingsStrings) {
    val enabled by toggle(default = false, key = "revanced_music_casting")
}
