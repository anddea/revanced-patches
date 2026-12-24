/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.shared.gms

import app.reseam.gmscore.bindings.GmsCoreDialogs
import app.reseam.gmscore.bindings.Packages
import app.reseam.gmscore.bindings.PlayServicesProvider
import app.reseam.gmscore.bindings.SignInChoiceActivity
import app.reseam.gmscore.bindings.GmsCoreSupport as SignInSupport
import app.reseam.patches.gmscore.playServicesSignIn
import app.reseam.patches.gmscore.receivePushMessages
import app.reseam.patches.gmscore.webViewSignIn
import app.reseam.gmscore.settings.GmsCoreSettings
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.className
import app.morphe.extension.shared.patches.bindings.GmsCoreSupport
import app.morphe.extension.shared.patches.bindings.PatchStatus
import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.patches.shared.SharedPatchStrings
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.gms.Constants.ACTIONS
import app.morphe.patches.shared.gms.Constants.ACTIONS_LEGACY
import app.morphe.patches.shared.gms.Constants.AUTHORITIES
import app.morphe.patches.shared.gms.Constants.AUTHORITIES_LEGACY
import app.morphe.patches.shared.gms.Constants.PERMISSIONS
import app.morphe.patches.shared.gms.Constants.PERMISSIONS_LEGACY
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchBuilder
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlElement
import app.reseam.patch.alwaysReturn
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.StringRef
import app.reseam.patch.settings.onAction
import app.reseam.patch.OptionPreset

private val PACKAGE_NAME_REGEX = Regex("^[a-z]\\w*(\\.[a-z]\\w*)+$")

private const val GMS_CORE_ORIGINAL_VENDOR_GROUP_ID = "com.google"
private const val GMS_CORE_REVANCED_VENDOR_GROUP_ID = "app.revanced"
private const val GMS_CORE_VANCED_VENDOR_GROUP_ID = "com.mgoogle"
private const val GMS_CORE_RESEAM_VENDOR_GROUP_ID = "app.reseam"

private const val CLONE_PACKAGE_NAME_YOUTUBE = "bill.youtube"
private const val DEFAULT_PACKAGE_NAME_YOUTUBE = "anddea.youtube"
private const val KEYRING_PACKAGE_NAME_YOUTUBE = "app.reseam.android.youtube"
internal const val ORIGINAL_PACKAGE_NAME_YOUTUBE = "com.google.android.youtube"

private const val CLONE_PACKAGE_NAME_YOUTUBE_MUSIC = "bill.youtube.music"
private const val DEFAULT_PACKAGE_NAME_YOUTUBE_MUSIC = "anddea.youtube.music"
private const val KEYRING_PACKAGE_NAME_YOUTUBE_MUSIC = "app.reseam.android.apps.youtube.music"
internal const val ORIGINAL_PACKAGE_NAME_YOUTUBE_MUSIC = "com.google.android.apps.youtube.music"

private const val ILLEGAL_STATE_EXCEPTION = "Ljava/lang/IllegalStateException;"

/**
 * A patch that allows patched Google apps to run without root and under a different package name
 * by using GmsCore instead of Google Play Services.
 *
 * @param fromPackageName The package name of the original app.
 * @param spoofedPackageSignature The signature of the package to spoof to.
 * @param mainActivityOnCreateFingerprint The main activity onCreate method.
 * @param executeBlock The additional execution block of the patch, given the new package name of the
 * patched app and the one chosen for YouTube.
 */
fun gmsCoreSupportPatch(
    name: StringRef,
    description: StringRef,
    fromPackageName: String,
    spoofedPackageSignature: String,
    mainActivityOnCreateFingerprint: MethodTarget,
    webViewEnabled: () -> Boolean,
    block: PatchBuilder.() -> Unit,
    registerSettings: (ChoiceSetting?) -> Unit,
    executeBlock: PatchRuntime.(packageName: String, packageNameYouTube: String) -> Unit = { _, _ -> },
) = patch(name) {
    description(description)

    val gmsCoreVendorGroupIdOption = stringOption(
        key = "gmsCoreVendorGroupId",
        title = SharedPatchStrings.gmsCoreVendorGroupId,
        description = SharedPatchStrings.gmsCoreVendorGroupIdDescription,
        default = GMS_CORE_REVANCED_VENDOR_GROUP_ID,
        presets = listOf(
            OptionPreset(SharedPatchStrings.gmsCoreVendorGroupIdRevancedMicrog, GMS_CORE_REVANCED_VENDOR_GROUP_ID),
            OptionPreset(SharedPatchStrings.gmsCoreVendorGroupIdOriginalMicrog, GMS_CORE_ORIGINAL_VENDOR_GROUP_ID),
            OptionPreset(SharedPatchStrings.gmsCoreVendorGroupIdVancedMicrog, GMS_CORE_VANCED_VENDOR_GROUP_ID),
            OptionPreset(SharedPatchStrings.gmsCoreVendorGroupIdReseamGmscore, GMS_CORE_RESEAM_VENDOR_GROUP_ID),
        ),
        required = true,
    )

    val checkGmsCoreOption = boolOption(
        key = "checkGmsCore",
        title = SharedPatchStrings.checkGmsCore,
        description = SharedPatchStrings.checkGmsCoreDescription,
        default = true,
        required = true,
    )

    val disableCoreServicesOption = boolOption(
        key = "disableCoreServices",
        title = SharedPatchStrings.disableCoreServices,
        description = SharedPatchStrings.disableCoreServicesDescription,
        default = false,
    )

    val packageNameYouTubeOption = stringOption(
        key = "packageNameYouTube",
        title = SharedPatchStrings.packageNameYoutube,
        description = SharedPatchStrings.packageNameYoutubeDescription,
        default = DEFAULT_PACKAGE_NAME_YOUTUBE,
        presets = listOf(
            OptionPreset(SharedPatchStrings.packageNameYoutubeClone, CLONE_PACKAGE_NAME_YOUTUBE),
            OptionPreset(SharedPatchStrings.packageNameYoutubeDefault, DEFAULT_PACKAGE_NAME_YOUTUBE),
            OptionPreset(SharedPatchStrings.packageNameKeyring, KEYRING_PACKAGE_NAME_YOUTUBE),
        ),
        required = true,
    )

    val packageNameYouTubeMusicOption = stringOption(
        key = "packageNameYouTubeMusic",
        title = SharedPatchStrings.packageNameYoutubeMusic,
        description = SharedPatchStrings.packageNameYoutubeMusicDescription,
        default = DEFAULT_PACKAGE_NAME_YOUTUBE_MUSIC,
        presets = listOf(
            OptionPreset(SharedPatchStrings.packageNameYoutubeMusicClone, CLONE_PACKAGE_NAME_YOUTUBE_MUSIC),
            OptionPreset(SharedPatchStrings.packageNameYoutubeMusicDefault, DEFAULT_PACKAGE_NAME_YOUTUBE_MUSIC),
            OptionPreset(SharedPatchStrings.packageNameKeyring, KEYRING_PACKAGE_NAME_YOUTUBE_MUSIC),
        ),
        required = true,
    )

    val patchAllManifestOption = boolOption(
        key = "patchAllManifest",
        title = SharedPatchStrings.patchAllManifest,
        description = SharedPatchStrings.patchAllManifestDescription,
        default = false,
        required = true,
    )

    fun PatchRuntime.knownToKeyring() = when (fromPackageName) {
        ORIGINAL_PACKAGE_NAME_YOUTUBE -> options[packageNameYouTubeOption] == KEYRING_PACKAGE_NAME_YOUTUBE
        ORIGINAL_PACKAGE_NAME_YOUTUBE_MUSIC -> options[packageNameYouTubeMusicOption] == KEYRING_PACKAGE_NAME_YOUTUBE_MUSIC
        else -> error("Unknown package name: $fromPackageName")
    }

    block()

    // The optional WebView patch depends on this patch, so resolve its inclusion after it runs.
    afterDependents {
        val webView = webViewEnabled()
        val keyring = knownToKeyring()
        Packages.hasWebViewSignIn.implement { returnValue(bool(webView)) }
        val packageName = if (fromPackageName == ORIGINAL_PACKAGE_NAME_YOUTUBE)
            options[packageNameYouTubeOption] else options[packageNameYouTubeMusicOption]
        webViewSignIn(packageName, spoofedPackageSignature, webView)
        val base = GmsCoreSettings.googleSignIn
        val choices = base.choices.filter {
            when (it.value) {
                "play_services" -> keyring
                "webview" -> webView
                else -> true
            }
        }
        registerSettings(if (choices.size > 1) base.copy(choices = choices) else null)
        if (keyring || webView) {
            manifest.addActivity(className(SignInChoiceActivity.descriptor)) {
                this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
            }
        }
    }

    execute {
        val gmsCoreVendorGroupId = options[gmsCoreVendorGroupIdOption]
        val packageNameYouTube = options[packageNameYouTubeOption]
        val packageNameYouTubeMusic = options[packageNameYouTubeMusicOption]
        listOf(gmsCoreVendorGroupId, packageNameYouTube, packageNameYouTubeMusic).forEach {
            require(it.matches(PACKAGE_NAME_REGEX)) { "Invalid package name: $it" }
        }

        val patchAllManifest = options[patchAllManifestOption]
        val permissions = if (patchAllManifest) PERMISSIONS else PERMISSIONS_LEGACY
        val actions = if (patchAllManifest) ACTIONS else ACTIONS_LEGACY
        val authorities = if (patchAllManifest) AUTHORITIES else AUTHORITIES_LEGACY

        val packageName = when (fromPackageName) {
            ORIGINAL_PACKAGE_NAME_YOUTUBE -> packageNameYouTube
            ORIGINAL_PACKAGE_NAME_YOUTUBE_MUSIC -> packageNameYouTubeMusic
            else -> error("Unknown package name: $fromPackageName")
        }
        if (packageName == fromPackageName && gmsCoreVendorGroupId != GMS_CORE_ORIGINAL_VENDOR_GROUP_ID) {
            log.warn("Invalid package name was used: $packageName. ROMs with pre-installed GApps cannot install patched apps.")
        }

        // region Manifest

        val manifestTransformations = listOf(
            "$fromPackageName.permission.C2D_MESSAGE" to "$packageName.permission.C2D_MESSAGE",
            "$fromPackageName.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" to "$packageName.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            "com.google.android.c2dm.permission." to "$gmsCoreVendorGroupId.android.c2dm.permission.",
            "com.google.android.gms.permission.AD_ID" to "$gmsCoreVendorGroupId.android.gms.permission.AD_ID",
            "com.google.android.libraries.photos.api.mars" to "$gmsCoreVendorGroupId.android.apps.photos.api.mars",
            "com.google.android.providers.gsf.permission.READ_GSERVICES" to "$gmsCoreVendorGroupId.android.providers.gsf.permission.READ_GSERVICES",
            // TODO: Add this permission when bumping GmsCore
            // "com.google.android.gms.permission.ACTIVITY_RECOGNITION" to "$gmsCoreVendorGroupId.android.gms.permission.ACTIVITY_RECOGNITION",
        )

        fun XmlElement.rewrite() {
            listOf("android:name", "android:permission", "android:authorities").forEach { attribute ->
                val value = this[attribute] ?: return@forEach
                val renamed = manifestTransformations.fold(
                    if (attribute == "android:authorities" && value.startsWith(fromPackageName)) {
                        packageName + value.removePrefix(fromPackageName)
                    } else value
                ) { acc, (from, to) -> acc.replace(from, to) }
                if (renamed != value) this[attribute] = renamed
            }
            children.forEach { it.rewrite() }
        }

        // The platform refuses a split set whose APKs disagree on the package name.
        manifest.components().forEach { component ->
            manifest.component(component).edit {
                root["package"]?.takeIf { it.startsWith(fromPackageName) }?.let {
                    root["package"] = packageName + it.removePrefix(fromPackageName)
                }
                root.rewrite()
            }
        }

        // Android looks resources up by name under the installed package name.
        resources.components().forEach { resources.component(it).setPackageName(packageName) }

        // 'QUERY_ALL_PACKAGES' permission is required,
        // To check whether apps such as GmsCore, YouTube or YouTube Music are installed on the device.
        manifest.addPermission("android.permission.QUERY_ALL_PACKAGES")

        manifest.edit {
            val application = findByTag("application").single()
            listOf(
                // Spoof package name and signature.
                "$gmsCoreVendorGroupId.android.gms.SPOOFED_PACKAGE_NAME" to fromPackageName,
                "$gmsCoreVendorGroupId.android.gms.SPOOFED_PACKAGE_SIGNATURE" to spoofedPackageSignature,
                // GmsCore presence detection in extension.
                // TODO: The name of this metadata should be dynamic.
                "app.revanced.MICROG_PACKAGE_NAME" to "$gmsCoreVendorGroupId.android.gms",
            ).forEach { (metaName, value) ->
                application.appendChild(createElement("meta-data").apply {
                    this["android:name"] = metaName
                    this["android:value"] = value
                })
            }
        }

        // endregion

        // region Strings

        // TODO: Add this permission when bumping GmsCore
        // "android.media.MediaRouteProviderService" -> "$gmsCoreVendorGroupId.android.media.MediaRouteProviderService"
        // Route Google names at runtime so both Play services and GmsCore remain available.
        val servedNames = setOf("com.google", "com.google.android.gms") + permissions + actions + authorities
        val servedUris = mutableSetOf<String>()
        bytecode.replaceStringsStartingWith("content://") { value ->
            if (authorities.any { value.startsWith("content://$it") }) servedUris += value
            null
        }

        GmsCoreDialogs.themedDialog.implement {
            returnValue(GmsCoreSupport.createSignInDialog(param(0)))
        }

        Packages.vendorGroupId.implement { returnValue(string(gmsCoreVendorGroupId)) }
        Packages.originalPackageName.implement { returnValue(string(fromPackageName)) }
        val knownToKeyring = knownToKeyring()
        Packages.isKnownToKeyring.implement { returnValue(bool(knownToKeyring)) }
        playServicesSignIn(servedNames, servedUris, permissions, packageName, knownToKeyring)
        receivePushMessages(gmsCoreVendorGroupId)

        listOf("$fromPackageName.SuggestionProvider", "$fromPackageName.fileprovider").forEach {
            bytecode.replaceAllStrings(it, it.replace(fromPackageName, packageName))
        }

        // endregion

        val earlyReturnFingerprints = mutableListOf(
            googlePlayUtilityFingerprint,
            serviceCheckFingerprint,
        )

        if (options[disableCoreServicesOption]) {
            earlyReturnFingerprints += gmsServiceBrokerFingerprint
        }

        if (patchAllManifest) {
            earlyReturnFingerprints += sslGuardFingerprint

            // ECatcher only suppresses spam logs and may be absent in some app versions.
            eCatcherFingerprint.forEach { point { opcode(Opcode.NEW_ARRAY) }.before { returnVoid() } }
        }

        // Return these methods early to prevent the app from crashing.
        earlyReturnFingerprints.forEach {
            it.before {
                whenTrue(PlayServicesProvider.usesGmsCore()) {
                    when (it.returnType) {
                        "V" -> returnVoid()
                        "Z" -> returnValue(bool(false))
                        "I" -> returnValue(int(0))
                        else -> returnNull()
                    }
                }
            }
        }

        // Passes signature check of DroidGaurdResult (the.apk).
        droidGuardSignatureFingerprint.alwaysReturn(true)

        if (patchAllManifest) {
            primeMethodFingerprint.forEach {
                point { string(fromPackageName) }.captureAs("packageName").after {
                    capture("packageName").assign(string(packageName))
                }
            }
        } else {
            listOf(primesBackgroundInitializationFingerprint, primesLifecycleEventFingerprint).forEach {
                it.points { newInstance(ILLEGAL_STATE_EXCEPTION) }.all.last()
                    // 9.45 inverts the guard: both layouts accept true.
                    .previous { opcode(Opcode.IF_EQZ, Opcode.IF_NEZ) }
                    .captureArgumentAs("check", 0)
                    .before { capture("check").assign(bool(true)) }
            }

            classTarget("primesApiFingerprint class") { primesApiFingerprint.method.classDef }
                .methods("primesApi void methods") { returns("V"); custom { this.name != "<clinit>" } }
                .forEach {
                    if (this.name == "<init>") {
                        point { invokeDirect { name("<init>") } }.after { returnVoid() }
                    } else {
                        before { returnVoid() }
                    }
                }
        }

        // Verify GmsCore is installed and whitelisted for power optimizations and background usage.
        val checkGmsCore = options[checkGmsCoreOption]
        addInMorpheOrder(mainActivityOnCreateFingerprint, GmsCoreSupport.checkGmsCore) {
            mainActivityOnCreateFingerprint.before {
                if (checkGmsCore) {
                    whenFalse(SignInSupport.check(thisObject)) {
                        whenTrue(PlayServicesProvider.usesGmsCore()) { GmsCoreSupport.checkGmsCore(thisObject) }
                    }
                } else {
                    SignInSupport.check(thisObject)
                }
            }
        }

        // Change the vendor of GmsCore in the extension.
        GmsCoreSupport.getGmsCoreVendorGroupId.target.alwaysReturn(gmsCoreVendorGroupId)

        PatchStatus.PackageNameYouTube.target.alwaysReturn(packageNameYouTube)
        PatchStatus.PackageNameYouTubeMusic.target.alwaysReturn(packageNameYouTubeMusic)
        PatchStatus.GmsCoreSupport.target.alwaysReturn(true)

        // GNP expects the original Google package even when the installed app is renamed.
        GnpRegistrationTargetFingerprint.forEach {
            point {
                invokeVirtual { owner("Landroid/content/Context;"); name("getPackageName"); params(); returns("Ljava/lang/String;") }
                then { opcode(Opcode.MOVE_RESULT_OBJECT) }
            }.captureAs("packageName").after { capture("packageName").assign(string(fromPackageName)) }
        }

        onAction(BaseAppSettings.gmsCoreSettings) { GmsCoreSupport.openGmsCoreSettings(activity) }

        // Guard only the uncached CastContext request. Keep the successful
        // completion handler and the existing session path intact.
        methods("Cast SDK completion") {
            strings("Error fetching CastContext.")
        }.forEach {
            // DefaultCastSdkClient squares the multiplier on every failure. Bound it
            // before the field write so repeated failures cannot wrap it to zero.
            points {
                opcode(Opcode.IGET_WIDE)
                then { opcode(Opcode.MUL_LONG_2ADDR) }
                then { opcode(Opcode.IPUT_WIDE) }
            }.all.forEach { store ->
                store.previous { opcode(Opcode.MUL_LONG_2ADDR) }.captureAs("multiplier", "J").after {
                    capture("multiplier").assign(GmsCoreSupport.castRequestFailed(thisObject, capture("multiplier")))
                }
            }

            val client = owner
            methods("Initialize Cast SDK client") {
                inClass(klass(client)); returns("V"); params()
                calls { params("Landroid/content/Context;", "Ljava/util/concurrent/Executor;") }
            }.points {
                invokeStatic { params("Landroid/content/Context;", "Ljava/util/concurrent/Executor;") }
            }.all.forEach { request ->
                request.captureArgumentAs("context", 0).before {
                    whenFalse(GmsCoreSupport.beginCastRequest(capture("context"), thisObject)) { returnVoid() }
                }
            }
        }

        // Add after the package string rewriting, preserving the real Play services package.
        methods("Cast route provider scan") {
            returns("V"); params(); strings("android.media.MediaRouteProviderService")
        }.points {
            opcode(Opcode.IGET_OBJECT)
            field { owner("Landroid/content/pm/ResolveInfo;"); name("serviceInfo"); type("Landroid/content/pm/ServiceInfo;") }
            // The MediaRoute2 discovery loop also reads serviceInfo, but dereferences it
            // without a null check. Only filter the legacy loop's guarded read.
            then { opcode(Opcode.IF_EQZ) }
        }.all.forEach { nullCheck ->
            nullCheck.previous {
                opcode(Opcode.IGET_OBJECT)
                field { owner("Landroid/content/pm/ResolveInfo;"); name("serviceInfo"); type("Landroid/content/pm/ServiceInfo;") }
            }.captureAs("service").after {
                capture("service").assign(GmsCoreSupport.filterCastProvider(capture("service")))
            }
        }

        executeBlock(packageName, packageNameYouTube)
    }
}

/**
 * A collection of permissions, intents and content provider authorities
 * that are present in GmsCore which need to be transformed.
 */
private object Constants {
    /**
     * All permissions.
     */
    val PERMISSIONS = setOf(
        "com.google.android.c2dm.permission.RECEIVE",
        "com.google.android.c2dm.permission.SEND",
        "com.google.android.gms.auth.api.phone.permission.SEND",
        "com.google.android.gms.permission.AD_ID",
        "com.google.android.gms.permission.AD_ID_NOTIFICATION",
        "com.google.android.gms.permission.CAR_FUEL",
        "com.google.android.gms.permission.CAR_INFORMATION",
        "com.google.android.gms.permission.CAR_MILEAGE",
        "com.google.android.gms.permission.CAR_SPEED",
        "com.google.android.gms.permission.CAR_VENDOR_EXTENSION",
        "com.google.android.googleapps.permission.GOOGLE_AUTH",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.cp",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.local",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.mail",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.writely",
        "com.google.android.gtalkservice.permission.GTALK_SERVICE",
        "com.google.android.providers.gsf.permission.READ_GSERVICES",
    )

    val PERMISSIONS_LEGACY = setOf(
        // C2DM / GCM
        "com.google.android.c2dm.permission.RECEIVE",
        "com.google.android.c2dm.permission.SEND",
        "com.google.android.providers.gsf.permission.READ_GSERVICES",

        // ads
        "com.google.android.gms.permission.AD_ID",
        "com.google.android.gms.permission.AD_ID_NOTIFICATION",

        // TODO: Add this permission when bumping GmsCore
        // "com.google.android.gms.permission.ACTIVITY_RECOGNITION",
    )

    /**
     * All intent actions.
     */
    val ACTIONS = setOf(
        "com.google.android.c2dm.intent.REGISTER",
        "com.google.android.c2dm.intent.REGISTRATION",
        "com.google.android.c2dm.intent.UNREGISTER",
        "com.google.android.contextmanager.service.ContextManagerService.START",
        "com.google.android.gcm.intent.SEND",
        "com.google.android.gms.accounts.ACCOUNT_SERVICE",
        "com.google.android.gms.accountsettings.ACCOUNT_PREFERENCES_SETTINGS",
        "com.google.android.gms.accountsettings.action.BROWSE_SETTINGS",
        "com.google.android.gms.accountsettings.action.VIEW_SETTINGS",
        "com.google.android.gms.accountsettings.MY_ACCOUNT",
        "com.google.android.gms.accountsettings.PRIVACY_SETTINGS",
        "com.google.android.gms.accountsettings.SECURITY_SETTINGS",
        "com.google.android.gms.ads.gservice.START",
        "com.google.android.gms.ads.identifier.service.EVENT_ATTESTATION",
        "com.google.android.gms.ads.service.CACHE",
        "com.google.android.gms.ads.service.CONSENT_LOOKUP",
        "com.google.android.gms.ads.service.HTTP",
        "com.google.android.gms.analytics.service.START",
        "com.google.android.gms.app.settings.GoogleSettingsLink",
        "com.google.android.gms.appstate.service.START",
        "com.google.android.gms.appusage.service.START",
        "com.google.android.gms.asterism.service.START",
        "com.google.android.gms.audiomodem.service.AudioModemService.START",
        "com.google.android.gms.audit.service.START",
        "com.google.android.gms.auth.account.authapi.START",
        "com.google.android.gms.auth.account.authenticator.auto.service.START",
        "com.google.android.gms.auth.account.authenticator.chromeos.START",
        "com.google.android.gms.auth.account.authenticator.tv.service.START",
        "com.google.android.gms.auth.account.data.service.START",
        "com.google.android.gms.auth.api.credentials.PICKER",
        "com.google.android.gms.auth.api.credentials.service.START",
        "com.google.android.gms.auth.api.identity.service.authorization.START",
        "com.google.android.gms.auth.api.identity.service.credentialsaving.START",
        "com.google.android.gms.auth.api.identity.service.signin.START",
        "com.google.android.gms.auth.api.phone.service.InternalService.START",
        "com.google.android.gms.auth.api.signin.service.START",
        "com.google.android.gms.auth.be.appcert.AppCertService",
        "com.google.android.gms.auth.blockstore.service.START",
        "com.google.android.gms.auth.config.service.START",
        "com.google.android.gms.auth.cryptauth.cryptauthservice.START",
        "com.google.android.gms.auth.GOOGLE_SIGN_IN",
        "com.google.android.gms.auth.login.LOGIN",
        "com.google.android.gms.auth.proximity.devicesyncservice.START",
        "com.google.android.gms.auth.proximity.securechannelservice.START",
        "com.google.android.gms.auth.proximity.START",
        "com.google.android.gms.auth.service.START",
        "com.google.android.gms.backup.ACTION_BACKUP_SETTINGS",
        "com.google.android.gms.backup.G1_BACKUP",
        "com.google.android.gms.backup.G1_RESTORE",
        "com.google.android.gms.backup.GMS_MODULE_RESTORE",
        "com.google.android.gms.beacon.internal.IBleService.START",
        "com.google.android.gms.car.service.START",
        "com.google.android.gms.carrierauth.service.START",
        "com.google.android.gms.cast.firstparty.START",
        "com.google.android.gms.cast.remote_display.service.START",
        "com.google.android.gms.cast.service.BIND_CAST_DEVICE_CONTROLLER_SERVICE",
        "com.google.android.gms.cast_mirroring.service.START",
        "com.google.android.gms.checkin.BIND_TO_SERVICE",
        "com.google.android.gms.chromesync.service.START",
        "com.google.android.gms.clearcut.service.START",
        "com.google.android.gms.common.account.CHOOSE_ACCOUNT",
        "com.google.android.gms.common.download.START",
        "com.google.android.gms.common.service.START",
        "com.google.android.gms.common.telemetry.service.START",
        "com.google.android.gms.config.START",
        "com.google.android.gms.constellation.service.START",
        "com.google.android.gms.credential.manager.service.firstparty.START",
        "com.google.android.gms.deviceconnection.service.START",
        "com.google.android.gms.drive.ApiService.RESET_AFTER_BOOT",
        "com.google.android.gms.drive.ApiService.START",
        "com.google.android.gms.drive.ApiService.STOP",
        "com.google.android.gms.droidguard.service.INIT",
        "com.google.android.gms.droidguard.service.PING",
        "com.google.android.gms.droidguard.service.START",
        "com.google.android.gms.enterprise.loader.service.START",
        "com.google.android.gms.facs.cache.service.START",
        "com.google.android.gms.facs.internal.service.START",
        "com.google.android.gms.feedback.internal.IFeedbackService",
        "com.google.android.gms.fido.credentialstore.internal_service.START",
        "com.google.android.gms.fido.fido2.privileged.START",
        "com.google.android.gms.fido.fido2.regular.START",
        "com.google.android.gms.fido.fido2.zeroparty.START",
        "com.google.android.gms.fido.sourcedevice.service.START",
        "com.google.android.gms.fido.targetdevice.internal_service.START",
        "com.google.android.gms.fido.u2f.privileged.START",
        "com.google.android.gms.fido.u2f.thirdparty.START",
        "com.google.android.gms.fido.u2f.zeroparty.START",
        "com.google.android.gms.fitness.BleApi",
        "com.google.android.gms.fitness.ConfigApi",
        "com.google.android.gms.fitness.GoalsApi",
        "com.google.android.gms.fitness.GoogleFitnessService.START",
        "com.google.android.gms.fitness.HistoryApi",
        "com.google.android.gms.fitness.InternalApi",
        "com.google.android.gms.fitness.RecordingApi",
        "com.google.android.gms.fitness.SensorsApi",
        "com.google.android.gms.fitness.SessionsApi",
        "com.google.android.gms.fonts.service.START",
        "com.google.android.gms.freighter.service.START",
        "com.google.android.gms.games.internal.connect.service.START",
        "com.google.android.gms.games.PLAY_GAMES_UPGRADE",
        "com.google.android.gms.games.service.START",
        "com.google.android.gms.gass.START",
        "com.google.android.gms.gmscompliance.service.START",
        "com.google.android.gms.googlehelp.HELP",
        "com.google.android.gms.googlehelp.service.GoogleHelpService.START",
        "com.google.android.gms.growth.service.START",
        "com.google.android.gms.herrevad.services.LightweightNetworkQualityAndroidService.START",
        "com.google.android.gms.icing.INDEX_SERVICE",
        "com.google.android.gms.icing.LIGHTWEIGHT_INDEX_SERVICE",
        "com.google.android.gms.identity.service.BIND",
        "com.google.android.gms.inappreach.service.START",
        "com.google.android.gms.instantapps.START",
        "com.google.android.gms.kids.service.START",
        "com.google.android.gms.languageprofile.service.START",
        "com.google.android.gms.learning.internal.dynamitesupport.START",
        "com.google.android.gms.learning.intservice.START",
        "com.google.android.gms.learning.predictor.START",
        "com.google.android.gms.learning.trainer.START",
        "com.google.android.gms.learning.training.background.START",
        "com.google.android.gms.location.places.GeoDataApi",
        "com.google.android.gms.location.places.PlaceDetectionApi",
        "com.google.android.gms.location.places.PlacesApi",
        "com.google.android.gms.location.reporting.service.START",
        "com.google.android.gms.location.settings.LOCATION_HISTORY",
        "com.google.android.gms.location.settings.LOCATION_REPORTING_SETTINGS",
        "com.google.android.gms.locationsharing.api.START",
        "com.google.android.gms.locationsharingreporter.service.START",
        "com.google.android.gms.lockbox.service.START",
        "com.google.android.gms.matchstick.lighter.service.START",
        "com.google.android.gms.mdm.services.DeviceManagerApiService.START",
        "com.google.android.gms.mdm.services.START",
        "com.google.android.gms.mdns.service.START",
        "com.google.android.gms.measurement.START",
        "com.google.android.gms.nearby.bootstrap.service.NearbyBootstrapService.START",
        "com.google.android.gms.nearby.connection.service.START",
        "com.google.android.gms.nearby.fastpair.START",
        "com.google.android.gms.nearby.messages.service.NearbyMessagesService.START",
        "com.google.android.gms.nearby.sharing.service.NearbySharingService.START",
        "com.google.android.gms.nearby.sharing.START_SERVICE",
        "com.google.android.gms.notifications.service.START",
        "com.google.android.gms.ocr.service.internal.START",
        "com.google.android.gms.ocr.service.START",
        "com.google.android.gms.oss.licenses.service.START",
        "com.google.android.gms.payse.service.BIND",
        "com.google.android.gms.people.contactssync.service.START",
        "com.google.android.gms.people.service.START",
        "com.google.android.gms.phenotype.service.START",
        "com.google.android.gms.photos.autobackup.service.START",
        "com.google.android.gms.playlog.service.START",
        "com.google.android.gms.plus.service.default.INTENT",
        "com.google.android.gms.plus.service.image.INTENT",
        "com.google.android.gms.plus.service.internal.START",
        "com.google.android.gms.plus.service.START",
        "com.google.android.gms.potokens.service.START",
        "com.google.android.gms.pseudonymous.service.START",
        "com.google.android.gms.rcs.START",
        "com.google.android.gms.reminders.service.START",
        "com.google.android.gms.romanesco.MODULE_BACKUP_AGENT",
        "com.google.android.gms.romanesco.service.START",
        "com.google.android.gms.safetynet.service.START",
        "com.google.android.gms.scheduler.ACTION_PROXY_SCHEDULE",
        "com.google.android.gms.search.service.SEARCH_AUTH_START",
        "com.google.android.gms.semanticlocation.service.START_ODLH",
        "com.google.android.gms.sesame.service.BIND",
        "com.google.android.gms.settings.EXPOSURE_NOTIFICATION_SETTINGS",
        "com.google.android.gms.setup.auth.SecondDeviceAuth.START",
        "com.google.android.gms.signin.service.START",
        "com.google.android.gms.smartdevice.d2d.SourceDeviceService.START",
        "com.google.android.gms.smartdevice.d2d.TargetDeviceService.START",
        "com.google.android.gms.smartdevice.directtransfer.SourceDirectTransferService.START",
        "com.google.android.gms.smartdevice.directtransfer.TargetDirectTransferService.START",
        "com.google.android.gms.smartdevice.postsetup.PostSetupService.START",
        "com.google.android.gms.smartdevice.setup.accounts.AccountsService.START",
        "com.google.android.gms.smartdevice.wifi.START_WIFI_HELPER_SERVICE",
        "com.google.android.gms.social.location.activity.service.START",
        "com.google.android.gms.speech.service.START",
        "com.google.android.gms.statementservice.EXECUTE",
        "com.google.android.gms.stats.ACTION_UPLOAD_DROPBOX_ENTRIES",
        "com.google.android.gms.tapandpay.service.BIND",
        "com.google.android.gms.telephonyspam.service.START",
        "com.google.android.gms.testsupport.service.START",
        "com.google.android.gms.thunderbird.service.START",
        "com.google.android.gms.trustagent.BridgeApi.START",
        "com.google.android.gms.trustagent.StateApi.START",
        "com.google.android.gms.trustagent.trustlet.trustletmanagerservice.BIND",
        "com.google.android.gms.trustlet.bluetooth.service.BIND",
        "com.google.android.gms.trustlet.connectionlessble.service.BIND",
        "com.google.android.gms.trustlet.face.service.BIND",
        "com.google.android.gms.trustlet.nfc.service.BIND",
        "com.google.android.gms.trustlet.onbody.service.BIND",
        "com.google.android.gms.trustlet.place.service.BIND",
        "com.google.android.gms.trustlet.voiceunlock.service.BIND",
        "com.google.android.gms.udc.service.START",
        "com.google.android.gms.update.START_API_SERVICE",
        "com.google.android.gms.update.START_SERVICE",
        "com.google.android.gms.update.START_SINGLE_USER_API_SERVICE",
        "com.google.android.gms.update.START_TV_API_SERVICE",
        "com.google.android.gms.usagereporting.service.START",
        "com.google.android.gms.userlocation.service.START",
        "com.google.android.gms.vehicle.cabin.service.START",
        "com.google.android.gms.vehicle.climate.service.START",
        "com.google.android.gms.vehicle.info.service.START",
        "com.google.android.gms.wallet.service.BIND",
        "com.google.android.gms.walletp2p.service.firstparty.BIND",
        "com.google.android.gms.walletp2p.service.zeroparty.BIND",
        "com.google.android.gms.wearable.BIND",
        "com.google.android.gms.wearable.BIND_LISTENER",
        "com.google.android.gms.wearable.DATA_CHANGED",
        "com.google.android.gms.wearable.MESSAGE_RECEIVED",
        "com.google.android.gms.wearable.NODE_CHANGED",
        "com.google.android.gsf.action.GET_GLS",
        "com.google.android.location.settings.LOCATION_REPORTING_SETTINGS",
        "com.google.android.mdd.service.START",
        "com.google.android.mdh.service.listener.START",
        "com.google.android.mdh.service.START",
        "com.google.android.mobstore.service.START",
        "com.google.firebase.auth.api.gms.service.START",
        "com.google.firebase.dynamiclinks.service.START",
        "com.google.iid.TOKEN_REQUEST",
        "com.google.android.gms.location.places.ui.PICK_PLACE",
    )

    val ACTIONS_LEGACY = setOf(
        // C2DM / GCM
        "com.google.android.c2dm.intent.REGISTER",
        "com.google.android.c2dm.intent.REGISTRATION",
        "com.google.iid.TOKEN_REQUEST",

        // people
        "com.google.android.gms.people.service.START",

        // auth
        "com.google.android.gsf.login",
        "com.google.android.gsf.action.GET_GLS",
        "com.google.android.gms.auth.service.START",
        "com.google.android.gms.signin.service.START",
        "com.google.android.gms.accountsettings.action.VIEW_SETTINGS",
        "com.google.android.gms.auth.account.authapi.START",

        // gass
        "com.google.android.gms.gass.START",

        // help
        "com.google.android.gms.googlehelp.service.GoogleHelpService.START",
        "com.google.android.gms.googlehelp.HELP",
        "com.google.android.gms.feedback.internal.IFeedbackService",

        // cast
        "com.google.android.gms.cast.firstparty.START",
        "com.google.android.gms.cast.service.BIND_CAST_DEVICE_CONTROLLER_SERVICE",

        // TODO: Add this permission when bumping GmsCore
        // "android.media.MediaRouteProviderService",

        // fonts
        "com.google.android.gms.fonts",

        // phenotype
        "com.google.android.gms.phenotype.service.START",

        // misc
        "com.google.android.gms.ads.identifier.service.START",
        "com.google.android.gms.clearcut.service.START",
        "com.google.android.gms.common.telemetry.service.START",
        "com.google.android.gms.gmscompliance.service.START",
        "com.google.android.gms.icing.LIGHTWEIGHT_INDEX_SERVICE",
        "com.google.android.gms.languageprofile.service.START",
        "com.google.android.gms.measurement.START",
        "com.google.android.gms.pseudonymous.service.START",
        "com.google.android.gms.usagereporting.service.START",
        "com.google.android.gms.wallet.service.BIND",

        // potoken
        "com.google.android.gms.potokens.service.START",

        // droidguard
        "com.google.android.gms.droidguard.service.START",
    )

    /**
     * All content provider authorities.
     */
    val AUTHORITIES = setOf(
        "com.google.android.gms.auth.accounts",
        "com.google.android.gms.chimera",
        "com.google.android.gms.fonts",
        "com.google.android.gms.phenotype",
        "com.google.android.gsf.gservices",
        "com.google.settings",
    )

    val AUTHORITIES_LEGACY = setOf(
        // gsf
        "com.google.android.gsf.gservices",

        // auth
        "com.google.android.gms.auth.accounts",

        // fonts
        "com.google.android.gms.fonts",

        // phenotype
        "com.google.android.gms.phenotype",
    )
}
