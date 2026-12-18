package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

object PlayerMiniplayerSettings : SettingsGroup(YouTubeSettingsStrings) {
    val disableResumingMiniplayer by
        toggle(
            default = false,
            key = "revanced_disable_resuming_miniplayer",
            icon = PreferenceIcons.icon("revanced_disable_resuming_miniplayer"),
        )
    val miniplayerType by
        choice(
            default = "DEFAULT",
            choices =
                listOf(
                    Choice("DISABLED", YouTubeSettingsStrings.miniplayerTypeDisabled),
                    Choice("DEFAULT", YouTubeSettingsStrings.miniplayerTypeDefault),
                    Choice("PHONE", YouTubeSettingsStrings.miniplayerTypePhone),
                    Choice("MINIMAL", YouTubeSettingsStrings.miniplayerTypeMinimal),
                    Choice("TABLET", YouTubeSettingsStrings.miniplayerTypeTablet),
                    Choice("MODERN_1", YouTubeSettingsStrings.miniplayerTypeModern1),
                    Choice("MODERN_2", YouTubeSettingsStrings.miniplayerTypeModern2),
                    Choice("MODERN_3", YouTubeSettingsStrings.miniplayerTypeModern3),
                    Choice("MODERN_4", YouTubeSettingsStrings.miniplayerTypeModern4),
                    Choice("MODERN_5", YouTubeSettingsStrings.miniplayerTypeModern5),
                    Choice("MINIMAL_BAR", YouTubeSettingsStrings.miniplayerTypeMinimalBar),
                    Choice("MINIMAL_BAR_2", YouTubeSettingsStrings.miniplayerTypeMinimalBar2),
                ),
            key = "revanced_miniplayer_type",
            icon = PreferenceIcons.icon("offline_key"),
        )
    val miniplayerDoubleTapAction by
        toggle(default = true, key = "revanced_miniplayer_double_tap_action")
    val miniplayerDragAndDrop by toggle(default = true, key = "revanced_miniplayer_drag_and_drop")
    val miniplayerHorizontalDrag by
        toggle(default = true, key = "revanced_miniplayer_horizontal_drag")
    val miniplayerDisableHorizontalDragPlayback by
        toggle(default = true, key = "revanced_miniplayer_disable_horizontal_drag_playback")
    val miniplayerDisableHorizontalReposition by
        toggle(default = false, key = "revanced_miniplayer_disable_horizontal_reposition")
    val miniplayerHideOverlayButtons by
        toggle(default = false, key = "revanced_miniplayer_hide_overlay_buttons")
    val miniplayerHideSubtext by toggle(default = false, key = "revanced_miniplayer_hide_subtext")
    val miniplayerGlass by toggle(default = true, key = "revanced_miniplayer_glass")
    val miniplayerGlassBottomSpacing by
        number(
            default = 2.0,
            key = "revanced_miniplayer_glass_bottom_spacing",
            slider = Slider(0.0, 96.0, 1.0, "dp"),
        )
    val navigationBarGlassRound by toggle(default = true, key = "revanced_navigation_bar_glass_round")
    val navigationBarGlassEdge by toggle(default = true, key = "revanced_navigation_bar_glass_edge")
    val miniplayerHideTitle by toggle(default = false, key = "revanced_miniplayer_hide_title")
    val miniplayerHideRewindForward by
        toggle(default = true, key = "revanced_miniplayer_hide_rewind_forward")
    val miniplayerRoundedCorners by
        toggle(default = true, key = "revanced_miniplayer_rounded_corners")
    val miniplayerWidthDip by
        number(
            default = 192.0,
            key = "revanced_miniplayer_width_dip",
            slider = Slider(170.0, 1_000.0, 1.0, "dp"),
        )
    val miniplayerOpacity by
        number(
            default = 100.0,
            key = "revanced_miniplayer_opacity",
            slider = Slider(0.0, 100.0, 1.0, "%"),
        )
}
