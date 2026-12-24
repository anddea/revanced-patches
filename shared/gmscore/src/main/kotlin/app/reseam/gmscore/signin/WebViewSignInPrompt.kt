// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.Activity

private var asked = false

/** Keyring's earlier migration may have cleared an app-local password while retaining its account. */
internal fun askForWebViewCredentials(activity: Activity) {
    if (asked || !WebViewAccounts(activity).needsCredentials()) return
    asked = true
    AccountManager.get(activity).addAccount(accountType(), null, null, null, activity, null, null)
}
