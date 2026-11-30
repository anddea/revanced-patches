package app.morphe.patches.youtube.general.audiotracks

import app.morphe.extension.youtube.patches.bindings.ForceOriginalAudioPatch
import app.morphe.patches.shared.audiotracks.audioTracksPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.youtube.utils.patch.PatchList.FORCE_ORIGINAL_AUDIO
import app.morphe.patches.youtube.utils.playservice.is_20_07_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_26_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings

private val rows = SettingsRows()

@Suppress("unused")
val audioTracksPatch = audioTracksPatch(
    name = FORCE_ORIGINAL_AUDIO.title,
    block = {
        description(FORCE_ORIGINAL_AUDIO.summary)
        compatibleWith(COMPATIBILITY_YOUTUBE)

        dependsOn(
            settingsPatch,
            versionCheckPatch,
        )

        settings(youtubeSettings) { rows.sections() }
    },
    executeBlock = {
        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: GENERAL",
                "SETTINGS: FORCE_ORIGINAL_AUDIO"
            )
        )
        FORCE_ORIGINAL_AUDIO.markIncluded()

        // endregion
    },
    fixUseLocalizedAudioTrackFlag = { is_20_07_or_greater && !is_21_26_or_greater },
    forcedServerAdaptiveStreaming = { is_21_26_or_greater },
    shortsQualityMenuController = true,
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
    subclassSetEnabled = ForceOriginalAudioPatch.setEnabled,
)
