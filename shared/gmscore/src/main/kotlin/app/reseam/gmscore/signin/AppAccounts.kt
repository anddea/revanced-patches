// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AppAccounts")

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import app.reseam.gmscore.originalPackageName
import app.reseam.gmscore.usesKeyring

/**
 * The accounts the app was signed in to that Reseam Keyring doesn't have yet. Google's own apps
 * delete what they downloaded for an account when it disappears, so they keep seeing these.
 */
internal fun accountsToMove(context: Context): List<String> {
    if (!usesKeyring() || !originalPackageName().startsWith("com.google.")) return emptyList()
    val manager = AccountManager.get(context)
    return manager.appAccounts(context).map(Account::name) - manager.getAccountsByType(ACCOUNT_TYPE).map(Account::name).toSet()
}

private fun AccountManager.appAccounts(context: Context): Array<Account> = getAccountsByType("${context.packageName}.google")
