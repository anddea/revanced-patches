package app.morphe.extension.shared.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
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
                setSpan(ImageSpan(thumbnail, ImageSpan.ALIGN_CENTER), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun launcherIcon(context: Context, value: String): Drawable? {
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
