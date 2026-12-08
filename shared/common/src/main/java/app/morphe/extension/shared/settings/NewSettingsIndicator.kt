package app.morphe.extension.shared.settings

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ReplacementSpan
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.TextView
import app.morphe.extension.shared.utils.Logger
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.ui.ListItem
import org.json.JSONObject
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

private const val KNOWN_KEYS = "known_keys"
private const val FIRST_SEEN = "first_seen:"
private const val DOT_COLOR = 0xFF1DA1F2.toInt()
private const val DOT_RADIUS_DP = 5f
private const val DOT_LABEL_GAP_DP = 10f
private const val DOT_END_GAP_DP = 6f
private const val FADE_DELAY_MS = 1_000L
private const val FADE_DURATION_MS = 600L

@Suppress("unused")
object NewSettingsIndicator {
    private class State(
        val pending: MutableMap<String, Long>,
        val pageSettings: Map<String, Set<String>>,
        val dependentSettings: Map<String, Set<String>>,
    ) {
        val titles = WeakHashMap<TextView, Unit>()

        fun unseen(key: String, cutoff: Long) = (pending[key] ?: Long.MIN_VALUE) > cutoff
    }

    private var state: State? = null

    @JvmStatic
    @Export
    fun markRow(bundle: ReseamBundle, row: ListItem, key: String, title: CharSequence?) {
        mark(bundle, row, title, key) { it.dependentSettings[key].orEmpty() }
    }

    @JvmStatic
    @Export
    fun markPage(bundle: ReseamBundle, row: ListItem, page: String, title: CharSequence?) {
        mark(bundle, row, title, null) { it.pageSettings[page].orEmpty() }
    }

    private fun mark(
        bundle: ReseamBundle,
        row: ListItem,
        title: CharSequence?,
        key: String?,
        descendants: (State) -> Set<String>,
    ) {
        val duration = YouTubeSharedSettings.settingsNewIndicatorDays
        if (bundle.name != duration.bundle || title.isNullOrEmpty()) return
        val current = state ?: try {
            discoverRows(row.context, bundle.name).also { state = it }
        } catch (ex: Exception) {
            Logger.printException({ "Could not read settings for the new-setting indicator" }, ex)
            state = State(mutableMapOf(), emptyMap(), emptyMap())
            return
        }
        val days = duration.value.toLong().coerceIn(0, 30)
        if (days == 0L) return
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)
        val children = descendants(current)
        if ((key == null || !current.unseen(key, cutoff)) && children.none { current.unseen(it, cutoff) }) {
            return
        }

        val dot = Dot(row, title, key, children, cutoff, current)
        val text = SpannableStringBuilder(title).append('\u00A0')
        text.setSpan(dot, title.length, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        row.title(text)
        dot.bind()
    }

    /** Compare the installed schema so opening only one page still dates every added row together. */
    private fun discoverRows(context: Context, bundle: String): State {
        val schema = context.assets.open("reseam/$bundle/settings.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        val pages = schema.getJSONArray("pages")
        val parents = buildMap {
            for (i in 0 until pages.length()) {
                val page = pages.getJSONObject(i)
                if (!page.isNull("parent")) put(page.getString("id"), page.getString("parent"))
            }
        }
        val sections = schema.getJSONArray("sections")
        val current = mutableSetOf<String>()
        val enablers = mutableMapOf<String, String>()
        val pageSettings = mutableMapOf<String, MutableSet<String>>()
        for (i in 0 until sections.length()) {
            val section = sections.getJSONObject(i)
            val page = if (section.isNull("page")) "" else section.getString("page")
            val rows = section.getJSONArray("settings")
            for (j in 0 until rows.length()) {
                val setting = rows.getJSONObject(j)
                val key = setting.getString("key")
                current += key
                if (!setting.isNull("enabledBy")) enablers[key] = setting.getString("enabledBy")
                addToAncestors(key, page, parents, pageSettings)
            }
        }
        val dependentSettings = mutableMapOf<String, MutableSet<String>>()
        for ((key, enabler) in enablers) {
            addToAncestors(key, enabler, enablers, dependentSettings)
        }

        val prefs = preferences(context)
        val known = prefs.getStringSet(KNOWN_KEYS, null)
        val editor = prefs.edit().putStringSet(KNOWN_KEYS, known.orEmpty() + current)
        val now = System.currentTimeMillis()
        val pending = mutableMapOf<String, Long>()
        for ((key, value) in prefs.all) {
            if (!key.startsWith(FIRST_SEEN) || value !is Long) continue
            if (now - value >= TimeUnit.DAYS.toMillis(30)) editor.remove(key)
            else pending[key.removePrefix(FIRST_SEEN)] = value
        }
        // An empty history is the baseline, including the first upgrade to a build with this feature.
        if (known != null) {
            for (key in current - known) {
                pending[key] = now
                editor.putLong(FIRST_SEEN + key, now)
            }
        }
        editor.apply()
        return State(pending, pageSettings, dependentSettings)
    }

    private fun addToAncestors(
        key: String,
        first: String,
        parents: Map<String, String>,
        descendants: MutableMap<String, MutableSet<String>>,
    ) {
        val visited = mutableSetOf(key)
        var parent = first
        while (parent.isNotEmpty() && visited.add(parent)) {
            descendants.getOrPut(parent) { mutableSetOf() }.add(key)
            parent = parents[parent].orEmpty()
        }
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences("rvx_new_settings", Context.MODE_PRIVATE)

    private class Dot(
        private val row: ListItem,
        private val title: CharSequence,
        private val key: String?,
        private val descendants: Set<String>,
        private val cutoff: Long,
        private val state: State,
    ) : ReplacementSpan(), View.OnAttachStateChangeListener, ViewTreeObserver.OnPreDrawListener {
        private val density = row.resources.displayMetrics.density
        private val visible = Rect()
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DOT_COLOR }
        private var titleView: TextView? = null
        private var observer: ViewTreeObserver? = null
        private var fading = false

        fun bind() {
            val view = findTitleView(row) ?: return
            titleView = view
            state.titles[view] = Unit
            if (key == null || !state.unseen(key, cutoff)) return
            view.addOnAttachStateChangeListener(this)
            if (view.isAttachedToWindow) onViewAttachedToWindow(view)
        }

        override fun onViewAttachedToWindow(view: View) {
            observer = view.viewTreeObserver.also { it.addOnPreDrawListener(this) }
        }

        override fun onViewDetachedFromWindow(view: View) = stopWatching()

        private fun stopWatching() {
            observer?.takeIf { it.isAlive }?.removeOnPreDrawListener(this)
            observer = null
        }

        override fun onPreDraw(): Boolean {
            val view = titleView ?: return true
            val leaf = key ?: return true
            if (!state.unseen(leaf, cutoff)) {
                stopWatching()
                view.removeOnAttachStateChangeListener(this)
                return true
            }
            if (!view.isShown || view.windowVisibility != View.VISIBLE || !view.getGlobalVisibleRect(visible)) {
                return true
            }

            stopWatching()
            view.removeOnAttachStateChangeListener(this)
            state.pending.remove(leaf)
            preferences(row.context).edit().remove(FIRST_SEEN + leaf).apply()
            if (!hasUnseenDescendant()) {
                fading = true
                ValueAnimator.ofInt(255, 0).apply {
                    startDelay = FADE_DELAY_MS
                    duration = FADE_DURATION_MS
                    addUpdateListener {
                        dotPaint.alpha = it.animatedValue as Int
                        if (dotPaint.alpha == 0) row.title(title) else view.invalidate()
                    }
                    start()
                }
            }
            state.titles.keys.forEach(TextView::invalidate)
            return true
        }

        private fun hasUnseenDescendant() = descendants.any { state.unseen(it, cutoff) }

        // Invalidate the TextView itself so hardware rendering redraws the span's display list.
        private fun findTitleView(view: View): TextView? {
            if (view is TextView) {
                val text = view.text as? Spanned
                return view.takeIf { text != null && text.getSpanStart(this) >= 0 }
            }
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    findTitleView(view.getChildAt(i))?.let { return it }
                }
            }
            return null
        }

        override fun getSize(
            paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?,
        ) = ceil((DOT_LABEL_GAP_DP + 2 * DOT_RADIUS_DP + DOT_END_GAP_DP) * density).toInt()

        override fun draw(
            canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float,
            top: Int, y: Int, bottom: Int, paint: Paint,
        ) {
            if (!fading && (key == null || !state.unseen(key, cutoff)) && !hasUnseenDescendant()) {
                row.post { row.title(title) }
                return
            }
            canvas.drawCircle(
                x + (DOT_LABEL_GAP_DP + DOT_RADIUS_DP) * density,
                y + (paint.ascent() + paint.descent()) / 2,
                DOT_RADIUS_DP * density,
                dotPaint,
            )
        }
    }
}
