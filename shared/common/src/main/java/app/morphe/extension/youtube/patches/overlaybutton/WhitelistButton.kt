package app.morphe.extension.youtube.patches.overlaybutton

import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import android.view.View
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.youtube.settings.preference.WhitelistedChannelsDialog
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.morphe.extension.youtube.whitelist.Whitelist
import app.reseam.runtime.Export

@Suppress("unused")
object WhitelistButton {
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
                imageViewButtonId = "revanced_whitelist_button",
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
        return FeedVideoActionsSettings.overlayButtonWhitelist.value
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        Whitelist.showWhitelistDialog(view.context)
    }

    private fun onLongClick(view: View) {
        WhitelistedChannelsDialog.show(view.context)
    }
}