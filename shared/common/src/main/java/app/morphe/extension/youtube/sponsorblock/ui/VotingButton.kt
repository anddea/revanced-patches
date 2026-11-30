package app.morphe.extension.youtube.sponsorblock.ui

import app.morphe.extension.youtube.settings.SbSettings
import android.view.View
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.morphe.extension.youtube.sponsorblock.SegmentPlaybackController
import app.morphe.extension.youtube.sponsorblock.SponsorBlockUtils
import app.reseam.runtime.Export

object VotingButton {
    private var instance: PlayerControlButton? = null

    /**
     * injection point
     */
    @Export
    @JvmStatic
    fun initializeButton(controlsView: View) {
        try {
            instance = PlayerControlButton(
                controlsViewGroup = controlsView,
                imageViewButtonId = "revanced_sb_voting_button",
                hasPlaceholder = false,
                buttonVisibility = { isButtonEnabled() },
                onClickListener = { view: View -> onClick(view) }
            )
            instance?.setIcon("revanced_sb_voting")
        } catch (ex: Exception) {
            Logger.printException({ "initializeButton failure" }, ex)
        }
    }

    /**
     * injection point
     */
    @Export
    @JvmStatic
    fun setVisibilityNegatedImmediate() {
        instance?.setVisibilityNegatedImmediate()
    }

    /**
     * injection point
     */
    @Export
    @JvmStatic
    fun setVisibilityImmediate(visible: Boolean) {
        instance?.setVisibilityImmediate(visible)
    }

    /**
     * injection point
     */
    @Export
    @JvmStatic
    fun setVisibility(visible: Boolean, animated: Boolean) {
        instance?.setVisibility(visible, animated)
    }

    private fun isButtonEnabled(): Boolean {
        return SbSettings.sbEnabled.value && SbSettings.sbVotingButton.value
                && SegmentPlaybackController.videoHasSegments()
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        SponsorBlockUtils.onVotingClicked(view.context)
    }

    @JvmStatic
    fun hideControls() {
        instance?.hide()
    }
}
