// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 anddea
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import app.reseam.gmscore.settings.GmsCoreSettings
import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.gmscore.signin.askToSignInAgain
import app.reseam.runtime.Export
import java.lang.ref.WeakReference

private const val PREFERENCES = "reseam_gmscore"
private const val CHOSEN = "sign_in_chosen"

internal fun signInChoices(knownToKeyring: Boolean, webView: Boolean): List<String> = buildList {
    add(CHOICE_GMSCORE)
    if (knownToKeyring) add(CHOICE_PLAY_SERVICES)
    if (webView) add(CHOICE_WEBVIEW)
}

private var settled = false
private var shown = WeakReference<SignInChoiceActivity>(null)

internal fun isSignInChosen(context: Context) = context.preferences().getBoolean(CHOSEN, false)

/**
 * Keeps the question over the app until it is answered or dismissed. On first launch the app may open
 * its next screen over the question, so the question moves over whichever screen comes to the front.
 */
internal fun askSignIn(app: Application) = app.registerActivityLifecycleCallbacks(
    object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            if (activity is SignInChoiceActivity) return
            if (settled) return app.unregisterActivityLifecycleCallbacks(this)
            shown.get()?.cover()
            activity.startActivity(Intent(activity, SignInChoiceActivity::class.java))
        }

        override fun onActivityCreated(activity: Activity, state: Bundle?) {}

        override fun onActivityStarted(activity: Activity) {}

        override fun onActivityPaused(activity: Activity) {}

        override fun onActivityStopped(activity: Activity) {}

        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}

        override fun onActivityDestroyed(activity: Activity) {}
    },
)

/** Asks once how the app signs in, over the app's own screen. */
@Export
class SignInChoiceActivity : Activity() {
    private var restart = false
    private var covered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shown = WeakReference(this)
        val choices = signInChoices(isKnownToKeyring(), hasWebViewSignIn())
        val labels = choices.map {
            when (it) {
                CHOICE_PLAY_SERVICES -> GmsCoreStrings.googleSignInKeyring
                CHOICE_WEBVIEW -> GmsCoreStrings.googleSignInWebview
                else -> GmsCoreStrings.googleSignInGmscore
            }
        }.toTypedArray()
        themedDialog()
            .setTitle(GmsCoreStrings.googleSignInChoiceTitle(applicationInfo.loadLabel(packageManager).toString()))
            .setSingleChoiceItems(
                labels,
                choices.indexOf(GmsCoreSettings.googleSignIn.value).let { if (it >= 0) it else choices.indexOf(CHOICE_GMSCORE) },
            ) { dialog, index -> choose(choices[index]); dialog.dismiss() }
            .setOnDismissListener {
                if (!covered) settled = true
                finish()
            }
            .show()
    }

    // Settings are saved in the background, and Android finishes those writes before an activity
    // stops, so the restart waits for this one to go.
    override fun onDestroy() {
        super.onDestroy()
        if (restart) restartApp()
    }

    internal fun cover() {
        covered = true
        finish()
    }

    private fun choose(choice: String) {
        val firstChoice = needsProviderChoice(isSignInChosen(this), savedSignInChoice(), isKnownToKeyring(), hasWebViewSignIn())
        GmsCoreSettings.googleSignIn.value = choice
        preferences().edit().putBoolean(CHOSEN, true).apply()
        restart = firstChoice || providerForChoice(this, choice) != currentSignInProvider()
        if (!restart && usesKeyring()) askToSignInAgain(this)
    }
}

private fun Context.preferences() = getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

// As the settings screen restarts the app: native crash reporters hook exit() and kill() in the
// app's process and can block in them.
internal fun Context.restartApp() {
    val launch = checkNotNull(packageManager.getLaunchIntentForPackage(packageName)) { "The app has no launcher activity" }
    startActivity(Intent.makeRestartActivityTask(launch.component))
    ProcessBuilder("/system/bin/sh", "-c", "kill -9 ${Process.myPid()}").start().waitFor()
}
