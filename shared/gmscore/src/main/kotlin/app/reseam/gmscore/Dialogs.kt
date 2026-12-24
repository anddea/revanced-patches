// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GmsCoreDialogs")

package app.reseam.gmscore

import android.app.Activity
import android.graphics.Color
import android.view.WindowManager
import android.app.AlertDialog
import android.content.Context
import app.reseam.gmscore.compat.isNightMode
import app.reseam.runtime.Export

@Export
internal fun Context.themedDialog(): AlertDialog.Builder =
    AlertDialog.Builder(
        this,
        if (resources.isNightMode()) android.R.style.Theme_DeviceDefault_Dialog_Alert
        else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert,
    )

/** Lets the app's own screen show behind the system bars of a translucent activity, which Android otherwise paints black. */
@Suppress("DEPRECATION")
internal fun Activity.clearSystemBars() {
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    window.statusBarColor = Color.TRANSPARENT
    window.navigationBarColor = Color.TRANSPARENT
}
