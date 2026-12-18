// Copyright 2026 Morphe. Adapted for Reseam RVX, 2026-12-10.
package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.*

object CastingSettings : SettingsGroup(YouTubeSettingsStrings) {
    val restoreOldBehavior by toggle(default = false, key = "revanced_restore_old_cast_behavior", icon = PreferenceIcons.icon("revanced_restore_old_cast_behavior"))
    val adFreeCastMenu by toggle(default = true, key = "revanced_cast_ad_free_cast_menu", icon = PreferenceIcons.icon("revanced_cast_ad_free_cast_menu"))
    val quality by choice(default = "P1080", key = "revanced_cast_ad_free_quality", icon = PreferenceIcons.icon("revanced_cast_ad_free_quality"), takesEffect = TakesEffect.IMMEDIATELY,
        choices = listOf("P480", "P720", "P1080", "P1440", "P2160").map { Choice(it, Verbatim(it.substring(1) + "p")) })
    val codecs by choice(default = "VP9", key = "revanced_cast_ad_free_codecs", icon = PreferenceIcons.icon("revanced_cast_ad_free_codecs"), takesEffect = TakesEffect.IMMEDIATELY,
        choices = listOf(Choice("H264", YouTubeSettingsStrings.revancedCastAdFreeCodecsEntryH264), Choice("VP9", YouTubeSettingsStrings.revancedCastAdFreeCodecsEntryVp9), Choice("AV1", YouTubeSettingsStrings.revancedCastAdFreeCodecsEntryAv1)))
}
