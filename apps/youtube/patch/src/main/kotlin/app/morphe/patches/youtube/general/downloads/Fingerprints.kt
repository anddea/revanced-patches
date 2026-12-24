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

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private val FeedBottomSheetFlyoutClassFingerprint = method("FeedBottomSheetFlyoutClassFingerprint") {
    literals(getResourceId(ResourceType.DRAWABLE, "sheet_handle"))
}

internal val FeedBottomSheetFlyoutFingerprint = method("FeedBottomSheetFlyoutFingerprint") {
    inClass(classTarget("FeedBottomSheetFlyoutClassFingerprint class") {
        FeedBottomSheetFlyoutClassFingerprint.method.classDef
    })
    exactFlags(AccessFlags.PUBLIC)
    returns("Landroid/app/Dialog;")
    params("Landroid/os/Bundle;")
}

// Two lifecycle methods of the same fragment read these settings.
private val ModernFeedBottomSheetFlyoutClassFingerprint = methods("ModernFeedBottomSheetFlyoutClassFingerprint") {
    params("Landroid/os/Bundle;")
    // "BaseBottomSheetDialogFragment.useNewUi" was removed in YouTube 21.39
    strings(
        "BaseBottomSheetDialogFragment.peekHeightEnabled",
        "BaseBottomSheetDialogFragment.shouldSkipCollapsed",
        "BaseBottomSheetDialogFragment.largeFormWidthDp",
    )
}

internal val ModernFeedBottomSheetFlyoutFingerprint = method("ModernFeedBottomSheetFlyoutFingerprint") {
    inClass(classTarget("ModernFeedBottomSheetFlyoutClassFingerprint class") {
        ModernFeedBottomSheetFlyoutClassFingerprint.all.map { it.method.classDef }.distinct().single()
    })
    exactFlags(AccessFlags.PUBLIC)
    returns("Landroid/app/Dialog;")
    params("Landroid/os/Bundle;")
}

internal val FeedFlyoutBufferObjectFingerprint = method("FeedFlyoutBufferObjectFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings(
        "com.google.android.libraries.youtube.rendering.elements.sender_view",
        "com.google.android.libraries.youtube.innertube.endpoint.tag",
        "com.google.android.libraries.youtube.innertube.bundle",
        "com.google.android.libraries.youtube.logging.interaction_logger",
    )
}

internal val FullHistoryFlyoutBufferObjectFingerprint = method("FullHistoryFlyoutBufferObjectFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;")
    literals(
        getResourceId(ResourceType.ID, "innertube_menu_anchor_model"),
        getResourceId(ResourceType.ID, "innertube_menu_anchor_tag"),
        getResourceId(ResourceType.ID, "innertube_menu_anchor_interaction_logger"),
    )
    opcode(Opcode.MOVE_RESULT_OBJECT)
    name("onClick")
}

internal val FullHistoryFlyoutBufferObjectFingerprintMatch2 = FullHistoryFlyoutBufferObjectFingerprint.point {
    literal(getResourceId(ResourceType.ID, "innertube_menu_anchor_model"))
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.ID, "innertube_menu_anchor_tag")) }
    then(within = ANYWHERE) { opcode(Opcode.MOVE_RESULT_OBJECT) }
}

internal val FeedFlyoutButtonsInitializerFingerprint = method("FeedFlyoutButtonsInitializerFingerprint") {
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT_OBJECT,
    )
    calls { returns("Ljava/lang/CharSequence;") }
    opcode(Opcode.CONST_4, Opcode.IF_NEZ, Opcode.AND_INT_2ADDR)
    accesses { type("I") }
    calls { params("I") }
    calls { name("<init>") }
    accesses { type("Ljava/lang/Runnable;") }
    strings(
        "ElementTransformer cannot be null",
        "Text missing for BottomSheetMenuItem.",
        "Text missing for BottomSheetMenuItem with iconType: ",
    )
}

internal val FeedFlyoutButtonsInitializerFingerprintMatch10 = FeedFlyoutButtonsInitializerFingerprint.point {
    opcode(Opcode.INVOKE_STATIC)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/CharSequence;") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = ANYWHERE) { opcode(Opcode.CONST_4) }
    then(within = ANYWHERE) { opcode(Opcode.IF_NEZ) }
    then(within = 4) { opcode(Opcode.AND_INT_2ADDR) }
    then(within = 5) {
        opcode(Opcode.IGET)
        field { type("I") }
    }
    then { invoke(Opcode.INVOKE_STATIC) { params("I") } }
    then(within = ANYWHERE) { invoke(Opcode.INVOKE_DIRECT) { name("<init>") } }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/Runnable;") }
    }
}

internal val FeedFlyoutButtonsInitializerFingerprintMatch1 = FeedFlyoutButtonsInitializerFingerprint.point {
    opcode(Opcode.INVOKE_STATIC)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/CharSequence;") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
}.previous { opcode(Opcode.MOVE_RESULT_OBJECT) }

internal val FeedFlyoutButtonsInitializerFingerprintMatch8 = FeedFlyoutButtonsInitializerFingerprint.point {
    opcode(Opcode.INVOKE_STATIC)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/CharSequence;") } }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = ANYWHERE) { opcode(Opcode.CONST_4) }
    then(within = ANYWHERE) { opcode(Opcode.IF_NEZ) }
    then(within = 4) { opcode(Opcode.AND_INT_2ADDR) }
    then(within = 5) {
        opcode(Opcode.IGET)
        field { type("I") }
    }
    then { invoke(Opcode.INVOKE_STATIC) { params("I") } }
}

internal val FeedFlyoutButtonsInitializerFingerprintMatch7 =
    FeedFlyoutButtonsInitializerFingerprintMatch8.previous { opcode(Opcode.IGET) }

internal val FeedFlyoutButtonsInitializerOnItemClickFingerprint = method("FeedFlyoutButtonsInitializerOnItemClickFingerprint") {
    inClass(classTarget("FeedFlyoutButtonsInitializerFingerprint class") {
        FeedFlyoutButtonsInitializerFingerprint.method.classDef
    })
    name("onItemClick")
}

internal val FlyoutBufferClassFingerprint = method("FlyoutBufferClassFingerprint") {
    flags(AccessFlags.STATIC)
    returns("V")
    params("Ljava/lang/Object;")
    opcode(Opcode.INSTANCE_OF)
    custom {
        classDef.fields.count { it.fieldType == "[B" } == 1 &&
                instructions.any { it.opcode == Opcode.INSTANCE_OF && it.typeRef == owner }
    }
}

internal val FlyoutMenuItemMessageFingerprint = methods("FlyoutMenuItemMessageFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC or AccessFlags.FINAL)
    returnsLike("L")
    params("Ljava/lang/String;", "Lcom/google/protobuf/MessageLite;")
    literals(42357L)
    opcode(Opcode.INSTANCE_OF)
    strings("downloads_page_downloads_item_section_identifier")
}

internal val SingularGeneratedExtensionFingerprint = methods("SingularGeneratedExtensionFingerprint") {
    exactFlags(AccessFlags.CONSTRUCTOR or AccessFlags.STATIC)
    calls { name("registerDefaultInstance") }
    opcode(Opcode.SGET_OBJECT)
    strings("")
    literals(125983101L)
    calls { name("newSingularGeneratedExtension") }
}

private val ENDS_WITH_PARAMETER_LIST = listOf(
    "Lcom/google/android/apps/youtube/app/offline/ui/OfflineArrowView;",
    "I",
    $$"Landroid/view/View$OnClickListener;"
)

internal val accessibilityOfflineButtonSyncFingerprint = method("accessibilityOfflineButtonSyncFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    hasParam("Lcom/google/android/apps/youtube/app/offline/ui/OfflineArrowView;")
    custom {
        val parameterSize = parameterTypes.size
        name == "<init>" &&
                parameterSize >= 6 &&
                parameterTypes.takeLast(3).zip(ENDS_WITH_PARAMETER_LIST).all { (actual, declared) -> actual.startsWith(declared) }
    }
}

internal val downloadPlaylistButtonOnClickFingerprint = method("downloadPlaylistButtonOnClickFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    opcode(Opcode.INVOKE_VIRTUAL_RANGE)
    calls { params(*PLAYLIST_DOWNLOAD_ACTION_PARAMETERS.toTypedArray()) }
    custom {
        instructions.any {
            it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.parameterTypes == PLAYLIST_DOWNLOAD_ACTION_PARAMETERS
        }
    }
}

private val PLAYLIST_DOWNLOAD_ACTION_PARAMETERS = listOf(
    "Ljava/lang/String;",
    "Lcom/google/android/apps/youtube/app/offline/ui/OfflineArrowView;",
    "I",
    $$"Landroid/view/View$OnClickListener;"
)

internal val downloadPlaylistButtonOnClickFingerprintMatch0 = downloadPlaylistButtonOnClickFingerprint.point {
    invokeVirtual { params(*PLAYLIST_DOWNLOAD_ACTION_PARAMETERS.toTypedArray()) }
}

internal val offlinePlaylistEndpointFingerprint = method("offlinePlaylistEndpointFingerprint") {
    returns("V")
    stringsStartingWith("Object is not an offlineable playlist: ")
}

internal val offlineVideoEndpointFingerprint = method("offlineVideoEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike(
        "Ljava/util/Map;",
        "L",
        "Ljava/lang/String;", // VideoId
        "L"
    )
    stringsStartingWith("Object is not an offlineable video: ")
}

internal val setPlaylistDownloadButtonVisibilityFingerprint = method("setPlaylistDownloadButtonVisibilityFingerprint") {
    inClass(classTarget("accessibilityOfflineButtonSyncFingerprint class") {
        accessibilityOfflineButtonSyncFingerprint.method.classDef
    })
    returns("V")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ,
        Opcode.IGET,
        Opcode.CONST_4
    )
}

internal val setPlaylistDownloadButtonVisibilityFingerprintMatch0 = setPlaylistDownloadButtonVisibilityFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.IGET) }
    then { opcode(Opcode.CONST_4) }
}.previous { opcode(Opcode.INVOKE_VIRTUAL) }

// region built-in downloader and offline player

// The stock service class names are kept by R8 because the manifest references them.
private const val BACKGROUND_PLAYER_SERVICE_SUFFIX = "/BackgroundPlayerService;"
private const val OFFLINE_KEEP_ALIVE_SERVICE_SUFFIX = "/OfflineKeepAliveService;"

private fun serviceMethodFingerprint(classSuffix: String, methodName: String) =
    methods("serviceMethodFingerprint($classSuffix, $methodName)") {
        name(methodName)
        custom { owner.endsWith(classSuffix) }
    }

internal val backgroundPlayerServiceOnCreateFingerprint =
    serviceMethodFingerprint(BACKGROUND_PLAYER_SERVICE_SUFFIX, "onCreate")
internal val backgroundPlayerServiceOnStartCommandFingerprint =
    serviceMethodFingerprint(BACKGROUND_PLAYER_SERVICE_SUFFIX, "onStartCommand")
internal val backgroundPlayerServiceOnBindFingerprint =
    serviceMethodFingerprint(BACKGROUND_PLAYER_SERVICE_SUFFIX, "onBind")
internal val backgroundPlayerServiceOnTaskRemovedFingerprint =
    serviceMethodFingerprint(BACKGROUND_PLAYER_SERVICE_SUFFIX, "onTaskRemoved")
internal val backgroundPlayerServiceOnDestroyFingerprint =
    serviceMethodFingerprint(BACKGROUND_PLAYER_SERVICE_SUFFIX, "onDestroy")

internal val offlineKeepAliveServiceOnCreateFingerprint =
    serviceMethodFingerprint(OFFLINE_KEEP_ALIVE_SERVICE_SUFFIX, "onCreate")
internal val offlineKeepAliveServiceOnStartCommandFingerprint =
    serviceMethodFingerprint(OFFLINE_KEEP_ALIVE_SERVICE_SUFFIX, "onStartCommand")
internal val offlineKeepAliveServiceOnDestroyFingerprint =
    serviceMethodFingerprint(OFFLINE_KEEP_ALIVE_SERVICE_SUFFIX, "onDestroy")
internal val offlineKeepAliveServiceOnTimeoutFingerprint =
    serviceMethodFingerprint(OFFLINE_KEEP_ALIVE_SERVICE_SUFFIX, "onTimeout")

/**
 * The command handler of browse endpoints (navigation to a browse page such as "FEdownloads").
 * It reads the browseId and compares it with "FEsfv_channel_pivot" before navigating.
 * Both strings are present on 20.05, 21.13 and 21.39.
 */
internal val browseEndpointCommandFingerprint = method("browseEndpointCommandFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    strings("FEsfv_channel_pivot", "replace_pane_predicate")
}

internal val browseEndpointCommandFingerprintMatch0 = browseEndpointCommandFingerprint.point {
    string("FEsfv_channel_pivot")
}

/**
 * The command resolver, which looks up the handler of every command (taps, links, rows) and calls
 * it. It logs "Unknown command not resolved" when no handler matches; the text differs between
 * 21.13 ("...resolved") and 21.39 ("...resolved %s").
 */
internal val commandResolverFingerprint = method("commandResolverFingerprint") {
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    stringsStartingWith("Unknown command not resolved")
}

// endregion
