/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-21.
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

package app.morphe.patches.shared.litho

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

internal val componentContextParserFingerprint = method("componentContextParserFingerprint") {
    strings("Number of bits must be positive")
}

val componentContextSubParserFingerprint2 = method("componentContextSubParserFingerprint2") {
    returnsLike("L")
    stringsStartingWith("Number of bits must be positive")
}

internal val ConversionContextFingerprintToString = method("ConversionContextFingerprintToString") {
    params()
    strings(
        "ConversionContext{", // Partial string match.
        ", widthConstraint=",
        ", heightConstraint=",
        ", templateLoggerFactory=",
        ", rootDisposableContainer=",
        ", identifierProperty="
    )
    name("toString")
}

internal const val BUFFER_UPD_FEATURE_FLAG = 45419603L

internal val bufferUpbFeatureFlagFingerprint = methods("bufferUpbFeatureFlagFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L")
    literals(BUFFER_UPD_FEATURE_FLAG)
}

internal val byteBufferFingerprint = method("byteBufferFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("I", "Ljava/nio/ByteBuffer;")
    opcodeSequence(
        null,
        Opcode.IF_EQZ,
        Opcode.IPUT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.SUB_INT_2ADDR,
        Opcode.IPUT,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IPUT,
        Opcode.RETURN_VOID,
        Opcode.CONST_4,
        Opcode.IPUT,
        Opcode.IPUT,
        Opcode.GOTO
    )
    // Check method count and field count to support both YouTube and YouTube Music
    custom { classDef.methods.size > 6 && classDef.fields.size > 4 }
}

internal val emptyComponentFingerprint2 = method("emptyComponentFingerprint2") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.CONSTRUCTOR)
    params()
    stringsStartingWith("EmptyComponent")
    custom { classDef.methods.count { it.isStatic } == 1 }
}

internal val componentContextParserFingerprint2 = method("componentContextParserFingerprint2") {
    stringsStartingWith("Number of bits must be positive")
}

internal val componentContextParserFingerprint2StringMatch0 = componentContextParserFingerprint2.point {
    opcode(Opcode.CONST_STRING, Opcode.CONST_STRING_JUMBO)
    stringContains("Number of bits must be positive")
}

internal val componentContextParserLegacyFingerprint = methods("componentContextParserLegacyFingerprint") {
    returnsLike("L")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    opcodeSequence(
        Opcode.INVOKE_INTERFACE,
        Opcode.INVOKE_STATIC_RANGE,
        Opcode.MOVE_RESULT_OBJECT,
        Opcode.IGET_OBJECT,
    )
    stringsStartingWith("Error while converting")
    custom {
        instructions.any {
            it.opcode == Opcode.CONST_STRING && it.stringValue?.startsWith("Error while converting") == true
        }
    }
}

internal val componentCreateLegacyFingerprint = method("componentCreateLegacyFingerprint") {
    stringsStartingWith("Element missing correct type extension")
    stringsStartingWith("Element missing type")
}

internal const val PATH_UPD_FEATURE_FLAG = 45631264L

internal val pathUpbFeatureFlagFingerprint = methods("pathUpbFeatureFlagFingerprint") {
    returns("Z")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    literals(PATH_UPD_FEATURE_FLAG)
}

//

internal val AccessibilityIdFingerprint = method("AccessibilityIdFingerprint") {
    calls { params(); returns("Ljava/lang/String;") }
    strings("primary_image")
}

internal val AccessibilityIdFingerprintMatch0 = AccessibilityIdFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { params(); returns("Ljava/lang/String;") }
    then(within = 6) { string("primary_image") }
}.previous { invoke(Opcode.INVOKE_INTERFACE) { params(); returns("Ljava/lang/String;") } }

internal val ComponentCreateFingerprint = method("ComponentCreateFingerprint") {
    strings("Element missing correct type extension", "Element missing type")
}

internal val ProtobufBufferReferenceFingerprint = method("ProtobufBufferReferenceFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("[B")
    calls { owner("Lcom/google/android/libraries/elements/adl/UpbMessage;"); name("jniDecode") }
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == owner && field.fieldType == "Lcom/google/android/libraries/elements/adl/UpbMessage;"
            } == true
        }
    }
}

internal val ProtobufBufferReferenceFingerprintMatch1 = ProtobufBufferReferenceFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field {
        owner(ProtobufBufferReferenceFingerprint.owner)
        type("Lcom/google/android/libraries/elements/adl/UpbMessage;")
    }
    then(within = ANYWHERE) {
        invoke { owner("Lcom/google/android/libraries/elements/adl/UpbMessage;"); name("jniDecode") }
    }
}

internal val ProtobufBufferEncodeFingerprint = method("ProtobufBufferEncodeFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("[B")
    params()
    calls { owner("Lcom/google/android/libraries/elements/adl/UpbMessage;"); name("jniEncode") }
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == owner && field.fieldType == "Lcom/google/android/libraries/elements/adl/UpbMessage;"
            } == true
        }
    }
}

internal val ProtobufBufferReferenceLegacyFingerprint = methods("ProtobufBufferReferenceLegacyFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I", "Ljava/nio/ByteBuffer;")
    opcodeSequence(
        Opcode.IPUT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.SUB_INT_2ADDR,
    )
    custom {
        classDef.fields.any { field ->
            field.fieldType != "Ljava/nio/ByteBuffer;" &&
            field.fieldType.startsWith("L") &&
            !field.fieldType.startsWith("Ljava/") &&
            !field.fieldType.startsWith("Landroid/")
        }
    }
}

/**
 * YouTube 21.39 and YouTube Music 9.40 dropped the extra object field that
 * [ProtobufBufferReferenceLegacyFingerprint] relies on, so identify the class by its own ByteBuffer field.
 * Only used when that fingerprint does not match: on older versions this looser shape also matches other classes.
 */
internal val ProtobufBufferReferenceLegacyByteBufferFingerprint = methods("ProtobufBufferReferenceLegacyByteBufferFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I", "Ljava/nio/ByteBuffer;")
    opcodeSequence(
        Opcode.IPUT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.SUB_INT_2ADDR,
    )
    custom { classDef.fields.any { field -> field.fieldType == "Ljava/nio/ByteBuffer;" } }
}

/**
 * YouTube 21.51 widens the ByteBuffer field to Object and inserts `move-object; check-cast ByteBuffer`
 * between `iput` and `ByteBuffer.getInt(int)`. Only used when the stricter ByteBuffer-field shapes do not match.
 */
internal val ProtobufBufferReferenceLegacyCastByteBufferFingerprint = method("ProtobufBufferReferenceLegacyCastByteBufferFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params("I", "Ljava/nio/ByteBuffer;")
    custom {
        instructions.windowed(6).any {
            it[0].opcode == Opcode.IPUT &&
                it[1].opcode == Opcode.MOVE_OBJECT &&
                it[2].opcode == Opcode.CHECK_CAST &&
                it[2].typeRef == "Ljava/nio/ByteBuffer;" &&
                it[3].opcode == Opcode.INVOKE_VIRTUAL &&
                it[4].opcode == Opcode.MOVE_RESULT &&
                it[5].opcode == Opcode.SUB_INT_2ADDR
        }
    }
}

internal val EmptyComponentFingerprint = method("EmptyComponentFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.CONSTRUCTOR)
    params()
    strings("EmptyComponent")
    custom { classDef.methods.count { it.isStatic } == 1 }
}

internal val LithoThreadExecutorFingerprint = method("LithoThreadExecutorFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    params("I", "I", "I")
    calls(
        MethodRef(
            "Ljava/util/concurrent/ThreadPoolExecutor;",
            "<init>",
            "(IIJLjava/util/concurrent/TimeUnit;Ljava/util/concurrent/BlockingQueue;Ljava/util/concurrent/ThreadFactory;)V",
        )
    )
    literals(1L) // 1L = default thread timeout.
    custom { classDef.superclass == "Ljava/util/concurrent/ThreadPoolExecutor;" }
}

internal val LithoComponentNameUpbFeatureFlagFingerprint = method("LithoComponentNameUpbFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(45631264L)
}

internal val LithoConverterBufferUpbFeatureFlagFingerprint = methods("LithoConverterBufferUpbFeatureFlagFingerprint") {
    returnsLike("L")
    literals(45419603L)
}
