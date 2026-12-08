package app.morphe.extension.youtube.shared

import app.morphe.extension.youtube.settings.PlayerButtonsSettings
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.view.View
import android.widget.ImageView
import app.morphe.extension.shared.utils.Logger
import app.morphe.extension.shared.utils.ResourceType
import app.morphe.extension.shared.utils.ResourceUtils
import app.morphe.extension.shared.utils.Utils
import app.morphe.extension.youtube.patches.player.PlayerPatch
import app.morphe.extension.youtube.settings.YouTubeActivityHook
import java.lang.ref.WeakReference
import androidx.core.graphics.createBitmap

class PlayerControlButton(
    controlsViewGroup: View,
    imageViewButtonId: String,
    hasPlaceholder: Boolean = true,
    buttonVisibility: PlayerControlButtonVisibility,
    onClickListener: View.OnClickListener,
    onLongClickListener: View.OnLongClickListener? = null,
) {
    fun interface PlayerControlButtonVisibility {
        /**
         * @return If the button should be shown when the player overlay is visible.
         */
        fun shouldBeShown(): Boolean
    }

    private val buttonRef: WeakReference<ImageView?>

    /**
     * Empty view with the same layout size as the button. Used to fill empty space while the
     * fade out animation runs. Without this the chapter titles overlapping the button when fading out.
     */
    private val placeHolderRef: WeakReference<View?>
    private val visibilityCheck: PlayerControlButtonVisibility
    private var isVisible: Boolean
    private var lastTimeSetVisible: Long = 0L
    private val overlayRowRef: WeakReference<ScrollableOverlayButtonsContainer?>
    private val overlaySync = OverlayButtonSync()
    private var followingFullscreen = false

    init {
        val imageView =
            Utils.getChildViewByResourceName<ImageView>(controlsViewGroup, imageViewButtonId)

        prepareButton(imageView, onClickListener, onLongClickListener)

        var tempPlaceholder: View? = null
        if (hasPlaceholder) {
            tempPlaceholder =
                Utils.getChildViewByResourceName(
                    controlsViewGroup,
                    "${imageViewButtonId}_placeholder"
                )
            tempPlaceholder.visibility = View.GONE
        }
        placeHolderRef = WeakReference<View?>(tempPlaceholder)

        visibilityCheck = buttonVisibility
        buttonRef = WeakReference<ImageView?>(imageView)
        isVisible = false
        overlayRowRef = WeakReference(
            generateSequence(imageView.parent as? View) { it.parent as? View }
                .filterIsInstance<ScrollableOverlayButtonsContainer>().firstOrNull()
        )
        if (overlayRowRef.get() != null) {
            imageView.viewTreeObserver.addOnPreDrawListener {
                try {
                    syncWithFullscreen()
                } catch (ex: Exception) {
                    Logger.printException({ "Could not synchronize overlay button" }, ex)
                }
                true
            }
        }

        // Update the visibility after the player type changes.
        // This ensures that button animations are cleared and their states are updated correctly
        // when switching between states like minimized, maximized, or fullscreen, preventing
        // "stuck" animations or incorrect visibility.  Without this fix the issue is most noticeable
        // when maximizing type 3 miniplayer.
        val observer = { type: PlayerType ->
            playerTypeChanged(type)
        }

        imageView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                PlayerType.onChange.addObserver(observer)
            }

            override fun onViewDetachedFromWindow(v: View) {
                PlayerType.onChange.removeObserver(observer)
            }
        })

        if (imageView.isAttachedToWindow) {
            PlayerType.onChange.addObserver(observer)
        }
    }

    fun imageView() = activeButton()

    /**
     * Sets the button icon using YouTube's active thin or bold icon style.
     *
     * @param iconResourceName the drawable name without the optional `_bold` suffix.
     */
    fun setIcon(iconResourceName: String) {
        Utils.verifyOnMainThread()
        val selectedIconResourceName = if (YouTubeActivityHook.USE_BOLD_ICONS) {
            "${iconResourceName}_bold"
        } else {
            iconResourceName
        }
        val imageView = activeButton() ?: return
        imageView.setImageResource(
            ResourceUtils.getIdentifierOrThrow(selectedIconResourceName, ResourceType.DRAWABLE)
        )
        applyIconShadow(imageView)
    }

    fun setVisibilityNegatedImmediate() {
        try {
            Utils.verifyOnMainThread()
            if (syncWithFullscreen()) return
            if (PlayerControlsVisibility.current != PlayerControlsVisibility.PLAYER_CONTROLS_VISIBILITY_HIDDEN) {
                return
            }

            val shouldBeShown = visibilityCheck.shouldBeShown()
            if (!shouldBeShown) return
            val button = activeButton() ?: return
            isVisible = false

            val placeholder = activePlaceholder()

            val animate = button.animate()
            animate.cancel()

            // If the overlay is tapped to display then immediately tapped to dismiss
            // before the fade in animation finishes, then the fade out animation is
            // the time between when the fade in started and now.
            val animationDuration =
                fadeInDuration.toLong().coerceAtMost(System.currentTimeMillis() - lastTimeSetVisible)
            if (animationDuration <= 0) {
                button.visibility = View.GONE
                placeholder?.visibility = View.VISIBLE
                return
            }

            animate.alpha(0f)
                .setDuration(animationDuration)
                .withEndAction {
                    button.visibility = View.GONE
                    placeholder?.visibility = View.VISIBLE
                }
                .start()
        } catch (ex: Exception) {
            Logger.printException({ "setVisibilityNegatedImmediate failure" }, ex)
        }
    }

    fun setVisibilityImmediate(visible: Boolean) {
        if (syncWithFullscreen()) return
        if (visible) {
            // Fix button flickering, by pushing this call to the back of
            // the main thread and letting other layout code run first.
            Utils.runOnMainThread { privateSetVisibility(visible = true, animated = false) }
        } else {
            privateSetVisibility(visible = false, animated = false)
        }
    }

    fun setVisibility(visible: Boolean, animated: Boolean) {
        if (syncWithFullscreen()) return
        // Ignore this call, otherwise with full screen thumbnails the buttons are visible while seeking.
        if (visible && !animated) return

        privateSetVisibility(visible, animated)
    }

    private fun privateSetVisibility(visible: Boolean, animated: Boolean) {
        try {
            if (syncWithFullscreen()) return
            if (isVisible == visible) return

            isVisible = visible

            val button = activeButton() ?: return
            val placeholder = activePlaceholder()
            val shouldBeShown = visibilityCheck.shouldBeShown()

            if (visible) {
                lastTimeSetVisible = System.currentTimeMillis()
            }

            if (visible && shouldBeShown) {
                val animate = button.animate()
                animate.cancel()
                button.visibility = View.VISIBLE

                if (animated) {
                    button.alpha = 0f
                    animate.alpha(1f)
                        .setDuration(fadeInDuration.toLong())
                        .start()
                } else {
                    button.alpha = 1f
                }
                applyIconShadow(button)

                placeholder?.visibility = View.GONE
            } else {
                val animate = button.animate()
                animate.cancel()

                val placeholderVisibility = if (shouldBeShown) View.VISIBLE else View.GONE

                if (animated && button.visibility == View.VISIBLE) {
                    placeholder?.visibility = View.GONE
                    animate.alpha(0f)
                        .setDuration(fadeOutDuration.toLong())
                        .withEndAction {
                            button.visibility = View.GONE
                            placeholder?.visibility = placeholderVisibility
                        }
                        .start()
                } else {
                    button.visibility = View.GONE
                    placeholder?.visibility = placeholderVisibility
                }
            }
        } catch (ex: Exception) {
            Logger.printException({ "privateSetVisibility failure" }, ex)
        }
    }

    /**
     * Synchronizes the button state after the player state changes.
     */
    private fun playerTypeChanged(newType: PlayerType) {
        if (newType != PlayerType.WATCH_WHILE_MINIMIZED && !newType.isMaximizedOrFullscreen()) {
            return
        }

        Utils.runOnMainThread {
            if (syncWithFullscreen()) return@runOnMainThread
            val button = activeButton() ?: return@runOnMainThread

            button.animate().cancel()
            val placeholder = activePlaceholder()

            if (visibilityCheck.shouldBeShown()) {
                if (isVisible) {
                    button.visibility = View.VISIBLE
                    button.alpha = 1f
                    applyIconShadow(button)
                    placeholder?.visibility = View.GONE
                } else {
                    button.visibility = View.GONE
                    placeholder?.visibility = View.VISIBLE
                }
            } else {
                button.visibility = View.GONE
                placeholder?.visibility = View.GONE
            }
        }
    }

    fun hide() {
        if (!isVisible) return

        Utils.verifyOnMainThread()
        buttonRef.get()?.apply {
            animate().cancel()
            visibility = View.GONE
        }

        placeHolderRef.get()?.visibility = View.GONE
        isVisible = false
    }

    private fun prepareButton(
        imageView: ImageView,
        onClickListener: View.OnClickListener,
        onLongClickListener: View.OnLongClickListener?,
    ) {
        imageView.visibility = View.GONE

        val background = imageView.background
        if (background != null) {
            if (PlayerButtonsSettings.hidePlayerControlButtonsBackground.value) {
                imageView.background = null
            } else {
                imageView.background = PlayerPatch.applyControlButtonsBackgroundOpacity(background)
            }
        }
        applyIconShadow(imageView)
        imageView.setOnClickListener(onClickListener)
        if (onLongClickListener != null) {
            imageView.setOnLongClickListener(onLongClickListener)
        }
    }

    // Both player styles share the same scrollable row and animation placeholders.
    private fun activeButton(): ImageView? = buttonRef.get()

    private fun activePlaceholder(): View? = placeHolderRef.get()

    /** Modern controls follow the native fade; legacy controls retain their existing callbacks. */
    private fun syncWithFullscreen(): Boolean {
        val row = overlayRowRef.get() ?: return false
        val container = row.parent as? View ?: return false
        val source = container.findViewById<ImageView>(ResourceUtils.getIdIdentifier("fullscreen_button"))
        if (source == null) {
            followingFullscreen = false
            return false
        }
        val button = activeButton() ?: return false
        overlaySync.updateBackground(button, source)
        if (row.tag != "revanced_modern_overlay") return false

        if (!followingFullscreen) {
            button.animate().cancel()
            followingFullscreen = true
        }
        val enabled = visibilityCheck.shouldBeShown()
        overlaySync.updateVisibility(button, activePlaceholder(), source, enabled)
        isVisible = enabled && source.visibility == View.VISIBLE
        return true
    }

    private class ShadowedIconDrawable(icon: Drawable) : DrawableWrapper(icon) {
        private var shadow: Bitmap? = null

        override fun onBoundsChange(bounds: Rect) {
            super.onBoundsChange(bounds)
            shadow = null
        }

        override fun draw(canvas: Canvas) {
            if (shadow == null) {
                buildShadow()
            }
            shadow?.let {
                val bounds = bounds
                canvas.drawBitmap(it, bounds.left.toFloat(), bounds.top.toFloat(), null)
            }
            super.draw(canvas)
        }

        private fun buildShadow() {
            val icon = drawable ?: return
            val bounds = bounds
            if (bounds.isEmpty) return

            val width = bounds.width()
            val height = bounds.height()

            try {
                val rendered = createBitmap(width, height)
                val iconBounds = Rect(icon.bounds)
                icon.setBounds(0, 0, width, height)
                icon.draw(Canvas(rendered))
                icon.bounds = iconBounds

                val mask = rendered.extractAlpha()
                rendered.recycle()

                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = iconShadowColor
                    maskFilter = BlurMaskFilter(iconShadowBlurRadius.toFloat(), BlurMaskFilter.Blur.NORMAL)
                }

                val blurred = createBitmap(width, height)
                Canvas(blurred).drawBitmap(
                    mask,
                    iconShadowOffsetX.toFloat(),
                    iconShadowOffsetY.toFloat(),
                    paint
                )
                mask.recycle()

                shadow = blurred
            } catch (ex: Exception) {
                Logger.printException({ "Could not build player icon shadow" }, ex)
            }
        }
    }

    companion object {
        private val fadeInDuration: Int = ResourceUtils.getInteger("fade_duration_fast")
        private val fadeOutDuration: Int = ResourceUtils.getInteger("fade_duration_scheduled")

        private val iconShadowOffsetX: Int
        private val iconShadowOffsetY: Int
        private val iconShadowBlurRadius: Int
        private val iconShadowColor: Int

        init {
            var offsetX = 0
            var offsetY = 0
            var blurRadius = 0
            var color = Color.TRANSPARENT
            try {
                offsetX = ResourceUtils.getInteger("shadow_icon_offset_x")
                offsetY = ResourceUtils.getInteger("shadow_icon_offset_y")
                blurRadius = ResourceUtils.getInteger("shadow_icon_size")
                color = Color.argb(ResourceUtils.getInteger("shadow_icon_alpha"), 0, 0, 0)
            } catch (ex: Exception) {
                Logger.printException({ "Could not resolve player icon shadow resources" }, ex)
            }
            iconShadowOffsetX = offsetX
            iconShadowOffsetY = offsetY
            iconShadowBlurRadius = blurRadius
            iconShadowColor = color
        }

        @JvmStatic
        fun applyIconShadow(imageView: ImageView?) {
            if (iconShadowBlurRadius <= 0 || imageView == null) return
            val icon = imageView.drawable
            if (icon != null && icon !is ShadowedIconDrawable) {
                imageView.setImageDrawable(ShadowedIconDrawable(icon))
            }
        }
    }
}
