// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.compat

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.widget.Toast

fun Resources.isNightMode() = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
fun Context.showToast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

fun mainThreadHandler() = android.os.Handler(android.os.Looper.getMainLooper())
