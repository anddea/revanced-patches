/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1881
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.music.interaction.downloads

import app.morphe.extension.music.patches.downloads.bindings.LocalDownloadManager
import app.morphe.extension.music.patches.downloads.bindings.NativeDownloads
import app.morphe.extension.music.patches.downloads.bindings.NativeDownloadsBridge
import app.morphe.extension.music.patches.downloads.bindings.NativePlaylistStore
import app.morphe.extension.music.patches.flyout.bindings.FlyoutPatch
import app.morphe.patches.music.actionbar.components.actionBarComponentsPatch
import app.morphe.patches.music.flyoutmenu.components.flyoutMenuComponentsPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.patch.PatchList.DOWNLOADS
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.misc.media.MediaSessionSetMetadataFingerprintMatch0
import app.morphe.patches.shared.misc.media.hookMediaSessionArgument
import app.morphe.patches.shared.misc.request.authHeadersPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.textcomponent.hookSpannableStringResult
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.ref
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.regB
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.Instruction

private const val EXTENSION_PROTOCOL_BUFFER_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/flyout/FlyoutPatch$ProtocolBufferFieldInterface;"

private const val DOWNLOADS_PATH = "Lapp/morphe/extension/music/patches/downloads"
private const val NATIVE_COMMAND = $$"$$DOWNLOADS_PATH/NativeDownloads$Command;"
private const val PLAYLIST_DATABASE = $$"$$DOWNLOADS_PATH/NativePlaylistStore$Database;"
private const val FUTURE = "Ljava/util/concurrent/Future;"
private const val NATIVE_FUTURE = "Lcom/google/common/util/concurrent/ListenableFuture;"

private val NARROW_LITERALS = setOf(Opcode.CONST_4, Opcode.CONST_16, Opcode.CONST, Opcode.CONST_HIGH16)

private fun Method.hasString(value: String) = indexOfFirstString(value) != null

/** Whether the fourth argument of the call at [callIndex] is the literal zero. */
private fun List<Instruction>.hasZeroDiscriminator(callIndex: Int): Boolean {
    val register = this[callIndex].invokeRegisters?.takeIf { it.size == 4 }?.get(3) ?: return false
    for (index in callIndex - 1 downTo 0) {
        val producer = this[index]
        if (producer.invokeRegisters != null || producer.regB != null || producer.regA != register) continue
        return producer.opcode in NARROW_LITERALS && producer.literal == 0L
    }
    return false
}

private val rows = SettingsRows()

@Suppress("unused")
val downloadsPatch = patch(DOWNLOADS.title) {
    description(DOWNLOADS.summary)
    dependsOn(
        nativeDownloadsPatch,
        actionBarComponentsPatch,
        authHeadersPatch,
        lithoFilterPatch,
        textComponentPatch,
        fixProtoLibraryPatch,
        flyoutMenuComponentsPatch,
        settingsPatch,
        sharedExtensionPatch,        morpheOrderPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    settings(musicSettings) { rows.sections() }

    execute {
        resources.copyResources("downloads", "drawable", "revanced_music_downloaded_mark.xml")
        listOf(
            "revanced_music_in_app_downloads",
            "revanced_music_native_downloads",
            "revanced_music_downloads_mark",
        ).forEach { rows.addSwitchPreference(CategoryType.MISC, it) }
        DOWNLOADS.markIncluded()

        if (!is_7_25_or_greater) {
            log.warn("\"Downloads\" is not supported in this version. Use YouTube Music v7.25 or later.")
            return@execute
        }

        MediaSessionSetMetadataFingerprintMatch0.hookMediaSessionArgument(LocalDownloadManager.onSetMetadata)

        // reparse with the generated registry so browse endpoint extensions survive.
        val resolver = nativeDownloadsCommandResolverFingerprint
        val commandType = resolver.parameterTypes[1]
        val command = klass(commandType)
        command.classDef.addInterface(NATIVE_COMMAND)
        val defaultCommand = command.classDef.staticFields.single { it.fieldType == commandType }
        command.addMethod("rvxWithBytes", "([B)Ljava/lang/Object;", AccessFlags.PUBLIC) {
            returnValue(NativeDownloadsBridge.parseMessage(staticField(defaultCommand.ref), param(0)))
        }

        // hook the dispatcher that calls tryResolve, before it picks a resolver.
        // Signed-in resolvers are bound to the command they were selected for, so rewriting inside tryResolve is too late.
        // The context map is passed because signed-in header Download buttons carry the playlist only in its endpoint tag.
        method("nativeDownloadsCommandDispatcher") {
            inClass(classTarget("nativeDownloadsCommandResolverFingerprint class") { resolver.method.classDef })
            returns("V")
            params(commandType, "Ljava/util/Map;")
            calls(resolver)
        }.before {
            val rewritten = NativeDownloads.rewriteCommand(param(0), param(1))
            whenNull(rewritten) { returnVoid() }
            param(0).assign(rewritten.cast(commandType))
        }

        // Wrap the existing async repository instead of opening Music's SQLite file independently.
        val constructor = nativePlaylistDatabaseFingerprint
        val repository = classTarget("native playlist repository") { constructor.method.classDef }
        val factoryCall = constructor.method.instructions.mapNotNull { it.methodRef }
            .single { it.parameterTypes.firstOrNull() == Type.String && it.parameterTypes.size == 2 }
        fun Method.usesPlaylistDatabase() = instructions.mapNotNull { it.methodRef }
            .any { it.definingClass == factoryCall.returnType && it.returnType == NATIVE_FUTURE }
        val repositoryMethods = repository.classDef.methods
        val create = repositoryMethods.single {
            it.parameterTypes == listOf(Type.String) && it.returnType == NATIVE_FUTURE && it.usesPlaylistDatabase()
        }
        val append = repositoryMethods.single {
            it.parameterTypes.size == 2 && it.parameterTypes[0] == Type.Long &&
                    it.parameterTypes[1].startsWith("L") && it.parameterTypes[1] != Type.String &&
                    it.returnType == NATIVE_FUTURE && it.usesPlaylistDatabase()
        }
        val immutableList = append.parameterTypes[1]
        val copy = bytecode.findClass(immutableList)!!.methods.single {
            it.isStatic && it.parameterTypes == listOf("Ljava/util/Collection;") && it.returnType == immutableList
        }
        // Newer R8 merges delete/query lambdas. Discriminator zero is the delete transaction;
        // older unmerged lambdas have just a (long) constructor. Validate the SQL selection too.
        val delete = repositoryMethods.filter {
            it.parameterTypes == listOf(Type.Long) && it.returnType == NATIVE_FUTURE && it.usesPlaylistDatabase()
        }.single { method ->
            val instructions = method.instructions
            instructions.indices.any { index ->
                val reference = instructions[index].methodRef ?: return@any false
                if (reference.name != "<init>" || reference.parameterTypes.firstOrNull() != Type.Long) return@any false
                val transaction = bytecode.findClass(reference.definingClass) ?: return@any false
                transaction.methods.any { it.hasString("music_sideloaded_playlist") && it.hasString("id = ?") } &&
                        (reference.parameterTypes == listOf(Type.Long) ||
                                (reference.parameterTypes == listOf(Type.Long, Type.Int) &&
                                        instructions.hasZeroDiscriminator(index)))
            }
        }
        val createTarget = methodTarget("rvxCreatePlaylist target") { create }
        val appendTarget = methodTarget("rvxAddPlaylistTracks target") { append }
        val copyTarget = methodTarget("rvxAddPlaylistTracks copy") { copy }
        val deleteTarget = methodTarget("rvxDeletePlaylist target") { delete }

        repository.classDef.addInterface(PLAYLIST_DATABASE)
        repository.addMethod("rvxCreatePlaylist", "(Ljava/lang/String;)$FUTURE", AccessFlags.PUBLIC) {
            returnValue(thisObject.call(createTarget, param(0)))
        }
        repository.addMethod("rvxAddPlaylistTracks", "(JLjava/util/List;)$FUTURE", AccessFlags.PUBLIC) {
            returnValue(thisObject.call(appendTarget, param(0), call(copyTarget, param(1))))
        }
        repository.addMethod("rvxDeletePlaylist", "(J)$FUTURE", AccessFlags.PUBLIC) {
            returnValue(thisObject.call(deleteTarget, param(0)))
        }
        // Music allows one open helper per database.
        // Reuse the app's own repository instance; constructing another one is rejected.
        constructor.points { opcode(Opcode.RETURN_VOID) }.all.last()
            .before { NativePlaylistStore.onDatabase(thisObject) }

        // Once the style runs are applied, so the downloaded mark does not shift them.
        hookSpannableStringResult(FlyoutPatch.onDownloadedTextLoaded)
        addLithoFilter("Lapp/morphe/extension/music/patches/components/DownloadedMarkFilter;")

        // The rows of the playlists, of Liked music and of the song results are native views,
        // bound by two presenters. One binds the renderer of the row, the other a wrapper of it.
        val wrapperType = TwoColumnItemWrapperBindFingerprint.owner
        val rendererField = TwoColumnItemWrapperBindFingerprintMatch1.field()
        // The renderer is read as a buffer, like the commands.
        klass(rendererField.type).classDef.addInterface(EXTENSION_PROTOCOL_BUFFER_INTERFACE)

        TwoColumnItemPresenterConstructorFingerprintMatch2.forEach {
            val presenterType = method.owner
            val detailsField = field()

            twoColumnItemBindFingerprintMatch1(presenterType).before {
                val renderer = if (presenterType == wrapperType) {
                    param(1).cast(rendererField.owner).field(rendererField)
                } else {
                    param(1)
                }
                FlyoutPatch.onTwoColumnItemBound(thisObject.field(detailsField), renderer)
            }
        }
    }
}
