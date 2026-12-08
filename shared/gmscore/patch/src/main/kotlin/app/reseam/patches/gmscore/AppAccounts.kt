// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.signin.bindings.AppAccounts
import app.reseam.gmscore.signin.bindings.AppAccountsService
import app.reseam.gmscore.signin.bindings.SignInAgainActivity
import app.reseam.patch.PatchRuntime
import app.reseam.patch.appEntry

private const val AUTHENTICATOR_XML = "reseam_google_authenticator"
private const val AUTHENTICATOR = "android.accounts.AccountAuthenticator"

/** Deletes the Google logins earlier patches kept in the app, under an account type only the app itself can declare, and asks for a new one. */
internal fun PatchRuntime.replaceAppLogins(newPackage: String) {
    appEntry { AppAccounts.deleteAppLogins(application) }
    addRequestActivity(SignInAgainActivity)
    manifest.edit {
        val application = application()
        resources.addFile(
            "xml",
            AUTHENTICATOR_XML,
            "res/xml/$AUTHENTICATOR_XML.xml",
            authenticatorXml("$newPackage.google", application["android:icon"], application["android:label"]).toByteArray(),
        )
        // Android binds the authenticator from the system process, so it has to be exported.
        component("service", AppAccountsService, exported = true) {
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
