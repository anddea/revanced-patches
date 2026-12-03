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
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.music.player.components

import app.morphe.patches.shared.descendants
import app.morphe.extension.music.patches.bindings.ChangeMiniplayerColorPatch
import app.morphe.extension.music.patches.player.bindings.PlayerPatch
import app.morphe.extension.music.utils.bindings.PlayerActions
import app.morphe.extension.music.utils.bindings.VideoUtils
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.music.utils.patch.PatchList.PLAYER_COMPONENTS
import app.morphe.patches.music.utils.pendingIntentReceiverFingerprint
import app.morphe.patches.music.utils.playservice.is_6_27_or_greater
import app.morphe.patches.music.utils.playservice.is_6_42_or_greater
import app.morphe.patches.music.utils.playservice.is_7_18_or_greater
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.playservice.is_7_29_or_greater
import app.morphe.patches.music.utils.playservice.is_8_03_or_greater
import app.morphe.patches.music.utils.playservice.is_8_05_or_greater
import app.morphe.patches.music.utils.playservice.is_8_12_or_greater
import app.morphe.patches.music.utils.playservice.is_8_51_or_greater
import app.morphe.patches.music.utils.playservice.is_9_00_or_greater
import app.morphe.patches.music.utils.playservice.is_9_15_or_greater
import app.morphe.patches.music.utils.playservice.is_9_43_or_greater
import app.morphe.patches.music.utils.playservice.is_9_39_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.colorGrey
import app.morphe.patches.music.utils.resourceid.darkBackground
import app.morphe.patches.music.utils.resourceid.miniPlayerPlayPauseReplayButton
import app.morphe.patches.music.utils.resourceid.miniPlayerViewPager
import app.morphe.patches.music.utils.resourceid.playerViewPager
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.resourceid.tapBloomView
import app.morphe.patches.music.utils.resourceid.topEnd
import app.morphe.patches.music.utils.resourceid.topStart
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.utils.videotype.videoTypeHookPatch
import app.morphe.patches.music.video.information.videoIdHook
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.comments.commentsPanelPatch
import app.morphe.patches.shared.declareIds
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.mainactivity.onStartMethod
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.shared.overrideResult
import app.reseam.patch.ClassTarget
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.patch.resourceRef
import app.reseam.patch.types.FieldRef

private const val MINIPLAYER_COLOR_INTERFACE =
    "Lapp/morphe/extension/music/patches/ChangeMiniplayerColorPatch\$MiniplayerAccess;"

private const val IMAGE_VIEW_TAG_NAME =
    "com.google.android.libraries.youtube.common.ui.TouchImageView"
private const val NEXT_BUTTON_VIEW_ID =
    "mini_player_next_button"
private const val PREVIOUS_BUTTON_VIEW_ID =
    "mini_player_previous_button"

/** Matches the TabLayout method that assigns the navigation bar background color. */
private val ChangeMiniplayerColorNavigationBarFingerprint = method("ChangeMiniplayerColorNavigationBarFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    strings("FEmusic_radio_builder")
    literals(getResourceId(ResourceType.COLOR, "ytm_color_grey_12"))
    calls { name("setBackgroundColor") }
}

private val ChangeMiniplayerColorNavigationBarFingerprintMatch2 = ChangeMiniplayerColorNavigationBarFingerprint.point {
    string("FEmusic_radio_builder")
    then(within = ANYWHERE) { literal(getResourceId(ResourceType.COLOR, "ytm_color_grey_12")) }
    then(within = ANYWHERE) { invoke { name("setBackgroundColor") } }
}

/** Matches the watch-while callback that clears the miniplayer after dismissal. */
private fun watchWhileDismissedFingerprint(musicActivityPeerClass: String) = method("watchWhileDismissedFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns("V")
    opcode(Opcode.IGET_OBJECT, Opcode.INVOKE_VIRTUAL)
    accesses { owner(musicActivityPeerClass); type("Ljava/util/concurrent/atomic/AtomicBoolean;") }
    calls { owner("Ljava/util/concurrent/atomic/AtomicBoolean;"); name("set"); params("Z"); returns("V") }
}

private fun MethodTarget.hookPlayerBackgroundColor() =
    point { opcode(Opcode.FILLED_NEW_ARRAY) }
        .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
        .captureAs("colors", "[I")
        .after { capture("colors").assign(PlayerPatch.changePlayerBackgroundColor(capture("colors"))) }

internal val playerComponentsResourcePatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        // Since YT Music v6.42.51, the resources for the next button have been removed.
        // Older bytecode looks up TOP_START / TOP_END. Use those IDs on the added views
        // without renaming public resources, which also supply attrs.xml enum symbols.
        // Newer clients keep the extension's dynamically resolved button IDs.
        if (is_6_42_or_greater) {
            insertNode(false)
        }
        insertNode(true)
    }
}

// 9.40: music_player_next/prev drawables no longer exist; pick an existing drawable.
private fun PatchRuntime.insertNode(isPreviousButton: Boolean) {
    val drawableName = if (isPreviousButton) {
        if (resources.exists("drawable", "music_player_prev")) "music_player_prev"
        else "quantum_ic_skip_previous_white_36"
    } else {
        if (resources.exists("drawable", "music_player_next")) "music_player_next"
        else "quantum_ic_skip_next_white_36"
    }
    val viewId = if (isPreviousButton) {
        if (is_8_51_or_greater) "@+id/$PREVIOUS_BUTTON_VIEW_ID" else "@id/TOP_END"
    } else {
        if (is_8_51_or_greater) "@+id/$NEXT_BUTTON_VIEW_ID" else "@id/TOP_START"
    }
    val contentDescription = if (isPreviousButton) "accessibility_previous" else "accessibility_next"
    val button = resources.declareIds(
        """
            <$IMAGE_VIEW_TAG_NAME xmlns:android="http://schemas.android.com/apk/res/android"
                android:id="$viewId"
                android:padding="@dimen/item_medium_spacing"
                android:layout_width="@dimen/remix_generic_button_size"
                android:layout_height="@dimen/remix_generic_button_size"
                android:src="@drawable/$drawableName"
                android:scaleType="fitCenter"
                android:contentDescription="@string/$contentDescription"
                style="@style/MusicPlayerButton" />
        """.trimIndent()
    )

    val playerLayouts = mutableListOf("watch_while_layout")
    if (is_9_39_or_greater) {
        // Inflated instead of the layout above when a server flag defers the player.
        playerLayouts += "watch_while_layout_player"
    }

    XmlDocument.compile(button).use { source ->
        playerLayouts.forEach { playerLayout ->
            resources.editXml("layout", playerLayout) {
                // Inject previous button before play/pause, next button as last child of mini_player.
                if (isPreviousButton) {
                    val playPause = root.descendants()
                        .first { it.hasId(resources.id("id", "mini_player_play_pause_replay_button")) }
                    val previousButton = adopt(source.root)
                    playPause.parent!!.insertBefore(previousButton, playPause)
                } else {
                    root.descendants()
                        .filter { it.hasId(resources.id("id", "mini_player")) }
                        .toList()
                        .forEach { it.appendChild(adopt(source.root)) }
                }
            }
        }
    }
}

private fun XmlElement.hasId(id: UInt?) = id != null && resourceRef(this["android:id"].orEmpty()) == id


private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/PlayerComponentsFilter;"

private const val ATOMIC_BOOLEAN = "Ljava/util/concurrent/atomic/AtomicBoolean;"

private val rows = SettingsRows()

@Suppress("unused")
val playerComponentsPatch = patch(PLAYER_COMPONENTS.title) {
    description(PLAYER_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        settingsPatch,
        playerComponentsResourcePatch,
        sharedResourceIdPatch,
        lithoFilterPatch,
        mainActivityResolvePatch,
        videoTypeHookPatch,
        commentsPanelPatch,
        videoInformationPatch,
    )

    val swipeToDismissMiniPlayerOption = boolOption(
        key = "swipeToDismissMiniPlayer",
        default = true,
        title = MusicPatchStrings.playerComponentsSwipeToDismissMiniplayer,
        description = MusicPatchStrings.playerComponentsSwipeToDismissMiniplayerDescription,
        required = true,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        // region patch for add next previous button

        /** The play / pause button lookup of this method, with the parent view it is looked up in. */
        fun MethodTarget.playPauseButtonLookup() =
            point { literal(miniPlayerPlayPauseReplayButton) }
                .next { opcode(Opcode.INVOKE_VIRTUAL) }
                .captureArgumentAs("parent", 0)

        /** Before the play / pause button is looked up, hands the view [viewId] of the same parent to [hook]. */
        fun PointTarget.hookButtonView(viewId: Long, hook: CodeScope.(view: ValueRef) -> Unit) =
            before {
                val parent = capture("parent")
                hook(parent.callVirtual(parent.type, "findViewById", "(I)Landroid/view/View;", int(viewId.toInt())))
            }

        /** The media notification button [intentString] calls a method of an app object, which the button calls too. */
        fun setIntentOnClickListener(intentString: String, setController: ExtMethod, click: ExtMethod) {
            val onClick = pendingIntentReceiverFingerprint.point { string(intentString) }
                .previous { opcode(Opcode.INVOKE_VIRTUAL) }
            val onClickReference = requireNotNull(onClick.instruction.methodRef)

            classTarget("${onClickReference.definingClass} class") {
                requireNotNull(bytecode.findClass(onClickReference.definingClass))
            }.methods("${onClickReference.definingClass} constructors") { name("<init>") }.single()
                .after { call(setController, thisObject) }
            click.implement {
                param(0).cast(onClickReference.definingClass)
                    .callVirtual(onClickReference.definingClass, onClickReference.name, onClickReference.proto)
                returnVoid()
            }
        }

        if (!is_8_51_or_greater) {
            // Hooked first: the view hooks below add calls between the button id and this call.
            mppWatchWhileLayoutFingerprint.point { literal(miniPlayerPlayPauseReplayButton) }
                .next { opcode(Opcode.INVOKE_STATIC) }
                .captureArgumentAs("views", 0)
                .before { capture("views").assign(PlayerPatch.getViewArray(capture("views"))) }

            val miniPlayerButtonLookup = miniPlayerConstructorFingerprint.playPauseButtonLookup()
            val layoutButtonLookup = mppWatchWhileLayoutFingerprint.playPauseButtonLookup()

            if (!is_6_42_or_greater) {
                nextButtonVisibilityFingerprintMatch0.next { opcode(Opcode.MOVE_RESULT) }
                    .overrideResult { PlayerPatch.addMiniPlayerNextButton(it) }
            } else {
                miniPlayerButtonLookup.hookButtonView(topStart) { PlayerPatch.setNextButtonOnClickListener(it) }
                layoutButtonLookup.hookButtonView(topStart) { PlayerPatch.setNextButtonView(it) }
                setIntentOnClickListener("YTM Next", PlayerPatch.setNextButtonController, PlayerActions.clickNextButton)
            }

            miniPlayerButtonLookup.hookButtonView(topEnd) { PlayerPatch.setPreviousButtonOnClickListener(it) }
            layoutButtonLookup.hookButtonView(topEnd) { PlayerPatch.setPreviousButtonView(it) }
            setIntentOnClickListener("YTM Previous", PlayerPatch.setPreviousButtonController, PlayerActions.clickPreviousButton)

        } else {
            // 8.51+ uses renamed watch-while classes and dispatches media key events from the extension.
            ModernMiniPlayerConstructorFingerprintMatch1.captureArgumentAs("parent", 0).before {
                PlayerPatch.setPreviousNextButtonOnClickListener(capture("parent"))
            }

            ModernMppWatchWhileLayoutFingerprintMatch1.captureArgumentAs("views", 0).before {
                capture("views").assign(PlayerPatch.setPreviousNextButton(thisObject, capture("views")))
            }
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_add_miniplayer_next_button")
        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_add_miniplayer_previous_button")

        // endregion

        // region patch for color match player, change player background and enable zen mode (635+)

        // Playback state can be null while restoring the last queue on startup. As in Morphe,
        // skip the color read in that case and let the original update finish restoring playback.

        /** Calls [ChangeMiniplayerColorPatch.setDefaultMiniplayerColor] with the color this field write stores. */
        fun PointTarget.hookDefaultMiniplayerColor() =
            captureArgumentAs("miniplayer", 0).captureArgumentAs("color", 1).before {
                ChangeMiniplayerColorPatch.setDefaultMiniplayerColor(
                    capture("miniplayer").cast(MINIPLAYER_COLOR_INTERFACE),
                    capture("color"),
                )
            }

        /**
         * Before the color update of [method] runs, stores the color of the playback state in
         * [colorField], read with [readColor], or the theme color.
         */
        fun hookMiniplayerColor(method: MethodTarget, colorField: FieldRef, readColor: CodeScope.(state: ValueRef) -> ValueRef) =
            method.points { opcode(Opcode.INVOKE_DIRECT) }.all.last().before {
                whenTrue(ChangeMiniplayerColorPatch.changeMiniplayerColor()) {
                    whenNotNull(param(0)) {
                        thisObject.set(colorField, ChangeMiniplayerColorPatch.setLastMiniplayerColor(readColor(param(0))))
                    }
                } otherwise {
                    thisObject.set(colorField, PlayerPatch.getMiniPlayerThemeColor())
                }
            }

        /** The public color update methods of [miniplayerClass] that take [parameters]. */
        fun colorUpdateMethods(miniplayerClass: ClassTarget, parameters: List<String>) =
            miniplayerClass.methods("miniplayer color updates") {
                exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
                returns("V")
                params(*parameters.toTypedArray())
            }

        if (!is_8_51_or_greater) {
            val colorStateCall = requireNotNull(switchToggleColorFingerprintMatch3.next { opcode(Opcode.INVOKE_VIRTUAL) }.instruction.methodRef)
            val colorStateField = switchToggleColorFingerprintMatch3.next { opcode(Opcode.IGET) }.field()

            // black player background
            switchToggleColorFingerprint.point { opcode(Opcode.INVOKE_DIRECT) }.callee().hookPlayerBackgroundColor()

            val defaultColorWrite = miniPlayerConstructorFingerprint.point { literal(colorGrey) }.next { opcode(Opcode.IPUT) }
            val colorField = defaultColorWrite.field().ref
            defaultColorWrite.hookDefaultMiniplayerColor()

            colorUpdateMethods(miniPlayerClass, switchToggleColorFingerprint.parameterTypes).forEach {
                hookMiniplayerColor(this, colorField) { state ->
                    state.callVirtual(colorStateCall.definingClass, colorStateCall.name, colorStateCall.proto)
                        .cast(colorStateField.owner)
                        .field(colorStateField)
                }
            }
        } else {
            // 9.40: the (state, J) color method no longer calls `state.a()` + check-cast; the color
            // ints are read from a field of the state object, and the default color field is stored
            // from a theme attribute instead of getColor. Keep the old shape first, fall back to 9.40.
            val toggleMethodParameters: List<String>
            val readColor: CodeScope.(ValueRef) -> ValueRef
            val colorField: FieldRef

            if (ModernSwitchToggleColorFingerprint.all.isNotEmpty()) {
                val colorStateCall = requireNotNull(ModernSwitchToggleColorFingerprintMatch5.instruction.methodRef)
                val colorStateField = ModernSwitchToggleColorFingerprintMatch4.field()

                val defaultColorWrite = ModernMiniPlayerConstructorFingerprint
                    .points { invoke { name("getColor") } }.all.last()
                    .next { opcode(Opcode.IPUT) }
                toggleMethodParameters = ModernSwitchToggleColorFingerprint.single().parameterTypes
                colorField = defaultColorWrite.field().ref
                defaultColorWrite.hookDefaultMiniplayerColor()
                readColor = { state ->
                    state.callVirtual(colorStateCall.definingClass, colorStateCall.name, colorStateCall.proto)
                        .cast(colorStateField.owner)
                        .field(colorStateField)
                }
            } else {
                val stateField = ModernSwitchToggleColorFieldFingerprintMatch5.field()
                val stateColorField = ModernSwitchToggleColorFieldFingerprintMatch6.field()

                toggleMethodParameters = ModernSwitchToggleColorFieldFingerprint.parameterTypes
                colorField = ModernMiniPlayerDefaultColorFieldFingerprintMatch3.field().ref
                ModernMiniPlayerDefaultColorFieldFingerprintMatch3.hookDefaultMiniplayerColor()
                readColor = { state -> state.field(stateField).field(stateColorField) }
            }

            hookMiniplayerColor(colorUpdateMethods(modernMiniPlayerClass, toggleMethodParameters).single(), colorField, readColor)

            if (is_9_15_or_greater) {
                ModernPlayerBackgroundFingerprint.hookPlayerBackgroundColor()
            }
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_change_miniplayer_color")
        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_music_change_navigation_bar_color")

        // Only the visible tab bar branch is patched. Registering the view lets
        // the extension repaint it immediately when the miniplayer color changes.
        ChangeMiniplayerColorNavigationBarFingerprintMatch2
            .captureArgumentAs("tabLayout", 0)
            .captureArgumentAs("color", 1)
            .before {
                val color = capture("color")
                ChangeMiniplayerColorPatch.registerNavigationBar(capture("tabLayout"), color)
                color.assign(ChangeMiniplayerColorPatch.overrideNavigationBarColor(color))
            }

        // The extension restores the theme color through bridges on the miniplayer.
        val miniplayerClass = if (is_8_51_or_greater) modernMiniPlayerClass else miniPlayerClass
        val resetColors = miniplayerResetColorsFingerprint(miniplayerClass.descriptor)
        val resetColorField = miniplayerResetColorsFingerprintMatch1(miniplayerClass.descriptor).field()
        miniplayerClass.classDef.addInterface(MINIPLAYER_COLOR_INTERFACE)
        miniplayerClass.addMethod("patch_setColor", "(I)V") {
            thisObject.set(resetColorField, param(0))
            returnVoid()
        }
        miniplayerClass.addMethod("patch_resetColors", "()V") {
            thisObject.call(resetColors)
            returnVoid()
        }

        videoIdHook(ChangeMiniplayerColorPatch.newVideoLoaded)

        // Clear the cached tint when the queue/miniplayer is dismissed.
        val musicActivityWidget = musicActivityWidgetFingerprint.point { literal(79500L) }
        val musicActivityPeerField = musicActivityWidget.previous { opcode(Opcode.IGET_OBJECT) }.field()

        watchWhileDismissedFingerprint(musicActivityPeerField.owner).before {
            ChangeMiniplayerColorPatch.onMiniplayerDismissed()
        }

        // Newer versions expose the empty-state method directly; older targets use the legacy handler.
        val miniplayerEmptyText = if (MiniplayerEmptyTextFingerprint.all.isNotEmpty()) {
            MiniplayerEmptyTextFingerprint.single()
        } else {
            miniPlayerDefaultTextFingerprint
        }
        miniplayerEmptyText.before {
            ChangeMiniplayerColorPatch.onMiniplayerEmpty()
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_change_player_background_color")
        rows.addTextPreference(CategoryType.PLAYER, "revanced_custom_player_background_color_primary")
        rows.addTextPreference(CategoryType.PLAYER, "revanced_custom_player_background_color_secondary")

        // endregion

        // region patch for enable thick seek bar

        var thickSeekBar = false

        if (is_7_25_or_greater) {
            val thickSeekBarFlag = thickSeekBarFeatureFlagFingerprint
            fun MethodTarget.thickSeekBarReads() =
                points { calls(thickSeekBarFlag) }.all.map { it.next { opcode(Opcode.MOVE_RESULT) } }

            val inflateReads = thickSeekBarInflateFingerprint.thickSeekBarReads()
            if (inflateReads.size > 1) {
                inflateReads.last().overrideResult { PlayerPatch.changeSeekBarPosition(it) }
                inflateReads.first().overrideResult { PlayerPatch.enableThickSeekBar(it) }
            } else if (inflateReads.isNotEmpty()) {
                inflateReads.first().overrideResult { PlayerPatch.enableThickSeekBar(it) }
            }

            if (is_7_29_or_greater) {
                thickSeekBarColorFingerprint.thickSeekBarReads().forEach {
                    it.overrideResult { PlayerPatch.enableThickSeekBar(it) }
                }
            }

            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_change_seekbar_position")

            thickSeekBar = true
        }

        // endregion

        // region patch for disable gesture in player

        mapOf(
            miniPlayerViewPager to PlayerPatch.disableMiniPlayerGesture,
            playerViewPager to PlayerPatch.disablePlayerGesture,
        ).forEach { (literal, disableGesture) ->
            val viewPagerField = playerViewPagerConstructorFingerprint.point { literal(literal) }
                .next { opcode(Opcode.IPUT_OBJECT) }
                .field().ref

            // 9.40: the view pager callbacks are no longer registered in MusicActivity.onStart();
            // that code moved to a method of the miniplayer controller class (called from onStart).
            fun Method.readsViewPager() = instructions.any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef == viewPagerField }

            val gestureMethod = if (onStartMethod.method.readsViewPager()) {
                onStartMethod
            } else {
                val registration = requireNotNull(ModernMiniPlayerConstructorFingerprint.method.classDef.methods.firstOrNull { it.readsViewPager() }) {
                    "Could not find view pager gesture registration method"
                }
                methodTarget("view pager gesture registration") { registration }
            }

            val viewPagerRead = gestureMethod.point {
                opcode(Opcode.IGET_OBJECT)
                field { owner(viewPagerField.definingClass); name(viewPagerField.name) }
            }
            val afterRegistration = viewPagerRead.next { opcode(Opcode.INVOKE_VIRTUAL) }.next { where { true } }
            viewPagerRead.before { whenTrue(call(disableGesture)) { jumpTo(afterRegistration) } }
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_disable_miniplayer_gesture")
        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_disable_player_gesture")

        // endregion

        // region patch for forced minimized player

        if (!is_8_51_or_greater) {
            minimizedPlayerFingerprintMatch2.captureArgumentAs("minimized", 0).before {
                capture("minimized").assign(PlayerPatch.enableForcedMiniPlayer(capture("minimized")))
            }
        } else {
            ModernMinimizedPlayerFingerprint.point { invokeVirtual { name("booleanValue") } }
                .next { opcode(Opcode.MOVE_RESULT) }
                .overrideResult { PlayerPatch.enableForcedMiniPlayer(it) }
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_forced_miniplayer")

        // endregion

        // region patch for enable smooth transition animation

        if (!is_8_51_or_greater) {
            if (is_8_12_or_greater) {
                overrideFeatureFlag(smoothTransitionAnimationFingerprint, SMOOTH_TRANSITION_ANIMATION_FEATURE_FLAG) {
                    PlayerPatch.enableSmoothTransitionAnimation(it)
                }

                val smoothTransitionAnimation = smoothTransitionAnimationFingerprint.single()
                method("smoothTransitionAnimationInvertedFingerprint") {
                    inClass(classTarget("smoothTransitionAnimationInvertedParentFingerprint class") {
                        smoothTransitionAnimationInvertedParentFingerprint.method.classDef
                    })
                    returns("V")
                    exactFlags(AccessFlags.PUBLIC)
                    params()
                    calls(smoothTransitionAnimation)
                }.point { calls(smoothTransitionAnimation) }
                    .next { opcode(Opcode.MOVE_RESULT) }
                    .overrideResult { PlayerPatch.enableSmoothTransitionAnimationInverted(it) }

                rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_smooth_transition_animation")
            }
        } else {
            log.warn("\"Enable smooth transition animation\" is not supported in this version. Use YouTube Music 8.30.54 or earlier.")
        }

        // endregion

        // region patch for enable swipe to dismiss miniplayer

        if (options[swipeToDismissMiniPlayerOption]) {
            if (!is_6_42_or_greater) {
                swipeToCloseFingerprint.after { returnValue(PlayerPatch.enableSwipeToDismissMiniPlayerFlag(result)) }
            } else {
                hookSwipeToDismiss()
            }

            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_swipe_to_dismiss_miniplayer")
        }

        // endregion

        // region patch for enable scroll to top in comments

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_comments_scroll_top")

        // endregion

        if (thickSeekBar) {
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_thick_seekbar")
        }

        // region patch for enable zen mode (~ 634)

        // this method is used for old player background (deprecated since YT Music v6.34.51)
        // Its class is the miniplayer of the pre-8.51 player, which 8.51+ no longer has.
        if (is_7_25_or_greater && !is_8_51_or_greater && zenModeFingerprint.all.isNotEmpty()) {
            zenModeFingerprintMatch0.captureAs("color")
                .next {
                    opcode(Opcode.INVOKE_STATIC)
                    then { opcode(Opcode.MOVE_RESULT) }
                    then { opcode(Opcode.GOTO) }
                    then { opcode(Opcode.NOP) }
                    then { opcode(Opcode.SGET_OBJECT) }
                }
                .after { capture("color").assign(PlayerPatch.enableZenMode(capture("color"))) }
        }

        if (is_7_25_or_greater) {
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_zen_mode")
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_enable_zen_mode_podcast")
        }

        // endregion

        // region patch for hide channel guideline, timestamps & emoji picker buttons

        addLithoFilter(FILTER_CLASS_DESCRIPTOR)

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_comment_channel_guidelines")

        // region patch for hide double-tap overlay filter

        arrayOf(
            darkBackground,
            tapBloomView
        ).forEach { literal ->
            quickSeekOverlayFingerprint.point { literal(literal) }
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("view")
                .after { PlayerPatch.hideDoubleTapOverlayFilter(capture("view")) }
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_double_tap_overlay_filter")

        // endregion

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_comment_timestamp_and_emoji_buttons")

        // region patch for hide information button

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_comments_information_button")

        // endregion

        // region patch for hide lyrics share button

        if (is_8_05_or_greater) {
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_lyrics_share_button")
        }

        // endregion

        // region patch for hide fullscreen share button

        remixGenericButtonFingerprintMatch3.captureAs("size", "I").after {
            capture("size").assign(PlayerPatch.hideFullscreenShareButton(capture("size")))
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_fullscreen_share_button")

        // endregion

        // region patch for hide song video toggle

        // 9.40: the presenter class has several methods (g/e/f) calling AudioVideoSwitcherToggleView.setVisibility,
        // so rewrite every call in the matched class instead of only the method picked by the fingerprint.
        // Flag 45671274 no longer exists in 9.40; the feature works through the setVisibility hook alone.
        val toggleClass = audioVideoSwitchToggleFingerprint.all.map { it.owner }.distinct().singleOrNull()
        val toggleVisibilityCalls = toggleClass?.let { owner ->
            classTarget("audioVideoSwitchToggle class") { requireNotNull(bytecode.findClass(owner)) }
                .methods("audioVideoSwitchToggle visibility setters") {
                    callsMethod { descriptor.endsWith(AUDIO_VIDEO_SWITCH_TOGGLE_VISIBILITY) }
                }
                .points("audioVideoSwitchToggle visibility calls") {
                    opcode(Opcode.INVOKE_VIRTUAL)
                    where { methodRef?.descriptor?.endsWith(AUDIO_VIDEO_SWITCH_TOGGLE_VISIBILITY) == true }
                }.all
        }.orEmpty()
        toggleVisibilityCalls.forEach { it.redirectTo(PlayerPatch.hideSongVideoToggleVisibility) }
        val songVideoToggleVisibilityHooked = toggleVisibilityCalls.isNotEmpty()

        val songVideoToggleFlagHooked = is_8_05_or_greater && audioVideoSwitchToggleFeatureFlagsFingerprint.all.isNotEmpty() &&
            overrideFeatureFlag(audioVideoSwitchToggleFeatureFlagsFingerprint, AUDIO_VIDEO_SWITCH_TOGGLE_FEATURE_FLAG) {
                PlayerPatch.hideSongVideoToggleFlag(it)
            }

        // The setting is not shown when it has no effect.
        if (!songVideoToggleVisibilityHooked && !songVideoToggleFlagHooked) {
            log.warn("\"Hide Song / Video toggle\" is not supported in this version. Use YouTube Music versions up to 9.40.")
        } else {
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_hide_song_video_toggle")
        }

        // endregion

        // region patch for remember repeat state

        // 9.40: check-casts were added between the field loads and `equals`, breaking the contiguous
        // opcode pattern of the legacy fingerprint. Fall back to matching `equals; move-result; if-nez`.
        val repeatTrackBranch = if (repeatTrackFingerprint.all.isNotEmpty()) {
            repeatTrackFingerprintMatch5
        } else {
            ModernRepeatTrackFingerprintMatch3
        }

        if (is_7_25_or_greater) {
            repeatTrackBranch.before { PlayerPatch.shuffleTracksWithDelay() }
        }
        repeatTrackBranch.captureArgumentAs("repeat", 0).before {
            capture("repeat").assign(PlayerPatch.rememberRepeatState(capture("repeat")))
        }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_remember_repeat_state")

        // endregion

        // region patch for remember shuffle state

        hookShuffleState()

        // 9.15+ has two setters of this shape; Morphe took the first in dex order, which sorts by name.
        musicPlaybackControlsFingerprint.all.minBy { it.name }.before { PlayerPatch.shuffleTracks() }

        rows.addSwitchPreference(CategoryType.PLAYER, "revanced_remember_shuffle_state")

        // endregion

        // region patch for restore old comments popup panels

        var restoreOldCommentsPopupPanel = false

        if (is_6_27_or_greater && !is_7_18_or_greater) {
            overrideFeatureFlag(oldEngagementPanelFingerprint, OLD_ENGAGEMENT_PANEL_FEATURE_FLAG) {
                PlayerPatch.restoreOldCommentsPopUpPanelsFlag(it)
            }
            restoreOldCommentsPopupPanel = true
        } else if (is_7_18_or_greater && !is_9_15_or_greater) {

            // region disable player from being pushed to the top when opening a comment

            val callableCall = mppWatchWhileLayoutFingerprint
                .point { invokeVirtual { returns("V"); params("Ljava/util/concurrent/Callable;") } }
            callableCall.previous { opcode(Opcode.NEW_INSTANCE) }.before {
                whenFalse(PlayerPatch.restoreOldCommentsPopUpPanels()) { jumpTo(callableCall.next { where { true } }) }
            }

            // endregion

            // region limit the height of the engagement panel

            engagementPanelHeightFingerprintMatch3.overrideResult { PlayerPatch.restoreOldCommentsPopUpPanelsFlag(it) }

            miniPlayerDefaultViewVisibilityMethod()
                .point { invokeInterface { returns("Z"); params() } }
                .next { opcode(Opcode.MOVE_RESULT) }
                .overrideResult { PlayerPatch.restoreOldCommentsPopUpPanelsFlag(it) }

            // endregion

            restoreOldCommentsPopupPanel = true
        } else if (is_9_15_or_greater) {
            log.warn("\"Restore old comments popup panels\" is not supported in this version. Use YouTube Music 8.30.54 or earlier.")
        }

        if (restoreOldCommentsPopupPanel) {
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_restore_old_comments_popup_panels")
        }

        // endregion

        // region patch for restore old player background

        if (oldPlayerBackgroundFingerprint.all.isNotEmpty()) {
            overrideFeatureFlag(oldPlayerBackgroundFingerprint, OLD_PLAYER_BACKGROUND_FEATURE_FLAG) {
                PlayerPatch.restoreOldPlayerBackground(it)
            }
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_restore_old_player_background")
        }

        // endregion

        // region patch for restore old player layout

        if (oldPlayerLayoutFingerprint.all.isNotEmpty()) {
            overrideFeatureFlag(oldPlayerLayoutFingerprint, OLD_PLAYER_LAYOUT_FEATURE_FLAG) {
                PlayerPatch.restoreOldPlayerLayout(it)
            }
            rows.addSwitchPreference(CategoryType.PLAYER, "revanced_restore_old_player_layout")
        }

        // endregion

        PLAYER_COMPONENTS.markIncluded()
    }
}

/** The method of the miniplayer default view visibility class that takes the view and its visibility. */
private fun miniPlayerDefaultViewVisibilityMethod() =
    miniPlayerDefaultViewVisibilityFingerprint.methods("miniPlayerDefaultViewVisibility (View, I)") {
        params("Landroid/view/View;", "I")
    }.single()

private fun PatchRuntime.hookSwipeToDismiss() {
    // region dismiss mini player by swiping down

    val swipeGestureType = interactionLoggingEnumFingerprint.point { string("INTERACTION_LOGGING_GESTURE_TYPE_SWIPE") }
        .next { opcode(Opcode.SPUT_OBJECT) }
        .field()

    val swipeToDismissWidget = musicActivityWidgetFingerprint.point { literal(79500L) }
    val peerField = swipeToDismissWidget.previous { opcode(Opcode.IGET_OBJECT) }.field()
    val primaryCall = requireNotNull(swipeToDismissWidget.previous { opcode(Opcode.INVOKE_INTERFACE) }.instruction.methodRef)
    val controllerType = requireNotNull(swipeToDismissWidget.previous { opcode(Opcode.CHECK_CAST) }.instruction.typeRef)
    val eventType = requireNotNull(swipeToDismissWidget.previous { opcode(Opcode.NEW_INSTANCE) }.instruction.typeRef)
    val loggingCall = requireNotNull(swipeToDismissWidget.next { opcode(Opcode.INVOKE_STATIC) }.instruction.methodRef)
    val eventConstructor = requireNotNull(swipeToDismissWidget.next { opcode(Opcode.INVOKE_DIRECT) }.instruction.methodRef)
    val dismissCall = requireNotNull(swipeToDismissWidget.next { opcode(Opcode.INVOKE_INTERFACE) }.instruction.methodRef)

    val dismissBehavior = handleSignInEventFingerprintMatch0.callee()

    // Synthetic callbacks can place p0 in the highest register. Keep the
    // multi-register dismissal body in a helper.
    val dismissMiniplayer = classTarget("dismiss behavior class") { dismissBehavior.method.classDef }
        .addMethod(
            "patch_swipeToDismissMiniplayer",
            "(${peerField.owner})V",
            AccessFlags.PRIVATE or AccessFlags.STATIC,
        ) {
            val controller = param(0).field(peerField)
                .callInterface(primaryCall.definingClass, primaryCall.name, primaryCall.proto)
                .cast(controllerType)
            val event = newInstance(
                eventType,
                eventConstructor.proto,
                callStatic(loggingCall.definingClass, loggingCall.name, loggingCall.proto, int(0x878b)),
            )
            val lastParameter = when (val type = dismissCall.parameterTypes[2]) {
                "Z" -> bool(false)
                "J" -> long(0)
                else -> if (type.startsWith("L") || type.startsWith("[")) nullObject else int(0)
            }
            controller.callInterface(
                dismissCall.definingClass,
                dismissCall.name,
                dismissCall.proto,
                staticField(swipeGestureType),
                event,
                lastParameter,
            )
            returnVoid()
        }

    dismissBehavior.point { field { type(ATOMIC_BOOLEAN) } }
        .captureArgumentAs("peer", 0)
        .before {
            whenFalse(PlayerPatch.enableSwipeToDismissMiniPlayer()) {
                call(dismissMiniplayer, capture("peer").cast(peerField.owner))
                returnVoid()
            }
        }

    // endregion

    // region hides default text display when the app is cold started

    val coldStartBranch = if (!is_9_15_or_greater) {
        miniPlayerDefaultTextFingerprintMatch1
    } else {
        val defaultText = ModernMiniPlayerDefaultTextFingerprint
        methods("coldStartFingerprint") {
            returns("V")
            exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            params("Ljava/lang/Object;")
            calls(defaultText)
        }.points {
            opcode(Opcode.IF_NE)
            then(within = ANYWHERE) { calls(defaultText) }
        }.single().method.point { opcode(Opcode.IF_NE) }
    }
    coldStartBranch.captureArgumentAs("value", 1).before {
        capture("value").assign(PlayerPatch.enableSwipeToDismissMiniPlayerText(capture("value")))
    }

    // endregion

    // region hides default text display after dismissing the mini player

    val behaviorCall = miniPlayerDefaultViewVisibilityMethod()
        .point {
            opcode(Opcode.INVOKE_VIRTUAL)
            where {
                methodRef?.let {
                    it.definingClass == "Lcom/google/android/material/bottomsheet/BottomSheetBehavior;" &&
                        it.parameterTypes.firstOrNull() == "Z"
                } == true
            }
        }
    behaviorCall.previous { opcode(Opcode.IGET_OBJECT) }.before {
        whenTrue(PlayerPatch.enableSwipeToDismissMiniPlayer()) { jumpTo(behaviorCall.next { where { true } }) }
    }

    // endregion

    // region Disable player page motion event

    // YT Music 9.00+ consumes the downward motion before the watch-page dismiss
    // handler.
    if (is_9_00_or_greater) {
        if (!is_9_43_or_greater) {
            PlayerPageBehaviorFingerprint.before {
                whenTrue(PlayerPatch.enableSwipeToDismissMiniPlayer()) { returnVoid() }
            }
        } else {
            val motionFlag = PlayerPageBehaviorMotionFlag
            listOf(PlayerPageBehaviorInterceptTouchEventFingerprint, PlayerPageBehaviorTouchEventFingerprint).forEach {
                it.before {
                    whenTrue(PlayerPatch.enableSwipeToDismissMiniPlayer()) {
                        thisObject.set(motionFlag, bool(false))
                    }
                }
            }
        }
    }

    // endregion
}

private fun PatchRuntime.hookShuffleState() {
    val enumClass = shuffleEnumFingerprint.owner
    val shuffleButton = shuffleOnClickFingerprint.point { literal(SHUFFLE_BUTTON_ID) }

    // region set shuffle enum

    val shuffleState = if (is_8_03_or_greater) {
        shuffleButton.previous { invokeVirtual { returns(enumClass) } }
            .next { resultOf() }
            .captureAs("shuffleState")
            .after { PlayerPatch.setShuffleState(capture("shuffleState")) }
        shuffleButton.previous { invokeVirtual { returns(enumClass) } }.next { resultOf() }
    } else {
        shuffleButton.previous { invokeDirect { returns("Ljava/lang/String;") } }
            .captureArgumentAs("shuffleState", 1)
            .before { PlayerPatch.setShuffleState(capture("shuffleState")) }
        shuffleButton.previous { invokeDirect { returns("Ljava/lang/String;") } }
    }

    // endregion

    // region set static field

    val shuffleClass = requireNotNull(shuffleState.previous { opcode(Opcode.CHECK_CAST) }.instruction.typeRef)
    val shuffleClassDef = requireNotNull(bytecode.findClass(shuffleClass)) { "shuffle class not found" }

    // endregion

    // region make all methods accessible

    fun Method.indexOfEnumOrdinalInstruction() = indexOfFirstInstruction {
        opcode == Opcode.INVOKE_VIRTUAL && methodRef?.let { it.name == "ordinal" && it.definingClass == enumClass } == true
    }

    val shuffleMethod = requireNotNull(
        shuffleClassDef.methods.find { method ->
            method.returnType == "V" &&
                method.indexOfEnumOrdinalInstruction() != null &&
                method.indexOfFirstInstruction { opcode == Opcode.INVOKE_VIRTUAL && methodRef?.name == "post" } != null
        }
    ) { "shuffle method not found" }

    // YouTube Music 9.40: R8 merged the shuffle class with unrelated classes (all fields are Object,
    // ten constructors). Hooking every constructor stored whichever variant was created last, and
    // shuffleTracks then crashed with a ClassCastException. Only hook the constructors that take the
    // type the shuffle method casts its first own Object field to. Unmerged classes keep all constructors.
    val shuffleVariantType = shuffleMethod.instructions.zipWithNext().firstNotNullOfOrNull { (read, cast) ->
        val field = read.fieldRef
        if (read.opcode == Opcode.IGET_OBJECT &&
            field?.definingClass == shuffleClass &&
            field.fieldType == "Ljava/lang/Object;" &&
            cast.opcode == Opcode.CHECK_CAST &&
            cast.regA == read.regA
        ) {
            cast.typeRef
        } else {
            null
        }
    }

    classTarget("shuffle class") { shuffleClassDef }
        .methods("shuffle class constructors") {
            name("<init>")
            if (shuffleVariantType != null) hasParam(shuffleVariantType)
        }
        .forEach { after { setStatic(VideoUtils.shuffleClass, thisObject) } }

    // The copy shuffles with the shuffle state 'b' instead of the current one.
    val shuffleAll = FieldRef(enumClass, "b", enumClass)
    val shuffleTracks = shuffleMethod.clone("shuffleTracks").apply {
        setAccessFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
        if (parameterTypes.isEmpty() && is_8_03_or_greater) {
            val index = requireNotNull(indexOfEnumOrdinalInstruction())
            val register = instructions[index].invokeRegisters!!.first()
            insertInstructions(index, buildInstructions { sget(register, shuffleAll) })
        }
    }

    PlayerActions.shuffleTracks.implement {
        val shuffle = param(0).cast(shuffleClass)
        if (shuffleTracks.parameterTypes.isEmpty()) {
            shuffle.callVirtual(shuffleClass, shuffleTracks.name, shuffleTracks.proto)
        } else {
            shuffle.callVirtual(shuffleClass, shuffleTracks.name, shuffleTracks.proto, staticField(shuffleAll))
        }
        returnVoid()
    }

    // endregion
}
