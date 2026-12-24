package app.morphe.patches.youtube.player.ambientmode

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.shared.returnsLike
import app.reseam.patch.MethodTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.descriptor
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.types.MethodRef


/**
 * The ambient mode controllers (flyout menu item and background) are created if any flag is on.
 */
internal val AMBIENT_MODE_FEATURE_FLAGS = listOf(
    45376186L,
    45372814L,
)

/**
 * 21.12+ Server experiment of the new watch page that replaces ambient mode with a black background.
 */
internal val AmbientModeBlackBackgroundFeatureFlagFingerprint = methods("AmbientModeBlackBackgroundFeatureFlagFingerprint") {
    literals(45767512L)
}

internal val AmbientModeBlackBackgroundFeatureFlagFingerprintMatch0 = AmbientModeBlackBackgroundFeatureFlagFingerprint.points {
    literal(45767512L)
}

/**
 * CinematicContainerRenderer, the ambient mode proto of the /next response.
 * The literal is its extension field number.
 */
internal val CinematicContainerRendererFingerprint = classTarget("CinematicContainerRendererFingerprint") {
    method("CinematicContainerRenderer extension") {
        name("<clinit>")
        returns("V")
        literals(455752576L)
    }.method.classDef
}

/**
 * Reads the presentation style (field 3) of a CinematicContainerRenderer, if it has one.
 */
internal fun cinematicContainerPresentationStyleFingerprint(rendererType: String) =
    method("cinematicContainerPresentationStyleFingerprint") {
        returnsLike("L")
        params(rendererType)
        accesses { owner(rendererType); type("I") }
        calls { params("I") }
        opcodeSequence(Opcode.IGET, Opcode.AND_INT_LIT8, Opcode.IF_EQZ, Opcode.IGET, Opcode.INVOKE_STATIC)
    }

internal fun cinematicContainerPresentationStyleFingerprintMatch3(fingerprint: MethodTarget, rendererType: String) =
    fingerprint.point {
        // Has-bits field.
        opcode(Opcode.IGET)
        field { owner(rendererType); type("I") }
        then { opcode(Opcode.AND_INT_LIT8) }
        then { opcode(Opcode.IF_EQZ) }
        // Presentation style field.
        then {
            opcode(Opcode.IGET)
            field { owner(rendererType); type("I") }
        }
        then { invoke(Opcode.INVOKE_STATIC) { params("I") } }
    }.previous {
        opcode(Opcode.IGET)
        field { owner(rendererType); type("I") }
    }

internal fun cinematicContainerPresentationStyleFingerprintMatch1(fingerprint: MethodTarget, rendererType: String) =
    cinematicContainerPresentationStyleFingerprintMatch3(fingerprint, rendererType).previous {
        opcode(Opcode.AND_INT_LIT8)
    }

internal fun cinematicContainerPresentationStyleFingerprintMatch0(fingerprint: MethodTarget, rendererType: String) =
    cinematicContainerPresentationStyleFingerprintMatch1(fingerprint, rendererType).previous {
        opcode(Opcode.IGET)
        field { owner(rendererType); type("I") }
    }

/**
 * Reads of the config (field 4) of a CinematicContainerRenderer, right after it is cast from an Optional.
 */
internal fun cinematicContainerConfigReads(rendererType: String) =
    methods("cinematicContainerConfigFingerprint") {
        calls { name("get"); params(); returns("Ljava/lang/Object;") }
        accesses { owner(rendererType) }
    }.points {
        invoke { name("get"); params(); returns("Ljava/lang/Object;") }
        then { opcode(Opcode.MOVE_RESULT_OBJECT) }
        then { checkCast(rendererType) }
        then {
            opcode(Opcode.IGET_OBJECT)
            field { owner(rendererType) }
        }
    }

/**
 * Reads the 'ambient mode on by default' value (field 11) of the CinematicContainerRenderer config,
 * used if the flyout menu toggle was never changed.
 */
internal fun cinematicContainerEnabledByDefaultReads(configType: String) =
    methods("cinematicContainerEnabledByDefaultFingerprint") {
        accesses { owner(configType); type("I") }
        accesses { owner(configType); type("Z") }
        calls { owner("Ljava/lang/Boolean;"); name("valueOf"); params("Z"); returns("Ljava/lang/Boolean;") }
    }.points {
        // Has-bits field.
        opcode(Opcode.IGET)
        field { owner(configType); type("I") }
        // 20.51 - 21.20: and-int/lit16, 20.21 and 21.21+: and-int/2addr.
        then { opcode(Opcode.AND_INT_LIT16, Opcode.AND_INT_2ADDR) }
        then { opcode(Opcode.IF_EQZ) }
        then {
            opcode(Opcode.IGET_BOOLEAN)
            field { owner(configType); type("Z") }
        }
        then { where { methodRef?.descriptor == "Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;" } }
    }

/**
 * Holds the CinematicContainerRenderer of the current video and its loading state.
 */
internal val CinematicContainerRendererWithStateFingerprint = method("CinematicContainerRendererWithStateFingerprint") {
    name("toString")
    returns("Ljava/lang/String;")
    strings("RendererWithState{rendererLoadedState=")
}

/**
 * Loading state enum of [CinematicContainerRendererWithStateFingerprint].
 * Other enums have the same constant names, so the type is required.
 */
internal fun cinematicContainerRendererLoadedStateFingerprint(stateType: String) =
    method("cinematicContainerRendererLoadedStateFingerprint") {
        inClass(klass(stateType))
        name("<clinit>")
        returns("V")
        strings("WAITING", "LOADED")
        opcode(Opcode.SPUT_OBJECT)
        accesses { owner(stateType); type(stateType) }
    }

internal fun cinematicContainerRendererLoadedStateFingerprintMatch1(fingerprint: MethodTarget, stateType: String) =
    fingerprint.point {
        string("WAITING")
        then(within = ANYWHERE) {
            opcode(Opcode.SPUT_OBJECT)
            field { owner(stateType); type(stateType) }
        }
    }

internal fun cinematicContainerRendererLoadedStateFingerprintMatch3(fingerprint: MethodTarget, stateType: String) =
    fingerprint.point {
        string("WAITING")
        then(within = ANYWHERE) {
            opcode(Opcode.SPUT_OBJECT)
            field { owner(stateType); type(stateType) }
        }
        then(within = ANYWHERE) { string("LOADED") }
        then(within = ANYWHERE) {
            opcode(Opcode.SPUT_OBJECT)
            field { owner(stateType); type(stateType) }
        }
    }


internal val powerSaveModeBroadcastReceiverFingerprint = methods("powerSaveModeBroadcastReceiverFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Landroid/content/Context;", "Landroid/content/Intent;")
    strings("android.os.action.POWER_SAVE_MODE_CHANGED")
    // There are two classes that inherit [BroadcastReceiver].
    // Check the method count to find the correct class.
    custom {
        classDef.superclass == "Landroid/content/BroadcastReceiver;" &&
                classDef.methods.count() == 2
    }
}

/** The first in app order is the receiver's callback, when there is one. */
internal val powerSaveModeSyntheticFingerprint = methods("powerSaveModeSyntheticFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("Ljava/lang/Object;")
    strings("android.os.action.POWER_SAVE_MODE_CHANGED")
    firstInAppOrder()
}

internal val setFullScreenBackgroundColorFingerprint = method("setFullScreenBackgroundColorFingerprint") {
    inClass(klass("Lcom/google/android/apps/youtube/app/player/YouTubePlayerViewNotForReflection;"))
    name("onLayout")
    returns("V")
    exactFlags(AccessFlags.PROTECTED or AccessFlags.FINAL)
    params("Z", "I", "I", "I", "I")
}

internal const val POWER_SAVE_MODE_CHANGED = "android.os.action.POWER_SAVE_MODE_CHANGED"

/**
 * Receives the Ambient mode toggle of the player flyout menu when the app resumes and whenever
 * it changes, and saves it as the state of the menu item.
 */
internal val AmbientModeToggleFingerprint = method("AmbientModeToggleFingerprint") {
    opcode(Opcode.CHECK_CAST)
    strings("menu_item_cinematic_lighting")
    calls { params("Ljava/lang/String;", "Ljava/lang/Boolean;"); returns("V") }
    custom { instructions.any { it.opcode == Opcode.CHECK_CAST && it.typeRef == "Ljava/lang/Boolean;" } }
}

internal val AmbientModeToggleFingerprintMatch2 = AmbientModeToggleFingerprint.point {
    checkCast("Ljava/lang/Boolean;")
    then(within = 9) { string("menu_item_cinematic_lighting") }
    then { invoke { params("Ljava/lang/String;", "Ljava/lang/Boolean;"); returns("V") } }
}

/**
 * Draws the background of a view, such as a row of the playlist, and the touch feedback over it.
 */
internal val TouchFeedbackDrawableDrawFingerprint = method("TouchFeedbackDrawableDrawFingerprint") {
    inClass(klass("Lcom/google/android/libraries/youtube/rendering/ui/spec/motion/TouchFeedbackDrawable;"))
    name("draw")
    returns("V")
    params("Landroid/graphics/Canvas;")
    calls { owner("Landroid/graphics/drawable/Drawable;"); name("draw"); params("Landroid/graphics/Canvas;"); returns("V") }
}

internal val TouchFeedbackDrawableDrawFingerprintMatch0 = TouchFeedbackDrawableDrawFingerprint.point {
    where { methodRef?.descriptor == "Landroid/graphics/drawable/Drawable;->draw(Landroid/graphics/Canvas;)V" }
}
