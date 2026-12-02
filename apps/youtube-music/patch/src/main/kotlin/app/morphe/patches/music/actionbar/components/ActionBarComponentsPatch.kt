/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - Hoàng Gia Bảo (https://github.com/YT-Advanced)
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

package app.morphe.patches.music.actionbar.components

import app.morphe.extension.music.patches.actionbar.bindings.ActionBarPatch
import app.morphe.extension.music.patches.components.bindings.ActionButtonsFilter
import app.morphe.patches.music.utils.ACTION_BAR_POSITION_FEATURE_FLAG
import app.morphe.patches.music.utils.actionBarPositionFeatureFlagFingerprint
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.patch.PatchList.HIDE_ACTION_BAR_COMPONENTS
import app.morphe.patches.music.utils.playservice.is_7_17_or_greater
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.playservice.is_7_33_or_greater
import app.morphe.patches.music.utils.playservice.is_9_00_or_greater
import app.morphe.patches.music.utils.playservice.is_9_15_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.resourceid.elementsLottieAnimationViewTagId
import app.morphe.patches.music.utils.resourceid.likeDislikeContainer
import app.morphe.patches.music.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.litho.context.conversionContextClass
import app.morphe.patches.shared.litho.context.conversionContextIdentifier
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.overrideFeatureFlag
import app.morphe.patches.shared.textcomponent.hookSpannableString
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.DexClass
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.ref
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.registerWordCount
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.Instruction

private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/ActionButtonsFilter;"
private const val EXTENSION_BUTTON_PROTO_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/components/ActionButtonsFilter$ButtonProtoBufferInterface;"
private const val EXTENSION_LITHO_CONTAINER_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/components/ActionButtonsFilter$LithoGetBufferContainerInterface;"

private val rows = SettingsRows()

@Suppress("unused")
val actionBarComponentsPatch = patch(HIDE_ACTION_BAR_COMPONENTS.title) {
    description(HIDE_ACTION_BAR_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    dependsOn(
        morpheOrderPatch,
        settingsPatch,
        lithoFilterPatch,
        sharedResourceIdPatch,
        textComponentPatch,
        videoInformationPatch,
        versionCheckPatch,
    )

    settings(musicSettings) { rows.sections() }

    execute {
        if (is_7_17_or_greater) {
            addLithoFilter(FILTER_CLASS_DESCRIPTOR)
            hookSpannableString(ActionBarPatch.onLithoTextLoaded)

            addInMorpheOrder(commandResolverFingerprint, ActionBarPatch.inAppDownloadButtonOnClick) {
                commandResolverFingerprint.before { ActionBarPatch.inAppDownloadButtonOnClick(param(2)) }
            }

            // Reuse the ID YTM resolved for its single-video download action.
            offlineVideoEndpointFingerprintMatch1.captureArgumentAs("videoId", 1).before {
                whenTrue(ActionBarPatch.offlineVideoEndpointOnClick(capture("videoId"))) { returnVoid() }
            }

            hookLazilyConvertedElements()

            if (is_7_25_or_greater) {
                // YouTube Music 9.40 removed the flag and the alternative layout it switched to,
                // so the setting is only offered when the flag can be overridden.
                if (overrideFeatureFlag(actionBarPositionFeatureFlagFingerprint, ACTION_BAR_POSITION_FEATURE_FLAG, false) {
                        ActionBarPatch.changeActionBarPosition(it)
                    }
                ) {
                    rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_change_action_bar_position")
                } else {
                    log.warn("\"Change action bar position\" is not supported in this version. Use YouTube Music versions up to 9.15.")
                }
            }
        }

        if (!is_7_25_or_greater) {
            // hook download button
            actionBarComponentFingerprint.point { invokeVirtual { name("addView") } }
                .captureArgumentAs("view", 1)
                .after { ActionBarPatch.inAppDownloadButtonOnClickView(capture("view")) }

            // Hiding the action button label and the action button jumps past the code that adds them,
            // which code blocks cannot express yet.

            // set action button identifier
            val buttonType = actionBarComponentFingerprintMatch5.previous { opcode(Opcode.SGET_OBJECT) }
            val savedButtonType = buttonType.method.reserveLocal("action button type", "Ljava/lang/Object;")
            buttonType.captureAs("buttonType").after { local(savedButtonType).assign(capture("buttonType")) }
            buttonType.next { opcode(Opcode.SGET_OBJECT) }.after {
                ActionBarPatch.setButtonType(local(savedButtonType))
            }

            actionBarComponentFingerprint.point { opcode(Opcode.AND_INT_LIT16); then { opcode(Opcode.IF_EQZ) } }
                .previous { opcode(Opcode.AND_INT_LIT16) }
                .captureAs("buttonTypeDownload")
                .after { ActionBarPatch.setButtonTypeDownload(capture("buttonTypeDownload")) }
        }

        if (likeDislikeContainer != -1L) {
            likeDislikeContainerFingerprint.point { literal(likeDislikeContainer) }
                .next { invokeVirtual { name("findViewById"); returns("Landroid/view/View;") } }
                .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
                .captureAs("view")
                .after { ActionBarPatch.hideLikeDislikeButton(capture("view")) }
        }

        lottieAnimationUrl().after { returnValue(ActionBarPatch.replaceLikeButton(result)) }

        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_like_dislike")
        if (is_9_15_or_greater) {
            rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_lyrics")
        }
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_comment")
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_add_to_playlist")
        if (is_9_00_or_greater) {
            rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_details")
        }
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_share")
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_download")
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_radio")
        if (is_9_00_or_greater) {
            rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_live_chat_replay")
        }
        if (is_7_33_or_greater) {
            rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_song_video")
        }
        if (is_7_25_or_greater) {
            rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_disabled")
        } else {
            rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_hide_action_button_label")
        }
        rows.addSwitchPreference(CategoryType.MISC, "revanced_external_downloader_action")
        rows.add(CategoryType.MISC, "revanced_external_downloader_package_name_dialog")
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_replace_action_button_like")
        rows.addSwitchPreference(CategoryType.ACTION_BAR, "revanced_replace_action_button_like_type")

        HIDE_ACTION_BAR_COMPONENTS.markIncluded()

    }
}

/**
 * Hands the lazily converted elements of the video action bar to the filter, and exposes the
 * containers the filter reads the button buffers from.
 */
private fun PatchRuntime.hookLazilyConvertedElements() {
    val conversionContextType = ComponentListFingerprint.parameterTypes[1]
    val elementType = ComponentListFingerprint.parameterTypes[2]
    // YouTube Music 9.40 inlined the identifier getter (callers read the public field directly),
    // so fall back to reading the field, as the YouTube hook does.
    val identifierGetter = conversionContextClass.classDef.methods.firstOrNull { method ->
        method.name != "toString" &&
                method.parameterTypes.isEmpty() &&
                method.returnType == "Ljava/lang/String;" &&
                method.instructions.any {
                    it.opcode == Opcode.IGET_OBJECT && it.fieldRef == conversionContextIdentifier.ref
                }
    }
    if (identifierGetter == null && conversionContextType != conversionContextIdentifier.owner) {
        error("Conversion context type $conversionContextType does not declare ${conversionContextIdentifier.ref}")
    }

    ComponentListFingerprint.points { invokeInterface { owner("Ljava/util/List;"); name("add") } }.all.last()
        .captureArgumentAs("list", 0)
        .next { opcode(Opcode.RETURN_OBJECT) }
        .before {
            val conversionContext = param(1).cast(conversionContextType)
            val identifier = identifierGetter
                ?.let { conversionContext.callVirtual(conversionContextType, it.name, it.proto) }
                ?: conversionContext.field(conversionContextIdentifier)
            ActionButtonsFilter.onLazilyConvertedElementLoaded(capture("list"), identifier)
        }

    val method = ComponentListFingerprint.method
    val childElementIndex = requireNotNull(method.indexOfFirstInstruction {
        opcode == Opcode.INVOKE_INTERFACE && methodRef?.let { reference ->
            reference.definingClass == elementType &&
                    reference.returnType == elementType &&
                    reference.parameterTypes == listOf("I")
        } == true
    })
    val typedLazyCallbackClass = method.indexOfFirstInstruction(childElementIndex) {
        opcode == Opcode.NEW_INSTANCE &&
                typeRef?.let { bytecode.findClass(it) }?.fields?.any { it.fieldType == elementType } == true
    }?.let { method.instructions[it].typeRef }

    val containerClasses = mutableSetOf<String>()
    fun DexClass.addLithoContainerInterface(field: FieldRef) {
        if (!containerClasses.add(descriptor)) return
        if (EXTENSION_LITHO_CONTAINER_INTERFACE !in interfaces) addInterface(EXTENSION_LITHO_CONTAINER_INTERFACE)
        classTarget("$descriptor container") { this@addLithoContainerInterface }
            .addMethod("patch_getContainer", "()Ljava/lang/Object;") { returnValue(thisObject.field(field)) }
    }

    // v8.30 lazy list entries wrap the real button element in the synthetic conversion
    // callback. Expose that captured element so the list hook can remove the whole cell.
    val lazyCallback: Pair<DexClass, FieldRef> = if (typedLazyCallbackClass != null) {
        val callbackClass = requireNotNull(bytecode.findClass(typedLazyCallbackClass))
        callbackClass to callbackClass.fields.single { it.fieldType == elementType }.ref
    } else {
        // YouTube Music 9.40: R8 merged the lazy callback into a shared synthetic lambda class
        // whose fields are all Object-typed. Use the constructor called right after
        // the new-instance and take the field it stores the element parameter into.
        val constructorCall = requireNotNull(method.indexOfFirstInstruction(childElementIndex) {
            (opcode == Opcode.INVOKE_DIRECT || opcode == Opcode.INVOKE_DIRECT_RANGE) &&
                    methodRef?.let { it.name == "<init>" && elementType in it.parameterTypes } == true
        }).let { requireNotNull(method.instructions[it].methodRef) }
        val callbackClass = requireNotNull(bytecode.findClass(constructorCall.definingClass))
        val constructor = requireNotNull(callbackClass.method("<init>", constructorCall.proto))
        val elementRegister = constructor.registersSize - constructor.insSize + 1 +
                constructorCall.parameterTypes.takeWhile { it != elementType }.sumOf { registerWordCount(it) }
        callbackClass to constructor.instructions.firstNotNullOf { it.storedField(elementRegister) }
    }

    ButtonProtoBufferGetterFingerprint.method.classDef.addInterface(EXTENSION_BUTTON_PROTO_INTERFACE)
    classTarget("ButtonProtoBufferGetterFingerprint class") { ButtonProtoBufferGetterFingerprint.method.classDef }
        .addMethod("patch_getBuffer", "()[B") { returnValue(thisObject.call(ButtonProtoBufferGetterFingerprint)) }

    TreeNodeListPoints.all.map { it.method }.distinctBy { it.owner }.forEach { method ->
        method.method.classDef.addLithoContainerInterface(treeNodeListElementField(method).ref)
    }

    // On 9.15 this helper is the same class as the lazy callback. On 9.40 it is the merged
    // lambda (one method per variant, switch on a field), so this fingerprint no longer
    // matches; the lazy-callback fallback above already exposes its element field.
    if (TreeNodeListHelperFingerprint.all.isNotEmpty()) {
        val helperClass = TreeNodeListHelperFingerprint.single().method.classDef
        val constructor = helperClass.methods.single { it.name == "<init>" }
        val p2Register = constructor.registersSize - constructor.insSize + 2
        helperClass.addLithoContainerInterface(constructor.instructions.firstNotNullOf { it.storedField(p2Register) })
    } else if (typedLazyCallbackClass != null) {
        error("TreeNodeListHelperFingerprint not found and no merged lazy callback")
    }

    lazyCallback.let { (callbackClass, elementField) -> callbackClass.addLithoContainerInterface(elementField) }
}

/** The field an `iput-object` stores [register] into, or null for any other instruction. */
private fun Instruction.storedField(register: Int) =
    if (opcode == Opcode.IPUT_OBJECT && regA == register) fieldRef else null

/** The getter of the like button's lottie animation URL, which the like button animation reads. */
private fun PatchRuntime.lottieAnimationUrl(): MethodTarget {
    val method = lottieAnimationViewTagFingerprint.method
    val literalIndex = requireNotNull(method.indexOfFirstLiteral(elementsLottieAnimationViewTagId))
    fun Instruction.isUrlGetter(vararg opcodes: Opcode) =
        opcode in opcodes && methodRef?.let { it.returnType == "Ljava/lang/String;" && it.parameterTypes.isEmpty() } == true
    // YouTube Music 9.40 hoists the tag id constant above the URL getter, and the getter is an
    // invoke-interface/range. Fall back to the getter right before the first getTag(I) call.
    val urlGetterIndex = method.indexOfFirstInstructionReversed(literalIndex) { isUrlGetter(Opcode.INVOKE_INTERFACE) }
        ?: run {
            val getTagIndex = requireNotNull(method.indexOfFirstInstruction(literalIndex) {
                opcode == Opcode.INVOKE_VIRTUAL &&
                        methodRef?.let { it.name == "getTag" && it.parameterTypes == listOf("I") } == true
            })
            requireNotNull(method.indexOfFirstInstructionReversed(getTagIndex) {
                isUrlGetter(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE)
            })
        }
    val urlGetter = requireNotNull(method.instructions[urlGetterIndex].methodRef)

    fun String.isUpbMiniTable() = endsWith("Lcom/google/android/libraries/elements/adl/UpbMiniTable;")
    return klass("lottieAnimationUrl class") {
        implements(urlGetter.definingClass)
        custom {
            fields.none { it.fieldType.isUpbMiniTable() } && methods.any {
                it.name == urlGetter.name && it.proto == "()Ljava/lang/String;" &&
                    it.info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL)
            }
        }
        firstInAppOrder()
    }.method(urlGetter.name) { params(); returns("Ljava/lang/String;") }
}
