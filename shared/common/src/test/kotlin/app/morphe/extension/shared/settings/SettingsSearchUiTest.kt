package app.morphe.extension.shared.settings

import android.app.Activity
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import app.reseam.runtime.Reseam
import app.reseam.runtime.ui.Brand
import app.reseam.runtime.ui.Theme
import app.reseam.runtime.ui.Ui
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.nio.file.Files
import java.time.Duration
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
// Reseam retains the first application context in a Robolectric sandbox.
// Give the settings UI its own sandbox so the mounted search assets belong to that context.
@Config(
    manifest = Config.NONE,
    sdk = [28],
    instrumentedPackages = ["app.morphe.extension.shared.settings"],
)
class SettingsSearchUiTest {
    private lateinit var body: LinearLayout
    private lateinit var page: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var field: EditText
    private lateinit var content: View
    private var nativeQuery = ""

    @Before
    fun setUp() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val name = BaseAppSettings.settingsSearchHistory.bundle
        val schemaText = javaClass.classLoader!!.getResourceAsStream("reseam/$name/settings.json")!!
            .bufferedReader().use { it.readText() }
        val assets = Files.createTempFile("settings-history-assets", ".apk").toFile().apply { deleteOnExit() }
        ZipOutputStream(assets.outputStream()).use {
            it.putNextEntry(ZipEntry("assets/reseam/$name/settings.json"))
            it.write(schemaText.toByteArray())
            it.closeEntry()
            for ((path, text) in mapOf(
                "reseam/runtime/strings/default.json" to """{"clear_search":"Clear search"}""",
                "reseam/$name/strings/SharedSettingsStrings/default.json" to
                    """{"settings_search_history_remove":"Remove","settings_search_history_clear_all":"Clear all"}""",
            )) {
                it.putNextEntry(ZipEntry("assets/$path"))
                it.write(text.toByteArray())
                it.closeEntry()
            }
        }
        android.content.res.AssetManager::class.java.getMethod("addAssetPath", String::class.java)
            .invoke(activity.applicationContext.assets, assets.path)
        Reseam.init(activity)
        val bundle = Reseam.bundle(name)
        BaseAppSettings.settingsSearchHistory.value = true
        BaseAppSettings.settingsSearchEntries.value = ""
        val schema = JSONObject(schemaText)
        val brand = Brand(schema.getJSONObject("brand").put("font", JSONObject.NULL), activity, "")
        val theme = Theme::class.java.getDeclaredConstructor(Brand::class.java, Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }.newInstance(brand, false)
        val ui = Ui(activity, theme)
        val search = ui.searchBar("Search settings")
        field = search.getChildAt(1) as EditText
        search.onQueryChange { nativeQuery = it }
        body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            isFocusableInTouchMode = true
            addView(search)
            addView(LinearLayout(activity)) // The runtime's results container.
            content = View(activity)
            addView(content)
        }
        scroll = ScrollView(activity).apply { addView(body) }
        SettingsSearchUi.install(scroll, bundle, ui)
        page = Class.forName("app.reseam.runtime.ui.PageLayout").getDeclaredConstructor(Ui::class.java)
            .newInstance(ui) as LinearLayout
        page.addView(scroll)
        activity.setContentView(page)
        body.requestFocus()
    }

    private fun tap(view: View) {
        page.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1800, View.MeasureSpec.EXACTLY),
        )
        page.layout(0, 0, 1080, 1800)
        val target = IntArray(2).also(view::getLocationOnScreen)
        val origin = IntArray(2).also(page::getLocationOnScreen)
        val down = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                target[0] + view.width / 2f, target[1] + view.height / 2f, 0)
            event.offsetLocation(-origin[0].toFloat(), -origin[1].toFloat())
            page.dispatchTouchEvent(event)
            event.recycle()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
        }
    }

    private fun submit(query: String) {
        field.setText(query)
        field.onEditorAction(EditorInfo.IME_ACTION_SEARCH)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun submittedQueriesAreBoundedDeduplicatedAndDisabledHistoryIsNotRecorded() {
        repeat(55) { submit("query $it") }
        submit("QUERY 54")
        val history = BaseAppSettings.settingsSearchEntries.value.lines()
        assertEquals(50, history.size)
        assertEquals("QUERY 54", history.first())
        assertEquals(1, history.count { it.equals("query 54", ignoreCase = true) })
        BaseAppSettings.settingsSearchHistory.value = false
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("", BaseAppSettings.settingsSearchEntries.value)
        submit("private search")
        assertEquals("", BaseAppSettings.settingsSearchEntries.value)
        assertEquals("private search", nativeQuery)
    }

    @Test
    fun historySelectionUsesNativeSearchAndBackClearsSearchBeforeLeaving() {
        submit("player")
        field.setText("")
        field.requestFocus()
        shadowOf(Looper.getMainLooper()).idle()
        val history = body.getChildAt(1) as LinearLayout
        val group = history.getChildAt(0) as LinearLayout
        tap(group.getChildAt(0))
        assertEquals("player", nativeQuery)
        assertTrue(SettingsSearchUi.leaveSearch(scroll))
        body.requestFocus()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("", nativeQuery)
        assertEquals(View.VISIBLE, content.visibility)
        assertFalse(SettingsSearchUi.leaveSearch(scroll))
    }

    @Test
    fun nativeNavigationCanClearQueryAndRevealRegularSettings() {
        submit("theme")
        body.requestFocus()
        field.setText("") // Reseam's Open button clears the query before revealing a root row.
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, content.visibility)
        assertEquals(3, body.childCount)
    }

    @Test
    fun clearAllRemovesSavedQueries() {
        submit("player")
        field.setText("")
        field.requestFocus()
        shadowOf(Looper.getMainLooper()).idle()
        val history = body.getChildAt(1) as LinearLayout
        tap(history.getChildAt(1))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("", BaseAppSettings.settingsSearchEntries.value)
        assertEquals(3, body.childCount)
    }

    @Test
    fun tappingRemoveDeletesOnlyThatHistoryEntry() {
        submit("player")
        submit("theme")
        field.setText("")
        field.requestFocus()
        shadowOf(Looper.getMainLooper()).idle()
        val history = body.getChildAt(1) as LinearLayout
        val group = history.getChildAt(0) as ViewGroup
        fun removeButton(view: View): View? {
            if (view.contentDescription == "Remove") return view
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) removeButton(view.getChildAt(i))?.let { return it }
            }
            return null
        }
        tap(requireNotNull(removeButton(group.getChildAt(0))))
        assertEquals("player", BaseAppSettings.settingsSearchEntries.value)
        assertEquals("", nativeQuery)
    }
}
