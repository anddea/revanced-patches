/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.shared.textcomponent.copytext

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

internal val TextComponentConstructorFingerprint = method("TextComponentConstructorFingerprint") {
    strings("TextComponent")
    // 20.23+ is public.
    // 20.22 and lower is private.
    custom { AccessFlags.CONSTRUCTOR.isSet(info.accessFlags) }
}

internal val textComponentClass =
    classTarget("TextComponentConstructorFingerprint class") { TextComponentConstructorFingerprint.method.classDef }

internal val TextComponentLookupFingerprint = method("TextComponentLookupFingerprint") {
    inClass(textComponentClass)
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returnsLike("L")
    paramsLike("L")
    strings("…")
}

internal val TextComponentFeatureFlagFingerprint = methods("TextComponentFeatureFlagFingerprint") {
    literals(45675738L)
}

internal val TextComponentFeatureFlagFingerprintMatch0 = TextComponentFeatureFlagFingerprint.points {
    literal(45675738L)
}

internal val LithoSpannableStringCreationFingerprint = methods("LithoSpannableStringCreationFingerprint") {
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/lang/Object;", "L")
    calls { owner("Landroid/text/SpannableString;"); name("<init>"); params("Ljava/lang/CharSequence;"); returns("V") }
    calls {
        owner("Landroid/text/SpannableString;")
        name("getSpans")
        params("I", "I", "Ljava/lang/Class;")
        returns("[Ljava/lang/Object;")
    }
    calls { name("addOnLayoutChangeListener"); params($$"Landroid/view/View$OnLayoutChangeListener;") }
    custom {
        instructions.any {
            (it.opcode == Opcode.NEW_INSTANCE || it.opcode == Opcode.NEW_ARRAY) &&
                it.typeRef == "Landroid/text/SpannableString;"
        }
    }
}

internal val LithoSpannableStringCreationFingerprintMatch1 = LithoSpannableStringCreationFingerprint.single().point {
    newInstance("Landroid/text/SpannableString;")
    then(within = 6) {
        invoke { owner("Landroid/text/SpannableString;"); name("<init>"); params("Ljava/lang/CharSequence;"); returns("V") }
    }
}


/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3075
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

internal val TextComponentDataFingerprint = method("TextComponentDataFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    paramsLike("L", "L")
    strings("text")
    custom { classDef.fields.any { it.fieldType == "Ljava/util/BitSet;" } }
}
