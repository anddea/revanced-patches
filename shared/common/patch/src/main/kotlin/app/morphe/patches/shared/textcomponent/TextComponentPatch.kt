/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.textcomponent

import app.morphe.extension.music.patches.actionbar.bindings.ActionBarPatch
import app.morphe.extension.music.patches.utils.bindings.ReturnYouTubeDislikePatch as MusicReturnYouTubeDislikePatch
import app.morphe.extension.shared.patches.bindings.ReturnYouTubeUsernamePatch
import app.morphe.extension.shared.patches.spans.bindings.InclusiveSpanPatch
import app.morphe.extension.youtube.patches.bindings.LiveChatTranslatePatch
import app.morphe.extension.youtube.patches.originaltitles.bindings.RestoreOriginalTitlesPatch
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeChannelNamePatch
import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeDislikePatch as YouTubeReturnYouTubeDislikePatch
import app.morphe.patches.music.utils.playservice.is_9_00_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.shared.inMorpheOrder
import app.morphe.patches.shared.spannableStringBuilderFingerprint
import app.morphe.patches.shared.textcomponent.copytext.hookLithoSpannableStrings
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodLocal
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.RunList
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.regB
import app.reseam.patch.dex.returnType
import app.reseam.patch.patch
import app.reseam.patch.reserveLocal
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch as youtubeVersionCheckPatch

internal const val CHAR_SEQUENCE = "Ljava/lang/CharSequence;"

private val textComponentHooks = RunList<ExtMethod>()
private val spannableStringHooks = RunList<ExtMethod>()

private val textComponentOrder = listOf(
    RestoreOriginalTitlesPatch.onLithoTextLoaded,
    YouTubeReturnYouTubeDislikePatch.onLithoTextLoaded,
    ReturnYouTubeUsernamePatch.onLithoTextLoaded,
    LiveChatTranslatePatch.onLithoTextLoaded,
)

private val spannableStringOrder = listOf(
    ReturnYouTubeChannelNamePatch.onCharSequenceLoaded,
    InclusiveSpanPatch.setConversionContext,
    PlayerPatch.onCharSequenceLoaded,
    ActionBarPatch.onLithoTextLoaded,
    MusicReturnYouTubeDislikePatch.onLithoTextLoaded,
    ReturnYouTubeUsernamePatch.preFetchLithoText,
)

private val spannedText = spannableStringValueOf.captureArgumentAs("text", 0)

val textComponentPatch = patch {
    dependsOn(versionCheckPatch, youtubeVersionCheckPatch)

    afterDependents {
        val spannableHooks = spannableStringHooks.values.inMorpheOrder(spannableStringOrder)
        if (spannableHooks.isNotEmpty()) spannedText.before {
            spannableHooks.forEach { capture("text").assign(call(it, param(0), capture("text"))) }
        }
        // Copy text reads each text before the others change it, as in Morphe. Hooks before the
        // text setter run in the order they are added, hooks at a stored text in the reverse order.
        val textHooks = textComponentHooks.values.inMorpheOrder(textComponentOrder)
        if (!is_9_00_or_greater && textHooks.isNotEmpty() && !storesTextInBitSet()) {
            hookLithoSpannableStrings()
            hookTextComponents(textHooks)
        } else {
            hookTextComponents(textHooks)
            hookLithoSpannableStrings()
        }
    }
}

private fun storesTextInBitSet() =
    TextComponentContextFingerprint.method.instructions.any { it.fieldRef?.fieldType == "Ljava/util/BitSet;" }

private fun hookTextComponents(hooks: List<ExtMethod>) {
    if (hooks.isEmpty()) return

    if (is_9_00_or_greater) {
        textComponentCharSequence
            .captureArgumentAs("context", 0)
            .next { resultOf() }
            .captureAs("text")
            .after { capture("text").assign(hookedText(hooks, capture("context"), capture("text"))) }
        return
    }

    val component = TextComponentContextFingerprint.keepThis("textComponent")
    val conversionContext = textComponentConversionContext.field()
    fun CodeScope.hooked(text: ValueRef) = hookedText(hooks, local(component).field(conversionContext), text)

    if (storesTextInBitSet()) {
        textComponentStoredText.hookStoredText { hooked(it) }
    } else {
        textComponentSetText.captureArgumentAs("text", 1).before { capture("text").assign(hooked(capture("text"))) }
    }
}

fun hookSpannableString(hook: ExtMethod) = spannableStringHooks.add(hook)

fun hookTextComponent(hook: ExtMethod) = textComponentHooks.add(hook)

/**
 * Hooks the same texts as [hookSpannableString], where they are returned once their style runs
 * are applied as spans. Unlike [hookSpannableString], this also includes the texts without any
 * style runs. The extension method returns the text to use, and text it inserts with a
 * SpannableStringBuilder keeps the spans in place.
 */
fun hookSpannableStringResult(hook: ExtMethod) =
    spannableStringBuilderFingerprint.after { returnValue(call(hook, param(0), result)) }

internal fun CodeScope.hookedText(hooks: List<ExtMethod>, context: ValueRef, text: ValueRef): ValueRef =
    hooks.fold(text) { value, hook -> call(hook, context, value) }

// Newer releases reuse the register of `this` before the text is set.
internal fun MethodTarget.keepThis(name: String): MethodLocal =
    reserveLocal(name, owner).also { slot -> before { local(slot).assign(thisObject) } }

internal fun MethodTarget.callsTextSetter() = method.instructions.any {
    it.opcode == Opcode.INVOKE_VIRTUAL &&
            it.methodRef?.let { ref -> ref.returnType == "V" && ref.parameterTypes == listOf(CHAR_SEQUENCE) } == true
}

/**
 * Hooks the text that this `iput-object` stores into the object read before it, once it is stored. Releases without a text setter store the text this way.
 */
internal fun PointTarget.hookStoredText(hook: CodeScope.(text: ValueRef) -> ValueRef) {
    val textData = writer(0)
    val textField = field()
    textData.captureAs("textData").next { opcode(Opcode.IPUT_OBJECT); field { type(CHAR_SEQUENCE) } }.after {
        capture("textData").set(textField, hook(capture("textData").field(textField)))
    }
}
