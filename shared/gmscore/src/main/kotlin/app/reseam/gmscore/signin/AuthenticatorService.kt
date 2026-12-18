// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.AbstractAccountAuthenticator
import android.accounts.Account
import android.accounts.AccountAuthenticatorResponse
import android.accounts.AccountManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.IBinder
import app.reseam.runtime.Export
import java.io.IOException

/** Owns [accountType], so adding an account and asking for its tokens land in this app. */
@Export
class AuthenticatorService : Service() {
    override fun onBind(intent: Intent): IBinder = GoogleAccountAuthenticator(this).iBinder
}

private class GoogleAccountAuthenticator(private val context: Context) : AbstractAccountAuthenticator(context) {
    override fun addAccount(
        response: AccountAuthenticatorResponse,
        accountType: String,
        authTokenType: String?,
        requiredFeatures: Array<String>?,
        options: Bundle?,
    ) = Bundle().apply {
        putParcelable(
            AccountManager.KEY_INTENT,
            Intent(context, SignInActivity::class.java)
                .putExtra(AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE, response),
        )
    }

    override fun getAuthToken(
        response: AccountAuthenticatorResponse,
        account: Account,
        authTokenType: String,
        options: Bundle?,
    ) = Bundle().apply {
        putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
        putString(AccountManager.KEY_ACCOUNT_TYPE, account.type)
        try {
            putString(AccountManager.KEY_AUTHTOKEN, WebViewAccounts(context).token(account, authTokenType).value)
        } catch (exception: IOException) {
            putInt(AccountManager.KEY_ERROR_CODE, AccountManager.ERROR_CODE_NETWORK_ERROR)
            putString(AccountManager.KEY_ERROR_MESSAGE, exception.message)
        }
    }

    override fun hasFeatures(response: AccountAuthenticatorResponse, account: Account, features: Array<String>) =
        Bundle().apply { putBoolean(AccountManager.KEY_BOOLEAN_RESULT, features.isEmpty()) }

    override fun editProperties(response: AccountAuthenticatorResponse, accountType: String) = null

    override fun confirmCredentials(response: AccountAuthenticatorResponse, account: Account, options: Bundle?) = null

    override fun updateCredentials(
        response: AccountAuthenticatorResponse,
        account: Account,
        authTokenType: String?,
        options: Bundle?,
    ) = null

    override fun getAuthTokenLabel(authTokenType: String) = null
}
