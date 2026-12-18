// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.accounts.AccountsException
import android.content.Context
import android.os.Bundle
import java.io.IOException
import app.reseam.gmscore.usesWebView

private const val KEY_ERROR = "Error"
private const val NETWORK_ERROR = "NetworkError"
private const val OPTION_NONCE = "nonce"
private const val RESULT_EXPIRES_AT = "expiresAt"
private const val RESULT_SCOPES = "scopes"

fun signedInToken(context: Context, scope: String): String? =
    GoogleAccounts(context).run { signedIn().firstOrNull()?.let { token(it, scope).value } }

/** [error] is the code the token was refused with, as Play services words it. */
internal class AuthException(val error: String?, cause: AccountsException) : IOException(error, cause)

/** [expiresAt] is in epoch seconds, and null for a value that does not expire. */
internal class AppToken(val value: String, val expiresAt: Long?, val scopes: List<String>)

/** The accounts Reseam Keyring lets this app use, and the tokens it gives for them. */
internal class GoogleAccounts(private val context: Context) {
    private val manager = AccountManager.get(context)
    private val webViewAccounts by lazy { WebViewAccounts(context) }

    fun signedIn(): Array<Account> = if (usesWebView()) webViewAccounts.list() else manager.getAccountsByType(ACCOUNT_TYPE)

    fun idToken(account: Account, serverClientId: String, nonce: String?): String =
        if (usesWebView()) webViewAccounts.idToken(account, serverClientId, nonce)
        else token(account, "audience:server:client_id:$serverClientId", nonce).value

    fun token(account: Account, type: String, nonce: String? = null): AppToken {
        if (usesWebView()) {
            val token = webViewAccounts.token(account, type, nonce)
            return AppToken(token.value, token.expiresAt, token.scopes)
        }
        val options = Bundle().apply { putString(OPTION_NONCE, nonce) }
        val token = try {
            context.withKeyringOnline { manager.getAuthToken(account, type, options, false, null, null).result }
        } catch (exception: AccountsException) {
            throw AuthException(exception.message, exception)
        }
        return AppToken(
            token.getString(AccountManager.KEY_AUTHTOKEN)!!,
            if (token.containsKey(RESULT_EXPIRES_AT)) token.getLong(RESULT_EXPIRES_AT) else null,
            token.getStringArray(RESULT_SCOPES)!!.asList(),
        )
    }

    fun invalidate(token: String) = if (usesWebView()) webViewAccounts.invalidate(token) else manager.invalidateAuthToken(ACCOUNT_TYPE, token)

    fun accountsResult(): Bundle = if (usesWebView()) webViewAccounts.accountsResult() else Bundle().apply { putParcelableArray("accounts", signedIn() + accountsToMove(context).map { Account(it, ACCOUNT_TYPE) }) }

    fun tokenResult(account: Account, type: String): Bundle = if (usesWebView()) webViewAccounts.tokenResult(account, type) else Bundle().apply {
        putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
        putString(AccountManager.KEY_ACCOUNT_TYPE, account.type)
        // Google's apps crash or close on a refusal they can't send the user to fix, but put up with a missing connection.
        if (account.name in accountsToMove(context)) {
            putString(KEY_ERROR, NETWORK_ERROR)
            return@apply
        }
        try {
            val token = token(account, type)
            putString(AccountManager.KEY_AUTHTOKEN, token.value)
            putBundle("tokenDetails", Bundle().apply { putParcelable("TokenData", tokenData(token.value, token.expiresAt, token.scopes)) })
            putString(KEY_ERROR, "OK")
        } catch (exception: AuthException) {
            putString(KEY_ERROR, exception.error)
        } catch (_: IOException) {
            putString(KEY_ERROR, NETWORK_ERROR)
        }
    }
}
