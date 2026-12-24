// SPDX-FileCopyrightText: 2026 anddea

package app.reseam.gmscore.signin

import android.accounts.Account
import android.accounts.AccountManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class WebViewAccountsTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val manager get() = AccountManager.get(context)
    private val type = "anddea.youtube.google"

    @Test fun webViewAccountsStaySeparateFromKeyringAccounts() {
        val keyring = Account("keyring@example.invalid", ACCOUNT_TYPE)
        manager.addAccountExplicitly(keyring, "synthetic-keyring", null)
        val local = WebViewAccounts(context, type)
        val added = local.store("webview@example.invalid", "synthetic-local")
        assertArrayEquals(arrayOf(added), local.list())
        assertEquals("synthetic-local", manager.getPassword(added))
        assertEquals("synthetic-keyring", manager.getPassword(keyring))
        assertEquals("NetworkError", local.tokenResult(keyring, "oauth2:scope").getString("Error"))
        assertFalse(local.needsCredentials())
    }

    @Test fun migrationClearedAccountsCanBeReauthenticatedWithoutDeletingThem() {
        val stale = Account("existing@example.invalid", type)
        manager.addAccountExplicitly(stale, null, null)
        val local = WebViewAccounts(context, type)
        assertTrue(local.needsCredentials())
        assertEquals("NetworkError", local.tokenResult(stale, "oauth2:scope").getString("Error"))
        assertArrayEquals(arrayOf(stale), local.list())
        assertEquals(stale, local.store(stale.name, "synthetic-new-token"))
        assertArrayEquals(arrayOf(stale), local.list())
        assertFalse(local.needsCredentials())
        assertEquals("synthetic-new-token", manager.getPassword(stale))
    }
}
