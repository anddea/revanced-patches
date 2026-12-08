/*
 * Copyright (C) 2024-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-21.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.youtube.general.downloads

import app.morphe.extension.youtube.patches.general.bindings.DownloadActionsPatch
import app.morphe.extension.youtube.patches.general.bindings.NavigationButtonsPatch
import app.morphe.extension.youtube.patches.general.offline.bindings.OfflinePlayer
import app.morphe.extension.youtube.patches.general.offline.bindings.OfflineScreens
import app.morphe.extension.youtube.patches.general.offline.bindings.OfflineServiceHooks
import app.morphe.extension.youtube.patches.utils.bindings.FlyoutUtils
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings
import app.morphe.extension.youtube.videoplayer.bindings.ShortsDownloadButton
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.misc.fix.proto.ProtobufClassParseByteArrayFingerprint
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.general.downloads.native.nativeDownloadsPatch
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.bottomsheet.bottomSheetFlyoutMenuPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HOOK_DOWNLOAD_ACTIONS
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_05_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.toolBarButtonFingerprint
import app.morphe.patches.youtube.utils.toolbar.hookToolBar
import app.morphe.patches.youtube.utils.toolbar.toolBarHookPatch
import app.morphe.patches.youtube.video.information.hookPlayWhenReady
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointMatch
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.onAction
import app.reseam.patch.types.MethodRef

private const val OFFLINE_PLAYLIST_ENDPOINT_OUTER_CLASS_DESCRIPTOR =
    $$"Lcom/google/protos/youtube/api/innertube/OfflinePlaylistEndpointOuterClass$OfflinePlaylistEndpoint;"

private val FeedPopupWindowFlyoutFingerprint = methods("FeedPopupWindowFlyoutFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls(
        MethodRef(
            "Landroid/widget/PopupWindow;",
            "setOnDismissListener",
            $$"(Landroid/widget/PopupWindow$OnDismissListener;)V"
        )
    )
}

private val rows = SettingsRows()

@Suppress("unused")
val downloadActionsPatch = patch(HOOK_DOWNLOAD_ACTIONS.title) {
    description(HOOK_DOWNLOAD_ACTIONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        morpheOrderPatch,
        nativeDownloadsPatch,
        videoInformationPatch,
        authHookPatch,
        lithoFilterPatch,
        sharedResourceIdPatch,
        versionCheckPatch,
        // Keep the bottom sheet 3-dots menu that the custom flyout items
        // (Save to Watch later, download) are added to.
        bottomSheetFlyoutMenuPatch,
        // Downloads button in the "You" tab.
        fixProtoLibraryPatch,
        toolBarHookPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        hookPlayWhenReady(OfflinePlayer.onMainPlayerPlayWhenReady)
        ShortsDownloadButton.isPatchIncluded.target.alwaysReturn(true)

        // Track the top-level player menu even when Hide player flyout menu is excluded.
        addLithoFilter("Lapp/morphe/extension/youtube/patches/components/PlayerFlyoutMenuFilter;")

        // The modern endpoint handles download actions on 21.04+. Flyout hooks below are still
        // required on modern targets because Save to Watch later uses the flyout lifecycle.
        addInMorpheOrder(offlineVideoEndpointFingerprint, DownloadActionsPatch.inAppVideoDownloadButtonOnClick) {
            offlineVideoEndpointFingerprint.before {
                whenTrue(DownloadActionsPatch.inAppVideoDownloadButtonOnClick(param(0), param(1), param(2))) { returnVoid() }
            }
        }

        // region patch Play next in queue flyout action

        val flyoutBufferClass = classTarget("FlyoutBufferClassFingerprint class") { FlyoutBufferClassFingerprint.method.classDef }
        val bufferField = flyoutBufferClass.fieldOfType("[B")
        flyoutBufferClass.classDef.addInterface(DownloadActionsPatch.ProtocolBufferFieldInterface.descriptor)
        flyoutBufferClass.addMethod("patch_getBuffer", "()[B") { returnValue(thisObject.field(bufferField)) }

        fun addFlyoutVideoIdInterface(messageType: String) {
            val message = klass(messageType)
            // The video ID is the only String field initialized to an empty value.
            val videoIdStringField = message.method("<init>").point {
                string("")
                then(within = 3) {
                    opcode(Opcode.IPUT_OBJECT)
                    field { owner(messageType); type("Ljava/lang/String;") }
                }
            }.field("videoIdStringField")

            message.classDef.addInterface(DownloadActionsPatch.FlyoutMenuVideoIdInterface.descriptor)
            message.addMethod("patch_getVideoId", "()Ljava/lang/String;") {
                returnValue(thisObject.field(videoIdStringField))
            }
        }

        // Full watch history does not use Litho.
        FlyoutMenuItemMessageFingerprint.forEach {
            val messageType = point {
                literal(42357L)
                then(within = 11) { opcode(Opcode.INSTANCE_OF) }
            }.instruction.typeRef!!
            addFlyoutVideoIdInterface(messageType)
        }

        // Playlists in the "You" tab use a separate generated message on 20.21+.
        SingularGeneratedExtensionFingerprint.forEach {
            val messageType = point {
                invoke { name("registerDefaultInstance") }
                then(within = 3) { opcode(Opcode.SGET_OBJECT) }
            }.field().type
            addFlyoutVideoIdInterface(messageType)
        }

        FeedFlyoutBufferObjectFingerprint.before { DownloadActionsPatch.extractFlyoutVideoIdFromMap(param(1)) }

        FullHistoryFlyoutBufferObjectFingerprintMatch2.captureAs("bufferObject").after {
            DownloadActionsPatch.extractFlyoutVideoId(capture("bufferObject"))
        }

        FeedFlyoutButtonsInitializerFingerprintMatch10.captureArgumentAs("runnable", 1).before {
            capture("runnable").assign(DownloadActionsPatch.replaceQueueButtonRunnable(capture("runnable")))
        }

        val enumIntField = FeedFlyoutButtonsInitializerFingerprintMatch7.field("enumIntField")
        val enumMethod = FeedFlyoutButtonsInitializerFingerprintMatch8.callee("enumMethod")
        FeedFlyoutButtonsInitializerFingerprintMatch1.captureAs("enum").next {
            opcode(Opcode.CONST_4)
            then(within = ANYWHERE) { opcode(Opcode.IF_NEZ) }
        }.captureArgumentAs("text", 0).before {
            val button = call(enumMethod, capture("enum").field(enumIntField))
            DownloadActionsPatch.setCurrentFlyoutButton(button, capture("text"))
        }

        // Removes the right-side native queue badge
        FeedFlyoutButtonsInitializerFingerprint.points {
            invoke(Opcode.INVOKE_DIRECT, Opcode.INVOKE_STATIC) { returns("Landroid/graphics/drawable/Drawable;") }
            then { resultOf() }
        }.all.lastOrNull()?.captureAs("badge")?.after {
            capture("badge").assign(DownloadActionsPatch.hideQueueFlyoutBadge(capture("badge")))
        }

        if (!is_21_05_or_greater) {
            FeedFlyoutButtonsInitializerOnItemClickFingerprint.before {
                whenTrue(DownloadActionsPatch.replaceQueueOnItemClick(param(2))) { returnVoid() }
            }
        }

        val feedBottomSheetFlyoutFingerprint =
            if (is_21_04_or_greater) ModernFeedBottomSheetFlyoutFingerprint
            else FeedBottomSheetFlyoutFingerprint

        addInMorpheOrder(feedBottomSheetFlyoutFingerprint, DownloadActionsPatch.setQueueBottomSheetFlyout) {
            feedBottomSheetFlyoutFingerprint.after { DownloadActionsPatch.setQueueBottomSheetFlyout(result) }
        }

        val popupWindowFlyouts = FeedPopupWindowFlyoutFingerprint.all
        check(popupWindowFlyouts.size in 2..4) { "Expected 2 to 4 popup window flyouts, found ${popupWindowFlyouts.size}" }
        popupWindowFlyouts.forEach {
            it.points {
                invokeVirtual {
                    owner("Landroid/widget/PopupWindow;")
                    name("setOnDismissListener")
                    params($$"Landroid/widget/PopupWindow$OnDismissListener;")
                    returns("V")
                }
            }.all.last().captureArgumentAs("popupWindow", 0).before {
                FlyoutUtils.setPopupWindowFlyout(capture("popupWindow"))
            }
        }

        // endregion

        if (!is_21_04_or_greater) {
            // region patch for hook download actions (playlist)

            val onClickListenerClass = downloadPlaylistButtonOnClickFingerprintMatch0.previous {
                opcode(Opcode.INVOKE_VIRTUAL_RANGE)
                where { methodRef?.parameterTypes?.firstOrNull() == "Ljava/lang/String;" }
            }.instruction.methodRef!!.returnType

            klass(onClickListenerClass).method("onClick").point { invokeStatic { name("isEmpty") } }
                .captureArgumentAs("playlistId", 0).before {
                    capture("playlistId").assign(DownloadActionsPatch.inAppPlaylistDownloadButtonOnClick(capture("playlistId")))
                }

            if ("Ljava/lang/String;" in offlinePlaylistEndpointFingerprint.parameterTypes) {
                offlinePlaylistEndpointFingerprint.before {
                    whenTrue(DownloadActionsPatch.inAppPlaylistDownloadMenuOnClick(paramOfType("Ljava/lang/String;"))) { returnVoid() }
                }
            } else {
                val playlistIdField = offlinePlaylistEndpointFingerprint.point {
                    opcode(Opcode.IGET_OBJECT)
                    field { owner(OFFLINE_PLAYLIST_ENDPOINT_OUTER_CLASS_DESCRIPTOR); type("Ljava/lang/String;") }
                }.field("playlistIdField")

                offlinePlaylistEndpointFingerprint.point { checkCast(OFFLINE_PLAYLIST_ENDPOINT_OUTER_CLASS_DESCRIPTOR) }
                    .captureAs("endpoint").after {
                        val playlistId = capture("endpoint").field(playlistIdField)
                        whenTrue(DownloadActionsPatch.inAppPlaylistDownloadMenuOnClick(playlistId)) { returnVoid() }
                    }
            }

            // endregion

            // region patch for show the playlist download button

            setPlaylistDownloadButtonVisibilityFingerprintMatch0.next { opcode(Opcode.IF_NEZ) }
                .captureArgumentAs("visible", 0).before {
                    capture("visible").assign(DownloadActionsPatch.overridePlaylistDownloadButtonVisibility(capture("visible")))
                }

            // endregion
        }

        // region built-in downloader and offline player

        // Every hook is optional: a missing match only disables that part and is logged.
        fun hookOptional(name: String, block: () -> Unit) {
            runCatching(block).onFailure { log.warn("$name: ${it.message}") }
        }

        fun MethodTarget.superclass() = method.classDef.superclass!!

        // BackgroundPlayerService is the only stock service with the mediaPlayback foreground
        // type. Offline playback borrows it with its own intent actions.
        hookOptional("BackgroundPlayerService.onCreate") {
            // After the Hilt injection in the super call, before YouTube's own setup.
            backgroundPlayerServiceOnCreateFingerprint.single().point { opcode(Opcode.INVOKE_SUPER) }.after {
                whenTrue(OfflineServiceHooks.onPlaybackServiceCreate(thisObject)) { returnVoid() }
            }
        }
        hookOptional("BackgroundPlayerService.onStartCommand") {
            backgroundPlayerServiceOnStartCommandFingerprint.single().before {
                whenTrue(OfflineServiceHooks.onPlaybackServiceStartCommand(thisObject, param(0), param(2))) {
                    returnValue(int(2))
                }
            }
        }
        hookOptional("BackgroundPlayerService.onBind") {
            backgroundPlayerServiceOnBindFingerprint.single().before { OfflineServiceHooks.onPlaybackServiceBind(thisObject) }
        }
        hookOptional("BackgroundPlayerService.onTaskRemoved") {
            backgroundPlayerServiceOnTaskRemovedFingerprint.single().before {
                whenTrue(OfflineServiceHooks.onPlaybackServiceTaskRemoved(thisObject)) { returnVoid() }
            }
        }
        hookOptional("BackgroundPlayerService.onDestroy") {
            val onDestroy = backgroundPlayerServiceOnDestroyFingerprint.single()
            val superclass = onDestroy.superclass()
            onDestroy.before {
                whenTrue(OfflineServiceHooks.onPlaybackServiceDestroy(thisObject)) {
                    thisObject.callSuper(superclass, "onDestroy", "()V")
                    returnVoid()
                }
            }
        }

        // OfflineKeepAliveService (dataSync foreground type) is only used by Premium downloads.
        // The built-in downloader borrows it to keep the process alive while downloading.
        hookOptional("OfflineKeepAliveService.onCreate") {
            val onCreate = offlineKeepAliveServiceOnCreateFingerprint.single()
            val serviceType = onCreate.owner
            // Before startForegroundIfApplicable(), after the field injection.
            onCreate.point {
                invokeDirect { owner(serviceType); params() }
                where { methodRef?.name != "<init>" }
            }.before {
                whenTrue(OfflineServiceHooks.onKeepAliveServiceCreate(thisObject)) { returnVoid() }
            }
        }
        hookOptional("OfflineKeepAliveService.onStartCommand") {
            offlineKeepAliveServiceOnStartCommandFingerprint.single().before {
                whenTrue(OfflineServiceHooks.onKeepAliveServiceStartCommand(thisObject, param(0), param(2))) {
                    returnValue(int(2))
                }
            }
        }
        hookOptional("OfflineKeepAliveService.onDestroy") {
            val onDestroy = offlineKeepAliveServiceOnDestroyFingerprint.all.singleOrNull()
            if (onDestroy != null) {
                val superclass = onDestroy.superclass()
                onDestroy.before {
                    whenTrue(OfflineServiceHooks.onKeepAliveServiceDestroy(thisObject)) {
                        thisObject.callSuper(superclass, "onDestroy", "()V")
                        returnVoid()
                    }
                }
            } else {
                // Some versions (21.13) do not override onDestroy. Nothing of YouTube's to skip.
                val onCreate = offlineKeepAliveServiceOnCreateFingerprint.single()
                val superclass = onCreate.superclass()
                classTarget("OfflineKeepAliveService") { onCreate.method.classDef }
                    .addMethod("onDestroy", "()V", AccessFlags.PUBLIC) {
                        OfflineServiceHooks.onKeepAliveServiceDestroy(thisObject)
                        thisObject.callSuper(superclass, "onDestroy", "()V")
                        returnVoid()
                    }
            }
        }
        // Service.onTimeout exists since Android 15; older targets do not override it.
        offlineKeepAliveServiceOnTimeoutFingerprint.all.singleOrNull()?.let { onTimeout ->
            hookOptional("OfflineKeepAliveService.onTimeout") {
                onTimeout.before {
                    whenTrue(OfflineServiceHooks.onKeepAliveServiceTimeout(thisObject)) { returnVoid() }
                }
            }
        }

        // Replace the Downloads page: cancel the navigation to "FEdownloads" in the browse
        // command handler and open the offline library on top of the current page instead.
        hookOptional("Browse endpoint command") {
            val browseIdCheck = browseEndpointCommandFingerprintMatch0.next { invokeVirtual { name("equals") } }
            val constant = browseEndpointCommandFingerprintMatch0.instruction.regA
            val browseIdArgument = if (browseIdCheck.instruction.invokeRegisters!!.first() == constant) 1 else 0
            browseIdCheck.captureArgumentAs("browseId", browseIdArgument).before {
                whenTrue(OfflineScreens.openLibraryInsteadOfBrowse(capture("browseId"))) { returnVoid() }
            }
        }

        // the library row of the You tab opens the Downloads page
        // with its own command, which never reaches the browse command handler above. The command
        // resolver sees the commands of taps, links and rows, so both forms are replaced there; the
        // browse hook above stays for handlers that are called without the resolver.
        hookOptional("Command resolver") {
            addInMorpheOrder(commandResolverFingerprint, OfflineScreens.openLibraryInsteadOfCommand) {
                commandResolverFingerprint.before {
                    whenTrue(OfflineScreens.openLibraryInsteadOfCommand(param(0))) { returnVoid() }
                }
            }
        }

        // endregion

        // region Downloads button in the You tab

        // Downloads button of the offline library in the You tab.
        // The You tab builds its toolbar from page renderers in a loop that creates a menu item for each
        // button (21.39.525: Lpvt;->aI(Ljava/util/List;...)). A copy of YouTube's own Settings button with
        // the download icon is added after it, and its click opens the offline library.
        val toolbarMenuItemClass = toolBarButtonFingerprint.owner
        val isToolbarMenuItemFactory: MethodRef.() -> Boolean = {
            returnType == toolbarMenuItemClass && parameterTypes.size == 4 && parameterTypes[2] == "Ljava/util/List;"
        }
        val addsMenuItem: PointMatch.() -> Unit = {
            invokeVirtual { paramCount(1) }
            argument(1) { resultOf(toolbarMenuItemClass) }
        }
        val youTabButtonMethods = methods("You tab toolbar builders") {
            param(0, "Ljava/util/List;")
            calls { returns(toolbarMenuItemClass); hasParam("Ljava/util/List;") }
            callsMethod(isToolbarMenuItemFactory)
        }
        val factoryCalls = youTabButtonMethods.points {
            invokeVirtual()
            where { methodRef?.isToolbarMenuItemFactory() == true }
        }.all
        // The menu item is added to the list builder right after it is created,
        // then the loop continues with the next button.
        val loopSites = youTabButtonMethods.points {
            invokeVirtual()
            where { methodRef?.isToolbarMenuItemFactory() == true }
            then { opcode(Opcode.MOVE_RESULT_OBJECT) }
            then(block = addsMenuItem)
            then { opcode(Opcode.GOTO, Opcode.GOTO_16, Opcode.GOTO_32) }
        }.all

        val youTabButtonHooked = factoryCalls.isNotEmpty() && factoryCalls.size == loopSites.size
        if (youTabButtonHooked) {
            factoryCalls.forEach { factoryCall ->
                val factoryReference = factoryCall.instruction.methodRef!!
                val rendererClass = factoryReference.parameterTypes[1]
                val factory = factoryCall
                    .captureArgumentAs("toolbar", 0)
                    .captureArgumentAs("context", 1)
                    .captureArgumentAs("renderer", 2)
                    .captureArgumentAs("extra", 4)
                factory.before { NavigationButtonsPatch.prepareToolbarDownloadsButton(capture("renderer")) }

                val add = factory.next {
                    resultOf()
                    then(block = addsMenuItem)
                }
                val addReference = add.instruction.methodRef!!
                add.captureArgumentAs("builder", 0).after {
                    addDownloadsButton(rendererClass, factoryReference, addReference)
                }
            }
            hookToolBar(NavigationButtonsPatch.setToolbarDownloadsOnClickListener)
        } else {
            log.warn("\"Downloads button in You tab\" is not supported in this version. Use YouTube 21.39.525.")
        }

        // endregion

        rows.addPreference(
            listOfNotNull(
                "SETTINGS: HOOK_DOWNLOAD_ACTIONS",
                "SETTINGS: OVERRIDE_PLAY_NEXT_IN_QUEUE",
                // the setting is not shown when it has no effect.
                "SETTINGS: SHOW_OFFLINE_LIBRARY_BUTTON".takeIf { youTabButtonHooked },
            ).toTypedArray()
        )
        onAction(GeneralOverrideButtonsSettings.openOfflineLibrary) { OfflineScreens.openLibrary(activity) }
        HOOK_DOWNLOAD_ACTIONS.markIncluded()
    }
}

/** Adds YouTube's Settings button, rebuilt with the download icon, as the next menu item of the You tab toolbar. */
private fun CodeScope.addDownloadsButton(rendererClass: String, factory: MethodRef, add: MethodRef) {
    val bytes = NavigationButtonsPatch.takeToolbarDownloadsButton()
    whenNotNull(bytes) {
        val defaultRenderer = staticField(field(rendererClass, "a", rendererClass))
        val renderer = call(ProtobufClassParseByteArrayFingerprint, defaultRenderer, bytes).cast(rendererClass)
        val item = capture("toolbar").callVirtual(
            factory.definingClass, factory.name, factory.proto,
            capture("context"), renderer, newInstance("Ljava/util/ArrayList;"), capture("extra"),
        )
        capture("builder").callVirtual(add.definingClass, add.name, add.proto, item)
    }
}
