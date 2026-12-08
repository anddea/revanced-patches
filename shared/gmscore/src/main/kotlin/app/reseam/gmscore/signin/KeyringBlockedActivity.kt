// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import app.reseam.gmscore.themedDialog
import app.reseam.gmscore.clearSystemBars
import app.reseam.gmscore.openScreen
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.runtime.Export

/** Set when a sign-in waits for Reseam Keyring, and not just the app's start. */
internal const val EXTRA_SIGN_IN = "signIn"

/** Asks the user to let Reseam Keyring start, and goes on with the sign-in that needed it once it does. */
@Export
class KeyringBlockedActivity : Activity() {
    private val account = waitingAccount.also { waitingAccount = null }
    private var dialog: Dialog? = null
    private var start: KeyringStart? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearSystemBars()
        explain()
    }

    override fun onResume() {
        super.onResume()
        start = KeyringStart(this) {
            if (intent.getBooleanExtra(EXTRA_SIGN_IN, false)) account?.done() ?: addAccountAfterRestart(application)
            finish()
        }
    }

    override fun onPause() {
        start?.stop()
        super.onPause()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        account?.cancel(false)
        super.onDestroy()
    }

    private fun explain() {
        var opened = false
        dialog = themedDialog()
            .setTitle(GmsCoreStrings.keyringBlockedTitle)
            .setMessage(GmsCoreStrings.keyringBlockedMessage)
            .setNegativeButton(getText(android.R.string.cancel), null)
            .setPositiveButton(GmsCoreStrings.keyringBlockedOpenSettings) { _, _ ->
                opened = true
                // It stays up behind the settings, for a user who comes back without a change.
                explain()
                openScreen(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", KEYRING_PACKAGE, null)))
            }
            .setOnDismissListener { if (!opened) finish() }
            .show()
    }
}
