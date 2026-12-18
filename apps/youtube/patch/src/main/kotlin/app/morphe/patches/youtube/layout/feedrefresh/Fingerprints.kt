/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3387
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.layout.feedrefresh

import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.points

internal val FeedExpirationFingerprint = method("FeedExpirationFingerprint") {
    returns("V")
    strings("FEmemberships_and_purchases", "FEmembership_detail")
}

/**
 * Stores when the loaded feed expires (the first field) and when the feed refresh is scheduled
 * (the second field), both in milliseconds.
 */
internal val feedExpirationStores = FeedExpirationFingerprint.points {
    opcode(Opcode.IPUT_WIDE)
    field { owner(FeedExpirationFingerprint.owner); type("J") }
}
