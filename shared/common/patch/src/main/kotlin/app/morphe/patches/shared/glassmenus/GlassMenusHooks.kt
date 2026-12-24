/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/5107
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.glassmenus

import app.morphe.extension.shared.patches.glassmenus.bindings.GlassMenusPatch
import app.morphe.extension.shared.settings.GlassMenusSettings
import app.morphe.extension.shared.settings.SharedPreferenceIcons
import app.morphe.extension.shared.settings.SharedSettingsStrings
import app.morphe.patches.shared.drawable.addDrawableColorObserver
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.onEnabled
import app.reseam.patch.settings.section

private val bottomSheetLayout = method("Material bottom sheet dialog layout") {
    returns("V")
    literals(getResourceId(ResourceType.LAYOUT, "design_bottom_sheet_dialog"))
}

private val fragmentDialogStart = methods("Dialog fragment onStart") {
    returns("V")
    params()
    calls { owner("Landroid/app/Dialog;"); name("show"); params(); returns("V") }
    calls { owner("Landroid/app/Dialog;"); name("getWindow") }
    calls { owner("Landroid/view/Window;"); name("getDecorView") }
}

fun glassMenusSettings(parent: SettingsPage, includeSnackbars: Boolean = false) = section(
    SettingsPage(
        "revanced_glass_menus_screen",
        SharedSettingsStrings.revancedGlassMenusScreenTitle,
        parent = parent,
        order = 20,
        icon = SharedPreferenceIcons.icon("revanced_glass_menus_screen"),
    ),
    GlassMenusSettings.glassMenus,
    GlassMenusSettings.glassMenusOpacity,
    GlassMenusSettings.glassMenusBlur,
    GlassMenusSettings.glassMenusDim,
    GlassMenusSettings.glassMenusVideoTint,
    GlassMenusSettings.glassMenusVideoRate,
).let { if (includeSnackbars) it.copy(settings = it.settings + GlassMenusSettings.glassSnackbars) else it }

fun PatchRuntime.installGlassMenusHooks() {
    classTarget("Material bottom sheet dialog") { bottomSheetLayout.method.classDef }
        .method("onAttachedToWindow").before {
            GlassMenusPatch.onBottomSheetDialog(thisObject)
        }
    classTarget("Material bottom sheet dialog") { bottomSheetLayout.method.classDef }
        .method("onStart").before { GlassMenusPatch.onBottomSheetStarting(thisObject) }
    val dialogShown = fragmentDialogStart.points {
        invokeVirtual { owner("Landroid/app/Dialog;"); name("show") }
        then(within = 5) { invokeVirtual { owner("Landroid/app/Dialog;"); name("getWindow") } }
        then(within = 5) { invokeVirtual { owner("Landroid/view/Window;"); name("getDecorView") } }
    }.single()
        .previous { invokeVirtual { owner("Landroid/app/Dialog;"); name("getWindow") } }
        .previous { invokeVirtual { owner("Landroid/app/Dialog;"); name("show") } }
    dialogShown.captureArgumentAs("dialog", 0).before {
        GlassMenusPatch.onDialogBeforeShow(capture("dialog"))
    }
    dialogShown.captureArgumentAs("dialog", 0).after {
        GlassMenusPatch.onDialogShown(capture("dialog"))
    }

    onEnabled(GlassMenusSettings.glassMenus) { returnValue(GlassMenusPatch.isSupported()) }
    enabledWhile(GlassMenusSettings.glassSnackbars, GlassMenusSettings.glassMenus)
    enabledWhile(GlassMenusSettings.glassMenusOpacity, GlassMenusSettings.glassMenus)
    enabledWhile(GlassMenusSettings.glassMenusBlur, GlassMenusSettings.glassMenus)
    enabledWhile(GlassMenusSettings.glassMenusDim, GlassMenusSettings.glassMenus)
    enabledWhile(GlassMenusSettings.glassMenusVideoTint, GlassMenusSettings.glassMenus)
    enabledWhile(GlassMenusSettings.glassMenusVideoRate, GlassMenusSettings.glassMenus)
    addDrawableColorObserver(GlassMenusPatch.onLithoBackgroundColor)
    GlassMenusPatch.isPatchIncluded.target.alwaysReturn(true)
}
