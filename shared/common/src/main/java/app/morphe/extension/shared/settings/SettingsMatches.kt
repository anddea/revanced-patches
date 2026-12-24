@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")

package app.morphe.extension.shared.settings

import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.morphe.extension.youtube.patches.utils.PatchStatus
import app.morphe.extension.youtube.settings.GeminiSettings
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.extension.youtube.utils.GeminiUtils
import app.reseam.runtime.OpenPage
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.ui.SearchBar
import app.reseam.runtime.ui.Ui
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Future

/** Extend the runtime's results after its own query listener has rebuilt the list. */
internal class SettingsMatches(
    private val bundle: ReseamBundle,
    private val ui: Ui,
    private val results: LinearLayout,
    private val field: EditText,
    private val open: (Any) -> Unit,
) {
    private val schema = bundle.schema
    private data class Target(val title: String, val page: String, val key: String? = null, val summary: String? = null)
    private val pages by lazy {
        schema.pages.map { Target(it.title.resolve(bundle.name).toString(), it.id) }
    }
    private val catalog by lazy {
        pages + schema.sections.flatMap { section ->
            section.settings.mapNotNull { setting ->
                val title = setting.title?.resolve(bundle.name) ?: return@mapNotNull null
                Target(title.toString(), section.page, setting.key, setting.summary?.resolve(bundle.name)?.toString())
            }
        }
    }

    private var resetMessage: (() -> Unit)? = null
    private var generation = 0
    private var request: Future<*>? = null
    private val fallback = Runnable { askGemini() }

    private fun cancel() {
        resetMessage?.invoke()
        resetMessage = null
        generation++
        field.removeCallbacks(fallback)
        request?.cancel(true)
        request = null
    }

    fun attach(search: SearchBar) {
        field.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewDetachedFromWindow(v: View) = cancel()
            override fun onViewAttachedToWindow(v: View) = Unit
        })
        search.onQueryChange { update(it) }
        update(field.text.toString())
    }

    private fun update(query: String) {
        cancel()
        if (query.isBlank()) return
        val words = query.trim().split(Regex("\\s+"))
        val matches = pages.filter { page -> words.all { page.title.contains(it, ignoreCase = true) } }
        // The native empty message is a direct TextView, while matches are item groups.
        val empty = results.getChildAt(results.childCount - 1) as? TextView
        if (matches.isNotEmpty()) {
            empty?.let(results::removeView)
            show(matches)
        } else if (empty != null && PatchStatus.Gemini() && GeminiSettings.geminiSettingsSearch.value &&
            GeminiUtils.parseApiKeys(GeminiSettings.geminiApiKey.value).isNotEmpty()) {
            field.postDelayed(fallback, 700)
        }
    }

    private fun show(targets: List<Target>) {
        val group = ui.itemGroup()
        for (target in targets) {
            val parent = if (target.key == null) schema.page(target.page).parent else target.page
            group.add(ui.listItem(target.title)
                .supporting(schema.path(parent, bundle.name).ifEmpty { null })
                .chevron().onClick {
                    field.clearFocus()
                    open(OpenPage(target.page, 0, "", target.key))
                })
        }
        results.addView(group, 0)
    }

    private fun askGemini() {
        if (!field.isAttachedToWindow || !GeminiSettings.geminiSettingsSearch.value) return
        val keys = GeminiUtils.parseApiKeys(GeminiSettings.geminiApiKey.value)
        if (keys.isEmpty()) return
        val empty = results.getChildAt(results.childCount - 1) as? TextView ?: return
        val original = empty.text
        resetMessage = { empty.text = original }
        val token = generation
        // Send only static localized metadata, never stored values or search history.
        val entries = JSONArray()
        catalog.forEachIndexed { id, target ->
            entries.put(JSONObject().put("id", id).put("title", target.title).put("summary", target.summary))
        }
        val input = JSONObject().put("query", field.text.toString().trim()).put("settings", entries)
        val prompt = "Match the request by meaning. Return only a JSON array of up to 10 relevant integer IDs, best first, or [] if none. $input"
        empty.text = YouTubeSettingsStrings.geminiSettingsSearch + "…"
        request = GeminiUtils.generateJson(prompt, keys, object : GeminiUtils.Callback {
            override fun onSuccess(result: String) {
                if (token != generation) return
                empty.text = original
                val matches = parseIds(result, catalog.size).map(catalog::get)
                if (matches.isEmpty()) return
                results.removeView(empty)
                show(matches)
                results.addView(ui.sectionLabel(YouTubeSettingsStrings.geminiSettingsSearch), 0)
            }

            override fun onFailure(error: String) {
                if (token == generation) empty.text = original
            }
        })
    }

    internal companion object {
        fun parseIds(result: String, size: Int): List<Int> {
            val ids = runCatching { JSONArray(result) }.getOrNull() ?: return emptyList()
            return (0 until ids.length()).asSequence().mapNotNull { ids.opt(it) as? Int }
                .filter { it in 0 until size }.distinct().take(10).toList()
        }
    }
}
