package app.morphe.extension.youtube.patches.overlaybutton

import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import android.content.Context
import android.media.AudioManager
import android.view.View
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.reseam.runtime.Export

@Suppress("DEPRECATION", "unused")
object MuteVolumeButton {
    private var instance: PlayerControlButton? = null
    private var audioManager: AudioManager? = null
    private var stream: Int = AudioManager.STREAM_MUSIC

    /**
     * Injection point.
     */
    @JvmStatic
    @Export
    fun initializeButton(controlsView: View) {
        try {
            instance = PlayerControlButton(
                controlsViewGroup = controlsView,
                imageViewButtonId = "revanced_mute_volume_button",
                buttonVisibility = { isButtonEnabled() },
                onClickListener = { view: View -> onClick(view) },
            )
            audioManager =
                controlsView.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager?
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
        instance?.setActivated()
        instance?.setVisibilityImmediate(visible)
    }

    /**
     * injection point
     */
    @JvmStatic
    @Export
    fun setVisibility(visible: Boolean, animated: Boolean) {
        instance?.setActivated()
        instance?.setVisibility(visible, animated)
    }

    private fun isButtonEnabled(): Boolean {
        return FeedVideoActionsSettings.overlayButtonMuteVolume.value
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        if (instance != null && audioManager != null) {
            val unMuted = !audioManager!!.isStreamMute(stream)
            audioManager?.setStreamMute(stream, unMuted)
            instance?.imageView()?.isActivated = unMuted
        }
    }

    private fun PlayerControlButton.setActivated() {
        if (audioManager != null) {
            val muted = audioManager!!.isStreamMute(stream)
            imageView()?.isActivated = muted
        }
    }
}