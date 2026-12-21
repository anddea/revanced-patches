// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Packages")

package app.reseam.gmscore

import app.reseam.runtime.Export

internal const val PLAY_SERVICES = "com.google.android.gms"

// Replaced at patch time with the vendor group the bundle was built for.
@Export internal external fun vendorGroupId(): String

// Replaced at patch time with the package name the app had before patching.
@Export internal external fun originalPackageName(): String

// Replaced at patch time with whether the app has the package name Reseam Keyring knows it by.
@Export internal external fun isKnownToKeyring(): Boolean

@Export internal external fun hasWebViewSignIn(): Boolean

internal fun gmsCorePackageName(): String = "${vendorGroupId()}.android.gms"
