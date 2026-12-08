/*
 * Copyright (C) 2026 anddea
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

package app.morphe.patches.music.general.components

import app.morphe.extension.music.patches.components.bindings.LayoutComponentsFilter
import app.morphe.extension.music.patches.components.bindings.SearchSuggestionShelves
import app.morphe.extension.music.patches.general.bindings.GeneralPatch
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.patch.PatchList.HIDE_LAYOUT_COMPONENTS
import app.morphe.patches.music.utils.playservice.is_6_42_or_greater
import app.morphe.patches.music.utils.playservice.is_6_48_or_greater
import app.morphe.patches.music.utils.playservice.is_8_05_or_greater
import app.morphe.patches.music.utils.playservice.is_8_15_or_greater
import app.morphe.patches.music.utils.playservice.is_9_00_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.musicTasteBuilderShelf
import app.morphe.patches.music.utils.resourceid.playerOverlayChip
import app.morphe.patches.music.utils.resourceid.searchButton
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.resourceid.topBarMenuItemImageView
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.addLithoFilter
import app.reseam.patch.MethodsTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.ref
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val CUSTOM_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/CustomFilter;"
private const val LAYOUT_COMPONENTS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/LayoutComponentsFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val layoutComponentsPatch = patch(HIDE_LAYOUT_COMPONENTS.title) {
    description(HIDE_LAYOUT_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        lithoFilterPatch,
        sharedResourceIdPatch,
        versionCheckPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {

        // region patch for hide cast button

        // hide cast button
        classTarget("mediaRouteButtonFingerprint class") { mediaRouteButtonFingerprint.method.classDef }
            .method("setVisibility")
            .before { param(0).assign(GeneralPatch.hideCastButton(param(0))) }

        // hide floating cast banner
        playerOverlayChipFingerprint.point { literal(playerOverlayChip) }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("view")
            .after { GeneralPatch.hideCastButtonView(capture("view")) }

        // endregion

        // region patch for hide category bar

        chipCloudFingerprintMatch3.captureAs("view").after { GeneralPatch.hideCategoryBar(capture("view")) }

        // endregion

        // region patch for hide floating button

        floatingButtonFingerprint.point { }.after {
            whenTrue(GeneralPatch.hideFloatingButton()) { returnVoid() }
        }

        // endregion

        // region patch for hide history button

        listOf(
            HistoryMenuItemFingerprint,
            // 9.40: offline-tab menu has a different shape (history setVisible is the 3rd call), use fallback fingerprint
            HistoryMenuItemOfflineTabFingerprint.singleOr(HistoryMenuItemOfflineTabV940Fingerprint),
        ).forEach {
            it.historyMenuItemSetVisible().captureArgumentAs("visible", 1).before {
                capture("visible").assign(GeneralPatch.hideHistoryButton(capture("visible")))
            }
        }

        // endregion

        // region patch for hide notification button

        if (is_6_42_or_greater) {
            topBarMenuItemImageViewFingerprint.hookViewAfterLiteral(topBarMenuItemImageView) {
                GeneralPatch.hideNotificationButton(it)
            }
        }

        // endregion

        // region patch for hide search button

        searchActionViewFingerprint.hookViewAfterLiteral(searchButton) { GeneralPatch.hideSearchButton(it) }

        // endregion

        // region patch for hide sound search button

        if (is_6_48_or_greater) {
            if (is_8_05_or_greater) {
                soundSearchFingerprint.before {
                    whenTrue(GeneralPatch.hideSoundSearchButton()) { returnVoid() }
                }
            } else {
                soundSearchLegacyFingerprint.point { literal(SOUND_SEARCH_BUTTON_FEATURE_FLAG) }
                    .insertLiteralOverride(GeneralPatch.hideSoundSearchButtonFlag)
            }
        }

        // endregion

        // region patch for hide tap to update button

        if (!is_8_15_or_greater) {
            contentPillFingerprint.before {
                whenTrue(GeneralPatch.hideTapToUpdateButton()) { returnVoid() }
            }
        }

        // endregion

        // region patch for hide taste builder

        tasteBuilderConstructorFingerprint.hookViewAfterLiteral(musicTasteBuilderShelf) {
            GeneralPatch.hideTasteBuilder(it)
        }

        // 9.40: synthetic bind method has different access flags, fall back to the 9.40 fingerprint
        tasteBuilderSyntheticFingerprint.singleOr(tasteBuilderSyntheticV940Fingerprint)
            .point { opcode(Opcode.IF_NEZ); then { opcode(Opcode.IGET_OBJECT) } }
            .previous { opcode(Opcode.IF_NEZ) }
            .captureArgumentAs("visible", 0, "Z")
            .before { capture("visible").assign(bool(false)) }

        // endregion

        // region patch for hide tooltip content

        tooltipContentViewFingerprint.alwaysReturn()

        // endregion

        // region patch for hide voice search button

        searchBarFingerprint.points { invokeVirtual { name("setVisibility") } }.all.last()
            .redirectTo(GeneralPatch.hideVoiceSearchButton)

        // endregion

        addLithoFilter(CUSTOM_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(LAYOUT_COMPONENTS_FILTER_CLASS_DESCRIPTOR)

        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_custom_filter")
        rows.addTextPreference(CategoryType.GENERAL, "revanced_custom_filter_strings")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_button_shelf")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_carousel_shelf")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_cast_button")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_category_bar")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_floating_button")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_history_button")
        if (is_6_42_or_greater) {
            rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_notification_button")
        }
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_samples_shelf")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_search_button")
        if (is_6_48_or_greater) {
            rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_sound_search_button")
        }
        if (!is_8_15_or_greater) {
            rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_tap_to_update_button")
        }
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_voice_search_button")
        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_hide_playlist_card_shelf")

        // region hide 'You may also like' section in search
        // Older search pages use a different renderer and do not expose these shelf fields.
        if (is_9_00_or_greater) {
            hideYouMayAlsoLikeSection()
            rows.addSwitchPreference(CategoryType.GENERAL, "revanced_music_hide_you_may_also_like_section")
        }
        // endregion

        rows.addSwitchPreference(CategoryType.GENERAL, "revanced_music_hide_your_downloads_shelf")

        HIDE_LAYOUT_COMPONENTS.markIncluded()

    }
}

private fun MethodsTarget.singleOr(fallback: MethodTarget) = if (all.isEmpty()) fallback else single()

private fun PointsTarget.singleOr(fallback: MethodTarget) = if (all.isEmpty()) fallback else single().method

/** Hands the view the method reads right after loading the resource id [literal] to [hook]. */
private fun MethodTarget.hookViewAfterLiteral(
    literal: Long,
    hook: CodeScope.(view: ValueRef) -> Unit,
) = point { literal(literal) }
    .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
    .captureAs("view")
    .after { hook(capture("view")) }

/**
 * Each shelf item holds one renderer: a search history entry, a suggested search,
 * or another renderer used outside the search page.
 */
private fun PatchRuntime.hideYouMayAlsoLikeSection() {
    val shelfItemsField = MusicShelfItemsFingerprintMatch0.field()
    val searchHistoryField = MusicShelfItemsFingerprintMatch2.field()
    val suggestedSearchField = MusicShelfItemsFingerprintMatch4.field()
    val shelfType = shelfItemsField.owner
    val shelfItemType = searchHistoryField.owner
    val protoListType = shelfItemsField.type
    val protoListMutableCopy = requireNotNull(bytecode.findClass(protoListType)).methods
        .single { it.returnType == protoListType && it.parameterTypes == listOf("I") }

    // The section list wrapper converts a section list item to its renderer.
    val sectionListWrapperInit = requireNotNull(SearchSuggestionsRenderFingerprintMatch1.instruction.methodRef)
    val sectionListType = sectionListWrapperInit.parameterTypes.first()
    val sectionListItemType = requireNotNull(bytecode.findClass(sectionListWrapperInit.definingClass)).methods
        .single { it.returnType == "Lj$/util/Optional;" && it.parameterTypes.size == 1 && it.parameterTypes[0].startsWith("L") }
        .parameterTypes.first()

    val sectionListItemShelfField = requireNotNull(bytecode.findClass(sectionListItemType)).fields
        .first { it.fieldType == shelfType }.ref
    val sectionListContentsFields = requireNotNull(bytecode.findClass(sectionListType)).fields
        .filter { !AccessFlags.STATIC.isSet(it.accessFlags) && it.fieldType == protoListType }
        .map { it.ref }

    SearchSuggestionShelves.shelfItems.implement {
        whenInstanceOf(param(0), sectionListItemType) {
            val shelf = param(0).cast(sectionListItemType).field(sectionListItemShelfField)
            whenNotNull(shelf) { returnValue(shelf.field(shelfItemsField).cast("Ljava/util/List;")) }
        }
        returnNull()
    }
    SearchSuggestionShelves.isSuggestedSearch.implement {
        val item = param(0).cast(shelfItemType)
        whenNotNull(item.field(searchHistoryField)) { returnFalse() }
        whenNull(item.field(suggestedSearchField)) { returnFalse() }
        returnTrue()
    }
    SearchSuggestionShelves.mutableCopy.implement {
        val copy = param(0).cast(protoListType)
            .callInterface(protoListType, protoListMutableCopy.name, protoListMutableCopy.proto, param(1))
        returnValue(copy.cast("Ljava/util/List;"))
    }
    SearchSuggestionShelves.removeSuggestedSearchShelves.implement {
        val sectionList = param(0).cast(sectionListType)
        sectionListContentsFields.forEach { field ->
            val contents = sectionList.field(field).cast("Ljava/util/List;")
            sectionList.set(field, LayoutComponentsFilter.removeSuggestedSearchShelves(contents).cast(protoListType))
        }
        returnVoid()
    }

    // Removes the 'You may also like' shelf from the section list, if enabled.
    SearchSuggestionsRenderFingerprintMatch1.captureArgumentAs("sectionList", 1).before {
        LayoutComponentsFilter.removeYouMayAlsoLikeSection(
            thisObject.fieldOfType("Landroid/support/v7/widget/RecyclerView;"),
            capture("sectionList"),
        )
    }
}
