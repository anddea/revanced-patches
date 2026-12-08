// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AppAccounts")

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import app.reseam.gmscore.originalPackageName
import app.reseam.gmscore.usesGmsCore
import app.reseam.runtime.Export
import kotlin.concurrent.thread

/**
 * Deletes the Google logins patches before Reseam Keyring kept in the app itself, and their accounts
 * once no longer needed. Android only lets an app delete accounts of a type it declares, so
 * [AppAccountsService] stays declared until then.
 */
@Export
fun deleteAppLogins(context: Context) {
    thread {
        val service = ComponentName(context, AppAccountsService::class.java)
        if (context.packageManager.getComponentEnabledSetting(service) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) return@thread
        val manager = AccountManager.get(context)
        val waiting = accountsToMove(context)
        manager.appAccounts(context).forEach { account ->
            if (account.name !in waiting) manager.removeAccountExplicitly(account)
            else if (manager.getPassword(account) != null) manager.clearPassword(account)
        }
        if (waiting.isEmpty()) {
            context.packageManager.setComponentEnabledSetting(
                service,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}

/**
 * The accounts the app was signed in to that Reseam Keyring doesn't have yet. Google's own apps
 * delete what they downloaded for an account when it disappears, so they keep seeing these.
 */
internal fun accountsToMove(context: Context): List<String> {
    if (usesGmsCore() || !originalPackageName().startsWith("com.google.")) return emptyList()
    val manager = AccountManager.get(context)
    return manager.appAccounts(context).map(Account::name) - manager.getAccountsByType(ACCOUNT_TYPE).map(Account::name).toSet()
}

private fun AccountManager.appAccounts(context: Context): Array<Account> = getAccountsByType("${context.packageName}.google")

@Export
class AppAccountsService : Service() {
    override fun onBind(intent: Intent) = null
}
