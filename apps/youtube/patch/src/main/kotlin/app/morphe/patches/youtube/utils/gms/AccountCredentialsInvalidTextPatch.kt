package app.morphe.patches.youtube.utils.gms

import app.morphe.extension.youtube.patches.utils.bindings.AccountCredentialsInvalidTextPatch
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.reseam.patch.patch

val accountCredentialsInvalidTextPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
    )

    execute {
        // If the user recently changed their account password,
        // the app can show "You're offline. Check your internet connection."
        // even when the internet is available.  For this situation
        // YouTube + MicroG shows an offline error message.
        //
        // Change the error text to inform the user to uninstall and reinstall MicroG.
        // The user can also fix this by deleting the MicroG account but
        // MicroG accounts look almost identical to Google device accounts
        // and it's more foolproof to instead uninstall/reinstall.
        val controllers = SpecificNetworkErrorViewControllerFingerprint.all
        check(controllers.size == 2) { "Expected 2 network error view controllers, found ${controllers.size}" }
        SpecificNetworkErrorViewControllerFingerprintMatch2.forEach {
            overrideResult { AccountCredentialsInvalidTextPatch.getOfflineNetworkErrorString(it) }
        }
    }
}
