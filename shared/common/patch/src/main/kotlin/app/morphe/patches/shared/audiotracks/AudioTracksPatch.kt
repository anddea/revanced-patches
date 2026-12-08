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

package app.morphe.patches.shared.audiotracks

import app.morphe.extension.shared.patches.bindings.ForceOriginalAudioPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.shared.methodFromToString
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.replace
import app.reseam.patch.settings.StringRef
import app.reseam.patch.types.NewField

private const val EXTENSION_AUDIO_TRACK_INTERFACE =
    $$"Lapp/morphe/extension/shared/patches/ForceOriginalAudioPatch$AudioTrackInterface;"

private val formatStreamModelClass = classTarget("FormatStreamModelToStringFingerprint class") {
    FormatStreamModelToStringFingerprint.method.classDef
}

/**
 * Patch shared with YouTube and YT Music.
 *
 * @param subclassSetEnabled `()V` of the app's extension, which reads the setting.
 */
fun audioTracksPatch(
    name: StringRef,
    block: PatchBuilder.() -> Unit = {},
    executeBlock: PatchRuntime.() -> Unit = {},
    fixUseLocalizedAudioTrackFlag: PatchRuntime.() -> Boolean,
    forcedServerAdaptiveStreaming: PatchRuntime.() -> Boolean,
    shortsQualityMenuController: Boolean = false,
    mainActivityOnCreateFingerprint: MethodTarget,
    subclassSetEnabled: ExtMethod,
) = patch(name) {

    block()

    dependsOn(resourceMappingPatch)

    execute {
        val isDefaultAudioTrack = FormatStreamModelToStringFingerprint.methodFromToString("isDefaultAudioTrack=")
        val audioTrackDisplayName = FormatStreamModelToStringFingerprint.methodFromToString("audioTrackDisplayName=")
        val audioTrackId = FormatStreamModelToStringFingerprint.methodFromToString("audioTrackId=")

        // Add a new field to store the override.
        val overrideFieldName = "patch_isDefaultAudioTrackOverride"
        formatStreamModelClass.classDef.addField(
            NewField(
                name = overrideFieldName,
                fieldType = "Ljava/lang/Boolean;",
                accessFlags = (AccessFlags.PRIVATE or AccessFlags.VOLATILE).toUInt(),
                initialValue = null,
            )
        )
        val overrideField = formatStreamModelClass.field(overrideFieldName)

        val originalIsDefaultAudioTrackName = "patch_isDefaultAudioTrack"
        isDefaultAudioTrack.method.clone(originalIsDefaultAudioTrackName)
        val originalIsDefaultAudioTrack = methodTarget("original isDefaultAudioTrack") {
            formatStreamModelClass.classDef.method(originalIsDefaultAudioTrackName, isDefaultAudioTrack.proto)
                ?: error("The cloned isDefaultAudioTrack method is missing")
        }

        isDefaultAudioTrack.replace {
            val override = thisObject.field(overrideField)
            whenNotNull(override) {
                returnValue(override.callVirtual("Ljava/lang/Boolean;", "booleanValue", "()Z"))
            }
            val isDefault = ForceOriginalAudioPatch.isDefaultAudioStream(
                thisObject.call(originalIsDefaultAudioTrack),
                thisObject.call(audioTrackId),
                thisObject.call(audioTrackDisplayName),
            )
            thisObject.set(overrideField, callStatic("Ljava/lang/Boolean;", "valueOf", "(Z)Ljava/lang/Boolean;", isDefault))
            returnValue(isDefault)
        }

        // Disable feature flag that ignores the default track flag
        // and instead overrides to the user region language.
        if (fixUseLocalizedAudioTrackFlag()) {
            SelectAudioStreamFingerprintMatch0.insertLiteralOverride(ForceOriginalAudioPatch.ignoreDefaultAudioStream)
        }

        // If there is no feature flag, the SABR protocol parameter (proto buffer) must be overridden:
        // https://github.com/LuanRT/googlevideo/commit/173a2b0717c19c922e5fb53b170640a9c9d58819
        //
        // Since mapping the proto field and finding the appropriate hooking point is very difficult,
        // 'Default audio track' patches has been implemented (like 'Default video quality' patches).
        if (forcedServerAdaptiveStreaming()) {
            val audioTrackRecordClass = klass(AudioTrackRecordToStringFingerprint.owner)
            mapOf(
                "patch_getId" to AudioTrackRecordToStringFingerprintMatch0,
                "patch_getDisplayName" to AudioTrackRecordToStringFingerprintMatch1,
                "patch_getIsDefault" to AudioTrackRecordToStringFingerprintMatch3,
            ).forEach { (methodName, fieldRead) ->
                val field = fieldRead.field()
                audioTrackRecordClass.addMethod(methodName, "()${field.type}") {
                    returnValue(thisObject.field(field))
                }
            }
            audioTrackRecordClass.classDef.addInterface(EXTENSION_AUDIO_TRACK_INTERFACE)

            val audioTrackItemOnClick = getAudioTrackItemOnClickFingerprint(audioTrackRecordClass.descriptor)
            val setAudioTrack = getAudioTrackItemOnClickFingerprintMatch1(
                audioTrackItemOnClick,
                audioTrackRecordClass.descriptor,
            ).callee()
            val playerControllerClass = setAudioTrack.owner

            val currentAudioFormatConstructor = getCurrentAudioFormatConstructorFingerprint(audioTrackRecordClass.descriptor)
            val audioTrackRecordArrayField = getCurrentAudioFormatConstructorFingerprintMatch0(
                currentAudioFormatConstructor,
                audioTrackRecordClass.descriptor,
            ).field()

            val setVideoQualityList = getSetVideoQualityListFingerprint(
                audioVideoFormatClass = audioTrackRecordArrayField.owner,
                playerControllerClass = playerControllerClass
            )
            val qualityMenuControllerClass = klass(setVideoQualityList.owner)
            val playerControllerField = qualityMenuControllerClass.fieldOfType(playerControllerClass)

            // Public and not final, so a subclass can override it.
            val setAudioTrackHelper = qualityMenuControllerClass.addMethod(
                "patch_setAudioTrack",
                "(Ljava/lang/String;)V",
                AccessFlags.PUBLIC,
            ) {
                whenNotNull(param(0)) {
                    val playerController = thisObject.field(playerControllerField)
                    whenNotNull(playerController) { playerController.call(setAudioTrack, param(0)) }
                }
                returnVoid()
            }

            if (shortsQualityMenuController) {
                // The quality menu controller is a subclass that sends the changes to the
                // player controller of the Shorts player while a Short is playing.
                // The player controller of the superclass has no player while a Short
                // is playing and ignores the audio track, so do the same as the subclass.
                val shortsQualityMenuController = getShortsQualityMenuControllerFingerprint(
                    qualityMenuControllerClass = qualityMenuControllerClass.descriptor,
                    playerControllerClass = playerControllerClass
                )
                val shortsQualityMenuControllerClass = klass(shortsQualityMenuController.owner)
                val isShortsPlayer = getShortsQualityMenuControllerIsShortsPlayerFingerprint(
                    shortsQualityMenuControllerClass.descriptor
                )
                val shortsPlayerControllerField = shortsQualityMenuControllerClass.fieldOfType(playerControllerClass)

                shortsQualityMenuControllerClass.addMethod("patch_setAudioTrack", "(Ljava/lang/String;)V") {
                    whenTrue(thisObject.call(isShortsPlayer)) {
                        whenNotNull(param(0)) {
                            thisObject.field(shortsPlayerControllerField).call(setAudioTrack, param(0))
                        }
                        returnVoid()
                    }
                    thisObject.callSuper(
                        qualityMenuControllerClass.descriptor,
                        "patch_setAudioTrack",
                        "(Ljava/lang/String;)V",
                        param(0),
                    )
                    returnVoid()
                }
            }

            getSetVideoQualityListFingerprintMatch0(setVideoQualityList, audioTrackRecordArrayField.owner).before {
                val audioTracks = param(0).field(audioTrackRecordArrayField).cast("[$EXTENSION_AUDIO_TRACK_INTERFACE")
                thisObject.call(setAudioTrackHelper, ForceOriginalAudioPatch.getDefaultAudioTrackId(audioTracks))
            }
        }

        addInMorpheOrder(mainActivityOnCreateFingerprint, subclassSetEnabled) { mainActivityOnCreateFingerprint.before { call(subclassSetEnabled) } }

        executeBlock()
    }
}
