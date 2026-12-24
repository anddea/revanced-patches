/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2029
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.hide.settingsmenu

import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method

private const val SETTINGS_HEADERS_FRAGMENT_CLASS =
    "Lcom/google/android/apps/youtube/music/settings/fragment/SettingsHeadersFragment;"

/**
 * YT Music top-level Settings fragment. The return hook preserves the fragment receiver even
 * when onCreatePreferences reuses its register for the peer object.
 */
internal val SettingsHeadersOnCreatePreferencesFingerprint = method("SettingsHeadersOnCreatePreferencesFingerprint") {
    inClass(klass(SETTINGS_HEADERS_FRAGMENT_CLASS))
    name("onCreatePreferences")
    returns("V")
    params("Landroid/os/Bundle;", "Ljava/lang/String;")
    opcode(Opcode.IGET_OBJECT)
    accesses { type(SETTINGS_HEADERS_FRAGMENT_CLASS) }
}
