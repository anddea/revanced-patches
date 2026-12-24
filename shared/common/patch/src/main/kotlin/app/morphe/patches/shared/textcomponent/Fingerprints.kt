/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.shared.textcomponent

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.morphe.patches.shared.spannableStringBuilderFingerprint
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.point

private val textComponentConstructor = method("textComponentConstructor") {
    name("<init>")
    returns("V")
    params()
    strings("TextComponent")
}

/**
 * Matches the TextComponent render method through its constructor class.
 *
 * The constructor became public in YouTube Music 9.15, so access flags are intentionally omitted.
 */
internal val TextComponentContextFingerprint = method("TextComponentContextFingerprint") {
    inClass(classTarget("textComponentConstructor class") { textComponentConstructor.method.classDef })
    returnsLike("L")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    paramsLike("L")
    accesses { type("Ljava/util/Map;") }
}

internal val spannableStringValueOf = spannableStringBuilderFingerprint.point {
    invokeStatic { owner("Landroid/text/SpannableString;"); name("valueOf"); params(CHAR_SEQUENCE) }
}

internal val textComponentCharSequence = TextComponentContextFingerprint.point {
    invokeStatic { returns(CHAR_SEQUENCE) }
}

internal val textComponentConversionContext = TextComponentContextFingerprint.point {
    field { }
    then { field { type("Ljava/util/Map;") } }
}.previous { field { } }

internal val textComponentSetText = TextComponentContextFingerprint.point {
    opcode(Opcode.INVOKE_VIRTUAL)
    where { methodRef?.let { it.returnType == "V" && it.parameterTypes.firstOrNull() == CHAR_SEQUENCE } == true }
}

// ~ YouTube 19.32.xx and 21.39, YouTube Music 8.x.
internal val textComponentStoredText = TextComponentContextFingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { type(CHAR_SEQUENCE) }
    then { field { type("Ljava/util/BitSet;") } }
}.previous { opcode(Opcode.IPUT_OBJECT) }
