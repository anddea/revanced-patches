package app.morphe.extension.shared.settings

import app.morphe.extension.music.patches.lyrics.LyricsTestEnv
import app.morphe.extension.youtube.settings.CaptionsSettings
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
          {"key":"revanced_playback_in_feeds","type":"choice"},
          {"key":"revanced_settings_show_slider_summaries","type":"toggle"}
        ]}],"stored":[
          {"key":"revanced_preferred_caption_language","type":"text"}
        ]}
    """)

    @Test
    fun renamedKeysPreserveCurrentValues() {
        val values = JSONObject("""{"morphe_a":true,"revanced_a":false,"morphe_b":"value"}""")
        LegacySettingsImport.renameKeys(values)
        assertFalse(values.getBoolean("revanced_a"))
        assertEquals("value", values.getString("revanced_b"))
        assertEquals(2, values.length())
    }

    @Test
    fun currentBackupRestoresOffAndStoredValues() {
        LyricsTestEnv.bootstrap()
        val settings = Reseam.bundle(BaseAppSettings.showSliderSummaries.bundle).settings
        val transfer = Class.forName("app.reseam.runtime.SettingsExportKt")
        val export = transfer.getDeclaredMethod("export", Settings::class.java).apply { isAccessible = true }
        val import = transfer.getDeclaredMethod("import", Settings::class.java, JSONObject::class.java)
            .apply { isAccessible = true }
        val original = export.invoke(null, settings) as JSONObject
        try {
            FeedSettings.playbackInFeeds.value = "0"
            BaseAppSettings.showSliderSummaries.value = false
            CaptionsSettings.preferredCaptionLanguage.value = "en"
            val backup = JSONObject((export.invoke(null, settings) as JSONObject).toString())
            FeedSettings.playbackInFeeds.value = "2"
            BaseAppSettings.showSliderSummaries.value = true
            CaptionsSettings.preferredCaptionLanguage.value = "off"

            import.invoke(null, settings, backup)

            assertEquals("0", FeedSettings.playbackInFeeds.value)
            assertFalse(BaseAppSettings.showSliderSummaries.value)
            assertEquals("en", CaptionsSettings.preferredCaptionLanguage.value)
        } finally {
            import.invoke(null, settings, original)
        }
    }

    @Test
    fun legacyOffAndStoredValuesSurviveNormalization() {
        val backup = JSONObject(LegacySettingsImport.restoreBraces("""
            "playback_in_feeds": 0,
            "settings_show_slider_summaries": false,
            "preferred_caption_language": "en"
        """))
        val values = LegacySettingsImport.normalizeValues(schema, backup)
        assertEquals("0", values.getString("revanced_playback_in_feeds"))
        assertFalse(values.getBoolean("revanced_settings_show_slider_summaries"))
        assertEquals("en", values.getString("revanced_preferred_caption_language"))
    }

    @Test
    fun fullKeysAndStringValuesSurviveNormalization() {
        val values = LegacySettingsImport.normalizeValues(schema, JSONObject("""
            {"revanced_playback_in_feeds":"0","revanced_settings_show_slider_summaries":"false"}
        """))
        assertEquals("0", values.getString("revanced_playback_in_feeds"))
        assertFalse(values.getBoolean("revanced_settings_show_slider_summaries"))
    }

    @Test
    fun shortenedKeysDoNotStealAnotherSettingsValue() {
        schema.getJSONArray("stored").put(JSONObject("""
            {"key":"playback_in_feeds","type":"text"}
        """))
        val values = LegacySettingsImport.normalizeValues(schema, JSONObject("""
            {"playback_in_feeds":"other","morphe_playback_in_feeds":0}
        """))
        assertEquals("0", values.getString("revanced_playback_in_feeds"))
        assertEquals("other", values.getString("playback_in_feeds"))
    }
}
