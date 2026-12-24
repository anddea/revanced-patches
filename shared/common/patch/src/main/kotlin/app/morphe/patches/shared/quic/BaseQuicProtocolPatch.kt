@file:Suppress("SpellCheckingInspection")

package app.morphe.patches.shared.quic

import app.morphe.extension.shared.patches.bindings.QUICProtocolPatch
import app.reseam.patch.before
import app.reseam.patch.patch

fun baseQuicProtocolPatch() = patch {
    execute {
        arrayOf(
            cronetEngineBuilderFingerprint,
            experimentalCronetEngineBuilderFingerprint
        ).forEach {
            it.before { param(0).assign(QUICProtocolPatch.disableQUICProtocol(param(0))) }
        }
    }
}
