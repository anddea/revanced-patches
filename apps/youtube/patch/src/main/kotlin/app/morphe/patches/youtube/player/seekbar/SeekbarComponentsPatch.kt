/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */


package app.morphe.patches.youtube.player.seekbar

import app.morphe.extension.youtube.patches.bindings.CustomSeekbarThumbPatch
import app.morphe.extension.youtube.patches.bindings.LivestreamDVRPatch
import app.morphe.extension.youtube.patches.bindings.SeekbarThumbnailPreviewPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.player.bindings.SeekbarColorPatch
import app.morphe.extension.youtube.settings.PlayerSeekbarSettings
import app.morphe.extension.youtube.settings.preference.bindings.CustomSeekbarThumbPicker
import app.morphe.patches.shared.drawable.addDrawableColorHook
import app.morphe.patches.shared.drawable.drawableColorHookPatch
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.mainactivity.onCreateMethod
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.misc.chapters.TimelineMarkerFingerprint
import app.morphe.patches.youtube.misc.chapters.chaptersHookPatch
import app.morphe.patches.youtube.misc.chapters.getTimelineMarkersArrayFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.flyoutmenu.flyoutMenuHookPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.patch.PatchList.SEEKBAR_COMPONENTS
import app.morphe.patches.youtube.utils.playerSeekbarColorFingerprint
import app.morphe.patches.youtube.utils.playservice.is_19_49_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_37_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_12_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_21_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.inlineTimeBarColorizedBarPlayedColorDark
import app.morphe.patches.youtube.utils.resourceid.inlineTimeBarPlayedNotHighlightedColor
import app.morphe.patches.youtube.utils.resourceid.reelTimeBarPlayedColor
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.resourceid.ytStaticBrandRed
import app.morphe.patches.youtube.utils.seekbarOnDrawFingerprint
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.totalTimeFingerprint
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onSummary
import app.reseam.patch.types.MethodRef

private val rows = SettingsRows()

/** Replaces the color the first `move-result` after [literal] reads with what [hook] returns for it. */
private fun MethodTarget.overrideColorAfter(literal: Long, hook: ExtMethod = SeekbarColorPatch.getVideoPlayerSeekbarColor) =
    point { literal(literal) }.next { opcode(Opcode.MOVE_RESULT) }.overrideResult { call(hook, it) }

private fun ValueRef.callVirtual(method: MethodRef, vararg args: ValueRef) =
    callVirtual(method.definingClass, method.name, method.proto, *args)

@Suppress("unused")
val seekbarComponentsPatch = patch(SEEKBAR_COMPONENTS.title) {
    description(SEEKBAR_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        drawableColorHookPatch,
        flyoutMenuHookPatch,
        mainActivityResolvePatch,
        sharedResourceIdPatch,
        settingsPatch,
        videoInformationPatch,
        versionCheckPatch,
        resourceMappingPatch,
        chaptersHookPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        installBufferedSeekbar()

        var settingArray = arrayOf(
            "PREFERENCE_SCREEN: PLAYER",
            "SETTINGS: SEEKBAR_COMPONENTS"
        )
        onAction(PlayerSeekbarSettings.customSeekbarThumbFilePicker) { CustomSeekbarThumbPicker.pick(activity) }
        onSummary(PlayerSeekbarSettings.customSeekbarThumbFilePicker) { returnValue(CustomSeekbarThumbPicker.summary()) }

        // The seekbar preview hook on the time bar's touch handler runs before the hooks below
        // that the same handler gets on 21.04+.
        val updatePointMethod = checkNotNull(SeekbarUpdatePointFingerprintMatch1.instruction.methodRef)
        SeekbarHandlerOnTouchFingerprint.before {
            PlayerPatch.onSeekbarTouch(param(0))
            val point = newInstance("Landroid/graphics/Point;")
            thisObject.callInterface(updatePointMethod.definingClass, updatePointMethod.name, updatePointMethod.proto, point)
            SeekbarThumbnailPreviewPatch.updateThumbnailPreview(thisObject, param(0), point)
        }

        // The time bar forwards non-scrubbing taps to overlay controls with performClick(),
        // bypassing their touch listeners. Restrict timestamp clicks to the text row.
        val forwardedClicks = SeekbarHandlerOnTouchFingerprint.points {
            invokeVirtual { name("performClick"); params(); returns("Z") }
        }.all
        check(forwardedClicks.isNotEmpty()) { "Seekbar forwarded click not found" }
        forwardedClicks.forEach { it.redirectTo(PlayerPatch.performSeekbarClick) }

        // region patch for enable seekbar tapping patch

        if (is_21_04_or_greater) {
            val tapToSeekMethods = listOf(
                checkNotNull(ModernOnTouchEventHandlerFingerprintMatch0.instruction.methodRef),
                checkNotNull(ModernOnTouchEventHandlerFingerprintMatch13.instruction.methodRef),
            )

            // The tap position is read at the point's constructor, before the call the taps are sent after.
            ModernTapToSeekFingerprintMatch2.captureArgumentAs("xAxis", 1)
                .next { invokeStatic { owner("Lj$/util/Optional;"); name("of") } }
                .next { opcode(Opcode.IPUT_OBJECT); field { type("Lj$/util/Optional;") } }
                .next { opcode(Opcode.INVOKE_VIRTUAL) }
                .also { check(it.index == ModernTapToSeekFingerprintMatch6.index) { "The taps go after another call" } }
                .captureArgumentAs("timeBar", 0).after {
                whenTrue(PlayerPatch.enableSeekbarTapping()) {
                    tapToSeekMethods.forEach { capture("timeBar").callVirtual(it, capture("xAxis")) }
                }
            }

            // A tap opens the scrub when the finger touches the time bar, and the scrub is closed
            // when the finger is lifted. The time bar ignores the touch events while it is disabled,
            // such as while the video length is unknown, so a tap left the scrub open. Then the
            // player kept acting as if the time bar was still scrubbed, for example the "More videos"
            // button in fullscreen did nothing until the device was rotated.
            // The scrub is completed the same way the time bar does when the player controls are hidden.
            val isScrubbingMethod = checkNotNull(TimeBarCompleteHiddenScrubFingerprintMatch0.instruction.methodRef)
            val completeScrubMethod = checkNotNull(TimeBarCompleteHiddenScrubFingerprintMatch3.instruction.methodRef)
            TimeBarCompleteHiddenScrubFingerprint.before {
                whenTrue(PlayerPatch.shouldCompleteScrub(thisObject, param(0))) {
                    whenTrue(thisObject.callVirtual(isScrubbingMethod)) { thisObject.callVirtual(completeScrubMethod) }
                }
            }
        } else {
            val pointConstructor = SeekbarTappingFingerprint.points {
                invokeDirect { owner("Landroid/graphics/Point;"); name("<init>"); params("I", "I") }
            }.all.last().captureArgumentAs("xAxis", 1)
            val tapSeek = pointConstructor.next { invokeVirtual { returns("V"); params() } }
            val tapSeekClass = checkNotNull(tapSeek.instruction.methodRef).definingClass

            // The two (I)V methods of the time bar that are 10 instructions long and set the seek type 1 or 2.
            val tapSeekMethods = bytecode.findClass(tapSeekClass)!!.methods
                .filter { it.instructionCount == 10 && it.instructions[6].opcode == Opcode.CONST_4 }
                .associateBy { it.instructions[6].literal }
            val pMethod = checkNotNull(tapSeekMethods[1L]) { "pMethod not found" }
            val oMethod = checkNotNull(tapSeekMethods[2L]) { "oMethod not found" }

            tapSeek.captureArgumentAs("timeBar", 0).after {
                whenTrue(PlayerPatch.enableSeekbarTapping()) {
                    listOf(pMethod, oMethod).forEach {
                        capture("timeBar").callVirtual(it.owner, it.name, "(I)V", capture("xAxis"))
                    }
                }
            }
        }

        // endregion

        // region patch for append time stamps information

        // The native timestamp listener is assigned by callers of the time counter.
        // Wrap their listeners, only the timestamp container enables the menu behavior.
        val timeCounterClass = totalTimeFingerprint.owner
        val timestampListeners = methods("time counter click listeners") {
            accesses { owner(timeCounterClass) }
            calls { name("setOnClickListener"); params($$"Landroid/view/View$OnClickListener;") }
        }.points { invoke { name("setOnClickListener"); params($$"Landroid/view/View$OnClickListener;") } }.all
        check(timestampListeners.isNotEmpty()) { "Timestamp click listener not found" }
        timestampListeners.forEach { it.redirectTo(PlayerPatch.setTimestampClickListener) }

        totalTimeFingerprint.point { invoke { name("getString") } }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }.captureAs("timeText")
            .next { invoke { name("getText") } }
            .also { check(it.index == totalTimeFingerprint.point { invoke { name("getText") } }.index) { "The time text is read after getText" } }
            .captureArgumentAs("textView", 0).before {
            PlayerPatch.setContainerClickListener(capture("textView"))
            capture("timeText").assign(PlayerPatch.appendTimeStampInformation(capture("timeText")))
        }

        // endregion

        // region patch for seekbar color

        playerSeekbarColorFingerprint.overrideColorAfter(inlineTimeBarColorizedBarPlayedColorDark)
        playerSeekbarColorFingerprint.overrideColorAfter(inlineTimeBarPlayedNotHighlightedColor)
        ShortsSeekbarColorFingerprint.overrideColorAfter(reelTimeBarPlayedColor)

        if (is_21_21_or_greater) {
            ShortsWhiteSeekbarFeatureFlagFingerprint.forEach {
                point { literal(SHORTS_WHITE_SEEKBAR_FEATURE_FLAG) }.insertLiteralOverride(false)
            }
        }

        ControlsOverlayStyleFingerprintMatch0.next { }.callee().before {
            param(0).assign(SeekbarColorPatch.getVideoPlayerSeekbarClickedColor(param(0)))
        }

        addDrawableColorHook(SeekbarColorPatch.getLithoColor)

        PlayerSeekbarGradientConfigFingerprint.point { literal(PLAYER_SEEKBAR_GRADIENT_FEATURE_FLAG) }
            .insertLiteralOverride(SeekbarColorPatch.playerSeekbarGradientEnabled)

        val handleColorConstructors = if (is_20_37_or_greater) {
            listOf(PlayerSeekbarHandleColorSecondaryFingerprint)
        } else {
            listOf(PlayerSeekbarHandleColorPrimaryFingerprint, PlayerSeekbarHandleColorSecondaryFingerprint)
        }
        handleColorConstructors.forEach { it.overrideColorAfter(ytStaticBrandRed, SeekbarColorPatch.getVideoPlayerSeekbarColorAccent) }

        // If hiding feed seekbar thumbnails, then turn off the Cairo gradient
        // of the watch history menu items as they use the same gradient as the
        // player and there is no easy way to distinguish which to use a transparent color.
        WatchHistoryMenuUseProgressDrawableFingerprint.all.singleOrNull()
            ?.point { invoke { owner("Landroid/widget/ProgressBar;"); name("setMax") } }
            ?.next { opcode(Opcode.MOVE_RESULT) }
            ?.overrideResult { call(SeekbarColorPatch.showWatchHistoryProgressDrawable, it) }

        LithoLinearGradientFingerprint.before {
            param(4).assign(SeekbarColorPatch.getLithoLinearGradient(param(4), param(5)))
        }

        if (is_19_49_or_greater) {
            PlayerLinearGradientFingerprintMatch1.captureAs("colors", "[I").after {
                capture("colors").assign(SeekbarColorPatch.getPlayerLinearGradientCoordinates(capture("colors"), param(0), param(1)))
            }

            // Adjust gradient seekbar bounds / positions
            PlayerLinearGradientFingerprint.points { opcode(Opcode.FILL_ARRAY_DATA) }.forEach {
                previous { opcode(Opcode.NEW_ARRAY) }.captureAs("positions", "[F")
                    .next { opcode(Opcode.FILL_ARRAY_DATA) }
                    .after { SeekbarColorPatch.setSeekbarGradientPositions(capture("positions")) }
            }
        }

        // Set seekbar thumb color
        // The handle color constructors hold the same instructions until their color is hooked above.
        SeekbarThumbFingerprint.all.first { thumb -> handleColorConstructors.none { it.descriptor == thumb.descriptor } }
            .points { opcode(Opcode.MOVE_RESULT) }.all.last().captureAs("thumbColor").after {
            capture("thumbColor").assign(SeekbarColorPatch.setSeekbarThumbColor())
        }

        settingArray += "SETTINGS: CUSTOM_SEEKBAR_COLOR_ACCENT"

        // region apply seekbar custom color to splash screen animation.

        val setAnimationInt = LottieAnimationViewSetAnimationIntFingerprint
        onCreateMethod.points { invoke { owner(LOTTIE_ANIMATION_VIEW_CLASS_TYPE); name(setAnimationInt.name) } }.forEach {
            redirectTo(SeekbarColorPatch.setSplashAnimationLottie)
        }

        // Add non obfuscated method aliases for `setAnimation(int)`
        // and `setAnimation(InputStream, String)` so extension code can call them.
        val lottieView = klass(LOTTIE_ANIMATION_VIEW_CLASS_TYPE)
        lottieView.addMethod("patch_setAnimation", "(I)V", accessFlags = AccessFlags.PUBLIC) {
            thisObject.call(setAnimationInt, param(0))
            returnVoid()
        }
        val fromJsonInputStream = LottieCompositionFactoryFromJsonInputStreamFingerprint
        val setAnimationComposition = lottieSetAnimationCompositionFingerprint(fromJsonInputStream.returnType)
        lottieView.addMethod(
            "patch_setAnimation",
            "(Ljava/io/InputStream;Ljava/lang/String;)V",
            accessFlags = AccessFlags.PUBLIC,
        ) {
            thisObject.call(setAnimationComposition, call(fromJsonInputStream, param(0), param(1)))
            returnVoid()
        }

        // endregion

        // region patch for hide chapter

        if (is_21_04_or_greater) {
            val timelineMarkerArray = "[${TimelineMarkerFingerprint.owner}"
            getTimelineMarkersArrayFingerprint(TimelineMarkerFingerprint.owner).before {
                whenTrue(PlayerPatch.disableSeekbarChapters()) { returnValue(newArray(timelineMarkerArray, int(0))) }
            }
        } else {
            TimelineMarkerArrayFingerprint.before {
                whenTrue(PlayerPatch.disableSeekbarChapters()) {
                    returnValue(newArray("[Lcom/google/android/libraries/youtube/player/features/overlay/timebar/TimelineMarker;", int(0)))
                }
            }
        }

        PlayerButtonsVisibilityFingerprint.point { opcode(Opcode.INVOKE_INTERFACE) }.captureArgumentAs("view", 1).before {
            whenTrue(PlayerPatch.hideSeekbarChapterLabel(capture("view"))) { returnVoid() }
        }

        // endregion

        // region patch for hide seekbar

        // The custom thumb and the preview still get the view while the seekbar is hidden.
        CustomSeekbarThumbOnDrawFingerprint.before { CustomSeekbarThumbPatch.setSeekbarView(thisObject) }
        seekbarOnDrawFingerprint.before { SeekbarThumbnailPreviewPatch.setSeekbarRectangle(thisObject) }
        seekbarOnDrawFingerprint.before {
            whenTrue(PlayerPatch.hideSeekbar()) { returnVoid() }
        }

        // endregion

        // region patch for fullscreen large seekbar

        if (is_20_28_or_greater) {
            // 21.39: the feature flag (45691569) no longer exists in the app (the behavior was
            // removed/hardcoded), so there is nothing to hook. Skip instead of failing the patch.
            val largeSeekbarFlags = FullscreenLargeSeekbarFeatureFlagFingerprint.all

            if (largeSeekbarFlags.isEmpty()) {
                // 21.39: flag removed; the large style is a boolean field on the seekbar state class
                // (Larco;->B), written by FullscreenLargeSeekbarStateWriterFingerprint. It is true only in
                // fullscreen, so every reader keeps it only when the setting is on.
                val stateWrite = FullscreenLargeSeekbarStateWriterFingerprint.all.singleOrNull()
                    ?.let { FullscreenLargeSeekbarStateWriterFingerprintMatch9.all.first() }

                if (stateWrite == null) {
                    log.warn("\"Enable fullscreen large seekbar\" is not supported in this version. Use YouTube versions up to 21.39.")
                } else {
                    val state = stateWrite.field("fullscreenLargeSeekbarState")
                    val readers = methods("fullscreen large seekbar state readers") {
                        accesses { owner(state.owner); name(state.name); type("Z") }
                    }.points { opcode(Opcode.IGET_BOOLEAN); field { owner(state.owner); name(state.name) } }.all

                    if (readers.isEmpty()) {
                        log.warn("\"Enable fullscreen large seekbar\" is not supported in this version. Use YouTube versions up to 21.39.")
                    }

                    readers.forEach {
                        it.overrideResult { call(PlayerPatch.useFullscreenLargeSeekbarState, it) }
                    }
                }
            }

            largeSeekbarFlags.forEach {
                it.point { literal(45691569L) }.insertLiteralOverride(PlayerPatch.useFullscreenLargeSeekbar)
            }
        }

        // endregion

        // region patch for hide time stamp

        TimeCounterFingerprint.before {
            whenTrue(PlayerPatch.hideTimeStamp()) { returnVoid() }
        }

        // endregion


        // region patch for livestream dvr

        VideoStreamingDataAllowSeekingFingerprint.points { opcode(Opcode.RETURN) }.forEach {
            captureArgumentAs("allowSeeking", 0).before {
                capture("allowSeeking").assign(LivestreamDVRPatch.enableLivestreamDVR(capture("allowSeeking")))
            }
        }

        FormatStreamModelMaxDVRDurationFingerprintMatch2.captureArgumentAs("maxDvrDuration", 0).before {
            capture("maxDvrDuration").assign(LivestreamDVRPatch.overrideMaxDVRDurationSeconds(capture("maxDvrDuration")))
        }

        settingArray += "SETTINGS: LIVESTREAM_DVR"

        // endregion

        // region patch for seekbar thumbnail preview

        // To show the thumbnail during the use of slide to seek feature.
        val slideSeekbarFields = listOf(
            SlideSeekbarGetViewControllerFingerprintMatch0,
            SlideSeekbarGetViewControllerFingerprintMatch1,
            SlideSeekbarGetViewControllerFingerprintMatch3,
        ).map { it.field() }
        SlideSeekbarHandlerOnTouchFingerprint.before {
            val seekbar = slideSeekbarFields.fold(thisObject) { value, field -> value.field(field) }
            val point = newInstance("Landroid/graphics/Point;")
            seekbar.callInterface(updatePointMethod.definingClass, updatePointMethod.name, updatePointMethod.proto, point)
            SeekbarThumbnailPreviewPatch.updateThumbnailPreview(param(0), param(1), point)
        }

        SeekbarFineScrubbingBitmapFingerprint.point { }.after {
            SeekbarThumbnailPreviewPatch.setFineScrubbingPreviewBitmap(param(0))
        }

        // The app cuts storyboard frames with the frame size of the storyboard spec,
        // which can be smaller than the frames of the storyboard image.
        // The decoder is cast before the frame rect is read.
        StoryboardFrameRegionFingerprintMatch2.writer(0).captureAs("decoder")
            .next { invoke(Opcode.INVOKE_VIRTUAL) { params("I"); returns("Landroid/graphics/Rect;") } }
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .also { check(it.index == StoryboardFrameRegionFingerprintMatch1.index) { "The decoder is cast after the frame rect" } }
            .captureAs("frameRect").after {
            SeekbarThumbnailPreviewPatch.fixStoryboardFrameRect(capture("frameRect"), capture("decoder"))
        }

        if (is_21_12_or_greater) {
            SeekbarBigBoardsUpdateFingerprint
        } else {
            SeekbarBigBoardsUpdateLegacyFingerprint
        }.before {
            whenTrue(SeekbarThumbnailPreviewPatch.disableBigBoardUpdate()) { returnFalse() }
        }

        // The full screen seek preview fits in the player, also when the video is zoomed to fill the screen.
        // Scale it to the video when it is shown.
        val seekMethod = checkNotNull(SeekbarBigBoardsScrubFingerprintMatch0.instruction.methodRef)
        SeekbarBigBoardsScrubFingerprint.points {
            invokeDirect { owner(seekMethod.definingClass); name(seekMethod.name); returns("V") }
            where { methodRef?.proto == seekMethod.proto }
        }.all.last().previous { }.after {
            SeekbarThumbnailPreviewPatch.setBigBoardScale(thisObject.fieldOfType("Landroid/widget/ImageView;"))
        }

        if (is_21_21_or_greater) {
            ShortsDisableSeekbarThumbnailsFeatureFlagFingerprint.forEach {
                point { literal(45787901L) }.insertLiteralOverride(SeekbarThumbnailPreviewPatch.disableShortsSeekbarThumbnails)
            }
        }

        // endregion

        CustomSeekbarThumbOnDrawFingerprintMatch2.all.last().redirectTo(CustomSeekbarThumbPatch.drawCircle)

        // region add settings

        rows.addPreference(settingArray)
        SEEKBAR_COMPONENTS.markIncluded()

        // endregion

    }
}
