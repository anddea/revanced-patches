/*
 * Based on PlayerOverlayButton from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 * 
 * See NOTICE for the GPLv3 Section 7 terms that apply to Morphe contributions.
 * Modified for the scrollable overlay buttons, 2026-12-04.
 */

package app.morphe.extension.youtube.shared

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.widget.ImageView

/** Follows the native control without starting another, potentially later, fade animation. */
internal class OverlayButtonSync {
    private var lastColor: ColorStateList? = null
    private var lastBackground: Drawable? = null

    /**
     * Morphe follows the fullscreen background. Copy its resolved fill into our existing
     * circle instead of copying its drawable: native wrappers can stretch or draw rectangles
     * when moved into our smaller button slots.
     */
    fun updateBackground(button: ImageView, source: ImageView) {
        val background = button.background ?: return // Includes the hide-background setting.
        val color = findFill(source.background) ?: return // Native background may arrive later.
        if (lastBackground === background && lastColor === color) return
        val isolated = background.mutate()
        if (isolated !== background) return
        updateFill(isolated, color)
        lastBackground = isolated
        lastColor = color
    }

    private fun findFill(drawable: Drawable?): ColorStateList? = when (drawable) {
        is GradientDrawable -> drawable.color
        is LayerDrawable -> (0 until drawable.numberOfLayers).firstNotNullOfOrNull { index ->
            if (drawable.getId(index) == android.R.id.mask) null else findFill(drawable.getDrawable(index))
        }
        is DrawableWrapper -> findFill(drawable.drawable)
        else -> null
    }

    private fun updateFill(drawable: Drawable, color: ColorStateList) {
        when (drawable) {
            is GradientDrawable -> drawable.color = color
            is LayerDrawable -> (0 until drawable.numberOfLayers).forEach { index ->
                if (drawable.getId(index) != android.R.id.mask) updateFill(drawable.getDrawable(index), color)
            }
            is DrawableWrapper -> drawable.drawable?.let { updateFill(it, color) }
        }
    }

    fun updateVisibility(button: ImageView, placeholder: View?, source: ImageView, enabled: Boolean) {
        // An INVISIBLE button still occupies its slot. Use the placeholder alone when
        // hidden, otherwise an invisible button plus its placeholder doubles the spacing.
        val visibility = if (enabled && source.visibility == View.VISIBLE) View.VISIBLE else View.GONE
        if (button.visibility != visibility) button.visibility = visibility
        if (button.alpha != source.alpha) button.alpha = source.alpha
        // Keep the row's width when the native control is hidden. Disabled buttons take no slot.
        val placeholderVisibility = if (enabled && visibility != View.VISIBLE) View.VISIBLE else View.GONE
        if (placeholder != null && placeholder.visibility != placeholderVisibility) {
            placeholder.visibility = placeholderVisibility
        }
    }
}
