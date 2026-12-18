/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3905
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.commandrouter

import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method

/**
 * Looks up the account scoped command router, which only the command router of an activity does.
 */
internal val CommandRouterFragmentFingerprint = method("CommandRouterFragmentFingerprint") {
    flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    strings("com.google.android.apps.youtube.app.endpoint.routers.AccountScopeCommandRouterFragment")
    custom { info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.STATIC) }
}

private val commandRouterClass = classTarget("CommandRouterFragmentFingerprint class") {
    CommandRouterFragmentFingerprint.method.classDef
}

/**
 * The command router of an activity, created with it.
 */
internal val CommandRouterConstructorFingerprint = method("CommandRouterConstructorFingerprint") {
    inClass(commandRouterClass)
    name("<init>")
    paramCount(3)
    param(0, "Landroid/app/Activity;")
    param(2, "Ljava/util/concurrent/Executor;")
    calls { owner("Ljava/lang/Object;"); name("<init>"); params(); returns("V") }
    custom { parameterTypes[1].startsWith("L") }
}

/**
 * Runs one command with its context, by the command router itself if no other router handles the command.
 */
internal val CommandRouterExecuteCommandFingerprint = method("CommandRouterExecuteCommandFingerprint") {
    inClass(commandRouterClass)
    returns("V")
    paramCount(2)
    param(1, "Ljava/util/Map;")
    custom {
        parameterTypes[0].startsWith("L") &&
                instructions.any {
                    val reference = it.methodRef
                    it.opcode == Opcode.INVOKE_VIRTUAL &&
                            reference?.definingClass == owner &&
                            reference.returnType == "V" &&
                            reference.parameterTypes.let { types ->
                                types.size == 2 && types[0].startsWith("L") && types[1] == "Ljava/util/Map;"
                            }
                }
    }
}
