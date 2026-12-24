package app.morphe.extension.shared.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import app.morphe.extension.music.patches.utils.DrawableColorPatch
import app.morphe.extension.shared.ui.BrandUi
import app.morphe.extension.youtube.patches.theme.ThemePatch
import app.reseam.runtime.Export

@Suppress("unused")
object AppearancePreviews {
    /** The launcher icon the custom branding option [value] picks. */
    @JvmStatic
    @Export
    fun launcherIcon(context: Context, value: String): Drawable? {
        val pkg = context.packageName
        // Every icon has a numbered alias, including icons that are currently disabled.
        val alias = ComponentName(pkg, "$pkg.revanced_${value}_1")
        val activity = try {
            context.packageManager.getActivityInfo(alias, PackageManager.MATCH_DISABLED_COMPONENTS)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        return activity.icon.takeIf { it != 0 }?.let(context::getDrawable)
    }

    /** A swatch of the color the theme option [value] picks. */
    @JvmStatic
    @Export
    fun themeSwatch(context: Context, value: String, light: Boolean, music: Boolean): Drawable {
        val ui = BrandUi.of(context)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke(ui.px(1f), ui.colors.outline)
            setColor(when {
                light -> ThemePatch.lightThemeColor(context, value)
                music -> DrawableColorPatch.darkThemeColor(context, value)
                else -> ThemePatch.darkThemeColor(context, value)
            })
        }
    }
}
