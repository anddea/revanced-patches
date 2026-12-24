package app.morphe.extension.youtube.patches.overlaybutton

import app.morphe.extension.youtube.settings.VideoPlaybackSpeedSettings
import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import app.morphe.extension.shared.settings.SettingValues
import android.view.View
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.shared.utils.Utils
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.morphe.extension.youtube.shared.VideoInformation
import app.morphe.extension.youtube.utils.VideoUtils
import app.reseam.runtime.Export

@Suppress("unused")
object PlaybackSpeedDialogButton {
    private var instance: PlayerControlButton? = null

    /**
     * Injection point.
     */
    @JvmStatic
    @Export
    fun initializeButton(controlsView: View) {
        try {
            instance = PlayerControlButton(
                controlsViewGroup = controlsView,
                imageViewButtonId = "revanced_playback_speed_dialog_button",
                buttonVisibility = { isButtonEnabled() },
                onClickListener = { view: View -> onClick(view) },
                onLongClickListener = { view: View ->
                    onLongClick(view)
                    true
                }
            )
        } catch (ex: Exception) {
            Logger.printException({ "initializeButton failure" }, ex)
        }
    }

    /**
     * injection point
     */
    @JvmStatic
    @Export
    fun setVisibilityNegatedImmediate() {
        instance?.setVisibilityNegatedImmediate()
    }

    /**
     * injection point
     */
    @JvmStatic
    @Export
    fun setVisibilityImmediate(visible: Boolean) {
        instance?.setVisibilityImmediate(visible)
    }

    /**
     * injection point
     */
    @JvmStatic
    @Export
    fun setVisibility(visible: Boolean, animated: Boolean) {
        instance?.setVisibility(visible, animated)
    }

    private fun isButtonEnabled(): Boolean {
        return FeedVideoActionsSettings.overlayButtonSpeedDialog.value
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        VideoUtils.showPlaybackSpeedDialog(view.context, FeedVideoActionsSettings.overlayButtonSpeedDialogType)
    }

    private fun onLongClick(view: View) {
        if (!VideoPlaybackSpeedSettings.rememberPlaybackSpeedLastSelected.value ||
            VideoInformation.getPlaybackSpeed() == SettingValues.floatValue(VideoPlaybackSpeedSettings.defaultPlaybackSpeed)
        ) {
            VideoInformation.overridePlaybackSpeed(1.0f)
            Utils.showToastShort(
                YouTubeSettingsStrings.revancedOverlayButtonSpeedDialogReset("1.0")
            )
        } else {
            val defaultSpeed = SettingValues.floatValue(VideoPlaybackSpeedSettings.defaultPlaybackSpeed)
            VideoInformation.overridePlaybackSpeed(defaultSpeed)
            Utils.showToastShort(
                YouTubeSettingsStrings.revancedOverlayButtonSpeedDialogReset(defaultSpeed.toString())
            )
        }
    }
}