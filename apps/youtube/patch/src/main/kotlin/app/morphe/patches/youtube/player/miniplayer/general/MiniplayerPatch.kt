/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.player.miniplayer.general

import app.morphe.extension.youtube.patches.player.bindings.MinimalMiniplayerPatch
import app.morphe.extension.youtube.patches.player.bindings.MiniplayerPatch
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings
import app.morphe.patches.shared.fallenInto
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.extension.youtube.patches.player.bindings.GlassMinimalMiniplayer
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.classTarget
import app.reseam.patch.methods
import app.reseam.patch.method
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.reseam.patch.alwaysReturn
import app.morphe.patches.youtube.utils.patch.PatchList.MINIPLAYER
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_37_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_14_or_greater
import app.morphe.patches.youtube.video.videoid.videoIdRead
import app.morphe.patches.youtube.utils.playservice.is_21_29_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_32_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_39_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_45_or_greater
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.seekbarOnDrawFingerprint
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.PatchRuntime
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.regA
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.skipWhen

private val rows = SettingsRows()

private val rectLeft = field("Landroid/graphics/Rect;", "left", "I")
private val rectTop = field("Landroid/graphics/Rect;", "top", "I")
private val rectRight = field("Landroid/graphics/Rect;", "right", "I")
private val rectBottom = field("Landroid/graphics/Rect;", "bottom", "I")

/** Overrides the value each `return` of this boolean method gives back, skipping those Morphe's code never reaches. */
private fun MethodTarget.overrideReturns(override: app.reseam.patch.ExtMethod) =
    points { opcode(Opcode.RETURN) }.all.filter { it.fallenInto }.forEach {
        it.captureArgumentAs("result", 0).before { capture("result").assign(call(override, capture("result"))) }
    }

/** Replaces this number constant with the int [value], keeping its register. */
private fun PointTarget.replaceConstant(value: Int) {
    val register = checkNotNull(instruction.regA) { "$this loads no register" }
    method.method.replaceInstruction(index, buildInstructions { constInt(register, value) }.single())
}

/** The old stock bar must keep its buttons in the layout for native sizing and lookups. */
private fun PatchRuntime.installLegacyOverlayButtons(): Boolean {
    if (!resources.exists("layout", "floaty_bar_controls")) return false
    return resources.editXml("layout", "floaty_bar_controls") {
        val buttons = listOf("floaty_close_button", "floaty_play_pause_button").map { id ->
            val resourceId = resources.id("id", id) ?: return@editXml false
            findByTag("ImageView").singleOrNull {
                it["android:id"] == "@0x${resourceId.toString(16).padStart(8, '0')}"
            } ?: return@editXml false
        }
        // XmlElement has no rename operation. Recreate the two leaf ImageViews with the
        // native bar's attributes, leaving their parents, order, ids and dimensions intact.
        val attributes = listOf(
            "id", "background", "visibility", "layout_width", "layout_height", "src",
            "scaleType", "tint", "contentDescription", "layout_centerVertical",
            "layout_alignParentEnd", "layout_alignParentStart", "layout_toStartOf",
            "layout_toEndOf", "layout_gravity", "padding", "paddingStart", "paddingEnd",
            "paddingTop", "paddingBottom", "clickable", "focusable", "importantForAccessibility",
        ).map { "android:$it" } + "style"
        buttons.forEach { button ->
            val replacement = createElement(
                "app.morphe.extension.youtube.patches.player.LegacyMiniplayerOverlayButton"
            )
            attributes.forEach { attr -> button[attr]?.let { replacement[attr] = it } }
            check(button.children.isEmpty()) { "Unexpected children in stock miniplayer button" }
            button.parent!!.insertBefore(replacement, button)
            button.remove()
        }
        true
    }
}

/** Observe dispatch, so native interception cannot cut off the dismissal gesture's event stream. */
private fun PatchRuntime.installDefaultMiniplayerTouchObserver(): Boolean {
    val watchLayout = klass(NextGenWatchLayoutOnInterceptTouchEventFingerprint.method.classDef.descriptor)
    val parent = watchLayout.classDef.superclass ?: return false
    val dispatch = methods("defaultMiniplayerDispatchTouchEvent") {
        inClass(watchLayout)
        name("dispatchTouchEvent")
        params("Landroid/view/MotionEvent;")
        returns("Z")
    }.all.singleOrNull()
    if (dispatch != null) {
        dispatch.before { MiniplayerPatch.onDefaultMiniplayerTouch(thisObject, param(0)) }
    } else {
        watchLayout.addMethod("dispatchTouchEvent", "(Landroid/view/MotionEvent;)Z", AccessFlags.PUBLIC) {
            MiniplayerPatch.onDefaultMiniplayerTouch(thisObject, param(0))
            returnValue(thisObject.callSuper(parent, "dispatchTouchEvent", "(Landroid/view/MotionEvent;)Z", param(0)))
        }
    }
    return true
}

// YT uses "Miniplayer" without a space between 'mini' and 'player: https://support.google.com/youtube/answer/9162927.
@Suppress("unused")
val miniplayerPatch = patch(MINIPLAYER.title) {
    description(MINIPLAYER.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE.copy(versions = COMPATIBILITY_YOUTUBE.versions - "19.28.42"))

    dependsOn(
        sharedResourceIdPatch,
        settingsPatch,
        versionCheckPatch,
        playerTypeHookPatch,
        videoInformationPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        var settingArray = arrayOf(
            "PREFERENCE_SCREEN: PLAYER",
            "SETTINGS: MINIPLAYER_COMPONENTS"
        )

        // region Enable tablet miniplayer

        // Parts of the YT code is removed in 20.37+ and the legacy player no longer works.
        if (!is_20_37_or_greater) {
            miniplayerOverrideNoContextFingerprint.overrideReturns(MiniplayerPatch.getLegacyTabletMiniplayerOverride)

            // endregion

            // region Legacy tablet Miniplayer hooks

            miniplayerOverrideFingerprintMatch0
                .next { invoke { returns("Z"); params("Landroid/content/Context;") } }
                .callee()
                .overrideReturns(MiniplayerPatch.getLegacyTabletMiniplayerOverride)

            miniplayerResponseModelSizeCheckFingerprintMatch5.captureArgumentAs("useTablet", 0).before {
                capture("useTablet").assign(MiniplayerPatch.getLegacyTabletMiniplayerOverride(capture("useTablet")))
            }
        }

        // endregion

        // region Enable modern miniplayer

        // 21.39: the modern miniplayer is always on and its config constructor (literal 45623000) with all the
        // miniplayer feature flags was removed, so the flag/type overrides have nothing to hook.
        // The settings that depended on the config class are hooked elsewhere below (or not shown) on 21.39.
        val modernConstructor = miniplayerModernConstructorFingerprint.all.firstOrNull()

        fun overrideModernFlag(literal: Long, hook: app.reseam.patch.ExtMethod) =
            checkNotNull(modernConstructor).point { literal(literal) }.insertLiteralOverride(hook)

        if (modernConstructor != null) klass(modernConstructor.owner).methods("modern miniplayer config methods") {}.forEach {
            if (AccessFlags.CONSTRUCTOR.isSet(this.method.info.accessFlags)) {
                point { opcode(Opcode.IPUT); field { type("I") } }.captureArgumentAs("type", 1).before {
                    capture("type").assign(MiniplayerPatch.getModernMiniplayerOverrideType(capture("type")))
                }
            } else {
                overrideReturns(MiniplayerPatch.getModernMiniplayerOverride)
            }
        }

        if (modernConstructor != null) {
            overrideModernFlag(MINIPLAYER_DRAG_DROP_FEATURE_KEY, MiniplayerPatch.getMiniplayerDragAndDrop)
            settingArray += "SETTINGS: MINIPLAYER_DRAG_AND_DROP"
        } else {
            // 21.39: the drag and drop flag is gone, the drag recognizer is always registered.
            // Disable it by consuming no touch events at the start of its touch handler.
            val dragRecognizer = MiniplayerDragRecognizerFingerprint.all.firstOrNull()
            if (dragRecognizer == null) {
                log.warn("\"Enable drag and drop\" is not supported in this version. Use YouTube versions up to 21.39.")
            } else {
                dragRecognizer.before {
                    whenFalse(MiniplayerPatch.getMiniplayerDragAndDrop(bool(true))) { returnFalse() }
                }
                settingArray += "SETTINGS: MINIPLAYER_DRAG_AND_DROP"
            }
        }

        if (modernConstructor != null) {
            overrideModernFlag(MINIPLAYER_MODERN_FEATURE_LEGACY_KEY, MiniplayerPatch.getModernMiniplayerOverride)
            overrideModernFlag(MINIPLAYER_MODERN_FEATURE_KEY, MiniplayerPatch.getModernFeatureFlagsActiveOverride)
            overrideModernFlag(MINIPLAYER_DOUBLE_TAP_FEATURE_KEY, MiniplayerPatch.getMiniplayerDoubleTapAction)
        }

        if (!is_21_32_or_greater) {
            checkNotNull(modernConstructor).point { literal(MINIPLAYER_INITIAL_SIZE_FEATURE_KEY) }
                .next { opcode(Opcode.LONG_TO_INT) }
                .overrideResult { call(MiniplayerPatch.getMiniplayerDefaultSize, it) }

            // Smaller sizes can be used, but the miniplayer will always start in size 170 if set any smaller.
            // The 170 initial limit probably could be patched to allow even smaller initial sizes,
            // but 170 is already half the horizontal space and smaller does not seem useful.
            if (is_21_04_or_greater) {
                // From 21.04 the minimum is the float 192.0f, which this still overwrites with the int 170.
                ModernMiniplayerMinimumSizeFingerprint.all.first().modernMiniplayerMinimumSize().replaceConstant(170)
            } else {
                miniplayerMinimumSizeFingerprint.point { opcode(Opcode.CONST_16); literal(192L) }.replaceConstant(170)
            }

            settingArray += "SETTINGS: MINIPLAYER_WIDTH_DIP"
        } else if (modernConstructor == null) {
            // 21.39: the miniplayer config class holding the initial size flag is gone, so the default
            // size is hooked in the bounds controller constructor. The same const register is reused for the
            // minimum size (first DisplayMetrics call) and the initial width (second DisplayMetrics call),
            // so the minimum is lowered to 170 and 192 is reloaded for the initial width, which is then overridden.
            val sizeConstructor = ModernMiniplayerMinimumSizeFingerprint.all.firstOrNull()
            if (sizeConstructor == null) {
                log.warn("\"Initial size\" is not supported in this version. Use YouTube versions up to 21.39.")
            } else {
                val minimum = sizeConstructor.modernMiniplayerMinimumSize()
                if (is_21_45_or_greater) {
                    // Both dp conversions are inlined and share a float constant on 21.45.
                    val initial = minimum.next { opcode(Opcode.MUL_FLOAT_2ADDR) }
                        .next { opcode(Opcode.MUL_FLOAT_2ADDR) }
                    val register = requireNotNull(minimum.instruction.regA)
                    initial.method.method.insertInstructions(initial.index, buildInstructions {
                        constInt(register, 192)
                        invokeRange(Opcode.INVOKE_STATIC_RANGE, MiniplayerPatch.getMiniplayerDefaultSize.ref, register, 1)
                        moveResult(register, "I")
                        reg2(Opcode.INT_TO_FLOAT, register, register)
                    })
                    minimum.replaceConstant(170.0f.toRawBits())
                } else {
                    minimum.next { opcode(Opcode.INVOKE_STATIC) }.next { opcode(Opcode.INVOKE_STATIC) }
                        .captureArgumentAs("initialSize", 1)
                        .before { capture("initialSize").assign(MiniplayerPatch.getMiniplayerDefaultSize(int(192))) }
                    minimum.replaceConstant(170)
                }

                settingArray += "SETTINGS: MINIPLAYER_WIDTH_DIP"
            }
        }

        if (!is_21_29_or_greater) {
            settingArray += "SETTINGS: MINIPLAYER_OVERLAY_BUTTONS_19_26"
        }

        if (modernConstructor != null) {
            overrideModernFlag(MINIPLAYER_ROUNDED_CORNERS_FEATURE_KEY, MiniplayerPatch.getRoundedCornersOverride)
            settingArray += "SETTINGS: MINIPLAYER_ROUNDED_CORNERS"
        } else {
            // Skip YouTube's outline provider as upstream does: the glass bar owns its video outline.
            // Replacing the provider or disabling clipping here overrides the glass's rounded video.
            val roundedCorners = if (is_21_45_or_greater) MiniplayerRoundedCornersModernFingerprint.all.singleOrNull()
                else MiniplayerRoundedCornersFingerprint.all.firstOrNull()
            if (roundedCorners == null) {
                log.warn("\"Enable rounded corners\" is not supported in this version. Use YouTube versions up to 21.39.")
            } else {
                roundedCorners.miniplayerRoundedCornersOutlineProvider().skipWhen { MiniplayerPatch.getRoundedCorners() }
                settingArray += "SETTINGS: MINIPLAYER_ROUNDED_CORNERS"
            }
        }

        // The search results page uses its own flag, so going back to it shows the miniplayer.
        SearchMiniplayerOnCloseHandlerFingerprint.forEach {
            point { literal(MINIPLAYER_DISABLED_SEARCH_FEATURE_KEY) }.insertLiteralOverride(MiniplayerPatch.getMiniplayerOnCloseHandler)
        }

        overrideFeatureFlag(miniplayerOnCloseHandlerFingerprint, MINIPLAYER_DISABLED_FEATURE_KEY) {
            call(MiniplayerPatch.getMiniplayerOnCloseHandler, it)
        }

        if (modernConstructor != null) {
            overrideModernFlag(MINIPLAYER_HORIZONTAL_DRAG_FEATURE_KEY, MiniplayerPatch.getHorizontalDragOverride)
        }

        val horizontalDragPlaybackCallbackClass =
            checkNotNull(MiniplayerHorizontalDragPlaybackFingerprintMatch2.instruction.methodRef).definingClass

        klass(horizontalDragPlaybackCallbackClass).method("onAnimationEnd").before {
            whenTrue(MiniplayerPatch.pausePlaybackWithHorizontalDrag()) { returnVoid() }
        }

        val previousRectField = (
            if (MiniplayerRectDragFieldsNameFingerprint.all.isNotEmpty()) {
                MiniplayerRectDragFieldsNameFingerprintMatch1
            } else {
                MiniplayerOffscreenBounds2151PreviousRect
            }
        ).field("previousRectField")
        if (is_20_37_or_greater) {
            // Exposed so the bar shape can be applied on demand. Only this setter runs the
            // pass that lays the player out, the plain one records the rect and nothing redraws.
            val boundsControllerClass = klass(MiniplayerHorizontalRepositionFingerprint.owner)
            boundsControllerClass.classDef.addInterface(MinimalMiniplayerPatch.MiniplayerBoundsController.descriptor)
            boundsControllerClass.addMethod("patch_setBounds", "(Landroid/graphics/Rect;)V") {
                thisObject.call(MiniplayerHorizontalRepositionFingerprint, param(0))
                returnVoid()
            }
            // Morphe inserts this later at the method start, so it runs before the offscreen check.
            MiniplayerHorizontalRepositionFingerprint.before { MinimalMiniplayerPatch.setBoundsController(thisObject) }
        }
        MiniplayerHorizontalRepositionFingerprint.before {
            param(0).assign(
                MiniplayerPatch.blockOffscreenMiniplayerHorizontalReposition(param(0), thisObject.field(previousRectField))
            )
        }

        // the horizontal drag flag is gone in 21.39 and YouTube's
        // built-in behavior is on, so this hook is the only switch, and is always applied.
        MiniplayerOffscreenHandlerFingerprintMatch1.after {
            whenTrue(MiniplayerPatch.getHorizontalDrag()) { returnVoid() }
        }

        NextGenWatchLayoutOnInterceptTouchEventFingerprint.before {
            MiniplayerPatch.enableOffScreenMiniplayerButtonPressed(param(0))
        }

        // 21.39 has no miniplayer config constructor, so the
        // maximize animation flag is gone, but horizontal drag is controlled by the offscreen handler hook above.
        if (modernConstructor != null) {
            overrideModernFlag(MINIPLAYER_ANIMATED_EXPAND_FEATURE_KEY, MiniplayerPatch.getMaximizeAnimation)
        }

        settingArray += "SETTINGS: MINIPLAYER_HORIZONTAL_DRAG"
        settingArray += "SETTINGS: MINIPLAYER_DISABLE_HORIZONTAL_DRAG_PLAYBACK"
        // 21.39 always has the horizontal drag, so the settings start on there.
        rows.show(PlayerMiniplayerSettings.miniplayerHorizontalDrag.copy(default = is_21_39_or_greater))
        rows.show(PlayerMiniplayerSettings.miniplayerDisableHorizontalDragPlayback.copy(default = is_21_39_or_greater))
        settingArray += "SETTINGS: MINIPLAYER_DISABLE_HORIZONTAL_REPOSITION"

        settingArray += if (is_21_29_or_greater) {
            "SETTINGS: MINIPLAYER_TYPE_21_29"
        } else if (is_20_37_or_greater) {
            "SETTINGS: MINIPLAYER_TYPE_20_37"
        } else {
            "SETTINGS: MINIPLAYER_TYPE_20_03"
        }

        // endregion

        // region Add hooks to hide modern miniplayer buttons.

        val buttons = mutableListOf(
            MiniplayerModernExpandButtonFingerprintMatch1 to MiniplayerPatch.hideMiniplayerExpandButton,
            MiniplayerModernCloseButtonFingerprintMatch1 to MiniplayerPatch.hideMiniplayerCloseButton,
            MiniplayerModernActionButtonFingerprintMatch1 to MiniplayerPatch.hideMiniplayerActionButton,
        )
        if (!is_21_29_or_greater) {
            buttons += MiniplayerModernOverlayViewFingerprintMatch1 to MiniplayerPatch.adjustMiniplayerOpacity
        }
        buttons.forEach { (view, hook) ->
            view.captureAs("view").after { call(hook, capture("view")) }
        }

        val hasDefaultOverlayHooks = is_21_29_or_greater ||
            (is_20_05_or_greater && installLegacyOverlayButtons())
        if (hasDefaultOverlayHooks && installDefaultMiniplayerTouchObserver()) {
            method("defaultMiniplayerOverlayCapability") {
                inClass(klass("Lapp/morphe/extension/youtube/patches/player/MiniplayerPatch;"))
                name("supportsDefaultOverlayButtons")
                params()
                returns("Z")
            }.alwaysReturn(true)
        } else if (is_20_05_or_greater) {
            log.warn("\"Hide overlay buttons\" for Default is unavailable: missing native miniplayer controls.")
        }

        // 21.39: the lazily created miniplayer views are wrapped by the controls class, and the (View)V
        // listener that received every view is gone. Only the old listener is hooked if it still exists,
        // otherwise the subtitle TextView is hooked where it is looked up.
        val addViewListener = miniplayerModernAddViewListenerFingerprint.all.firstOrNull()
            ?.takeIf { it.name != "onViewAttachedToWindow" && it.name != "onViewDetachedFromWindow" }

        if (addViewListener != null) {
            addViewListener.before { MiniplayerPatch.hideMiniplayerSubTexts(param(0)) }
        } else {
            val subtitleText = MiniplayerModernSubtitleTextFingerprint.all.firstOrNull()
            if (subtitleText != null) {
                subtitleText.miniplayerModernSubtitleText().captureAs("subtitle").after {
                    MiniplayerPatch.hideMiniplayerSubTexts(capture("subtitle"))
                }
            } else {
                log.warn("\"Hide subtexts\" is not supported in this version. Use YouTube versions up to 21.39.")
            }
        }

        // endregion

        // region Fix minimal miniplayer using the wrong pause/play bold icons

        // Fix bold icons always shown for 20.31 to 21.16
        if (is_20_31_or_greater && !is_21_29_or_greater) {
            MiniplayerSetIconsLegacyFingerprint.points { invokeInterface { returns("Z"); params() } }.forEach {
                next { opcode(Opcode.MOVE_RESULT) }.overrideResult { call(MiniplayerPatch.allowBoldIcons, it) }
            }
        }

        // endregion

        // region Minimal miniplayer.

        val canBuildGlass = is_20_37_or_greater || (is_20_05_or_greater &&
                runCatching {
                    MiniplayerLegacyControlsFingerprintMatch1.index
                    MiniplayerLegacyControlsVisibilityFingerprintMatch1.index
                    MiniplayerSetIconsFingerprintMatch0.index
                    MiniplayerOffscreenHandlerFingerprint.method
                    MiniplayerHorizontalRepositionFingerprintMatch0.index
                }.isSuccess)
        if (canBuildGlass) {
            if (is_21_39_or_greater) {
                val measure = method("Minimal bar container measure") {
                    name("onMeasure")
                    custom { classDef.descriptor == "Lcom/google/android/apps/youtube/app/watch/nextgenwatch/ui/NextGenWatchLayout;" }
                }
                runCatching {
                    val containerField = measure.points {
                        invokeVirtual { params(); returns("Z") }
                        then { opcode(Opcode.MOVE_RESULT) }
                        then { opcode(Opcode.IF_EQZ) }
                        then { invokeInterface { returns("Landroid/graphics/Rect;") } }
                        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
                        then { invokeInterface { returns("Landroid/graphics/Rect;") } }
                        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
                        then { opcode(Opcode.IGET_OBJECT) }
                        then { opcode(Opcode.IGET_OBJECT); field { type("Landroid/view/View;") } }
                    }.single().previous { opcode(Opcode.IGET_OBJECT) }.instruction.fieldRef!!
                    val visibility = methods("Minimal bar container visibility") {
                        inClass(classTarget("Minimal watch layout") { measure.method.classDef })
                        params(); returns("V")
                        custom { instructions.any { it.fieldRef == containerField } }
                    }.points {
                        opcode(Opcode.IGET_OBJECT); where { fieldRef == containerField }
                        then { opcode(Opcode.IGET_OBJECT); field { type("Landroid/view/View;") } }
                        then(within = 10) { invokeStatic { params("Landroid/view/View;", "Z"); returns("V") } }
                    }.single()
                    visibility.captureArgumentAs("view", 0).captureArgumentAs("shown", 1).before {
                        capture("shown").assign(MinimalMiniplayerPatch.showBarContainer(capture("view"), capture("shown")))
                    }
                    MinimalMiniplayerPatch.isBarContainerVisibilityHooked.target.alwaysReturn(true)
                }.onFailure { log.warn("Glass miniplayer: container visibility hook unavailable; retaining stock slide visibility: ${it.message}") }
            }
            if (is_21_13_or_greater && !is_21_14_or_greater) {
                // The native miniplayer maps the response to (title, author, live).
                // Read the title on the foreground ID path, never from a prefetched response.
                val idGetter = videoIdRead.previous {
                    invokeInterface { params(); returns("Ljava/lang/String;") }
                }
                val id = idGetter.instruction.methodRef!!
                val metadata = method("Native miniplayer title and author") {
                    returns("Lj$/util/Optional;")
                    params("Ljava/lang/Object;")
                    calls { owner(id.definingClass); params(); returns("Ljava/lang/String;") }
                    calls { name("<init>"); params("Ljava/lang/String;", "Ljava/lang/String;", "Z") }
                }
                val title = metadata.point {
                    invokeDirect { name("<init>"); params("Ljava/lang/String;", "Ljava/lang/String;", "Z") }
                }.writer(1).previous {
                    invokeInterface { owner(id.definingClass); params(); returns("Ljava/lang/String;") }
                }.instruction.methodRef!!
                idGetter.captureArgumentAs("response", 0).before {
                    val response = capture("response")
                    MiniplayerPatch.setMinimalTitle(
                        response.callInterface(id.definingClass, id.name, id.proto),
                        response.callInterface(title.definingClass, title.name, title.proto),
                    )
                }
                MiniplayerLegacyControlsFingerprintMatch1.captureAs("nativeControls").after {
                    MiniplayerPatch.bindMinimalTitle(capture("nativeControls"))
                }
            }

            MiniplayerLegacyControlsFingerprintMatch1.captureAs("controls").after {
                MinimalMiniplayerPatch.setLegacyControls(capture("controls"))
            }

            MiniplayerLegacyControlsVisibilityFingerprintMatch1.captureAs("visibility", "I").after {
                capture("visibility").assign(MinimalMiniplayerPatch.getLegacyControlsVisibility(capture("visibility")))
            }

            // YouTube sets the action button icon together with its content description, which
            // is the exact playback state at the moment it changes.
            MiniplayerSetIconsFingerprintMatch0.after { MinimalMiniplayerPatch.setPlaybackIcon(param(1)) }

            // Only this method recalculates the rect the video is laid out with. Insert after
            // the early return, so the unchanged rect is what gets compared.
            MiniplayerHorizontalRepositionFingerprintMatch0.before {
                param(0).assign(MinimalMiniplayerPatch.getMinimalBarBounds(param(0)))
            }

            // Written on the rect itself rather than through its getter, because the field is
            // also read directly, including while animating.
            MiniplayerHorizontalRepositionFingerprint.points {
                invokeStatic { params("F", "Landroid/graphics/Rect;", "Landroid/graphics/Rect;"); returns("V") }
            }.forEach {
                captureArgumentAs("videoRect", 2).after { MinimalMiniplayerPatch.applyVideoRect(capture("videoRect")) }
            }

            MiniplayerOffscreenHandlerFingerprint.before {
                val bounds = MinimalMiniplayerPatch.getMiniplayerBounds(param(0), param(1), param(2), param(3))
                param(0).assign(bounds.field(rectLeft))
                param(1).assign(bounds.field(rectTop))
                param(2).assign(bounds.field(rectRight))
                param(3).assign(bounds.field(rectBottom))
            }
        }

        // The progress bar under the glass bar is cut to the straight bottom edge of the glass.
        seekbarOnDrawFingerprint.before { MinimalMiniplayerPatch.clipSeekbar(thisObject, param(0)) }
        if (canBuildGlass) GlassMinimalMiniplayer.isSupported.target.alwaysReturn(true)

        // endregion

        if (!is_21_29_or_greater) {
            settingArray += "SETTINGS: MINIPLAYER_TYPE_MODERN"
        }

        if (is_20_37_or_greater) {
            settingArray += "SETTINGS: MINIPLAYER_HIDE_TITLE"
        }

        // region add settings

        rows.addPreference(settingArray)
        MINIPLAYER.markIncluded()

        // endregion

    }
}
