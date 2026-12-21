// SPDX-FileCopyrightText: 2026 anddea

package app.reseam.gmscore

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class ProviderChoiceTest {
    private val context get() = RuntimeEnvironment.getApplication()

    private fun installPlayServices(enabled: Boolean) {
        shadowOf(context.packageManager).installPackage(PackageInfo().apply {
            packageName = PLAY_SERVICES
            applicationInfo = ApplicationInfo().apply {
                packageName = PLAY_SERVICES
                this.enabled = enabled
            }
        })
    }

    @Test fun explicitKeyringUsesPlayServicesWhenAvailable() {
        installPlayServices(true)
        assertFalse(servesGmsCore(context, CHOICE_PLAY_SERVICES, true, webView = true))
    }

    @Test fun explicitGmsCoreChoiceWinsOnGooglePhones() {
        installPlayServices(true)
        assertTrue(servesGmsCore(context, CHOICE_GMSCORE, true, webView = true))
    }

    @Test fun missingPlayServicesFallsBackToGmsCore() {
        assertTrue(servesGmsCore(context, CHOICE_PLAY_SERVICES, true, webView = true))
    }

    @Test fun disabledPlayServicesFallsBackToGmsCore() {
        installPlayServices(false)
        assertTrue(servesGmsCore(context, CHOICE_PLAY_SERVICES, true, webView = true))
    }

    @Test fun unknownPackageFallsBackToGmsCore() {
        installPlayServices(true)
        assertTrue(servesGmsCore(context, CHOICE_PLAY_SERVICES, false, webView = true))
    }

    @Test fun webViewWorksForCustomAndKeyringPackages() {
        installPlayServices(true)
        assertFalse(servesGmsCore(context, CHOICE_WEBVIEW, false, webView = true))
        assertFalse(servesGmsCore(context, CHOICE_WEBVIEW, true, webView = true))
        assertEquals(SignInProvider.WEBVIEW, resolveSignInProvider(CHOICE_WEBVIEW, true, false, webView = true))
        assertEquals(SignInProvider.WEBVIEW, resolveSignInProvider(CHOICE_WEBVIEW, true, true, webView = true))
    }

    @Test fun webViewStillFallsBackWithoutPlayServices() {
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_WEBVIEW, false, false, webView = true))
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_WEBVIEW, false, true, webView = true))
    }

    @Test fun keyringAndWebViewAreDistinctRestartTargets() {
        assertNotEquals(resolveSignInProvider(CHOICE_WEBVIEW, true, true, webView = true),
            resolveSignInProvider(CHOICE_PLAY_SERVICES, true, true, webView = true))
        assertEquals(SignInProvider.KEYRING, resolveSignInProvider(CHOICE_PLAY_SERVICES, true, true, webView = true))
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider("invalid", true, true, webView = true))
    }

    @Test fun explicitGmsCoreChoiceAlwaysWins() {
        for (playServices in listOf(false, true)) for (known in listOf(false, true)) {
            assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_GMSCORE, playServices, known, webView = true))
        }
    }

    @Test fun invalidSavedKeyringChoiceOffersWebViewForCustomPackage() {
        assertTrue(needsProviderChoice(true, CHOICE_PLAY_SERVICES, false, webView = true))
        assertTrue(needsProviderChoice(false, CHOICE_GMSCORE, false, webView = true))
        assertFalse(needsProviderChoice(true, CHOICE_WEBVIEW, false, webView = true))
        assertFalse(needsProviderChoice(true, CHOICE_GMSCORE, false, webView = true))
        assertFalse(needsProviderChoice(true, CHOICE_PLAY_SERVICES, true, webView = true))
        // Migration detection uses the stored choice; explicit GmsCore must not loop the chooser.
        assertFalse(needsProviderChoice(true, CHOICE_GMSCORE, false, webView = true))
    }

    @Test fun startupChooserListsGmsCoreFirstForKeyringPackages() {
        assertEquals(listOf(CHOICE_GMSCORE, CHOICE_PLAY_SERVICES, CHOICE_WEBVIEW), signInChoices(true, webView = true))
    }

    @Test fun startupChooserOmitsKeyringForCustomPackages() {
        assertEquals(listOf(CHOICE_GMSCORE, CHOICE_WEBVIEW), signInChoices(false, webView = true))
    }

    @Test fun freshKeyringPackageCanChooseBeforeGmsCoreIsRequired() {
        assertTrue(needsProviderChoice(false, CHOICE_GMSCORE, true, webView = true))
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_GMSCORE, true, true, webView = true))
    }

    @Test fun disabledWebViewCannotBeRestoredBySavedChoice() {
        for (keyring in listOf(false, true)) {
            assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_WEBVIEW, true, keyring, false))
            assertEquals(keyring, needsProviderChoice(true, CHOICE_WEBVIEW, keyring, false))
            assertEquals(keyring, needsProviderChoice(false, CHOICE_GMSCORE, keyring, false))
        }
        assertEquals(listOf(CHOICE_GMSCORE), signInChoices(false, false))
        assertEquals(listOf(CHOICE_GMSCORE, CHOICE_PLAY_SERVICES), signInChoices(true, false))
    }
}
