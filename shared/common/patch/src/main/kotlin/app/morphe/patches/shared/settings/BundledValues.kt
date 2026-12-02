package app.morphe.patches.shared.settings

import app.morphe.patches.shared.childElements
import app.morphe.patches.shared.bundledResourceOrNull
import app.reseam.patch.PatchRuntime
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Adds the strings, dimensions, colors, styles and string arrays of a resource values XML that the
 * patch jar ships, with the text aapt would compile. Strings go to the configuration [qualifiers] names.
 */
fun PatchRuntime.addValues(xml: InputStream, qualifiers: String = "") {
    val root = xml.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it) }.documentElement
    root.childElements().forEach { element ->
        val name = element.getAttribute("name")
        when {
            element.tagName == "string" -> resources.add("string", name, compiledString(element.textContent), qualifiers)
            element.tagName == "dimen" || element.tagName == "item" && element.getAttribute("type") == "dimen" ->
                resources.addDimen(name, element.textContent.trim())

            element.tagName == "color" -> resources.addColor(name, element.textContent.trim())

            element.tagName == "style" -> resources.style(name, element.getAttribute("parent").ifEmpty { null }) {
                element.childElements().forEach { this[it.getAttribute("name")] = it.textContent.trim() }
            }

            element.tagName == "string-array" -> {
                val items = element.childElements().map { compiledString(it.textContent) }
                // References read as attribute values do; anything else stays literal text.
                if (items.any { it.startsWith("@") }) resources.setArray(name, items) else resources.setStringArray(name, items)
            }

            else -> error("<${element.tagName} name=\"$name\">: only strings, dimensions, colors, styles and string arrays can be added")
        }
    }
}

/**
 * The string rules of the resource compiler the strings were written for: text kept as written,
 * whitespace and inner quotes included, a fully quoted string unquoted, and only `\n`, `\t`, `\"`,
 * `\'`, `\\`, `\@`, `\?` and `\uXXXX` read as escapes.
 */
internal fun compiledString(text: String): String {
    val unquoted = if (text.length >= 2 && text.startsWith('"') && text.endsWith('"')) text.substring(1, text.length - 1) else text
    return buildString {
        var index = 0
        while (index < unquoted.length) {
            val char = unquoted[index++]
            if (char != '\\' || index == unquoted.length) {
                append(char)
                continue
            }
            when (val escaped = unquoted[index]) {
                'n' -> append('\n')
                't' -> append('\t')
                '"', '\'', '\\', '@', '?' -> append(escaped)
                'u' -> append(unquoted.substring(index + 1, index + 5).toInt(16).toChar()).also { index += 4 }
                else -> {
                    append(char)
                    continue
                }
            }
            index++
        }
    }
}

/** Adds the bundled `<sourceDirectory>/translations/<language>/strings.xml` of each language to its configuration. */
fun PatchRuntime.addTranslations(sourceDirectory: String, languages: Set<String>) {
    languages.forEach { language ->
        bundledResourceOrNull("$sourceDirectory/translations", "$language/strings.xml")?.let { strings ->
            addValues(strings.inputStream(), "$language-v21")
        }
    }
}
