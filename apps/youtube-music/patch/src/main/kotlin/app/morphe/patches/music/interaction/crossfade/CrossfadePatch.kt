/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/1065
 * https://github.com/MorpheApp/morphe-patches/pull/3635
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 *
 * Modified by lavinhoque33, 2026-10-21.
 */

package app.morphe.patches.music.interaction.crossfade

import app.morphe.extension.music.patches.bindings.CrossfadeManager
import app.morphe.extension.music.settings.PlayerSettings
import app.morphe.extension.music.settings.preference.bindings.CrossfadeAboutDialog
import app.morphe.extension.music.settings.preference.bindings.CrossfadeCurvePreview
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.music.utils.playservice.is_9_00_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.shared.mainactivity.getMainActivityMethod
import app.morphe.patches.shared.mainactivity.onStartMethod
import app.morphe.patches.shared.mainactivity.onStopMethod
import app.reseam.patch.ClassTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.DexClass
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.ref
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.typeRef
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onView
import app.reseam.patch.types.FieldInfo
import app.reseam.patch.types.FieldRef
import app.reseam.patch.types.Instruction

private const val COORDINATOR_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$PlayerCoordinatorAccess;"
private const val EXO_PLAYER_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$ExoPlayerAccess;"
private const val SESSION_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$SessionAccess;"
private const val FACTORY_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$PlayerFactoryAccess;"
private const val SHARED_STATE_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$SharedStateAccess;"
private const val SHARED_CALLBACK_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$SharedCallbackAccess;"
private const val VIDEO_SURFACE_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$VideoSurfaceAccess;"
private const val MEDIALIB_PLAYER_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$MedialibPlayerAccess;"
private const val VIDEO_TOGGLE_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$VideoToggleAccess;"
private const val DELEGATE_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$DelegateAccess;"
private const val LISTENER_WRAPPER_INTERFACE =
    $$"Lapp/morphe/extension/music/patches/CrossfadeManager$ListenerWrapperAccess;"

private const val EXO_PLAYER_TYPE = "Landroidx/media3/exoplayer/ExoPlayer;"
private const val OBJECT_TYPE = "Ljava/lang/Object;"
private const val COPY_ON_WRITE_ARRAY_SET = "Ljava/util/concurrent/CopyOnWriteArraySet;"
private const val ABSTRACT_COLLECTION = "Ljava/util/AbstractCollection;"

private val DexClass.isAbstract get() = AccessFlags.ABSTRACT.isSet(info.accessFlags)
private val FieldInfo.isStatic get() = AccessFlags.STATIC.isSet(accessFlags)
private val Method.isConstructor get() = AccessFlags.CONSTRUCTOR.isSet(info.accessFlags)

private fun DexClass.target() = classTarget(descriptor) { this@target }
private fun Method.target(): MethodTarget = methodTarget(descriptor) { this@target }

/**
 * Adds a bridge method returning an object field to the target class.
 * Handles both static and instance fields.
 */
private fun ClassTarget.addFieldGetter(methodName: String, field: FieldRef, isStatic: Boolean = false) =
    addMethod(methodName, "()$OBJECT_TYPE") {
        returnValue(if (isStatic) staticField(field) else thisObject.field(field))
    }

private fun ClassTarget.addFieldGetter(methodName: String, field: FieldInfo) =
    addFieldGetter(methodName, field.ref, field.isStatic)

/**
 * Adds a bridge method setting an object field on the target class.
 * Handles both static and instance fields.
 */
private fun ClassTarget.addFieldSetter(methodName: String, field: FieldRef, isStatic: Boolean = false) =
    addMethod(methodName, "($OBJECT_TYPE)V") {
        val value = param(0).cast(field.fieldType)
        if (isStatic) setStatic(field, value) else thisObject.set(field, value)
        returnVoid()
    }

private fun ClassTarget.addFieldSetter(methodName: String, field: FieldInfo) =
    addFieldSetter(methodName, field.ref, field.isStatic)

private val rows = SettingsRows()

@Suppress("unused")
val crossfadePatch = patch(MusicPatchStrings.trackCrossfade) {
    description(MusicPatchStrings.trackCrossfadeDescription)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch,
        mainActivityResolvePatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC)

    settings(musicSettings) { rows.sections() }

    execute {
        if (!is_9_00_or_greater) {
            return@execute log.warn(
                "Track crossfade requires YouTube Music 9.00 or newer. " +
                    "The 8.x ExoPlayer listener architecture is incompatible " +
                    "with this patch.",
            )
        }

        fun classOf(type: String) = bytecode.findClass(type)

        /** The class [startType] and its superclasses up to Object. */
        fun hierarchy(startType: String) = generateSequence(classOf(startType)) { cls ->
            cls.superclass?.takeIf { it != OBJECT_TYPE }?.let(::classOf)
        }.toList()

        fun allMethodsInHierarchy(startType: String) = hierarchy(startType).flatMap { it.methods }

        fun allFieldsInHierarchy(startType: String) = hierarchy(startType).flatMap { it.fields }

        listOf(
            "enabled",
            "curve",
            "curve_preview",
            "duration",
            "on_skip",
            "on_auto_advance",
            "session_control",
            "about",
        ).forEach {
            rows.add(CategoryType.PLAYER, "revanced_music_crossfade_$it", MusicPatchStrings.trackCrossfadeSection)
        }
        onView(PlayerSettings.crossfadeCurvePreview) { returnValue(CrossfadeCurvePreview.create(context)) }
        onAction(PlayerSettings.crossfadeAbout) { CrossfadeAboutDialog.show(activity) }

        StopVideoFingerprint.before {
            whenTrue(CrossfadeManager.onBeforeStopVideo(thisObject, param(0))) { returnVoid() }
        }

        // #1671: notify the crossfade manager the instant a watch-page / queue
        // dismissal is processed (DismissWatchEvent handler).  This is dismiss-UNIQUE
        // — the stock "Dismiss queue" menu and swipe-to-dismiss both post a
        // DismissWatchEvent, while a normal skip never does.  It fires before the
        // dismiss's stopVideo(5), so onQueueDismissed() arms a window that makes
        // onBeforeStopVideo pass that stop through instead of starting a phantom
        // crossfade.  (If this fingerprint ever misses, the poll-STATE_IDLE recovery
        // still cleans up — just a touch slower.)
        if (HandleDismissWatchEventFingerprint.all.isNotEmpty()) {
            HandleDismissWatchEventFingerprint.single().before { CrossfadeManager.onQueueDismissed() }
        } else {
            log.warn(
                "DismissWatchEvent handler not found — dismiss handling falls back to " +
                    "poll-STATE_IDLE recovery (#1671)",
            )
        }

        PlayNextInQueueFingerprint.before {
            whenTrue(CrossfadeManager.onBeforePlayNext(thisObject)) { returnVoid() }
        }

        AudioVideoToggleFingerprint.before {
            whenTrue(CrossfadeManager.shouldBlockVideoToggle(thisObject)) { returnVoid() }
        }

        PauseVideoFingerprint.before { CrossfadeManager.onPauseVideo() }

        PlayVideoFingerprint.before { CrossfadeManager.onPlayVideo(thisObject) }

        // p0 = atzq (MedialibPlayer), p1 = aues (PlaybackStartDescriptor): pass both
        // so the manager can cache the current track's descriptor for REPEAT_SINGLE
        // crossfade-onto-self (re-issued via patch_loadVideo).
        LoadVideoFingerprint.before { CrossfadeManager.onBeforeLoadVideo(thisObject, param(0)) }

        // REPEAT_SINGLE detection: capture the live loop-state from the MediaSession
        // loop adapter so the auto-advance monitor knows when to crossfade the song
        // onto itself instead of advancing the queue.  Graceful: if the adapter isn't
        // found, repeat-single simply isn't detected (crossfade behaves as before).
        if (LoopStateAdapterFingerprint.all.isNotEmpty()) {
            LoopStateAdapterFingerprint.single().before { CrossfadeManager.onLoopStateChanged(param(0)) }
        } else {
            log.warn("Loop-state adapter not found — REPEAT_SINGLE crossfade disabled (#repeat)")
        }

        CloseAudioEffectSessionFingerprintMatch1.redirectTo(CrossfadeManager.closeAudioEffectSession)

        onStopMethod.before { CrossfadeManager.onActivityStop() }
        onStartMethod.before { CrossfadeManager.onActivityStart() }
        // Hook onDestroy so we can release in-flight crossfade state when the
        // user swipe-clears from recents (process may survive via foreground
        // service; without cleanup our statics inherit orphaned player refs
        // into the next activity instance).
        getMainActivityMethod("onDestroy").before { CrossfadeManager.onActivityDestroy() }

        val coordinatorClass = PlayNextInQueueFingerprint.method.classDef
        val coordinatorType = coordinatorClass.descriptor
        val medialibPlayerClass = StopVideoFingerprint.method.classDef
        val videoToggleClass = AudioVideoToggleFingerprint.method.classDef

        // --- ExoPlayer / Player interface hierarchy ---
        val playerInterfaceType = requireNotNull(classOf(EXO_PLAYER_TYPE)).interfaces.first()

        // --- Coordinator fields ---

        val exoPlayerField = coordinatorClass.fields.singleOrNull {
            it.fieldType == EXO_PLAYER_TYPE
        } ?: error("ExoPlayer field of type $EXO_PLAYER_TYPE not found on $coordinatorType")

        val sessionFieldRef = requireNotNull(
            PlayNextInQueueFingerprint.point { opcode(Opcode.IGET_OBJECT) }.instruction.fieldRef
        )
        val sessionClass = requireNotNull(classOf(sessionFieldRef.fieldType))

        val factoryField = sessionClass.fields.singleOrNull { field ->
            classOf(field.fieldType)?.methods?.any { method ->
                method.returnType == EXO_PLAYER_TYPE && method.parameterTypes.size == 3
            } == true
        } ?: error(
            "ExoPlayer factory field not found on ${sessionClass.descriptor} - " +
                "no field whose type declares a ($EXO_PLAYER_TYPE, 3-param) factory method",
        )
        val factoryClass = requireNotNull(classOf(factoryField.fieldType))

        val factoryMethod = factoryClass.methods.first { method ->
            method.returnType == EXO_PLAYER_TYPE &&
                method.parameterTypes.size == 3 &&
                method.parameterTypes[2] == "I"
        }

        // ExoPlayer concrete impl - fingerprinted via the unique "ExoPlayerImpl" log tag.
        val exoPlayerImplClass = ExoPlayerImplFingerprint.method.classDef
        val exoPlayerImplType = exoPlayerImplClass.descriptor
        val exoImplMethods = allMethodsInHierarchy(exoPlayerImplType)
        val exoImplHierarchy = hierarchy(exoPlayerImplType).map { it.descriptor }.toSet()

        val loadControlType = factoryMethod.parameterTypes[1]
        val loadControlField = coordinatorClass.fields.singleOrNull {
            it.fieldType == loadControlType
        } ?: coordinatorClass.fields.firstOrNull { field ->
            field.fieldType.startsWith("L") && classOf(field.fieldType)?.interfaces?.contains(loadControlType) == true
        } ?: error("LoadControl field (type $loadControlType or implementor) not found on $coordinatorType")

        // Shared state / shared callback - find from factory method body.
        val factoryBodyCoordinatorFields = factoryMethod.instructions
            .filter { it.opcode == Opcode.IGET_OBJECT }
            .mapNotNull { it.fieldRef }
            .filter { it.definingClass == coordinatorType }

        val knownFieldTypes = setOf(
            sessionFieldRef.fieldType, exoPlayerField.fieldType, loadControlField.fieldType,
        )

        val sharedStateFieldRef = factoryBodyCoordinatorFields.first {
            it.fieldType !in knownFieldTypes
        }
        val sharedStateInterfaceClass = requireNotNull(classOf(sharedStateFieldRef.fieldType))

        // If the coordinator declares its shared-state field as an interface,
        // resolve to the concrete implementation.
        val sharedStateClass = if (sharedStateInterfaceClass.isInterface) {
            bytecode.classesImplementing(sharedStateFieldRef.fieldType).first {
                !it.isInterface && !it.isAbstract && it.method("<init>") != null
            }
        } else {
            sharedStateInterfaceClass
        }

        val sharedCallbackFieldRef = factoryBodyCoordinatorFields.first {
            it.fieldType !in knownFieldTypes && it.fieldType != sharedStateFieldRef.fieldType
        }
        val sharedCallbackInterfaceClass = requireNotNull(classOf(sharedCallbackFieldRef.fieldType))

        // Same for shared callback - resolve abstract/interface to concrete.
        val sharedCallbackClass = if (sharedCallbackInterfaceClass.isInterface || sharedCallbackInterfaceClass.isAbstract) {
            (bytecode.classesImplementing(sharedCallbackFieldRef.fieldType) +
                bytecode.classesExtending(sharedCallbackFieldRef.fieldType)
                    .filter { it.superclass == sharedCallbackFieldRef.fieldType })
                .first { !it.isInterface && !it.isAbstract && it.method("<init>") != null }
        } else {
            sharedCallbackInterfaceClass
        }

        // 9.x single-attachment guard field.
        // The ExoPlayer constructor checks this field (on an abstract superclass of
        // sharedState) and refuses to attach if already set. We clear it before
        // calling the factory so the new player can attach to the coordinator.
        val guardClass = sharedStateClass.superclass?.let { hierarchy(it) }.orEmpty()
            .firstOrNull { cls -> cls.isAbstract && cls.fields.any { !it.isStatic } }
        val guardField = guardClass?.fields?.first { !it.isStatic }
        if (guardField == null) {
            log.warn(
                "9.x guard field not found in ${sharedStateClass.descriptor} superclass chain — " +
                    "second player creation may fail. Fields searched from superclass of ${sharedStateClass.descriptor}",
            )
        }

        // Video surface - resolved by finding a class that holds an ExoPlayer field
        // and is itself a field on the coordinator (not one of the already-known types).
        val videoSurfaceClass = coordinatorClass.fields.map { it.fieldType }.distinct()
            .filter {
                it !in knownFieldTypes &&
                    it != sharedStateFieldRef.fieldType &&
                    it != sharedCallbackFieldRef.fieldType
            }
            .mapNotNull(::classOf)
            .single { cls ->
                !cls.isInterface &&
                    cls.method("<init>") != null &&
                    cls.fields.any { it.fieldType == EXO_PLAYER_TYPE }
            }
        val videoSurfaceField = coordinatorClass.fields.first { it.fieldType == videoSurfaceClass.descriptor }
        val videoSurfaceExoField = videoSurfaceClass.fields.first { it.fieldType == EXO_PLAYER_TYPE }

        // 9.x: ForwardingPlayer (cwh) field on coordinator (auge.c:Lctr).
        // cwh wraps the ExoPlayer via cwh.g:Lcct (Player interface delegate field).
        // MediaSession queries player state through coordinator → cwh → cwh.g.isPlaying().
        // When patch_setPlayerWithBindings only writes auge.h (coordinator's ExoPlayer field),
        // cwh.g still points to the old released player → isPlaying()=false → MediaSession PAUSED
        // on skip 2+ (first skip works because the old player is still alive during its fade-out).
        // 9.x event dispatch fix: crh.j (ExoPlayer field) + auih.k (coordinator listener).
        // Factory ExoPlayer has crh.j = factory_cwh (final, set in constructor, never changes).
        // crb (ExoPlayer's ComponentListener) reads crh.j to dispatch playback events to cwh.
        // coordinator_cwh (auih.c) has auih.k registered on its listener set.
        // After patch_setPlayerWithBindings swaps auih.h to factory_exo, events go to
        // factory_cwh — NOT coordinator_cwh — so auih.k never gets notified and
        // MediaSession stays permanently PAUSED.
        // Fix: read factory_cwh from factory_exo.j, then register auih.k on factory_cwh.
        var cwhListenerType: String? = null
        // 9.40: the Lctr counterpart is a final class (no longer an interface) and its
        // add-listener method is no longer named "B", so both are carried alongside the field.
        var cwhAddListenerName = "B"
        var cwhIsInterface = true
        val looperType = "Landroid/os/Looper;"
        val playerDelegateTypes = setOf(playerInterfaceType, EXO_PLAYER_TYPE)
        val coordinatorHierarchyFields = allFieldsInHierarchy(coordinatorType)
        val forwardingPlayerField = coordinatorHierarchyFields.firstOrNull { field ->
            !field.isStatic &&
                field.fieldType.startsWith("L") &&
                field.fieldType != coordinatorType &&
                classOf(field.fieldType)?.methods?.any { method ->
                    !method.isConstructor &&
                        method.returnType == "V" &&
                        method.parameterTypes.size == 2 &&
                        method.parameterTypes[1] == looperType &&
                        method.parameterTypes[0] in playerDelegateTypes
                } == true
        } ?: run {
            // 9.40: setPlayer(Player, Looper) was inlined into the ExoPlayer constructor, so
            // the shape above is gone. The same object is still shared between the
            // coordinator and the ExoPlayer impl (coordinator field type == ExoPlayer impl
            // field type) and still exposes an add-listener method whose parameter type is
            // also the parameter of an ExoPlayer-interface method (addAnalyticsListener) and
            // is implemented by another coordinator field.
            val exoListenerParamTypes = classOf(EXO_PLAYER_TYPE)?.methods.orEmpty()
                .filter { m -> m.returnType == "V" && m.parameterTypes.size == 1 }
                .map { m -> m.parameterTypes[0] }
                .filter { it.startsWith("L") }
                .toSet()
            coordinatorHierarchyFields.firstNotNullOfOrNull { field ->
                if (field.isStatic ||
                    !field.fieldType.startsWith("L") ||
                    field.fieldType == coordinatorType ||
                    exoPlayerImplClass.fields.none { !it.isStatic && it.fieldType == field.fieldType }
                ) return@firstNotNullOfOrNull null
                val collectorClass = classOf(field.fieldType) ?: return@firstNotNullOfOrNull null
                val addMethod = collectorClass.methods.firstOrNull { m ->
                    !m.isConstructor &&
                        !m.isStatic &&
                        m.returnType == "V" &&
                        m.parameterTypes.size == 1 &&
                        m.parameterTypes[0] in exoListenerParamTypes &&
                        coordinatorClass.fields.any { f ->
                            !f.isStatic &&
                                f.fieldType != field.fieldType &&
                                classOf(f.fieldType)?.interfaces?.contains(m.parameterTypes[0]) == true
                        }
                } ?: return@firstNotNullOfOrNull null
                cwhAddListenerName = addMethod.name
                cwhIsInterface = collectorClass.isInterface
                cwhListenerType = addMethod.parameterTypes[0]
                field
            }
        }
        if (forwardingPlayerField == null) {
            log.warn("9.x: Lctr (cwh interface) field not found on coordinator — crh.j fix skipped")
        }

        var exoPlayerCwhField: FieldInfo? = null
        var coordinatorCwhListenerField: FieldInfo? = null
        // crh.h:Lcgd — per-player event dispatch set; coordinator_cwh is registered here via crh.C().
        // Removing coordinator_cwh from the outgoing player's crh.h before release prevents the
        // release's isPlayingChanged(false) from propagating to MediaSession via cwh.b.
        var eventDispatchField: FieldInfo? = null
        val lctrType = forwardingPlayerField?.fieldType
        if (lctrType != null) {
            // crh.j: Lctr-typed field on ExoPlayer — crb reads this to dispatch events.
            exoPlayerCwhField = exoPlayerImplClass.fields.firstOrNull { !it.isStatic && it.fieldType == lctrType }
            if (exoPlayerCwhField == null) log.warn("9.x: crh.j (Lctr on ExoPlayer) not found — crh.j fix skipped")

            // Lctu: listener interface — parameter of Lctr.B(Lctu)V (addListener).
            // (already resolved together with the field when the 9.40 fallback was used)
            if (cwhListenerType == null) {
                cwhListenerType = classOf(lctrType)?.methods
                    ?.firstOrNull { m -> m.name == "B" && m.parameterTypes.size == 1 && m.returnType == "V" }
                    ?.parameterTypes?.first()
            }

            // auih.k: coordinator field of type implementing Lctu (connects cwh to system).
            cwhListenerType?.let { listenerType ->
                coordinatorCwhListenerField = coordinatorClass.fields.firstOrNull { f ->
                    !f.isStatic &&
                        f.fieldType != exoPlayerField.fieldType &&
                        f.fieldType != lctrType &&
                        classOf(f.fieldType)?.interfaces?.contains(listenerType) == true
                }
                if (coordinatorCwhListenerField == null) {
                    log.warn("9.x: coordinator cwh listener field (auih.k) not found — crh.j fix skipped")
                }
            }

            // crh.h: the per-player Lcgd event dispatch set.
            // Identify Lcgd structurally (avoid relying on R8-obfuscated method names
            // like "a" / "e" which can drift across major YTM versions): the class wraps a
            // CopyOnWriteArraySet and has at least two methods of signature (Object):V —
            // one adds, the other removes.  This is the listener-set wrapper pattern.
            eventDispatchField = exoPlayerImplClass.fields.firstOrNull { f ->
                !f.isStatic &&
                    f.fieldType != lctrType &&
                    f.fieldType != exoPlayerField.fieldType &&
                    f.fieldType != EXO_PLAYER_TYPE &&
                    classOf(f.fieldType)?.isListenerSet() == true
            }
            if (eventDispatchField == null) log.warn("9.x: crh.h (Lcgd event dispatch) not found — detach-cwh fix skipped")
        }

        // --- Discover ExoPlayer method names from the media3 interfaces ---

        val playerInterfaceMethods = requireNotNull(classOf(playerInterfaceType)).methods
        val setVolumeName = playerInterfaceMethods.first {
            it.returnType == "V" && it.parameterTypes == listOf("F")
        }.name

        val setPlayWhenReadyName = playerInterfaceMethods.first {
            it.returnType == "V" && it.parameterTypes == listOf("Z")
        }.name

        val releaseName = requireNotNull(classOf(EXO_PLAYER_TYPE)).methods.first {
            it.returnType == "V" && it.parameterTypes.isEmpty() && !it.isConstructor
        }.name

        // PlaybackInfo class (crf) - field on ExoPlayer impl hierarchy with >=3 int + >=1 long fields
        // and no interfaces (rules out the inner engine handler cqb which also matches field counts).
        val exoImplFields = allFieldsInHierarchy(exoPlayerImplType)
        val playbackInfoClass = exoImplFields.map { it.fieldType }.distinct()
            .mapNotNull(::classOf)
            .single { cls ->
                cls.method("<init>") != null &&
                    cls.interfaces.isEmpty() &&
                    cls.fields.count { it.fieldType == "I" } >= 3 &&
                    cls.fields.count { it.fieldType == "J" } >= 1
            }
        val playbackInfoType = playbackInfoClass.descriptor
        val playbackStateFieldName = playbackInfoClass.fields.first { it.fieldType == "I" }.name

        // getPlaybackState - ()I on the ExoPlayer impl hierarchy that reads PlaybackInfo + first int field.
        val getPlaybackStateName = exoImplMethods.first { method ->
            method.returnType == "I" &&
                method.parameterTypes.isEmpty() &&
                method.instructions.any { it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.fieldType == playbackInfoType } &&
                method.instructions.any { it.opcode == Opcode.IGET && it.fieldRef?.name == playbackStateFieldName }
        }.name

        // getDuration - ()J containing the C.TIME_UNSET literal (-9223372036854775807L).
        val getDurationName = exoImplMethods.first { method ->
            method.returnType == "J" &&
                method.parameterTypes.isEmpty() &&
                method.instructions.any { it.literal == -9223372036854775807L }
        }.name

        // getCurrentPosition - ()J that invokes a helper taking PlaybackInfo and returning long.
        val getCurrentPositionName = exoImplMethods.first { method ->
            method.returnType == "J" &&
                method.parameterTypes.isEmpty() &&
                method.name != getDurationName &&
                method.instructions.any { insn ->
                    (insn.opcode == Opcode.INVOKE_DIRECT || insn.opcode == Opcode.INVOKE_VIRTUAL) &&
                        insn.methodRef?.let { it.parameterTypes == listOf(playbackInfoType) && it.returnType == "J" } == true
                }
        }.name

        // Listener wrapper (cau) - has a CopyOnWriteArraySet field and is
        // referenced as a field on the ExoPlayer impl class.
        // 9.40: the wrapper (ListenerSet, dhv) holds its set in a field typed
        // AbstractCollection (the CopyOnWriteArraySet is only a constructor parameter), and an
        // unrelated class (cbc, a frame-metadata broadcaster) also has a CopyOnWriteArraySet
        // field and is referenced from the ExoPlayer impl. The wrapper is therefore also
        // required to declare at least two (Object)V methods (add/remove); the AbstractCollection
        // shape is only accepted when its constructor takes the CopyOnWriteArraySet.
        val listenerWrapperClass = exoPlayerImplClass.fields.map { it.fieldType }.distinct()
            .mapNotNull(::classOf)
            .single { cls ->
                !cls.descriptor.contains("ExoPlayer") &&
                    cls.methods.any { it.info.accessFlags.toInt() == (AccessFlags.PUBLIC or AccessFlags.FINAL) } &&
                    cls.isListenerSet()
            }
        val listenerSetInWrapper = (
            listenerWrapperClass.fields.firstOrNull { it.fieldType == COPY_ON_WRITE_ARRAY_SET }
                // 9.40: the set is declared as AbstractCollection.
                ?: listenerWrapperClass.fields.first { it.fieldType == ABSTRACT_COLLECTION }
            ).ref
        val listenerWrapperField = exoPlayerImplClass.fields.first { it.fieldType == listenerWrapperClass.descriptor }

        // cqbField - the dlk-typed field on the shared callback hierarchy.
        // cqb implements dlk, and dll.h is declared as type dlk.  The cqb
        // constructor checks checkState(dll.h == null), so we must null this.
        val allCallbackFields = allFieldsInHierarchy(sharedCallbackClass.descriptor)
        val cqbField = allCallbackFields.firstOrNull { field ->
            field.fieldType.startsWith("L") && field.fieldType != OBJECT_TYPE &&
                classOf(field.fieldType)?.let { it.isInterface && it.method("<clinit>") == null } == true
        } ?: error(
            "cqbField (interface-typed field for dlk) not found in ${sharedCallbackClass.descriptor} hierarchy. " +
                "Fields: ${allCallbackFields.map { "${it.classDescriptor}->${it.name}:${it.fieldType}" }}"
        )

        // dltField - the dlt-typed field on the shared callback hierarchy.
        // dll.i is declared as type dlt.  Find it as the non-cqb, non-List,
        // non-session L-typed field with an abstract class type.
        val dltCallbackFieldOnShared = allCallbackFields.firstOrNull { field ->
            field != cqbField &&
                field.fieldType.startsWith("L") &&
                field.fieldType != OBJECT_TYPE &&
                field.fieldType != "Ljava/util/List;" &&
                field.fieldType != sessionFieldRef.fieldType &&
                classOf(field.fieldType)?.let { it.isAbstract || it.isInterface } == true
        } ?: error(
            "dltCallbackType not found in ${sharedCallbackClass.descriptor} hierarchy. " +
                "Fields: ${allCallbackFields.map { "${it.classDescriptor}->${it.name}:${it.fieldType}" }}"
        )

        val exoFields = exoPlayerImplClass.fields
        val dltFieldOnExo = exoFields.firstOrNull { it.fieldType == dltCallbackFieldOnShared.fieldType }
            ?: error("DLT field of type ${dltCallbackFieldOnShared.fieldType} not found on $exoPlayerImplType")

        // Internal listener field - the field immediately after the dlt field.
        val internalListenerField = exoFields.getOrNull(exoFields.indexOf(dltFieldOnExo) + 1)
            ?: error("Internal listener field (after DLT) not found on $exoPlayerImplType")

        // Shared state bxk field - the playlist/timeline handle that cup.V()
        // assigns. Find it by locating the V(bxk, Looper) method: the non-Looper
        // parameter type is bxk.
        // Search the concrete class, its superclass hierarchy, its interfaces,
        // and the field's declared type for the V(bxk, Looper) method.
        val sharedStateMethodPool = buildList {
            addAll(allMethodsInHierarchy(sharedStateClass.descriptor))
            if (sharedStateFieldRef.fieldType != sharedStateClass.descriptor) {
                classOf(sharedStateFieldRef.fieldType)?.let { addAll(it.methods) }
            }
            hierarchy(sharedStateClass.descriptor).forEach { cls ->
                cls.interfaces.mapNotNull(::classOf).forEach { addAll(it.methods) }
            }
        }
        // Strategy 1: look for V(bxk, Looper) in the full method pool.
        val bxkType = sharedStateMethodPool.firstNotNullOfOrNull { method ->
            val types = method.parameterTypes
            when {
                types.size != 2 -> null
                types[1] == looperType -> types[0]
                types[0] == looperType -> types[1]
                else -> null
            }
        } ?: run {
            // Strategy 2: the first concrete object field of the shared state class that is not a
            // standard Java type.
            val standardTypes = setOf(
                OBJECT_TYPE, "Ljava/lang/String;",
                "Ljava/util/List;", "Ljava/util/Map;", "Ljava/util/Set;",
                "Ljava/util/ArrayList;", "Ljava/util/HashMap;",
                "Landroid/util/SparseArray;", "Landroid/os/Handler;",
                looperType, COPY_ON_WRITE_ARRAY_SET,
            )
            sharedStateClass.fields.firstOrNull { field ->
                field.fieldType.startsWith("L") && field.fieldType !in standardTypes && !field.isStatic
            }?.fieldType
        } ?: error(
            "bxk type not found on ${sharedStateClass.descriptor} - " +
                "no V(X,Looper) method and no concrete-field fallback. " +
                "Fields: ${sharedStateClass.fields.map { "${it.name}:${it.fieldType}" }}"
        )
        val timelineField = sharedStateClass.fields.firstOrNull { it.fieldType == bxkType }
            ?: error("Timeline field of type $bxkType not found on ${sharedStateClass.descriptor}")

        // MedialibPlayer fields - must be an instance field.
        val playerChainField = medialibPlayerClass.fields.first {
            !it.isStatic && it.fieldType.startsWith("L") && it.fieldType != OBJECT_TYPE
        }

        val playNextInQueueMethod = medialibPlayerClass.methods.first { method ->
            method.returnType == "V" && method.parameterTypes.isEmpty() &&
                method.instructions.any { it.stringValue?.contains("playNextInQueue") == true }
        }

        // Delegate chain classes - every class that DIRECTLY implements the
        // playerChain interface AND directly holds a self-typed "next" field
        // (the decorator pattern).  The runtime delegate-walk in
        // getCoordinatorFromAtad hops chain.patch_getDelegate() until it reaches
        // a non-DelegateAccess (the coordinator), so EVERY decorator class in the
        // chain must carry DelegateAccess.
        //
        // 9.10-9.21: a single recursively-wrapped decorator (atux/auyx) - one match.
        // 9.23+: multiple distinct decorators (e.g. avel + avfa) - all must match,
        // else the walk dies on the first uncovered hop (#9.23 "Traversed 0 → avfa").
        // Subclasses that only INHERIT the interface+field (e.g. avfg extends avel)
        // are intentionally NOT matched here - they inherit DelegateAccess and the
        // delegate field from their injected base.
        val playerChainInterfaceType = playerChainField.fieldType
        val delegateClasses = bytecode.classesImplementing(playerChainInterfaceType)
            .filter { cls -> !cls.isInterface && cls.fields.any { it.fieldType == playerChainInterfaceType } }
            .map { cls -> cls to cls.fields.first { it.fieldType == playerChainInterfaceType } }
        if (delegateClasses.isEmpty()) {
            error("No delegate chain class implementing $playerChainInterfaceType with a self-typed field was found")
        }

        // Listener element class (cat) - stored inside cau's CopyOnWriteArraySet.
        // Found by looking for NEW_INSTANCE instructions in cau's methods.
        //
        // Match the element class structurally (avoid R8 name "a"): any class allocated
        // via NEW_INSTANCE inside cau's methods that has an Object-typed field — that
        // field holds the actual listener reference.  Use the FIRST Object-typed field
        // (typically there's only one; if there are more, the first is the listener slot
        // because R8 puts the constructor-assigned field first).
        // 9.40: the wrapper class (dhv) is a merged class whose other methods allocate unrelated
        // classes that also carry an Object field (e.g. hfq, pw), so the element class is looked
        // up first in the single-parameter non-constructor methods (the add() method) and only
        // then in every method (the original behaviour).
        fun elementTypesIn(methods: List<Method>) = methods
            .filter { it.name != "<clinit>" }
            .flatMap { method -> method.instructions.filter { it.opcode == Opcode.NEW_INSTANCE }.mapNotNull { it.typeRef } }
            .distinct()
        fun isElementType(type: String) = classOf(type)?.let { cls ->
            !AccessFlags.SYNTHETIC.isSet(cls.info.accessFlags) && cls.fields.any { it.fieldType == OBJECT_TYPE }
        } == true
        val listenerElementType = elementTypesIn(
            listenerWrapperClass.methods.filter { method ->
                method.parameterTypes.size == 1 && !method.isConstructor && !method.isStatic
            },
        ).firstOrNull(::isElementType)
            ?: elementTypesIn(listenerWrapperClass.methods).first(::isElementType)
        val listenerElementClass = requireNotNull(classOf(listenerElementType))
        val listenerElementField = listenerElementClass.fields.first { it.fieldType == OBJECT_TYPE }

        log.debug(
            """
                CrossfadePatch discovery:
                coordinator    = $coordinatorType
                exoPlayerImpl  = $exoPlayerImplType
                session        = ${sessionClass.descriptor}
                factory        = ${factoryClass.descriptor}
                sharedState    = ${sharedStateClass.descriptor} (field type: ${sharedStateFieldRef.fieldType})
                sharedCallback = ${sharedCallbackClass.descriptor} (field type: ${sharedCallbackFieldRef.fieldType})
                videoSurface   = ${videoSurfaceClass.descriptor}
                medialibPlayer = ${medialibPlayerClass.descriptor}
                videoToggle    = ${videoToggleClass.descriptor}
                delegateChain  = ${delegateClasses.joinToString { "${it.first.descriptor}(${it.second.name})" }}
                listenerElem   = $listenerElementType (field: ${listenerElementField.name})
                timelineField  = ${timelineField.name} (bxk type: $bxkType)
                cqbField       = ${cqbField.classDescriptor}->${cqbField.name}
                dltOnShared    = ${dltCallbackFieldOnShared.name}
                dltOnExo       = ${dltFieldOnExo.name}
                internalLsnr   = ${internalListenerField.name}
                listenerWrap   = ${listenerWrapperField.name} → ${listenerSetInWrapper.name}
                playerChain    = ${playerChainField.name}
                guardField     = ${guardField?.let { "${guardClass.descriptor}->${it.name}:${it.fieldType}" } ?: "n/a"}
            """.trimIndent()
        )

        // --- PlayerCoordinatorAccess on athu ---
        val coordinator = coordinatorClass.target()
        coordinatorClass.addInterface(COORDINATOR_INTERFACE)
        coordinator.addFieldGetter("patch_getExoPlayer", exoPlayerField)
        coordinator.addFieldSetter("patch_setExoPlayer", exoPlayerField)
        coordinator.addFieldGetter("patch_getSession", sessionFieldRef)
        coordinator.addFieldGetter("patch_getLoadControl", loadControlField)
        coordinator.addFieldGetter("patch_getSharedState", sharedStateFieldRef)
        coordinator.addFieldGetter("patch_getSharedCallback", sharedCallbackFieldRef)
        coordinator.addFieldGetter("patch_getVideoSurface", videoSurfaceField)

        val playerVolumeField = PlayerVolumeFingerprintMatch1.field()
        coordinator.addMethod("patch_getVolume", "()F") { returnValue(thisObject.field(playerVolumeField)) }

        // patch_playNextInQueueDirect: calls the coordinator's own playNextInQueue (auih.y()V)
        // directly. This is required because the auto-advance monitor and
        // onBeforePlayNext re-invoke cannot use atad.patch_playNextInQueue() (atzq.p()V) —
        // that method calls invoke-interface Lausd->y()V, but auih does NOT implement Lausd,
        // so the call never reaches the hooked auih.y()V and onBeforePlayNext never fires.
        coordinator.addMethod("patch_playNextInQueueDirect", "()V") {
            thisObject.call(PlayNextInQueueFingerprint)
            returnVoid()
        }

        // --- Coordinator player-transition bridge (9.x UI binding fix) ---
        // Find the coordinator's internal method that properly handles player transitions.
        // Unlike a raw iput-object, this method: reads the old player from the field,
        // calls removeListener on it, writes the new player, calls addListener on the new
        // player — keeping the coordinator's MedialibPlayerEvents listener properly bound.
        // Identified by: (a) writes to exoPlayerField, (b) has virtual/interface calls.
        // Compatible types: the exact ExoPlayer type, the Player interface, or Object.
        val exoCompatibleTypes = setOf(EXO_PLAYER_TYPE, playerInterfaceType, OBJECT_TYPE, exoPlayerField.fieldType)
        val coordinatorPlayerTransitionMethod = coordinatorClass.methods
            .filter { method ->
                !method.isConstructor &&
                    !method.isStatic &&
                    method.parameterTypes.size == 1 &&
                    method.instructionCount > 0 &&
                    method.parameterTypes.first() in exoCompatibleTypes
            }
            .firstOrNull { method ->
                // The iput-object must write to the exact same field (match name AND defining class)
                val hasExoFieldWrite = method.instructions.any { insn ->
                    insn.opcode == Opcode.IPUT_OBJECT &&
                        insn.fieldRef?.let { it.name == exoPlayerField.name && it.definingClass == coordinatorType } == true
                }
                hasExoFieldWrite && method.instructions.any {
                    it.opcode == Opcode.INVOKE_VIRTUAL || it.opcode == Opcode.INVOKE_INTERFACE
                }
            }

        val transitionParamType = coordinatorPlayerTransitionMethod?.parameterTypes?.first() ?: exoPlayerField.fieldType

        log.debug(
            if (coordinatorPlayerTransitionMethod != null)
                "Coordinator player-transition method found: ${coordinatorPlayerTransitionMethod.descriptor}"
            else
                "Coordinator player-transition method NOT found — patch_setPlayerWithBindings uses a raw field write"
        )

        // patch_setPlayerWithBindings: calls the internal transition method (preferred)
        // or falls back to a raw field write if the method was not found.
        val cwhField = exoPlayerCwhField
        val cwhListenerField = coordinatorCwhListenerField
        val listenerType = cwhListenerType
        coordinator.addMethod("patch_setPlayerWithBindings", "($OBJECT_TYPE)V") {
            if (coordinatorPlayerTransitionMethod != null) {
                thisObject.call(coordinatorPlayerTransitionMethod.target(), param(0).cast(transitionParamType))
            } else if (lctrType != null && cwhField != null && cwhListenerField != null && listenerType != null) {
                // 9.x fix: register coordinator's cwh listener (auih.k) on factory_cwh.
                // crb (ExoPlayer's ComponentListener) dispatches ALL playback events to
                // crh.j — a public final field on ExoPlayer set once in the constructor.
                // After swapping auih.h to factory_exo, events go to factory_cwh (crh.j),
                // but auih.k was only registered on coordinator_cwh.b — so MediaSession
                // never got PLAYING events.
                // Fix: read factory_cwh from factory_exo.j, then call factory_cwh.B(auih.k).
                // 9.40: the collector is a class and its add-listener method name differs;
                // on 9.15 it is an interface method named B.
                val player = param(0).cast(exoPlayerImplType)
                val cwh = player.field(cwhField.ref)
                val listener = thisObject.field(cwhListenerField.ref)
                if (cwhIsInterface) {
                    cwh.callInterface(lctrType, cwhAddListenerName, "($listenerType)V", listener)
                } else {
                    cwh.callVirtual(lctrType, cwhAddListenerName, "($listenerType)V", listener)
                }
                thisObject.set(exoPlayerField.ref, player)
            } else {
                thisObject.set(exoPlayerField.ref, param(0).cast(transitionParamType))
            }
            returnVoid()
        }

        // --- ExoPlayerAccess on cpp ---
        val exoPlayer = exoPlayerImplClass.target()
        exoPlayerImplClass.addInterface(EXO_PLAYER_INTERFACE)

        fun exoBridgeTarget(targetName: String, returnType: String, parameterTypes: List<String> = emptyList()) =
            exoImplMethods.firstOrNull {
                it.name == targetName && it.returnType == returnType && it.parameterTypes == parameterTypes
            } ?: error("Bridge target $targetName(${parameterTypes.joinToString("")})$returnType not found in $exoPlayerImplType hierarchy")

        fun addExoBridge(bridgeName: String, targetName: String, returnType: String, parameterType: String? = null) {
            val target = exoBridgeTarget(targetName, returnType, listOfNotNull(parameterType))
            exoPlayer.addMethod(bridgeName, target.proto) {
                val result = if (parameterType != null) {
                    thisObject.callVirtual(target.owner, target.name, target.proto, param(0))
                } else {
                    thisObject.callVirtual(target.owner, target.name, target.proto)
                }
                if (returnType == "V") returnVoid() else returnValue(result)
            }
        }

        addExoBridge("patch_getPlaybackState", getPlaybackStateName, "I")
        addExoBridge("patch_getCurrentPosition", getCurrentPositionName, "J")
        addExoBridge("patch_getDuration", getDurationName, "J")
        addExoBridge("patch_setVolume", setVolumeName, "V", "F")
        addExoBridge("patch_setPlayWhenReady", setPlayWhenReadyName, "V", "Z")
        addExoBridge("patch_release", releaseName, "V")

        // patch_addListener — calls cau.add(rawListener) on this player's listener wrapper,
        // creating a fresh cat wrapper properly bound to the new player.
        //
        // The NEW_INSTANCE of cat lives inside cau.add() (the ListenerHolderSet.add method),
        // NOT inside ExoPlayerImpl.addListener() which merely delegates to cau.add().
        val cauAddMethod = listenerWrapperClass.methods.firstOrNull { method ->
            !method.isStatic &&
                !method.isConstructor &&
                method.parameterTypes.size == 1 &&
                method.instructions.any { it.opcode == Opcode.NEW_INSTANCE && it.typeRef == listenerElementType }
        }
        val cauAddParamType = cauAddMethod?.parameterTypes?.first()
        log.debug(
            if (cauAddMethod != null)
                "patch_addListener → ${listenerWrapperClass.descriptor}->${cauAddMethod.name}($cauAddParamType) [via wrapper]"
            else
                "patch_addListener: cau.add method not found — injecting no-op fallback"
        )

        // 9.x: direct listener set (Lcrh.N) — a CopyOnWriteArraySet field directly on
        // ExoPlayerImpl (NOT the cau ListenerHolderSet). The coordinator's b:Lcou listener
        // is registered here via O(Lcou;)V. We need direct access to move it on player swap.
        val directListenerSetField = exoImplFields.firstOrNull { it.fieldType == COPY_ON_WRITE_ARRAY_SET }
        if (directListenerSetField == null) {
            log.warn("9.x: direct listener set field (Lcrh.N) not found on $exoPlayerImplType")
        }

        // 9.x: coordinator's Player.Listener field (auge.b:Lcou) — Player.Listener type
        // is the same as cauAddParamType (the type cau.add() accepts).
        val coordinatorListenerField = cauAddParamType?.let { paramType ->
            (coordinatorClass.fields.firstOrNull { it.fieldType == paramType }
                ?: coordinatorClass.fields.firstOrNull { field ->
                    field.fieldType.startsWith("L") && classOf(field.fieldType)?.interfaces?.contains(paramType) == true
                }).also {
                if (it == null) log.warn("9.x: coordinator listener field (type $paramType or implementor) not found on $coordinatorType")
            }
        }

        exoPlayer.addMethod("patch_addListener", "($OBJECT_TYPE)V") {
            // Without cau.add this is a no-op; migrateListeners warns.
            if (cauAddMethod != null) {
                thisObject.field(listenerWrapperField.ref).call(cauAddMethod.target(), param(0).cast(cauAddParamType!!))
            }
            returnVoid()
        }

        // patch_getListenerSet navigates through the wrapper: cpp.h → cau.c
        exoPlayer.addMethod("patch_getListenerSet", "()$OBJECT_TYPE") {
            returnValue(thisObject.field(listenerWrapperField.ref).field(listenerSetInWrapper))
        }

        exoPlayer.addFieldGetter("patch_getInternalListener", internalListenerField)
        exoPlayer.addFieldSetter("patch_setDltCallback", dltFieldOnExo)

        // 9.x only: patch_getCoordinatorListener returns coordinator.b:Lcou (Player.Listener)
        // registered into ExoPlayer's direct N set.
        if (coordinatorListenerField != null) {
            coordinator.addFieldGetter("patch_getCoordinatorListener", coordinatorListenerField)
        }

        // 9.x only: patch_addDirectListener / patch_removeDirectListener operate on Lcrh.N
        // (the direct CopyOnWriteArraySet, bypassing the cau ListenerHolderSet).
        // Used to move the coordinator's b:Lcou listener between players on player swap.
        if (directListenerSetField != null) {
            val directListeners = directListenerSetField.ref
            exoPlayer.addMethod("patch_addDirectListener", "($OBJECT_TYPE)V") {
                thisObject.field(directListeners).callVirtual(COPY_ON_WRITE_ARRAY_SET, "add", "($OBJECT_TYPE)Z", param(0))
                returnVoid()
            }
            exoPlayer.addMethod("patch_removeDirectListener", "($OBJECT_TYPE)V") {
                thisObject.field(directListeners).callVirtual(COPY_ON_WRITE_ARRAY_SET, "remove", "($OBJECT_TYPE)Z", param(0))
                returnVoid()
            }
            // patch_getDirectListenerCount — returns Lcrh.N.size() for diagnostic logging.
            exoPlayer.addMethod("patch_getDirectListenerCount", "()I") {
                returnValue(thisObject.field(directListeners).callVirtual(COPY_ON_WRITE_ARRAY_SET, "size", "()I"))
            }
        }

        // 9.x only: patch_detachCwhFromEventDispatch — removes coordinator_cwh from this
        // ExoPlayer's crh.h:Lcgd event dispatch set. Called on the OUTGOING player before
        // it is released so its release-time isPlayingChanged(false) doesn't reach MediaSession
        // via cwh.b (the boolean is captured at source and never re-queried from cwh.g).
        //
        // The "remove" method on Lcgd is found by bytecode inspection (not by hardcoded
        // name "e"): among the (Object):V methods on Lcgd, the remove method is the one
        // whose body invokes CopyOnWriteArraySet.remove() on the wrapped set.
        val dispatchField = eventDispatchField
        if (dispatchField != null && cwhField != null) {
            val cgdType = dispatchField.fieldType
            val cgdRemoveMethodName = requireNotNull(classOf(cgdType)).methods.firstOrNull { m ->
                m.parameterTypes == listOf(OBJECT_TYPE) &&
                    m.returnType == "V" &&
                    m.instructions.any {
                        it.methodRef?.let { ref -> ref.definingClass == COPY_ON_WRITE_ARRAY_SET && ref.name == "remove" } == true
                    }
            }?.name ?: "e" // fallback to historical name if bytecode scan fails

            exoPlayer.addMethod("patch_detachCwhFromEventDispatch", "()V") {
                thisObject.field(dispatchField.ref)
                    .callVirtual(cgdType, cgdRemoveMethodName, "($OBJECT_TYPE)V", thisObject.field(cwhField.ref))
                returnVoid()
            }
        }

        // 9.x only: suppress cwh.U() during crossfade releases.
        //
        // Root cause of the pause/seek UI regression:
        //   crh.P() (ExoPlayer.release()) calls crh.j.U()V on the SHARED singleton cwh.
        //   cwh.U() posts a Lcvu Runnable to cwh.h (the handler).
        //   cvu.run() then calls cwh.b.d() — releasing the Lcgd that holds cwh's Lctu
        //   listeners, including auih.k (the MediaSession listener).
        //   cgd.d() calls CopyOnWriteArraySet.clear() AND sets cgd.i = true (prevents
        //   future adds). All listeners are gone; MediaSession can no longer receive any
        //   events (isPlayingChanged, onPositionDiscontinuity, etc.).
        //
        // In normal (non-crossfade) operation there is only one ExoPlayer, so destroying
        // cwh.b on release is fine — there is no subsequent player to receive events.
        // In crossfade, two ExoPlayer instances share the SAME cwh singleton. Releasing
        // the old player must NOT destroy the shared listener infrastructure used by
        // the new player.
        //
        // Fix: return early from cwh.U()V while CrossfadeManager.suppressCwhU is set.
        // releasePlayer() sets it true before calling patch_release() and false in a
        // finally block — synchronously blocking the Runnable from ever being posted,
        // leaving cwh.b intact.
        if (dispatchField != null && lctrType != null) {
            suppressCollectorRelease(lctrType, dispatchField.fieldType, exoPlayerImplClass)
        }

        // --- SessionAccess on atgd ---
        sessionClass.addInterface(SESSION_INTERFACE)
        sessionClass.target().addFieldGetter("patch_getFactory", factoryField)

        // --- PlayerFactoryAccess on atih ---
        // On 9.x, the ExoPlayer constructor checks a single-attachment guard field on
        // the sharedState's abstract superclass and refuses to attach if it's already
        // set. We clear it before calling the factory so the new player can attach.
        factoryClass.addInterface(FACTORY_INTERFACE)
        // 9.40: the single-attachment guard field (TrackSelector listener) is private, so the
        // factory class cannot write it; the field is cleared by a helper added to its own
        // class instead. A public field (9.15) keeps the direct write.
        val clearGuard = if (guardClass != null && guardField != null && !AccessFlags.PUBLIC.isSet(guardField.accessFlags)) {
            guardClass.target().addMethod("patch_clearGuard", "()V") {
                thisObject.set(guardField.ref, nullObject)
                returnVoid()
            }
        } else {
            null
        }
        factoryClass.target().addMethod("patch_createPlayer", "($OBJECT_TYPE${OBJECT_TYPE}I)$OBJECT_TYPE") {
            val coordinatorObject = param(0).cast(coordinatorType)
            if (guardClass != null && guardField != null) {
                val sharedState = coordinatorObject.field(sharedStateFieldRef).cast(guardClass.descriptor)
                if (clearGuard != null) sharedState.call(clearGuard) else sharedState.set(guardField.ref, nullObject)
            }
            returnValue(
                thisObject.call(factoryMethod.target(), coordinatorObject, param(1).cast(loadControlType), param(2))
            )
        }

        // --- SharedStateAccess on concrete shared state class ---
        sharedStateClass.addInterface(SHARED_STATE_INTERFACE)
        sharedStateClass.target().apply {
            addFieldGetter("patch_getTimeline", timelineField)
            addFieldSetter("patch_setTimeline", timelineField)
        }

        // --- SharedCallbackAccess on concrete shared callback class ---
        sharedCallbackClass.addInterface(SHARED_CALLBACK_INTERFACE)
        sharedCallbackClass.target().apply {
            addFieldGetter("patch_getCqb", cqbField)
            addFieldSetter("patch_setCqb", cqbField)
            addFieldGetter("patch_getDlt", dltCallbackFieldOnShared)
            addFieldSetter("patch_setDlt", dltCallbackFieldOnShared)
        }

        // --- VideoSurfaceAccess ---
        videoSurfaceClass.addInterface(VIDEO_SURFACE_INTERFACE)
        videoSurfaceClass.target().addFieldSetter("patch_setPlayerReference", videoSurfaceExoField)

        // --- MedialibPlayerAccess on atad ---
        val medialibPlayer = medialibPlayerClass.target()
        medialibPlayerClass.addInterface(MEDIALIB_PLAYER_INTERFACE)
        medialibPlayer.addFieldGetter("patch_getPlayerChain", playerChainField)
        medialibPlayer.addMethod("patch_playNextInQueue", "()V") {
            thisObject.call(playNextInQueueMethod.target())
            returnVoid()
        }
        // patch_forceStopVideo: calls atad.stopVideo(REASON_DIRECTOR_RESET=5) through the
        // hooked method. Used by the auto-advance monitor to trigger early crossfade setup.
        medialibPlayer.addMethod("patch_forceStopVideo", "()V") {
            thisObject.call(StopVideoFingerprint, int(5))
            returnVoid()
        }
        // patch_forceLoadVideo: calls atad.stopVideo(REASON_STOP=1) through the hooked method.
        // On 9.x the monitor calls this after patch_forceStopVideo to drive the loadVideo
        // chain on the freshly-swapped new player (since stopVideo(5) alone does not call
        // stopVideo(1), and patch_playNextInQueueDirect defers until natural track end).
        medialibPlayer.addMethod("patch_forceLoadVideo", "()V") {
            thisObject.call(StopVideoFingerprint, int(1))
            returnVoid()
        }
        // patch_loadVideoWith: re-issue loadVideo (atzq.o) with a cached descriptor
        // (the aues PlaybackStartDescriptor).  Used by the REPEAT_SINGLE path to load
        // the SAME song onto the freshly-swapped crossfade player (crossfade-onto-self)
        // instead of advancing the queue.
        val loadVideoDescriptorType = LoadVideoFingerprint.parameterTypes.first()
        medialibPlayer.addMethod("patch_loadVideoWith", "($OBJECT_TYPE)V") {
            thisObject.call(LoadVideoFingerprint, param(0).cast(loadVideoDescriptorType))
            returnVoid()
        }

        // --- VideoToggleAccess on nba ---
        addVideoToggleAccess(videoToggleClass)

        // --- DelegateAccess on every delegate chain class ---
        // One class on 9.10-9.21; multiple on 9.23+ (covers e.g. avel + avfa) so the runtime
        // delegate-walk can traverse every hop to the coordinator.
        delegateClasses.forEach { (delegateClass, delegateField) ->
            delegateClass.addInterface(DELEGATE_INTERFACE)
            delegateClass.target().addFieldGetter("patch_getDelegate", delegateField)
        }

        // --- ListenerWrapperAccess on cat (listener element class) ---
        listenerElementClass.addInterface(LISTENER_WRAPPER_INTERFACE)
        listenerElementClass.target().addFieldGetter("patch_getWrappedListener", listenerElementField)
    }
}

/**
 * A listener set wrapper: it holds a CopyOnWriteArraySet (9.40: typed AbstractCollection, with the
 * set passed to its constructor) and has at least two (Object)V methods, one adding and one removing.
 */
private fun DexClass.isListenerSet(): Boolean {
    val hasCopyOnWriteSet = fields.any { it.fieldType == COPY_ON_WRITE_ARRAY_SET } ||
        (fields.any { it.fieldType == ABSTRACT_COLLECTION } &&
            methods.any { m -> m.isConstructor && COPY_ON_WRITE_ARRAY_SET in m.parameterTypes })
    val objectVoidMethodCount = methods.count { m -> m.parameterTypes == listOf(OBJECT_TYPE) && m.returnType == "V" }
    return hasCopyOnWriteSet && objectVoidMethodCount >= 2
}

/**
 * Skips the collector release (cwh.U()) while CrossfadeManager.suppressCwhU is set.
 */
private fun PatchRuntime.suppressCollectorRelease(lctrType: String, cgdType: String, exoPlayerImplClass: DexClass) {
    // Find cwh.U()V: the method named "U" with no params/void return on the concrete
    // class that (a) implements the Lctr interface and (b) has a non-static Lcgd field.
    val collectorRelease = bytecode.classesImplementing(lctrType)
        .filter { cls -> cls.fields.any { it.fieldType == cgdType && !it.isStatic } }
        .firstNotNullOfOrNull { it.method("U", "()V") }
    if (collectorRelease != null) {
        collectorRelease.target().before {
            whenTrue(staticField(CrossfadeManager.suppressCwhU)) { returnVoid() }
        }
        return
    }

    // YT Music 9.40.51 removed collector U()V;
    // the release is inlined into ExoPlayerImpl release (posts new Runnable(collector, 9)
    // to the collector handler). Skip from the handler read through that post while suppressCwhU is set instead.
    val releaseMethod = exoPlayerImplClass.methods.firstOrNull { m ->
        m.returnType == "V" && m.parameterTypes.isEmpty() && !m.isStatic &&
            m.instructions.any { it.stringValue == "Release " }
    }
    val insns = releaseMethod?.instructions.orEmpty()
    // iget-object vX, <collector>, Lcollector;->handler:Lh;  ...  invoke-interface {vX, vR}, Lh;->d(Runnable)V
    val guardAndPost = insns.indices.firstNotNullOfOrNull { i ->
        val field = insns[i].takeIf { it.opcode == Opcode.IGET_OBJECT }?.fieldRef
            ?.takeIf { it.definingClass == lctrType } ?: return@firstNotNullOfOrNull null
        val j = (i + 1..minOf(i + 8, insns.size - 1)).firstOrNull { j ->
            insns[j].opcode == Opcode.INVOKE_INTERFACE && insns[j].methodRef?.let {
                it.definingClass == field.fieldType && it.parameterTypes == listOf("Ljava/lang/Runnable;") && it.returnType == "V"
            } == true
        } ?: return@firstNotNullOfOrNull null
        // Require a new-instance + invoke-direct <init>(Object;I) between (Runnable post)
        val between = insns.subList(i + 1, j)
        (i to j).takeIf {
            between.any { it.opcode == Opcode.NEW_INSTANCE } &&
                between.any { b ->
                    b.opcode == Opcode.INVOKE_DIRECT && b.methodRef?.let {
                        it.name == "<init>" && (it.parameterTypes == listOf(OBJECT_TYPE, "I") ||
                            it.parameterTypes == listOf(OBJECT_TYPE, "I", "[B"))
                    } == true
                }
        }
    }
    if (releaseMethod == null || guardAndPost == null) {
        log.warn("9.x: suppressCwhU injection failed: collector release not found")
        return
    }
    val (guardIndex, postIndex) = guardAndPost
    val release = releaseMethod.target()
    val post = insns[postIndex].methodRef!!
    val afterPost = release
        .points { invoke(Opcode.INVOKE_INTERFACE) { owner(post.definingClass); name(post.name); params("Ljava/lang/Runnable;") } }
        .all.single { it.index == postIndex }
        .next { where { true } }
    release.points { opcode(Opcode.IGET_OBJECT); field { owner(lctrType) } }
        .all.single { it.index == guardIndex }
        .before { whenTrue(staticField(CrossfadeManager.suppressCwhU)) { jumpTo(afterPost) } }
}

private fun PatchRuntime.addVideoToggleAccess(videoToggleClass: DexClass) {
    fun classOf(type: String) = bytecode.findClass(type)
    val videoToggle = videoToggleClass.target()
    videoToggleClass.addInterface(VIDEO_TOGGLE_INTERFACE)

    // 9.40: the first object field of the toggle class is a Provider interface; the state
    // provider (a merged class with the static (state enum)Z helpers) is a later field.
    // Prefer the field whose class declares a static (enum)Z method; the original
    // "first object field" is kept as the fallback.
    fun isEnumType(type: String) = classOf(type)?.superclass == "Ljava/lang/Enum;"
    fun DexClass.hasStaticEnumCheck(enumType: String? = null) = methods.any { method ->
        method.isStatic &&
            method.returnType == "Z" &&
            method.parameterTypes.size == 1 &&
            (enumType?.let { method.parameterTypes[0] == it } ?: isEnumType(method.parameterTypes[0]))
    }
    val stateProviderField = videoToggleClass.fields.firstOrNull { field ->
        field.fieldType.startsWith("L") && classOf(field.fieldType)?.hasStaticEnumCheck() == true
    } ?: videoToggleClass.fields.first { it.fieldType.startsWith("L") }
    val stateProviderClass = requireNotNull(classOf(stateProviderField.fieldType))
    val stateProvider = stateProviderClass.target()

    // getState returns an enum (nlv) representing the current playback
    // content mode.  We find it as the first no-arg method returning a
    // non-Object, non-primitive type.
    // 9.40: the provider is a merged class with many no-arg getters;
    // the state getter is the one returning the state enum that the
    // class's static (enum)Z helpers take.
    val getStateMethod = stateProviderClass.methods.first { method ->
        method.parameterTypes.isEmpty() &&
            !method.isConstructor &&
            method.returnType != OBJECT_TYPE &&
            isEnumType(method.returnType) &&
            stateProviderClass.hasStaticEnumCheck(method.returnType)
    }
    val stateType = getStateMethod.returnType

    // isAudioMode is the static (stateType)Z method.
    val isAudioModeMethod = stateProviderClass.methods.first { method ->
        method.isStatic && method.returnType == "Z" && method.parameterTypes == listOf(stateType)
    }

    videoToggle.addMethod("patch_isAudioMode", "()Z") {
        val state = thisObject.field(stateProviderField.ref).call(getStateMethod.target())
        returnValue(call(isAudioModeMethod.target(), state))
    }

    // setState is the instance void method on nlw that takes one nlv param.
    val setStateMethod = stateProviderClass.methods.first { method ->
        !method.isStatic &&
            !method.isConstructor &&
            method.returnType == "V" &&
            method.parameterTypes == listOf(stateType) &&
            method.instructions.any { it.opcode == Opcode.IGET_OBJECT }
    }

    // ATV_PREFERRED is the first enum constant (ordinal 0) on the nlv class.
    val stateEnumStaticFields = requireNotNull(classOf(stateType)).fields.filter { field ->
        field.fieldType == stateType &&
            field.isStatic &&
            AccessFlags.FINAL.isSet(field.accessFlags)
    }
    val atvPreferredField = stateEnumStaticFields.first().ref

    videoToggle.addMethod("patch_forceAudioMode", "()V") {
        thisObject.field(stateProviderField.ref).call(setStateMethod.target(), staticField(atvPreferredField))
        returnVoid()
    }

    // patch_triggerToggle calls the actual nba toggle method so the full
    // UI update path fires (reactive observers, button states, content mode).
    videoToggle.addMethod("patch_triggerToggle", "()V") {
        thisObject.call(AudioVideoToggleFingerprint)
        returnVoid()
    }

    // --- Silent mode set: bypass reactive broadcast (chxp) ---
    //
    // patch_forceAudioMode() calls nlw.setState → chxp.mo6606iF which
    // broadcasts to ALL subscribers including nmi, which triggers a
    // navigation/jump that fires stopVideo(5). On repeated video→audio
    // crossfades, the blocked jumps corrupt the loading pipeline.
    //
    // We discover chxp.m34891ax - the internal setter that writes the
    // value via AtomicReference.lazySet WITHOUT iterating subscribers.
    // Bridge methods let CrossfadeManager silently set/restore mode.

    // 1. From setStateMethod's bytecode, find the chxp field on nlw
    val chxpFieldRef = requireNotNull(setStateMethod.instructions.first { it.opcode == Opcode.IGET_OBJECT }.fieldRef)

    // 2. Find the broadcast method (mo6606iF) called from setStateMethod
    val broadcastMethodRef = requireNotNull(
        setStateMethod.instructions.first {
            it.opcode == Opcode.INVOKE_VIRTUAL || it.opcode == Opcode.INVOKE_INTERFACE
        }.methodRef
    )

    // 9.40: the state holder field is declared as Object and cast to the real class right
    // before the broadcast call, so the class is taken from the broadcast call's owner.
    val chxpFieldIsErased = chxpFieldRef.fieldType == OBJECT_TYPE
    val chxpType = if (chxpFieldIsErased) broadcastMethodRef.definingClass else chxpFieldRef.fieldType
    val chxpClass = requireNotNull(classOf(chxpType))

    // 3. Find the broadcast method implementation on the chxp class
    // 4. From broadcast method's bytecode, find the silent setter (m34891ax)
    //    - the first invoke on a non-Object class that takes Object
    val broadcastMethod = chxpClass.methods.first { method ->
        method.name == broadcastMethodRef.name &&
            method.returnType == "V" &&
            method.parameterTypes == listOf(OBJECT_TYPE) &&
            method.instructions.any { it.isObjectSetterCall() }
    }
    val silentSetMethodRef = requireNotNull(broadcastMethod.instructions.first { it.isObjectSetterCall() }.methodRef)

    // 5. Find OMV_PREFERRED - the second enum constant (ordinal 1)
    val omvPreferredField = stateEnumStaticFields[1].ref

    log.debug(
        """
            Silent mode discovery:
            chxpField       = ${chxpFieldRef.definingClass}->${chxpFieldRef.name}
            chxpType        = $chxpType
            broadcastMethod = ${broadcastMethodRef.definingClass}->${broadcastMethodRef.name}
            silentSetMethod = ${silentSetMethodRef.definingClass}->${silentSetMethodRef.name}
            omvPreferred    = ${omvPreferredField.name}
        """.trimIndent()
    )

    // 6. Add public wrapper on chxp class for the silent setter
    val silentSet = chxpClass.target().addMethod("patch_silentSet", "($OBJECT_TYPE)V") {
        thisObject.callVirtual(silentSetMethodRef.definingClass, silentSetMethodRef.name, silentSetMethodRef.proto, param(0))
        returnVoid()
    }

    // 7. Add patch_silentSetState on the state provider class (nlw)
    val silentSetState = stateProvider.addMethod("patch_silentSetState", "($OBJECT_TYPE)V") {
        // 9.40: the field is typed Object, so cast to the real class before the call.
        val chxp = thisObject.field(chxpFieldRef).let { if (chxpFieldIsErased) it.cast(chxpType) else it }
        chxp.call(silentSet, param(0))
        returnVoid()
    }

    // 8. Add patch_forceAudioModeSilent and patch_restoreVideoModeSilent on nba
    videoToggle.addMethod("patch_forceAudioModeSilent", "()V") {
        thisObject.field(stateProviderField.ref).call(silentSetState, staticField(atvPreferredField))
        returnVoid()
    }

    videoToggle.addMethod("patch_restoreVideoModeSilent", "()V") {
        thisObject.field(stateProviderField.ref).call(silentSetState, staticField(omvPreferredField))
        returnVoid()
    }

    // patch_restoreVideoMode (BROADCAST variant) — used when the user pauses crossfade
    // to resync YTM's subscribers (nmi etc.) that may have stale cached state from
    // prior silent toggles.  Calling the broadcast setStateMethod fires chxp.mo6606iF
    // which iterates subscribers; subscribers reconcile, and the next user-initiated
    // video toggle works properly (no black screen from a no-op short-circuit because
    // subscribers thought they were already in the target state).
    videoToggle.addMethod("patch_restoreVideoMode", "()V") {
        thisObject.field(stateProviderField.ref).call(setStateMethod.target(), staticField(omvPreferredField))
        returnVoid()
    }

    // Hook nba constructor so we capture the instance immediately on creation.
    // Songs loaded from the main feed never trigger shouldBlockVideoToggle (which
    // only fires on an explicit audio/video toggle interaction), leaving lastNbaRef
    // null for the entire session. The constructor hook ensures onNbaCreated() runs
    // as soon as nba is instantiated — before any crossfade is attempted.
    val constructor = videoToggleClass.methods
        .filter { it.isConstructor && it.name == "<init>" }
        .maxByOrNull { it.instructionCount }
        ?: error("nba <init> not found in ${videoToggleClass.descriptor}")
    // After the first instruction, the super.<init> call.
    constructor.target().point { where { true } }.after { CrossfadeManager.onNbaCreated(thisObject) }
}

private fun Instruction.isObjectSetterCall() =
    (opcode == Opcode.INVOKE_VIRTUAL || opcode == Opcode.INVOKE_INTERFACE) &&
        methodRef?.let { it.returnType == "V" && it.parameterTypes == listOf(OBJECT_TYPE) } == true
