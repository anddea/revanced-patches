package app.morphe.extension.shared.settings

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.ui.SliderView
import app.reseam.runtime.ui.Ui
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Suppress("unused")
object RvxSettingsUi {
    internal fun owns(bundle: String) = bundle == YouTubeSharedSettings.settingsNewIndicatorDays.bundle

    @JvmStatic
    @Export
    fun exportFileName(context: Context, bundle: ReseamBundle, defaultName: String): String {
        if (!owns(bundle.name)) return defaultName
        val app = context.applicationInfo.loadLabel(context.packageManager)
        val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(Date())
        return "$app Settings $timestamp.json"
    }

    @JvmStatic
    @Export
    fun centerAbout(card: View, bundle: ReseamBundle, winterLogo: Int) {
        if (!owns(bundle.name) || card !is LinearLayout) return
        val identity = card.getChildAt(0) as? LinearLayout ?: return
        val labels = identity.getChildAt(identity.childCount - 1) as? LinearLayout ?: return
        identity.orientation = LinearLayout.VERTICAL
        identity.gravity = Gravity.CENTER_HORIZONTAL
        identity.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        (identity.getChildAt(0) as? ImageView)?.apply {
            RvxWinterStyle.bindLogo(this, bundle, winterLogo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            (layoutParams as? LinearLayout.LayoutParams)?.apply {
                width = (width * 1.5f + 0.5f).toInt()
                height = (height * 1.5f + 0.5f).toInt()
                marginEnd = 0
                bottomMargin = (8 * card.resources.displayMetrics.density + 0.5f).toInt()
            }
        }
        labels.gravity = Gravity.CENTER_HORIZONTAL
        for (i in 0 until labels.childCount) {
            (labels.getChildAt(i) as? TextView)?.apply {
                gravity = Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
            }
        }
        // The RVX About card always has its social links immediately after the identity block.
        (card.getChildAt(1) as? LinearLayout)?.let { links ->
            links.gravity = Gravity.CENTER_HORIZONTAL
            (links.layoutParams as? LinearLayout.LayoutParams)?.marginStart = 0
            // Leave Reseam's touch target intact and fit the artwork into a 28 dp square.
            val iconSize = (28 * card.resources.displayMetrics.density + 0.5f).toInt()
            for (i in 0 until links.childCount) {
                val icon = links.getChildAt(i) as? ImageView ?: continue
                val padding = ((icon.minimumWidth - iconSize) / 2).coerceAtLeast(0)
                icon.setPadding(padding, padding, padding, padding)
                icon.scaleType = ImageView.ScaleType.FIT_CENTER
            }
        }
    }

    /** Step the currently selected thumb through the slider's existing save and range logic. */
    @JvmStatic
    @Export
    fun addSliderSteps(ui: Ui, bundle: String, content: LinearLayout, slider: SliderView) {
        if (!owns(bundle)) return
        PreciseSlider.install(slider, ui)
        val value = content.getChildAt(content.childCount - 1) as? TextView ?: return
        content.removeView(value)
        content.addView(LinearLayout(content.context).apply {
            gravity = Gravity.CENTER
            addView(ui.button("−") {
                slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null)
            })
            addView(value, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.button("+") {
                slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null)
            })
        })
    }
}
