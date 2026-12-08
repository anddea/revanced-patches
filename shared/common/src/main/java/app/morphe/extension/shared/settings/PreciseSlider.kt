package app.morphe.extension.shared.settings

import android.graphics.Canvas
import android.graphics.Paint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import app.reseam.runtime.Export
import app.reseam.runtime.ui.SliderView
import app.reseam.runtime.ui.Ui
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@Suppress("unused")
class PreciseSlider private constructor(private val slider: SliderView, ui: Ui, private val controls: Controls) {
    @Export
    interface Controls {
        fun patch_sliderActive(): Int
        fun patch_sliderSteps(): Int
        fun patch_sliderX(position: Int): Float
        fun patch_sliderMove(position: Int, settled: Boolean)
    }

    private val spacing = ui.px(24f).toFloat()
    private val hitRadius = ui.px(16f)
    private val tickHeight = ui.px(6f).toFloat()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ui.colors.primary
        alpha = 150
        strokeWidth = ui.px(1f).toFloat()
    }
    private var holding = false
    private var precise = false
    private var fingerX = 0f
    private var fingerY = 0f
    private var anchor = 0
    private var anchorX = 0f
    private var left = 0f
    private var right = 0f
    private var direction = 1

    private val begin = Runnable {
        if (holding && slider.isEnabled && slider.isAttachedToWindow) {
            anchor = slider.positions[controls.patch_sliderActive()]
            anchorX = controls.patch_sliderX(anchor)
            val start = controls.patch_sliderX(0)
            val end = controls.patch_sliderX(controls.patch_sliderSteps())
            left = minOf(start, end)
            right = maxOf(start, end)
            direction = if (start > end) -1 else 1
            precise = true
            slider.parent?.requestDisallowInterceptTouchEvent(true)
            slider.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            slider.invalidate()
        }
    }

    init {
        slider.setOnTouchListener { _, event -> touch(event) }
        slider.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = Unit
            override fun onViewDetachedFromWindow(view: View) = reset()
        })
    }

    private fun touch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                reset()
                holding = slider.positions.any { abs(controls.patch_sliderX(it) - event.x) <= hitRadius }
                if (holding) {
                    fingerX = event.x
                    fingerY = event.y
                    slider.postDelayed(begin, 1_000L)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (precise) {
                    controls.patch_sliderMove(position(event.x), false)
                    return true
                }
                if (holding && (abs(fingerX - event.x) > 0.5f || abs(fingerY - event.y) > 0.5f)) {
                    fingerX = event.x
                    fingerY = event.y
                    slider.removeCallbacks(begin)
                    slider.postDelayed(begin, 1_000L)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (precise) {
                    val position = if (event.actionMasked == MotionEvent.ACTION_UP) position(event.x)
                        else slider.positions[controls.patch_sliderActive()]
                    reset()
                    controls.patch_sliderMove(position, true)
                    return true
                }
                reset()
            }
        }
        return false
    }

    private fun position(x: Float): Int = anchor + ((x - fingerX) / spacing).roundToInt() * direction

    private fun reset() {
        holding = false
        slider.removeCallbacks(begin)
        if (precise) {
            precise = false
            slider.parent?.requestDisallowInterceptTouchEvent(false)
            slider.invalidate()
        }
    }

    private fun zoomedX(position: Int): Float = anchorX + (position - anchor) * spacing * direction

    private fun draw(canvas: Canvas) {
        if (!precise) return
        val first = ceil((left - anchorX) / spacing).toInt()
        val last = floor((right - anchorX) / spacing).toInt()
        val center = slider.height / 2f
        for (offset in first..last) {
            val position = anchor + offset * direction
            if (position !in 0..controls.patch_sliderSteps()) continue
            val x = zoomedX(position)
            val height = if (position % 2 == 0) tickHeight * 2 else tickHeight
            canvas.drawLine(x, center - height, x, center + height, paint)
        }
    }

    companion object {
        internal fun install(slider: SliderView, ui: Ui) {
            val controls = (slider as View) as? Controls ?: return
            slider.tag = PreciseSlider(slider, ui, controls)
        }

        @JvmStatic
        @Export
        fun mapX(slider: SliderView, position: Int, normal: Float): Float {
            val state = slider.tag as? PreciseSlider ?: return normal
            return if (state.precise) state.zoomedX(position).coerceIn(state.left, state.right) else normal
        }

        @JvmStatic
        @Export
        fun drawTicks(slider: SliderView, canvas: Canvas) {
            (slider.tag as? PreciseSlider)?.draw(canvas)
        }
    }
}
