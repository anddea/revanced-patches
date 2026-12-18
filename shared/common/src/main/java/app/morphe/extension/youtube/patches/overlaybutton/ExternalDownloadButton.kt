package app.morphe.extension.youtube.patches.overlaybutton

import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import android.view.View
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.youtube.patches.utils.PlaylistPatch
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.morphe.extension.youtube.shared.VideoInformation
import app.morphe.extension.youtube.utils.VideoUtils
import app.reseam.runtime.Export

@Suppress("unused")
object ExternalDownloadButton {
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
                imageViewButtonId = "revanced_external_download_button",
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
        return FeedVideoActionsSettings.overlayButtonExternalDownloader.value
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        if (FeedVideoActionsSettings.overlayButtonExternalDownloaderQueueManager.value) {
            PlaylistPatch.prepareDialogBuilder(VideoInformation.getVideoId())
        } else {
            VideoUtils.launchVideoExternalDownloader()
        }
    }

    private fun onLongClick(view: View) {
        VideoUtils.launchLongPressVideoExternalDownloader()
    }
}
