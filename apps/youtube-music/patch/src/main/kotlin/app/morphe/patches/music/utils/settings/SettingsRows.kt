package app.morphe.patches.music.utils.settings

import app.reseam.patch.RunList
import app.reseam.patch.settings.Setting
import app.reseam.patch.settings.SettingsContribution
import app.reseam.patch.settings.SettingsSection
import app.reseam.patch.settings.StringRef
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored

/**
 * The settings a patch adds while it runs, by category. A patch declares
 * `settings(musicSettings) { rows.sections() }`, which reads them after `execute`.
 */
internal class SettingsRows {
    private class Row(val category: CategoryType, val title: StringRef?, val setting: Setting<*>)

    private val rows = RunList<Row>()
    private val stored = RunList<Setting<*>>()

    fun add(category: CategoryType, key: String, title: StringRef? = null) {
        val setting = MusicSettingsLayout.byKey[key] ?: error("No setting declared for key $key")
        rows.add(Row(category, title, setting))
    }

    /** Adds [setting] itself, such as a copy of a declared setting whose default depends on the app. */
    fun show(category: CategoryType, setting: Setting<*>, title: StringRef? = null) =
        rows.add(Row(category, title, setting))

    /** Keeps [settings] that a row's dialog changes, without rows of their own. */
    fun store(vararg settings: Setting<*>) = settings.forEach { stored.add(it) }

    fun addSwitchPreference(category: CategoryType, key: String) = add(category, key)

    fun addListPreference(category: CategoryType, key: String) = add(category, key)

    fun addTextPreference(category: CategoryType, key: String) = add(category, key)

    fun sections(): List<SettingsContribution> =
        rows.values
            .groupBy { it.category to it.title }
            .map { (group, rows) ->
                val (category, title) = group
                val page = MusicSettingsPages.of(category)
                section(page, title ?: page.title, *rows.map { it.setting }.toTypedArray())
            } + stored(*stored.values.toTypedArray())
}
