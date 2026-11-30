package app.morphe.extension.shared.settings

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.Settings
import app.reseam.runtime.ui.Ui
import java.util.Calendar
import kotlin.math.sin
import kotlin.random.Random

object RvxWinterStyle {
    fun bindLogo(icon: ImageView, bundle: ReseamBundle, winterLogo: Int) {
        val standardLogo = icon.drawable
        val seasonalLogo = icon.context.getDrawable(winterLogo)
        bind(icon, bundle) { winter ->
            icon.setImageDrawable(if (winter) seasonalLogo else standardLogo)
        }
    }

    @JvmStatic
    @Export
    fun addSnow(page: View, bundle: ReseamBundle, ui: Ui) {
        if (!RvxSettingsUi.owns(bundle.name) || page !is ViewGroup) return
        var snow: Snowfall? = null
        page.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            snow?.layout(0, 0, right - left, bottom - top)
        }
        bind(page, bundle) { winter ->
            if (!page.isAttachedToWindow) return@bind
            val animate = winter && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled())
            if (animate && snow == null) {
                snow = Snowfall(page.context, ui.theme.dark).also {
                    it.layout(0, 0, page.width, page.height)
                    page.overlay.add(it)
                }
            } else if (!animate) {
                snow?.let { page.overlay.remove(it) }
                snow = null
            }
        }
    }

    private fun bind(view: View, bundle: ReseamBundle, applyStyle: (Boolean) -> Unit) {
        val setting = YouTubeSharedSettings.settingsWinterStyle
        fun refresh() {
            val month = Calendar.getInstance().get(Calendar.MONTH)
            val winter = month == Calendar.DECEMBER || month == Calendar.JANUARY
            applyStyle(winter && bundle.settings.getBoolean(setting.key, true))
        }
        val listener = Settings.OnChangeListener { key ->
            if (key == null || key == setting.key) refresh()
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                bundle.settings.addOnChangeListener(listener)
                refresh()
            }

            override fun onViewDetachedFromWindow(view: View) {
                bundle.settings.removeOnChangeListener(listener)
            }
        })
        if (view.isAttachedToWindow) bundle.settings.addOnChangeListener(listener)
        refresh()
    }

    private class Snowfall(context: Context, dark: Boolean) : View(context) {
        private class Flake(val x: Float, val y: Float, val radius: Float, val speed: Float)
        private val density = resources.displayMetrics.density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) Color.WHITE else Color.rgb(66, 104, 132)
            alpha = if (dark) 125 else 90
        }
        private val flakes = List(28) {
            Flake(
                Random.nextFloat(), Random.nextFloat(),
                (1f + Random.nextFloat() * 1.5f) * density,
                (20f + Random.nextFloat() * 30f) * density,
            )
        }
        private val started = SystemClock.uptimeMillis()

        override fun onDraw(canvas: Canvas) {
            if (!isAttachedToWindow || windowVisibility != VISIBLE || height == 0) return
            val elapsed = (SystemClock.uptimeMillis() - started) / 1000f
            for (flake in flakes) {
                val span = height + 2 * flake.radius
                val y = (flake.y * span + elapsed * flake.speed) % span - flake.radius
                val drift = sin(elapsed + flake.y * 6f) * 10f * density
                canvas.drawCircle(flake.x * width + drift, y, flake.radius, paint)
            }
            postInvalidateDelayed(33L)
        }
    }
}
