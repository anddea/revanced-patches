/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4148
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.utils.commandrouter

import app.morphe.extension.youtube.patches.bindings.CommandRouterPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.patch
import app.reseam.patch.point

private const val EXTENSION_COMMAND_ROUTER_INTERFACE =
    $$"Lapp/morphe/extension/youtube/patches/CommandRouterPatch$CommandRouter;"

/**
 * Hooks the command router of each activity, so the extension can run commands
 * the same as the commands of server responses.
 */
internal val commandRouterHookPatch = patch {
    dependsOn(sharedExtensionPatch)

    execute {
        val routerClass = classTarget("commandRouterClass") { CommandRouterConstructorFingerprint.method.classDef }
        val commandClass = CommandRouterExecuteCommandFingerprint.parameterTypes.first()

        routerClass.classDef.addInterface(EXTENSION_COMMAND_ROUTER_INTERFACE)
        routerClass.addMethod("patch_executeCommand", "([BLjava/util/Map;)V") {
            thisObject.call(CommandRouterExecuteCommandFingerprint, parseProto(commandClass, param(0)), param(1))
            returnVoid()
        }

        // Right after the super constructor, before the activity register can be reused.
        CommandRouterConstructorFingerprint.point { invokeDirect { owner("Ljava/lang/Object;"); name("<init>") } }
            .after {
                CommandRouterPatch.setCommandRouter(thisObject.cast(EXTENSION_COMMAND_ROUTER_INTERFACE), param(0))
            }
    }
}
