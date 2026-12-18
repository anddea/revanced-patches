// SPDX-FileCopyrightText: 2026 anddea

package app.reseam.gmscore.signin

import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class SignInSecurityTest {
    @Test fun hostileAuthoritiesAndSchemesAreRejected() {
        val urls = listOf("http://accounts.google.com/", "https://accounts.google.com.evil.invalid/",
            "https://accounts.google.com@evil.invalid/", "https://evil.invalid@accounts.google.com/",
            "https://accounts.google.com:444/", "https://accounts.google.com./", "https://accounts%2egoogle.com/",
            "https://accounts.google.com\\@evil.invalid/", "data:text/html,hi", "javascript:alert(1)",
            "file:///data/local/tmp/test", "content://accounts.google.com/", "about:blank", "//accounts.google.com/")
        urls.forEach { assertFalse(it, SignInSecurity.isDocument(it)) }
        assertTrue(SignInSecurity.isDocument("https://accounts.google.com:443/EmbeddedSetup?source=android"))
    }

    @Test fun completionRequiresExactGooglePaths() {
        assertEquals(EMBEDDED_SETUP_URL, SignInSecurity.completionCookieUrl("$EMBEDDED_SETUP_URL#close"))
        assertEquals(EMBEDDED_SETUP_URL, SignInSecurity.completionCookieUrl("$SIGN_IN_ORIGIN/signin/continue?x=1"))
        assertEquals(PROGRAMMATIC_AUTH_URL, SignInSecurity.completionCookieUrl("$PROGRAMMATIC_AUTH_URL?x=1"))
        listOf("https://evil.invalid/#close", "$SIGN_IN_ORIGIN/other#close", "$PROGRAMMATIC_AUTH_URL.evil",
            "$PROGRAMMATIC_AUTH_URL/extra", "$SIGN_IN_ORIGIN/signin/continue-evil", "$SIGN_IN_ORIGIN/signin/%63ontinue")
            .forEach { assertNull(it, SignInSecurity.completionCookieUrl(it)) }
    }

    @Test fun nativeMessagesRequireTrustedMainFrame() {
        assertTrue(SignInSecurity.acceptsMessage(SIGN_IN_ORIGIN, true))
        assertFalse(SignInSecurity.acceptsMessage(SIGN_IN_ORIGIN, false))
        assertFalse(SignInSecurity.acceptsMessage("https://evil.invalid", true))
        assertFalse(SignInSecurity.acceptsMessage("http://accounts.google.com", true))
    }

    @Suppress("DEPRECATION")
    @Test fun hostileNavigationAndCallbacksCannotShowOrCompleteLogin() {
        var shown = 0; var completed = 0; var rejected = 0
        val client = SignInWebClient({ shown++ }, { completed++ }, {}, { rejected++ })
        val view = WebView(RuntimeEnvironment.getApplication())
        assertTrue(client.shouldOverrideUrlLoading(view, "https://evil.invalid/#identifier"))
        client.onPageStarted(view, "https://evil.invalid/", null as Bitmap?)
        client.onPageFinished(view, "https://evil.invalid/#identifier")
        client.onPageFinished(view, "https://evil.invalid/#close")
        assertEquals(0, shown); assertEquals(0, completed); assertEquals(2, rejected)
        client.onPageFinished(view, "$EMBEDDED_SETUP_URL#identifier")
        client.onPageFinished(view, "$EMBEDDED_SETUP_URL#close")
        assertEquals(1, shown); assertEquals(1, completed)
        view.destroy()
    }

    @Test fun onlyTrustedCloseHistoryChangesTriggerACookieCheck() {
        var checks = 0
        val client = SignInWebClient({}, { fail() }, { checks++ }, {})
        val view = WebView(RuntimeEnvironment.getApplication())
        client.doUpdateVisitedHistory(view, "https://evil.invalid/#close", false)
        client.doUpdateVisitedHistory(view, "$SIGN_IN_ORIGIN/signin/v2#terms", false)
        assertEquals(0, checks)
        client.doUpdateVisitedHistory(view, "$SIGN_IN_ORIGIN/signin/v2#close", false)
        assertEquals(1, checks)
        view.destroy()
    }

    @Test fun externalSubframesAndResourceSchemesAreBlocked() {
        val client = SignInWebClient({}, {}, {}, {})
        val view = WebView(RuntimeEnvironment.getApplication())
        assertTrue(client.shouldOverrideUrlLoading(view, request("https://evil.invalid/", false)))
        assertFalse(client.shouldOverrideUrlLoading(view, request("https://www.google.com/recaptcha/api2/anchor", false)))
        assertNotNull(client.shouldInterceptRequest(view, request("https://evil.invalid/tracker", false)))
        assertNotNull(client.shouldInterceptRequest(view, request("content://secrets", false)))
        assertNull(client.shouldInterceptRequest(view, request("https://ssl.gstatic.com/accounts/icon.png", false)))
        view.destroy()
    }

    private fun request(url: String, main: Boolean) = object : WebResourceRequest {
        override fun getUrl() = Uri.parse(url)
        override fun isForMainFrame() = main
        override fun isRedirect() = false
        override fun hasGesture() = false
        override fun getMethod() = "GET"
        override fun getRequestHeaders() = emptyMap<String, String>()
    }
}
