package app.morphe.extension.shared.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import java.lang.ref.WeakReference
import android.graphics.Color
import android.view.View
import android.widget.TextView
import app.morphe.extension.shared.utils.BaseThemeUtils
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.Settings
import app.reseam.runtime.ui.Ui
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import org.json.JSONObject

@Suppress("unused")
object RvxSettingsAccent {
    private var dialogFrame = WeakReference<View>(null)
    private var dialogBundle: ReseamBundle? = null

    /** Custom dialogs share the palette only while their host has RVX settings open. */
    @JvmStatic
    fun dialogColor(context: Context, role: String, fallback: Int): Int {
        val frame = dialogFrame.get()?.takeIf { it.isAttachedToWindow } ?: return fallback
        val host = activity(context) ?: return fallback
        if (host !== activity(frame.context)) return fallback
        val bundle = dialogBundle ?: return fallback
        val appTheme = YouTubeSharedSettings.settingsUseAppTheme
        if (bundle.settings.getBoolean(appTheme.key, appTheme.default)) return fallback
        val colors = bundle.ui(context).colors
        return when (role) {
            "background" -> colors.surfaceContainerHigh
            "foreground" -> colors.onSurface
            "input" -> colors.surfaceContainerHighest
            "primary" -> colors.primary
            "onPrimary" -> colors.onPrimary
            "secondary" -> colors.secondaryContainer
            "onSecondary" -> colors.onSecondaryContainer
            "hint" -> colors.onSurfaceVariant
            else -> fallback
        }
    }

    private fun activity(context: Context): Activity? {
        var current = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            val base = current.baseContext
            if (base === current) break
            current = base
        }
        return null
    }

    private val linearSrgb = FloatArray(256) {
        val channel = it / 255f
        if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
    }

    @Export
    interface Refresher {
        @Suppress("FunctionName")
        fun patch_refreshAccent()
    }

    @JvmStatic
    @Export
    fun watch(frame: View, bundle: ReseamBundle, refresher: Refresher) {
        if (!RvxSettingsUi.owns(bundle.name)) return
        val keys = setOf(
            YouTubeSharedSettings.settingsAccentColor.key,
            YouTubeSharedSettings.settingsUseAppTheme.key,
            YouTubeSharedSettings.settingsCardShading.key,
        )
        val refresh = Runnable(refresher::patch_refreshAccent)
        val listener = Settings.OnChangeListener { changed ->
            if (changed == null || changed in keys) {
                frame.removeCallbacks(refresh)
                frame.post(refresh)
            }
        }
        frame.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                dialogFrame = WeakReference(view)
                dialogBundle = bundle
                bundle.settings.addOnChangeListener(listener)
            }

            override fun onViewDetachedFromWindow(view: View) {
                if (dialogFrame.get() === view) {
                    dialogFrame.clear()
                    dialogBundle = null
                }
                frame.removeCallbacks(refresh)
                bundle.settings.removeOnChangeListener(listener)
            }
        })
    }

    @JvmStatic
    @Export
    fun styleHeading(label: TextView, bundle: ReseamBundle, ui: Ui) {
        if (!RvxSettingsUi.owns(bundle.name)) return
        val appTheme = YouTubeSharedSettings.settingsUseAppTheme
        val useAppTheme = bundle.settings.getBoolean(appTheme.key, appTheme.default)
        label.setTextColor(if (useAppTheme) BaseThemeUtils.getAppForegroundColor() else ui.colors.primary)
    }

    @JvmStatic
    @Export
    fun palette(bundle: ReseamBundle, ui: Ui): JSONObject? {
        if (!RvxSettingsUi.owns(bundle.name)) return null
        val accent = YouTubeSharedSettings.settingsAccentColor
        val seed = bundle.settings.getColor(accent.key, accent.default)
        val appTheme = YouTubeSharedSettings.settingsUseAppTheme
        val useAppTheme = bundle.settings.getBoolean(appTheme.key, appTheme.default)
        val shading = YouTubeSharedSettings.settingsCardShading
        val strength = bundle.settings.getNumber(shading.key, shading.default)
            .takeIf { it.isFinite() }?.coerceIn(0.0, 100.0)?.toFloat()?.div(100f) ?: 1f
        val customTheme = seed != accent.default || useAppTheme
        if (!customTheme && strength == 1f) return null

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

            if (customTheme) {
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

                // Keep the stock accents when only the background matching option is enabled.
                if (seed == accent.default) {
                    color("primary", original.primary)
                    color("onPrimary", original.onPrimary)
                    color("primaryContainer", original.primaryContainer)
                    color("onPrimaryContainer", original.onPrimaryContainer)
                    color("secondaryContainer", original.secondaryContainer)
                    color("onSecondaryContainer", original.onSecondaryContainer)
                }

                if (useAppTheme) {
                    val background = BaseThemeUtils.getAppBackgroundColor()
                    val foreground = if (luminance(background) > 0.179f) Color.BLACK else Color.WHITE
                    color("surface", background)
                    color("surfaceContainerLow", mix(background, foreground, 0.04f))
                    color("surfaceContainer", mix(background, foreground, 0.07f))
                    color("surfaceContainerHigh", mix(background, foreground, 0.10f))
                    color("surfaceContainerHighest", mix(background, foreground, 0.13f))
                    color("onSurface", foreground)
                    color("onSurfaceVariant", mix(background, foreground, 0.75f))
                    color("outline", mix(background, foreground, 0.50f))
                    color("outlineVariant", mix(background, foreground, 0.25f))
                }

            } else {
                color("primary", original.primary)
                color("onPrimary", original.onPrimary)
                color("primaryContainer", original.primaryContainer)
                color("onPrimaryContainer", original.onPrimaryContainer)
                color("secondaryContainer", original.secondaryContainer)
                color("onSecondaryContainer", original.onSecondaryContainer)
                color("surface", original.surface)
                color("surfaceContainerLow", original.surfaceContainerLow)
                color("surfaceContainer", original.surfaceContainer)
                color("surfaceContainerHigh", original.surfaceContainerHigh)
                color("surfaceContainerHighest", original.surfaceContainerHighest)
                color("onSurface", original.onSurface)
                color("onSurfaceVariant", original.onSurfaceVariant)
                color("outline", original.outline)
                color("outlineVariant", original.outlineVariant)
            }

            // Change the shared card surface only; inputs and dialogs keep their contrast.
            if (strength != 1f) {
                val background = Color.parseColor(getString("surface"))
                val card = Color.parseColor(getString("surfaceContainer"))
                color("surfaceContainer", mix(background, card, strength))
            }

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
