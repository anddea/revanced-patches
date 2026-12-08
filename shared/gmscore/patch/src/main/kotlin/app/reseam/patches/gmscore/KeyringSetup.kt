// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.gmscore.signin.bindings.KeyringBlockedActivity
import app.reseam.gmscore.signin.bindings.KeyringProvider
import app.reseam.gmscore.signin.bindings.KeyringUpdateReceiver
import app.reseam.gmscore.signin.bindings.SignInInstallReceiver
import app.reseam.gmscore.signin.bindings.SignInSetup
import app.reseam.gmscore.signin.bindings.SignInSetupActivity
import app.reseam.patch.PatchRuntime

private const val KEYRING_PACKAGE = "app.reseam.keyring"
private const val MANAGER_PACKAGE = "app.reseam.manager"

/**
 * Ships Reseam Keyring, the app that holds the Google accounts. Reseam Manager installs it along with the app, or the
 * app does when it first adds an account.
 */
internal fun PatchRuntime.keyringSetup(packageName: String) {
    files.copy("resources/keyring.apk", "assets/reseam-patches/helpers/keyring.apk")
    bytecode.redirectCalls("android.accounts.AccountManager", "addAccount", SignInSetup.addAccount)
    manifest.addPermission("android.permission.REQUEST_INSTALL_PACKAGES")
    manifest.addPermission("android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION")
    manifest.edit {
        queryPackage(KEYRING_PACKAGE)
        queryPackage(MANAGER_PACKAGE)
        component("receiver", SignInInstallReceiver)
        component("receiver", KeyringUpdateReceiver)
        component("provider", KeyringProvider) {
            this["android:authorities"] = "$packageName.reseam.keyring"
            this["android:grantUriPermissions"] = "true"
        }
    }
    addRequestActivity(SignInSetupActivity)
    addRequestActivity(KeyringBlockedActivity)
}
