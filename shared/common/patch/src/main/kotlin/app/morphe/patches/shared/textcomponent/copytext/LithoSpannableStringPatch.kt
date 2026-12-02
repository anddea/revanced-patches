/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.textcomponent.copytext

import app.morphe.extension.shared.patches.bindings.TextComponentPatch
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.context.conversionContextClass
import app.morphe.patches.shared.litho.context.conversionContextPatch
import app.morphe.patches.shared.textcomponent.CHAR_SEQUENCE
import app.morphe.patches.shared.textcomponent.callsTextSetter
import app.morphe.patches.shared.textcomponent.hookStoredText
import app.morphe.patches.shared.textcomponent.hookedText
import app.morphe.patches.shared.textcomponent.keepThis
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.RunList
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.patch
import app.reseam.patch.point

private val lithoTextHooks = RunList<ExtMethod>()

/**
 * Hooks the creation and cached lookup of YouTube Litho text Spans.
 */
val lithoSpannableStringPatch = patch {
    dependsOn(
        conversionContextPatch,
        textComponentPatch,
    )

    execute {
        // Hook new Litho text creation when its feature flag exists.
        TextComponentFeatureFlagFingerprintMatch0.forEach {
            insertLiteralOverride(TextComponentPatch.useNewLithoTextCreation)
        }
    }
}

// Alternatively the hook can be made in the creation of Spans in TextComponentSpec.
// And it works in all situations except if the likes do not such as disliking.
// This hook handles all situations, as it's where the created Spans are stored and later reused.
internal fun hookLithoSpannableStrings() {
    val hooks = lithoTextHooks.values
    if (hooks.isEmpty()) return

    val conversionContextField = textComponentClass.fieldOfType(conversionContextClass.descriptor)

    TextComponentLookupFingerprint.hookLithoText(hooks, conversionContextField) { hooked ->
        if (callsTextSetter()) {
            point {
                opcode(Opcode.INVOKE_VIRTUAL)
                where { methodRef?.let { it.returnType == "V" && it.parameterTypes == listOf(CHAR_SEQUENCE) } == true }
            }.captureArgumentAs("text", 1).before { capture("text").assign(hooked(capture("text"))) }
        } else {
            point {
                newInstance(TextComponentDataFingerprint.owner)
                then(within = ANYWHERE) { opcode(Opcode.IPUT_OBJECT); field { type(CHAR_SEQUENCE) } }
            }.hookStoredText(hooked)
        }
    }

    // Older versions only use the lookup path and have no separate Span creation hook.
    if (LithoSpannableStringCreationFingerprint.all.isNotEmpty()) {
        val creation = LithoSpannableStringCreationFingerprintMatch1.method
        val contextField = field(creation.owner, conversionContextField.name, conversionContextField.type)
        creation.hookLithoText(hooks, contextField) { hooked ->
            LithoSpannableStringCreationFingerprintMatch1.captureArgumentAs("text", 1).before {
                capture("text").assign(hooked(capture("text")))
            }
        }
    }
}

// 21.05+ reuses the register of `this`, which holds the conversion context.
private fun MethodTarget.hookLithoText(
    hooks: List<ExtMethod>,
    conversionContextField: FieldTarget,
    install: MethodTarget.(hooked: CodeScope.(ValueRef) -> ValueRef) -> Unit,
) {
    val component = keepThis("lithoTextComponent")
    install { text -> hookedText(hooks, local(component).field(conversionContextField), text) }
}

fun hookLithoSpannableString(hook: ExtMethod) = lithoTextHooks.add(hook)
