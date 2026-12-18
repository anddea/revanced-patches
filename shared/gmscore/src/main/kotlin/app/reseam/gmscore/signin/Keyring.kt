// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import java.io.File

internal const val KEYRING_PACKAGE = "app.reseam.keyring"
private const val MANAGER_PACKAGE = "app.reseam.manager"
private const val INSTALL_HELPER = "app.reseam.manager.action.INSTALL_HELPER"
private const val EXTRA_ASSET = "asset"
internal const val KEYRING_ASSET = "reseam-patches/helpers/keyring.apk"
internal const val ACCOUNT_TYPE = "app.reseam.keyring.google"

/** [FAKE] is another app under Reseam Keyring's name, told apart by its signature; only the user can remove it. */
internal enum class KeyringStatus { READY, MISSING, OUTDATED, FAKE }

@Suppress("DEPRECATION")
internal fun Context.keyringStatus(): KeyringStatus {
    val installed = try {
        packageManager.getPackageInfo(KEYRING_PACKAGE, PackageManager.GET_SIGNATURES)
    } catch (_: PackageManager.NameNotFoundException) {
        return KeyringStatus.MISSING
    }
    val shipped = shippedKeyring()
    return when {
        !installed.signatures.contentEquals(shipped.signatures) -> KeyringStatus.FAKE
        installed.versionCode < shipped.versionCode -> KeyringStatus.OUTDATED
        else -> KeyringStatus.READY
    }
}

@Suppress("DEPRECATION")
internal fun Context.shippedKeyringVersion(): Int = shippedKeyring().versionCode

@Suppress("DEPRECATION")
private fun Context.shippedKeyring(): PackageInfo {
    val apk = File.createTempFile("keyring", ".apk", cacheDir)
    return try {
        assets.open(KEYRING_ASSET).use { asset -> apk.outputStream().use(asset::copyTo) }
        packageManager.getPackageArchiveInfo(apk.path, PackageManager.GET_SIGNATURES)!!
    } finally {
        apk.delete()
    }
}

internal fun keyringService() = Intent(AccountManager.ACTION_AUTHENTICATOR_INTENT).setPackage(KEYRING_PACKAGE)

/**
 * Runs [request] with Reseam Keyring bound to this app, which lends it this app's priority. Android binds it
 * as a background app, and Battery Saver keeps those offline.
 */
internal fun <T> Context.withKeyringOnline(request: () -> T): T {
    val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) = Unit
        override fun onServiceDisconnected(name: ComponentName) = Unit
    }
    applicationContext.bindService(keyringService(), connection, Context.BIND_AUTO_CREATE)
    return try {
        request()
    } finally {
        applicationContext.unbindService(connection)
    }
}

/** Asks Reseam Manager to install the shipped copy, null without one that can. */
internal fun Context.managerInstall(): Intent? =
    Intent(INSTALL_HELPER).setPackage(MANAGER_PACKAGE).putExtra(EXTRA_ASSET, KEYRING_ASSET).takeIf { it.resolveActivity(packageManager) != null }

internal fun Context.installStatus(receiver: Intent): PendingIntent {
    // The installer writes its answer into the intent.
    val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
    return PendingIntent.getBroadcast(this, 0, receiver, PendingIntent.FLAG_UPDATE_CURRENT or mutable)
}

/** [unasked] is only granted for an update of what this app installed; Android asks about any other. */
internal fun Context.installKeyring(status: PendingIntent, unasked: Boolean = false) {
    val installer = packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
    params.setAppPackageName(KEYRING_PACKAGE)
    if (unasked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    }
    installer.openSession(installer.createSession(params)).use { session ->
        assets.open(KEYRING_ASSET).use { asset -> session.openWrite("keyring.apk", 0, -1).use(asset::copyTo) }
        session.commit(status.intentSender)
    }
}

internal fun Context.abandonKeyringInstall() {
    val installer = packageManager.packageInstaller
    installer.mySessions.filter { it.appPackageName == KEYRING_PACKAGE }.forEach { installer.abandonSession(it.sessionId) }
}
