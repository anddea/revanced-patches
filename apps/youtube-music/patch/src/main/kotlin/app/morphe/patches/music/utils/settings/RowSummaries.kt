package app.morphe.patches.music.utils.settings

import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.music.settings.preference.bindings.MusicSettingsRows
import app.reseam.patch.settings.onSummary

/** The rows whose summary RVX picked by their value. */
internal fun summariseRowsLikeRvx() {
    onSummary(BaseAppSettings.defaultAppSettings) {
        returnValue(MusicSettingsRows.defaultAppSettingsSummary())
    }
    onSummary(BaseAppSettings.gmsCoreSettings) { returnValue(MusicSettingsRows.gmsCoreSettingsSummary()) }
    onSummary(BaseAppSettings.enableOpusCodec) {
        returnValue(MusicSettingsRows.enableOpusCodecSummary())
    }
}
