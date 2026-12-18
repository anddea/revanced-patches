// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import app.reseam.gmscore.themedDialog
import app.reseam.gmscore.clearSystemBars
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export
import app.reseam.gmscore.usesKeyring

private var asked = false

/** Whether the app still holds the account of an earlier login, but Reseam Keyring has none for it. */
internal fun isSignedOut(context: Context) = usesKeyring() && accountsToMove(context).isNotEmpty() && GoogleAccounts(context).signedIn().isEmpty()

/** Asks at every start while no account works, as the app then has nothing but its downloads to show. */
internal fun askToSignInAgain(activity: Activity) {
    if (asked || !isSignedOut(activity)) return
    asked = true
    activity.startActivity(Intent(activity, SignInAgainActivity::class.java))
}

/** Asks for a new sign-in to an account the app kept itself before Reseam Keyring. */
@Export
class SignInAgainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearSystemBars()
        var signingIn = false
        themedDialog()
            .setTitle(GmsCoreStrings.signInAgainTitle)
            .setMessage(GmsCoreStrings.signInAgainMessage)
            .setNegativeButton(GmsCoreStrings.signInAgainLater, null)
            .setPositiveButton(GmsCoreStrings.signInAgainSignIn) { _, _ ->
                signingIn = true
                signIn()
            }
            .setOnDismissListener { if (!signingIn) finish() }
            .show()
    }

    private fun signIn() {
        addAccount(AccountManager.get(this), ACCOUNT_TYPE, null, null, null, this, { finish() }, null)
    }
}
