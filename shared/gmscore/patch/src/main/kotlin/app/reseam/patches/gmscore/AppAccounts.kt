// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.signin.bindings.AuthenticatorService
import app.reseam.gmscore.signin.bindings.GoogleSignIn
import app.reseam.gmscore.signin.bindings.SignInActivity
import app.reseam.patch.PatchRuntime
import app.reseam.patch.className

private const val AUTHENTICATOR_XML = "reseam_google_authenticator"
private const val AUTHENTICATOR = "android.accounts.AccountAuthenticator"

/** Registers the optional app-local WebView login without deleting accounts on provider changes. */
fun PatchRuntime.webViewSignIn(newPackage: String, signature: String, enabled: Boolean) {
    GoogleSignIn.accountType.implement { returnValue(string("$newPackage.google")) }
    GoogleSignIn.appSignature.implement { returnValue(string(signature)) }
    if (!enabled) return
    manifest.addActivity(className(SignInActivity.descriptor)) {
        this["android:theme"] = "@android:style/Theme.DeviceDefault.Light.NoActionBar"
        this["android:configChanges"] = "orientation|screenSize|screenLayout|keyboardHidden|uiMode"
    }
    manifest.edit {
        queryIntent(AUTHENTICATOR)
        val application = application()
        resources.addFile(
            "xml",
            AUTHENTICATOR_XML,
            "res/xml/$AUTHENTICATOR_XML.xml",
            authenticatorXml("$newPackage.google", application["android:icon"], application["android:label"]).toByteArray(),
        )
        // Android binds the authenticator from the system process, so it has to be exported.
        component("service", AuthenticatorService, exported = true) {
            this["android:permission"] = "android.permission.BIND_ACCOUNT_AUTHENTICATOR"
            appendChild(createElement("intent-filter").apply { appendChild(action(AUTHENTICATOR)) })
            appendChild(createElement("meta-data").apply {
                this["android:name"] = AUTHENTICATOR
                this["android:resource"] = "@xml/$AUTHENTICATOR_XML"
            })
        }
    }
}

private fun authenticatorXml(accountType: String, icon: String?, label: String?) = """
    <account-authenticator xmlns:android="http://schemas.android.com/apk/res/android"
        android:accountType="$accountType"
        ${icon?.let { "android:icon=\"$it\" android:smallIcon=\"$it\"" }.orEmpty()}
        ${label?.let { "android:label=\"$it\"" }.orEmpty()} />
""".trimIndent()
