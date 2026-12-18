/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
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

import app.morphe.patches.music.utils.resourceid.elementsLottieAnimationViewTagId
import app.morphe.patches.music.utils.resourceid.likeDislikeContainer
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.typeMatches
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.MethodTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef
import app.reseam.patch.points

internal val actionBarComponentFingerprint = method("actionBarComponentFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramsLike("L", "L")
    opcodeSequence(
        Opcode.AND_INT_LIT16,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.IF_NEZ,
        Opcode.SGET_OBJECT,
        Opcode.SGET_OBJECT
    )
    literals(99180L)
}

internal val actionBarComponentFingerprintMatch5 = actionBarComponentFingerprint.point {
    opcode(Opcode.AND_INT_LIT16)
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.IGET_OBJECT) }
    then { opcode(Opcode.IF_NEZ) }
    then { opcode(Opcode.SGET_OBJECT) }
    then { opcode(Opcode.SGET_OBJECT) }
}

internal val actionBarComponentFingerprintMatch0 = actionBarComponentFingerprintMatch5
    .previous { opcode(Opcode.SGET_OBJECT) }
    .previous { opcode(Opcode.IF_NEZ) }
    .previous { opcode(Opcode.IGET_OBJECT) }
    .previous { opcode(Opcode.IF_EQZ) }
    .previous { opcode(Opcode.AND_INT_LIT16) }

internal val likeDislikeContainerFingerprint = method("likeDislikeContainerFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    literals(likeDislikeContainer)
}

internal val lottieAnimationViewTagFingerprint = method("lottieAnimationViewTagFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.MOVE_RESULT_OBJECT,
    )
    literals(elementsLottieAnimationViewTagId)
}

internal val commandResolverFingerprint = method("commandResolverFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC or AccessFlags.FINAL)
    returns("Z")
    paramsLike("L", "L", "Ljava/util/Map;")
    strings("CommandResolver threw exception during resolution")
}

private fun MethodRef.isOfflineabilityCall() =
    parameterTypes == listOf("Ljava/lang/Object;") && typeMatches(returnType, "L")

private fun MethodRef.isOfflineVideoDownloadCall() =
    returnType == "V" &&
            parameterTypes.size == 4 &&
            parameterTypes.zip(listOf("Ljava/lang/String;", "L", "L", "L"))
                .all { (actual, declared) -> typeMatches(actual, declared) }

internal val offlineVideoEndpointFingerprint = method("offlineVideoEndpointFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    stringsStartingWith("Object is not an offlineable video: ")
    // Older Music clients resolve offlineability through an instance method.
    callsMethod { isOfflineabilityCall() }
    callsMethod { isOfflineVideoDownloadCall() }
}

internal val offlineVideoEndpointFingerprintMatch1 = offlineVideoEndpointFingerprint.point {
    invoke(Opcode.INVOKE_STATIC, Opcode.INVOKE_VIRTUAL)
    where { methodRef?.isOfflineabilityCall() == true }
    then(within = ANYWHERE) {
        invoke(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_VIRTUAL)
        where { methodRef?.isOfflineVideoDownloadCall() == true }
    }
}

internal val ButtonProtoBufferGetterFingerprint = method("ButtonProtoBufferGetterFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("[B")
    params()
    opcode(Opcode.INVOKE_VIRTUAL)
    calls {
        owner("Lcom/google/android/libraries/elements/adl/UpbMessage;")
        name("jniEncode")
        params("J", "J")
        returns("[B")
    }
}

private val ComponentListParentFingerprint = method("ComponentListParentFingerprint") {
    returnsLike("L")
    strings("Failed to parse Element proto.", "Cannot read theme key from model.")
}

internal val ComponentListFingerprint = method("ComponentListFingerprint") {
    inClass(classTarget("ComponentListParentFingerprint class") { ComponentListParentFingerprint.method.classDef })
    returns("Ljava/util/List;")
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    opcode(Opcode.INVOKE_STATIC)
    calls { name("nCopies") }
}

private const val ATOMIC_REFERENCE = "Ljava/util/concurrent/atomic/AtomicReference;"

internal val TreeNodeListPoints = methods("TreeNodeListFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    opcode(Opcode.IGET_OBJECT, Opcode.INVOKE_VIRTUAL)
    accesses { type(ATOMIC_REFERENCE) }
    calls { owner(ATOMIC_REFERENCE); name("get"); params(); returns("Ljava/lang/Object;") }
    custom {
        instructions.take(6).any {
            it.opcode == Opcode.IGET_OBJECT &&
                    it.fieldRef?.let { field -> field.definingClass == owner && field.fieldType.startsWith("L") } == true
        }
    }
}.points {
    opcode(Opcode.IGET_OBJECT)
    field { type(ATOMIC_REFERENCE) }
    then(within = 3) {
        opcode(Opcode.IGET_OBJECT)
        field { type(ATOMIC_REFERENCE) }
    }
    then(within = 3) { invokeVirtual { owner(ATOMIC_REFERENCE); name("get"); params(); returns("Ljava/lang/Object;") } }
}

internal fun treeNodeListElementField(method: MethodTarget) = method.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(method.owner) }
    where { fieldRef?.fieldType?.startsWith("L") == true }
    then(within = 6) {
        opcode(Opcode.IGET_OBJECT)
        field { type(ATOMIC_REFERENCE) }
    }
}.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(method.owner) }
    where { fieldRef?.fieldType?.startsWith("L") == true }
}.field()

internal val TreeNodeListHelperFingerprint = methods("TreeNodeListHelperFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L", "L")
    calls { owner("Ljava/util/ArrayList;"); name("<init>"); params(); returns("V") }
    custom {
        val insns = instructions
        insns.getOrNull(0)?.let {
            it.opcode == Opcode.NEW_INSTANCE && it.typeRef == "Ljava/util/ArrayList;"
        } == true && insns.getOrNull(1)?.let {
            it.opcode == Opcode.INVOKE_DIRECT && it.methodRef?.descriptor == "Ljava/util/ArrayList;-><init>()V"
        } == true && insns.drop(2).take(11).any { it.literal == 0L } &&
                classDef.methods.size == 2
    }
}
