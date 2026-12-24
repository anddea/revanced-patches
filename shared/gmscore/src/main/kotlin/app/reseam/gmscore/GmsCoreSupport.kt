// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GmsCoreSupport")

package app.reseam.gmscore

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import app.reseam.gmscore.compat.showToast
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.gmscore.signin.askToAllowKeyring
import app.reseam.gmscore.signin.askToSignInAgain
import app.reseam.gmscore.signin.showSignInBar
import app.reseam.gmscore.signin.updateKeyring
import app.reseam.gmscore.signin.askForWebViewCredentials
import app.reseam.runtime.Export

@Export
fun check(activity: Activity): Boolean {
    showSignInBar(activity)
    // Offer alternatives on a fresh install before enforcing the selected GmsCore requirement.
    if (needsProviderChoice(isSignInChosen(activity), savedSignInChoice(), isKnownToKeyring(), hasWebViewSignIn()) && canUsePlayServices(activity)) {
        askSignIn(activity.application)
        return true
    }
    if (usesKeyring()) {
        askToAllowKeyring(activity)
        updateKeyring(activity)
        askToSignInAgain(activity)
    } else if (usesWebView()) {
        askForWebViewCredentials(activity)
    }
    return false
}

internal fun Activity.openScreen(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        showToast(GmsCoreStrings.gmscoreNoScreenHandler)
    }
}
