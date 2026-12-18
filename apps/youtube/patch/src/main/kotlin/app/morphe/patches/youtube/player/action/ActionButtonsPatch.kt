/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.action

import app.morphe.patches.youtube.utils.playservice.is_21_36_or_greater
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings
import app.morphe.extension.youtube.patches.bindings.RestoreOldVideoActionBarPatch
import app.morphe.extension.youtube.patches.components.bindings.ActionButtonsFilter
import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.player.bindings.ActionButtonsPatch
import app.morphe.patches.shared.ANYWHERE
import app.morphe.patches.shared.CLIENT_INFO_CLASS_DESCRIPTOR
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.misc.fix.proto.immutableMethod
import app.morphe.patches.shared.misc.fix.proto.mutableCopyMethod
import app.morphe.patches.shared.misc.request.buildRequestPatch
import app.morphe.patches.shared.misc.request.hookBuildRequest
import app.morphe.patches.shared.misc.spoof.BuildInnerTubeProtoRequestUriFingerprint
import app.morphe.patches.shared.misc.spoof.addMediaSessionOverride
import app.morphe.patches.shared.paramsLike
import app.morphe.patches.youtube.general.spoofappversion.Endpoint
import app.morphe.patches.youtube.general.spoofappversion.addClientVersionHook
import app.morphe.patches.youtube.general.spoofappversion.clientContextHookPatch
import app.morphe.patches.youtube.shared.WatchNextResponseParserFingerprintMatch2
import app.morphe.patches.youtube.shared.WatchNextResponseParserFingerprintMatch5
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.commandrouter.parseProto
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.componentlist.hookElementList
import app.morphe.patches.youtube.utils.componentlist.lazilyConvertedElementHookPatch
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.fix.hype.hypeButtonIconPatch
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_ACTION_BUTTONS
import app.morphe.patches.youtube.utils.playservice.is_20_30_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_39_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.videoid.hookPlayerResponseVideoId
import app.morphe.patches.youtube.video.videoid.videoIdPatch
import app.reseam.patch.ClassTarget
import app.reseam.patch.addMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.regB
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points

private const val FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/ActionButtonsFilter;"

private const val MESSAGE_LITE = "Lcom/google/protobuf/MessageLite;"

private val ModernRelateVideoOverlayFingerprint = methods("ModernRelateVideoOverlayFingerprint") {
    literals(45614162L)
}

private val RelateVideoOverlayLayoutParamFingerprint = methods("RelateVideoOverlayLayoutParamFingerprint") {
    literals(45661108L)
}

/** The request bodies of a request class, including the watch-page request. */
private fun innerTubeRequestBodyFingerprint(requestClass: ClassTarget) =
    requestClass.methods("InnerTubeRequestBodyFingerprint") {
        paramsLike("L")
        returns(MESSAGE_LITE)
        opcode(Opcode.IPUT_OBJECT)
        accesses { owner(CLIENT_INFO_CLASS_DESCRIPTOR) }
    }

private fun getConfigInfoFingerprint(configInfoClass: String) = method("getConfigInfoFingerprint") {
    inClass(klass(configInfoClass))
    name("<init>")
    params()
    returns("V")
    opcode(Opcode.IPUT_OBJECT)
    accesses { owner(configInfoClass); type("Ljava/lang/String;") }
}

private fun getConfigInfoFingerprintMatch0(fingerprint: MethodTarget, configInfoClass: String) = fingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(configInfoClass); type("Ljava/lang/String;") }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(configInfoClass); type("Ljava/lang/String;") }
    }
}.previous {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(configInfoClass); type("Ljava/lang/String;") }
}

private fun getConfigInfoFingerprintMatch1(fingerprint: MethodTarget, configInfoClass: String) = fingerprint.point {
    opcode(Opcode.IPUT_OBJECT)
    field { owner(configInfoClass); type("Ljava/lang/String;") }
    then(within = ANYWHERE) {
        opcode(Opcode.IPUT_OBJECT)
        field { owner(configInfoClass); type("Ljava/lang/String;") }
    }
}

private val restoreOldVideoActionBarRows = SettingsRows()

internal val restoreOldVideoActionBarPatch = patch {
    dependsOn(
        settingsPatch,
        clientContextHookPatch,
        buildRequestPatch,
        elementProtoParserHookPatch,
        fixProtoLibraryPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { restoreOldVideoActionBarRows.sections() }

    execute {
        restoreOldVideoActionBarRows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "PREFERENCE_SCREENS: PLAYER_BUTTONS",
                "SETTINGS: VIDEO_ACTION_BAR_LAYOUT"
            )
        )
        restoreOldVideoActionBarRows.show(
            PlayerActionButtonsSettings.videoActionBarLayout.copy(default = if (is_21_36_or_greater) "DEFAULT" else "CLASSIC")
        )

        // The layout of the action bar is a field of its element, so the Classic and Minimal layouts
        // do not depend on the layout that the server sends.
        hookElement(RestoreOldVideoActionBarPatch.setVideoActionBarLayout)

        // The channel name below the title of the watch page opens the channel
        // instead of the description, as the rest of the text below the title does.
        hookElement(RestoreOldVideoActionBarPatch.removeSubtitleChannelCommand)

        // The two rows of the Classic Two-Rows layout are two elements, and the server sends one.
        val sectionsType = immutableMethod.owner
        val resultsClass = WatchNextResponseParserFingerprintMatch2.instruction.fieldRef!!.definingClass
        val watchNextResults = watchNextResultsFingerprint(sectionsType, resultsClass)
        val sectionsField = watchNextResultsFingerprintMatch0(watchNextResults, sectionsType, resultsClass).field()
        val sectionClass = watchNextResultsFingerprintMatch2(watchNextResults, sectionsType, resultsClass)
            .instruction.fieldRef!!.definingClass
        val makeImmutable = klass(sectionsType).methods("makeImmutable") { returns("V"); params() }.single()

        watchNextResults.before {
            val sections = param(0).field(sectionsField)
            whenFalse(sections.callInterface("Ljava/util/List;", "isEmpty", "()Z")) {
                // The section of the channel and the buttons is the first section.
                // The others may have been changed in place by 'Hide related videos',
                // and cannot be serialized.
                val twoRowsSection = RestoreOldVideoActionBarPatch.getTwoRowsSection(sections[int(0)].cast(MESSAGE_LITE))
                whenNotNull(twoRowsSection) {
                    val section = parseProto(sectionClass, twoRowsSection)

                    // The list of a parsed response cannot be modified. 'Hide related videos'
                    // relies on it, so the new list cannot be modified either.
                    whenTrue(sections.call(immutableMethod)) {
                        sections[int(0)] = section
                    } otherwise {
                        val copy = call(mutableCopyMethod, sections)
                        copy[int(0)] = section
                        copy.call(makeImmutable)
                        param(0).set(sectionsField, copy)
                    }
                }
            }
        }

        if (is_20_39_or_greater) {
            addMediaSessionOverride(GeneralPatch.useMediaSessionFeatureFlag)
        }

        if (is_20_30_or_greater) {
            hookBuildRequest(GeneralPatch.fixVideoActionBarHeaders, hookHeader = true)

            // Comment requests use the same 'next' endpoint as watch page requests.
            // Their config must not be overridden, so find out which requests are for the watch page.
            // Some app versions build requests in more than one class (21.16 has two, and the watch
            // page 'next' request uses the second one), so every request class is hooked.
            val requestBodies = BuildInnerTubeProtoRequestUriFingerprint.all.flatMap { uri ->
                // uri.buildUpon().appendEncodedPath("youtubei/v1").appendEncodedPath(this.request.endpoint)
                val endpointRead = uri.points { invoke { name("appendEncodedPath") } }.all.last().writer(1)
                val requestRegister = endpointRead.instruction.regB
                val endpointField = endpointRead.field()
                val requestField = endpointRead.previous {
                    opcode(Opcode.IGET_OBJECT)
                    where { regA == requestRegister }
                }.field()

                val requestClass = klass(uri.owner)
                requestClass.classDef.addInterface(GeneralPatch.RequestInterface.descriptor)
                requestClass.addMethod("patch_getEndpoint", "()Ljava/lang/String;") {
                    returnValue(thisObject.field(requestField).field(endpointField))
                }

                innerTubeRequestBodyFingerprint(requestClass).all
            }

            // Morphe hooked the config of the first request class only. Each class builds requests
            // with its own body, so all of them are hooked, as on versions with one request class.
            val configInfoWrites = requestBodies.map { body ->
                body.point {
                    opcode(Opcode.IPUT_OBJECT)
                    field { owner(CLIENT_INFO_CLASS_DESCRIPTOR) }
                }
            }
            val configInfoClass = configInfoWrites.map { it.field().type }.distinct().single()

            val configInfo = getConfigInfoFingerprint(configInfoClass)
            klass(configInfoClass).apply {
                classDef.addInterface(GeneralPatch.ConfigInfoInterface.descriptor)

                mapOf(
                    getConfigInfoFingerprintMatch0(configInfo, configInfoClass) to "patch_setColdConfigData",
                    getConfigInfoFingerprintMatch1(configInfo, configInfoClass) to "patch_setColdHashData",
                ).forEach { (coldDataWrite, interfaceMethodName) ->
                    val coldDataField = coldDataWrite.field()
                    addMethod(interfaceMethodName, "(Ljava/lang/String;)V") {
                        thisObject.set(coldDataField, param(0))
                        returnVoid()
                    }
                }
            }

            requestBodies.forEach { it.after { GeneralPatch.onBuildRequestBody(result, thisObject) } }
            configInfoWrites.forEach {
                it.captureAs("configInfo", configInfoClass).before {
                    GeneralPatch.fixVideoActionBarConfig(capture("configInfo"))
                }
            }

            listOf(
                ModernRelateVideoOverlayFingerprint to 45614162L,
                RelateVideoOverlayLayoutParamFingerprint to 45661108L,
            ).forEach { (fingerprint, literal) ->
                fingerprint.forEach {
                    point { literal(literal) }.insertLiteralOverride(GeneralPatch.fixRelatedVideoOverlay)
                }
            }
        } else {
            // In YT 20.29 or earlier, there are no issues even if the app version is spoofed.
            // Simply spoofing the app version (in the player).
            setOf(
                Endpoint.GET_WATCH,
                Endpoint.NEXT,
            ).forEach { endpoint ->
                addClientVersionHook(endpoint, RestoreOldVideoActionBarPatch.getVideoActionBarAppVersionOverride)
            }
        }
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val actionButtonsPatch = patch(HIDE_ACTION_BUTTONS.title) {
    description(HIDE_ACTION_BUTTONS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        lazilyConvertedElementHookPatch,
        fixProtoLibraryPatch,
        restoreOldVideoActionBarPatch,
        videoInformationPatch,
        videoIdPatch,
        authHookPatch,
        hypeButtonIconPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        addLithoFilter(FILTER_CLASS_DESCRIPTOR)
        hookElementList(ActionButtonsFilter.onLazilyConvertedElementLoaded)

        // region patch for hide action buttons by index

        hookPlayerResponseVideoId(ActionButtonsPatch.fetchRequest)
        hookElementList(ActionButtonsPatch.hideActionButtonByIndex)

        // endregion

        WatchNextResponseParserFingerprintMatch5.captureAs("singleColumnWatchNextResults").after {
            ActionButtonsFilter.onSingleColumnWatchNextResultsLoaded(capture("singleColumnWatchNextResults"))
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: HIDE_ACTION_BUTTONS"
            )
        )
        HIDE_ACTION_BUTTONS.markIncluded()

        // endregion

    }
}
