package app.morphe.extension.shared.settings

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv
import app.morphe.extension.youtube.settings.FeedSettings
import app.reseam.runtime.Reseam
import app.reseam.runtime.Settings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SettingsImportTest {
    private val schema = JSONObject("""
        {"sections":[{"settings":[
          {"key":"morphe_playback_in_feeds","type":"choice"},
          {"key":"revanced_settings_search_history","type":"toggle"}
        ]}],"stored":[
          {"key":"revanced_settings_search_entries","type":"text"}
        ]}
    """)

    @Test
    fun currentBackupRestoresOffAndDisabledHistory() {
        LyricsTestEnv.bootstrap()
        val settings = Reseam.bundle(BaseAppSettings.settingsSearchHistory.bundle).settings
        val transfer = Class.forName("app.reseam.runtime.SettingsExportKt")
        val export = transfer.getDeclaredMethod("export", Settings::class.java).apply { isAccessible = true }
        val import = transfer.getDeclaredMethod("import", Settings::class.java, JSONObject::class.java)
            .apply { isAccessible = true }
        val original = export.invoke(null, settings) as JSONObject
        try {
            FeedSettings.playbackInFeeds.value = "0"
            BaseAppSettings.settingsSearchHistory.value = false
            BaseAppSettings.settingsSearchEntries.value = "player\nfeed"
            val backup = JSONObject((export.invoke(null, settings) as JSONObject).toString())
            FeedSettings.playbackInFeeds.value = "2"
            BaseAppSettings.settingsSearchHistory.value = true
            BaseAppSettings.settingsSearchEntries.value = "other"

            import.invoke(null, settings, backup)

            assertEquals("0", FeedSettings.playbackInFeeds.value)
            assertFalse(BaseAppSettings.settingsSearchHistory.value)
            assertEquals("player\nfeed", BaseAppSettings.settingsSearchEntries.value)
        } finally {
            import.invoke(null, settings, original)
        }
    }

    @Test
    fun legacyOffAndDisabledHistorySurviveNormalization() {
        val backup = JSONObject(LegacySettingsImport.restoreBraces("""
            "playback_in_feeds": 0,
            "settings_search_history": false,
            "settings_search_entries": "player\nfeed"
        """))
        val values = LegacySettingsImport.normalizeValues(schema, backup)
        assertEquals("0", values.getString("morphe_playback_in_feeds"))
        assertFalse(values.getBoolean("revanced_settings_search_history"))
        assertEquals("player\nfeed", values.getString("revanced_settings_search_entries"))
    }

    @Test
    fun fullKeysAndStringValuesSurviveNormalization() {
        val values = LegacySettingsImport.normalizeValues(schema, JSONObject("""
            {"morphe_playback_in_feeds":"0","revanced_settings_search_history":"false"}
        """))
        assertEquals("0", values.getString("morphe_playback_in_feeds"))
        assertFalse(values.getBoolean("revanced_settings_search_history"))
    }

    @Test
    fun shortenedKeysDoNotStealAnotherSettingsValue() {
        schema.getJSONArray("stored").put(JSONObject("""
            {"key":"playback_in_feeds","type":"text"}
        """))
        val values = LegacySettingsImport.normalizeValues(schema, JSONObject("""
            {"playback_in_feeds":"other","morphe_playback_in_feeds":0}
        """))
        assertEquals("0", values.getString("morphe_playback_in_feeds"))
        assertEquals("other", values.getString("playback_in_feeds"))
    }
}
