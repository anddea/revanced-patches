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

package app.morphe.patches.music.general.redirection

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.PointMatch
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.types.MethodRef

private fun MethodRef.takesCommandMap() =
    parameterTypes.size == 3 &&
            parameterTypes[0].startsWith("L") &&
            parameterTypes[1].startsWith("L") &&
            parameterTypes[2] == "Ljava/util/Map;"

private fun MethodRef.takesOneObject() =
    parameterTypes.size == 1 && parameterTypes[0].startsWith("L")

private val NotificationLikeButtonControllerFingerprint = method("NotificationLikeButtonControllerFingerprint") {
    name("<clinit>")
    returns("V")
    params()
    stringsContaining("NotificationLikeButtonController")
    custom {
        instructions.any {
            it.stringValue == "com/google/android/apps/youtube/music/player/notification/NotificationLikeButtonController" || // 7.29
                    it.stringValue == "com/google/android/apps/youtube/music/player/notification/DefaultNotificationLikeButtonController" // 8.x+
        }
    }
}

/**
 * String is a substring so both `NotificationLikeButtonController` (pre-8.x)
 * and `DefaultNotificationLikeButtonController` (8.x+) match.
 */
internal val NotificationLikeButtonOnClickListenerFingerprint = method("NotificationLikeButtonOnClickListenerFingerprint") {
    inClass(
        classTarget("NotificationLikeButtonControllerFingerprint class") {
            NotificationLikeButtonControllerFingerprint.method.classDef
        }
    )
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    paramsLike("L")
    opcode(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_INTERFACE)
    callsMethod { takesCommandMap() }
    callsMethod { returnType == "V" && takesOneObject() }
}

/** The click handler call: the first one-object `void` interface call after the command map call. */
internal val notificationLikeButtonOnClick = NotificationLikeButtonOnClickListenerFingerprint.point {
    invokeVirtual { paramCount(3) }
    where { methodRef?.parameterTypes?.get(2) == "Ljava/util/Map;" }
}.next {
    invokeInterface { returns("V"); paramCount(1) }
}

internal val DislikeButtonOnClickListenerFingerprint = method("DislikeButtonOnClickListenerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("L", "Ljava/util/Map;")
    calls { returns("V"); params("Ljava/util/List;", "Ljava/util/Map;") }
    custom {
        classDef.fields.size == 7 &&
                classDef.methods.size == 5 &&
                classDef.methods.count { m ->
                    AccessFlags.PUBLIC.isSet(m.info.accessFlags) &&
                            AccessFlags.FINAL.isSet(m.info.accessFlags) &&
                            m.returnType == "V" &&
                            m.parameterTypes.size == 2 &&
                            m.parameterTypes.last() == "Ljava/util/Map;"
                } == 3 &&
                instructions.size >= 50 &&
                instructions.any {
                    it.opcode == Opcode.INVOKE_INTERFACE &&
                            it.methodRef?.let { reference ->
                                reference.returnType == "V" && reference.parameterTypes.size == 1
                            } == true
                }
    }
}

/**
 * 6.20 - 7.25
 */
internal val DislikeButtonOnClickListenerLegacyFingerprint = method("DislikeButtonOnClickListenerLegacyFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/view/View;")
    name("onClick")
    custom { containsLiteral(53465L) || containsLiteral(98173L) }
}

/**
 * 9.35+
 * Code that skips to the next track after the current track is disliked. It is found in the
 * dislike command handler (and on 9.36+ also in the like button click listener):
 * `String.equals()` -> `queue.canSkip(NEXT)` -> `helper.command(NEXT, null, null)` -> `queue.navigate(command)`.
 */
internal val DislikeSkipToNextFingerprint = methods("DislikeSkipToNextFingerprint") {
    returns("V")
    calls { owner("Ljava/lang/String;"); name("equals") }
    opcode(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_VIRTUAL)
    callsMethod { returnType == "Z" && takesOneObject() }
    callsMethod { takesCommandMap() }
    callsMethod { returnType == "V" && takesOneObject() }
}

/** The `queue.navigate(command)` call that skips to the next track. */
internal val dislikeSkipToNextCall: PointMatch.() -> Unit = {
    invoke { owner("Ljava/lang/String;"); name("equals") }
    then(within = 6) {
        invoke(Opcode.INVOKE_INTERFACE) { returns("Z") }
        where { methodRef?.takesOneObject() == true }
    }
    then(within = 6) {
        invoke(Opcode.INVOKE_VIRTUAL)
        where { methodRef?.takesCommandMap() == true }
    }
    then(within = 3) {
        invoke(Opcode.INVOKE_INTERFACE) { returns("V") }
        where { methodRef?.takesOneObject() == true }
    }
}
