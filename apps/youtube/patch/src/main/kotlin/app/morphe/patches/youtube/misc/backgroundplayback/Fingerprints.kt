/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.misc.backgroundplayback

import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.utils.resourceid.backgroundCategory
import app.morphe.patches.shared.mapping.ResourceType
import app.morphe.patches.shared.mapping.getResourceId
import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points

internal const val AUTOMATIC_FOREGROUND_PLAYBACK_RESUME_FLAG = 45770945L

internal val AutomaticForegroundPlaybackResumeFeatureFlagFingerprint = method("AutomaticForegroundPlaybackResumeFeatureFlagFingerprint") {
    literals(AUTOMATIC_FOREGROUND_PLAYBACK_RESUME_FLAG)
}

/**
 * Reads of the automatic foreground playback resume flag in a class. 21.30+ inlines the flag accessor.
 */
internal fun automaticForegroundPlaybackResumeFeatureFlagFingerprint(classType: String) =
    methods("automaticForegroundPlaybackResumeFeatureFlagFingerprint") {
        inClass(klass(classType))
        literals(AUTOMATIC_FOREGROUND_PLAYBACK_RESUME_FLAG)
    }

/**
 * Saves and restores if the video was playing when the app went to the background. Its class and
 * the class of the main activity that restores it read the automatic foreground playback resume flag
 * when the app goes to the background and returns to the foreground.
 */
internal val PlayingWhenBackgroundedFingerprint = methods("PlayingWhenBackgroundedFingerprint") {
    strings("was_playing_when_backgrounded")
}

internal const val AUTOMATIC_PLAYBACK_PAUSED_IN_FLYOUT_FEATURE_FLAG = 45741823L

internal val AutomaticPlaybackPausedInFlyoutFeatureFlagFingerprint = methods("AutomaticPlaybackPausedInFlyoutFeatureFlagFingerprint") {
    literals(AUTOMATIC_PLAYBACK_PAUSED_IN_FLYOUT_FEATURE_FLAG)
}

internal val KidsBackgroundPlaybackPolicyControllerFingerprint = methods("KidsBackgroundPlaybackPolicyControllerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramsLike("I", "L", "L")
    literals(5L)
    opcodeSequence(
        Opcode.CONST_4,
        Opcode.IF_NE,
        Opcode.SGET_OBJECT,
        Opcode.IF_NE,
        Opcode.IGET,
        Opcode.CONST_4,
        Opcode.IF_NE,
        Opcode.IGET_OBJECT,
    )
}

// YouTube 21.51 extracts the shared kids background playback policy body into a private method called by both handlers.
internal val KidsBackgroundPlaybackPolicyController2151Fingerprint = method("KidsBackgroundPlaybackPolicyController2151Fingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    paramsLike("I", "Z", "Z", "Z", "L")
    literals(5L, 19L)
}

internal val BackgroundPlaybackManagerFingerprint = method("BackgroundPlaybackManagerFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    paramsLike("L")
    opcode(Opcode.AND_INT_LIT16)
    literals(64657230L)
}

internal val BackgroundPlaybackSettingsFingerprint = method("BackgroundPlaybackSettingsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Ljava/lang/String;")
    params()
    opcodeSequence(
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.INVOKE_VIRTUAL,
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
    )
    // 21.39: the IF_NEZ + GOTO following IF_EQZ no longer exist (code was reordered).
    literals(backgroundCategory)
}

internal val BackgroundPlaybackManagerShortsFingerprint = method("BackgroundPlaybackManagerShortsFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    paramsLike("L")
    literals(151635310L)
    opcode(Opcode.IGET_BOOLEAN)
}

internal val BackgroundPlaybackManagerCairoFragmentParentFingerprint = method("BackgroundPlaybackManagerCairoFragmentParentFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    strings("yt_android_settings")
    opcodeSequence(Opcode.IGET_OBJECT, Opcode.CONST_4, Opcode.IPUT_OBJECT)
    custom { owner != "Lcom/google/android/apps/youtube/app/settings/AboutPrefsFragment;" }
}

private val backgroundPlaybackManagerCairoFragmentParentClass =
    classTarget("BackgroundPlaybackManagerCairoFragmentParentFingerprint class") {
        BackgroundPlaybackManagerCairoFragmentParentFingerprint.method.classDef
    }

/**
 * Matches using the class found in [BackgroundPlaybackManagerCairoFragmentParentFingerprint].
 */
internal val BackgroundPlaybackManagerCairoFragmentPrimaryFingerprint = method("BackgroundPlaybackManagerCairoFragmentPrimaryFingerprint") {
    inClass(backgroundPlaybackManagerCairoFragmentParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    opcodeSequence(
        Opcode.INVOKE_SUPER,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,  // Method of [cairoFragmentConfigFingerprint]
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.CONST_4,
        Opcode.IPUT_OBJECT,
    )
}

internal val BackgroundPlaybackManagerCairoFragmentPrimaryFingerprintMatch0 =
    BackgroundPlaybackManagerCairoFragmentPrimaryFingerprint.point {
        opcode(Opcode.INVOKE_SUPER)
        then { opcode(Opcode.IGET_OBJECT) }
        then { opcode(Opcode.INVOKE_VIRTUAL) }
        then { opcode(Opcode.MOVE_RESULT) }
        then { opcode(Opcode.IF_EQZ) }
        then { opcode(Opcode.IGET_OBJECT) }
        then { opcode(Opcode.CONST_4) }
        then { opcode(Opcode.IPUT_OBJECT) }
    }.previous { opcode(Opcode.INVOKE_SUPER) }

/**
 * Matches using the class found in [BackgroundPlaybackManagerCairoFragmentParentFingerprint].
 */
internal val BackgroundPlaybackManagerCairoFragmentSecondaryFingerprint = method("BackgroundPlaybackManagerCairoFragmentSecondaryFingerprint") {
    inClass(backgroundPlaybackManagerCairoFragmentParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    opcodeSequence(
        Opcode.INVOKE_SUPER,
        Opcode.IGET_OBJECT,
        Opcode.INVOKE_VIRTUAL,  // Method of [cairoFragmentConfigFingerprint]
        Opcode.MOVE_RESULT,
        Opcode.IF_EQZ,
        Opcode.IGET_OBJECT,
        Opcode.IPUT_OBJECT,
        Opcode.IGET_OBJECT,
        Opcode.NEW_INSTANCE,
    )
}

internal val BackgroundPlaybackManagerCairoFragmentSecondaryFingerprintMatch0 =
    BackgroundPlaybackManagerCairoFragmentSecondaryFingerprint.point {
        opcode(Opcode.INVOKE_SUPER)
        then { opcode(Opcode.IGET_OBJECT) }
        then { opcode(Opcode.INVOKE_VIRTUAL) }
        then { opcode(Opcode.MOVE_RESULT) }
        then { opcode(Opcode.IF_EQZ) }
        then { opcode(Opcode.IGET_OBJECT) }
        then { opcode(Opcode.IPUT_OBJECT) }
        then { opcode(Opcode.IGET_OBJECT) }
        then { opcode(Opcode.NEW_INSTANCE) }
    }.previous { opcode(Opcode.INVOKE_SUPER) }

internal const val CAIRO_FRAGMENT_PIP_FEATURE_FLAG = 45532100L

// 21.39: the boolean getter that [BackgroundPlaybackManagerCairoFragmentPrimaryFingerprint] and
// [BackgroundPlaybackManagerCairoFragmentSecondaryFingerprint] relied on is inlined into the
// two lifecycle methods (onStart/onResume equivalents) as `const-wide/32 flag` + `invoke-virtual w(JZ)Z`.
// Matches both methods inside the class found by [BackgroundPlaybackManagerCairoFragmentParentFingerprint].
internal val BackgroundPlaybackManagerCairoFragmentInlinedFlagFingerprint = methods("BackgroundPlaybackManagerCairoFragmentInlinedFlagFingerprint") {
    inClass(backgroundPlaybackManagerCairoFragmentParentClass)
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    params()
    opcode(Opcode.INVOKE_SUPER)
    literals(CAIRO_FRAGMENT_PIP_FEATURE_FLAG)
}

internal val BackgroundPlaybackManagerCairoFragmentInlinedFlagFingerprintMatch1 =
    BackgroundPlaybackManagerCairoFragmentInlinedFlagFingerprint.points {
        opcode(Opcode.INVOKE_SUPER)
        then(within = ANYWHERE) { literal(CAIRO_FRAGMENT_PIP_FEATURE_FLAG) }
    }

internal const val PIP_INPUT_CONSUMER_FEATURE_FLAG = 45638483L

/**
 * Fix 'E/InputDispatcher: Window handle pip_input_consumer has no registered input channel'
 * Related with [ReVanced_Extended#2764](https://github.com/inotia00/ReVanced_Extended/issues/2764).
 */
internal val PipInputConsumerFeatureFlagFingerprint = methods("PipInputConsumerFeatureFlagFingerprint") {
    literals(PIP_INPUT_CONSUMER_FEATURE_FLAG)
}

internal const val SHORTS_BACKGROUND_PLAYBACK_FEATURE_FLAG = 45415425L

internal val ShortsBackgroundPlaybackFeatureFlagFingerprint = method("ShortsBackgroundPlaybackFeatureFlagFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    literals(SHORTS_BACKGROUND_PLAYBACK_FEATURE_FLAG)
}

private const val BITMAP = "Landroid/graphics/Bitmap;"

/**
 * Sets the artwork of the state of the playback media session, such as the thumbnail of the playback notification,
 * and returns the change of the state, or 0 if there is no artwork and there was none before.
 */
internal val MediaSessionArtworkStateFingerprint = method("MediaSessionArtworkStateFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("I")
    params(BITMAP, BITMAP)
    accesses { type(BITMAP) }
    opcodeSequence(
        Opcode.IF_NEZ,
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT,
        Opcode.IF_NEZ,
        Opcode.IGET_OBJECT,
        Opcode.IF_NEZ,
        Opcode.CONST_4,
    )
    opcodeSequence(Opcode.IPUT_OBJECT, Opcode.IPUT_OBJECT, Opcode.CONST_16)
    // The state class implements the interface of the state. Some versions have a class
    // with the same method for a second state, which implements nothing.
    custom { classDef.interfaces.isNotEmpty() }
}

internal val MediaSessionArtworkStateFingerprintMatch9 = MediaSessionArtworkStateFingerprint.point {
    opcode(Opcode.IF_NEZ)
    then { opcode(Opcode.IF_NEZ) }
    then {
        opcode(Opcode.IGET_OBJECT)
        field { type(BITMAP) }
    }
    then { opcode(Opcode.IF_NEZ) }
    then {
        opcode(Opcode.IGET_OBJECT)
        field { type(BITMAP) }
    }
    then { opcode(Opcode.IF_NEZ) }
    // No change.
    then { opcode(Opcode.CONST_4) }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { type(BITMAP) }
    }
    then {
        opcode(Opcode.IPUT_OBJECT)
        field { type(BITMAP) }
    }
    // Change of the artwork.
    then { opcode(Opcode.CONST_16) }
}

/**
 * Returns if the background playback setting of YouTube (Settings > Background & downloads) allows
 * background playback now: always, or only with headphones and headphones are connected.
 */
internal val BackgroundPlaybackSettingAllowedFingerprint = method("BackgroundPlaybackSettingAllowedFingerprint") {
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns("Z")
    paramsLike("L", "L", "L")
    calls { owner("Landroid/media/AudioManager;"); name("isWiredHeadsetOn") }
    calls { owner("Landroid/media/AudioManager;"); name("isBluetoothA2dpOn") }
    calls { owner("Landroid/media/AudioManager;"); name("isBluetoothScoOn") }
}

/**
 * Calls of the flag accessor of [AutomaticForegroundPlaybackResumeFeatureFlagFingerprint] in a class.
 * 21.29 and older only.
 */
internal fun automaticForegroundPlaybackResumeFlagAccessorCallFingerprint(classType: String) =
    methods("automaticForegroundPlaybackResumeFlagAccessorCallFingerprint") {
        inClass(klass(classType))
        calls(AutomaticForegroundPlaybackResumeFeatureFlagFingerprint)
    }

internal fun automaticForegroundPlaybackResumeFlagAccessorCallFingerprintMatch0(fingerprint: MethodsTarget) =
    fingerprint.points { calls(AutomaticForegroundPlaybackResumeFeatureFlagFingerprint) }

/**
 * Reads the background playback setting of the account and calls [BackgroundPlaybackSettingAllowedFingerprint].
 */
internal val backgroundPlaybackSettingFingerprint = method("backgroundPlaybackSettingFingerprint") {
    inClass(classTarget("BackgroundPlaybackSettingAllowedFingerprint class") { BackgroundPlaybackSettingAllowedFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("Z")
    params()
    // Setting store of the account.
    calls { returns("Lcom/google/protobuf/MessageLite;"); params() }
    calls(BackgroundPlaybackSettingAllowedFingerprint)
}

internal val backgroundPlaybackSettingFingerprintMatch0 = backgroundPlaybackSettingFingerprint.point {
    invoke(Opcode.INVOKE_INTERFACE) { returns("Lcom/google/protobuf/MessageLite;"); params() }
}

/**
 * Constructor of the class of [backgroundPlaybackSettingFingerprint]. The class is merged with other classes,
 * and this is the constructor that takes the setting store and the audio manager the setting method reads.
 * The number of other parameters differs between app versions.
 */
internal fun backgroundPlaybackSettingConstructorFingerprint(
    settingClassType: String,
    settingStoreType: String,
    audioManagerType: String
) = method("backgroundPlaybackSettingConstructorFingerprint") {
    inClass(klass(settingClassType))
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    // Super constructor.
    calls { name("<init>") }
    param(0, settingStoreType)
    param(1, audioManagerType)
}

internal fun backgroundPlaybackSettingConstructorFingerprintMatch0(fingerprint: MethodTarget) =
    fingerprint.point { invoke(Opcode.INVOKE_DIRECT) { name("<init>") } }

// 21.45 replaces the synchronous category title getter with a reactive mapper.
internal val BackgroundPlaybackSettingsModernFingerprint = method("BackgroundPlaybackSettingsModernFingerprint") {
    returns("Ljava/lang/Object;"); params("Ljava/lang/Object;")
    calls { owner("Ljava/lang/Boolean;"); name("booleanValue"); params(); returns("Z") }
    literals(getResourceId(ResourceType.STRING, "pref_background_and_offline_category"),
        getResourceId(ResourceType.STRING, "pref_background_category"))
}
internal val BackgroundPlaybackSettingsModernGate = BackgroundPlaybackSettingsModernFingerprint.point {
    invokeVirtual { params(); returns("Z") }
    then(within = 3) { invoke { owner("Ljava/lang/Boolean;"); name("booleanValue"); params(); returns("Z") } }
}.previous { invokeVirtual { params(); returns("Z") } }.callee()

internal val BackgroundPlaybackCairoCloseStore = BackgroundPlaybackManagerCairoFragmentParentFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    then { opcode(Opcode.CONST_4) }
    then { opcode(Opcode.IPUT_OBJECT); field { type("Ljava/lang/Object;") } }
}
