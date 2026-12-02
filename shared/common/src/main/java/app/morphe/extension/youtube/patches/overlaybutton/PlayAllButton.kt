package app.morphe.extension.youtube.patches.overlaybutton

import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import app.morphe.extension.shared.settings.SettingValues
import android.view.View
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.morphe.extension.youtube.utils.VideoUtils
import app.reseam.runtime.Export

@Suppress("unused")
object PlayAllButton {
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
                imageViewButtonId = "revanced_play_all_button",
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
        return FeedVideoActionsSettings.overlayButtonPlayAll.value
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        VideoUtils.openVideo(SettingValues.enumValue(FeedVideoActionsSettings.overlayButtonPlayAllType, app.morphe.extension.youtube.shared.PlaylistIdPrefix::class.java))
    }

    private fun onLongClick(view: View) {
        VideoUtils.openVideo()
    }
}