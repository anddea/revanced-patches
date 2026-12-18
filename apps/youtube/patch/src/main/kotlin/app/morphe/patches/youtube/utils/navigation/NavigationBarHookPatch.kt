/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.navigation

import app.morphe.extension.youtube.shared.bindings.NavigationBar
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_03_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_43_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.field
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.Instruction

private const val EXTENSION_TOOLBAR_INTERFACE =
    $$"Lapp/morphe/extension/youtube/shared/NavigationBar$AppCompatToolbarPatchInterface;"

private val bottomBarContainerHooks
    get() = if (is_20_03_or_greater) {
        InitializeBottomBarContainerFingerprintMatch1
    } else {
        legacyInitializeBottomBarContainerFingerprint.point {
            opcode(Opcode.INVOKE_VIRTUAL)
            invokeVirtual { owner("Landroid/view/View;"); name("addOnLayoutChangeListener") }
        }
    }

/** Calls [hook] with the view of each navigation tab once it is created. */
fun hookNavigationButtonCreated(hook: ExtMethod) =
    NavigationBar.navigationTabCreatedCallback.target.before { call(hook, param(0), param(1)) }

val navigationBarHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        versionCheckPatch,
        morpheOrderPatch,
        playerTypeHookPatch,
        resourceMappingPatch,
        sharedResourceIdPatch,
    )

    execute {
        resources.copyResources("youtube/navigationbuttons", "drawable", "revanced_fill_bell_cairo_black_24.xml")

        fun MethodTarget.addHook(hook: ExtMethod, insertPredicate: Instruction.() -> Boolean) =
            points { where(insertPredicate) }.all
                .also { check(it.isNotEmpty()) { "Could not find insert indexes" } }
                .forEach { tab -> tab.next { resultOf() }.captureAs("value").after { call(hook, capture("value")) } }

        fun callsSignatureOf(tabCreator: MethodTarget): Instruction.() -> Boolean = {
            methodRef?.let { it.name == tabCreator.name && it.proto == tabCreator.proto } == true
        }

        fun MethodTarget.addTabHooks(navigationEnumClass: String) {
            // Hook the current navigation bar enum value. Note, the 'You' tab does not have an enum value.
            addHook(NavigationBar.setLastAppNavigationEnum) {
                opcode == Opcode.INVOKE_STATIC && methodRef?.definingClass == navigationEnumClass
            }

            // Hook the creation of navigation tab views.
            if (!is_21_43_or_greater) {
                addHook(NavigationBar.navigationTabLoaded, callsSignatureOf(PivotBarButtonsCreateDrawableViewFingerprint))
            }

            if (is_20_21_or_greater && !is_20_28_or_greater) {
                addHook(NavigationBar.navigationTabLoaded, callsSignatureOf(PivotBarButtonsCreateResourceIntViewFingerprint))
            }

            addHook(
                NavigationBar.navigationImageResourceTabLoaded,
                callsSignatureOf(PivotBarButtonsCreateResourceStyledViewFingerprint),
            )
        }

        if (is_20_03_or_greater) {
            InitializeButtonsFingerprint.addTabHooks(NavigationEnumFingerprint.descriptor)
            hookNavigationTabSelected()

            YouTubeMainActivityOnBackPressedFingerprint.before {
                NavigationBar.onBackPressed(thisObject.cast("Landroid/app/Activity;"))
            }

            ActionBarSearchResultsFingerprintMatch1.captureArgumentAs("view", 0).before {
                NavigationBar.searchBarResultsViewLoaded(capture("view"))
            }

            ToolbarLayoutFingerprintMatch1.captureAs("toolbar", "Landroid/widget/FrameLayout;").after {
                NavigationBar.setToolbar(capture("toolbar"))
            }

            // Resolved before the bridge is added, which has the same shape.
            val toolbarIconMethod = AppCompatToolbarBackButtonFingerprint.method
            val toolbarIcon = methodTarget("toolbarIcon") { toolbarIconMethod }
            val toolbarClass = classTarget("appCompatToolbarClass") { toolbarIconMethod.classDef }
            toolbarClass.classDef.addInterface(EXTENSION_TOOLBAR_INTERFACE)
            toolbarClass.addMethod(
                "patch_getNavigationIcon",
                "()Landroid/graphics/drawable/Drawable;",
                AccessFlags.PUBLIC or AccessFlags.FINAL,
            ) {
                returnValue(thisObject.call(toolbarIcon))
            }

            bottomBarContainerHooks.index

            val cairoNotificationEnum = ImageEnumConstructorFingerprintMatch1.field("cairoNotificationEnum")
            val enumMapPuts = SetEnumMapFingerprintMatch2.all
            if (enumMapPuts.isEmpty()) {
                hookNavigationIconMap(cairoNotificationEnum, NavigationBar.withCairoNotificationFilledIcon)
            } else {
                enumMapPuts.forEach { put ->
                    put.captureArgumentAs("enumMap", 0).after {
                        NavigationBar.setCairoNotificationFilledIcon(capture("enumMap"), staticField(cairoNotificationEnum))
                    }
                }
            }
        } else {
            legacyInitializeButtonsFingerprint.addTabHooks(legacyNavigationEnumFingerprint.owner)
            hookNavigationTabSelected()

            bottomBarContainerHooks.index
        }
    }
}

private fun hookNavigationTabSelected() =
    PivotBarButtonsViewSetSelectedFingerprintMatch0
        .captureArgumentAs("view", 0, "Landroid/view/View;")
        .captureArgumentAs("selected", 1)
        .after { NavigationBar.navigationTabSelected(capture("view"), capture("selected")) }

fun addBottomBarContainerHook(hook: ExtMethod) {
    val point = bottomBarContainerHooks
    addInMorpheOrder(point.method, hook) {
        point.captureArgumentAs("bottomBarContainer", 0, "Landroid/view/View;").before {
            call(hook, capture("bottomBarContainer"))
        }
    }
}
