package app.morphe.extension.shared.settings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.Settings
import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.Tokens
import app.reseam.runtime.ui.Ui
import org.json.JSONObject

@Suppress("unused", "FunctionName")
object SettingsSearchUi {
    @Export
    interface Navigator {
        fun patch_openPage(page: String)
    }

    private const val MAX_HISTORY_SIZE = 50

    private class Search(val field: EditText, val ui: Ui) {
        var active = false
        var history: View? = null
        var content: View? = null
    }
    private data class Destination(val bundle: String, val page: String, val key: String, val color: Int)
    private var destination: Destination? = null

    @JvmStatic
    @Export
    fun install(search: LinearLayout, bundle: ReseamBundle, ui: Ui) {
        if (!RvxSettingsUi.owns(bundle.name)) return
        val field = search.children().filterIsInstance<EditText>().firstOrNull() ?: return

        // Use the settings palette for the caret and let Android blink it while the editor has focus.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            field.textCursorDrawable = GradientDrawable().apply {
                setColor(ui.colors.onSurface)
                setSize(ui.px(2f), ui.px(24f))
            }
        }

        field.isCursorVisible = field.hasFocus()
        val state = Search(field, ui)
        search.tag = state
        if (!BaseAppSettings.settingsSearchHistory.value) BaseAppSettings.settingsSearchEntries.value = ""

        fun showHistory() {
            val parent = search.parent as? LinearLayout ?: return

            // Reseam appends the regular settings content after the search bar and results.
            val content = state.content ?: parent.getChildAt(parent.childCount - 1).also { state.content = it }
            val blank = field.text.isBlank()
            content.visibility = if (!state.active && blank) View.VISIBLE else View.GONE
            state.history?.let(parent::removeView)
            state.history = null
            if (!state.active || !blank || !BaseAppSettings.settingsSearchHistory.value) return
            val entries = historyEntries()
            if (entries.isEmpty()) return

            state.history = LinearLayout(ui.context).apply {
                orientation = LinearLayout.VERTICAL
                addView(ui.itemGroup().apply {
                    entries.forEach { query ->
                        val remove = ui.iconButton(
                            Icons.CLOSE,
                            ui.colors.onSurfaceVariant,
                            SharedSettingsStrings.settingsSearchHistoryRemove,
                        ) {
                            BaseAppSettings.settingsSearchEntries.value = historyEntries()
                                .filterNot { it == query }.joinToString("\n")
                            showHistory()
                        }
                        val row = ui.listItem(query).trailing(remove).apply {
                            // Count the inset inside the touch target toward the row's end padding.
                            val iconInset = ui.px((Tokens.TOUCH_TARGET - Tokens.ICON_MD) / 2f)
                            setPaddingRelative(
                                paddingStart, paddingTop, (paddingStart - iconInset).coerceAtLeast(0), paddingBottom,
                            )
                        }
                        add(row.onClick {
                            recordSearch(query)
                            field.setText(query)
                            field.setSelection(field.length())
                            field.dismiss()
                        })
                    }
                })
                addView(ui.button(SharedSettingsStrings.settingsSearchHistoryClearAll) {
                    BaseAppSettings.settingsSearchEntries.value = ""
                    showHistory()
                })
                parent.addView(this, parent.indexOfChild(search) + 1)
            }
        }

        // A backup can change history while this page is already open.
        val refreshHistory = Runnable { showHistory() }
        val listener = Settings.OnChangeListener { key ->
            if (key == null || key == BaseAppSettings.settingsSearchHistory.key ||
                key == BaseAppSettings.settingsSearchEntries.key) {
                search.removeCallbacks(refreshHistory)
                search.post(refreshHistory)
            }
        }
        search.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                bundle.settings.addOnChangeListener(listener)
            }

            override fun onViewDetachedFromWindow(view: View) {
                search.removeCallbacks(refreshHistory)
                bundle.settings.removeOnChangeListener(listener)
            }
        })
        if (search.isAttachedToWindow) bundle.settings.addOnChangeListener(listener)

        // Reseam clears focus on touch-down outside the box, including taps on history.
        field.setOnFocusChangeListener { _, focused ->
            field.isCursorVisible = focused
            if (focused && !state.active) {
                state.active = true
                showHistory()
                (search.parent?.parent as? ScrollView)?.scrollTo(0, 0)
            }
        }
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable) = showHistory()
        })
        field.setOnEditorActionListener { _, action, event ->
            val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER || event?.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
            if (action != EditorInfo.IME_ACTION_SEARCH && !enter) return@setOnEditorActionListener false
            if (event == null || event.action == KeyEvent.ACTION_UP) {
                val query = field.text.toString().lineSequence().joinToString(" ").trim()
                recordSearch(query)
                field.dismiss()
            }
            true
        }
    }

    /** Back leaves search mode before the panel navigates away from the current page. */
    @JvmStatic
    @Export
    fun leaveSearch(scroll: ScrollView): Boolean {
        val body = scroll.getChildAt(0) as? LinearLayout ?: return false
        val state = body.children().firstNotNullOfOrNull { it.tag as? Search } ?: return false
        if (!state.active) return false
        state.active = false
        state.field.dismiss()
        state.field.setText("")
        scroll.scrollTo(0, 0)
        return true
    }

    @JvmStatic
    @Export
    fun tagRow(row: ListItem, key: String) {
        row.tag = key
    }

    @JvmStatic
    @Export
    fun bindResults(results: LinearLayout, bundle: ReseamBundle) {
        if (!RvxSettingsUi.owns(bundle.name)) return
        val parent = results.parent as? LinearLayout ?: return
        val search = parent.children().firstOrNull { it.tag is Search } ?: return
        val state = search.tag as Search
        val navigator = search as? Navigator ?: return
        val pages by lazy { pageByKey(search, bundle.name) }
        results.rows().forEach { row ->
            val key = row.tag as? String ?: return@forEach
            row.setOnLongClickListener {
                val page = pages[key] ?: return@setOnLongClickListener false
                state.field.dismiss()
                // The native navigation callback constructs the destination synchronously.
                destination = Destination(bundle.name, page, key, state.ui.colors.primary)
                try {
                    navigator.patch_openPage(page)
                } finally {
                    destination = null
                }
                true
            }
        }
    }

    /** Scroll once the destination has been added and measured by the settings panel. */
    @JvmStatic
    @Export
    fun reveal(scroll: ScrollView, bundle: ReseamBundle, page: String) {
        val target = destination?.takeIf { it.bundle == bundle.name && it.page == page } ?: return
        val row = scroll.rows().firstOrNull { it.tag == target.key } ?: return
        scroll.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) {
                scroll.removeOnLayoutChangeListener(this)
                val rect = Rect(0, 0, row.width, row.height)
                scroll.offsetDescendantRectToMyCoords(row, rect)
                scroll.scrollTo(0, (rect.centerY() - scroll.height / 2).coerceAtLeast(0))
                row.highlight(target.color)
            }
        })
    }

    private fun recordSearch(query: String) {
        if (query.isBlank() || !BaseAppSettings.settingsSearchHistory.value) return
        val entries = historyEntries().filterNot { it.equals(query, ignoreCase = true) }
        BaseAppSettings.settingsSearchEntries.value =
            (listOf(query) + entries).take(MAX_HISTORY_SIZE).joinToString("\n")
    }

    private fun historyEntries() = BaseAppSettings.settingsSearchEntries.value.lineSequence()
        .filter(String::isNotBlank).toList()

    private fun ViewGroup.children() = (0 until childCount).asSequence().map(::getChildAt)

    private fun ViewGroup.rows(): Sequence<ListItem> = children().flatMap {
        when (it) {
            is ListItem -> sequenceOf(it)
            is ViewGroup -> it.rows()
            else -> emptySequence()
        }
    }

    private fun EditText.dismiss() {
        clearFocus()
        context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(windowToken, 0)
    }

    private fun pageByKey(view: View, bundle: String): Map<String, String> {
        val sections = view.context.assets.open("reseam/$bundle/settings.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONArray("sections") }
        return buildMap {
            for (i in 0 until sections.length()) {
                val section = sections.getJSONObject(i)
                val page = if (section.isNull("page")) "" else section.getString("page")
                val settings = section.getJSONArray("settings")
                // Reseam moves duplicate results to their last matching section.
                for (j in 0 until settings.length()) put(settings.getJSONObject(j).getString("key"), page)
            }
        }
    }

    private fun View.highlight(color: Int) {
        val highlight = GradientDrawable().apply {
            setColor(color)
            cornerRadius = 12 * resources.displayMetrics.density
            alpha = 95
            setBounds(0, 0, width, height)
        }
        overlay.add(highlight)
        ValueAnimator.ofInt(95, 0).apply {
            startDelay = 300
            duration = 1000
            addUpdateListener { highlight.alpha = it.animatedValue as Int }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    overlay.remove(highlight)
                }
            })
            start()
        }
    }
}
