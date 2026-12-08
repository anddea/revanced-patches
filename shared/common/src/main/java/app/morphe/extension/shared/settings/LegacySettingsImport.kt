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
        if (file == null || !RvxSettingsUi.owns(bundle.name)) return file
        if (file.has("bundle") || file.has("settings")) {
            if (file.optString("bundle") == bundle.name) file.optJSONObject("settings")?.let(::renameKeys)
            return file
        }

        val schema = context.assets.open("reseam/${bundle.name}/settings.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        return JSONObject().put("bundle", bundle.name).put("settings", normalizeValues(schema, file))
    }

    internal fun renameKeys(values: JSONObject) {
        for (key in values.keys().asSequence().toList()) {
            val target = currentKey(key)
            if (target == key) continue
            if (!values.has(target)) values.put(target, values.get(key))
            values.remove(key)
        }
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
            val suffix = key.removePrefix("revanced_")
            val raw = file.opt(key) ?: if (suffix != key) {
                file.opt(LEGACY_PREFIX + suffix) ?: suffix.takeUnless { it in definitions }?.let(file::opt)
            } else null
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
