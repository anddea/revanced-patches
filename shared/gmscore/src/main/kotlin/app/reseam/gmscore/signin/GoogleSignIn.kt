// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GoogleSignIn")

package app.reseam.gmscore.signin

import android.os.Parcelable
import app.reseam.runtime.Export
import app.reseam.gmscore.usesWebView

// The app-local authenticator used only by the optional WebView login.
@Export external fun accountType(): String
@Export external fun appSignature(): String

internal fun activeAccountType(): String = if (usesWebView()) accountType() else ACCOUNT_TYPE

// Replaced at patch time with the authority of the app's own accounts provider.
@Export external fun accountsAuthority(): String

// Replaced at patch time with the app's own TokenData, which its Play services client unparcels.
@Export external fun tokenData(token: String, expiresAt: Long?, scopes: List<String>): Parcelable

internal fun builtInName(google: String): String = when (google) {
    "com.google" -> activeAccountType()
    "com.google.android.gms.auth.accounts" -> accountsAuthority()
    else -> google
}
