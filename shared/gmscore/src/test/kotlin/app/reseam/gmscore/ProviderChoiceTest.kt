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

    @Test fun playServicesIsDefaultWhenAvailable() {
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
}
