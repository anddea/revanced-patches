package app.morphe.extension.shared.settings

import android.graphics.Color
import android.view.View
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.Settings
import app.reseam.runtime.ui.Ui
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import org.json.JSONObject

object RvxSettingsAccent {
    private val linearSrgb = FloatArray(256) {
        val channel = it / 255f
        if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
    }

    @Export
    interface Refresher {
        fun patch_refreshAccent()
    }

    @JvmStatic
    @Export
    fun watch(frame: View, bundle: ReseamBundle, refresher: Refresher) {
        if (!RvxSettingsUi.owns(bundle.name)) return
        val key = YouTubeSharedSettings.settingsAccentColor.key
        val refresh = Runnable(refresher::patch_refreshAccent)
        val listener = Settings.OnChangeListener { changed ->
            if (changed == null || changed == key) {
                frame.removeCallbacks(refresh)
                frame.post(refresh)
            }
        }
        frame.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                bundle.settings.addOnChangeListener(listener)
            }

            override fun onViewDetachedFromWindow(view: View) {
                frame.removeCallbacks(refresh)
                bundle.settings.removeOnChangeListener(listener)
            }
        })
    }

    @JvmStatic
    @Export
    fun palette(bundle: ReseamBundle, ui: Ui): JSONObject? {
        if (!RvxSettingsUi.owns(bundle.name)) return null
        val accent = YouTubeSharedSettings.settingsAccentColor
        val seed = bundle.settings.getColor(accent.key, accent.default)
        if (seed == accent.default) return null

        val dark = ui.theme.dark
        val original = ui.colors
        val neutral = mix(Color.GRAY, seed, 0.13f)
        val secondary = mix(Color.GRAY, seed, 0.40f)
        return JSONObject().apply {
            fun color(role: String, rgb: Int) {
                put(role, String.format(Locale.ROOT, "#%06X", rgb and 0xFFFFFF))
            }

            fun tone(role: String, source: Int, light: Float, night: Float) {
                color(role, atLuminance(source, if (dark) night else light))
            }

            tone("primary", seed, 0.12f, 0.56f)
            color("onPrimary", if (dark) atLuminance(seed, 0.025f) else Color.WHITE)
            tone("primaryContainer", seed, 0.77f, 0.075f)
            tone("onPrimaryContainer", seed, 0.055f, 0.80f)
            tone("secondaryContainer", secondary, 0.69f, 0.075f)
            tone("onSecondaryContainer", secondary, 0.06f, 0.73f)
            tone("surface", neutral, 0.97f, 0.009f)
            tone("surfaceContainerLow", neutral, 0.92f, 0.016f)
            tone("surfaceContainer", neutral, 0.87f, 0.024f)
            tone("surfaceContainerHigh", neutral, 0.83f, 0.033f)
            tone("surfaceContainerHighest", neutral, 0.79f, 0.045f)
            tone("onSurface", neutral, 0.012f, 0.82f)
            tone("onSurfaceVariant", neutral, 0.07f, 0.54f)
            tone("outline", neutral, 0.18f, 0.30f)
            tone("outlineVariant", neutral, 0.54f, 0.075f)
            color("error", original.error)
            color("onError", original.onError)
            color("errorContainer", original.errorContainer)
            color("onErrorContainer", original.onErrorContainer)
            color("scrim", original.scrim)
        }
    }

    /** Mix toward white or black to preserve hue while reaching a contrast-friendly tone. */
    private fun atLuminance(color: Int, target: Float): Int {
        val endpoint = if (luminance(color) < target) Color.WHITE else Color.BLACK
        val lighter = endpoint == Color.WHITE
        var low = 0f
        var high = 1f
        repeat(10) {
            val middle = (low + high) / 2f
            if ((luminance(mix(color, endpoint, middle)) < target) == lighter) {
                low = middle
            } else {
                high = middle
            }
        }
        return mix(color, endpoint, (low + high) / 2f)
    }

    private fun luminance(color: Int) =
        0.2126f * linearSrgb[Color.red(color)] +
            0.7152f * linearSrgb[Color.green(color)] +
            0.0722f * linearSrgb[Color.blue(color)]

    private fun mix(from: Int, to: Int, fraction: Float): Int {
        fun channel(start: Int, end: Int) = (start + (end - start) * fraction).roundToInt()
        return Color.rgb(
            channel(Color.red(from), Color.red(to)),
            channel(Color.green(from), Color.green(to)),
            channel(Color.blue(from), Color.blue(to)),
        )
    }
}
