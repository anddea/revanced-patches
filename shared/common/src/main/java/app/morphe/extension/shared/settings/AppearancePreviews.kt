package app.morphe.extension.shared.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
import app.morphe.extension.music.patches.utils.DrawableColorPatch
import app.morphe.extension.youtube.patches.theme.ThemePatch
import app.reseam.runtime.Export
import app.reseam.runtime.ui.Ui

@Suppress("unused")
object AppearancePreviews {
    @Export
    interface Option {
        fun patch_previewValue(): String
    }

    /** Decorate the existing labels so the native dialog keeps its selection and save callbacks. */
    @JvmStatic
    @Export
    fun labels(
        titles: Array<CharSequence?>,
        options: List<*>,
        key: String,
        ui: Ui,
        music: Boolean,
    ): Array<CharSequence?> {
        if (key != "morphe_custom_branding_icon" && key != "morphe_dark_theme" && key != "morphe_light_theme") {
            return titles
        }
        val context = ui.context
        val size = ui.px(28f)
        return Array(titles.size) { index ->
            val title = titles[index] ?: return@Array null
            val value = (options.getOrNull(index) as? Option)?.patch_previewValue() ?: return@Array title
            val thumbnail = when (key) {
                "morphe_custom_branding_icon" -> launcherIcon(context, value)
                else -> GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setStroke(ui.px(1f), ui.colors.outline)
                    setColor(when {
                        key == "morphe_light_theme" -> ThemePatch.lightThemeColor(context, value)
                        music -> DrawableColorPatch.darkThemeColor(context, value)
                        else -> ThemePatch.darkThemeColor(context, value)
                    })
                }
            } ?: return@Array title
            thumbnail.setBounds(0, 0, size, size)
            SpannableStringBuilder("   ").append(title).apply {
                setSpan(CenteredPreviewSpan(thumbnail), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    /** Align previews with the font, independently of the extra line height they require. */
    private class CenteredPreviewSpan(drawable: Drawable) : ImageSpan(drawable) {
        override fun getSize(
            paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?,
        ): Int {
            val bounds = drawable.bounds
            if (fm != null) {
                paint.getFontMetricsInt(fm)
                val center = (fm.ascent + fm.descent) / 2f
                fm.ascent = minOf(fm.ascent, kotlin.math.floor(center - bounds.height() / 2f).toInt())
                fm.descent = maxOf(fm.descent, kotlin.math.ceil(center + bounds.height() / 2f).toInt())
                fm.top = minOf(fm.top, fm.ascent)
                fm.bottom = maxOf(fm.bottom, fm.descent)
            }
            return bounds.width()
        }

        override fun draw(
            canvas: Canvas, text: CharSequence, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
        ) {
            val metrics = paint.fontMetrics
            val previewTop = y + (metrics.ascent + metrics.descent - drawable.bounds.height()) / 2f
            val saveCount = canvas.save()
            canvas.translate(x, previewTop)
            drawable.draw(canvas)
            canvas.restoreToCount(saveCount)
        }
    }

    internal fun launcherIcon(context: Context, value: String): Drawable? {
        val pkg = context.packageName
        // Every icon has a numbered alias, including icons that are currently disabled.
        val alias = ComponentName(pkg, "$pkg.morphe_${value}_1")
        val activity = try {
            context.packageManager.getActivityInfo(alias, PackageManager.MATCH_DISABLED_COMPONENTS)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        return activity.icon.takeIf { it != 0 }?.let(context::getDrawable)
    }
}
