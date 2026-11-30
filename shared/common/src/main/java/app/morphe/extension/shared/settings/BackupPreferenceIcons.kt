package app.morphe.extension.shared.settings

import app.reseam.runtime.Export
import app.reseam.runtime.ReseamBundle
import app.reseam.runtime.ui.VectorImage
import org.json.JSONArray
import org.json.JSONObject

object BackupPreferenceIcons {
    private const val TRAY =
        "M 3.75 14.75 L 3.75 17.5 C 3.75 19.16 5.09 20.5 6.75 20.5 " +
            "L 17.25 20.5 C 18.91 20.5 20.25 19.16 20.25 17.5 L 20.25 14.75"
    private val export = outline("$TRAY M 12 15 L 12 3.5 M 7.5 8 L 12 3.5 L 16.5 8")
    private val importIcon = outline("$TRAY M 12 3.5 L 12 15 M 7.5 10.5 L 12 15 L 16.5 10.5")
    private val text = outline(
        "M 7 3.5 L 13.6 3.5 C 14 3.5 14.4 3.7 14.7 4 L 18.5 7.8 " +
            "C 18.8 8.1 19 8.5 19 8.9 L 19 18.5 C 19 19.6 18.1 20.5 17 20.5 L 7 20.5 " +
            "C 5.9 20.5 5 19.6 5 18.5 L 5 5.5 C 5 4.4 5.9 3.5 7 3.5 Z " +
            "M 14.25 3.8 L 14.25 7.25 C 14.25 7.8 14.7 8.25 15.25 8.25 L 18.75 8.25 " +
            "M 8.5 12 L 15.5 12 M 8.5 15.5 L 15.5 15.5"
    )

    /** Keep the standard icons when another bundle opens the shared Reseam settings screen. */
    @JvmStatic
    @Export
    fun select(original: VectorImage, bundle: ReseamBundle, action: String): VectorImage {
        if (bundle.name != YouTubeSharedSettings.settingsNewIndicatorDays.bundle) return original
        return when (action) {
            "UPLOAD" -> export
            "DOWNLOAD" -> importIcon
            "CLIPBOARD" -> text
            else -> original
        }
    }

    private fun outline(path: String): VectorImage =
        checkNotNull(VectorImage.read(JSONObject().apply {
            put("width", 24)
            put("height", 24)
            put("paths", JSONArray().put(JSONObject().apply {
                put("data", path)
                put("stroke", JSONObject().apply {
                    put("width", 0.75)
                    put("cap", "round")
                    put("join", "round")
                })
            }))
        }))
}
