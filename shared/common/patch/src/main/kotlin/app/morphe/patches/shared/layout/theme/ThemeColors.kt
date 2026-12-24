package app.morphe.patches.shared.layout.theme

import app.reseam.patch.ResourceScope

/** Snapshot app colors before theme aliases redirect them to the new palette. */
fun ResourceScope.resolveThemeColor(color: String): String = resolveColorAliases(color) { name ->
    val value = requireNotNull(getRaw("color", name)) { "Unknown theme color @color/$name" }.toUInt()
    reference(value) ?: "#${value.toString(16).padStart(8, '0')}"
}

internal fun resolveColorAliases(color: String, lookup: (String) -> String): String {
    val visited = mutableSetOf<String>()
    var current = color.trim()
    while (current.startsWith("@color/")) {
        val name = current.removePrefix("@color/")
        require(visited.add(name)) { "Cyclic theme color reference: $current" }
        current = lookup(name)
    }
    return current
}
