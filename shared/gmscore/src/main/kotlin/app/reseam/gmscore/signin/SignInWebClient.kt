// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

internal class SignInWebClient(
    private val show: () -> Unit,
    private val complete: (String) -> Unit,
    private val checkCompletion: () -> Unit,
    private val reject: () -> Unit,
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
        if (request.isForMainFrame) blockNavigation(request.url.toString()) else !SignInSecurity.isFrame(request.url.toString())

    @Deprecated("Legacy WebView callback")
    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = blockNavigation(url)

    private fun blockNavigation(url: String): Boolean = (!SignInSecurity.isDocument(url)).also { if (it) reject() }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        // Also cover redirects and app-initiated loads, do not rely only on navigation callbacks.
        if (!SignInSecurity.isDocument(url)) { view.stopLoading(); reject() }
    }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
        if (SignInSecurity.isResource(request.url.toString())) null
        else WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(byteArrayOf()))

    @Deprecated("Legacy WebView callback")
    override fun shouldInterceptRequest(view: WebView, url: String): WebResourceResponse? =
        if (SignInSecurity.isResource(url)) null
        else WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(byteArrayOf()))

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
        // Reseam also recognizes #close on redirected Google pages. A fragment change may
        // skip onPageFinished, and history updates can precede the cookie write.
        if (SignInSecurity.isDocument(url) && url.substringAfter('#', "") == "close") checkCompletion()
    }

    override fun onPageFinished(view: WebView, url: String) {
        if (!SignInSecurity.isDocument(url)) return
        if (SignInSecurity.isIdentifier(url)) show()
        SignInSecurity.completionCookieUrl(url)?.let(complete)
    }
}
