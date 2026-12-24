/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4149
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.general.autocaptions

import app.morphe.extension.youtube.patches.bindings.CaptionMenu
import app.morphe.extension.youtube.patches.bindings.DualCaptionOverlay
import app.morphe.extension.youtube.patches.bindings.StableCaptionBlocks
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.beforeReturnsFallenInto
import app.morphe.patches.shared.litho.node.hookTreeNodeResult
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.general.downloads.ModernFeedBottomSheetFlyoutFingerprint
import app.morphe.patches.youtube.utils.litho.node.treeNodeElementHookPatch
import app.morphe.patches.youtube.utils.playservice.is_21_15_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ClassTarget
import app.reseam.patch.FieldTarget
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.buildInstructions
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.regA
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.types.NewField

private const val CHAR_SEQUENCE = "Ljava/lang/CharSequence;"
private const val LIST = "Ljava/util/List;"
private const val OBJECT = "Ljava/lang/Object;"

/**
 * Shows automatic captions in stable blocks with optional bilingual translation.
 */
internal val stableCaptionBlocksPatch = patch {
    // The window measure method must be patched first, since this inserts instructions before it.
    dependsOn(
        morpheOrderPatch,
        versionCheckPatch,
        translatedCaptionPensPatch,
        captionTrackCapturePatch,
        captionWindowMeasurePatch,
        treeNodeElementHookPatch,
    )

    execute {
        if (!is_21_15_or_greater) {
            return@execute log.warn("Stable caption blocks requires YouTube 21.15+")
        }

        // Bilingual captions toggle of the old captions bottom sheet.
        check(CaptionsBottomSheetListFingerprint.all.size in 1..2) { "Unexpected captions bottom sheets" }
        CaptionsBottomSheetListFingerprint.forEach {
            point { checkCast("Landroid/widget/ListView;") }.captureAs("list").after {
                CaptionMenu.addToggle(capture("list"))
            }
        }

        // Bilingual captions toggle of the Litho captions bottom sheet.
        hookTreeNodeResult(CaptionMenu.onCaptionSheet, isLazilyConvertedElement = false)

        addInMorpheOrder(ModernFeedBottomSheetFlyoutFingerprint, CaptionMenu.onDialog) {
            ModernFeedBottomSheetFlyoutFingerprint.after { CaptionMenu.onDialog(result) }
        }

        StableCaptionBlocks.isPatchIncluded.target.alwaysReturn(true)

        // Cue fields in the order: id, time, visible text, full text, settings.
        val idField = CaptionCueToStringFingerprintMatch0.field()
        val timeField = CaptionCueToStringFingerprintMatch1.field()
        val visibleTextField = CaptionCueToStringFingerprintMatch2.field()
        val fullTextField = CaptionCueToStringFingerprintMatch3.field()
        val settingsField = CaptionCueToStringFingerprintMatch4.field()
        val cueType = idField.owner
        val settingsType = settingsField.type
        val defaultSettingsField = getCaptionDefaultSettingsFingerprintMatch0(
            getCaptionDefaultSettingsFingerprint(settingsType), settingsType
        ).field()
        val visibleSettingsField = getCaptionSettingsVisibilityFingerprintMatch0(
            getCaptionSettingsVisibilityFingerprint(settingsType), settingsType
        ).field()

        fun ClassTarget.addFieldGetter(name: String, type: String, field: FieldTarget) =
            addMethod(name, "()$type") { returnValue(thisObject.field(field)) }

        klass(cueType).apply {
            classDef.addInterface(StableCaptionBlocks.Cue.descriptor)

            addFieldGetter("patch_getCaptionId", "I", idField)
            addFieldGetter("patch_getCaptionTime", "J", timeField)
            addFieldGetter("patch_getOriginalCaptionVisible", CHAR_SEQUENCE, visibleTextField)
            addFieldGetter("patch_getOriginalCaptionFull", CHAR_SEQUENCE, fullTextField)
            addFieldGetter("patch_getCaptionSettings", OBJECT, settingsField)
            addMethod("patch_isCaptionVisible", "()Z") {
                returnValue(thisObject.field(settingsField).field(visibleSettingsField))
            }
            addMethod("patch_getDefaultCaptionSettings", "()$OBJECT") {
                returnValue(staticField(defaultSettingsField))
            }
            addMethod("patch_newCaption", "(IJ$CHAR_SEQUENCE$CHAR_SEQUENCE$OBJECT)$OBJECT") {
                returnValue(
                    newInstance(
                        cueType,
                        CaptionCueConstructorFingerprint.proto,
                        param(0), param(1), param(2), param(3), param(4).cast(settingsType),
                    )
                )
            }
        }

        // Row used to measure caption text.
        val rowType = CaptionRowLayoutFingerprint.owner
        captionRowClass.apply {
            classDef.addInterface(StableCaptionBlocks.Row.descriptor)

            addMethod("patch_getCaptionLayout", "()Landroid/text/StaticLayout;") {
                returnValue(thisObject.call(CaptionRowLayoutFingerprint))
            }
            addMethod("patch_setCaptionText", "($CHAR_SEQUENCE)V") {
                thisObject.call(CaptionRowSetTextFingerprint, param(0))
                returnVoid()
            }
        }

        // Fill and outline text layouts of blocks use balanced line breaks.
        // A code block cannot replace a constructor call, so the call is swapped in place.
        CaptionRowLayoutFactoryFingerprintMatch1.forEach {
            val newInstance = previous { newInstance("Landroid/text/StaticLayout;") }
            val layoutRegister = newInstance.instruction.regA!!
            val arguments = instruction.invokeRegisters!!.drop(1)
            check(arguments == (arguments.first() until arguments.first() + arguments.size).toList()) {
                "StaticLayout constructor arguments are not consecutive"
            }
            val code = method.method
            code.replaceInstruction(index, buildInstructions {
                invokeRange(Opcode.INVOKE_STATIC_RANGE, StableCaptionBlocks.createLayout.ref, arguments.first(), arguments.size)
            }.single())
            code.insertInstructions(index + 1, buildInstructions { moveResult(layoutRegister, "Landroid/text/StaticLayout;") })
            code.removeInstructions(newInstance.index, 1)
        }

        // Window lines are replaced with the block text before the window is measured.
        val windowSetter = getCaptionWindowSetterFingerprint(cueType)
        val cueField = getCaptionWindowSetterFingerprintMatch0(windowSetter, cueType).field()
        val visibleLinesField = getCaptionWindowSetterFingerprintMatch1(windowSetter, cueType).field()
        val fullLinesField = getCaptionWindowSetterFingerprintMatch3(windowSetter, cueType).field()
        val measureRowField = getCaptionWindowConstructorFingerprintMatch0(
            getCaptionWindowConstructorFingerprint(rowType), rowType
        ).field()

        subtitleWindowViewClass.apply {
            classDef.addInterface(StableCaptionBlocks.Window.descriptor)

            val backgroundColor = CaptionWindowBackgroundColorFingerprint.all
            if (backgroundColor.isNotEmpty()) {
                val method = CaptionWindowBackgroundColorFingerprint.single()
                addMethod("patch_getCaptionBackgroundColor", "()I") { returnValue(thisObject.call(method)) }
            } else {
                addFieldGetter("patch_getCaptionBackgroundColor", "I", CaptionWindowBackgroundSetterFingerprintMatch0.field())
            }

            addMethod("patch_setCaptionMeasuredSize", "(II)V") {
                thisObject.callVirtual("Landroid/view/View;", "setMeasuredDimension", "(II)V", param(0), param(1))
                returnVoid()
            }

            addFieldGetter("patch_getCaptionCue", OBJECT, cueField)
            addFieldGetter("patch_getVisibleCaptionLines", LIST, visibleLinesField)
            addFieldGetter("patch_getFullCaptionLines", LIST, fullLinesField)
            addFieldGetter("patch_getCaptionMeasureRow", OBJECT, measureRowField)
        }

        CaptionWindowMeasureFingerprint.before { StableCaptionBlocks.prepare(thisObject, param(0)) }

        // Bilingual captions reserve their height after the native measurement.
        CaptionWindowMeasureFingerprint.after { DualCaptionOverlay.afterMeasure(thisObject) }

        CaptionWindowLayoutFingerprint.beforeReturnsFallenInto { DualCaptionOverlay.afterLayout(thisObject) }

        // Player subclasses can recreate the cue placement.
        getCaptionOverlayPresenterFingerprint(cueType).before {
            param(0).assign(StableCaptionBlocks.centerBlocks(param(0)))
        }

        // The overlay can shrink without a new layout of its caption windows,
        // such as in picture-in-picture while the video is paused.
        getCaptionOverlayLayoutFingerprint(cueType).after { DualCaptionOverlay.afterViewportLayout(thisObject) }

        // Each parsed track keeps the block state of its source captions.
        val timelineType = CaptionWindowsConstructorFingerprint.owner
        val stateType = StableCaptionBlocks.State.descriptor
        val timelineInterface = StableCaptionBlocks.Timeline.descriptor
        val samplerFingerprint = getCaptionSamplerFingerprint(cueType)
        val windowsField = getCaptionSamplerFingerprintMatch0(samplerFingerprint).field()
        val eventsField = CaptionWindowsConstructorFingerprintMatch5.field()

        klass(timelineType).apply {
            // A code block cannot add a field to an app class.
            classDef.addField(NewField("patch_blockState", stateType, AccessFlags.PRIVATE.toUInt()))
            val stateField = field("patch_blockState")

            classDef.addInterface(timelineInterface)

            addFieldGetter("patch_getBlockState", stateType, stateField)
            addMethod("patch_setBlockState", "($stateType)V") {
                thisObject.set(stateField, param(0))
                returnVoid()
            }

            CaptionWindowsConstructorFingerprint.after {
                thisObject.set(stateField, StableCaptionBlocks.takeState())
            }

            addFieldGetter("patch_getCaptionEventTimes", LIST, eventsField)
            addFieldGetter("patch_getCaptionWindows", LIST, windowsField)
            addMethod("patch_newTimeline", "($LIST)$timelineInterface") {
                returnValue(newInstance(timelineType, "($LIST)V", param(0)))
            }

            samplerFingerprint.method.clone("patch_getOriginalCaptions")

            samplerFingerprint.before {
                whenNotNull(thisObject.field(stateField)) {
                    returnValue(StableCaptionBlocks.present(thisObject.cast(timelineInterface), param(0)))
                }
            }
        }
    }
}
