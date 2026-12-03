package app.morphe.extension.shared.settings

import android.content.Context
import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import org.json.JSONObject

@Suppress("unused")
object LegacySettingsImport {
    /** Old text exports omit the braces around their JSON properties. */
    @JvmStatic
    @Export
    fun restoreBraces(text: String): String {
        val trimmed = text.trim().trimStart('\uFEFF').trimStart()
        return if (trimmed.startsWith('"')) "{$trimmed}" else trimmed
    }

    /** Use Reseam's importer to validate and write the values that the patched app exposes. */
    @JvmStatic
    @Export
    fun normalize(context: Context, bundle: ReseamBundle, file: JSONObject?): JSONObject? {
        if (file == null || !RvxSettingsUi.owns(bundle.name) || file.has("bundle") || file.has("settings")) {
            return file
        }

        val schema = context.assets.open("reseam/${bundle.name}/settings.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        return JSONObject().put("bundle", bundle.name).put("settings", normalizeValues(schema, file))
    }

    internal fun normalizeValues(schema: JSONObject, file: JSONObject): JSONObject {
        val sections = schema.getJSONArray("sections")
        val definitions = mutableMapOf<String, JSONObject>()
        fun collect(rows: org.json.JSONArray) {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                definitions[row.getString("key")] = row
            }
        }
        for (i in 0 until sections.length()) collect(sections.getJSONObject(i).getJSONArray("settings"))
        collect(schema.getJSONArray("stored"))

        val values = JSONObject()
        definitions.forEach { (key, definition) ->
            // Morphe stripped revanced_ first. It stripped morphe_ only when that key was unique.
            val shortened = when {
                key.startsWith("revanced_") -> key.removePrefix("revanced_")
                key.startsWith("morphe_") -> key.removePrefix("morphe_").takeUnless {
                    it in definitions || "revanced_$it" in definitions
                }
                else -> null
            }
            val raw = shortened?.takeIf(file::has)?.let(file::opt) ?: file.opt(key)
            val converted = when (definition.getString("type")) {
                "number" -> when (raw) {
                    is Number -> raw.toDouble()
                    is String -> raw.toDoubleOrNull()
                    else -> null
                }?.takeIf(Double::isFinite)
                "toggle" -> when (raw) {
                    is Boolean -> raw
                    is String -> raw.lowercase().toBooleanStrictOrNull()
                    else -> null
                }
                "choice" -> when (raw) {
                    is String -> raw
                    is Number -> raw.toString()
                    else -> null
                }
                "color", "text" -> raw as? String
                else -> null
            }
            if (converted != null) values.put(key, converted)
        }
        return values
    }
}
