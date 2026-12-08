// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInstaller
import android.content.res.Configuration
import android.os.Build
import app.reseam.gmscore.compat.Logger
import app.reseam.runtime.Export
import java.io.IOException
import kotlin.concurrent.thread

private const val EXTRA_VERSION = "version"
private const val DECLINED = "declined_version"
private const val NEEDS_PROMPT = "needs_prompt_version"

private var offered = false

/** Replaces an installed Reseam Keyring older than the one this app ships: unseen where Android allows that, else by asking once. */
internal fun updateKeyring(main: Activity) {
    if (offered) return
    offered = true
    thread {
        if (main.keyringStatus() != KeyringStatus.OUTDATED || isSignedOut(main)) return@thread
        val version = main.shippedKeyringVersion()
        val answers = main.updateAnswers()
        when {
            main.updatesUnasked() && answers.getInt(NEEDS_PROMPT, 0) != version -> main.runOnUiThread { updateOnceHidden(main, version) }
            answers.getInt(DECLINED, 0) != version -> main.runOnUiThread {
                if (!main.isDestroyed) main.startActivity(Intent(main, SignInSetupActivity::class.java).putExtra(EXTRA_UPDATE, true))
            }
        }
    }
}

internal fun Context.declineKeyringUpdate() = updateAnswers().edit().putInt(DECLINED, shippedKeyringVersion()).apply()

private fun Context.updateAnswers(): SharedPreferences = getSharedPreferences("reseam_keyring_update", Context.MODE_PRIVATE)

/** Android lets only the app that installed another one update it without asking. */
private fun Context.updatesUnasked(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        managerInstall() == null &&
        packageManager.canRequestPackageInstalls() &&
        packageManager.getInstallSourceInfo(KEYRING_PACKAGE).installingPackageName == packageName

// An update stops Reseam Keyring for a moment, so it waits until nobody looks at the app.
private fun updateOnceHidden(main: Activity, version: Int) {
    val app = main.application
    app.registerComponentCallbacks(
        object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                if (level < ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) return
                app.unregisterComponentCallbacks(this)
                thread {
                    try {
                        app.installKeyring(app.installStatus(Intent(app, KeyringUpdateReceiver::class.java).putExtra(EXTRA_VERSION, version)), unasked = true)
                    } catch (exception: IOException) {
                        Logger.warn(exception) { "Could not update Reseam Keyring" }
                    }
                }
            }

            override fun onConfigurationChanged(configuration: Configuration) = Unit

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() = Unit
        },
    )
}

/** Hears how an unseen update went. One Android wants to ask about is dropped, and offered the next time the app opens. */
@Export
class KeyringUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE) == PackageInstaller.STATUS_SUCCESS) return
        context.updateAnswers().edit().putInt(NEEDS_PROMPT, intent.getIntExtra(EXTRA_VERSION, 0)).apply()
        context.abandonKeyringInstall()
    }
}
