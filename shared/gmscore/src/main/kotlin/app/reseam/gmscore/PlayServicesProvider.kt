// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlayServicesProvider")

package app.reseam.gmscore

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import app.reseam.gmscore.settings.GmsCoreSettings
import app.reseam.gmscore.signin.TokenService
import app.reseam.gmscore.signin.builtInName
import app.reseam.runtime.Export

private const val GOOGLE = "com.google"
internal const val CHOICE_PLAY_SERVICES = "play_services"
internal const val CHOICE_GMSCORE = "gmscore"
private const val TOKEN_SERVICE = "com.google.android.gms.auth.GetToken"

@Volatile private var application: Context? = null

/**
 * Who serves the app's Play services calls. Read once per process: names the app already resolved
 * cannot move, so a new choice applies on the next start.
 */
private val servedByGmsCore: Boolean by lazy {
    servesGmsCore(application ?: error("Play services were used before the app started"), GmsCoreSettings.googleSignIn.value)
}

// Without usable Google Play services or a package name Reseam Keyring knows, GmsCore is the only way the app can sign in.
internal fun servesGmsCore(context: Context, choice: String, knownToKeyring: Boolean = isKnownToKeyring()): Boolean =
    choice == CHOICE_GMSCORE || !knownToKeyring || !hasPlayServices(context)

internal fun canUsePlayServices(context: Context): Boolean = isKnownToKeyring() && hasPlayServices(context)

private fun hasPlayServices(context: Context): Boolean =
    try {
        context.packageManager.getApplicationInfo(PLAY_SERVICES, 0).enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

@Export
fun init(app: Application) {
    application = app
}

@Export
fun usesGmsCore(): Boolean = servedByGmsCore

/**
 * A Play services package, permission, account type or authority, as the serving app names it. A
 * name that is not Google's is already the serving app's and stays as it is.
 */
@Export
fun name(google: String): String = when {
    !google.startsWith(GOOGLE) -> google
    servedByGmsCore -> vendorGroupId() + google.removePrefix(GOOGLE)
    else -> builtInName(google)
}

@Export
fun uri(google: String): String {
    val rest = google.removePrefix("content://")
    val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
    return "content://${name(authority)}${rest.removePrefix(authority)}"
}

@Export
fun tokenServicePackage(): String = if (servedByGmsCore) gmsCorePackageName() else application!!.packageName

@Export
fun tokenServiceClass(): String = if (servedByGmsCore) TOKEN_SERVICE else TokenService::class.java.name

internal fun isInstalled(context: Context, packageName: String): Boolean =
    try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
