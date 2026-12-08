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

import app.morphe.patches.music.utils.playservice.is_7_18_or_greater
import app.morphe.patches.music.utils.resourceid.colorGrey
import app.morphe.patches.music.utils.resourceid.darkBackground
import app.morphe.patches.music.utils.resourceid.inlineTimeBarProgressColor
import app.morphe.patches.music.utils.resourceid.miniPlayerDefaultText
import app.morphe.patches.music.utils.resourceid.miniPlayerMdxPlaying
import app.morphe.patches.music.utils.resourceid.miniPlayerPlayPauseReplayButton
import app.morphe.patches.music.utils.resourceid.miniPlayerViewPager
import app.morphe.patches.music.utils.resourceid.playerViewPager
import app.morphe.patches.music.utils.resourceid.remixGenericButtonSize
import app.morphe.patches.music.utils.resourceid.tapBloomView
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

const val AUDIO_VIDEO_SWITCHER_TOGGLE_VIEW =
    "Lcom/google/android/apps/youtube/music/player/audiovideoswitcher/ui/AudioVideoSwitcherToggleView;"

const val AUDIO_VIDEO_SWITCH_TOGGLE_VISIBILITY =
    "/AudioVideoSwitcherToggleView;->setVisibility(I)V"

internal const val AUDIO_VIDEO_SWITCH_TOGGLE_FEATURE_FLAG = 45671274L

internal val audioVideoSwitchToggleFeatureFlagsFingerprint = methods("audioVideoSwitchToggleFeatureFlagsFingerprint") {
    returns("Z")
    params()
    literals(AUDIO_VIDEO_SWITCH_TOGGLE_FEATURE_FLAG)
}

/** The methods of the song / video toggle presenter that show or hide the toggle. */
internal val audioVideoSwitchToggleFingerprint = methods("audioVideoSwitchToggleFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    calls(MethodRef(AUDIO_VIDEO_SWITCHER_TOGGLE_VIEW, "setVisibility", "(I)V"))
}

internal val engagementPanelHeightFingerprint = method("engagementPanelHeightFingerprint") {
    inClass(
        classTarget("engagementPanelHeightParentFingerprint class") {
            engagementPanelHeightParentFingerprint.method.classDef
        }
    )
    returnsLike("L")
    // In YouTube Music 7.21.50+, there are two methods with similar structure, so this Opcode pattern must be used.
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
    )
    params()
    custom {
        AccessFlags.FINAL.isSet(info.accessFlags) &&
                containsLiteral(1) &&
                instructions.any { it.opcode == Opcode.INVOKE_VIRTUAL && it.methodRef?.name == "booleanValue" }
    }
}

internal val engagementPanelHeightFingerprintMatch3 = engagementPanelHeightFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
}

internal val engagementPanelHeightParentFingerprint = method("engagementPanelHeightParentFingerprint") {
    returnsLike("L")
    opcodeSequence(Opcode.NEW_ARRAY)
    params()
    custom {
        !owner.startsWith("Lcom/") &&
                returnType != "Ljava/lang/Object;" &&
                AccessFlags.FINAL.isSet(info.accessFlags) &&
                instructions.any {
                    it.opcode == Opcode.CHECK_CAST &&
                            it.typeRef == "Lcom/google/android/libraries/youtube/engagementpanel/size/EngagementPanelSizeBehavior;"
                }
    }
}

internal val handleSearchRenderedFingerprint = method("handleSearchRenderedFingerprint") {
    returns("V")
    paramsLike("L")
    name("handleSearchRendered")
}

internal val handleSignInEventFingerprint = method("handleSignInEventFingerprint") {
    inClass(classTarget("handleSearchRenderedFingerprint class") { handleSearchRenderedFingerprint.method.classDef })
    returns("V")
    paramsLike("L")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID
    )
    name("handleSignInEvent")
}

internal val handleSignInEventFingerprintMatch0 = handleSignInEventFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.RETURN_VOID) }
}.previous { opcode(Opcode.INVOKE_VIRTUAL) }

internal val interactionLoggingEnumFingerprint = method("interactionLoggingEnumFingerprint") {
    returns("V")
    stringsStartingWith("INTERACTION_LOGGING_GESTURE_TYPE_SWIPE")
}

internal val minimizedPlayerFingerprint = method("minimizedPlayerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    opcodeSequence(
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ,
        Opcode.IF_EQZ
    )
    strings("w_st")
}

internal val minimizedPlayerFingerprintMatch2 = minimizedPlayerFingerprint.point {
    opcode(Opcode.MOVE_RESULT)
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.IF_EQZ) }
}

internal val ModernMinimizedPlayerFingerprint = method("ModernMinimizedPlayerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    strings("w_st")
}

internal val ModernMiniPlayerConstructorFingerprint = method("ModernMiniPlayerConstructorFingerprint") {
    name("<init>")
    literals(getResourceId(ResourceType.ID, "mini_player_play_pause_replay_button"))
    opcode(Opcode.INVOKE_VIRTUAL)
    calls { name("findViewById") }
    strings("sharedToggleMenuItemMutations")
}

internal val ModernMiniPlayerConstructorFingerprintMatch1 = ModernMiniPlayerConstructorFingerprint.point {
    literal(getResourceId(ResourceType.ID, "mini_player_play_pause_replay_button"))
    then(within = 6) { invoke(Opcode.INVOKE_VIRTUAL) { name("findViewById") } }
}

internal val ModernMiniPlayerConstructorFingerprintMatch0 = ModernMiniPlayerConstructorFingerprintMatch1.previous {
    literal(getResourceId(ResourceType.ID, "mini_player_play_pause_replay_button"))
}

internal val modernMiniPlayerClass = classTarget("ModernMiniPlayerConstructorFingerprint class") {
    ModernMiniPlayerConstructorFingerprint.method.classDef
}

internal val ModernSwitchToggleColorFingerprint = methods("ModernSwitchToggleColorFingerprint") {
    inClass(modernMiniPlayerClass)
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "J")
    opcodeSequence(Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT_OBJECT, Opcode.CHECK_CAST)
    opcode(Opcode.GOTO)
    opcodeSequence(Opcode.IGET, Opcode.INVOKE_VIRTUAL)
    accesses { type("I") }
    callsMethod { parameterTypes.isEmpty() && returnType.startsWith("L") }
}

internal val ModernSwitchToggleColorFingerprintMatch5 = ModernSwitchToggleColorFingerprint.single().point {
    opcode(Opcode.INVOKE_VIRTUAL)
    where { methodRef?.let { it.parameterTypes.isEmpty() && it.returnType.startsWith("L") } == true }
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
    then(within = 6) { opcode(Opcode.GOTO) }
}.next {
    opcode(Opcode.IGET)
    field { type("I") }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
}

internal val ModernSwitchToggleColorFingerprintMatch4 = ModernSwitchToggleColorFingerprintMatch5.previous {
    opcode(Opcode.IGET)
    field { type("I") }
}

// 9.40: the color source is no longer read via `Lpzt;->a()` + check-cast + iget. The state object
// exposes a field (`iget-object Liuq;->f`) that holds the int colors, so match that shape instead.
internal val ModernSwitchToggleColorFieldFingerprint = method("ModernSwitchToggleColorFieldFingerprint") {
    inClass(modernMiniPlayerClass)
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "J")
    opcode(Opcode.INVOKE_STATIC)
    calls { name("ofMillis") }
    opcodeSequence(
        Opcode.IF_NE,
        Opcode.IGET_OBJECT,
        Opcode.IGET,
        Opcode.GOTO,
        Opcode.IGET_OBJECT,
        Opcode.IGET
    )
    accesses { type("I") }
}

internal val ModernSwitchToggleColorFieldFingerprintMatch6 = ModernSwitchToggleColorFieldFingerprint.point {
    invoke(Opcode.INVOKE_STATIC) { name("ofMillis") }
}.next {
    opcode(Opcode.IF_NE)
    then { opcode(Opcode.IGET_OBJECT) }
    then {
        opcode(Opcode.IGET)
        field { type("I") }
    }
    then { opcode(Opcode.GOTO) }
    then { opcode(Opcode.IGET_OBJECT) }
    then {
        opcode(Opcode.IGET)
        field { type("I") }
    }
}

internal val ModernSwitchToggleColorFieldFingerprintMatch5 = ModernSwitchToggleColorFieldFingerprintMatch6.previous {
    opcode(Opcode.IGET_OBJECT)
}

// 9.40: the miniplayer background color is no longer loaded with `getColor(ytm_color_grey_12)`;
// it is resolved from the theme attribute `playerPageDefaultBackgroundColor` and stored with an iput.
internal val ModernMiniPlayerDefaultColorFieldFingerprint = method("ModernMiniPlayerDefaultColorFieldFingerprint") {
    inClass(modernMiniPlayerClass)
    name("<init>")
    literals(getResourceId(ResourceType.ATTR, "playerPageDefaultBackgroundColor"))
    opcode(Opcode.INVOKE_STATIC)
    calls { returns("I") }
    opcodeSequence(Opcode.MOVE_RESULT, Opcode.IPUT)
    accesses { type("I") }
}

internal val ModernMiniPlayerDefaultColorFieldFingerprintMatch3 = ModernMiniPlayerDefaultColorFieldFingerprint.point {
    literal(getResourceId(ResourceType.ATTR, "playerPageDefaultBackgroundColor"))
    then(within = 4) { invoke(Opcode.INVOKE_STATIC) { returns("I") } }
    then { opcode(Opcode.MOVE_RESULT) }
    then {
        opcode(Opcode.IPUT)
        field { type("I") }
    }
}

internal val ModernMiniPlayerDefaultTextFingerprint = method("ModernMiniPlayerDefaultTextFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(getResourceId(ResourceType.STRING, "mini_player_default_text"))
}

/**
 * Matches the player-page motion handler which must be bypassed for swipe dismissal on 9.00+.
 */
internal val PlayerPageBehaviorFingerprint = method("PlayerPageBehaviorFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/watchpage/ui/PlayerPageBehavior;"))
    exactFlags(AccessFlags.FINAL)
    params()
    returns("V")
    opcodeSequence(
        Opcode.CONST_4,
        Opcode.IPUT_BOOLEAN,
        Opcode.RETURN_VOID
    )
}

// 9.43+ inlines the old no-argument motion setter. Follow the flag at its readers.
internal val PlayerPageBehaviorInterceptTouchEventFingerprint = method("PlayerPageBehaviorInterceptTouchEventFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/watchpage/ui/PlayerPageBehavior;"))
    name("onInterceptTouchEvent")
    returns("Z")
    params("Landroidx/coordinatorlayout/widget/CoordinatorLayout;", "Landroid/view/View;", "Landroid/view/MotionEvent;")
    opcodeSequence(Opcode.IGET_BOOLEAN, Opcode.IF_EQZ, Opcode.IGET_OBJECT, Opcode.INVOKE_VIRTUAL)
}

internal val PlayerPageBehaviorMotionFlag = PlayerPageBehaviorInterceptTouchEventFingerprint.point {
    opcode(Opcode.IGET_BOOLEAN)
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { invokeVirtual { params("Landroid/view/MotionEvent;"); returns("V") } }
}.previous { opcode(Opcode.IGET_BOOLEAN) }.field()

internal val PlayerPageBehaviorTouchEventFingerprint = method("PlayerPageBehaviorTouchEventFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/watchpage/ui/PlayerPageBehavior;"))
    name("onTouchEvent")
    returns("Z")
    params("Landroidx/coordinatorlayout/widget/CoordinatorLayout;", "Landroid/view/View;", "Landroid/view/MotionEvent;")
}

internal val miniPlayerConstructorFingerprint = method("miniPlayerConstructorFingerprint") {
    returns("V")
    stringsContaining("sharedToggleMenuItemMutations")
    literals(colorGrey, miniPlayerPlayPauseReplayButton)
}

internal val miniPlayerDefaultTextFingerprint = method("miniPlayerDefaultTextFingerprint") {
    returns("V")
    params("Ljava/lang/Object;")
    opcodeSequence(
        Opcode.SGET_OBJECT,
        Opcode.IF_NE
    )
    literals(miniPlayerDefaultText)
}

internal val miniPlayerDefaultTextFingerprintMatch1 = miniPlayerDefaultTextFingerprint.point {
    opcode(Opcode.SGET_OBJECT)
    then { opcode(Opcode.IF_NE) }
}

private val miniPlayerDefaultViewVisibilitySetters = methods("miniPlayerDefaultViewVisibilitySetters") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("Landroid/view/View;", "F")
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.SUB_FLOAT_2ADDR, Opcode.SGET_OBJECT, Opcode.INVOKE_VIRTUAL)
    custom { name == "a" }
}

internal val miniPlayerDefaultViewVisibilityFingerprint = classTarget("miniPlayerDefaultViewVisibilityFingerprint") {
    miniPlayerDefaultViewVisibilitySetters.all.map { it.method.classDef }.filter { it.methods.size == 3 }
        .distinctBy { it.descriptor }.single()
}

internal val miniPlayerParentFingerprint = method("miniPlayerParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(miniPlayerMdxPlaying)
}

internal val mppWatchWhileLayoutFingerprint = method("mppWatchWhileLayoutFingerprint") {
    returns("V")
    opcodeSequence(Opcode.NEW_ARRAY)
    literals(miniPlayerPlayPauseReplayButton)
    name("onFinishInflate")
    custom {
        owner.endsWith("/MppWatchWhileLayout;") && (
                !is_7_18_or_greater || instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL &&
                            it.methodRef?.let { reference ->
                                reference.returnType == "V" &&
                                        reference.parameterTypes == listOf("Ljava/util/concurrent/Callable;")
                            } == true
                })
    }
}

internal val ModernMppWatchWhileLayoutFingerprint = method("ModernMppWatchWhileLayoutFingerprint") {
    custom { owner.endsWith("WatchWhileLayout;") }
    returns("V")
    params()
    opcode(Opcode.NEW_ARRAY, Opcode.INVOKE_STATIC)
    calls { params("[Landroid/view/View;"); returns("V") }
}

internal val ModernMppWatchWhileLayoutFingerprintMatch1 = ModernMppWatchWhileLayoutFingerprint.point {
    opcode(Opcode.NEW_ARRAY)
}.next {
    invoke(Opcode.INVOKE_STATIC) { params("[Landroid/view/View;"); returns("V") }
}

internal val musicActivityWidgetFingerprint = method("musicActivityWidgetFingerprint") {
    literals(79500L)
    custom { owner.endsWith("/MusicActivity;") }
}

internal val musicPlaybackControlsFingerprint = methods("musicPlaybackControlsFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/music/watchpage/MusicPlaybackControls;"))
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Z")
    opcodeSequence(
        Opcode.IPUT_BOOLEAN,
        Opcode.INVOKE_VIRTUAL,
        Opcode.RETURN_VOID
    )
}

internal val nextButtonVisibilityFingerprint = method("nextButtonVisibilityFingerprint") {
    inClass(classTarget("miniPlayerParentFingerprint class") { miniPlayerParentFingerprint.method.classDef })
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.CONST_16,
        Opcode.IF_EQZ
    )
}

internal val nextButtonVisibilityFingerprintMatch0 = nextButtonVisibilityFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.CONST_16) }
    then { opcode(Opcode.IF_EQZ) }
}
    .previous { opcode(Opcode.CONST_16) }
    .previous { opcode(Opcode.MOVE_RESULT) }
    .previous { opcode(Opcode.INVOKE_VIRTUAL) }

internal const val OLD_ENGAGEMENT_PANEL_FEATURE_FLAG = 45427672L

internal val oldEngagementPanelFingerprint = methods("oldEngagementPanelFingerprint") {
    returns("Z")
    params()
    literals(OLD_ENGAGEMENT_PANEL_FEATURE_FLAG)
}

internal const val OLD_PLAYER_BACKGROUND_FEATURE_FLAG = 45415319L

/**
 * Deprecated in YouTube Music v6.34.51+
 */
internal val oldPlayerBackgroundFingerprint = methods("oldPlayerBackgroundFingerprint") {
    returns("Z")
    params()
    literals(OLD_PLAYER_BACKGROUND_FEATURE_FLAG)
}

internal const val OLD_PLAYER_LAYOUT_FEATURE_FLAG = 45399578L

/**
 * Deprecated in YouTube Music v6.31.55+
 */
internal val oldPlayerLayoutFingerprint = methods("oldPlayerLayoutFingerprint") {
    returns("Z")
    params()
    literals(OLD_PLAYER_LAYOUT_FEATURE_FLAG)
}

internal val playerViewPagerConstructorFingerprint = method("playerViewPagerConstructorFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(miniPlayerViewPager, playerViewPager)
}

internal val quickSeekOverlayFingerprint = method("quickSeekOverlayFingerprint") {
    returns("V")
    params()
    literals(darkBackground, tapBloomView)
}

internal val remixGenericButtonFingerprint = method("remixGenericButtonFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    opcodeSequence(
        Opcode.CONST,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.FLOAT_TO_INT
    )
    literals(remixGenericButtonSize)
}

internal val remixGenericButtonFingerprintMatch3 = remixGenericButtonFingerprint.point {
    opcode(Opcode.CONST)
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.FLOAT_TO_INT) }
}

internal val repeatTrackFingerprint = methods("repeatTrackFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    opcodeSequence(
        Opcode.IGET_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.SGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_NEZ
    )
    strings("w_st")
}

internal val repeatTrackFingerprintMatch5 = repeatTrackFingerprint.single().point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.INVOKE_VIRTUAL) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}

// 9.40: fallback for repeatTrackFingerprint; `equals` is now preceded by check-casts.
internal val ModernRepeatTrackFingerprint = method("ModernRepeatTrackFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    strings("w_st")
    calls { name("equals") }
    opcodeSequence(Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT, Opcode.IF_NEZ)
}

internal val ModernRepeatTrackFingerprintMatch3 = ModernRepeatTrackFingerprint.point {
    string("w_st")
}.next {
    invoke(Opcode.INVOKE_VIRTUAL) { name("equals") }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.IF_NEZ) }
}

internal const val SHUFFLE_BUTTON_ID = 45468L

internal val shuffleOnClickFingerprint = method("shuffleOnClickFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/View;")
    literals(SHUFFLE_BUTTON_ID)
    name("onClick")
}

internal val shuffleEnumFingerprint = method("shuffleEnumFingerprint") {
    returns("V")
    params()
    strings(
        "SHUFFLE_OFF",
        "SHUFFLE_ALL",
        "SHUFFLE_DISABLED",
    )
    name("<clinit>")
}

internal const val SMOOTH_TRANSITION_ANIMATION_FEATURE_FLAG = 45679250L

internal val smoothTransitionAnimationFingerprint = methods("smoothTransitionAnimationFingerprint") {
    returns("Z")
    params()
    literals(SMOOTH_TRANSITION_ANIMATION_FEATURE_FLAG)
}

internal val smoothTransitionAnimationInvertedParentFingerprint = method("smoothTransitionAnimationInvertedParentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    params("F", "F", "F", "F", "F")
    opcodeSequence(
        Opcode.INVOKE_STATIC,
        Opcode.RETURN_VOID,
    )
}

internal val swipeToCloseFingerprint = method("swipeToCloseFingerprint") {
    returns("Z")
    params()
    literals(45398432L)
}

internal val miniPlayerClass = classTarget("miniPlayerConstructorFingerprint class") {
    miniPlayerConstructorFingerprint.method.classDef
}

internal val switchToggleColorFingerprint = method("switchToggleColorFingerprint") {
    inClass(miniPlayerClass)
    returns("V")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    paramsLike("L", "J")
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.CHECK_CAST,
        Opcode.IGET
    )
}

internal val switchToggleColorFingerprintMatch3 = switchToggleColorFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    then { opcode(Opcode.MOVE_RESULT_OBJECT) }
    then { opcode(Opcode.CHECK_CAST) }
    then { opcode(Opcode.IGET) }
}

internal val thickSeekBarColorFingerprint = method("thickSeekBarColorFingerprint") {
    returns("V")
    paramsLike("L")
    literals(inlineTimeBarProgressColor)
    custom { owner.endsWith("/MusicPlaybackControls;") }
}

internal val thickSeekBarFeatureFlagFingerprint = method("thickSeekBarFeatureFlagFingerprint") {
    returns("Z")
    params()
    literals(45659062L)
}

internal val thickSeekBarInflateFingerprint = method("thickSeekBarInflateFingerprint") {
    returns("V")
    params()
    name("onFinishInflate")
    custom { owner.endsWith("/MusicPlaybackControls;") }
}

internal val zenModeFingerprint = methods("zenModeFingerprint") {
    inClass(miniPlayerClass)
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "J")
    opcodeSequence(
        Opcode.MOVE_RESULT,
        Opcode.INVOKE_STATIC,
        Opcode.MOVE_RESULT,
        Opcode.GOTO,
        Opcode.NOP,
        Opcode.SGET_OBJECT
    )
}

internal val zenModeFingerprintMatch5 = zenModeFingerprint.single().point {
    opcode(Opcode.MOVE_RESULT)
    then { opcode(Opcode.INVOKE_STATIC) }
    then { opcode(Opcode.MOVE_RESULT) }
    then { opcode(Opcode.GOTO) }
    then { opcode(Opcode.NOP) }
    then { opcode(Opcode.SGET_OBJECT) }
}

internal val zenModeFingerprintMatch0 = zenModeFingerprintMatch5
    .previous { opcode(Opcode.NOP) }
    .previous { opcode(Opcode.GOTO) }
    .previous { opcode(Opcode.MOVE_RESULT) }
    .previous { opcode(Opcode.INVOKE_STATIC) }
    .previous { opcode(Opcode.MOVE_RESULT) }

internal val ModernPlayerBackgroundFingerprint = method("ModernPlayerBackgroundFingerprint") {
    inClass(modernMiniPlayerClass)
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params("I", "I", "J")
    opcode(Opcode.FILLED_NEW_ARRAY, Opcode.INVOKE_VIRTUAL)
    calls { name("setImageTintList"); params("Landroid/content/res/ColorStateList;"); returns("V") }
    calls { name("setBackground"); params("Landroid/graphics/drawable/Drawable;"); returns("V") }
}
