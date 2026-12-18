// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.webkit.CookieManager
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/** One owner of a dedicated profile. Never clear the host's default WebView profile. */
internal class SignInWebSession internal constructor(
    val cookies: CookieManager,
    private val clearStorage: () -> Unit,
) {
    private var closing = false
    private val callbacks = mutableListOf<() -> Unit>()
    private var cleared = false

    // Google can scope the cookie to either endpoint, independently of the visible page.
    fun completionToken(preferred: String): String? {
        require(preferred == EMBEDDED_SETUP_URL || preferred == PROGRAMMATIC_AUTH_URL)
        val alternate = if (preferred == EMBEDDED_SETUP_URL) PROGRAMMATIC_AUTH_URL else EMBEDDED_SETUP_URL
        return listOf(preferred, alternate).firstNotNullOfOrNull { url ->
            cookies.getCookie(url).orEmpty().split(';')
                .map { it.trim() }
                .firstOrNull { it.startsWith("oauth_token=") }
                ?.substringAfter('=')?.takeIf { it.isNotBlank() }
        }
    }

    fun prepare(ready: () -> Unit) {
        clearStorage()
        cookies.removeAllCookies {
            cookies.flush()
            if (!closing) ready()
        }
    }

    fun clear(done: () -> Unit = {}) {
        if (cleared) { done(); return }
        callbacks += done
        if (closing) return
        closing = true
        clearStorage()
        cookies.removeAllCookies {
            cookies.flush()
            cleared = true
            inUse = false
            callbacks.toList().also { callbacks.clear() }.forEach { it() }
        }
    }

    companion object {
        private const val PROFILE = "rvx-google-sign-in-v1"
        // All access is on the activity/UI thread. Concurrent logins must not share live cookies.
        private var inUse = false

        fun isSupported(): Boolean = listOf(
            WebViewFeature.MULTI_PROFILE, WebViewFeature.WEB_MESSAGE_LISTENER,
            WebViewFeature.DOCUMENT_START_SCRIPT, WebViewFeature.SERVICE_WORKER_BLOCK_NETWORK_LOADS,
        ).all(WebViewFeature::isFeatureSupported)

        fun open(view: WebView): SignInWebSession {
            check(!inUse) { "A Google sign-in is already open" }
            check(isSupported()) { "Update Android System WebView to sign in securely" }
            WebViewCompat.setProfile(view, PROFILE)
            val profile = ProfileStore.getInstance().getOrCreateProfile(PROFILE)
            profile.serviceWorkerController.serviceWorkerWebSettings.blockNetworkLoads = true
            val cookies = profile.cookieManager
            cookies.setAcceptCookie(true)
            cookies.setAcceptThirdPartyCookies(view, false)
            inUse = true
            return SignInWebSession(cookies, profile.webStorage::deleteAllData)
        }
    }
}
