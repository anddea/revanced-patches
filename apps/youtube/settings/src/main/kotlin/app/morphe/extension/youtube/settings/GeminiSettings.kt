package app.morphe.extension.youtube.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.number
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object GeminiSettings : SettingsGroup(YouTubeSettingsStrings) {
    val overlayButtonGemini by
        toggle(
            default = false,
            key = "revanced_overlay_button_gemini_summarize",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val shortsCustomActionsGemini by
        toggle(default = false, key = "revanced_shorts_custom_actions_gemini")
    val geminiSettingsSearch by
        toggle(
            default = true,
            key = "revanced_settings_search_gemini",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val geminiApiKey by
        text(
            default = "",
            multiline = true,
            key = "revanced_overlay_button_gemini_summarize_api_key",
            showValue = false,
        )
    val geminiModels by
        text(
            default = "gemini-3.8-flash\ngemini-3.6-flash\ngemini-3.5-flash\ngemini-3.5-flash-lite\ngemini-3.1-flash-lite\ngemini-3-flash-preview\ngemini-3.1-pro-preview\ngemini-2.5-flash\ngemini-2.5-flash-lite\ngemini-2.5-pro",
            multiline = true,
            key = "revanced_gemini_models",
            takesEffect = TakesEffect.IMMEDIATELY,
            showValue = false,
        )
    val geminiTranscribeSubtitlesFontSize by
        number(
            default = 16.0,
            key = "revanced_gemini_transcribe_subtitles_font_size",
            slider = Slider(8.0, 48.0, 1.0, "sp"),
        )
    val yandexTranscribeSubtitles by
        toggle(
            default = true,
            key = "revanced_yandex_transcribe_subtitles",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val yandexTranscribeSubtitlesLanguage by
        choice(
            default = "app",
            choices =
                listOf(
                    Choice("app", YouTubeSettingsStrings.languageDefault),
                    Choice("ru", YouTubeSettingsStrings.languageRu),
                    Choice("en", YouTubeSettingsStrings.languageEn),
                    Choice("kk", YouTubeSettingsStrings.languageKk),
                ),
            key = "revanced_yandex_transcribe_subtitles_language",
        )
    val geminiGoogleSearch by
        toggle(
            default = false,
            key = "revanced_gemini_google_search",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val geminiHighlightWords by
        toggle(
            default = true,
            key = "revanced_gemini_highlight_words",
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val overlayButtonGeminiAbout by action(key = "revanced_overlay_button_gemini_about")
}
