// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import app.reseam.gmscore.originalPackageName
import java.io.IOException

// The scope Play services answers with the account's ID instead of a token.
private const val ACCOUNT_ID_SCOPE = "^^_account_id_^^"
private const val ACCOUNT_ID = "accountId"
private const val KEY_ERROR = "Error"
// A token is refreshed this long before Google lets it expire, so a request never carries a dead one.
private const val EXPIRY_MARGIN_SECONDS = 300

internal class WebViewAccounts(private val context: Context, private val type: String = accountType()) {
    private val manager = AccountManager.get(context)
    private val client by lazy { WebViewAuthClient(context) }

    fun list(): Array<Account> = manager.getAccountsByType(type)

    fun needsCredentials(): Boolean = list().any { manager.getPassword(it).isNullOrEmpty() }

    /**
     * Accounts other patched apps signed in to, by name, that this app has not. Every patched app
     * names its account type after its package. Only an app signed with the same key may read
     * another's secret in [adopt]. Android 7 still lists other keys' accounts to apps allowed to get accounts.
     */
    fun shared(): List<Account> {
        val own = list().mapTo(HashSet()) { it.name }
        return manager.authenticatorTypes
            .filter { it.type != type && it.type == "${it.packageName}.google" }
            .filter { context.packageManager.checkSignatures(context.packageName, it.packageName) == PackageManager.SIGNATURE_MATCH }
            .flatMap { manager.getAccountsByType(it.type).asList() }
            .filter { it.name !in own }
            .distinctBy { it.name }
    }

    fun authenticate(oauthToken: String): Credentials = client.signIn(oauthToken)

    /** Returns [account] as this app's own, copying it from the app that holds it. */
    fun adopt(account: Account): Account =
        if (account.type == type) account
        else store(account.name, manager.getPassword(account) ?: throw WebViewAuthException("BadAuthentication"))

    fun token(account: Account, scope: String, nonce: String? = null): WebViewAppToken =
        if (nonce != null) request(account, scope, nonceOptions(nonce)) else cached(account, scope) ?: request(account, scope).also { token ->
            manager.setAuthToken(account, scope, token.value)
            manager.setUserData(account, expiryKey(scope), token.expiresAt?.toString())
            manager.setUserData(account, scopesKey(scope), token.scopes.joinToString(" "))
            token.accountId?.let { manager.setUserData(account, ACCOUNT_ID, it) }
        }

    fun idToken(account: Account, serverClientId: String, nonce: String?): String =
        request(account, "audience:server:client_id:$serverClientId", nonce?.let(::nonceOptions)).value

    fun invalidate(token: String) = manager.invalidateAuthToken(type, token)

    fun accountsResult() = Bundle().apply { putParcelableArray("accounts", list()) }

    fun tokenResult(account: Account, scope: String): Bundle = Bundle().apply {
        putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
        putString(AccountManager.KEY_ACCOUNT_TYPE, account.type)

        // Keep migrated account placeholders visible while the user supplies fresh credentials.
        if (account.type != type || manager.getPassword(account).isNullOrEmpty()) {
            putString(KEY_ERROR, "NetworkError")
            return@apply
        }

        try {
            val token = if (scope == ACCOUNT_ID_SCOPE) WebViewAppToken(accountId(account), null, emptyList(), null) else token(account, scope)
            putString(AccountManager.KEY_AUTHTOKEN, token.value)
            putBundle("tokenDetails", Bundle().apply { putParcelable("TokenData", tokenData(token.value, token.expiresAt, token.scopes)) })
            putString(KEY_ERROR, "OK")
        } catch (exception: WebViewAuthException) {
            putString(KEY_ERROR, exception.error)
        } catch (_: IOException) {
            putString(KEY_ERROR, "NetworkError")
        }
    }

    fun store(email: String, masterToken: String): Account {
        val account = Account(email, type)
        if (!manager.addAccountExplicitly(account, masterToken, null)) manager.setPassword(account, masterToken)
        return account
    }

    private fun request(account: Account, scope: String, options: String? = null): WebViewAppToken {
        val masterToken = manager.getPassword(account) ?: throw WebViewAuthException("BadAuthentication")
        return client.appToken(account.name, masterToken, originalPackageName(), appSignature(), scope, options)
    }

    // Google sends the ID with any token, so one for the basic profile scope fetches it.
    private fun accountId(account: Account): String =
        manager.getUserData(account, ACCOUNT_ID)
            ?: token(account, "oauth2:https://www.googleapis.com/auth/userinfo.profile").accountId
            ?: throw WebViewAuthException("ServiceUnavailable")

    private fun cached(account: Account, scope: String): WebViewAppToken? {
        val value = manager.peekAuthToken(account, scope) ?: return null
        val expiresAt = manager.getUserData(account, expiryKey(scope))?.toLong() ?: return null
        if (expiresAt - EXPIRY_MARGIN_SECONDS < System.currentTimeMillis() / 1000) return null
        val scopes = manager.getUserData(account, scopesKey(scope)).orEmpty().split(' ')
        return WebViewAppToken(value, expiresAt, scopes, manager.getUserData(account, ACCOUNT_ID))
    }

    private fun expiryKey(scope: String) = "expiry:$scope"

    private fun scopesKey(scope: String) = "scopes:$scope"
}
