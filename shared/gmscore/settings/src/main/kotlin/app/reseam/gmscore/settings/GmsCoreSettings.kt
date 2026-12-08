// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice

object GmsCoreSettings : SettingsGroup(GmsCoreStrings) {
    val googleSignIn by
        choice(
            default = "play_services",
            choices = listOf(
                Choice("play_services", GmsCoreStrings.googleSignInKeyring),
                Choice("gmscore", GmsCoreStrings.googleSignInGmscore),
            ),
            icon = Vector.lucide("key-round"),
        )
}
