/*
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.youtube.layout.theme

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.youtube.utils.resourceid.newContentCount
import app.morphe.patches.youtube.utils.resourceid.newContentDot
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

/**
 * Matches the Elements text-style converter that turns server colors into foreground spans.
 * Elements colors bypass Android resources, so the theme patch hooks the converted color here.
 */
internal val ElementsTextColorFingerprint = method("ElementsTextColorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Ljava/lang/CharSequence;")
    strings("TextComponentSpec: No converter for extension.")
    calls { owner("Landroid/text/style/ForegroundColorSpan;"); name("<init>"); params("I"); returns("V") }
    // 21.39 dropped one parameter (15 -> 14) from this method.
    custom { parameterTypes.size >= 14 && parameterTypes.getOrNull(1) == "Landroid/content/Context;" }
}

internal val ElementsTextColorFingerprintMatch0 = ElementsTextColorFingerprint.point {
    invoke { owner("Landroid/text/style/ForegroundColorSpan;"); name("<init>"); params("I"); returns("V") }
}

/**
 * The pivot bar creates the view stub of the new content dot, and of the count next to it. The
 * count is matched as well because the effects picker uses the same dot id.
 */
internal val PivotBarNewContentDotFingerprint = methods("PivotBarNewContentDotFingerprint") {
    literals(newContentDot, newContentCount)
    calls { name("findViewById") }
    opcode(Opcode.CHECK_CAST)
    custom { indexOfFirstLiteral(newContentDot)!! < indexOfFirstLiteral(newContentCount)!! }
}

/**
 * The top bar creates the view stub of the new content count of the notification button, and of
 * the dot next to it. The count comes first, which is the other way around than the pivot bar,
 * and that is what keeps both fingerprints from matching the same method.
 */
internal val TopBarNewContentCountFingerprint = method("TopBarNewContentCountFingerprint") {
    literals(newContentCount, newContentDot)
    calls { name("findViewById") }
    opcode(Opcode.CHECK_CAST)
    custom { indexOfFirstLiteral(newContentCount)!! < indexOfFirstLiteral(newContentDot)!! }
}

internal val TopBarNewContentCountFingerprintMatch2 = TopBarNewContentCountFingerprint.point {
    literal(newContentCount)
    then { invoke { name("findViewById") } }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
}

internal val TopBarNewContentCountFingerprintMatch5 = TopBarNewContentCountFingerprint.point {
    literal(newContentCount)
    then { invoke { name("findViewById") } }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
    then(within = 31) { literal(newContentDot) }
    then { invoke { name("findViewById") } }
    then(within = 4) { opcode(Opcode.CHECK_CAST) }
}
