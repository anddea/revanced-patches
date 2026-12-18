/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Hoàng Gia Bảo (https://github.com/YT-Advanced)
 * - ILoveOpenSourceApplications (https://github.com/ILoveOpenSourceApplications)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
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
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.music.flyoutmenu.components

import app.morphe.extension.music.patches.flyout.bindings.FlyoutPatch
import app.morphe.patches.music.actionbar.components.actionBarComponentsPatch
import app.morphe.patches.music.interaction.downloads.OfflineUpsellRequestFingerprint
import app.morphe.patches.music.interaction.downloads.offlineUpsellCommandFingerprint
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.music.utils.flyoutmenu.flyoutMenuHookPatch
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.patch.PatchList.FLYOUT_MENU_COMPONENTS
import app.morphe.patches.music.utils.playservice.is_6_36_or_greater
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.endButtonsContainer
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.resourceid.trimSilenceSwitch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.utils.videotype.videoTypeHookPatch
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.music.utils.playservice.is_9_43_or_greater
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point

private val resourceFileArray = arrayOf(
    "yt_bold_play_arrow_half_circle_black_24.png",
    "yt_outline_play_arrow_half_circle_black_24.png",
)

internal val flyoutMenuComponentsResourcePatch = patch {
    execute {
        arrayOf("xxxhdpi", "xxhdpi", "xhdpi", "hdpi", "mdpi").forEach { density ->
            resources.copyResources("music/flyout", "drawable-$density", *resourceFileArray)
        }
        resources.copyResources("music/flyout", "drawable", "yt_bold_youtube_logo_icon_vd_theme_24.xml")
    }
}

private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/PlayerFlyoutMenuFilter;"
private const val EXTENSION_PROTOCOL_BUFFER_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/flyout/FlyoutPatch$ProtocolBufferFieldInterface;"

/**
 * Matches the shared command resolver used by Music's flyout menu actions.
 */
private val FlyoutCommandResolverFingerprint = method("FlyoutCommandResolverFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC or AccessFlags.FINAL)
    returns("Z")
    paramsLike("L", "L", "Ljava/util/Map;")
    strings("CommandResolver threw exception during resolution")
}

private val rows = SettingsRows()

@Suppress("unused")
val flyoutMenuComponentsPatch = patch(FLYOUT_MENU_COMPONENTS.title) {
    description(FLYOUT_MENU_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        morpheOrderPatch,
        fixProtoLibraryPatch,
        actionBarComponentsPatch,
        settingsPatch,
        flyoutMenuComponentsResourcePatch,
        flyoutMenuHookPatch,
        lithoFilterPatch,
        sharedResourceIdPatch,
        versionCheckPatch,
        videoInformationPatch,
        videoTypeHookPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        // region patch for override download button in flyout menu

        if (is_7_25_or_greater) {
            // Accounts offered Premium get an upsell command from the Download option instead.
            offlineUpsellCommandFingerprint(OfflineUpsellRequestFingerprint.owner).before {
                whenTrue(FlyoutPatch.offlineUpsellOnClick(param(0))) { returnVoid() }
            }

            // Expose the command's serialized protobuf so the flyout video ID can be resolved.
            requireNotNull(bytecode.findClass(FlyoutCommandResolverFingerprint.parameterTypes[1]))
                .addInterface(EXTENSION_PROTOCOL_BUFFER_INTERFACE)

            addInMorpheOrder(FlyoutCommandResolverFingerprint, FlyoutPatch.commandResolverOnClick) {
                FlyoutCommandResolverFingerprint.before {
                    whenTrue(
                        FlyoutPatch.commandResolverOnClick(param(1).cast(EXTENSION_PROTOCOL_BUFFER_INTERFACE), param(2))
                    ) { returnTrue() }
                }
            }

            // Replace the Premium download row before the adapter creates its views.
            installDownloadItem()
        }

        // endregion

        // region patch for disable trim silence

        val trimSilenceIncluded = trimSilenceConfigFingerprint.all.isNotEmpty()
        if (trimSilenceIncluded) {
            trimSilenceConfigFingerprint.single().point { literal(TRIM_SILENCE_FEATURE_FLAG) }
                .insertLiteralOverride(FlyoutPatch.disableTrimSilence)

            val onCheckedChangedListener = requireNotNull(
                trimSilenceSwitchFingerprint.point { literal(trimSilenceSwitch) }
                    .next { opcode(Opcode.INVOKE_DIRECT) }
                    .instruction.methodRef
            ).definingClass
            classTarget("trim silence switch listener") { requireNotNull(bytecode.findClass(onCheckedChangedListener)) }
                .method("onCheckedChanged")
                .point { invokeVirtual { returns("V"); params("Z") } }
                .callee()
                .point { opcode(Opcode.MOVE_RESULT) }
                .overrideResult { FlyoutPatch.disableTrimSilenceSwitch(it) }
        }

        // endregion

        // region patch for enable compact dialog

        if (!is_8_51_or_greater) {
            screenWidthFingerprint.point { opcode(Opcode.IF_LT) }
                .captureArgumentAs("screenWidth", 0, "I")
                .before { capture("screenWidth").assign(FlyoutPatch.enableCompactDialog(capture("screenWidth"))) }
        }

        // endregion

        // region patch for hide flyout menu components and replace menu

        if (is_9_43_or_greater) {
            // Ported from Lavin: hide at the builder, since returning from the new binder
            // alone would still leave an empty row in the menu.
            val enumCall = menuItemIconEnum.previous { opcode(Opcode.INVOKE_STATIC) }.callee()
            val iconType = menuItemIconEnum.previous { opcode(Opcode.IGET) }.field()
            val iconCall = menuItemIconEnum.previous { opcode(Opcode.IGET) }
                .previous { opcode(Opcode.INVOKE_STATIC) }.callee()
            val renderer = menuItemIconEnum.previous { opcode(Opcode.IGET_OBJECT) }.field()
            menuItemFingerprint.point {
                opcode(Opcode.IGET_OBJECT)
                field { type("Landroid/widget/FrameLayout;") }
            }.before {
                val icon = call(iconCall, thisObject.field(renderer))
                whenNotNull(icon) {
                    whenTrue(FlyoutPatch.hideComponents(call(enumCall, icon.field(iconType)))) { returnVoid() }
                }
            }
            menuItemIconFingerprint.point { checkCast("Landroid/widget/TextView;") }
                .captureAs("textView")
                .next { invokeDirect { returns("Landroid/widget/ImageView;") } }
                .next { resultOf() }.captureAs("imageView")
                .next { invokeStatic { params("I") } }
                .next { resultOf() }.captureAs("enum")
                .after { FlyoutPatch.replaceComponents(capture("enum"), capture("textView"), capture("imageView")) }
        } else {
            menuItemViews.captureAs("textView")
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("imageView")
                .next {
                    invokeStatic { params("I") }
                    where { methodRef?.returnType?.startsWith("L") == true }
                }
                .next { resultOf() }
                .captureAs("enum")
                .after {
                    FlyoutPatch.replaceComponents(capture("enum"), capture("textView"), capture("imageView"))
                    whenTrue(FlyoutPatch.hideComponents(capture("enum"))) { returnVoid() }
                }
        }

        touchOutsideFingerprint.point { invokeVirtual { name("setOnClickListener") } }
            .captureArgumentAs("view", 0)
            .after { FlyoutPatch.setTouchOutSideView(capture("view")) }

        endButtonsContainerFingerprint.point { literal(endButtonsContainer) }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("view")
            .after { FlyoutPatch.hideLikeDislikeContainer(capture("view")) }

        // endregion

        // region patch for enable sleep timer

        /**
         * Forces sleep timer menu to be enabled.
         * This method may be desperate in the future.
         */
        if (sleepTimerFingerprint.all.isNotEmpty()) {
            sleepTimerFingerprint.single().after { returnTrue() }
        }

        // endregion

        addLithoFilter(FILTER_CLASS_DESCRIPTOR)

        if (!is_8_51_or_greater) {
            rows.addSwitchPreference(CategoryType.FLYOUT, "revanced_enable_compact_dialog")
        } else {
            log.warn("\"Enable compact dialog\" is not supported in this version. Use YouTube Music 8.30.54 or earlier.")
        }
        if (trimSilenceIncluded) {
            rows.addSwitchPreference(CategoryType.FLYOUT, "revanced_disable_trim_silence")
        }
        if (is_6_36_or_greater) {
            rows.addSwitchPreference(CategoryType.FLYOUT, "revanced_hide_flyout_menu_3_column_component")
        }
        listOf(
            "like_dislike",
            "add_to_queue",
            "captions",
            "delete_playlist",
            "dismiss_queue",
            "download",
        ).forEach { rows.addSwitchPreference(CategoryType.FLYOUT, "revanced_hide_flyout_menu_$it") }
        rows.addSwitchPreference(CategoryType.MISC, "revanced_external_downloader_flyout_menu")
        listOf(
            "edit_playlist",
            "go_to_album",
            "go_to_artist",
            "go_to_episode",
            "go_to_podcast",
            "help",
            "not_interested",
            "pin_to_speed_dial",
            "unpin_from_speed_dial",
            "taste_match",
            "play_next",
            "quality",
            "remove_from_library",
            "remove_from_playlist",
            "report",
            "save_episode_for_later_save_to_library",
            "save_to_playlist",
            "share",
            "shuffle_play",
            "sleep_timer",
            "start_radio",
            "stats_for_nerds",
            "subscribe",
            "view_song_credit",
        ).forEach { rows.addSwitchPreference(CategoryType.FLYOUT, "revanced_hide_flyout_menu_$it") }
        listOf(
            "dismiss_queue",
            "dismiss_queue_continue_watch",
            "report",
            "report_only_player",
        ).forEach { rows.addSwitchPreference(CategoryType.FLYOUT, "revanced_replace_flyout_menu_$it") }

        FLYOUT_MENU_COMPONENTS.markIncluded()

    }
}
