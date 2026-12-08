// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import app.reseam.gmscore.compat.mainThreadHandler

private const val START_TIMEOUT_MILLIS = 3_000L

private var checked = false

/** Whether Reseam Keyring last failed to start. */
internal var keyringBlocked = false
    private set

/**
 * Binds Reseam Keyring, which starts it, and runs [onStarted] once it answers. Phones such as Xiaomi's keep
 * an app from being started by others until the user allows it.
 */
internal class KeyringStart(context: Context, private val onStarted: () -> Unit) : ServiceConnection {
    private val app = context.applicationContext
    private val handler = mainThreadHandler()
    private var bound = true

    init {
        app.bindService(keyringService(), this, Context.BIND_AUTO_CREATE)
    }

    /** Runs [onBlocked] instead when there is no answer in time. */
    fun orBlocked(onBlocked: () -> Unit): KeyringStart = apply {
        handler.postDelayed({
            stop()
            keyringBlocked = true
            onBlocked()
        }, START_TIMEOUT_MILLIS)
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        if (bound) app.unbindService(this)
        bound = false
    }

    override fun onServiceConnected(name: ComponentName, service: IBinder) {
        keyringBlocked = false
        if (bound) onStarted()
        stop()
    }

    override fun onServiceDisconnected(name: ComponentName) = Unit
}

/** Asks once a run, as a signed-in app loads nothing while Reseam Keyring can't start. */
internal fun askToAllowKeyring(activity: Activity) {
    if (checked || GoogleAccounts(activity).signedIn().isEmpty()) return
    checked = true
    KeyringStart(activity) {}.orBlocked {
        if (!activity.isDestroyed) activity.startActivity(Intent(activity, KeyringBlockedActivity::class.java))
    }
}
