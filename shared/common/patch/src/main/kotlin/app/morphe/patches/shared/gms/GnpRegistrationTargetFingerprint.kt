/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.gms

import app.reseam.patch.methods

internal val GnpRegistrationTargetFingerprint = methods("GnpRegistrationTargetFingerprint") {
    calls { owner("Landroid/content/Context;"); name("getPackageName"); params(); returns("Ljava/lang/String;") }
    strings("Failed to get android ID.", "Exception reading GServices key.")
}
