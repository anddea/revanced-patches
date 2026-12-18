/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.general.spoofappversion

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.messageLiteBuilderGetter
import app.morphe.patches.shared.spoof.guide.BuildClientContextBodyFingerprintMatch1
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.RunList
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.methods
import app.reseam.patch.patch

internal enum class Endpoint(
    vararg val parentFingerprints: MethodsTarget,
) {
    GET_WATCH(
        GetWatchEndpointConstructorPrimaryFingerprint,
        GetWatchEndpointConstructorSecondaryFingerprint,
    ),
    NEXT(NextEndpointParentFingerprint),
    REEL(
        ReelCreateItemsEndpointConstructorFingerprint,
        ReelItemWatchEndpointConstructorFingerprint,
        ReelWatchSequenceEndpointConstructorFingerprint,
    ),
}

private class ClientContextHook(val endpoint: Endpoint, val field: FieldTarget, val hook: ExtMethod)

private val clientContextHooks = RunList<ClientContextHook>()

private val clientInfoField = BuildDummyClientContextBodyFingerprintMatch3.field("clientInfoField")
private val clientVersionField = BuildDummyClientContextBodyFingerprintMatch2.field("clientVersionField")
private val messageLiteBuilderField = BuildDummyClientContextBodyFingerprintMatch0.field("messageLiteBuilderField")
private val messageLiteBuilderMethod =
    messageLiteBuilderGetter("messageLiteBuilderMethod", BuildDummyClientContextBodyFingerprintMatch0.field())
private val osNameField = BuildClientContextBodyFingerprintMatch1.field("osNameField")

/**
 * Provides endpoint-specific hooks for fields shared by InnerTube request bodies.
 *
 * Shorts use their own OS-name hook so a whitelisted regular channel cannot enable Shorts feed ads.
 * The version hook also selects the modern Shorts overlay on YouTube 21.05 and newer.
 */
internal val clientContextHookPatch = patch {
    dependsOn(sharedExtensionPatch, versionCheckPatch)

    afterDependents {
        clientContextHooks.values.groupBy { it.endpoint }.forEach { (endpoint, hooks) ->
            endpoint.parentFingerprints.forEach { parentFingerprint ->
                // YouTube 21.39 removed the "reel/create_reel_items"
                // endpoint class, so a parent that no longer matches is skipped instead of failing.
                // The app no longer sends that request, and the remaining Shorts endpoints are still hooked.
                parentFingerprint.all.forEach { parent ->
                    val endpointClass = classTarget("$parent class") { parent.method.classDef }
                    endpointClass.methods("$parent request body") {
                        exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
                        returns("V")
                        params()
                    }.single().after {
                        val clientInfo = thisObject.call(messageLiteBuilderMethod)
                            .field(messageLiteBuilderField)
                            .cast(clientInfoField.owner)
                            .field(clientInfoField)
                        whenNotNull(clientInfo) {
                            hooks.forEach { clientInfo.set(it.field, call(it.hook, clientInfo.field(it.field))) }
                        }
                    }
                }
            }
        }
    }
}

internal fun addClientVersionHook(endpoint: Endpoint, hook: ExtMethod) =
    clientContextHooks.add(ClientContextHook(endpoint, clientVersionField, hook))

internal fun addOSNameHook(endpoint: Endpoint, hook: ExtMethod) =
    clientContextHooks.add(ClientContextHook(endpoint, osNameField, hook))
