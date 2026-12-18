// SPDX-FileCopyrightText: 2026 anddea

package app.reseam.gmscore.signin

import android.webkit.CookieManager
import android.webkit.RoboCookieManager
import android.webkit.ValueCallback
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class SignInWebSessionTest {
    private class Storage {
        var clears = 0
        fun deleteAllData() { clears++ }
    }

    private class Cookies : RoboCookieManager() {
        var pending: ValueCallback<Boolean>? = null
        var flushes = 0
        var removes = 0
        override fun removeAllCookies(callback: ValueCallback<Boolean>?) { removes++; pending = callback }
        override fun flush() { flushes++ }
        fun complete() { super.removeAllCookies(null); pending!!.onReceiveValue(true); pending = null }
    }

    @Test fun termsCompletionRequiresANonemptyTokenAndChecksBothCookiePaths() {
        val cookies = Cookies()
        val session = SignInWebSession(cookies) {}
        cookies.setCookie(EMBEDDED_SETUP_URL, "other_oauth_token=ignore; Path=/")
        assertNull(session.completionToken(EMBEDDED_SETUP_URL))
        cookies.setCookie(PROGRAMMATIC_AUTH_URL, "oauth_token=synthetic==; Secure; Path=/o/oauth2/")
        assertEquals("synthetic==", session.completionToken(EMBEDDED_SETUP_URL))
    }

    @Test fun cleanupWaitsForCookieRemovalAndFlushAndLeavesDefaultProfileAlone() {
        val defaultCookies = CookieManager.getInstance()
        defaultCookies.setCookie("https://unrelated.invalid", "session=keep; Path=/")
        val cookies = Cookies(); val storage = Storage()
        cookies.setCookie(EMBEDDED_SETUP_URL, "oauth_token=synthetic; Secure; Path=/")
        val session = SignInWebSession(cookies, storage::deleteAllData)
        var done = 0
        session.clear { done++ }; session.clear { done++ }
        assertEquals(0, done); assertEquals(1, cookies.removes)
        cookies.complete()
        assertEquals(2, done); assertEquals(1, cookies.flushes); assertEquals(1, storage.clears)
        assertNull(cookies.getCookie(EMBEDDED_SETUP_URL))
        assertTrue(defaultCookies.getCookie("https://unrelated.invalid").contains("session=keep"))
        session.clear { done++ }
        assertEquals(3, done); assertEquals(1, cookies.removes)
    }

    @Test fun canceledPreparationNeverLoadsPageAfterCookieCallback() {
        val cookies = Cookies(); val session = SignInWebSession(cookies, Storage()::deleteAllData)
        var loads = 0
        session.prepare { loads++ }
        val ready = cookies.pending!!
        session.clear()
        ready.onReceiveValue(true)
        assertEquals(0, loads)
        cookies.complete()
    }

    @Test fun activityFinishAndDestructionClearSessionIdempotently() {
        val controller = Robolectric.buildActivity(SignInActivity::class.java)
        val activity = controller.get()
        val cookies = Cookies(); val session = SignInWebSession(cookies, Storage()::deleteAllData)
        SignInActivity::class.java.getDeclaredField("session").apply { isAccessible = true }.set(activity, session)
        activity.finish()
        assertEquals(1, cookies.removes)
        cookies.complete()
        controller.destroy()
        assertEquals(1, cookies.removes)
        assertEquals(1, cookies.flushes)
    }

    @Test fun destructionWithoutFinishStillClearsCookies() {
        val controller = Robolectric.buildActivity(SignInActivity::class.java)
        val cookies = Cookies(); val session = SignInWebSession(cookies, Storage()::deleteAllData)
        SignInActivity::class.java.getDeclaredField("session").apply { isAccessible = true }.set(controller.get(), session)
        controller.destroy()
        assertEquals(1, cookies.removes)
        cookies.complete()
        assertEquals(1, cookies.flushes)
    }

    @Test fun successAlsoWaitsForCookieCleanup() {
        val controller = Robolectric.buildActivity(SignInActivity::class.java)
        val cookies = Cookies(); val session = SignInWebSession(cookies, Storage()::deleteAllData)
        val activity = controller.get()
        SignInActivity::class.java.getDeclaredField("session").apply { isAccessible = true }.set(activity, session)
        SignInActivity::class.java.getDeclaredMethod("succeed", String::class.java, String::class.java)
            .apply { isAccessible = true }.invoke(activity, "synthetic@example.invalid", "synthetic.google")
        assertEquals(1, cookies.removes)
        assertFalse(activity.isFinishing)
        cookies.complete()
        assertTrue(activity.isFinishing)
        controller.destroy()
    }

    @Test fun lateAuthenticationCannotStoreCredentialsAfterCancellation() {
        val controller = Robolectric.buildActivity(SignInActivity::class.java)
        val activity = controller.get()
        activity.finish()
        // Storing would invoke the unpatched native accountType(), so this also detects a late save.
        SignInActivity::class.java.getDeclaredMethod("saveAuthenticatedAccount", Credentials::class.java)
            .apply { isAccessible = true }.invoke(activity, Credentials("synthetic@example.invalid", "synthetic-token"))
        controller.destroy()
    }

}
