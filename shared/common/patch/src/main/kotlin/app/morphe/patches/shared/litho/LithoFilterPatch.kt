/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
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

package app.morphe.patches.shared.litho

import app.morphe.extension.shared.patches.components.bindings.LegacyLithoFilterPatch
import app.morphe.extension.shared.patches.components.bindings.LithoBridge
import app.morphe.extension.shared.patches.components.bindings.LithoFilterPatch
import app.morphe.patches.music.utils.compatibility.Constants.YOUTUBE_MUSIC_PACKAGE_NAME
import app.morphe.patches.music.utils.playservice.is_7_25_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch as musicVersionCheckPatch
import app.morphe.patches.shared.litho.context.conversionContextClass
import app.morphe.patches.shared.litho.context.conversionContextIdentifier
import app.morphe.patches.shared.litho.context.conversionContextPatch
import app.morphe.patches.shared.litho.context.conversionContextPathBuilder
import app.morphe.patches.youtube.utils.playservice.is_19_25_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_21_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_22_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch as youtubeVersionCheckPatch
import app.reseam.patch.CodeScope
import app.reseam.patch.MethodLocal
import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.ReseamPatch
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.DexClass
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.ref
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.Instruction
import app.reseam.patch.types.MethodRef

private val lithoFilters = RunList<String>()

/** Adds the filter class [classDescriptor] to the Litho filters. Call from `execute` of a dependent. */
fun addLithoFilter(classDescriptor: String) = lithoFilters.add(classDescriptor)

private data class FlatBufferElementReferences(
    val elementClass: String,
    val elementField: FieldRef,
    val byteBufferField: FieldRef,
    val tablePositionField: FieldRef,
)

private data class EmptyComponent(
    val builder: Method,
    val field: FieldRef,
)

/**
 * Hooks the method which parses the bytes into a ComponentContext to filter components.
 *
 * @param dependencies The app-specific patches the filter needs, such as its `sharedExtensionPatch`.
 */
fun lithoFilterPatch(vararg dependencies: ReseamPatch) = patch {
    dependsOn(
        youtubeVersionCheckPatch,
        musicVersionCheckPatch,
        conversionContextPatch,
        *dependencies,
    )

    execute {
        val isYouTubeMusic = isYouTubeMusic()
        if (isNewLitho(isYouTubeMusic)) hookLitho(isYouTubeMusic) else hookLegacyLitho(isYouTubeMusic)
    }

    afterDependents {
        val filters = lithoFilters.values.distinct()
        val isNewLitho = isNewLitho(isYouTubeMusic())
        LithoBridge.addFilters.implement { addFilters(if (isNewLitho) filters else emptyList()) }
        LithoBridge.addLegacyFilters.implement { addFilters(if (isNewLitho) emptyList() else filters) }
    }
}

private fun PatchRuntime.isYouTubeMusic() = manifest.packageName == YOUTUBE_MUSIC_PACKAGE_NAME

private fun isNewLitho(isYouTubeMusic: Boolean) =
    if (isYouTubeMusic) {
        is_7_25_or_greater
    } else {
        is_20_22_or_greater
    }

private fun CodeScope.addFilters(filters: List<String>) {
    filters.forEach { param(0).callInterface(Type.List, "add", "(Ljava/lang/Object;)Z", newInstance(it)) }
    returnVoid()
}

private fun PatchRuntime.hookLitho(isYouTubeMusic: Boolean) {
    // region Pass the buffer into extension

    if (is_20_22_or_greater) {
        // Hook method that bridges between UPB buffer native code and FB Litho.
        // Method is found in 19.25+, but is forcefully turned off for 20.21 and lower.
        // Hook the buffer after the call to jniDecode().
        ProtobufBufferReferenceFingerprintMatch1.after { LithoFilterPatch.setProtoBuffer(param(0)) }
    }

    // the looser ByteBuffer-field shape is only a fallback for
    // YouTube 21.39 / YouTube Music 9.40; on older versions it also matches unrelated classes.
    val protobufBufferLegacy = ProtobufBufferReferenceLegacyFingerprint.singleOrNone()
        ?: ProtobufBufferReferenceLegacyByteBufferFingerprint.singleOrNone()
        ?: ProtobufBufferReferenceLegacyCastByteBufferFingerprint

    if (!isYouTubeMusic) {
        // Legacy non-native buffer. Supported YT Music versions use the native Upb encode
        // path exposed at component creation, so the old ByteBuffer hook is only needed
        // for YouTube's hybrid runtime.
        protobufBufferLegacy.before { LithoFilterPatch.setProtoByteBuffer(param(1)) }
    }

    // YouTube Music 9.15 can pass either an UPB or FlatBuffer-backed element. Read the
    // current FlatBuffer directly because the generic parser hook can run on another
    // thread and direct ByteBuffers do not expose their backing bytes.
    implementElementBuffers(
        ProtobufBufferEncodeFingerprint,
        if (isYouTubeMusic) {
            val flatBufferBaseClass = protobufBufferLegacy.method.classDef
            val (elementClass, elementFields) = flatBufferElementFields(
                ComponentCreateFingerprint.parameterTypes[2],
                flatBufferBaseClass,
            ).filterValues { it.size == 1 }.entries.let { elements ->
                check(elements.size < 2) { "Found multiple FlatBuffer implementations" }
                checkNotNull(elements.singleOrNull()) { "Could not find the FlatBuffer implementation" }
            }
            flatBufferElement(elementClass, elementFields.single(), flatBufferBaseClass, protobufBufferLegacy)
        } else {
            null
        },
    )

    // endregion

    // region Modify the create component method and
    // if the component is filtered then return an empty component.

    val emptyComponent = emptyComponent(EmptyComponentFingerprint)
    val (accessibilityId, accessibilityText) = hookAccessibility(ComponentCreateFingerprint)

    ComponentCreateFingerprint.returnPoint().before {
        // Use the current component buffer directly. Reusing buffers by identifier can
        // collide for repeated components such as fullscreen quick action buttons.
        LithoFilterPatch.setComponentBuffer(param(2))

        // 20.41 field is the abstract superclass.
        // Verify it's the expected subclass just in case.
        whenInstanceOf(param(1), conversionContextClass.descriptor) {
            val context = param(1).cast(conversionContextClass.descriptor)
            val filtered = LithoFilterPatch.isFiltered(
                context.field(conversionContextIdentifier),
                local(accessibilityId),
                local(accessibilityText),
                context.field(conversionContextPathBuilder),
                param(1),
            )
            whenTrue(filtered) { returnEmptyComponent(emptyComponent) }
        }
    }

    // endregion

    // region Change Litho thread executor to 1 thread to fix layout issue in unpatched YouTube

    LithoThreadExecutorFingerprint.before {
        param(0).assign(LithoFilterPatch.getExecutorCorePoolSize(param(0)))
        param(1).assign(LithoFilterPatch.getExecutorMaxThreads(param(1)))
    }

    // endregion

    // region A/B test of new Litho native code

    // Turn off native code that handles litho component names.  If this feature is on then nearly
    // all litho components have a null name and identifier/path filtering is completely broken.
    //
    // Flag was removed in 20.05. It appears a new flag might be used instead (45660109L),
    // but if the flag is forced on then litho filtering still works correctly.
    if (is_19_25_or_greater && !is_20_05_or_greater) {
        LithoComponentNameUpbFeatureFlagFingerprint.after { returnFalse() }
    }

    // Turn off a feature flag that enables native code of protobuf parsing (Upb protobuf).
    // This override is specific to YouTube. YouTube Music 9.15 switches between UPB and
    // FlatBuffer-backed elements at runtime, and forcing the FlatBuffer converter can
    // recreate stateful components such as the timed lyrics background during updates.
    if (!isYouTubeMusic) {
        // YouTube 21.39 removed this flag (Upb is always on); the Upb buffer hook
        // above handles that path
        // 20.22 the flag is still enabled in one location, but what it does is not known.
        // Disable it anyway.
        LithoConverterBufferUpbFeatureFlagFingerprint.singleOrNone()?.disableFlag(45419603L)
    }

    // endregion
}

private fun PatchRuntime.hookLegacyLitho(isYouTubeMusic: Boolean) {
    val useModernFilterDataInLegacyBridge = !isYouTubeMusic &&
            is_20_21_or_greater && !is_20_22_or_greater
    val componentCreateReturn = componentCreateLegacyFingerprint.returnPoint()

    // region Pass the buffer into extension

    byteBufferFingerprint.before { LegacyLithoFilterPatch.setProtoByteBuffer(param(1)) }

    // FlatBuffer converters do not implement the UPB encoder. Read the backing buffer
    // from the current element, rather than the last unrelated parser invocation.
    // v20.21 still needs the legacy filter engine, but new button filters require
    // the direct buffer available at this component-create hook.
    implementElementBuffers(
        if (useModernFilterDataInLegacyBridge) ProtobufBufferEncodeFingerprint else null,
        if (!isYouTubeMusic) {
            val bufferClass = byteBufferFingerprint.method.classDef
            val (elementClass, field) = flatBufferElementFields(
                componentCreateLegacyFingerprint.parameterTypes[2],
                bufferClass,
            ).flatMap { (element, fields) -> fields.map { element to it } }.let { elements ->
                check(elements.size < 2) { "Multiple FlatBuffer elements" }
                checkNotNull(elements.singleOrNull()) { "Missing FlatBuffer element" }
            }
            flatBufferElement(elementClass, field, bufferClass)
        } else {
            null
        },
    )

    if (!isYouTubeMusic) {
        // Conversion renders children recursively. Capture the parent's buffer only
        // after that work, immediately before its filter, or a child's invocation
        // overwrites the thread-local buffer before the parent can search it.
        componentCreateReturn.before { LegacyLithoFilterPatch.setComponentBuffer(param(2)) }
    }

    // endregion

    // region Hook the method that parses bytes into a ComponentContext

    // Allow the method to run to completion, and override the
    // return value with an empty component if it should be filtered.
    // It is important to allow the original code to always run to completion,
    // otherwise high memory usage and poor app performance can occur.

    // Identifier field is loaded just before the string declaration.
    val conversionContextIdentifierField = componentContextParserFingerprint2StringMatch0.previous {
        field { owner(conversionContextClass.descriptor); type("Ljava/lang/String;") }
    }.field()

    val emptyComponent = emptyComponent(emptyComponentFingerprint2)

    if (useModernFilterDataInLegacyBridge) {
        // v20.21 still needs the legacy filter engine, but new button filters require
        // accessibility and the direct buffer available at this component-create hook.
        val (accessibilityId, accessibilityText) = hookAccessibility(componentCreateLegacyFingerprint)

        componentCreateReturn.before {
            whenInstanceOf(param(1), conversionContextClass.descriptor) {
                val context = param(1).cast(conversionContextClass.descriptor)
                val filtered = LegacyLithoFilterPatch.isFilteredWithAccessibility(
                    context.field(conversionContextIdentifierField),
                    local(accessibilityId),
                    local(accessibilityText),
                    context.field(conversionContextPathBuilder),
                    param(1),
                )
                whenTrue(filtered) { returnEmptyComponent(emptyComponent) }
            }
        }
    } else {
        val isLegacyMethod = componentContextParserLegacyFingerprint.singleOrNone()
            ?.let { it.descriptor == componentContextSubParserFingerprint2.descriptor } == true

        val filter: CodeScope.() -> Unit = {
            // Required for YouTube Music.
            val context = param(1).cast(conversionContextIdentifierField.owner)
            val filtered = LegacyLithoFilterPatch.isFiltered(
                context.field(conversionContextPathBuilder),
                context.field(conversionContextIdentifierField),
                context,
            )
            whenTrue(filtered) { returnEmptyComponent(emptyComponent) }
        }

        if (isLegacyMethod) {
            // YT 19.16 and YTM 6.51 clobbers p2 so must check at start of the method and not at the return index.
            componentCreateLegacyFingerprint.before(filter)
        } else {
            componentCreateReturn.before(filter)
        }
    }

    // endregion

    // region Change Litho thread executor to 1 thread to fix layout issue in unpatched YouTube

    LithoThreadExecutorFingerprint.before {
        param(0).assign(LegacyLithoFilterPatch.getExecutorCorePoolSize(param(0)))
        param(1).assign(LegacyLithoFilterPatch.getExecutorMaxThreads(param(1)))
    }

    // endregion

    // region A/B test of new Litho native code

    // Turn off native code that handles litho component names.  If this feature is on then nearly
    // all litho components have a null name and identifier/path filtering is completely broken.

    mapOf(
        bufferUpbFeatureFlagFingerprint to BUFFER_UPD_FEATURE_FLAG,
        pathUpbFeatureFlagFingerprint to PATH_UPD_FEATURE_FLAG,
    ).forEach { (fingerprint, literalValue) ->
        fingerprint.singleOrNone()?.disableFlag(literalValue)
    }

    // endregion
}

/** Morphe's `matchOrNull`: the one match, or null when the app has none. */
private fun MethodsTarget.singleOrNone(): MethodTarget? =
    all.also { check(it.size < 2) { "$this matched ${it.size} methods" } }.singleOrNull()

private fun MethodTarget.returnPoint(): PointTarget = point { opcode(Opcode.RETURN_OBJECT) }

/** Overrides the result read right after [flag] is loaded with false. */
private fun MethodTarget.disableFlag(flag: Long) =
    point { literal(flag) }
        .next { opcode(Opcode.MOVE_RESULT) }
        .captureAs("flag", Type.Boolean)
        .after { capture("flag").assign(bool(false)) }

/**
 * The classes implementing [elementInterface], each with its fields that hold a [bufferClass].
 */
private fun PatchRuntime.flatBufferElementFields(elementInterface: String, bufferClass: DexClass) =
    bytecode.classesImplementing(elementInterface).associateWith { element ->
        element.fields.filter { field ->
            field.fieldType == bufferClass.descriptor ||
                    bytecode.findClass(field.fieldType)?.superclassChain
                        ?.any { it.descriptor == bufferClass.descriptor } == true
        }.map { it.ref }
    }

/** The extension reads the buffer of [elementClass] through [elementField], so both fields are made public. */
private fun flatBufferElement(
    elementClass: DexClass,
    elementField: FieldRef,
    bufferClass: DexClass,
    reset: MethodTarget = byteBufferFingerprint,
): FlatBufferElementReferences {
    val byteBufferField = bufferClass.fields.single { it.fieldType == "Ljava/nio/ByteBuffer;" }.ref
    elementClass.makePublic(elementField)
    bufferClass.makePublic(byteBufferField)
    // The first int store in __reset(int, ByteBuffer) is the current table position.
    val tablePositionField = reset.method.instructions.first { it.opcode == Opcode.IPUT }.fieldRef!!
    bufferClass.makePublic(tablePositionField)
    return FlatBufferElementReferences(elementClass.descriptor, elementField, byteBufferField, tablePositionField)
}

private fun DexClass.makePublic(field: FieldRef) {
    val flags = fields.single { it.name == field.name }.accessFlags.toInt()
    setFieldAccessFlags(field.name, flags and (AccessFlags.PRIVATE or AccessFlags.PROTECTED).inv() or AccessFlags.PUBLIC)
}

/** Fills in the extension functions that read the buffer of an element, for the element types the app has. */
private fun implementElementBuffers(encode: MethodTarget?, flat: FlatBufferElementReferences?) {
    LithoBridge.encodeElement.implement {
        if (encode != null) {
            whenInstanceOf(param(0), encode.owner) {
                returnValue(param(0).cast(encode.owner).call(encode))
            }
        }
        returnNull()
    }
    LithoBridge.flatBufferPosition.implement {
        if (flat != null) {
            whenInstanceOf(param(0), flat.elementClass) {
                returnValue(param(0).cast(flat.elementClass).field(flat.elementField).field(flat.tablePositionField))
            }
        }
        returnValue(int(-1))
    }
    LithoBridge.flatBuffer.implement {
        if (flat != null) {
            whenInstanceOf(param(0), flat.elementClass) {
                returnValue(param(0).cast(flat.elementClass).field(flat.elementField).field(flat.byteBufferField))
            }
        }
        returnNull()
    }
}

/** The empty component's builder, the only static method of its class, and the field it is read from. */
private fun PatchRuntime.emptyComponent(constructor: MethodTarget): EmptyComponent {
    val builder = constructor.method.classDef.methods.single { it.isStatic }
    return EmptyComponent(builder, checkNotNull(bytecode.findClass(builder.returnType)).fields.single().ref)
}

private fun CodeScope.returnEmptyComponent(emptyComponent: EmptyComponent) = with(emptyComponent) {
    returnValue(callStatic(builder.owner, builder.name, builder.proto, param(0)).field(field))
}

/**
 * Keeps the accessibilityId and accessibilityText of the buttonViewModel in [componentCreate]
 * in method locals, empty when there is no accessibility-related text.
 */
private fun hookAccessibility(componentCreate: MethodTarget): Pair<MethodLocal, MethodLocal> {
    val accessibilityId = componentCreate.reserveLocal("accessibilityId", Type.String)
    val accessibilityText = componentCreate.reserveLocal("accessibilityText", Type.String)

    // Find the method call that gets the value of 'buttonViewModel.accessibilityId'.
    val accessibilityIdMethod = AccessibilityIdFingerprintMatch0.instruction.methodRef!!

    // There's a method in the same class that gets the value of 'buttonViewModel.accessibilityText'.
    // As this class is abstract, we need to find another method that uses a method call.
    val accessibilityTextMethod = method("accessibilityTextFingerprint") {
        returns("V")
        calls(accessibilityIdMethod)
        // 'public final synthetic' or 'public final bridge synthetic'.
        custom {
            AccessFlags.SYNTHETIC.isSet(info.accessFlags) && instructions.accessibilityTextCall(accessibilityIdMethod) != null
        }
    }.method.instructions.accessibilityTextCall(accessibilityIdMethod)!!

    // We can directly access the class related with the buttonViewModel from this method.
    // This is within 10 lines of the return.
    val buttonViewModel = componentCreate.returnPoint()
        .previous { checkCast(accessibilityIdMethod.definingClass) }
        .captureAs("buttonViewModel")

    // If there is no accessibility-related text,
    // both accessibilityId and accessibilityText use empty values.
    // This is an index that checks if there is accessibility-related text.
    buttonViewModel.previous { opcode(Opcode.IF_EQZ) }.before {
        local(accessibilityId).assign(string(""))
        local(accessibilityText).assign(string(""))
    }

    // If there is text related to accessibility, get the accessibilityId and accessibilityText.
    buttonViewModel.next { opcode(Opcode.INVOKE_STATIC) }.after {
        val buttonViewModel = capture("buttonViewModel")
        local(accessibilityId).assign(buttonViewModel.callInterface(accessibilityIdMethod))
        local(accessibilityText).assign(buttonViewModel.callInterface(accessibilityTextMethod))
    }

    return accessibilityId to accessibilityText
}

private fun ValueRef.callInterface(method: MethodRef) =
    callInterface(method.definingClass, method.name, method.proto)

/** The getter called right before [accessibilityId]: an interface call taking nothing and returning a String. */
private fun List<Instruction>.accessibilityTextCall(accessibilityId: MethodRef): MethodRef? =
    indices.firstNotNullOfOrNull { index ->
        this[index].methodRef?.takeIf { getter ->
            this[index].opcode == Opcode.INVOKE_INTERFACE &&
                    getter.parameterTypes.isEmpty() && getter.returnType == "Ljava/lang/String;" &&
                    (index + 1..index + 6).any { getOrNull(it)?.methodRef == accessibilityId }
        }
    }
