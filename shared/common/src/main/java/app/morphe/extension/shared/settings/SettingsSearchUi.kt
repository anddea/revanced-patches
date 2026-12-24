package app.morphe.extension.shared.settings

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
import app.reseam.runtime.ui.SearchBar
import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.Tokens
import app.reseam.runtime.ui.Ui

@Suppress("unused", "FunctionName")
object SettingsSearchUi {
    private const val MAX_HISTORY_SIZE = 50

    private class Search(val field: EditText) {
        var active = field.text.isNotBlank()
        var history: View? = null
        var content: View? = null
    }
    @JvmStatic
    @Export
    external fun openPage(navigate: Any, page: Any)

    @JvmStatic
    @Export
    fun install(scroll: ScrollView, bundle: ReseamBundle, ui: Ui, navigate: Any) {
        if (!RvxSettingsUi.owns(bundle.name)) return
        val layout = scroll.parent as? ViewGroup
        layout?.children()?.filterIsInstance<app.reseam.runtime.ui.TopBar>()?.firstOrNull()
            ?.children()?.filterIsInstance<android.widget.TextView>()?.firstOrNull()?.let {
                RvxSettingsAccent.styleHeading(it, bundle, ui)
            }
        val body = scroll.getChildAt(0) as? LinearLayout ?: return
        val search = body.children().filterIsInstance<SearchBar>().firstOrNull() ?: return
        val field = search.children().filterIsInstance<EditText>().firstOrNull() ?: return

        val results = body.getChildAt(body.indexOfChild(search) + 1) as? LinearLayout ?: return
        SettingsMatches(bundle, ui, results, field) { openPage(navigate, it) }.attach(search)

        // Use the settings palette for the caret and let Android blink it while the editor has focus.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            field.textCursorDrawable = GradientDrawable().apply {
                setColor(ui.colors.onSurface)
                setSize(ui.px(2f), ui.px(24f))
            }
        }

        field.isCursorVisible = field.hasFocus()
        val state = Search(field)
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
                if (!BaseAppSettings.settingsSearchHistory.value && historyEntries().isNotEmpty()) {
                    BaseAppSettings.settingsSearchEntries.value = ""
                }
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
            // PageLayout dismisses the editor on touch-down outside the search bar.
            // Keep history attached until the row receives touch-up and handles the tap.
            if (focused) {
                state.active = true
                search.removeCallbacks(refreshHistory)
                search.post(refreshHistory)
                scroll.scrollTo(0, 0)
            }
        }
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable) {
                state.active = field.hasFocus() || s.isNotBlank()
                showHistory()
            }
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
        showHistory()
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

    private fun recordSearch(query: String) {
        if (query.isBlank() || !BaseAppSettings.settingsSearchHistory.value) return
        val entries = historyEntries().filterNot { it.equals(query, ignoreCase = true) }
        BaseAppSettings.settingsSearchEntries.value =
            (listOf(query) + entries).take(MAX_HISTORY_SIZE).joinToString("\n")
    }

    private fun historyEntries() = BaseAppSettings.settingsSearchEntries.value.lineSequence()
        .filter(String::isNotBlank).toList()

    private fun ViewGroup.children() = (0 until childCount).asSequence().map(::getChildAt)

    private fun EditText.dismiss() {
        clearFocus()
        context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(windowToken, 0)
    }

}
