package app.morphe.extension.youtube.patches.overlaybutton

import app.morphe.extension.youtube.settings.PlayerButtonsSettings
import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import android.graphics.ColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.View
import android.widget.ImageView
import androidx.core.graphics.toColorInt
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.shared.utils.Utils.showToastShort
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.extension.youtube.shared.PlayerControlButton
import app.morphe.extension.youtube.shared.RootView.isAdProgressTextVisible
import app.reseam.runtime.Export

@Suppress("unused")
object AlwaysRepeatButton {
    private val alwaysRepeat = PlayerButtonsSettings.alwaysRepeat
    private val alwaysRepeatPause = PlayerButtonsSettings.alwaysRepeatPause
    private val cf: ColorFilter =
        PorterDuffColorFilter("#fffffc79".toColorInt(), PorterDuff.Mode.SRC_ATOP)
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
                imageViewButtonId = "revanced_always_repeat_button",
                buttonVisibility = { isButtonEnabled() },
                onClickListener = { view: View -> onClick(view) },
                onLongClickListener = { view: View ->
                    onLongClick(view)
                    true
                }
            )
            instance?.changeSelected(selected = alwaysRepeat.value)
            instance?.setColorFilter(selected = alwaysRepeatPause.value)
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
        return FeedVideoActionsSettings.overlayButtonAlwaysRepeat.value
                && !isAdProgressTextVisible()
    }

    private fun onClick(view: View) {
        instance?.changeSelected(!view.isSelected)
    }

    private fun onLongClick(view: View) {
        instance?.changeColorFilter()
    }

    private fun PlayerControlButton.changeColorFilter() {
        val imageView: ImageView? = imageView()
        if (imageView == null) return

        imageView.isSelected = true
        alwaysRepeat.value = true

        val newValue: Boolean = !alwaysRepeatPause.value
        alwaysRepeatPause.value = newValue
        setColorFilter(imageView, newValue)
    }

    private fun PlayerControlButton.changeSelected(selected: Boolean) {
        val imageView: ImageView? = imageView()
        if (imageView == null) return

        if (imageView.colorFilter === cf) {
            showToastShort(YouTubeSettingsStrings.revancedOverlayButtonNotAllowedWarning)
            return
        }

        imageView.isSelected = selected
        alwaysRepeat.value = selected
    }

    private fun PlayerControlButton.setColorFilter(
        imageView: ImageView? = imageView(),
        selected: Boolean
    ) {
        if (selected) imageView?.colorFilter = cf
        else imageView?.clearColorFilter()
    }


    @JvmStatic
    fun toggleRepeat() {
        if (alwaysRepeatPause.value) {
            showToastShort(YouTubeSettingsStrings.revancedOverlayButtonNotAllowedWarning)
            return
        }
        alwaysRepeat.value = !alwaysRepeat.value
        instance?.imageView()?.let(::updateRepeatState)
    }

    @JvmStatic
    fun toggleRepeatPause() {
        alwaysRepeat.value = true
        alwaysRepeatPause.value = !alwaysRepeatPause.value
        instance?.imageView()?.let(::updateRepeatState)
    }

    @JvmStatic
    fun updateRepeatState(view: ImageView) {
        view.isSelected = alwaysRepeat.value
        view.colorFilter = if (alwaysRepeatPause.value) cf else null
    }

    @JvmStatic
    fun activatedTint(view: View): Int? {
        val attr = app.morphe.extension.shared.utils.ResourceUtils.getAttrIdentifier("ytCallToAction")
        val value = android.util.TypedValue()
        if (attr == 0 || !view.context.theme.resolveAttribute(attr, value, true)) return null
        return if (value.type in android.util.TypedValue.TYPE_FIRST_COLOR_INT..android.util.TypedValue.TYPE_LAST_COLOR_INT) value.data else null
    }
}