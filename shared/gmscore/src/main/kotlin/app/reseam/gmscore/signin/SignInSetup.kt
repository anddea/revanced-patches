// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SignInSetup")

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.accounts.AccountManagerCallback
import android.accounts.AccountManagerFuture
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import app.reseam.gmscore.compat.mainThreadHandler
import app.reseam.runtime.Export
import app.reseam.gmscore.usesKeyring

/**
 * Takes the place of the app's AccountManager.addAccount calls. Reseam Keyring, the app that holds
 * the Google accounts, is installed first when it is missing or older than the copy this app ships.
 */
@Export
fun addAccount(
    manager: AccountManager,
    type: String,
    tokenType: String?,
    features: Array<String>?,
    options: Bundle?,
    activity: Activity?,
    callback: AccountManagerCallback<Bundle>?,
    handler: Handler?,
): AccountManagerFuture<Bundle> {
    val add = { manager.addAccount(type, tokenType, features, options, activity, callback, handler) }
    if (!usesKeyring() || type != ACCOUNT_TYPE || activity == null) return add()
    val account = AccountAfterSetup(add) { canceled -> callback?.let { (handler ?: mainThreadHandler()).post { it.run(canceled) } } }
    val askFirst = { screen: Class<out Activity> ->
        waitingAccount = account
        activity.startActivity(
            Intent(activity, screen).putExtra(EXTRA_SIGN_IN, true).putExtra(EXTRA_EXPLAINED, activity is SignInAgainActivity),
        )
    }
    if (activity.keyringStatus() == KeyringStatus.READY) {
        KeyringStart(activity, account::done).orBlocked { if (!account.isCancelled) askFirst(KeyringBlockedActivity::class.java) }
    } else {
        askFirst(SignInSetupActivity::class.java)
    }
    return account
}

/** Adds an account for a setup that outlived the call asking for it, as Android can restart the app meanwhile. */
internal fun addAccountAfterRestart(app: Application) {
    AccountManager.get(app).addAccount(ACCOUNT_TYPE, null, null, null, null, { added ->
        @Suppress("DEPRECATION")
        val signIn = added.result.getParcelable<Intent>(AccountManager.KEY_INTENT)!!
        app.startActivity(signIn.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }, null)
}
