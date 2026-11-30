package app.morphe.patches.shared.spoof.guide

import app.morphe.patches.shared.clientInfoField
import app.morphe.patches.shared.messageLiteBuilderField
import app.morphe.patches.shared.messageLiteBuilderMethod
import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before

fun addClientInfoHook(insertLast: Boolean = false, hook: CodeScope.(clientInfo: ValueRef) -> Unit) {
    val body: CodeScope.() -> Unit = {
        val clientInfo = thisObject.call(messageLiteBuilderMethod)
            .field(messageLiteBuilderField)
            .cast(clientInfoField.owner)
            .field(clientInfoField)
        whenNotNull(clientInfo) { hook(clientInfo) }
    }
    if (insertLast) GuideEndpointRequestBodyFingerprint.after(body) else GuideEndpointRequestBodyFingerprint.before(body)
}

fun addClientOSVersionHook(osName: ExtMethod, insertLast: Boolean = true) {
    val osNameField = BuildClientContextBodyFingerprintMatch1.field("osNameField")
    addClientInfoHook(insertLast) { clientInfo -> clientInfo.set(osNameField, osName()) }
}
