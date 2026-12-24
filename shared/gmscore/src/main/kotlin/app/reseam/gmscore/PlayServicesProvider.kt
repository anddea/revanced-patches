// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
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
import app.reseam.runtime.Reseam

private const val GOOGLE = "com.google"
internal const val CHOICE_PLAY_SERVICES = "play_services"
internal const val CHOICE_GMSCORE = "gmscore"
internal const val CHOICE_WEBVIEW = "webview"
private const val TOKEN_SERVICE = "com.google.android.gms.auth.GetToken"

@Volatile private var application: Context? = null

/**
 * Who serves the app's Play services calls. Read once per process: names the app already resolved
 * cannot move, so a new choice applies on the next start.
 */
internal enum class SignInProvider { KEYRING, WEBVIEW, GMSCORE }

internal fun resolveSignInProvider(choice: String, hasPlayServices: Boolean, knownToKeyring: Boolean, webView: Boolean): SignInProvider = when {
    !hasPlayServices -> SignInProvider.GMSCORE
    choice == CHOICE_WEBVIEW && webView -> SignInProvider.WEBVIEW
    choice == CHOICE_PLAY_SERVICES && knownToKeyring -> SignInProvider.KEYRING
    else -> SignInProvider.GMSCORE
}

internal fun needsProviderChoice(chosen: Boolean, choice: String, knownToKeyring: Boolean, webView: Boolean): Boolean =
    (knownToKeyring || webView) && (!chosen || choice !in signInChoices(knownToKeyring, webView))

// ChoiceValue normalizes an option omitted by this package to its default. Read the stored text
// only for migration detection, so an old Keyring choice can be distinguished from explicit GmsCore.
internal fun savedSignInChoice(): String {
    if (!isKnownToKeyring() && !hasWebViewSignIn()) return CHOICE_GMSCORE
    val choice = GmsCoreSettings.googleSignIn
    return if (Reseam.isStarted) Reseam.bundle(choice.bundle).settings.getString(choice.key, choice.default)
    else choice.value
}

private val selectedProvider: SignInProvider by lazy {
    if (!isKnownToKeyring() && !hasWebViewSignIn()) SignInProvider.GMSCORE
    else providerForChoice(application ?: error("Play services were used before the app started"), GmsCoreSettings.googleSignIn.value)
}

internal fun providerForChoice(context: Context, choice: String): SignInProvider =
    resolveSignInProvider(choice, hasPlayServices(context), isKnownToKeyring(), hasWebViewSignIn())

internal fun servesGmsCore(context: Context, choice: String, knownToKeyring: Boolean, webView: Boolean): Boolean =
    resolveSignInProvider(choice, hasPlayServices(context), knownToKeyring, webView) == SignInProvider.GMSCORE

internal fun canUsePlayServices(context: Context): Boolean = hasPlayServices(context)
internal fun usesWebView(): Boolean = selectedProvider == SignInProvider.WEBVIEW
internal fun usesKeyring(): Boolean = selectedProvider == SignInProvider.KEYRING
internal fun currentSignInProvider(): SignInProvider = selectedProvider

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
fun usesGmsCore(): Boolean = selectedProvider == SignInProvider.GMSCORE

/**
 * A Play services package, permission, account type or authority, as the serving app names it. A
 * name that is not Google's is already the serving app's and stays as it is.
 */
@Export
fun name(google: String): String = when {
    !google.startsWith(GOOGLE) -> google
    usesGmsCore() -> vendorGroupId() + google.removePrefix(GOOGLE)
    else -> builtInName(google)
}

@Export
fun uri(google: String): String {
    val rest = google.removePrefix("content://")
    val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
    return "content://${name(authority)}${rest.removePrefix(authority)}"
}

@Export
fun tokenServicePackage(): String = if (usesGmsCore()) gmsCorePackageName() else application!!.packageName

@Export
fun tokenServiceClass(): String = if (usesGmsCore()) TOKEN_SERVICE else TokenService::class.java.name

internal fun isInstalled(context: Context, packageName: String): Boolean =
    try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
