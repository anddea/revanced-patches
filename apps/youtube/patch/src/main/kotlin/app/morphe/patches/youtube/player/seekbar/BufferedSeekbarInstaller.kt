/*
 * Ported from lavinhoque33's BufferedSeekbarInstaller (2026-11-24).
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 */

package app.morphe.patches.youtube.player.seekbar

import app.morphe.extension.youtube.patches.player.bindings.BufferedSeekbarPatch
import app.morphe.extension.youtube.patches.player.bindings.SeekbarColorPatch
import app.reseam.patch.*
import app.reseam.patch.dex.*
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.Instruction
import app.reseam.patch.types.MethodRef

private const val CANVAS = "Landroid/graphics/Canvas;"
private const val PAINT = "Landroid/graphics/Paint;"
private const val RECT = "Landroid/graphics/Rect;"
private const val VIEW = "Landroid/view/View;"
private const val ANIMATOR = "Landroid/animation/ValueAnimator;"
private const val FADE_BRIDGE = "patch_hiddenPortraitBufferFade"
private const val CHAPTER_ZERO = "patch_hiddenPortraitChapterBufferZero"
private const val HIDDEN_VIEW = "patch_hiddenPortraitSeekbar"
private const val PLAYED_PAINT = "patch_hiddenPortraitPlayedPaint"

private data class PainterLayout(
    val view: String, val chapter: String, val flat: String, val paints: String,
    val fade: String, val fadeOwner: String, val scrub: String, val modelField: String,
    val model: String, val liveWindow: String, val playedChapter: String,
    val flatPlayedReads: Int = 2, val flatStateRegister: Int = 13,
    val oldFlat: Boolean = false, val sharedFadeRead: Boolean = false,
)

internal fun PatchRuntime.installBufferedSeekbar() {
    // These obfuscated layouts have been traced upstream. Shape checks run before any edits.
    val layout = when (manifest.versionName) {
        "20.05.46" -> PainterLayout("hcw", "hdc", "hdc", "hcx", "hdz", "hcs", "ft", "L", "ahwk", "p", "hdd",
            flatPlayedReads = 1, oldFlat = true)
        "21.13.164" -> PainterLayout("ion", "iot", "iov", "ioo", "ips", "ioj", "fP", "L", "anqf", "p", "iou",
            flatPlayedReads = 3, flatStateRegister = 0)
        "21.39.525" -> PainterLayout("jol", "jor", "jot", "jom", "jpp", "joh", "gY", "P", "arco", "q", "jos",
            sharedFadeRead = true)
        "21.45.90" -> PainterLayout("jta", "jtg", "jti", "jtb", "jue", "jsw", "hY", "Q", "asdt", "r", "jth",
            sharedFadeRead = true)
        "21.51.370" -> PainterLayout("jwl", "jwr", "jwt", "jwm", "jxp", "jwh", "iw", "R", "auce", "s", "jws",
            sharedFadeRead = true)
        else -> null
    }
    val install = layout?.let { runCatching { prepareBuffer(it) }.getOrNull() }
    if (install == null) {
        log.warn("Persistent portrait buffer and gradient: native painters not found for this version.")
    } else {
        install()
        val gradient = runCatching { prepareGradient(layout) }.getOrNull()
        if (gradient == null) log.warn("Hidden portrait seekbar gradient: native played painter not found.")
        else gradient()
    }
    if (manifest.versionName == "20.05.46") {
        val legacy = runCatching { prepareLegacyBuffer() }.getOrNull()
        if (legacy == null) log.warn("Legacy miniplayer buffer: native geometry or painter gate not found.")
        else legacy()
    }
}

private fun PatchRuntime.nativeClass(type: String) = checkNotNull(bytecode.findClass(type))
private fun Method.ref() = MethodRef(owner, name, proto)
private fun ValueRef.virtual(ref: MethodRef, vararg args: ValueRef) =
    callVirtual(ref.definingClass, ref.name, ref.proto, *args)

private fun PatchRuntime.prepareBuffer(l: PainterLayout): (() -> Unit)? {
    val view = "L${l.view};"
    val fade = "L${l.fade};"
    val ownerType = "L${l.fadeOwner};"
    val paints = "L${l.paints};"
    val readFade = MethodRef(fade, "c", "()F")
    val chapterClass = nativeClass("L${l.chapter};")
    val chapter = chapterClass.methods.single { it.proto == "($CANVAS)V" }
    val flat = if (l.oldFlat) chapter else nativeClass("L${l.flat};").methods.single { it.proto == "($CANVAS)V" }
    val animatorClass = nativeClass(fade)
    val owner = nativeClass(ownerType)
    val timebar = nativeClass(view)
    if (owner.superclass != fade) return null
    val onDraw = timebar.methods.single { it.name == "onDraw" && it.proto == "($CANVAS)V" }
    val scrub = onDraw.instructions.mapNotNull { it.methodRef }
        .filter { it.name == l.scrub && it.proto == "()Z" }.distinct().single()
    val modelType = "L${l.model};"
    val modelClass = nativeClass(modelType)
    val modelField = nativeClass(scrub.definingClass).fields.single {
        it.name == l.modelField && it.fieldType in modelClass.interfaces && AccessFlags.PUBLIC.isSet(it.accessFlags)
    }.ref
    val liveWindow = modelClass.methods.single { it.name == l.liveWindow && it.proto == "()Z" }.ref()
    val ownerView = owner.fields.single { it.fieldType == view && AccessFlags.PUBLIC.isSet(it.accessFlags) }.ref
    val animator = animatorClass.fields.single { it.fieldType == ANIMATOR }.ref
    val fadeMethod = animatorClass.methods.single { it.ref() == readFade }
    if (fadeMethod.instructions.none { it.calls("$ANIMATOR->isRunning()Z") }) return null

    val ci = chapter.instructions
    val chapterRange = ci.packedCase(if (l.oldFlat) 3 else 2) ?: return null
    val chapterFade = chapterRange.filter { ci[it].methodRef == readFade }
    if (chapterFade.size != 3 || !ci.bufferRange(chapterRange, paints) ||
        !ci[chapterFade[1] + 2].hasLiteral(255f.toRawBits())) return null
    val fi = flat.instructions
    val flatRange = if (l.oldFlat) fi.packedCase(2) else fi.flatBufferCase()
    if (flatRange == null || !fi.bufferRange(flatRange, paints)) return null
    val flatFade = flatRange.filter { fi[it].methodRef == readFade }
    if (flatFade.size != if (l.sharedFadeRead) 1 else 3) return null
    val flatReads = if (l.sharedFadeRead) flatFade else flatFade.drop(1)
    val zero = chapterClass.methods.single { it.name == "a" && it.proto == "()Z" }
    val zi = zero.instructions
    val zeroRead = zi.indices.single { zi[it].methodRef == readFade }
    val zeroCalls = ci.indices.filter { ci[it].methodRef == zero.ref() }
    if (zeroCalls.size != 3 || zeroCalls.any { it !in chapterRange } ||
        zeroCalls.any { !ci[it].oneArg(Opcode.INVOKE_DIRECT) } ||
        chapterFade.any { !ci[it].oneArg(Opcode.INVOKE_VIRTUAL) } ||
        flatReads.any { !fi[it].oneArg(Opcode.INVOKE_VIRTUAL) } ||
        !zi[zeroRead].oneArg(Opcode.INVOKE_VIRTUAL) ||
        zi[zeroRead + 2].opcode != Opcode.CONST_4 || !zi[zeroRead + 2].hasLiteral(0) ||
        zi[zeroRead + 3].opcode != Opcode.CMPL_FLOAT) return null

    return {
        val resolveView = klass(fade).addMethod(HIDDEN_VIEW, "($fade)$VIEW", AccessFlags.PUBLIC or AccessFlags.STATIC) {
            whenInstanceOf(param(0), ownerType) {
                whenFalse(param(0).field(animator).callVirtual(ANIMATOR, "isRunning", "()Z")) {
                    val seekbar = param(0).cast(ownerType).field(ownerView)
                    val model = seekbar.field(modelField)
                    whenInstanceOf(model, modelType) {
                        whenFalse(model.cast(modelType).virtual(liveWindow)) {
                            whenFalse(seekbar.virtual(scrub)) { returnValue(seekbar) }
                        }
                    }
                }
            }
            returnNull()
        }
        val bridge = klass(fade).addMethod(FADE_BRIDGE, "($fade)F", AccessFlags.PUBLIC or AccessFlags.STATIC) {
            val stock = param(0).virtual(readFade)
            whenEqual(stock, float(0f)) {
                val seekbar = call(resolveView, param(0))
                whenNotNull(seekbar) { returnValue(BufferedSeekbarPatch.restoreBufferedFade(seekbar, stock, bool(false))) }
            }
            returnValue(stock)
        }
        val bufferedZero = zero.clone(CHAPTER_ZERO)
        bufferedZero.replaceInvoke(zeroRead, bridge.ref)
        // Descending edits also cover the old layout where chapter and flat share a method.
        val edits = mutableListOf<Pair<Int, MethodRef>>()
        edits += chapterFade.first() to bridge.ref
        edits += chapterFade.last() to bridge.ref
        edits += zeroCalls.first() to bufferedZero.ref()
        edits += zeroCalls.last() to bufferedZero.ref()
        if (flat == chapter) edits += flatReads.map { it to bridge.ref }
        else flatReads.sortedDescending().forEach { flat.replaceInvoke(it, bridge.ref) }
        edits.sortedByDescending { it.first }.forEach { (index, ref) ->
            chapter.replaceInvoke(index, ref, if (ref == bufferedZero.ref()) Opcode.INVOKE_DIRECT else Opcode.INVOKE_STATIC)
        }
    }
}

private fun PatchRuntime.prepareGradient(l: PainterLayout): (() -> Unit)? {
    val paints = "L${l.paints};"
    val fade = "L${l.fade};"
    val flat = nativeClass("L${l.flat};").methods.single { it.proto == "($CANVAS)V" }
    val chapter = nativeClass("L${l.playedChapter};").methods.single { it.proto == "(Z)$PAINT" }
    val fi = flat.instructions
    val ci = chapter.instructions
    val paintField = FieldRef(paints, "i", PAINT)
    val range = if (l.oldFlat) fi.packedCase(4) ?: return null else fi.indices
    val reads = range.filter { index -> fi[index].loads(paintField) && fi[index + 1].drawsWithPaint(fi[index].regA!!) }
    if (reads.size != l.flatPlayedReads) return null
    val chapterRead = ci.indices.single { ci[it].loads(paintField) }
    val paintOwner = ci[chapterRead - 1].fieldRef ?: return null
    if (paintOwner.name != "c" || paintOwner.fieldType != paints || ci[chapterRead - 1].opcode != Opcode.IGET_OBJECT) return null
    val stateType = paintOwner.definingClass
    val state = nativeClass(stateType)
    val bounds = state.fields.single { it.name == (if (l.oldFlat) "h" else "f") && it.fieldType == RECT }.ref
    val timeline = state.fields.single { it.name == "b" }.ref
    val fadeField = ci.mapNotNull { it.fieldRef }.first { it.definingClass == timeline.fieldType && it.fieldType == fade }
    fun validRead(code: List<Instruction>, index: Int): Boolean =
        code[index - 1].loads(paintOwner) && code[index - 1].regA == code[index].regB &&
            code[index - 1].regA == code[index].regA
    if (!validRead(ci, chapterRead)) return null
    if (l.oldFlat) {
        if (!validRead(fi, reads.single())) return null
    } else if (fi.none { it.loads(bounds) && it.regB == l.flatStateRegister }) return null

    return {
        val target = klass(stateType).addMethod(PLAYED_PAINT, "($stateType)$PAINT", AccessFlags.PUBLIC or AccessFlags.STATIC) {
            val original = param(0).field(paintOwner).field(paintField)
            val animator = param(0).field(timeline).field(fadeField)
            whenNotNull(animator) {
                whenEqual(animator.callVirtual(fade, "c", "()F"), float(0f)) {
                    val seekbar = callStatic(fade, HIDDEN_VIEW, "($fade)$VIEW", animator)
                    whenNotNull(seekbar) {
                        returnValue(SeekbarColorPatch.getHiddenPlayedPaint(original, param(0).field(bounds), seekbar))
                    }
                }
            }
            returnValue(original)
        }
        fun Method.patchRead(index: Int, stateRegister: Int, replaceOwner: Boolean) {
            val dest = instructions[index].regA!!
            val invoke = buildInstructions { invokeStatic(target.owner, target.name, target.proto, stateRegister) }.single()
            val result = buildInstructions { moveResult(dest, PAINT) }.single()
            if (replaceOwner) {
                // A wider replacement before a switch payload may add an alignment
                // nop. Remove the old paint read first so it cannot survive that
                // relocation and try to read a paint field from the returned Paint.
                removeInstructions(index, 1)
                replaceInstruction(index - 1, invoke)
                insertInstructions(index, listOf(result))
            } else {
                replaceInstruction(index, invoke)
                insertInstructions(index + 1, listOf(result))
            }
        }
        chapter.patchRead(chapterRead, ci[chapterRead - 1].regB!!, true)
        reads.sortedDescending().forEach { index ->
            flat.patchRead(index, if (l.oldFlat) fi[index - 1].regB!! else l.flatStateRegister, l.oldFlat)
        }
    }
}

private fun Method.replaceInvoke(index: Int, target: MethodRef, opcode: Opcode = Opcode.INVOKE_STATIC) {
    val registers = instructions[index].invokeRegisters!!
    replaceInstruction(index, buildInstructions { invoke(opcode, target, registers) }.single())
    ensureOutsSize(registers.size)
}

private fun Instruction.calls(descriptor: String) = methodRef?.descriptor == descriptor
private fun Instruction.hasLiteral(value: Int) = literal?.toInt() == value
private fun Instruction.loads(field: FieldRef) = opcode == Opcode.IGET_OBJECT && fieldRef == field
private fun Instruction.oneArg(opcode: Opcode) = this.opcode == opcode && invokeRegisters?.size == 1
private fun Instruction.drawsWithPaint(register: Int) = when (methodRef?.descriptor) {
    "$CANVAS->drawRect($RECT$PAINT)V" -> invokeRegisters?.getOrNull(2) == register
    "$CANVAS->drawRoundRect(Landroid/graphics/RectF;FF$PAINT)V" -> invokeRegisters?.getOrNull(4) == register
    else -> false
}
private fun List<Instruction>.bufferRange(range: IntRange, paints: String) =
    range.any { this[it].calls("$RECT->set(IIII)V") } &&
        range.any { this[it].calls("$PAINT->getAlpha()I") } &&
        range.any { this[it].calls("$PAINT->setAlpha(I)V") } &&
        range.any { this[it].fieldRef == FieldRef(paints, "c", PAINT) } &&
        range.any { this[it].fieldRef == FieldRef(paints, "d", PAINT) }

// Dalvik branch displacements use code units, including switch payloads.
private fun Instruction.units(): Int = when (this) {
    is Instruction.PackedSwitchData -> 4 + field0.targets.size * 2
    is Instruction.SparseSwitchData -> 2 + field0.targets.size * 4
    is Instruction.FillArrayData -> 4 + (field0.data.size + 1) / 2
    is Instruction.Raw -> field0.size / 2
    else -> when (opcode!!.value) {
        0x18 -> 5 // const-wide
        0xfa, 0xfb -> 4 // polymorphic invoke
        0x03, 0x06, 0x09, 0x14, 0x17, 0x1b, 0x24, 0x25, 0x26, 0x2a, 0x2b, 0x2c,
        in 0x6e..0x72, in 0x74..0x78, 0xfc, 0xfd -> 3
        0x02, 0x05, 0x08, 0x13, 0x15, 0x16, 0x19, 0x1a, 0x1c, 0x1f, 0x20, 0x22, 0x23,
        0x29, in 0x2d..0x3d, in 0x44..0x6d, in 0x90..0xaf, in 0xd0..0xe2, 0xfe, 0xff -> 2
        else -> 1
    }
}
private fun List<Instruction>.addresses(): IntArray {
    val result = IntArray(size + 1)
    for (i in indices) result[i + 1] = result[i] + this[i].units()
    return result
}
private fun List<Instruction>.packedCase(selector: Int): IntRange? {
    val switch = indices.singleOrNull { this[it].opcode == Opcode.PACKED_SWITCH } ?: return null
    val addresses = addresses()
    val payloadAddress = addresses[switch] + (this[switch] as Instruction.Branch).field0.offset
    val payload = (getOrNull(addresses.binarySearch(payloadAddress)) as? Instruction.PackedSwitchData)?.field0 ?: return null
    val offset = payload.targets.getOrNull(selector - payload.firstKey) ?: return null
    val target = addresses[switch] + offset
    val start = addresses.binarySearch(target)
    val endAddress = payload.targets.map { addresses[switch] + it }.filter { it > target }.minOrNull() ?: payloadAddress
    val end = addresses.binarySearch(endAddress)
    return if (start >= 0 && end > start) start until end else null
}
private fun List<Instruction>.flatBufferCase(): IntRange? {
    val branch = (1 until minOf(6, size)).singleOrNull {
        this[it].opcode == Opcode.IF_EQ && this[it - 1].hasLiteral(1)
    } ?: return null
    val addresses = addresses()
    val target = addresses[branch] + (this[branch] as Instruction.Branch2).field0.offset
    val start = addresses.binarySearch(target)
    if (start < 0) return null
    val end = (start until size).firstOrNull { this[it].opcode == Opcode.RETURN_VOID } ?: return null
    return start..end
}

/** The 20.05.46 floaty timebar already has buffer data; its controller disables the painter. */
private fun PatchRuntime.prepareLegacyBuffer(): (() -> Unit)? {
    val timebar = nativeClass("Lhcw;")
    val painter = nativeClass("Lhda;")
    val model = nativeClass("Lahwk;")
    val base = nativeClass("Lahwi;")
    val animator = nativeClass("Lhcs;")
    val state = nativeClass("Lhdg;")
    val style = nativeClass("Lhcz;")
    val geometry = timebar.methods.single { it.name == "fr" && it.proto == "()V" }
    val select = painter.methods.single { it.name == "a" && it.proto == "(Ljava/lang/Object;)V" }
    val flag = model.fields.single { it.name == "o" && it.fieldType == "Z" }.ref
    val modelField = base.fields.single { it.name == "L" && it.fieldType == "Lahwp;" }.ref
    val live = model.methods.single { it.name == "p" && it.proto == "()Z" }.ref()
    val scrub = base.methods.single { it.name == "ft" && it.proto == "()Z" }.ref()
    val painterState = painter.fields.single { it.fieldType == state.descriptor }.ref
    val painterStyle = state.fields.single { it.fieldType == style.descriptor }.ref
    val painterAnimator = style.fields.single { it.name == "j" && it.fieldType == animator.superclass }.ref
    val animatorView = animator.fields.single { it.fieldType == timebar.descriptor }.ref
    fun Method.reads() = instructions.withIndex().filter { it.value.opcode == Opcode.IGET_BOOLEAN && it.value.fieldRef == flag }
    val geometryRead = geometry.reads().singleOrNull() ?: return null
    val painterReads = select.reads()
    val gi = geometry.instructions
    val pi = select.instructions
    if (timebar.superclass != "Lhcm;" || nativeClass("Lhcm;").superclass != base.descriptor ||
        painterReads.size != 3 || painterReads.any { pi[it.index + 1].opcode != Opcode.IF_EQZ } ||
        gi.none { it.calls("Lahwi;->fx()J") } || gi.none { it.calls("Lahwi;->fy()J") } ||
        !gi[geometryRead.index - 1].loads(FieldRef("Lhcw;", "R", RECT)) ||
        gi[geometryRead.index + 1].opcode != Opcode.IF_EQZ ||
        geometry.registersSize > 16 || select.registersSize > 16) return null
    return {
        val gateName = "patch_legacyMiniplayerBuffer"
        val viewGate = klass(timebar.descriptor).addMethod(gateName, "(Z)Z") {
            whenFalse(param(0)) {
                whenFalse(thisObject.virtual(scrub)) {
                    val nativeModel = thisObject.field(modelField)
                    whenInstanceOf(nativeModel, model.descriptor) {
                        whenFalse(nativeModel.cast(model.descriptor).virtual(live)) {
                            returnValue(BufferedSeekbarPatch.allowLegacyMiniplayerBuffer(thisObject, int(0x7f0b0799)))
                        }
                    }
                }
            }
            returnValue(param(0))
        }
        val painterGate = klass(painter.descriptor).addMethod(gateName, "(Z)Z", AccessFlags.PRIVATE) {
            whenFalse(param(0)) {
                val nativeAnimator = thisObject.field(painterState).field(painterStyle).field(painterAnimator)
                whenInstanceOf(nativeAnimator, animator.descriptor) {
                    val view = nativeAnimator.cast(animator.descriptor).field(animatorView)
                    returnValue(view.virtual(viewGate.ref, param(0)))
                }
            }
            returnValue(param(0))
        }
        fun Method.wrap(read: IndexedValue<Instruction>, gate: MethodTarget, direct: Boolean) {
            val dest = read.value.regA!!
            val receiver = registersSize - insSize
            insertInstructions(read.index + 1, buildInstructions {
                invoke(if (direct) Opcode.INVOKE_DIRECT else Opcode.INVOKE_VIRTUAL, gate.ref, listOf(receiver, dest))
                moveResult(dest, "Z")
            })
            ensureOutsSize(2)
        }
        geometry.wrap(geometryRead, viewGate, false)
        painterReads.asReversed().forEach { select.wrap(it, painterGate, true) }
    }
}
