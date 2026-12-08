package app.morphe.patches.shared.settings

import app.morphe.patches.shared.bundledResource
import app.reseam.patch.PatchRuntime
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** Compiles the winter SVG's solid paths and circles as an Android drawable. */
internal fun PatchRuntime.addWinterLogo(): Int {
    return addSeasonalDrawable("logo_xisr_winter.svg", "rvx_about_xisr_winter")
}

internal fun PatchRuntime.addWinterHat(): Int = addSeasonalDrawable("santa_hat.svg", "rvx_about_santa_hat")

private fun PatchRuntime.addSeasonalDrawable(file: String, name: String): Int {
    val svg = bundledResource("rvx", file)
    val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(svg.inputStream()).documentElement
    val paths = buildString {
        for (index in 0 until root.childNodes.length) {
            val shape = root.childNodes.item(index) as? Element ?: continue
            val data = when (shape.tagName) {
                "path" -> shape.getAttribute("d")
                "circle" -> {
                    val x = shape.getAttribute("cx").toDouble()
                    val y = shape.getAttribute("cy").toDouble()
                    val r = shape.getAttribute("r").toDouble()
                    "M ${x - r},$y A $r,$r 0 0,1 ${x + r},$y A $r,$r 0 0,1 ${x - r},$y Z"
                }
                else -> error("Unsupported winter SVG element: ${shape.tagName}")
            }
            appendLine("""<path android:fillColor="${shape.getAttribute("fill")}" android:pathData="$data"/>""")
        }
    }
    val (_, _, width, height) = root.getAttribute("viewBox").split(' ')
    val drawable = """
        <vector xmlns:android="http://schemas.android.com/apk/res/android"
            android:width="40dp" android:height="40dp"
            android:viewportWidth="$width" android:viewportHeight="$height">
            $paths
        </vector>
    """.trimIndent()
    return resources.addFile("drawable", name, "res/drawable/$name.xml", drawable.encodeToByteArray()).toInt()
}
