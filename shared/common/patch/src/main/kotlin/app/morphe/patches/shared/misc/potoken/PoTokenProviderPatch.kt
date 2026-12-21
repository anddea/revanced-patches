/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2618
 *
 * Portions of this file are modified by anddea:
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.potoken

import app.morphe.extension.shared.patches.bindings.PatchStatus
import app.morphe.extension.shared.patches.bindings.PoTokenProviderPatch
import app.morphe.patches.shared.SharedPatchStrings
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.StringRef

private const val LOCAL_PO_TOKEN_SERVICE_ACTION = "app.morphe.extension.potokens.service.START"
private const val LOCAL_PO_TOKEN_PROVIDER_CLASS = "app.morphe.extension.shared.patches.PoTokenServiceProvider"
private const val LOCAL_PO_TOKEN_SERVICE_CLASS = "app.morphe.extension.shared.patches.PoTokenService"
private const val LOCAL_PO_TOKEN_PROVIDER_AUTHORITY_SUFFIX = ".morphe.potoken.chimera"

private val poTokenDefaults = RunList<Boolean>()

// GmsCore reads this when registering its settings after patch execution.
val poTokenEnabledByDefault: Boolean
    get() = poTokenDefaults.values.singleOrNull() == true

fun poTokenProviderPatch(
    name: StringRef,
    description: StringRef,
    block: PatchBuilder.() -> Unit,
    executeBlock: PatchRuntime.() -> Unit = {},
) = patch(name) {
    description(description)

    val enablePoTokenByDefault = boolOption(
        key = "enablePoTokenByDefault",
        title = SharedPatchStrings.enablePoTokenByDefault,
        description = SharedPatchStrings.enablePoTokenByDefaultDescription,
        default = false,
        required = true,
    )

    block()

    execute {
        val applicationPackage = requireNotNull(manifest.packageName) {
            "Could not determine the patched application's package name"
        }

        manifest.edit {
            val application = requireNotNull(findByTag("application").firstOrNull()) {
                "Could not find the patched application's manifest node"
            }

            application.appendChild(createElement("provider").apply {
                this["android:name"] = LOCAL_PO_TOKEN_PROVIDER_CLASS
                this["android:authorities"] = applicationPackage + LOCAL_PO_TOKEN_PROVIDER_AUTHORITY_SUFFIX
                this["android:exported"] = "true"
            })

            application.appendChild(createElement("service").apply {
                this["android:name"] = LOCAL_PO_TOKEN_SERVICE_CLASS
                this["android:exported"] = "true"

                appendChild(createElement("intent-filter").apply {
                    appendChild(createElement("action").apply {
                        this["android:name"] = LOCAL_PO_TOKEN_SERVICE_ACTION
                    })
                })
            })
        }

        if (ServiceBindIntentUtilsFingerprint.all.isNotEmpty()) {
            ServiceBindIntentUtilsFingerprintMatch1.captureArgumentAs("serviceAction", 2).apply {
                next { invokeVirtual(acquireUnstableContentProviderClient) }
                    .captureArgumentAs("uri", 1)
                    .before {
                        capture("uri").assign(
                            PoTokenProviderPatch.overrideAuthorities(capture("serviceAction"), capture("uri"))
                        )
                    }
                before { capture("serviceAction").assign(PoTokenProviderPatch.overrideServiceAction(capture("serviceAction"))) }
            }
        } else {
            LegacyServiceBindIntentUtilsFingerprintMatch2.captureArgumentAs("uri", 1).captureArgumentAs("bundle", 4).before {
                capture("uri").assign(PoTokenProviderPatch.overrideLegacyAuthorities(capture("uri"), capture("bundle")))
            }
            LegacyServiceBindIntentUtilsFingerprintMatch1.captureArgumentAs("serviceAction", 2).before {
                capture("serviceAction").assign(PoTokenProviderPatch.overrideServiceAction(capture("serviceAction")))
            }
        }

        PatchStatus.PoTokenProvider.target.alwaysReturn(true)

        poTokenDefaults.add(options[enablePoTokenByDefault])
        executeBlock()
    }
}
