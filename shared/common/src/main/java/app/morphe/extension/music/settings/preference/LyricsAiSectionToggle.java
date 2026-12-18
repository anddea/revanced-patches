/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.settings.preference;

import app.morphe.extension.music.settings.MusicSettingsStrings;

import android.app.Activity;

import app.morphe.extension.music.patches.lyrics.OpenAIClient;
import app.morphe.extension.music.settings.LyricsSettings;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

/**
 * Turning on AI section labels first asks for the AI endpoint and the prompt, as RVX did. An
 * endpoint that rejects requests fails silently at playback, so the switch stays off until the
 * endpoint answers.
 */
public final class LyricsAiSectionToggle {

    private LyricsAiSectionToggle() {
    }

    @Export
    public static void onChanged(Activity activity, String previous) {
        if (Boolean.parseBoolean(previous) || !LyricsSettings.lyricsUseAiSection.getValue()) return;
        LyricsSettings.lyricsUseAiSection.setValue(false);
        LyricsProviderConfigDialog.compatibleDialog(activity, LyricsSettings.lyricsAiSectionPrompt, null,
                LyricsAiSectionToggle::enableAfterValidation, null).show();
    }

    private static void enableAfterValidation() {
        Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiConfigStatusValidating());
        Utils.runOnBackgroundThread(() -> {
            final boolean valid = OpenAIClient.validateConfig(
                    LyricsSettings.lyricsAiBaseUrl.getValue(),
                    LyricsSettings.lyricsAiApiToken.getValue(),
                    LyricsSettings.lyricsAiModel.getValue());
            Utils.runOnMainThread(() -> {
                if (valid) LyricsSettings.lyricsUseAiSection.setValue(true);
                else Utils.showToastShort(MusicSettingsStrings.INSTANCE.getRevancedMusicLyricsAiPromptToastEndpointInvalid());
            });
        });
    }
}
