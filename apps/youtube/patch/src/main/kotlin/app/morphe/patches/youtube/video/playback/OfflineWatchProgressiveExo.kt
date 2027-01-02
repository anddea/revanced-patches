/*
 * Copyright (C) 2026 lavinhoque33.
 * Licensed under the GNU General Public License v3.0.
 * Ported to the Reseam patch API, 2026-12-07.
 */
package app.morphe.patches.youtube.video.playback

import app.reseam.patch.*
import app.reseam.patch.dex.*
import app.reseam.patch.types.*

private const val URI = "Landroid/net/Uri;"
private const val CONTEXT = "Landroid/content/Context;"
private const val OBJECT = "Ljava/lang/Object;"
private const val HOLDER = "Landroid/view/SurfaceHolder;"
private const val SURFACE = "Landroid/view/Surface;"
private const val CALLBACK = "Landroid/view/SurfaceHolder\$Callback;"
private const val LOCAL_CALLBACK = "Lapp/morphe/extension/youtube/patches/general/offline/OfflineWatchSurfaceCallback;"
private const val SOURCE = "Lapp/morphe/extension/youtube/patches/general/offline/OfflineStreamSource;"
private const val UTILS = "Lapp/morphe/extension/shared/utils/Utils;"

private fun target(method: Method) = methodTarget(method.descriptor) { method }
private fun MethodTarget.at(insn: Instruction) = point { where { this == insn } }
private fun Method.takes(type: String) = returnType == "V" && parameterTypes == listOf(type)
private fun Method.containsString(text: String) = instructions.any { it.stringValue == text }

/** Resolves the whole route before editing; unrelated network loads retain their stock transport. */
internal fun PatchRuntime.installOfflineWatchProgressiveExo() {
    val install = try {
        val factory = method("Framework watch player factory") {
            returns("V")
            paramCount(1)
            strings("AndroidFwPlayer: Factory failed to create a MediaPlayer for the stream")
        }
        val code = factory.method.instructions
        val constructor = code.mapNotNull { insn ->
            insn.methodRef?.takeIf { ref ->
                insn.opcode == Opcode.INVOKE_DIRECT_RANGE && ref.name == "<init>" &&
                    ref.parameterTypes.size == 5 && ref.parameterTypes[0] == CONTEXT && ref.parameterTypes[3] == "J" &&
                    bytecode.findClass(ref.definingClass)?.fields?.any { it.fieldType == "Landroidx/media3/exoplayer/ExoPlayer;" } == true
            }
        }.single()
        val allocationIndex = code.indices.single { code[it].opcode == Opcode.NEW_INSTANCE && code[it].typeRef == constructor.definingClass }
        val legacySequence = listOf(
            Opcode.IGET_BOOLEAN, Opcode.IGET_WIDE, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT_WIDE,
            Opcode.IF_EQZ, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT, Opcode.IF_EQZ, Opcode.IGET_OBJECT, Opcode.IF_EQZ,
        )
        // YouTube 21.51+ drops the removed flag-check call right after the first IF_EQZ.
        val compactSequence = listOf(
            Opcode.IGET_BOOLEAN, Opcode.IGET_WIDE, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT_WIDE,
            Opcode.IF_EQZ, Opcode.IGET_OBJECT, Opcode.IF_EQZ,
        )
        val (flagIndex, branchIndex, idIndex) = when {
            allocationIndex >= legacySequence.size &&
                code.subList(allocationIndex - legacySequence.size, allocationIndex).map { it.opcode } == legacySequence ->
                Triple(allocationIndex - 10, allocationIndex - 6, allocationIndex - 2)
            allocationIndex >= compactSequence.size &&
                code.subList(allocationIndex - compactSequence.size, allocationIndex).map { it.opcode } == compactSequence ->
                Triple(allocationIndex - 7, allocationIndex - 3, allocationIndex - 2)
            else -> error("Progressive player selection changed")
        }
        val flag = requireNotNull(code[flagIndex].fieldRef)
        val videoId = requireNotNull(code[idIndex].fieldRef)
        val formatType = constructor.parameterTypes[2]
        check(videoId.definingClass == formatType && videoId.fieldType == "Ljava/lang/String;")
        val request = requireNotNull(bytecode.findClass(flag.definingClass))
        check(!AccessFlags.FINAL.isSet(request.instanceFields.single { it.name == flag.name }.accessFlags))
        val uri = requireNotNull(bytecode.findClass(formatType)).instanceFields.single {
            it.fieldType == URI && AccessFlags.PUBLIC.isSet(it.accessFlags)
        }.ref
        val formatRegister = requireNotNull(code[idIndex].regB)
        val formatSource = code.take(flagIndex).last {
            it.regA == formatRegister && it.opcode in setOf(Opcode.IGET_OBJECT, Opcode.MOVE_OBJECT, Opcode.MOVE_OBJECT_FROM16, Opcode.MOVE_RESULT_OBJECT)
        }
        val controller = factory.method.classDef
        val engine = controller.fields.single { field ->
            bytecode.findClass(field.fieldType)?.superclass == "Ljava/lang/Enum;" && request.fields.any { it.fieldType == field.fieldType }
        }.ref
        val requestEngine = request.fields.single { it.fieldType == engine.fieldType }.ref
        val enumCode = requireNotNull(bytecode.findClass(engine.fieldType)).methods.single { it.name == "<clinit>" }.instructions
        val enumIndex = enumCode.indexOfFirst { it.stringValue == "ANDROID_BASE_EXOPLAYER" }
        check(enumIndex >= 0)
        val progressive = requireNotNull(enumCode.drop(enumIndex + 1).first { it.opcode == Opcode.SPUT_OBJECT }.fieldRef)
        val wrapperType = controller.methods.single { it.name == "<init>" }.parameterTypes.first()
        val wrapper = controller.fields.single { it.fieldType == wrapperType }.ref
        val listener = requireNotNull(controller.methods.single { it.name == "<init>" }.instructions.single {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == wrapperType
        }.fieldRef)
        val requestListener = request.fields.single { it.fieldType == listener.fieldType }.ref
        val transport = resolveOfflineTransport(constructor, uri)
        val allocation = factory.at(code[allocationIndex])
        val branch = factory.at(formatSource).captureAs("offlineFormat", formatType)
            .next { where { this == code[flagIndex] } }.captureArgumentAs("offlineRequest", 0, flag.definingClass)
            .next { where { this == code[branchIndex] } }
        branch.index
        val apply: () -> Unit = {
            branch.before {
                val format = capture("offlineFormat")
                whenTrue(callStatic(SOURCE, "useStockProgressiveExo", "($URI)Z", format.field(uri))) {
                    whenNotNull(format.field(videoId)) {
                        val req = capture("offlineRequest")
                        req.set(flag, bool(true))
                        req.set(requestEngine, staticField(progressive))
                        thisObject.set(engine, staticField(progressive))
                        req.set(requestListener, thisObject.field(wrapper).field(listener))
                        jumpTo(allocation)
                    }
                }
            }
            transport()
        }
        apply
    } catch (ex: Exception) {
        log.warn("Offline watch player: progressive Media3 adapter unavailable: ${ex.message}")
        return
    }
    install()
}

private fun PatchRuntime.resolveOfflineTransport(constructor: MethodRef, formatUri: FieldRef): () -> Unit {
    val adapter = klass(constructor.definingClass)
    val init = target(requireNotNull(adapter.classDef.method(constructor.name, constructor.proto)))
    val nativeFactory = requireNotNull(bytecode.findClass(constructor.parameterTypes[1]))
    val contract = nativeFactory.interfaces.mapNotNull { bytecode.findClass(it) }.single { candidate ->
        candidate.methods.singleOrNull()?.let { it.parameterTypes.isEmpty() && it.returnType.startsWith('L') } == true
    }
    val createSource = contract.methods.single()
    val sourceType = createSource.returnType
    val defaultSource = bytecode.classes.singleOrNull { candidate ->
        sourceType in candidate.interfaces && candidate.methods.any {
            it.containsString("/android_asset/") && it.containsString("content")
        }
    } ?: bytecode.classes.single { candidate ->
        // Media3 in YouTube 21.51+ moves "/android_asset/" into a helper class.
        sourceType in candidate.interfaces && candidate.methods.any {
            it.containsString("rtmp") && it.containsString("content")
        }
    }
    val defaultConstructor = defaultSource.methods.single { it.name == "<init>" && it.parameterTypes == listOf(CONTEXT, sourceType) }
    val placeholder = bytecode.classes.single { candidate -> sourceType in candidate.interfaces && candidate.methods.any {
        it.containsString("PlaceholderDataSource cannot be opened")
    } }
    val noNetwork = placeholder.staticFields.single { it.fieldType == placeholder.descriptor && AccessFlags.PUBLIC.isSet(it.accessFlags) }.ref
    // Use the constructor whose first argument is the stock source-factory contract.
    val factoryCall = init.method.instructions.single { insn -> insn.opcode == Opcode.INVOKE_DIRECT &&
        insn.methodRef?.let { it.name == "<init>" && it.parameterTypes.firstOrNull() == contract.descriptor } == true }
    val prepare = target(adapter.classDef.methods.single { it.parameterTypes.take(3) == listOf(CONTEXT, URI, "Ljava/util/Map;") && it.returnType == "V" })
    val uriRead = prepare.point { opcode(Opcode.IGET_OBJECT); where { fieldRef == formatUri } }.captureAs("stockUri", URI)
    uriRead.index
    val changeFactory = init.at(factoryCall).captureArgumentAs("sourceFactory", 1, contract.descriptor)
    changeFactory.index
    val localUri = FieldRef(adapter.descriptor, "patchOfflineLocalUri", URI)
    val surface = resolveOfflineSurface(prepare, localUri)
    check(adapter.classDef.methods.none { it.name == createSource.name && it.parameterTypes.isEmpty() })
    return {
        adapter.classDef.addInterface(contract.descriptor)
        adapter.classDef.addField(NewField(localUri.name, URI, AccessFlags.PRIVATE.toUInt()))
        adapter.addMethod(createSource.name, "()$sourceType", AccessFlags.PUBLIC or AccessFlags.FINAL) {
            val context = callStatic(UTILS, "getContext", "()$CONTEXT")
            returnValue(newInstance(defaultSource.descriptor, defaultConstructor.proto, context, staticField(noNetwork)))
        }
        surface()
        changeFactory.before {
            val uri = callStatic(SOURCE, "stockProgressiveLocalUri", "($URI)$URI", param(2).field(formatUri))
            whenNotNull(uri) {
                thisObject.set(localUri, uri)
                capture("sourceFactory").assign(thisObject.cast(contract.descriptor))
            }
        }
        uriRead.after {
            val uri = thisObject.field(localUri)
            whenNotNull(uri) { capture("stockUri").assign(uri) }
        }
    }
}

private fun PatchRuntime.resolveOfflineSurface(prepare: MethodTarget, localUri: FieldRef): () -> Unit {
    val adapter = klass(prepare.owner)
    val holderSetter = target(adapter.classDef.methods.single { it.takes(HOLDER) })
    if (holderSetter.method.instructions.singleOrNull()?.opcode != Opcode.RETURN_VOID) return {}
    val surfaceSetter = adapter.classDef.methods.single { it.takes(SURFACE) }
    val playerField = requireNotNull(surfaceSetter.instructions.single { it.opcode == Opcode.IGET_OBJECT }.fieldRef)
    val playerType = prepare.method.instructions.filter { it.opcode == Opcode.CHECK_CAST }.mapNotNull { it.typeRef }
        .distinct().single { bytecode.findClass(it)?.interfaces?.contains(playerField.fieldType) == true }
    val player = klass(playerType)
    val setSurface = player.classDef.methods.single { it.takes(SURFACE) }
    val calls = setSurface.instructions.mapNotNull { it.methodRef?.takeIf { ref -> ref.definingClass == playerType } }
    check(calls.map { it.parameterTypes } == listOf(emptyList(), emptyList(), listOf(OBJECT), listOf("I", "I")) && calls.all { it.returnType == "V" })
    val (verify, clear, output, size) = calls.map { ref -> target(requireNotNull(player.classDef.method(ref.name, ref.proto))) }
    val setup = player.classDef.methods.single { method -> method.takes(HOLDER) && method.instructions.any {
        it.methodRef?.let { ref -> ref.definingClass == HOLDER && ref.name == "addCallback" } == true
    } }.instructions
    val tracks = requireNotNull(setup.single { it.opcode == Opcode.IPUT_BOOLEAN }.fieldRef)
    val holder = requireNotNull(setup.single { it.opcode == Opcode.IPUT_OBJECT }.fieldRef)
    val callback = setup.filter { it.opcode == Opcode.IGET_OBJECT }.mapNotNull { it.fieldRef }.distinct().single { it.fieldType != HOLDER }
    val localCallback = FieldRef(playerType, "patchOfflineWatchSurfaceCallback", LOCAL_CALLBACK)
    return {
        player.classDef.addField(NewField(localCallback.name, LOCAL_CALLBACK, AccessFlags.PRIVATE.toUInt()))
        val bind = player.addMethod("patchBindOfflineWatchHolder", "($HOLDER)V", AccessFlags.PUBLIC or AccessFlags.FINAL) {
            thisObject.call(verify)
            thisObject.call(clear)
            whenNotNull(param(0)) {
                thisObject.set(tracks, bool(true))
                thisObject.set(holder, param(0))
                val wrapped = newInstance(LOCAL_CALLBACK, "($HOLDER$CALLBACK)V", param(0), thisObject.field(callback).cast(CALLBACK))
                thisObject.set(localCallback, wrapped)
                param(0).callInterface(HOLDER, "addCallback", "($CALLBACK)V", wrapped)
                val surface = param(0).callInterface(HOLDER, "getSurface", "()$SURFACE")
                whenNotNull(surface) {
                    whenTrue(surface.callVirtual(SURFACE, "isValid", "()Z")) {
                        thisObject.call(output, surface)
                        val rect = param(0).callInterface(HOLDER, "getSurfaceFrame", "()Landroid/graphics/Rect;")
                        thisObject.call(size, rect.callVirtual("Landroid/graphics/Rect;", "width", "()I"), rect.callVirtual("Landroid/graphics/Rect;", "height", "()I"))
                        returnVoid()
                    }
                }
            }
            thisObject.call(output, nullObject)
            thisObject.call(size, int(0), int(0))
            returnVoid()
        }
        holderSetter.replace {
            whenNotNull(thisObject.field(localUri)) { thisObject.field(playerField).cast(playerType).call(bind, param(0)) }
            returnVoid()
        }
        clear.before {
            val wrapper = thisObject.field(localCallback)
            whenNotNull(wrapper) {
                thisObject.call(output, nullObject)
                wrapper.callVirtual(LOCAL_CALLBACK, "close", "()V")
                thisObject.set(localCallback, nullObject)
                thisObject.set(holder, nullObject)
            }
        }
    }
}
