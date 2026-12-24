/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3033
 * https://github.com/MorpheApp/morphe-patches/pull/4722
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.lyrics

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

internal const val TABBED_VIEW_CLASS = "Lcom/google/android/apps/youtube/music/ui/tabs/TabbedView;"

/**
 * Field number of the tab renderer in a tab of the watch next response.
 */
internal const val TAB_RENDERER_FIELD = 58174010L

private val ENGAGEMENT_PANEL_CONTROLLER_STRINGS = listOf(
    "EngagementPanelController: cannot show EngagementPanel before EngagementPanelController.init() has been called.",
    "[EngagementPanel] Cannot show EngagementPanel before EngagementPanelController.init() has been called."
)

/**
 * Matched only to reach the engagement panel controller class, which owns the field
 * holding the panel currently in the container.
 */
internal val EngagementPanelControllerFingerprint = klass("EngagementPanelControllerFingerprint") {
    strings(*ENGAGEMENT_PANEL_CONTROLLER_STRINGS.toTypedArray())
    custom {
        methods.any { method ->
            ENGAGEMENT_PANEL_CONTROLLER_STRINGS.all { method.indexOfFirstString(it) != null }
        }
    }
}

/**
 * Compares the identifier of the panel being shown with the one of the comments panel. The
 * static call right before the string is the helper that reads the identifier out of the
 * panel renderer, which is what tells the lyrics panel from the other panels.
 */
internal val PanelIdentifierFingerprint = method("PanelIdentifierFingerprint") {
    strings("music-comment-panel")
    opcodeSequence(Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT_OBJECT)
    callsMethod { returnType == "Ljava/lang/String;" && parameterTypes.singleOrNull()?.startsWith("L") == true }
}

internal val PanelIdentifierFingerprintMatch0 = PanelIdentifierFingerprint.point {
    invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/String;"); paramCount(1) }
    where { methodRef?.parameterTypes?.singleOrNull()?.startsWith("L") == true }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then(within = 3) { string("music-comment-panel") }
}
    .previous { opcode(Opcode.MOVE_RESULT_OBJECT) }
    .previous { invoke(Opcode.INVOKE_STATIC) { returns("Ljava/lang/String;"); paramCount(1) } }

/**
 * Tells the listeners of a tabbed view which tab was selected. The other single int parameter
 * methods of the class do not call the listeners.
 */
internal val TabbedViewTabSelectedFingerprint = method("TabbedViewTabSelectedFingerprint") {
    inClass(klass(TABBED_VIEW_CLASS))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I")
    opcode(Opcode.INVOKE_INTERFACE)
    calls { params("I", "Z"); returns("V") }
}

/**
 * Builds the watch next response of device files, which has only a Songs tab. The built tab
 * renderer is cast to its type and put in the tab, and then the tab is marked as holding a
 * tab renderer.
 */
internal val SideloadedWatchNextResponseFingerprint = method("SideloadedWatchNextResponseFingerprint") {
    returns("Lcom/google/common/util/concurrent/ListenableFuture;")
    strings("Playlist panel has no current sideloaded track.")
    opcodeSequence(Opcode.MOVE_RESULT_OBJECT, Opcode.CHECK_CAST)
    opcode(Opcode.IPUT_OBJECT, Opcode.IPUT)
    accesses { type("Ljava/lang/Object;") }
    literals(TAB_RENDERER_FIELD)
    accesses { type("I") }
}

internal val SideloadedWatchNextResponseFingerprintMatch4 = SideloadedWatchNextResponseFingerprint.point {
    opcode(Opcode.MOVE_RESULT_OBJECT)
    then { opcode(Opcode.CHECK_CAST) }
    then(within = 4) {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/Object;") }
    }
    then { literal(TAB_RENDERER_FIELD) }
    then {
        opcode(Opcode.IPUT)
        field { type("I") }
    }
}

internal val SideloadedWatchNextResponseFingerprintMatch1 = SideloadedWatchNextResponseFingerprintMatch4
    .previous { literal(TAB_RENDERER_FIELD) }
    .previous {
        opcode(Opcode.IPUT_OBJECT)
        field { type("Ljava/lang/Object;") }
    }
    .previous { opcode(Opcode.CHECK_CAST) }

private val tabbedViewRunnableCall: MethodRefMatch.() -> Unit = {
    owner(TABBED_VIEW_CLASS)
    params("Ljava/lang/Runnable;")
    returns("V")
}

/**
 * Adds a tab and its page to a tabbed view. The page is the second view.
 */
internal val TabControllerAddTabFingerprint = method("TabControllerAddTabFingerprint") {
    returns("V")
    paramsLike("L", "Landroid/view/View;", "Landroid/view/View;", "L", "I")
    calls { owner("Ljava/util/Map;"); name("put") }
    opcode(Opcode.IGET_OBJECT)
    accesses { type(TABBED_VIEW_CLASS) }
    calls(tabbedViewRunnableCall)
}

internal val TabControllerAddTabFingerprintMatch1 = TabControllerAddTabFingerprint.point {
    invoke { owner("Ljava/util/Map;"); name("put") }
    then(within = ANYWHERE) {
        opcode(Opcode.IGET_OBJECT)
        field { type(TABBED_VIEW_CLASS) }
    }
}

/**
 * Removes a tab from a tabbed view.
 */
internal val TabControllerRemoveTabFingerprint = method("TabControllerRemoveTabFingerprint") {
    inClass(classTarget("TabControllerAddTabFingerprint class") { TabControllerAddTabFingerprint.method.classDef })
    returns("V")
    paramsLike("L")
    calls(tabbedViewRunnableCall)
    calls { owner("Ljava/util/Map;"); name("remove") }
}

/**
 * Constructor of the tab model that the tab controller adds, which keeps the tab renderer.
 */
internal fun tabModelConstructorFingerprint(tabModelType: String, tabRendererType: String) =
    method("tabModelConstructorFingerprint") {
        inClass(klass(tabModelType))
        name("<init>")
        params(tabRendererType)
        opcode(Opcode.IPUT_OBJECT)
        accesses { owner(tabModelType) }
    }

internal fun tabModelConstructorFingerprintMatch0(tabModelType: String, tabRendererType: String) =
    tabModelConstructorFingerprint(tabModelType, tabRendererType).point {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(tabModelType) }
    }
