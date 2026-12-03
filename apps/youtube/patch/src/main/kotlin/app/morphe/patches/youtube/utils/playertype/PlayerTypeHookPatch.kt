/* Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03. */

package app.morphe.patches.youtube.utils.playertype

import app.morphe.extension.youtube.patches.utils.bindings.PlayerTypeHookPatch
import app.morphe.extension.youtube.shared.bindings.RootView
import app.morphe.extension.youtube.shared.bindings.RootViewFields
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.hookConstructors
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.youtube.utils.playservice.is_21_41_or_greater
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.extension.Constants.SHARED_PATH
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.resourceid.reelWatchPlayer
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val EXTENSION_ROOT_VIEW_TOOLBAR_INTERFACE =
    "$SHARED_PATH/RootView${'$'}AppCompatToolbarPatchInterface;"

private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/LayoutReloadObserverFilter;"

val playerTypeHookPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        morpheOrderPatch,
        sharedResourceIdPatch,
        lithoFilterPatch,
        legacyPlayerStatePatch,
    )

    execute {

        // region patch for set ad progress text visibility

        adProgressTextViewVisibilityFingerprint.points {
            invokeVirtual {
                owner("Lcom/google/android/libraries/youtube/ads/player/ui/AdProgressTextView;")
                name("setVisibility")
                params("I")
                returns("V")
            }
        }.all.last().captureArgumentAs("visibility", 1).before {
            RootView.setAdProgressTextVisibility(capture("visibility"))
        }

        // endregion

        // region patch for set context

        componentHostFingerprint.point {
            opcode(Opcode.IGET_OBJECT)
            field { type("Landroid/content/Context;") }
        }.captureAs("context").after {
            RootView.setContext(capture("context"))
        }

        // endregion

        // region patch for set player type

        val PlayerOverlaysSetPlayerTypeFingerprint = method("PlayerOverlaysSetPlayerTypeFingerprint") {
            exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            returns("V")
            params(PlayerTypeEnumFingerprint.descriptor)
            custom {
                if (is_21_41_or_greater) {
                    owner == "Lcom/google/android/apps/youtube/app/player/YouTubePlayerViewNotForReflection;"
                } else owner.endsWith("/YouTubePlayerOverlaysLayout;")
            }
        }

        addInMorpheOrder(PlayerOverlaysSetPlayerTypeFingerprint, PlayerTypeHookPatch.setPlayerType) {
            PlayerOverlaysSetPlayerTypeFingerprint.before { PlayerTypeHookPatch.setPlayerType(param(0)) }
        }

        // endregion

        // region patch for set shorts player state

        reelWatchPagerFingerprint.point { literal(reelWatchPlayer) }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("view")
            .after { PlayerTypeHookPatch.onShortsCreate(capture("view")) }

        // endregion

        // region patch for set video state

        val controlStateType = method("controlStateType") {
            exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            params()
            returns("Ljava/lang/String;")
            strings("videoState", "isBuffering")
        }

        val dynamicVideoStateFingerprint = method("dynamicVideoStateFingerprint") {
            returns("V")
            exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            params(controlStateType.owner)
            if (is_21_41_or_greater) {
                accesses { owner(controlStateType.owner) }
                literals(getResourceId(ResourceType.STRING, "accessibility_play"),
                    getResourceId(ResourceType.STRING, "accessibility_pause"))
            } else {
                opcodeSequence(Opcode.IF_EQZ, Opcode.IGET_OBJECT, Opcode.IGET_OBJECT, Opcode.IF_NE)
                custom {
                    instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "equals" }
                }
            }
        }

        val videoStateField = if (is_21_41_or_greater) dynamicVideoStateFingerprint.point {
            opcode(Opcode.IGET_OBJECT)
            field { owner(controlStateType.owner) }
        }.field() else dynamicVideoStateFingerprint.point {
            opcode(Opcode.IF_EQZ)
            then { opcode(Opcode.IGET_OBJECT) }
            then { opcode(Opcode.IGET_OBJECT) }
            then { opcode(Opcode.IF_NE) }
        }.previous { opcode(Opcode.IGET_OBJECT) }.previous { opcode(Opcode.IGET_OBJECT) }.field()

        dynamicVideoStateFingerprint.before {
            whenNotNull(param(0)) {
                PlayerTypeHookPatch.setVideoState(param(0).field(videoStateField))
            }
        }

        // endregion

        // region patch for hook browse id

        val browseIdClassField = browseIdClassFingerprint.point { string("VL") }.previous { }.field()
        val browseIdClass = classTarget("browseIdClass") {
            requireNotNull(bytecode.findClass(browseIdClassField.owner)) { "Could not find browseId class" }
        }
        val browseIdField = methodTarget("browseIdClassConstructor") {
            browseIdClass.classDef.directMethods.first { it.name == "<init>" }
        }
            .point { opcode(Opcode.IPUT_OBJECT) }
            .field()

        RootViewFields.browseId.implement {
            returnValue(param(0).cast(browseIdClass.descriptor).field(browseIdField))
        }
        browseIdClass.hookConstructors(RootView.setBrowseIdClass)

        // endregion

        // region patch for hook search bar

        val searchQueryField = searchQueryClassFingerprint
            .point { invokeVirtual { owner("Ljava/lang/String;"); name("isEmpty"); params(); returns("Z") } }
            .previous { }
            .field()
        val searchQueryClass = classTarget("searchQueryClass") {
            requireNotNull(bytecode.findClass(searchQueryField.owner)) { "Could not find searchQuery class" }
        }

        RootViewFields.searchQuery.implement {
            returnValue(param(0).cast(searchQueryClass.descriptor).field(searchQueryField))
        }
        searchQueryClass.hookConstructors(RootView.setSearchQueryClass)

        // endregion

        // region patch for hook back button visibility

        toolbarLayoutFingerprint.point {
            checkCast("Lcom/google/android/apps/youtube/app/ui/actionbar/MainCollapsingToolbarLayout;")
        }.captureAs("toolbar", "Landroid/widget/FrameLayout;").after {
            RootView.setToolbar(capture("toolbar"))
        }

        // Add interface for extensions code to call obfuscated methods.
        // Resolved before the bridge is added, which has the same shape.
        val toolbarIconMethod = appCompatToolbarBackButtonFingerprint.method
        val toolbarIcon = methodTarget("toolbarIcon") { toolbarIconMethod }
        val toolbarClass = classTarget("appCompatToolbarClass") { toolbarIconMethod.classDef }
        toolbarClass.classDef.addInterface(EXTENSION_ROOT_VIEW_TOOLBAR_INTERFACE)
        toolbarClass.addMethod(
            "patch_getToolbarIcon",
            "()Landroid/graphics/drawable/Drawable;",
            AccessFlags.PUBLIC or AccessFlags.FINAL,
        ) {
            returnValue(thisObject.call(toolbarIcon))
        }

        // endregion

        addLithoFilter(FILTER_CLASS_DESCRIPTOR)

    }
}
