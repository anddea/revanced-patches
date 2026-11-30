package app.morphe.patches.youtube.misc.debugging

import app.morphe.extension.shared.settings.preference.bindings.LogBufferManager
import app.morphe.extension.youtube.patches.bindings.SavePushNotificationsPatch
import app.morphe.extension.youtube.patches.misc.bindings.DebuggingPatch
import app.morphe.extension.youtube.settings.MiscellaneousSettings
import app.morphe.extension.youtube.settings.preference.bindings.SavedPushNotificationsDialog
import app.morphe.extension.youtube.settings.preference.bindings.WebViewLauncher
import app.morphe.patches.shared.WATCH_NEXT_RESPONSE_PROCESSING_DELAY_STRING
import app.morphe.patches.shared.fieldFromToString
import app.morphe.patches.shared.playbackStartParametersConstructorFingerprint
import app.morphe.patches.shared.playbackStartParametersToStringFingerprint
import app.morphe.patches.youtube.shared.PushNotificationReceivedFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.ENABLE_DEBUG_LOGGING
import app.morphe.patches.youtube.utils.playservice.is_19_16_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.webview.webViewPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.onAction

private val rows = SettingsRows()

@Suppress("unused")
val debuggingPatch = patch(ENABLE_DEBUG_LOGGING.title) {
    description(ENABLE_DEBUG_LOGGING.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        webViewPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        var settingArray = arrayOf(
            "SETTINGS: DEBUGGING"
        )
        onAction(MiscellaneousSettings.debugExportLogsToClipboard) { LogBufferManager.exportToClipboard() }
        onAction(MiscellaneousSettings.debugExportLogsToFile) { LogBufferManager.exportToFile(activity) }
        onAction(MiscellaneousSettings.debugLogsClearBuffer) { LogBufferManager.clearLogBuffer() }
        onAction(MiscellaneousSettings.debugSavedPushNotifications) { SavedPushNotificationsDialog.show(activity) }
        onAction(MiscellaneousSettings.webview) { WebViewLauncher.show(activity) }

        if (is_19_16_or_greater) {
            currentWatchNextResponseFingerprint.before {
                whenTrue(DebuggingPatch.enableWatchNextProcessingDelay()) { returnFalse() }
            }

            val watchNextResponseProcessingDelayField =
                playbackStartParametersToStringFingerprint.fieldFromToString(WATCH_NEXT_RESPONSE_PROCESSING_DELAY_STRING)

            playbackStartParametersConstructorFingerprint.points {
                opcode(Opcode.IPUT)
                field {
                    owner(watchNextResponseProcessingDelayField.owner)
                    name(watchNextResponseProcessingDelayField.name)
                    type(watchNextResponseProcessingDelayField.type)
                }
            }.all.last().after {
                thisObject.set(
                    watchNextResponseProcessingDelayField,
                    DebuggingPatch.getWatchNextProcessingDelay(thisObject.field(watchNextResponseProcessingDelayField)),
                )
            }

            settingArray += "SETTINGS: WATCH_NEXT_PROCESSING_DELAY"
        }

        // region add settings

        rows.addPreference(settingArray)
        ENABLE_DEBUG_LOGGING.markIncluded()

        // endregion

        PushNotificationReceivedFingerprint.before { SavePushNotificationsPatch.savePushNotification(param(1)) }
    }
}
