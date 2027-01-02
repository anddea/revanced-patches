/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.player.components

import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.player.bindings.RelatedVideoPatch
import app.morphe.extension.youtube.patches.player.bindings.RelatedVideoResults
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.makePublic
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.misc.fix.proto.immutableMethod
import app.morphe.patches.shared.misc.fix.proto.mutableCopyMethod
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.spans.addSpanFilter
import app.morphe.patches.shared.spans.inclusiveSpanPatch
import app.morphe.patches.shared.textcomponent.hookSpannableString
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.morphe.patches.youtube.shared.WatchNextResponseParserFingerprintMatch2
import app.morphe.patches.youtube.utils.bottomsheet.bottomSheetHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.dismiss.dismissPlayerHookPatch
import app.morphe.patches.youtube.utils.engagement.engagementPanelHookPatch
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.extension.Constants.SPANS_PATH
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.fix.endscreensuggestedvideo.endScreenSuggestedVideoPatch
import app.morphe.patches.youtube.utils.fix.fullscreen.fixFullscreenMoreVideosPatch
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.PLAYER_COMPONENTS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_09_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_12_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_04_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_07_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_11_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.darkBackground
import app.morphe.patches.youtube.utils.resourceid.donationCompanion
import app.morphe.patches.youtube.utils.resourceid.eduOverlayStub
import app.morphe.patches.youtube.utils.resourceid.scrimOverlay
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.resourceid.tapBloomView
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.utils.youtubeControlsOverlayFingerprint
import app.morphe.patches.youtube.video.information.hookVideoInformation
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.after
import app.morphe.patches.youtube.utils.playservice.is_21_42_or_greater
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.types.Instruction
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.method
import app.reseam.patch.dex.returnType

private val rows = SettingsRows()

/** The register a `cmpl-float` compares its first operand with. */
private val Instruction.comparedRegister get() = (this as Instruction.Reg3).field0.regC.toInt()

internal val speedOverlayPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
        textComponentPatch,
        versionCheckPatch,
    )

    execute {
        /** Continues at [skipTo] unless the speed overlay is disabled. */
        fun PointTarget.hookSpeedOverlay(skipTo: PointTarget) =
            before { whenFalse(PlayerPatch.disableSpeedOverlay()) { jumpTo(skipTo) } }

        // Newer players have two speed-setting paths. Override both comparisons so holding
        // can slow playback down too, while leaving the saved speed intact for release.
        fun MethodTarget.hookRelativeSpeedValue(speedValue: PointTarget) {
            val relative = speedValue.next { opcode(Opcode.CMPL_FLOAT) }
            val speedRegister = relative.instruction.comparedRegister
            val end = relative.next { opcode(Opcode.RETURN_VOID) }
            points { opcode(Opcode.CMPL_FLOAT) }.all
                .filter { it.index >= relative.index && it.index < end.index && it.instruction.comparedRegister == speedRegister }
                .forEach {
                    it.captureArgumentAs("relativeSpeed", 0).before {
                        capture("relativeSpeed").assign(PlayerPatch.speedOverlayRelativeValue(capture("relativeSpeed")))
                    }
                }
        }

        // region patch for Disable speed overlay (Enable slide to seek)

        if (is_21_42_or_greater) {
            nextGenWatchLayoutSpeedState.hookSpeedOverlay(
                nextGenWatchLayoutSpeedState.next { opcode(Opcode.IGET_OBJECT) }
            )
        } else {
            nextGenWatchLayoutFingerprint.apply {
                val booleanValue = point { invoke { name("booleanValue") } }
                val ownFieldRead: app.reseam.patch.PointMatch.() -> Unit = {
                    opcode(Opcode.IGET_OBJECT)
                    field { owner(nextGenWatchLayoutFingerprint.owner) }
                }
                val insert = points(block = ownFieldRead).all.first { it.index >= booleanValue.index - 10 }
                insert.after { whenFalse(PlayerPatch.disableSpeedOverlay()) { jumpTo(booleanValue.next(block = ownFieldRead)) } }
            }
        }

        val slideToSeekBooleanMethod = slideToSeekMotionEventFingerprintMatch0.next { }.callee()
        // Skips reading the field and the call after it unless the speed overlay is disabled.
        slideToSeekMotionEventFingerprintMatch5.previous { opcode(Opcode.IGET_OBJECT) }
            .hookSpeedOverlay(slideToSeekMotionEventFingerprintMatch5.next { })

        slideToSeekBooleanMethod.point { opcode(Opcode.IGET_OBJECT) }
            .hookSpeedOverlay(slideToSeekBooleanMethod.points { opcode(Opcode.INVOKE_VIRTUAL) }.all.last())

        val slideToSeekConstructor = klass(slideToSeekBooleanMethod.owner).methods("slide to seek constructor") {
            name("<init>")
            firstInAppOrder()
        }.all.first()
        val slideToSeekSyntheticClass = checkNotNull(
            slideToSeekConstructor.points { opcode(Opcode.NEW_INSTANCE) }.all.last().instruction.typeRef
        )
        val slideToSeekSyntheticMethod = klass(slideToSeekSyntheticClass).method("run")

        slideToSeekSyntheticMethod.apply {
            val speedValue = point { literal(2.0f.toRawBits().toLong()) }
            val speedOverlayReturn = speedValue.next { opcode(Opcode.RETURN_VOID) }
            val skipTo = if (is_21_07_or_greater) speedOverlayReturn else speedOverlayReturn.next { }
            points { invoke { name("removeCallbacks") } }.all.last { it.index < speedValue.index }
                .next { }
                .hookSpeedOverlay(skipTo)

            // endregion

            // region patch for Custom speed overlay float value

            speedValue.captureAs("speedValue", "F").after {
                capture("speedValue").assign(PlayerPatch.speedOverlayValue(capture("speedValue")))
            }
            hookRelativeSpeedValue(speedValue)
        }

        hookSpannableString(PlayerPatch.onCharSequenceLoaded)

        // endregion
    }
}

private const val PLAYER_COMPONENTS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/PlayerComponentsFilter;"
private const val SANITIZE_VIDEO_SUBTITLE_FILTER_CLASS_DESCRIPTOR =
    "$SPANS_PATH/SanitizeVideoSubtitleFilter;"

@Suppress("unused")
val playerComponentsPatch = patch(PLAYER_COMPONENTS.title) {
    description(PLAYER_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        bottomSheetHookPatch,
        endScreenSuggestedVideoPatch,
        engagementPanelHookPatch,
        fixProtoLibraryPatch,
        fixFullscreenMoreVideosPatch,
        dismissPlayerHookPatch,
        inclusiveSpanPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        playerTypeHookPatch,
        sharedResourceIdPatch,
        speedOverlayPatch,
        videoInformationPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        // region patch for custom player overlay opacity

        youtubeControlsOverlayFingerprint.point { literal(scrimOverlay) }
            .next { opcode(Opcode.CHECK_CAST) }
            .also { check(it.instruction.typeRef == "Landroid/widget/ImageView;") { "The scrim overlay is not an ImageView" } }
            .captureAs("scrimOverlay")
            .after { PlayerPatch.changeOpacity(capture("scrimOverlay")) }

        // endregion

        // region patch for disable auto player popup panels

        playerPopupPanelsFingerprint.before {
            whenTrue(PlayerPatch.disableAutoPlayerPopupPanels()) { returnVoid() }
        }
        if (!is_20_05_or_greater) {
            // 19.28 has a config-controlled legacy route around the dispatcher.
            legacyPlayerPopupPanelsFingerprint.before {
                whenTrue(PlayerPatch.disableAutoPlayerPopupPanels()) { returnVoid() }
            }
        }

        // endregion

        // region patch for disable auto switch mix playlists

        hookVideoInformation(PlayerPatch.disableAutoSwitchMixPlaylists)

        // endregion

        // region patch for disable double tap chapters

        doubleTapInfoConstructorFingerprint.before {
            param(2).assign(PlayerPatch.disableDoubleTapChapters(param(2)))
        }
        doubleTapInfoGetSeekSourceFingerprint.before {
            param(0).assign(PlayerPatch.disableDoubleTapChapters(param(0)))
        }

        if (is_21_11_or_greater) {
            // Some accounts get the chapter skip turned off by the server config.
            DoubleTapChapterSkipConfigFingerprintMatch0.overrideResult {
                call(PlayerPatch.enableDoubleTapChaptersConfig, it)
            }
            DoubleTapChapterSkipFeatureFlagFingerprintMatch0.insertLiteralOverride(PlayerPatch.disableDoubleTapChaptersFeatureFlag)
        }

        // endregion

        // region patch for hide channel watermark

        watermarkFingerprintMatch2.overrideResult { call(PlayerPatch.hideChannelWatermark, it) }

        // endregion

        // region patch for hide crowdfunding box
        // YouTube 21.51 removes the donation_companion layout resource.
        if (donationCompanion != -1L) {
            crowdfundingBoxFingerprintMatch2.captureArgumentAs("crowdfundingBox", 1).before {
                PlayerPatch.hideCrowdfundingBox(capture("crowdfundingBox"))
            }
        }
        // endregion

        // region patch for hide double-tap overlay filter

        listOf(darkBackground, tapBloomView).forEach { literal ->
            quickSeekOverlayFingerprint.point { literal(literal) }
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("overlay")
                .after { PlayerPatch.hideDoubleTapOverlayFilter(capture("overlay")) }
        }

        // endregion

        // region patch for hide end screen cards

        listOf(
            endScreenElementLayoutCircleFingerprintMatch4,
            endScreenElementLayoutIconFingerprintMatch2,
            endScreenElementLayoutVideoFingerprintMatch4,
        ).forEach {
            it.captureAs("endScreenCard").after { PlayerPatch.hideEndScreenCards(capture("endScreenCard")) }
        }

        (if (is_21_04_or_greater) ModernEndScreenPlayerResponseFingerprint else endScreenPlayerResponseModelFingerprint)
            .before { whenTrue(PlayerPatch.shouldHideEndScreenCards()) { returnVoid() } }

        // endregion

        // region patch for hide filmstrip overlay

        fun MethodTarget.hookFilmstripOverlay() = before {
            whenTrue(PlayerPatch.hideFilmstripOverlay()) {
                if (returnType == "Z") returnFalse() else returnVoid()
            }
        }

        val filmStripOverlayFingerprints = mutableListOf(
            filmStripOverlayInteractionFingerprint,
            filmStripOverlayPreviewFingerprint,
        )

        if (is_20_12_or_greater) {
            filmStripOverlayMotionEventPrimaryFingerprintMatch0.before {
                whenTrue(PlayerPatch.hideFilmstripOverlay()) { returnVoid() }
            }
            filmStripOverlayMotionEventSecondaryFingerprintMatch0.next { opcode(Opcode.MOVE_RESULT) }
                .overrideResult { call(PlayerPatch.hideFilmstripOverlayOverride, it) }
        } else {
            filmStripOverlayFingerprints += filmStripOverlayConfigFingerprint
        }

        filmStripOverlayFingerprints.forEach { it.hookFilmstripOverlay() }

        // This is a new filmstrip overlay added to YouTube 20.05+
        // Disabling this flag is not related to the operation of the patch.
        if (is_20_05_or_greater) {
            overrideFeatureFlag(filmStripOverlayConfigV2Fingerprints, FILM_STRIP_OVERLAY_V2_FEATURE_FLAG) { bool(false) }
        }

        // endregion

        // region patch for hide info cards

        infoCardsIncognitoFingerprintMatch0.overrideResult { call(PlayerPatch.hideInfoCard, it) }

        // endregion

        // region patch for hide related videos

        val continuationsField = WatchNextResponseParserFingerprintMatch2.field("continuationsField")
        val resultsClass = continuationsField.owner
        val emptyProtobufListMethod = checkNotNull(
            klass(resultsClass).method("<init>") { params(); returns("V") }
                .points { invokeStatic { name("emptyProtobufList") } }.all.last().instruction.methodRef
        )
        val sectionIdentifierField = RelatedItemSectionFingerprintMatch1.field("sectionIdentifierField")
        val watchNextResponseModelClass = checkNotNull(WatchNextResponseModelClassResolverFingerprintMatch2.instruction.typeRef)

        val itemSectionRead = klass(watchNextResponseModelClass).methods("watch next results contents") {
            flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
            returns("V")
            params(resultsClass)
        }.points {
            opcode(Opcode.IGET_OBJECT)
            field { owner(resultsClass); type(emptyProtobufListMethod.returnType) }
            then { invokeInterface { name("iterator") } }
            then(within = ANYWHERE) { opcode(Opcode.IGET_OBJECT); field { type(sectionIdentifierField.owner) } }
        }.single()
        val contentsField = itemSectionRead
            .previous { opcode(Opcode.IGET_OBJECT); field { owner(resultsClass); type(emptyProtobufListMethod.returnType) } }
            .field("contentsField")
        val itemSectionRendererField = itemSectionRead.field("itemSectionRendererField")
        val itemContainerClass = itemSectionRendererField.owner

        val shelfRendererField = methods("shelf renderer field reader") {
            returns("Ljava/util/List;")
            params("Ljava/lang/Object;")
            strings("hint=%s,(%s=%s,cheatsheet=%b,key1=%s,w=%d,h=%d)")
        }.points {
            string("hint=%s,(%s=%s,cheatsheet=%b,key1=%s,w=%d,h=%d)")
            then(within = ANYWHERE) { opcode(Opcode.IGET_OBJECT); field { owner(itemContainerClass) } }
        }.single().field("shelfRendererField")

        val itemSectionRendererDefault = field(itemSectionRendererField.type, "a", itemSectionRendererField.type)
        val shelfRendererDefault = field(shelfRendererField.type, "a", shelfRendererField.type)
        makePublic(
            contentsField, continuationsField, itemSectionRendererField, shelfRendererField,
            itemSectionRendererDefault, shelfRendererDefault,
        )

        RelatedVideoResults.contents.implement {
            returnValue(param(0).cast(resultsClass).field(contentsField))
        }
        RelatedVideoResults.setContents.implement {
            param(0).cast(resultsClass).set(contentsField, param(1).cast(contentsField.type))
            returnVoid()
        }
        RelatedVideoResults.clearContinuations.implement {
            val empty = callStatic(emptyProtobufListMethod.definingClass, emptyProtobufListMethod.name, emptyProtobufListMethod.proto)
            param(0).cast(resultsClass).set(continuationsField, empty)
            returnVoid()
        }
        RelatedVideoResults.skipsCopy.implement {
            returnValue(param(0).cast(immutableMethod.owner).call(immutableMethod))
        }
        RelatedVideoResults.mutableCopy.implement {
            returnValue(call(mutableCopyMethod, param(0).cast(mutableCopyMethod.parameterTypes.single())))
        }
        RelatedVideoResults.clearItemSection.implement {
            param(0).cast(itemContainerClass).set(itemSectionRendererField, staticField(itemSectionRendererDefault))
            returnVoid()
        }
        RelatedVideoResults.clearShelf.implement {
            param(0).cast(itemContainerClass).set(shelfRendererField, staticField(shelfRendererDefault))
            returnVoid()
        }

        itemSectionRead.method.before { RelatedVideoPatch.filterRelatedVideos(param(0)) }

        // endregion

        // region patch for hide seek message

        if (!is_20_09_or_greater) {
            youtubeControlsOverlayFingerprint.point { literal(eduOverlayStub) }
                .next { checkCast("Landroid/view/ViewStub;") }
                .captureAs("eduOverlay")
                .after { capture("eduOverlay").assign(PlayerPatch.hideSeekMessage(capture("eduOverlay"))) }
        }

        // endregion

        // region patch for hide suggested actions

        suggestedActionsFingerprintMatch3.captureAs("suggestedActions").after {
            PlayerPatch.hideSuggestedActions(capture("suggestedActions"))
        }

        // endregion

        // region patch for skip autoplay countdown

        // This patch works fine when the [EndScreenSuggestedVideoPatch] patch is included.
        touchAreaOnClickListenerFingerprint.methods("touch area setOnClickListener") {
            params($$"Landroid/view/View$OnClickListener;")
            firstInAppOrder()
        }.all.first()
            .point { invokeVirtual { name("setOnClickListener") } }
            .captureArgumentAs("touchArea", 0)
            .after { PlayerPatch.skipAutoPlayCountdown(capture("touchArea")) }

        // endregion

        // region patch for hide video zoom overlay

        videoZoomSnapIndicatorFingerprint.before {
            whenTrue(PlayerPatch.hideZoomOverlay()) { returnVoid() }
        }

        // endregion

        addSpanFilter(SANITIZE_VIDEO_SUBTITLE_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(PLAYER_COMPONENTS_FILTER_CLASS_DESCRIPTOR)

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: PLAYER_COMPONENTS",
            )
        )
        PLAYER_COMPONENTS.markIncluded()

        // endregion

    }
}
