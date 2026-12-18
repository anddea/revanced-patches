package app.morphe.patches.music.general.audiotracks

import app.morphe.extension.music.patches.bindings.ForceOriginalAudioPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.mainactivity.mainActivityFingerprint
import app.morphe.patches.music.utils.patch.PatchList.FORCE_ORIGINAL_AUDIO
import app.morphe.patches.music.utils.playservice.is_8_05_or_greater
import app.morphe.patches.music.utils.playservice.is_9_26_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.audiotracks.audioTracksPatch

private val rows = SettingsRows()

@Suppress("unused")
val audioTracksPatch = audioTracksPatch(
    name = FORCE_ORIGINAL_AUDIO.title,
    block = {
        description(FORCE_ORIGINAL_AUDIO.summary)
        compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

        dependsOn(
            settingsPatch,
            versionCheckPatch,
        )

        settings(musicSettings) { rows.sections() }
    },
    executeBlock = {
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_force_original_audio")

        FORCE_ORIGINAL_AUDIO.markIncluded()
    },
    fixUseLocalizedAudioTrackFlag = { is_8_05_or_greater && !is_9_26_or_greater },
    forcedServerAdaptiveStreaming = { is_9_26_or_greater },
    mainActivityOnCreateFingerprint = mainActivityFingerprint,
    subclassSetEnabled = ForceOriginalAudioPatch.setEnabled,
)
