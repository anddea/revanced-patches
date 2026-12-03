/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.extension.youtube.shared

import app.morphe.extension.youtube.settings.FeedVideoActionsSettings
import app.morphe.extension.shared.settings.SettingValues
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import androidx.core.view.isVisible

class ScrollableOverlayButtonsContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : HorizontalScrollView(context, attrs, defStyleAttr) {

    private var touching = false
    private val snapAfterScroll = Runnable {
        if (!touching) snapToButton()
    }

    // Let native flings retain their momentum. Each scroll frame postpones the snap until
    // movement stops, including keyboard and accessibility scrolling.
    private fun scheduleSnap() {
        removeCallbacks(snapAfterScroll)
        if (!touching) postDelayed(snapAfterScroll, 80L)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            touching = true
            removeCallbacks(snapAfterScroll)
        }
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            touching = false
            scheduleSnap()
        }
        return handled
    }

    override fun onScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
        super.onScrollChanged(left, top, oldLeft, oldTop)
        scheduleSnap()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // Rotation and button visibility changes can move the valid boundaries.
        scheduleSnap()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(snapAfterScroll)
        touching = false
        super.onDetachedFromWindow()
    }

    private fun snapToButton() {
        val buttons = getChildAt(0) as? ViewGroup ?: return
        val maxScroll = (buttons.width - (width - paddingLeft - paddingRight)).coerceAtLeast(0)
        val offsets = (0 until buttons.childCount)
            .map { buttons.getChildAt(it) }
            .filter { it.visibility != GONE }
            .map { buttons.left + it.left - paddingLeft }
            .toIntArray()
        val target = OverlayButtonSnap.nearestOffset(scrollX, maxScroll, offsets)
        if (scrollX != target) smoothScrollTo(target, 0)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxButtons = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            SettingValues.intValue(FeedVideoActionsSettings.overlayButtonsMaxLandscape)
        } else {
            SettingValues.intValue(FeedVideoActionsSettings.overlayButtonsMaxPortrait)
        }

        if (maxButtons <= 0) {
            visibility = GONE
            setMeasuredDimension(0, 0)
            return
        }

        visibility = VISIBLE

        super.onMeasure(widthMeasureSpec, heightMeasureSpec)

        val linearLayout = getChildAt(0) as? android.view.ViewGroup ?: return
        var visibleCount = 0
        var maxButtonsWidth = 0

        for (i in 0 until linearLayout.childCount) {
            val child = linearLayout.getChildAt(i)
            if (child.isVisible) {
                visibleCount++
                if (visibleCount <= maxButtons) {
                    maxButtonsWidth += child.measuredWidth
                }
            }
        }

        if (visibleCount > maxButtons) {
            val newWidth = maxButtonsWidth
            val widthSpec = MeasureSpec.makeMeasureSpec(newWidth, MeasureSpec.EXACTLY)
            super.onMeasure(widthSpec, heightMeasureSpec)
        }
    }
}
