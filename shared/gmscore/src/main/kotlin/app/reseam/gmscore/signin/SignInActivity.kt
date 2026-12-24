// SPDX-FileCopyrightText: 2013-2026 microG Project Team
// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: Apache-2.0

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountAuthenticatorResponse
import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebView
import android.webkit.WebSettings
import android.view.inputmethod.InputMethodManager
import androidx.webkit.WebViewCompat
import androidx.webkit.WebMessageCompat
import androidx.webkit.ScriptHandler
import org.json.JSONArray
import android.widget.FrameLayout
import android.widget.ProgressBar
import app.reseam.gmscore.compat.Logger
import app.reseam.gmscore.compat.showToast
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.gmscore.themedDialog
import app.reseam.runtime.Export
import java.io.IOException
import java.util.Locale
import kotlin.concurrent.thread

internal const val EMBEDDED_SETUP_URL = "https://accounts.google.com/EmbeddedSetup"
internal const val NEW_ACCOUNT = "new_account"

/**
 * Google's Android sign-in page, which hands Play services an `oauth_token` cookie once the user is
 * through. The page drives its host over the `mm` JavaScript bridge. Accounts other patched apps
 * share are offered first, unless [NEW_ACCOUNT] says the caller already offered them.
 */
@Export
class SignInActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private var response: AccountAuthenticatorResponse? = null
    private val accounts by lazy { WebViewAccounts(this) }
    private var finished = false
    private var terminal = false
    private var exchanging = false
    private var remainingChecks = 0
    private val checkCompletionCookie = object : Runnable {
        override fun run() {
            if (terminal || exchanging || tornDown || !SignInSecurity.isDocument(webView.url.orEmpty())) return
            val token = session?.completionToken(EMBEDDED_SETUP_URL)
            if (token != null) exchange(token)
            else if (--remainingChecks > 0) webView.postDelayed(this, 500)
        }
    }
    private var session: SignInWebSession? = null
    private var script: ScriptHandler? = null
    private var tornDown = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        response = intent.getParcelableExtra(AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE)
        progress = ProgressBar(this)
        webView = WebView(this)
        try {
            session = SignInWebSession.open(webView)
            webView.apply {
                visibility = View.INVISIBLE
                settings.apply {
                    userAgentString = "$userAgentString MinuteMaid"
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    setSupportMultipleWindows(false)
                    allowFileAccess = false
                    allowContentAccess = false
                    setGeolocationEnabled(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    @Suppress("DEPRECATION")
                    setSaveFormData(false)
                    setSupportZoom(false)
                    useWideViewPort = false
                }
                webViewClient = SignInWebClient(::showPage, ::closePage, ::awaitCompletionCookie) {
                    fail(IOException("Blocked an untrusted sign-in destination"))
                }
                val origins = setOf(SIGN_IN_ORIGIN)
                WebViewCompat.addWebMessageListener(this, "__rvxGoogleSignIn", origins) { _, message, origin, main, _ ->
                    if (message.type == WebMessageCompat.TYPE_STRING && SignInSecurity.acceptsMessage(origin.toString(), main)) {
                        onBridgeMessage(message.data)
                    }
                }
                script = WebViewCompat.addDocumentStartJavaScript(this,
                    signInBridgeScript(androidId(this@SignInActivity), playServicesVersion(this@SignInActivity),
                        android.os.Build.VERSION.SDK_INT, JSONArray(accounts.list().map { it.name }).toString()), origins)
            }
        } catch (_: RuntimeException) {
            fail(IOException("Update Android System WebView, or close the other Google sign-in and try again"))
            return
        } catch (_: LinkageError) {
            fail(IOException("Update Android System WebView to sign in securely"))
            return
        }
        setContentView(FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(webView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(progress, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        })
        val shared = if (intent.getBooleanExtra(NEW_ACCOUNT, false)) emptyList() else accounts.shared()
        if (shared.isEmpty()) loadPage() else chooseAccount(shared, { account ->
            try { val added = accounts.adopt(account); succeed(added.name, added.type) }
            catch (error: IOException) { fail(error) }
        }, ::loadPage, ::finish)
    }

    private fun loadPage() {
        session?.prepare {
            if (!terminal && !isDestroyed) webView.loadUrl(setupUrl(Locale.getDefault()))
        }
    }

    // Clear the isolated profile before reporting a terminal result/closing the activity.
    override fun finish() {
        if (terminal) return
        terminal = true
        tearDownWebView()
        session?.clear { super.finish() } ?: super.finish()
    }

    override fun onDestroy() {
        terminal = true
        tearDownWebView()
        session?.clear()
        if (!finished) response?.onError(AccountManager.ERROR_CODE_CANCELED, "Canceled")
        super.onDestroy()
    }

    private fun tearDownWebView() {
        if (tornDown || !::webView.isInitialized) return
        tornDown = true
        webView.removeCallbacks(checkCompletionCookie)
        webView.stopLoading()
        script?.remove()
        if (session != null) WebViewCompat.removeWebMessageListener(webView, "__rvxGoogleSignIn")
        if (session != null) {
            webView.clearHistory()
        }
        (webView.parent as? android.view.ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    internal fun onBridgeMessage(message: String?) {
        if (terminal || exchanging || !SignInSecurity.isDocument(webView.url.orEmpty())) return
        when (message) {
            "showView" -> showPage()
            "closeView" -> closePage(EMBEDDED_SETUP_URL)
            // A same-document transition can leave the terms page without a final page load.
            // Consent alone is never sufficient. Wait for Google to issue the completion cookie.
            "notifyOnTermsOfServiceAccepted" -> awaitCompletionCookie()
            "skipLogin" -> finish()
            "showKeyboard" -> getSystemService(InputMethodManager::class.java).showSoftInput(webView, InputMethodManager.SHOW_IMPLICIT)
            "hideKeyboard" -> getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(webView.windowToken, 0)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!tornDown && webView.isVisible() && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    private fun setupUrl(locale: Locale): String =
        Uri.parse(EMBEDDED_SETUP_URL).buildUpon()
            .appendQueryParameter("source", "android")
            .appendQueryParameter("xoauth_display_name", "Android Device")
            .appendQueryParameter("lang", locale.language)
            .appendQueryParameter("cc", locale.country.lowercase(Locale.ROOT))
            .appendQueryParameter("langCountry", locale.toString().lowercase(Locale.ROOT))
            .appendQueryParameter("hl", locale.toLanguageTag())
            .appendQueryParameter("tmpl", "new_account")
            .build().toString()

    internal fun showPage() = runOnUiThread {
        if (terminal || exchanging) return@runOnUiThread
        webView.visibility = View.VISIBLE
        progress.visibility = View.GONE
    }

    private fun awaitCompletionCookie() {
        if (terminal || exchanging || tornDown) return
        webView.removeCallbacks(checkCompletionCookie)
        remainingChecks = 30
        webView.postDelayed(checkCompletionCookie, 500)
    }

    internal fun closePage(url: String) = runOnUiThread {
        if (terminal || exchanging || !SignInSecurity.isDocument(url)) return@runOnUiThread
        val token = session?.completionToken(url)
            ?: return@runOnUiThread fail(IOException("The sign-in page set no oauth_token cookie"))
        exchange(token)
    }

    private fun exchange(oauthToken: String) {
        webView.visibility = View.INVISIBLE
        progress.visibility = View.VISIBLE
        exchanging = true
        // Stop page execution and discard its cookies as soon as the one exchange input is captured.
        tearDownWebView()
        session?.clear()
        thread {
            try {
                val credentials = accounts.authenticate(oauthToken)
                runOnUiThread { saveAuthenticatedAccount(credentials) }
            } catch (error: IOException) {
                runOnUiThread { if (!terminal) fail(error) }
            } catch (_: RuntimeException) {
                runOnUiThread { if (!terminal) fail(IOException("Google returned an invalid sign-in response")) }
            }
        }
    }

    private fun saveAuthenticatedAccount(credentials: Credentials) {
        // A canceled/destroyed login must never save a token returned later.
        if (terminal || isFinishing || isDestroyed) return
        val added = accounts.store(credentials.email, credentials.masterToken)
        succeed(added.name, added.type)
    }

    private fun succeed(name: String, type: String) {
        if (terminal) return
        session?.clear { reportSuccess(name, type) } ?: reportSuccess(name, type)
    }

    private fun reportSuccess(name: String, type: String) {
        if (terminal || isDestroyed) return
        finished = true
        response?.onResult(Bundle().apply {
            putString(AccountManager.KEY_ACCOUNT_NAME, name)
            putString(AccountManager.KEY_ACCOUNT_TYPE, type)
        })
        setResult(RESULT_OK, Intent().putExtra(AccountManager.KEY_ACCOUNT_NAME, name))
        finish()
    }

    private fun fail(exception: IOException) {
        if (!terminal) { showSignInFailure(exception); finish() }
    }

    private fun View.isVisible() = visibility == View.VISIBLE
}

internal fun Context.chooseAccount(accounts: List<Account>, choose: (Account) -> Unit, addAnother: () -> Unit, cancel: () -> Unit) {
    themedDialog()
        .setTitle(GmsCoreStrings.googleSignInChooseAccount)
        .setItems((accounts.map { it.name } + GmsCoreStrings.googleSignInAddAccount).toTypedArray()) { _, index ->
            accounts.getOrNull(index)?.let(choose) ?: addAnother()
        }
        .setOnCancelListener { cancel() }
        .show()
}

internal fun Context.showSignInFailure(exception: IOException) {
    Logger.error(exception) { "Google sign-in failed" }
    showToast(GmsCoreStrings.googleSignInFailed)
}
