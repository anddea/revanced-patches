/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.glassmenus

import app.morphe.extension.shared.patches.glassmenus.bindings.GlassMenusPatch
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.glassmenus.glassMenusSettings
import app.morphe.patches.shared.glassmenus.installGlassMenusHooks
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.YouTubeSettingsPages
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.general.snackbar.snackBarComponentsPatch
import app.morphe.patches.youtube.general.snackbar.BottomUiContainerFingerprint
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points

private val addToPlaylistView = method("Add to playlist view") {
    returns("Landroid/view/View;")
    literals(getResourceId(ResourceType.LAYOUT, "playlist_add_to_fragment"))
}

private val popupWindowFlyouts = methods("Popup window flyouts") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    calls { owner("Landroid/widget/PopupWindow;"); name("setOnDismissListener") }
}

// The shared player-sheet fragment builds this host for Gear, Quality, Speed and Captions.
// The extension accepts only the stock rounded inner column in landscape.
private val playerSheetContentViews = methods("Landscape player sheet content") {
    returns("Landroid/view/View;")
    params("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;")
    calls { owner("Landroid/widget/FrameLayout;"); name("<init>") }
    calls { owner("Landroid/widget/FrameLayout;"); name("setOnApplyWindowInsetsListener") }
    calls { owner("Landroid/widget/FrameLayout;"); name("addView"); params("Landroid/view/View;") }
}

private const val DRAWABLE = "Landroid/graphics/drawable/Drawable;"
private const val LIST_POPUP = "Landroid/widget/ListPopupWindow;"
private const val PROGRESS_DIALOG = "Landroid/app/ProgressDialog;"

private val touchFeedbackConstructors = methods("Touch feedback drawable constructor") {
    name("<init>")
    params(DRAWABLE)
    custom {
        classDef.descriptor == "Lcom/google/android/libraries/youtube/rendering/ui/spec/motion/TouchFeedbackDrawable;"
    }
}

private val menuListPopups = methods("List popups for menus") {
    returns("V")
    calls { owner(LIST_POPUP); name("setDropDownGravity"); params("I") }
    calls { owner(LIST_POPUP); name("setAnchorView"); params("Landroid/view/View;") }
    calls { owner(LIST_POPUP); name("show"); params() }
}

private val downloadProgressDialogs = methods("Download progress dialogs") {
    literals(getResourceId(ResourceType.STRING, "offline_stream_selection_waiting"))
    calls { owner(PROGRESS_DIALOG); name("show"); params() }
}.points { invokeVirtual { owner(PROGRESS_DIALOG); name("show"); params() } }

@Suppress("unused")
val glassMenusPatch = patch(YouTubePatchStrings.glassMenus) {
    description(YouTubePatchStrings.glassMenusDescription)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(settingsPatch, sharedResourceIdPatch, drawableColorHookPatch, snackBarComponentsPatch)

    settings(youtubeSettings, glassMenusSettings(YouTubeSettingsPages.general, includeSnackbars = true))

    execute {
        installGlassMenusHooks()
        BottomUiContainerFingerprint.points {
            invokeVirtual { name("addView"); params("Landroid/view/View;") }
        }.forEach {
            captureArgumentAs("snackbar", 1).after { GlassMenusPatch.onSnackbar(capture("snackbar")) }
        }
        playerSheetContentViews.all.forEach { sheet ->
            sheet.after { GlassMenusPatch.markLandscapePlayerSheetView(result) }
        }
        addToPlaylistView.after { GlassMenusPatch.onAddToPlaylistView(result) }
        popupWindowFlyouts.points {
            invokeVirtual {
                owner("Landroid/widget/PopupWindow;"); name("showAtLocation")
                params("Landroid/view/View;", "I", "I", "I")
            }
        }.forEach {
            captureArgumentAs("popup", 0).after { GlassMenusPatch.onPopupWindow(capture("popup")) }
        }
        touchFeedbackConstructors.points {
            invoke(Opcode.INVOKE_DIRECT) { owner(DRAWABLE); name("<init>") }
            then(within = 10) { invokeVirtual { owner(DRAWABLE); name("setCallback") } }
        }.forEach {
            previous { invoke(Opcode.INVOKE_DIRECT) { owner(DRAWABLE); name("<init>") } }
                .after { GlassMenusPatch.onWrappedDrawable(thisObject, param(0)) }
        }
        menuListPopups.points {
            invokeVirtual { owner(LIST_POPUP); name("show"); params() }
        }.forEach {
            captureArgumentAs("popup", 0).after { GlassMenusPatch.onListPopupWindow(capture("popup")) }
        }
        // AppCompat is shared with other controls: hook only the comments Sort click handler.
        val sortClicks = methods("Sort comments click") {
            name("onClick")
            params("Landroid/view/View;")
            returns("V")
            literals(getResourceId(ResourceType.ID, "sort_menu_anchor_model"), 0x800035L)
            calls { name("getTag"); params("I") }
        }
        sortClicks.points { invokeVirtual { params(); returns("V") } }.forEach {
            val show = this
            val call = show.instruction.methodRef ?: return@forEach
            val popupClass = bytecode.findClass(call.definingClass) ?: return@forEach
            val body = popupClass.method(call.name, call.proto) ?: return@forEach
            if (body.instructions.none { it.methodRef?.let { ref ->
                    ref.definingClass == "Landroid/widget/PopupWindow;" && ref.name == "showAsDropDown"
                } == true }) return@forEach
            val popupField = body.instructions.mapNotNull { it.fieldRef }
                .filter { it.definingClass == call.definingClass && it.fieldType == "Landroid/widget/PopupWindow;" }
                .distinct().singleOrNull() ?: return@forEach
            show.captureArgumentAs("receiver", 0).after {
                GlassMenusPatch.onMenuPopupWindow(capture("receiver").field(popupField))
            }
        }
        downloadProgressDialogs.forEach {
            captureArgumentAs("dialog", 0).after { GlassMenusPatch.onProgressDialogShown(capture("dialog")) }
        }
    }
}
