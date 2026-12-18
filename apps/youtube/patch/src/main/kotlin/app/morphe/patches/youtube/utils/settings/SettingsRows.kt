package app.morphe.patches.youtube.utils.settings

import app.reseam.patch.RunList
import app.reseam.patch.settings.Setting
import app.reseam.patch.settings.SettingsContribution
import app.reseam.patch.settings.SettingsSection
import app.reseam.patch.settings.StoredSettings
import app.reseam.patch.settings.stored

/**
 * The preference markers a patch requests while it runs, such as `"SETTINGS: CHANGE_START_PAGE"`.
 * A patch declares `settings(youtubeSettings) { rows.sections() }`, which reads them after `execute`.
 */
class SettingsRows {
    private val markers = RunList<String>()
    private val copies = RunList<Setting<*>>()

    fun addPreference(markers: Array<String>) = markers.forEach(this.markers::add)

    /** Shows [copy] in place of the declared setting with its key, such as one whose default depends on the app. */
    fun show(copy: Setting<*>) = copies.add(copy)

    fun sections(): List<SettingsContribution> {
        val shown = copies.values.associateBy { it.key }
        return markers.values.distinct()
            .flatMap { YouTubeSettingsLayout.byMarker[it].orEmpty().toList() }
            .map { part ->
                val settings = part.settings.map { shown[it.key] ?: it }
                when (part) {
                    is SettingsSection -> part.copy(settings = settings)
                    is StoredSettings -> stored(*settings.toTypedArray())
                }
            }
    }
}
