package app.morphe.patches.shared.mapping

import app.reseam.patch.ResourceScope
import app.reseam.patch.patch

enum class ResourceType(val value: String) {
    ANIM("anim"),
    ANIMATOR("animator"),
    ARRAY("array"),
    ATTR("attr"),
    BOOL("bool"),
    COLOR("color"),
    DIMEN("dimen"),
    DRAWABLE("drawable"),
    FONT("font"),
    FRACTION("fraction"),
    ID("id"),
    INTEGER("integer"),
    INTERPOLATOR("interpolator"),
    LAYOUT("layout"),
    MENU("menu"),
    MIPMAP("mipmap"),
    NAVIGATION("navigation"),
    PLURALS("plurals"),
    RAW("raw"),
    STRING("string"),
    STYLE("style"),
    STYLEABLE("styleable"),
    TRANSITION("transition"),
    VALUES("values"),
    XML("xml");

    companion object {
        private val VALUE_MAP: Map<String, ResourceType> = entries.associateBy { it.value }

        fun fromValue(value: String) = VALUE_MAP[value]
            ?: throw IllegalArgumentException("Unknown resource type: $value")
    }
}

private lateinit var runResources: ResourceScope

fun getResourceId(type: ResourceType, name: String): Long =
    runResources.id(type.value, name)?.toLong() ?: -1L

fun hasResourceId(type: ResourceType, name: String) = runResources.exists(type.value, name)

/** Makes this run's resource ids available to targets, which resolve while a dependent patch runs. */
val resourceMappingPatch = patch {
    execute { runResources = resources }
}
