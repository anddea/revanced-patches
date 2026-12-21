// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.reseam.runtime.Export

private const val FIREBASE_RECEIVER = "com.google.firebase.iid.FirebaseInstanceIdReceiver"

/** Hands GmsCore's push messages to the app's own receiver, which only takes them from Play services or the app itself. */
@Export
class GmsCorePushReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.sendBroadcast(Intent(intent).setAction("com.google.android.c2dm.intent.RECEIVE").setClassName(context, FIREBASE_RECEIVER))
    }
}
