// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import java.net.URI

internal const val SIGN_IN_ORIGIN = "https://accounts.google.com"
internal const val PROGRAMMATIC_AUTH_URL = "$SIGN_IN_ORIGIN/o/oauth2/programmatic_auth"

/** Parse authorities strictly: no user info, encoded hosts, alternate ports, or non-HTTPS URLs. */
internal object SignInSecurity {
    private fun parse(url: String): URI? = try {
        URI(url).takeIf { it.scheme == "https" && it.rawUserInfo == null && (it.port == -1 || it.port == 443) }
    } catch (_: IllegalArgumentException) { null } catch (_: java.net.URISyntaxException) { null }

    fun isDocument(url: String): Boolean = parse(url)?.host == "accounts.google.com"

    fun isResource(url: String): Boolean {
        val uri = parse(url) ?: return false
        return when (uri.host) {
            "accounts.google.com", "accounts.gstatic.com", "ssl.gstatic.com", "www.gstatic.com",
            "fonts.gstatic.com", "fonts.googleapis.com", "lh3.googleusercontent.com" -> true
            "www.google.com" -> uri.rawPath.startsWith("/recaptcha/")
            else -> false
        }
    }

    fun isFrame(url: String): Boolean = isDocument(url) ||
        (parse(url)?.let { it.host == "www.google.com" && it.rawPath.startsWith("/recaptcha/") } == true)

    fun completionCookieUrl(url: String): String? {
        if (!isDocument(url)) return null
        val uri = parse(url)!!
        return when {
            uri.rawPath == "/o/oauth2/programmatic_auth" -> PROGRAMMATIC_AUTH_URL
            uri.rawPath == "/signin/continue" -> EMBEDDED_SETUP_URL
            uri.rawPath == "/EmbeddedSetup" && uri.rawFragment == "close" -> EMBEDDED_SETUP_URL
            else -> null
        }
    }

    fun isIdentifier(url: String): Boolean = isDocument(url) && parse(url)!!.let {
        (it.rawPath == "/EmbeddedSetup" && it.rawFragment == "identifier") || it.rawPath.endsWith("/identifier")
    }

    fun acceptsMessage(origin: String, mainFrame: Boolean): Boolean = mainFrame && isDocument(origin)
}
