/*
 * Copyright (C) 2026 lavinhoque33.
 * Licensed under the GNU General Public License v3.0.
 * Ported to the Reseam patch API, 2026-12-07.
 */
package app.morphe.patches.youtube.utils.auth

import app.morphe.extension.shared.innertube.utils.bindings.AuthUtils
import app.morphe.patches.shared.fieldFromToString
import app.reseam.patch.*
import app.reseam.patch.dex.*
import app.reseam.patch.types.FieldRef

private const val ATOMIC = "Ljava/util/concurrent/atomic/AtomicReference;"
private const val OBJECT = "Ljava/lang/Object;"
private val publicStatic = AccessFlags.PUBLIC or AccessFlags.STATIC

/** Publishes committed account selections, including sign-out and incognito transitions. */
internal fun PatchRuntime.hookWatchedAccount(page: FieldRef, incognito: FieldRef): Boolean {
    val identity = AccountIdentityToStringFingerprint.method.classDef
    val identityType = identity.descriptor
    val types = setOfNotNull(identityType, identity.superclass?.takeUnless { it == OBJECT })
    val managers = methods("Selected account managers") {
        returns("Z")
        params()
        strings("user_signed_out")
    }.all.map { it.method.classDef }.distinctBy { it.descriptor }
        .filter { cls -> cls.instanceFields.any { it.fieldType == identityType || it.fieldType == ATOMIC } }
    if (managers.isEmpty()) return false

    val id = AccountIdentityToStringFingerprint.fieldFromToString("AccountIdentity{getId=").ref
    val identityTarget = klass(identityType)
    val publishIdentity = identityTarget.addMethod("patch_publishWatchedIdentity", "($OBJECT)V", publicStatic) {
        whenInstanceOf(param(0), identityType) {
            val selected = param(0).cast(identityType)
            AuthUtils.setWatchedAccount(selected.field(id), selected.field(page), selected.field(incognito))
        } otherwise {
            AuthUtils.setWatchedAccount(nullObject, nullObject, bool(false))
        }
        returnVoid()
    }
    var installed = 0
    for (manager in managers) {
        val owner = klass(manager.descriptor)
        val direct = manager.instanceFields.singleOrNull { it.fieldType == identityType }
        if (direct != null) {
            val writes = owner.methods("Selected identity writes") {
                custom { instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef == direct.ref } }
            }.all.flatMap { target ->
                target.points { opcode(Opcode.IPUT_OBJECT); where { fieldRef == direct.ref } }.all
            }
            writes.forEach { write ->
                write.captureAs("selected", identityType).after { call(publishIdentity, capture("selected")) }
            }
            if (writes.isNotEmpty()) installed++
            continue
        }

        val selected = manager.methods.asSequence().filter { it.returnType == "Z" && it.parameterTypes.isEmpty() }
            .flatMap { it.instructions.asSequence() }.filter { it.opcode == Opcode.CHECK_CAST }
            .mapNotNull { it.typeRef }.distinct().mapNotNull { bytecode.findClass(it) }
            .mapNotNull { cls -> cls.instanceFields.singleOrNull { it.fieldType in types } }.singleOrNull() ?: continue
        val setters = owner.methods("Account reference initialization") {
            custom { instructions.count { it.methodRef?.let { ref -> ref.definingClass == ATOMIC && ref.name == "set" && ref.returnType == "V" } == true } == 1 }
        }.all
        val updates = owner.methods("Account reference commit") {
            custom { instructions.count { it.opcode == Opcode.INVOKE_STATIC && it.methodRef?.let { ref -> ref.returnType == "Z" && ref.parameterTypes == listOf(ATOMIC, OBJECT, OBJECT) } == true } == 1 }
        }.all
        if (setters.size != 1 || updates.size != 1) continue
        val publishState = owner.addMethod("patch_publishWatchedAccountState", "($ATOMIC)V", publicStatic) {
            val state = param(0).callVirtual(ATOMIC, "get", "()$OBJECT")
            whenNotNull(state) {
                call(publishIdentity, state.cast(selected.ref.definingClass).field(selected.ref))
            } otherwise { call(publishIdentity, nullObject) }
            returnVoid()
        }
        setters.single().point { where { methodRef?.let { it.definingClass == ATOMIC && it.name == "set" } == true } }
            .captureArgumentAs("reference", 0, ATOMIC).after { call(publishState, capture("reference")) }
        val update = updates.single().point {
            opcode(Opcode.INVOKE_STATIC)
            where { methodRef?.let { it.returnType == "Z" && it.parameterTypes == listOf(ATOMIC, OBJECT, OBJECT) } == true }
        }
        val original = requireNotNull(update.instruction.methodRef)
        val commit = owner.addMethod("patch_commitWatchedAccountState", "($ATOMIC$OBJECT$OBJECT)Z", publicStatic) {
            val changed = callStatic(original.definingClass, original.name, original.proto, param(0), param(1), param(2))
            whenTrue(changed) { call(publishState, param(0)) }
            returnValue(changed)
        }
        check(update.method.method.replaceMethodCall(update.index, commit.ref))
        installed++
    }
    return installed == managers.size
}
