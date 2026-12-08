/* Copyright 2026 Morphe. Adapted for Reseam RVX, 2026-12-10.
 * https://github.com/MorpheApp/morphe-patches/pull/5441
 * https://github.com/MorpheApp/morphe-patches/pull/5484
 * See NOTICE for GPLv3 Section 7 terms. */
package app.morphe.patches.youtube.interaction.cast

import app.morphe.extension.youtube.cast.bindings.CastMenuLounge
import app.morphe.extension.youtube.patches.bindings.CastingPatch
import app.morphe.extension.youtube.settings.PreferenceIcons
import app.morphe.extension.youtube.settings.CastingSettings
import app.morphe.extension.youtube.settings.YouTubeSettingsStrings
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.youtube.utils.auth.authHookPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.settings.*
import app.morphe.patches.youtube.YouTubePatchStrings
import app.reseam.patch.*
import app.reseam.patch.dex.*
import app.reseam.patch.settings.*
import app.reseam.patch.types.FieldRef

private const val MAP = "Ljava/util/Map;"
private const val ENUM = "Ljava/lang/Enum;"
private const val JSON = "Lorg/json/JSONObject;"

private fun CodeScope.paramsMap(value: ValueRef, fields: List<FieldRef>): ValueRef {
    var result = value
    fields.forEach { f ->
        whenNull(result) { returnNull() }
        result = result.field(f)
    }
    return result
}

@Suppress("unused")
val castingPatch = patch(YouTubePatchStrings.casting) {
    description(YouTubePatchStrings.castingDescription)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(sharedExtensionPatch, settingsPatch, authHookPatch, fixProtoLibraryPatch)
    settings(youtubeSettings) {
        val page = SettingsPage("revanced_cast_screen", YouTubeSettingsStrings.revancedCastScreenTitle, parent = YouTubeSettingsPages.player, order = 4, icon = PreferenceIcons.icon("revanced_cast_screen"), summary = YouTubeSettingsStrings.revancedCastScreenSummary)
        listOf(section(page, *if (requireNotNull(manifest.versionName).substringBeforeLast('.').split('.').let { it[0].toInt() > 21 || it[0].toInt() == 21 && it[1].toInt() >= 23 }) {
            arrayOf(CastingSettings.restoreOldBehavior, CastingSettings.adFreeCastMenu, CastingSettings.quality, CastingSettings.codecs)
        } else arrayOf(CastingSettings.restoreOldBehavior)))
    }
    execute {
        enabledWhile(CastingSettings.quality, CastingSettings.adFreeCastMenu)
        enabledWhile(CastingSettings.codecs, CastingSettings.adFreeCastMenu)
        val parts = requireNotNull(manifest.versionName).split('.').map { it.toInt() }
        fun atLeast(minor: Int) = parts[0] > 21 || parts[0] == 21 && parts[1] >= minor
        // Older clients do not have these server-side disconnect flags.
        if (atLeast(0)) videoSelect.point { literal(45693138L) }.insertLiteralOverride(CastingPatch.disconnectCastOnVideoSelect)
        if (atLeast(28)) playerClose.points { literal(45798912L) }.all.forEach { it.insertLiteralOverride(CastingPatch.disconnectCastOnPlayerClose) }
        if (atLeast(30)) swipeDown.point { literal(45783248L) }.insertLiteralOverride(CastingPatch.dismissPlayerOnSwipeWhileCasting)
        if (!atLeast(23)) {
            log.warn("Cast without ads requires YouTube 21.23 or newer")
            return@execute
        }
        manifest.addPermission("android.permission.ACCESS_LOCAL_NETWORK")
        manifest.edit {
            findByTag("application").single().appendChild(createElement("service").apply {
                this["android:name"] = "app.morphe.extension.youtube.cast.CastAdFreeService"
                this["android:exported"] = "false"
                this["android:foregroundServiceType"] = "mediaPlayback"
            })
        }

        val screenType = screenConstructor.owner
        val infoType = screenInfoConstructor.owner
        val infoClass = klass(infoType)
        val screenClass = klass(screenType)
        val (pairingType, _, screenIdType, loungeIdType) = screenInfoConstructor.parameterTypes
        val infoField = screenClass.classDef.fields.single { it.fieldType == infoType }.ref
        val loungeIdField = infoClass.classDef.fields.single { it.fieldType == loungeIdType }.ref
        val screenInterface = CastMenuLounge.ScreenInterface.descriptor
        val infoInterface = CastMenuLounge.ScreenInfoInterface.descriptor
        val managerInterface = CastMenuLounge.ScreenManagerInterface.descriptor
        val channelInterface = CastMenuLounge.CloudChannelInterface.descriptor
        screenClass.classDef.addInterface(screenInterface)
        screenClass.addMethod("patch_getScreenInfo", "()Ljava/lang/Object;") { returnValue(thisObject.field(infoField)) }
        infoClass.classDef.addInterface(infoInterface)
        infoClass.addMethod("patch_getLoungeDeviceId", "()Ljava/lang/String;") {
            val id = thisObject.field(loungeIdField)
            whenNull(id) { returnNull() }
            returnValue(id.callVirtual("Ljava/lang/Object;", "toString", "()Ljava/lang/String;"))
        }
        screenManagerClass.classDef.addInterface(managerInterface)
        screenManagerClass.addMethod("patch_addScreen", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;") {
            val info = newInstance(infoType, screenInfoConstructor.proto,
                newInstance(pairingType, "(IZ)V", int(0), bool(false)), param(0),
                newInstance(screenIdType, "(Ljava/lang/String;)V", param(1)),
                newInstance(loungeIdType, "(Ljava/lang/String;)V", param(2)),
                nullObject, nullObject, nullObject, nullObject, int(0xF0))
            val screen = newInstance(screenType, screenConstructor.proto, info, bool(false))
            thisObject.call(addScreen, screen)
            returnValue(screen)
        }
        screenManagerClass.addMethod("patch_removeScreen", "(Ljava/lang/Object;)V") {
            thisObject.call(removeScreen, param(0).cast(screenType)); returnVoid()
        }
        screenManagerConstructor.after { CastMenuLounge.setScreenManager(thisObject) }
        removeScreen.before { whenTrue(CastMenuLounge.keepScreen(param(0).field(infoField))) { returnVoid() } }

        val screenCast = routes.point { invoke { owner("Ljava/util/Iterator;"); name("next") }; then(within = 5) { opcode(Opcode.CHECK_CAST) } }
        // Match the same route builder's description setter as upstream.
        val description = screenCast.captureAs("castScreen", screenType).next {
            string("YouTube")
            then(within = 5) { opcode(Opcode.NEW_INSTANCE) }
            then(within = 0xFFFF) { invokeVirtual { params("Ljava/lang/String;"); returns("V") } }
        }
        description.captureArgumentAs("description", 1).before {
            capture("description").assign(CastMenuLounge.getRouteDescription(capture("castScreen"), capture("description")))
        }
        val bundleField = discoveryConstructor.method.classDef.fields.single { it.fieldType == "Landroid/os/Bundle;" }.ref
        discovery.before {
            whenNull(param(0)) { CastMenuLounge.onRouteDiscoveryRequest(nullObject) }
                .otherwise { CastMenuLounge.onRouteDiscoveryRequest(param(0).field(bundleField)) }
        }

        val listenerType = messageHandler.method.classDef.interfaces.single()
        val listenerMethod = klass(listenerType).classDef.methods.single()
        val listenerTarget = methodTarget("Cast channel listener method") { listenerMethod }
        val messageType = listenerTarget.parameterTypes.single()
        val listenerField = cloudClass.classDef.fields.single { it.fieldType == listenerType }.ref
        val methodEnumType = cloudSend.parameterTypes[0]
        var mapType = cloudSend.parameterTypes[1]
        val mapFields = buildList {
            while (mapType != MAP) {
                val f = klass(mapType).classDef.instanceFields.single().ref
                add(f); mapType = f.fieldType
            }
        }
        val connectField = sessionConnect.point {
            string("setStatesParams")
            then(within = 0xFFFF) { string("remotePlayabilityStatusParams") }
            then(within = 0xFFFF) { opcode(Opcode.IPUT_OBJECT); field { owner(cloudClass.descriptor) } }
        }.field().ref
        val connectParamsField = klass(connectField.fieldType).classDef.fields.single { it.fieldType == cloudSend.parameterTypes[1] }.ref
        cloudClass.classDef.addInterface(channelInterface)
        cloudClass.addMethod("patch_receiveMessage", "(Ljava/lang/String;$JSON)V") {
            val listener = thisObject.field(listenerField)
            whenNull(listener) { returnVoid() }
            val enumConstant = klass(methodEnumType).classDef.staticFields.first { it.fieldType == methodEnumType }.ref
            val enumClass = staticField(enumConstant).callVirtual(ENUM, "getDeclaringClass", "()Ljava/lang/Class;")
            val kind = callStatic(ENUM, "valueOf", "(Ljava/lang/Class;Ljava/lang/String;)$ENUM", enumClass, param(0)).cast(methodEnumType)
            val message = newInstance(messageType, "($methodEnumType$JSON)V", kind, param(1))
            listener.call(listenerTarget, message); returnVoid()
        }
        cloudClass.addMethod("patch_getConnectParams", "()$MAP") {
            returnValue(paramsMap(thisObject, listOf(connectField, connectParamsField) + mapFields))
        }
        // Normalize nullable maps in a separate bridge: a null map must not return from send().
        val sendMap = cloudClass.addMethod("patch_castParamsMap", "(${cloudSend.parameterTypes[1]})$MAP") {
            returnValue(paramsMap(param(0), mapFields))
        }
        val channelField = sessionConnect.method.classDef.fields.single { it.fieldType == cloudClass.descriptor }.ref
        sessionConnect.before { CastMenuLounge.onSessionConnect(thisObject.field(channelField), param(0)) }
        if (atLeast(47)) {
            cloudConnect.before {
                whenTrue(CastMenuLounge.isOurChannel(thisObject)) {
                    whenNotNull(param(0)) { thisObject.set(listenerField, param(0)) }
                    CastMenuLounge.connect(thisObject); returnVoid()
                }
            }
        } else {
            cloudListener.point { invoke { owner(cloudClass.descriptor); params(); returns("V") } }.callee().before {
                whenTrue(CastMenuLounge.isOurChannel(thisObject)) { CastMenuLounge.connect(thisObject); returnVoid() }
            }
        }
        cloudState.before {
            val state = CastMenuLounge.state(thisObject)
            whenNotEqual(state, int(-1)) { returnValue(state) }
        }
        cloudSend.before {
            val future = CastMenuLounge.send(thisObject, param(0), thisObject.call(sendMap, param(1)))
            whenNotNull(future) { returnValue(future) }
        }
        cloudDisconnect.before { whenTrue(CastMenuLounge.disconnect(thisObject)) { returnVoid() } }
    }
}
