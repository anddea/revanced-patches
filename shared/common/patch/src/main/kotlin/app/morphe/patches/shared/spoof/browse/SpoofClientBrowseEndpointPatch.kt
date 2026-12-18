package app.morphe.patches.shared.spoof.browse

import app.morphe.patches.shared.clientInfoField
import app.morphe.patches.shared.messageLiteBuilderField
import app.morphe.patches.shared.messageLiteBuilderMethod
import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before

fun addClientInfoHook(insertLast: Boolean = false, hook: CodeScope.(clientInfo: ValueRef, browseId: ValueRef) -> Unit) {
    val browseIdField = browseEndpointRequestBodyFingerprintMatch0.field("browseIdField")
    val body: CodeScope.() -> Unit = {
        val clientInfo = thisObject.call(messageLiteBuilderMethod)
            .field(messageLiteBuilderField)
            .cast(clientInfoField.owner)
            .field(clientInfoField)
        whenNotNull(clientInfo) { hook(clientInfo, thisObject.field(browseIdField)) }
    }
    if (insertLast) browseEndpointRequestBodyFingerprint.after(body) else browseEndpointRequestBodyFingerprint.before(body)
}
