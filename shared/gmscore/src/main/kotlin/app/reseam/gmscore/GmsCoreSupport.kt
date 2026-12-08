// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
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
import app.reseam.runtime.Export

@Export
fun check(activity: Activity) {
    val gmsCore = gmsCorePackageName()
    showSignInBar(activity)
    // Only someone with GmsCore installed has a choice to make; the rest keep the default, which settings can change.
    if (!isSignInChosen(activity) && canUsePlayServices(activity) && isInstalled(activity, gmsCore)) {
        askSignIn(activity.application)
        return
    }
    if (!usesGmsCore()) {
        askToAllowKeyring(activity)
        updateKeyring(activity)
        return askToSignInAgain(activity)
    }
}

internal fun Activity.openScreen(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        showToast(GmsCoreStrings.gmscoreNoScreenHandler)
    }
}
