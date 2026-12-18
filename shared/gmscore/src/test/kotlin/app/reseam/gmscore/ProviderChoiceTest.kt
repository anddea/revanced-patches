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
        assertFalse(servesGmsCore(context, CHOICE_PLAY_SERVICES, true))
    }

    @Test fun explicitGmsCoreChoiceWinsOnGooglePhones() {
        installPlayServices(true)
        assertTrue(servesGmsCore(context, CHOICE_GMSCORE, true))
    }

    @Test fun missingPlayServicesFallsBackToGmsCore() {
        assertTrue(servesGmsCore(context, CHOICE_PLAY_SERVICES, true))
    }

    @Test fun disabledPlayServicesFallsBackToGmsCore() {
        installPlayServices(false)
        assertTrue(servesGmsCore(context, CHOICE_PLAY_SERVICES, true))
    }

    @Test fun unknownPackageFallsBackToGmsCore() {
        installPlayServices(true)
        assertTrue(servesGmsCore(context, CHOICE_PLAY_SERVICES, false))
    }

    @Test fun webViewWorksForCustomAndKeyringPackages() {
        installPlayServices(true)
        assertFalse(servesGmsCore(context, CHOICE_WEBVIEW, false))
        assertFalse(servesGmsCore(context, CHOICE_WEBVIEW, true))
        assertEquals(SignInProvider.WEBVIEW, resolveSignInProvider(CHOICE_WEBVIEW, true, false))
        assertEquals(SignInProvider.WEBVIEW, resolveSignInProvider(CHOICE_WEBVIEW, true, true))
    }

    @Test fun webViewStillFallsBackWithoutPlayServices() {
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_WEBVIEW, false, false))
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_WEBVIEW, false, true))
    }

    @Test fun keyringAndWebViewAreDistinctRestartTargets() {
        assertNotEquals(resolveSignInProvider(CHOICE_WEBVIEW, true, true),
            resolveSignInProvider(CHOICE_PLAY_SERVICES, true, true))
        assertEquals(SignInProvider.KEYRING, resolveSignInProvider(CHOICE_PLAY_SERVICES, true, true))
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider("invalid", true, true))
    }

    @Test fun explicitGmsCoreChoiceAlwaysWins() {
        for (playServices in listOf(false, true)) for (known in listOf(false, true)) {
            assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_GMSCORE, playServices, known))
        }
    }

    @Test fun invalidSavedKeyringChoiceOffersWebViewForCustomPackage() {
        assertTrue(needsProviderChoice(true, CHOICE_PLAY_SERVICES, false))
        assertTrue(needsProviderChoice(false, CHOICE_GMSCORE, false))
        assertFalse(needsProviderChoice(true, CHOICE_WEBVIEW, false))
        assertFalse(needsProviderChoice(true, CHOICE_GMSCORE, false))
        assertFalse(needsProviderChoice(true, CHOICE_PLAY_SERVICES, true))
        // Migration detection uses the stored choice; explicit GmsCore must not loop the chooser.
        assertFalse(needsProviderChoice(true, CHOICE_GMSCORE, false))
    }

    @Test fun startupChooserListsGmsCoreFirstForKeyringPackages() {
        assertEquals(listOf(CHOICE_GMSCORE, CHOICE_PLAY_SERVICES, CHOICE_WEBVIEW), signInChoices(true))
    }

    @Test fun startupChooserOmitsKeyringForCustomPackages() {
        assertEquals(listOf(CHOICE_GMSCORE, CHOICE_WEBVIEW), signInChoices(false))
    }

    @Test fun freshKeyringPackageCanChooseBeforeGmsCoreIsRequired() {
        assertTrue(needsProviderChoice(false, CHOICE_GMSCORE, true))
        assertEquals(SignInProvider.GMSCORE, resolveSignInProvider(CHOICE_GMSCORE, true, true))
    }
}
