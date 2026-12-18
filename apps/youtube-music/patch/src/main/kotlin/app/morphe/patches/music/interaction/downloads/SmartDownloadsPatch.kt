package app.morphe.patches.music.interaction.downloads

import app.morphe.extension.music.patches.downloads.bindings.NativeDownloadsBridge
import app.morphe.extension.music.patches.downloads.bindings.SmartDownloads
import app.morphe.extension.music.settings.MiscellaneousSettings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.patch.PatchList.UNLOCK_SMART_DOWNLOADS
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.video.information.videoIdHook
import app.morphe.patches.music.video.information.videoInformationPatch
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.patch

private val rows = SettingsRows()

val unlockSmartDownloadsPatch = patch(UNLOCK_SMART_DOWNLOADS.title) {
    description(UNLOCK_SMART_DOWNLOADS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC.copy(versions = COMPATIBILITY_YOUTUBE_MUSIC.versions - "6.20.51"))
    dependsOn(downloadsPatch, videoInformationPatch)
    settings(musicSettings) { rows.sections() }

    execute {
        if (!is_7_25_or_greater) return@execute

        val resolver = ResolveCommandFingerprint
        val commandType = resolver.parameterTypes.first()
        val defaultCommand = protoDefaultInstance(commandType)
        // The resolver class is package-private in older releases.
        val runner = klass(resolver.owner)
        runner.classDef.addInterface("Lapp/morphe/extension/music/patches/downloads/SmartDownloads\$Runner;")
        runner.addMethod("rvxRequestDownload", "([BLjava/util/Map;)V", AccessFlags.PUBLIC) {
            val command = NativeDownloadsBridge.parseMessage(staticField(defaultCommand), param(0))
            thisObject.call(resolver, command.cast(commandType), param(1))
            returnVoid()
        }
        resolver.before { SmartDownloads.onRunner(thisObject) }
        videoIdHook(SmartDownloads.onSongPlayed)
        rows.show(CategoryType.MISC, MiscellaneousSettings.smartDownloadsListened)
        rows.show(CategoryType.MISC, MiscellaneousSettings.smartDownloadsLimit)
        UNLOCK_SMART_DOWNLOADS.markIncluded()
    }
}
