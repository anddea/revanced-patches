/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.feed.flyoutmenu

import app.morphe.extension.youtube.patches.feed.bindings.FeedPatch
import app.morphe.patches.youtube.utils.bottomSheetMenuItemBuilderFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_FEED_FLYOUT_MENU
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val feedFlyoutMenuPatch = patch(HIDE_FEED_FLYOUT_MENU.title) {
    description(HIDE_FEED_FLYOUT_MENU.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        sharedResourceIdPatch,
        settingsPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region patch for phone

        bottomSheetMenuItemBuilderFingerprint.point {
            invokeStatic { paramCount(1); returns("Ljava/lang/CharSequence;") }
        }.next { resultOf() }.captureAs("menuTitle").after {
            capture("menuTitle").assign(FeedPatch.hideFlyoutMenu(capture("menuTitle")))
        }

        // endregion

        // region patch for tablet

        ContextualMenuItemBuilderFingerprintMatch2
            .captureArgumentAs("menuTextView", 0)
            .captureArgumentAs("menuTitle", 1)
            .after { FeedPatch.hideFlyoutMenuTextView(capture("menuTextView"), capture("menuTitle")) }

        // endregion

        // The list popup menu ignores the zero height of a hidden item and only keeps its text hidden,
        // so the filtered items are left out of the items of the popup menus instead.
        // The items of the menu are filtered after they are resolved, as an item of the menu,
        // such as a conditional item, can be replaced by another item.
        val menuItemTitle = ContextualMenuItemBuilderFingerprintMatch0.callee()
        val menuItemType = checkNotNull(MenuItemListBuilderFingerprintMatch4.instruction.typeRef)
        check(menuItemTitle.parameterTypes.first() == menuItemType) {
            "Unexpected menu item title method: ${menuItemTitle.descriptor}"
        }

        val menuItemClass = klass(menuItemType)
        menuItemClass.classDef.addInterface(FeedPatch.FlyoutMenuItem.descriptor)
        menuItemClass.addMethod("patch_getFlyoutMenuItemTitle", "()Ljava/lang/CharSequence;") {
            returnValue(call(menuItemTitle, thisObject))
        }

        MenuItemListBuilderFingerprintMatch7.captureArgumentAs("menuItems", 1).before {
            capture("menuItems").assign(FeedPatch.hideFlyoutMenuItems(capture("menuItems")))
        }

        ActionBarMenuBuilderFingerprintMatch2.let { add ->
            val menuItem = add.captureArgumentAs("menu", 0)
                .captureArgumentAs("menuItemId", 2)
                .captureArgumentAs("menuTitle", 4)
            val afterAdd = if (add.method.method.instructions.getOrNull(add.index + 1)?.opcode == Opcode.MOVE_RESULT_OBJECT) {
                menuItem.next { resultOf() }
            } else {
                menuItem
            }
            afterAdd.after {
                FeedPatch.hideFlyoutMenuActionBar(capture("menu"), capture("menuItemId"), capture("menuTitle"))
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: FEED",
                "SETTINGS: HIDE_FEED_FLYOUT_MENU"
            )
        )
        HIDE_FEED_FLYOUT_MENU.markIncluded()

        // endregion

    }
}
