// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.morphe.patches.youtube.interaction.queue

import app.morphe.patches.shared.paramsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.point

internal const val FUTURE = "Lcom/google/common/util/concurrent/ListenableFuture;"
internal const val OPTIONAL = "Lj\$/util/Optional;"

internal val ActiveDevicesRequestFingerprint = method("ActiveDevicesRequestFingerprint") {
    strings("mdx/get_active_devices")
}

internal val ActiveDevicesSenderFingerprint = method("ActiveDevicesSenderFingerprint") {
    // YouTube 21.51 turns the sender into a suspend function returning Object while still awaiting the ListenableFuture.
    custom { returnType == FUTURE || returnType == "Ljava/lang/Object;" }
    hasParam("Ljava/lang/String;")
    calls(ActiveDevicesRequestFingerprint)
}

internal val ActiveDevicesResponseFingerprint = ActiveDevicesSenderFingerprint
    .point { invokeVirtual { returns(FUTURE) } }
    .next { resultOf(FUTURE) }

/** Resolves a menu command, the ⋮ of a card or player, into the menu it shows; param 0 is the command. */
internal val MenuCommandResolverFingerprint = method("MenuCommandResolverFingerprint") {
    returns("V")
    hasParam("Ljava/util/Map;")
    strings(
        "com.google.android.libraries.youtube.rendering.elements.sender_view",
        "com.google.android.libraries.youtube.innertube.endpoint.tag"
    )
    calls { owner("Landroid/view/Window;"); name("getNavigationBarColor") }
}

// The queue-add resolver switches request paths with this experiment.
internal val QueueInsertResolverFingerprint = method("QueueInsertResolverFingerprint") {
    paramsLike("L", "Ljava/util/Map;")
    returns("V")
    literals(45388674L)
}

internal val QueueContextReadFingerprint = QueueInsertResolverFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { type(OPTIONAL) }
}

// Older releases merge resolvers and keep the queue state in an Object field.
internal val QueueStateReadFingerprint = QueueContextReadFingerprint.previous {
    opcode(Opcode.IGET_OBJECT)
    field { owner(QueueInsertResolverFingerprint.owner) }
}

internal val queueStateClass = classTarget("queue state") {
    bytecode.findClass(QueueContextReadFingerprint.field().owner)!!
}

internal val QueueStateUpdateFingerprint = method("QueueStateUpdateFingerprint") {
    inClass(queueStateClass)
    returns("V")
    paramCount(1)
    calls { params(); returns("I") }
}

internal val watchNextModelClass = classTarget("watch next model") {
    bytecode.findClass(QueueStateUpdateFingerprint.parameterTypes.single())!!
}

internal val WatchNextModelConstructorFingerprint = watchNextModelClass.method("<init>") { paramCount(1) }
