/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.general.navigation

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.point

/**
 * Tabs of the browse response (singleColumnBrowseResultsRenderer).
 * The tab protos are converted to tab items, that are cached in a field of the class.
 */
internal val BrowseResponseTabsFingerprint = method("BrowseResponseTabsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL or AccessFlags.DECLARED_SYNCHRONIZED)
    returnsLike("L")
    params()
    literals(58173949L)
    calls { name("stream") }
    custom {
        instructions.any { it.opcode == Opcode.IPUT_OBJECT && it.fieldRef?.definingClass == owner } &&
                classDef.interfaces.contains("Landroid/os/Parcelable;")
    }
}

internal val BrowseResponseTabsFingerprintMatch1 = BrowseResponseTabsFingerprint.point {
    literal(58173949L)
    then(within = ANYWHERE) { invoke { name("stream") } }
}

/**
 * Creates a navigation bar item proto with a browse endpoint.
 * Parameters: browse id, label, icon type, icon only.
 */
internal val PivotBarItemProtoFactoryFingerprint = method("PivotBarItemProtoFactoryFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returnsLike("L")
    paramsLike("Ljava/lang/String;", "Ljava/lang/String;", "L", "Z")
    literals(117501096L)
}

/**
 * Navigation bar used before the guide response is loaded.
 * The Subscriptions button is not added if the flag is enabled.
 */
internal val OfflineNavigationBarSubscriptionsFeatureFlagFingerprint =
    method("OfflineNavigationBarSubscriptionsFeatureFlagFingerprint") {
        literals(45780222L)
        strings("FEsubscriptions")
    }

internal val OfflineNavigationBarSubscriptionsFeatureFlagFingerprintMatch0 =
    OfflineNavigationBarSubscriptionsFeatureFlagFingerprint.point { literal(45780222L) }
